package app.nagmedar.ui.podcast

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale

/**
 * 1.6.0: the popular shows and the feeds of shows not subscribed to, as the Podcasts page and Android Auto read them:
 * what is kept, for how long, and what is there without a network. The chart and the lookup are Apple's own answers
 * (the first of Türkiye's list, 27 December 2026, shortened).
 */
@RunWith(AndroidJUnit4::class)
class PodcastDiscoveryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private var now = 1_000_000_000L
    private val asked = mutableListOf<String>()
    private var top: suspend (String) -> List<ChartShow> = { popular }

    private val popular = ApplePodcasts.shows(AppleChartJson.entries(Fixtures.text("chart-tr.json")), ITunesJson.lookup(Fixtures.text("lookup-tr.json")))

    private val fetched = mutableListOf<String>()
    private var answer: (String) -> FeedFetch = { url -> FeedFetch.Fresh(ParsedFeed("Gece", episodes = emptyList()), url, null, null, null) }

    private val source = object : FeedSource {
        override suspend fun fetch(url: String, etag: String?, lastModified: String?): FeedFetch {
            fetched += url
            return answer(url)
        }
    }

    private fun discovery(files: ChartFiles? = ChartFiles { folder.root }) = PodcastDiscovery(
        source,
        { country ->
            asked += country
            top(country)
        },
        files, { now }, Dispatchers.Unconfined,
    )

    @Test
    fun applesListIsReadWithItsFeeds() {
        // twenty-nine listed; the two the lookup has no feed for cannot be opened, and are left out
        assertEquals(29, AppleChartJson.entries(Fixtures.text("chart-tr.json")).size)
        assertEquals(27, popular.size)
        assertEquals(listOf("Meksika Açmazı", "Ortamlarda Satılacak Bilgi", "Merdiven Altı Terapi"), popular.take(3).map { it.hit.title })
        assertEquals("https://anchor.fm/s/44a38a74/podcast/rss", popular[1].hit.feedUrl)
        assertTrue(popular.all { it.hit.imageUrl!!.startsWith("https://") && it.genres.isNotEmpty() })
    }

    @Test
    fun aChartIsAskedForOnceInSixHours() = runBlocking {
        val discovery = discovery()
        assertEquals(popular, discovery.chart("tr"))
        now += PodcastDiscovery.CHART_KEEP_MS - 1
        assertEquals(popular, discovery.chart("tr"))
        assertEquals(listOf("tr"), asked)
        // each country has its own
        discovery.chart("de")
        now += 1
        discovery.chart("tr")
        assertEquals(listOf("tr", "de", "tr"), asked)
    }

    @Test
    fun aChartOutlivesTheApp() = runBlocking {
        discovery().chart("tr")
        // the app started again: the file answers, whole
        val again = discovery()
        assertEquals(popular, again.chart("tr"))
        assertEquals(listOf("tr"), asked)
    }

    @Test
    fun theLastChartIsThereWithoutANetwork() = runBlocking {
        assertNull(discovery().lastChart("tr"))
        discovery().chart("tr")
        now += 30L * 24 * 60 * 60_000
        top = { throw DirectoryFailure.Offline() }
        val offline = discovery()
        assertEquals(popular, offline.lastChart("tr"))
        // asked for now, it fails as ever (Android Auto says so in one line)
        try {
            offline.chart("tr")
            fail("answered")
        } catch (e: DirectoryFailure.Offline) {
            // and the one known stays
        }
        assertEquals(popular, offline.lastChart("tr"))
        assertNull(offline.lastChart("us"))
    }

    /** An answer with nothing in it is no list to keep for six hours: "Yeniden dene" gets another. */
    @Test
    fun anEmptyAnswerIsAskedForAgain() = runBlocking {
        val discovery = discovery()
        top = { emptyList() }
        assertEquals(emptyList<ChartShow>(), discovery.chart("tr"))
        top = { popular }
        assertEquals(popular, discovery.chart("tr"))
        assertEquals(listOf("tr", "tr"), asked)
        // nor does one take the place of the list last known
        now += PodcastDiscovery.CHART_KEEP_MS
        top = { emptyList() }
        assertEquals(emptyList<ChartShow>(), discovery.chart("tr"))
        assertEquals(popular, discovery.lastChart("tr"))
    }

    /** Android Auto: "Ülkeler › Almanya" without a signal, and back to the device's popular shows. */
    @Test
    fun aKeptChartDoesNotWaitForAnotherCountrys() = runBlocking {
        val discovery = discovery()
        discovery.chart("tr")
        val answer = CompletableDeferred<Unit>()
        top = {
            answer.await()
            popular.take(1)
        }
        val slow = launch(Dispatchers.Unconfined) { discovery.chart("de") }
        assertEquals(listOf("tr", "de"), asked)
        assertEquals("at once, the other still on its way", popular, withTimeoutOrNull(2_000) { discovery.chart("tr") })
        assertTrue(slow.isActive)
        // the same country asked for twice at a time is one question
        val same = launch(Dispatchers.Unconfined) { assertEquals(1, discovery.chart("de").size) }
        answer.complete(Unit)
        slow.join()
        same.join()
        assertEquals(listOf("tr", "de"), asked)
    }

    @Test
    fun aClockSetBackDoesNotKeepAChartForEver() = runBlocking {
        val discovery = discovery()
        discovery.chart("tr")
        now -= 60_000
        discovery.chart("tr")
        assertEquals(2, asked.size)
    }

    @Test
    fun aFileThatIsNoChartIsNone() {
        val files = ChartFiles { folder.root }
        assertNull(files.read("tr"))
        File(folder.root, "chart-tr.json").writeText("{\"at\":1,\"shows\":[{\"title\":\"yarım")
        assertNull(files.read("tr"))
        files.write("tr", KeptChart(popular, 7))
        assertEquals(7L, files.read("tr")!!.at)
        assertEquals(popular, files.read("tr")!!.shows)
        assertFalse(File(folder.root, "chart-tr.tmp").exists())
    }

    // ------------------------------------------------------------ feeds

    @Test
    fun aFeedIsReadOnceForAWhile() = runBlocking {
        val discovery = discovery()
        val first = discovery.feed("https://example.org/feed")
        // another spelling of its address, a moment later
        assertSame(first, discovery.feed("https://EXAMPLE.org/feed/"))
        assertEquals(1, fetched.size)
        // asked for again (a pull, "Yeniden dene"), or once it is old
        discovery.feed("https://example.org/feed", again = true)
        now += PodcastDiscovery.FEED_KEEP_MS
        discovery.feed("https://example.org/feed")
        assertEquals(3, fetched.size)
    }

    @Test
    fun onlyTheFeedsReadLastAreKept() = runBlocking {
        val discovery = discovery()
        val first = discovery.feed("https://example.org/0")
        for (n in 1 until PodcastDiscovery.MAX_FEEDS_KEPT) discovery.feed("https://example.org/$n")
        // looked at again: it is not the one to go
        assertSame(first, discovery.feed("https://example.org/0"))
        discovery.feed("https://example.org/new")
        fetched.clear()
        discovery.feed("https://example.org/0")
        assertEquals(emptyList<String>(), fetched)
        discovery.feed("https://example.org/1")
        assertEquals(listOf("https://example.org/1"), fetched)
    }

    @Test
    fun anAddressTypedWithoutItsSchemeIsTriedBothWays() = runBlocking {
        answer = { url -> if (url.startsWith("https")) throw FeedFailure.Offline() else FeedFetch.Fresh(ParsedFeed("Gece", episodes = emptyList()), url, null, null, null) }
        val read = discovery().feed("example.org/feed")
        assertEquals("http://example.org/feed", read.url)
        assertEquals(listOf("https://example.org/feed", "http://example.org/feed"), fetched)
        // the reason is the first address's
        answer = { url -> if (url.startsWith("https")) throw FeedFailure.Offline() else throw FeedFailure.Server(404) }
        try {
            discovery().feed("example.org/feed")
            fail("read")
        } catch (e: FeedFailure.Offline) {
            // the network, not the 404 of the other scheme
        }
        try {
            discovery().feed("iki kelime")
            fail("read")
        } catch (e: FeedFailure.BadAddress) {
            // nothing was asked
        }
        Unit
    }

    @Test
    fun aFeedThatMovedGoesByBothAddresses() {
        val read = ReadFeed("https://old.example.org/feed", FeedFetch.Fresh(ParsedFeed("Gece", episodes = emptyList()), "https://new.example.org/rss", "https://new.example.org/rss", null, null))
        assertEquals(setOf("old.example.org/feed", "new.example.org/rss"), read.keys)
    }

    // ------------------------------------------------------------ categories and countries

    @Test
    fun theCategoriesAreTheFullestFirstInTheAppsLanguage() {
        val turkish = mapOf(ApplePodcasts.EDUCATION to "Eğitim", ApplePodcasts.COMEDY to "Komedi")
        val categories = ApplePodcasts.categories(popular, Locale.forLanguageTag("tr")) { turkish[it.id] ?: it.name }
        assertEquals(categories.map { it.shows.size }.sortedDescending(), categories.map { it.shows.size })
        val education = categories.first { it.genre.id == ApplePodcasts.EDUCATION }
        assertEquals("Eğitim", education.name)
        assertEquals(popular.filter { show -> show.genres.any { it.id == ApplePodcasts.EDUCATION } }, education.shows)
        // as many shows: by name, whatever Apple calls them
        val same = listOf(
            ChartShow(PodcastHit("https://a.example.org", "A"), listOf(ChartGenre(1, "Zeta"), ChartGenre(2, "Alfa"))),
        )
        assertEquals(listOf("Çınar", "Zeytin"), ApplePodcasts.categories(same, Locale.forLanguageTag("tr")) { if (it.id == 1) "Çınar" else "Zeytin" }.map { it.name })
    }

    @Test
    fun theDevicesCountryIsTheFirstApplePublishesAListFor() {
        assertEquals("tr", ApplePodcasts.deviceStorefront(listOf(null, "", "TR", "US")))
        // a network abroad goes before the language
        assertEquals("de", ApplePodcasts.deviceStorefront(listOf("de", "tr", "TR", "TR")))
        // none Apple has a list for
        assertEquals("us", ApplePodcasts.deviceStorefront(listOf("aq", "x1", null)))
    }

    @Test
    fun theCountryChosenIsRemembered() {
        val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("ulke", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        var device = "tr"
        val country = ChartCountryStore(prefs) { device }
        assertEquals("tr", country.read())
        // nothing chosen: the device's, wherever it is now
        device = "de"
        assertEquals("de", country.read())
        country.write("us")
        assertEquals("us", ChartCountryStore(prefs) { device }.read())
        assertEquals("de", country.home)
        // what is no country of the list is no choice
        country.write("atlantis")
        assertEquals("de", country.read())
        assertNotNull(prefs.getString(ChartCountryStore.KEY, null))
    }
}
