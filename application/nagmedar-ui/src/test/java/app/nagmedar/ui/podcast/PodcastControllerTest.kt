package app.nagmedar.ui.podcast

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.data.NagmedarDatabase
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.components.UndoBarState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast
import java.io.File

/** S-1101, S-1102: the Podcasts screen's state holder over a real (in memory) Room and fakes for the network. */
@RunWith(AndroidJUnit4::class)
class PodcastControllerTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var db: NagmedarDatabase
    private lateinit var scope: CoroutineScope
    private lateinit var background: CoroutineScope
    private val imports = ImportTracker()
    private lateinit var context: Context
    private lateinit var controller: PodcastController
    private lateinit var follower: Job
    private val undo = UndoBarState()
    private val played = mutableListOf<String>()

    private var feeds = mutableMapOf<String, () -> FeedFetch>()
    private var primary: () -> List<PodcastHit> = { emptyList() }
    private var secondary: () -> List<PodcastHit> = { emptyList() }
    private var primaryAvailable = true

    /** While set, a feed answers only once it is completed. */
    private var gate: CompletableDeferred<Unit>? = null

    private val source = object : FeedSource {
        override suspend fun fetch(url: String, etag: String?, lastModified: String?): FeedFetch {
            gate?.await()
            return feeds[url]?.invoke() ?: throw FeedFailure.Server(404)
        }
    }

    private fun directory(available: () -> Boolean, hits: (String) -> List<PodcastHit>) = object : PodcastDirectory {
        override val available: Boolean get() = available()
        override suspend fun search(term: String, limit: Int): List<PodcastHit> = hits(term)
    }

    /** What was searched for, in order. */
    private val searched = java.util.Collections.synchronizedList(mutableListOf<String>())

    // Keşfet
    private var chart: (String) -> List<ChartShow> = { emptyList() }
    private val country = object : ChartCountry {
        var chosen: String? = null
        override val home = "tr"
        override fun read() = chosen ?: home
        override fun write(country: String) {
            chosen = country
        }
    }

    // the player: what it has loaded, and where
    @Volatile
    private var heard = emptyList<Long>()

    /** While set, the order the episodes were heard in is not read yet: a page that turns into its subscription's waits for it. */
    @Volatile
    private var reading: java.util.concurrent.CountDownLatch? = null
    private val orders = ShowOrders.InMemory()
    private val player = object : EpisodeControl {
        @Volatile
        var location: String? = null

        @Volatile
        var playing = false

        @Volatile
        var positionMs = 0L
        override fun loaded() = location
        override fun listening(episode: PodcastEpisode) = if (location != null && episode.playsFrom(location!!)) Listening(positionMs, 3_600_000, playing) else null
        override fun togglePlay() {
            playing = !playing
        }

        override fun seekTo(ms: Long) {
            positionMs = ms
        }
    }

    @Before
    fun open() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NagmedarDatabase::class.java).allowMainThreadQueries().build()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        background = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val repository = PodcastRepository(db.podcasts(), source, io = Dispatchers.Unconfined)
        val search = PodcastSearch(directory({ primaryAvailable }) { term -> searched += term; primary() }, directory({ true }) { secondary() })
        controller = PodcastController(
            repository, search, scope, context, undo, background, imports,
            services = EpisodeServices(control = player, heard = { reading?.await(5, java.util.concurrent.TimeUnit.SECONDS); heard }, orders = orders),
            discovery = PodcastDiscovery(source, { country -> chart(country) }, io = Dispatchers.Unconfined),
            chartCountry = country,
            typingMs = 50,
        ) { feed, episode ->
            played += "${feed.title}/${episode.title}"
            player.location = episode.audioUrl
            player.playing = true
        }
        follower = scope.launch { controller.follow() }
    }

    @After
    fun close() {
        // the flows over Room end before the database does: nothing runs on after the test
        scope.cancel()
        background.cancel()
        runBlocking { follower.join() }
        db.close()
    }

    private fun eventually(what: String, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 5_000
        // each look in a snapshot of its own: the controller works on other threads here than the one that looks, and a
        // derived state caught between the two keeps its old value in the global one until something else is written
        while (!Snapshot.takeSnapshot().run { try { enter(condition) } finally { dispose() } }) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            Thread.sleep(10)
        }
    }

    private fun episode(guid: String, at: Long) = ParsedEpisode(guid, "Bölüm $guid", "https://example.org/$guid.mp3", publishedAt = at)

    private fun serve(url: String, title: String = "Gece Yayını") {
        feeds[url] = { FeedFetch.Fresh(ParsedFeed(title = title, episodes = listOf(episode("2", 20), episode("1", 10))), url, null, null, null) }
    }

    private fun hit(url: String, title: String = "Gece Yayını") = PodcastHit(url, title, "Gece Ekibi", episodeCount = 2)

    @Test
    fun oneTapOnAResultSubscribes() {
        serve("https://example.org/feed")
        val result = hit("https://example.org/feed")
        controller.subscribe(result)
        eventually("subscribed") { FeedUrl.key(result.feedUrl) in controller.model.subscribedKeys }
        assertTrue(controller.model.subscribing.isEmpty())
        assertEquals(1, db.podcasts().feedList().size)
        // "Gece Yayını eklendi · Geri al"
        assertEquals(1, undo.messages.size)
        undo.messages.single().onUndo()
        eventually("taken back") { controller.model.subscriptions?.isEmpty() == true }
    }

    @Test
    fun aRefusedFeedWarnsAndSavesNothing() {
        feeds["https://example.org/page"] = { throw FeedFailure.Invalid(InvalidReason.NotFeed) }
        val result = hit("https://example.org/page", "Sayfa")
        controller.subscribe(result)
        eventually("refused") { controller.model.subscribing[FeedUrl.key(result.feedUrl)] is SubscribeUi.Failed }
        assertTrue(db.podcasts().feedList().isEmpty())
        assertTrue(undo.messages.isEmpty())
        // trying again with a feed that now works
        serve("https://example.org/page")
        controller.subscribe(result)
        eventually("subscribed") { FeedUrl.key(result.feedUrl) in controller.model.subscribedKeys }
        assertNull(controller.model.subscribing[FeedUrl.key(result.feedUrl)])
    }

    @Test
    fun aSearchListsWhatWasFoundAndIsClearedAway() {
        primaryAvailable = false
        secondary = { listOf(hit("https://example.org/a"), hit("https://example.org/b", "Başka")) }
        controller.onQueryChange("gece")
        controller.runSearch()
        val found = controller.model.search as SearchUi.Found
        assertEquals("gece", found.term)
        assertEquals(2, found.hits.size)

        controller.clearSearch()
        assertEquals(SearchUi.Idle, controller.model.search)
        assertEquals("", controller.model.query)
    }

    // ------------------------------------------------------------ 1.6.0: searching as it is typed

    @Test
    fun whatIsTypedIsSearchedForOnceTheTypingPauses() {
        primary = { List(8) { hit("https://example.org/$it", "Gece $it") } }
        listOf("g", "ge", "gec", "gece").forEach(controller::onQueryChange)
        eventually("found") { controller.model.search is SearchUi.Found }
        // the pause's words alone, each letter's not
        assertEquals(listOf("gece"), searched.toList())
        // a space after them asks for nothing new
        controller.onQueryChange("gece ")
        Thread.sleep(150)
        assertEquals(1, searched.size)
        // the results stay on show until the next ones are there
        controller.onQueryChange("gece k")
        assertEquals("gece", (controller.model.search as SearchUi.Found).term)
        eventually("found again") { (controller.model.search as? SearchUi.Found)?.term == "gece k" }
    }

    @Test
    fun twoLettersAreSearchedForOnEnterAlone() {
        primary = { List(8) { hit("https://example.org/$it", "Ev $it") } }
        controller.onQueryChange("ev")
        Thread.sleep(150)
        assertEquals(SearchUi.Idle, controller.model.search)
        controller.runSearch()
        assertEquals("ev", (controller.model.search as SearchUi.Found).term)
        // emptied before the pause is over, nothing is searched for
        controller.onQueryChange("evren")
        controller.onQueryChange("")
        Thread.sleep(150)
        assertEquals(listOf("ev"), searched.toList())
        assertEquals(SearchUi.Idle, controller.model.search)
    }

    @Test
    fun aPastedAddressOpensItsShowAndOneBeingTypedWaitsForEnter() {
        serve("https://example.org/feed")
        // letter by letter, half of it is an address too: no page, and no search for it either
        "https://example.org/feed".fold("") { typed, c -> (typed + c).also(controller::onQueryChange) }
        Thread.sleep(150)
        assertNull(controller.model.page)
        assertTrue(searched.isEmpty())
        controller.onQueryChange("")
        // pasted, without its scheme even
        controller.onQueryChange("example.org/feed")
        eventually("read") { controller.model.page?.episodes?.size == 2 }
        assertEquals("Gece Yayını", controller.model.page!!.summary.feed.title)
        assertNotNull(controller.model.page!!.preview)
        // it is a page, no subscription, and the field is free again
        assertTrue(db.podcasts().feedList().isEmpty())
        assertEquals("", controller.model.query)
    }

    /** The one that failed stays in the field; selected and pasted over, the right one is as long, or shares all but a word with it. */
    @Test
    fun anAddressPastedOverAnotherOpensItsShow() {
        serve("https://ornek.example.net/rss1")
        serve("https://ornek.example.net/yayin", "Sabah Yayını")
        controller.onQueryChange("https://yanlis.example.org/rss")
        eventually("refused") { controller.model.page?.preview?.failure != null }
        controller.onQueryChange("https://ornek.example.net/rss1")
        eventually("read") { controller.model.page?.let { it.episodes?.size == 2 && it.summary.feed.title == "Gece Yayını" } == true }
        assertEquals("", controller.model.query)

        controller.onQueryChange("https://ornek.example.net/bulten")
        eventually("refused again") { controller.model.page?.preview?.failure != null }
        controller.onQueryChange("https://ornek.example.net/yayin")
        eventually("the other show") { controller.model.page?.let { it.episodes?.size == 2 && it.summary.feed.title == "Sabah Yayını" } == true }
        assertTrue(searched.isEmpty())
    }

    /** Mended letter by letter it waits for Enter, as one typed does. */
    @Test
    fun anAddressMendedByHandWaitsForEnter() {
        serve("https://example.org/feed")
        controller.onQueryChange("https://example.org/fed")
        eventually("refused") { controller.model.page?.preview?.failure != null }
        controller.closePage()
        listOf("https://example.org/fe", "https://example.org/fee", "https://example.org/feed").forEach(controller::onQueryChange)
        Thread.sleep(150)
        assertNull(controller.model.page)
        controller.runSearch()
        eventually("read") { controller.model.page?.episodes?.size == 2 }
    }

    @Test
    fun anAddressThatIsNoFeedSaysWhyAndStaysToBeMended() {
        feeds["https://example.org/sayfa"] = { throw FeedFailure.Invalid(InvalidReason.NotFeed) }
        controller.onQueryChange("https://example.org/sayfa")
        eventually("refused") { controller.model.page?.preview?.failure != null }
        assertEquals("example.org", controller.model.page!!.summary.feed.title)
        controller.closePage()
        assertNull(controller.model.page)
        assertEquals("https://example.org/sayfa", controller.model.query)
    }

    // ------------------------------------------------------------ 1.6.0: a show's page before "Abone ol"

    /** Every row of the podcasts' tables: a preview leaves none. */
    private fun nothingIsWritten() {
        assertTrue(db.podcasts().feedList().isEmpty())
        assertTrue(db.podcasts().episodeTitles().isEmpty())
    }

    @Test
    fun aShowOpensWithItsEpisodesAndIsNotSubscribedTo() {
        serve("https://example.org/feed")
        gate = CompletableDeferred()
        controller.openShow(hit("https://example.org/feed").copy(imageUrl = "https://example.org/k.jpg"))
        // at once: what the directory says of it, the episodes on their way
        val opened = controller.model.page!!
        assertEquals("Gece Yayını", opened.summary.feed.title)
        assertEquals(2, opened.summary.episodeCount)
        assertNull(opened.episodes)
        assertNotNull(opened.preview)
        gate!!.complete(Unit)
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }
        val page = controller.model.page!!
        assertEquals(listOf("Bölüm 1", "Bölüm 2"), page.episodes!!.map { it.title }.sorted())

        // they play, from the start, and an episode's page opens with its notes; nothing is kept of it
        controller.togglePlay(page.summary.feed, page.head!!)
        assertEquals(listOf("Gece Yayını/${page.head!!.title}"), played)
        controller.openEpisode(page.episodes!!.first().id)
        eventually("the episode's page") { controller.model.episode?.chapters == ExtraUi.None }
        assertTrue(controller.model.episode!!.preview)
        controller.playAt(page.summary.feed, page.episodes!!.last(), 60_000)
        eventually("followed") { controller.model.page?.playing != null }
        nothingIsWritten()
        controller.closePage()
        assertNull(controller.model.page)
        assertNull(controller.model.episode)
        nothingIsWritten()
    }

    @Test
    fun thePagesButtonPausesTheEpisodeThatPlaysAndGoesOnWithIt() {
        serve("https://example.org/feed")
        controller.openShow(hit("https://example.org/feed"))
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }
        val page = controller.model.page!!
        val newest = page.episodes!!.first()
        assertEquals(newest.id, page.head!!.id)
        assertNull(page.playing)
        // another of its episodes is started by its row: the button is about that one
        val other = page.episodes!!.last()
        controller.togglePlay(page.summary.feed, other)
        eventually("plays") { controller.model.page?.playing?.playing == true }
        assertEquals(other.id, controller.model.page!!.head!!.id)
        // (a press while the player opens it is no pause)
        eventually("opened") { controller.model.page?.startingId == null }
        player.positionMs = 760_000
        controller.togglePlay(page.summary.feed, controller.model.page!!.head!!)
        eventually("paused, where it was") { controller.model.page?.playing == PagePlaying(other.id, false, 760_000, 3_600_000) }
        controller.togglePlay(page.summary.feed, controller.model.page!!.head!!)
        eventually("goes on") { controller.model.page?.playing?.playing == true }
        // something else is loaded: the newest again
        player.location = "file:///muzik/parca.flac"
        eventually("let go") { controller.model.page?.playing == null }
        assertEquals(newest.id, controller.model.page!!.head!!.id)
    }

    @Test
    fun subscribingFromThePageKeepsItOpenAndAsksForNothingTwice() {
        var reads = 0
        serve("https://example.org/feed")
        val answer = feeds.getValue("https://example.org/feed")
        feeds["https://example.org/feed"] = { reads++; answer() }
        val result = hit("https://example.org/feed")
        controller.openShow(result)
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }
        val before = controller.model.page!!
        // one of them plays, twelve minutes in, its page open
        controller.togglePlay(before.summary.feed, before.episodes!!.last())
        player.positionMs = 760_000
        controller.openEpisode(before.episodes!!.last().id)
        eventually("the episode's page") { controller.model.episode != null }

        controller.subscribe(before.preview!!.hit)
        eventually("subscribed") { controller.model.page.let { it != null && it.preview == null } }
        val after = controller.model.page!!
        assertEquals(1, reads)
        val feed = db.podcasts().feedList().single()
        assertEquals(feed.id, after.summary.feed.id)
        assertEquals(before.episodes!!.map { it.guid }, after.episodes!!.map { it.guid })
        assertTrue(after.episodes!!.all { it.id > 0 })
        assertTrue(controller.model.subscribing.isEmpty())
        // the episode's page is the same episode's, now with its row; its place is kept
        val open = controller.model.episode!!
        assertFalse(open.preview)
        assertEquals(before.episodes!!.last().guid, open.episode.guid)
        assertEquals(open.episode.id, controller.model.episodeId)
        eventually("the place") { db.podcasts().episode(open.episode.id)!!.positionMs == 760_000L }
        assertEquals(1, undo.messages.size)
    }

    @Test
    fun geriAlOnThePageGoesBackToThePageItWas() {
        serve("https://example.org/feed")
        controller.openShow(hit("https://example.org/feed"))
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }
        val preview = controller.model.page!!.summary.feed.id
        controller.subscribe(controller.model.page!!.preview!!.hit)
        eventually("subscribed") { controller.model.page.let { it != null && it.preview == null } }
        undo.messages.single().onUndo()
        eventually("taken back") { controller.model.subscriptions?.isEmpty() == true }
        val page = controller.model.page!!
        assertNotNull(page.preview)
        assertEquals(preview, page.summary.feed.id)
        assertEquals(2, page.episodes!!.size)
        nothingIsWritten()
    }

    /** Subscribed to before its page had read the feed: the page "Geri al" goes back to reads it then. */
    @Test
    fun geriAlReadsThePageThatHadNotReadItsFeed() {
        serve("https://example.org/feed")
        val slow = CompletableDeferred<Unit>()
        gate = slow
        val result = hit("https://example.org/feed")
        controller.openShow(result)
        assertNull(controller.model.page!!.episodes)
        // the subscription's own reading is the quicker one
        gate = null
        controller.subscribe(result)
        eventually("subscribed") { controller.model.page.let { it != null && it.preview == null } }
        undo.messages.single().onUndo()
        eventually("taken back") { controller.model.subscriptions?.isEmpty() == true }
        eventually("its episodes") { controller.model.page?.episodes?.size == 2 }
        assertNotNull(controller.model.page!!.preview)
        nothingIsWritten()
        slow.complete(Unit)
    }

    /** 1.6.0: the page's button is "Ekleniyor…" until it is "✓ Abone": the list has the show a moment before the page is its. */
    @Test
    fun aboneOlDoesNotComeBackWhileThePageTurnsIntoTheSubscriptions() {
        serve("https://example.org/feed")
        controller.openShow(hit("https://example.org/feed"))
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }
        val latch = java.util.concurrent.CountDownLatch(1)
        reading = latch
        try {
            controller.subscribe(controller.model.page!!.preview!!.hit)
            eventually("in the list") { controller.model.subscriptions?.size == 1 }
            assertEquals(SubscribeUi.Working, controller.model.page!!.preview!!.subscribing)
        } finally {
            reading = null
            latch.countDown()
        }
        eventually("the subscription's page") { controller.model.page.let { it != null && it.preview == null } }
        eventually("nothing waits") { controller.model.subscribing.isEmpty() }
    }

    /** Closed before it had turned, the page leaves nothing "Ekleniyor…" behind it. */
    @Test
    fun aPageClosedWhileItTurnsLeavesNothingWaiting() {
        serve("https://example.org/feed")
        controller.openShow(hit("https://example.org/feed"))
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }
        val latch = java.util.concurrent.CountDownLatch(1)
        reading = latch
        try {
            controller.subscribe(controller.model.page!!.preview!!.hit)
            eventually("in the list") { controller.model.subscriptions?.size == 1 }
            controller.closePage()
            assertTrue(controller.model.subscribing.isEmpty())
        } finally {
            reading = null
            latch.countDown()
        }
    }

    /** A subscription still being read again, its page closed, does not keep another show's page from trying again. */
    @Test
    fun aShowIsTriedAgainWhileAnotherIsRefreshed() {
        val feed = subscribed()
        val other = subscribed("https://example.org/other", "Başka")
        controller.open(feed.id)
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }
        val slow = CompletableDeferred<Unit>()
        gate = slow
        controller.refreshShow(feed.id)
        assertEquals(feed.id, controller.model.refreshingShow)
        gate = null
        feeds["https://example.org/third"] = { throw FeedFailure.Offline() }
        controller.openShow(hit("https://example.org/third", "Üçüncü"))
        eventually("failed") { controller.model.page?.preview?.failure != null }
        assertNull("the disc is the other page's", controller.model.refreshingShow)
        serve("https://example.org/third", "Üçüncü")
        controller.refreshShow(controller.model.page!!.summary.feed.id)
        eventually("read") { controller.model.page?.episodes?.size == 2 }
        // a subscription's page is pulled down meanwhile too
        var reads = 0
        val answer = feeds.getValue("https://example.org/other")
        feeds["https://example.org/other"] = { reads++; answer() }
        controller.open(other.id)
        controller.refreshShow(other.id)
        eventually("read again") { reads == 1 && controller.model.refreshingShow == null }
        // the first is still at it, and says so on its page
        controller.open(feed.id)
        assertEquals(feed.id, controller.model.refreshingShow)
        slow.complete(Unit)
        eventually("over") { controller.model.refreshingShow == null }
    }

    @Test
    fun aShowSubscribedToOpensAsItsSubscription() {
        serve("https://example.org/feed")
        val result = hit("https://example.org/feed")
        controller.subscribe(result)
        eventually("subscribed") { controller.model.subscriptions?.size == 1 }
        controller.openShow(result)
        assertNull(controller.model.page!!.preview)
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }

        // listed under an address it has since left for the one subscribed to
        controller.closePage()
        feeds["https://moved.example.org/old"] = {
            FeedFetch.Fresh(ParsedFeed(title = "Gece Yayını", episodes = listOf(episode("1", 10))), "https://example.org/feed", "https://example.org/feed", null, null)
        }
        controller.openShow(hit("https://moved.example.org/old"))
        eventually("the subscription's page") { controller.model.page.let { it != null && it.preview == null } }
        assertEquals(1, db.podcasts().feedList().size)
    }

    @Test
    fun aFeedThatCannotBeReadSaysWhyAndIsTriedAgain() {
        feeds["https://example.org/feed"] = { throw FeedFailure.Offline() }
        controller.openShow(hit("https://example.org/feed"))
        eventually("failed") { controller.model.page?.preview?.failure is FeedFailure.Offline }
        // its name and cover stay on the page
        assertEquals("Gece Yayını", controller.model.page!!.summary.feed.title)
        serve("https://example.org/feed")
        controller.refreshShow(controller.model.page!!.summary.feed.id)
        eventually("read") { controller.model.page?.episodes?.size == 2 }
        assertNull(controller.model.page!!.preview!!.failure)
        // read once, a pull that fails leaves what is there
        feeds["https://example.org/feed"] = { throw FeedFailure.Offline() }
        controller.refreshShow(controller.model.page!!.summary.feed.id)
        eventually("over") { controller.model.refreshingShow == null }
        assertEquals(2, controller.model.page!!.episodes!!.size)
        assertNull(controller.model.page!!.preview!!.failure)
    }

    // ------------------------------------------------------------ 1.6.0: Keşfet

    private val popular = listOf(
        ChartShow(hit("https://example.org/1", "Birinci"), listOf(ChartGenre(ApplePodcasts.COMEDY, "Comedy"))),
        ChartShow(hit("https://example.org/2", "İkinci"), listOf(ChartGenre(ApplePodcasts.NEWS, "News"))),
    )

    private var clock = 0L

    /** The charts the pages opened again asked for (the first controller, on Keşfet too, asks for its own). */
    private val asked = java.util.Collections.synchronizedList(mutableListOf<String>())

    /** The page opened again: another controller over the same Room, left on [tab]. */
    private fun opened(tab: PodcastTab? = null): PodcastController {
        val again = PodcastController(
            PodcastRepository(db.podcasts(), source, io = Dispatchers.Unconfined), PodcastSearch(directory({ true }) { emptyList() }, directory({ true }) { emptyList() }),
            scope, context, undo, background, imports,
            discovery = PodcastDiscovery(source, { country -> asked += country; chart(country) }, now = { clock }, io = Dispatchers.Unconfined),
            chartCountry = country, firstTab = tab,
        ) { _, _ -> }
        scope.launch { again.follow() }
        return again
    }

    @Test
    fun withNothingSubscribedToThePageOpensOnThePopularShows() {
        chart = { popular }
        val page = opened()
        eventually("the shows") { page.model.discover.chart is ChartUi.Ready }
        assertEquals(PodcastTab.Discover, page.model.shownTab)
        assertEquals("tr", page.model.discover.country)
        assertEquals(popular, (page.model.discover.chart as ChartUi.Ready).shows)
        assertEquals(listOf("tr"), asked.toList())

        // a first subscription does not take the list away from under the finger
        serve("https://example.org/1", "Birinci")
        page.subscribe(popular[0].hit)
        eventually("subscribed") { page.model.subscriptions?.size == 1 }
        assertEquals(PodcastTab.Discover, page.model.shownTab)

        // with one the page opens on it, and asks Apple for nothing until Keşfet is
        asked.clear()
        val next = opened()
        eventually("subscriptions") { next.model.shownTab == PodcastTab.Subscriptions }
        assertTrue(asked.isEmpty())
        next.onTab(PodcastTab.Discover)
        eventually("asked") { next.model.discover.chart is ChartUi.Ready }
        // left on Keşfet, it is there again
        assertEquals(PodcastTab.Discover, opened(PodcastTab.Discover).model.shownTab)
    }

    @Test
    fun anotherCountryIsAnotherListAndIsRemembered() {
        chart = { code -> if (code == "tr") popular else popular.take(1) }
        val page = opened()
        eventually("the shows") { page.model.discover.chart is ChartUi.Ready }
        page.onCategory(ApplePodcasts.NEWS)
        assertEquals(ApplePodcasts.NEWS, page.model.discover.category)
        page.onCountry("de")
        eventually("its list") { (page.model.discover.chart as? ChartUi.Ready)?.shows?.size == 1 }
        assertEquals("de", page.model.discover.country)
        assertEquals("tr", page.model.discover.home)
        // the category was the other list's
        assertNull(page.model.discover.category)
        assertEquals("de", country.chosen)
        val again = opened()
        eventually("the shows") { again.model.discover.chart is ChartUi.Ready }
        assertEquals("de", again.model.discover.country)
    }

    @Test
    fun aListThatCannotBeReadSaysWhyAndIsAskedForAgain() {
        chart = { throw DirectoryFailure.Offline() }
        val page = opened()
        eventually("failed") { page.model.discover.chart == ChartUi.Failed(SearchFailure.Offline) }
        assertEquals("tr", page.model.discover.country)
        // a country Apple gives an empty list for is no list either
        chart = { emptyList() }
        page.loadChart()
        eventually("empty") { page.model.discover.chart == ChartUi.Failed(SearchFailure.Server) }
        // the empty answer is not kept: a moment later "Yeniden dene" asks Apple again
        chart = { popular }
        val tries = asked.size
        page.loadChart()
        eventually("read") { page.model.discover.chart is ChartUi.Ready }
        assertEquals(tries + 1, asked.size)
        // hours later it is asked for anew; what is on show stays when it cannot be read
        clock += PodcastDiscovery.CHART_KEEP_MS
        chart = { throw DirectoryFailure.Busy() }
        val before = asked.size
        page.onTab(PodcastTab.Discover)
        eventually("asked") { asked.size == before + 1 }
        Thread.sleep(50)
        assertEquals(ChartUi.Ready(popular), page.model.discover.chart)
        // nor does an answer with nothing in it take it away
        chart = { emptyList() }
        page.loadChart()
        eventually("asked again") { asked.size == before + 2 }
        Thread.sleep(50)
        assertEquals(ChartUi.Ready(popular), page.model.discover.chart)
    }

    @Test
    fun aTabChosenEndsTheSearch() {
        primary = { List(8) { hit("https://example.org/$it", "Gece $it") } }
        chart = { popular }
        controller.onQueryChange("gece")
        controller.runSearch()
        assertTrue(controller.model.search is SearchUi.Found)
        controller.onTab(PodcastTab.Subscriptions)
        assertEquals(SearchUi.Idle, controller.model.search)
        assertEquals("", controller.model.query)
        assertEquals(PodcastTab.Subscriptions, controller.model.shownTab)
    }

    @Test
    fun aSearchWithNoNetworkSaysOffline() {
        primary = { throw DirectoryFailure.Offline() }
        secondary = { throw DirectoryFailure.Offline() }
        controller.onQueryChange("gece")
        controller.runSearch()
        assertEquals(SearchFailure.Offline, (controller.model.search as SearchUi.Failed).reason)
        // emptying the field leaves the failure
        controller.onQueryChange("")
        assertEquals(SearchUi.Idle, controller.model.search)
    }

    @Test
    fun anAddressTypedInTheSearchOpensItsShow() {
        // 1.6.0: it was subscribed to at once
        serve("https://example.org/feed")
        "https://example.org/feed".fold("") { typed, c -> (typed + c).also(controller::onQueryChange) }
        controller.runSearch()
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }
        assertNull(controller.model.add)
        assertEquals("Gece Yayını", controller.model.page!!.summary.feed.title)
        assertNotNull(controller.model.page!!.preview)
        assertTrue(db.podcasts().feedList().isEmpty())
    }

    @Test
    fun theAddWindowStaysWithTheReasonAndOpensTheNewPage() {
        controller.openAdd()
        assertEquals(AddUi(), controller.model.add)
        feeds["https://example.org/html"] = { throw FeedFailure.Invalid(InvalidReason.NotFeed) }
        controller.submitAddress("https://example.org/html")
        val refused = controller.model.add!!
        assertFalse(refused.working)
        assertEquals(InvalidReason.NotFeed, (refused.failure as FeedFailure.Invalid).reason)

        serve("https://example.org/html")
        controller.submitAddress("https://example.org/html")
        eventually("closed") { controller.model.add == null && controller.model.page != null }

        controller.dismissAdd()
        controller.submitAddress("not an address")
        assertTrue(controller.model.add!!.failure is FeedFailure.BadAddress)
        controller.dismissAdd()
        assertNull(controller.model.add)
    }

    @Test
    fun aSubscriptionByAddressOutlivesTheScreenThatSentIt() {
        serve("https://example.org/feed")
        gate = CompletableDeferred()
        controller.openAdd()
        controller.submitAddress("https://example.org/feed")
        assertTrue(controller.model.add!!.working)
        // the screen leaves the composition while the feed is read: its scope ends, the subscription goes on
        scope.cancel()
        gate!!.complete(Unit)
        eventually("saved") { db.podcasts().feedList().size == 1 }
        assertEquals(1, undo.messages.size)
    }

    @Test
    fun aClosedAddWindowsSubscriptionGoesOnAndSaysHowItWent() {
        // 1.0.1: the window closed while the feed was read (Enter's release clicking "Cancel") cancelled the
        // subscription: the feed was read and nothing saved
        serve("https://example.org/feed")
        gate = CompletableDeferred()
        controller.openAdd()
        controller.submitAddress("https://example.org/feed")
        controller.dismissAdd()
        gate!!.complete(Unit)
        eventually("subscribed") { controller.model.subscriptions?.size == 1 }
        // "Gece Yayını eklendi · Geri al"; no window and no page come back after it was closed
        assertEquals(1, undo.messages.size)
        assertNull(controller.model.add)
        assertNull(controller.model.page)

        // a refusal after the window was closed: a notice
        feeds["https://example.org/html"] = { throw FeedFailure.Invalid(InvalidReason.NotFeed) }
        gate = CompletableDeferred()
        controller.openAdd()
        controller.submitAddress("https://example.org/html")
        controller.dismissAdd()
        gate!!.complete(Unit)
        val reason = FeedFailure.Invalid(InvalidReason.NotFeed).describe(context.resources)
        eventually("said") {
            shadowOf(Looper.getMainLooper()).idle()
            ShadowToast.getTextOfLatestToast() == reason
        }
        assertNull(controller.model.add)
        assertEquals(1, db.podcasts().feedList().size)
    }

    @Test
    fun unsubscribingIsTakenBackWithItsEpisodes() {
        serve("https://example.org/feed")
        controller.submitAddress("https://example.org/feed")
        eventually("page") { controller.model.page?.episodes?.size == 2 }
        val id = controller.model.page!!.summary.feed.id
        undo.messages.clear()

        controller.unsubscribe(id)
        eventually("gone") { controller.model.subscriptions?.isEmpty() == true }
        assertNull(controller.model.page)
        assertEquals(1, undo.messages.size)

        undo.messages.single().onUndo()
        eventually("back") { controller.model.subscriptions?.size == 1 }
        assertEquals(2, controller.model.subscriptions!!.single().episodeCount)
    }

    @Test
    fun anEpisodePlaysAndIsMarkedPlayed() {
        serve("https://example.org/feed")
        controller.submitAddress("https://example.org/feed")
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }
        val feed: PodcastFeed = controller.model.page!!.summary.feed
        val first: PodcastEpisode = controller.model.page!!.episodes!!.first()
        controller.togglePlay(feed, first)
        assertEquals(listOf("Gece Yayını/Bölüm 2"), played)

        controller.setPlayed(first.id, true)
        eventually("played") { controller.model.page?.episodes?.first { it.id == first.id }?.played == true }
    }

    // ------------------------------------------------------------ 1.6.0: a show's episodes narrowed and turned round

    private fun PodcastController.listed() = model.page?.listing?.episodes?.map { it.guid }

    /** The feed's two episodes, subscribed to, the page open. */
    private fun subscribed(url: String = "https://example.org/feed", title: String = "Gece Yayını"): PodcastFeed {
        serve(url, title)
        controller.subscribe(hit(url, title))
        eventually("subscribed") { controller.model.subscriptions.orEmpty().any { it.feed.feedUrl == url } }
        return db.podcasts().feedList().first { it.feedUrl == url }
    }

    @Test
    fun theEpisodesAreFilteredAndSearchedInTheOpenPageAlone() {
        val feed = subscribed()
        controller.open(feed.id)
        eventually("listed") { controller.listed() == listOf("2", "1") }
        val rows = controller.model.page!!.episodes!!
        db.podcasts().setPlayed(rows.first { it.guid == "2" }.id, true)
        controller.filterEpisodes(EpisodeFilter.Unplayed)
        eventually("the unplayed one") { controller.listed() == listOf("1") }
        // the page's button knows the show whole
        assertEquals(2, controller.model.page!!.episodes!!.size)
        controller.filterEpisodes(EpisodeFilter.Downloaded)
        eventually("none on the device") { controller.listed() == emptyList<String>() }
        assertEquals(EpisodeFilter.Downloaded, controller.model.page!!.listing!!.view.filter)
        controller.filterEpisodes(EpisodeFilter.All)
        controller.searchEpisodes("")
        assertTrue(controller.model.page!!.view.searching)
        eventually("nothing typed: every one") { controller.listed() == listOf("2", "1") }
        controller.searchEpisodes("BOLUM 1")
        eventually("found") { controller.listed() == listOf("1") }
        controller.closePage()
        controller.open(feed.id)
        eventually("whole again") { controller.listed() == listOf("2", "1") }
        assertEquals(EpisodeView(), controller.model.page!!.view)
    }

    @Test
    fun theOrderIsRememberedForTheShowAlone() {
        val feed = subscribed()
        val other = subscribed("https://example.org/other", "Başka")
        controller.open(feed.id)
        eventually("the newest first") { controller.listed() == listOf("2", "1") }
        controller.orderEpisodes(oldestFirst = true)
        eventually("the oldest first") { controller.listed() == listOf("1", "2") }
        eventually("kept") { orders.oldestFirst(feed.addressKeys()) }
        controller.open(other.id)
        eventually("the other as it was") { controller.listed() == listOf("2", "1") }
        controller.open(feed.id)
        eventually("remembered") { controller.listed() == listOf("1", "2") }
        assertTrue(controller.model.page!!.view.oldestFirst)
        controller.orderEpisodes(oldestFirst = false)
        eventually("forgotten") { !orders.oldestFirst(feed.addressKeys()) }
    }

    @Test
    fun beforeAboneOlTheOrderIsThePagesAndThenTheSubscriptions() {
        serve("https://example.org/feed")
        controller.openShow(hit("https://example.org/feed"))
        eventually("listed") { controller.listed() == listOf("2", "1") }
        controller.orderEpisodes(oldestFirst = true)
        eventually("the oldest first") { controller.listed() == listOf("1", "2") }
        val keys = controller.model.page!!.summary.feed.addressKeys()
        assertFalse("nothing is kept of a show not subscribed to", orders.oldestFirst(keys))
        controller.subscribe(controller.model.page!!.preview!!.hit)
        eventually("subscribed") { controller.model.page.let { it != null && it.preview == null } }
        assertEquals(listOf("1", "2"), controller.listed())
        assertTrue("the subscription's own rows", controller.model.page!!.listing!!.episodes.all { it.id > 0 })
        eventually("kept with the subscription") { orders.oldestFirst(keys) }
    }

    // ------------------------------------------------------------ 1.6.0: the shelves

    @Test
    fun theShelvesFollowWhatIsHeardAndWhatIsNew() {
        val feed = subscribed()
        eventually("read") { controller.model.shelves != null }
        assertTrue(controller.model.shelves!!.isEmpty)
        val rows = db.podcasts().episodeList(feed.id).associateBy { it.guid }
        fun id(guid: String) = rows.getValue(guid).id
        // seconds in is no place to go back to
        db.podcasts().savePosition(id("1"), 2_000, false)
        db.podcasts().savePosition(id("2"), 60_000, false)
        eventually("one left in the middle") { controller.model.shelves!!.continuing.map { it.episode.guid } == listOf("2") }
        assertEquals("Gece Yayını", controller.model.shelves!!.continuing.single().feed.title)
        // the one listened to last is first
        heard = listOf(id("1"), id("2"))
        db.podcasts().savePosition(id("1"), 90_000, false)
        eventually("in the order they were heard") { controller.model.shelves!!.continuing.map { it.episode.guid } == listOf("1", "2") }

        // a refresh brings another: new until it is begun or played
        db.podcasts().refreshFeed(feed, listOf(PodcastEpisode(feedId = feed.id, guid = "3", title = "Bölüm 3", audioUrl = "https://example.org/3.mp3", publishedAt = 30, addedAt = feed.subscribedAt + 1)))
        eventually("a new one") { controller.model.shelves!!.fresh.map { it.episode.guid } == listOf("3") }
        val third = controller.model.shelves!!.fresh.single()
        db.podcasts().savePosition(third.episode.id, 120_000, false)
        eventually("begun, it is on the first shelf alone") {
            controller.model.shelves!!.let { shelves -> shelves.fresh.isEmpty() && "3" in shelves.continuing.map { it.episode.guid } }
        }
        db.podcasts().setPlayed(third.episode.id, true)
        eventually("played, on neither") { "3" !in controller.model.shelves!!.continuing.map { it.episode.guid } }
    }

    @Test
    fun aCardGoesOnWithItsEpisodeAndPausesIt() {
        val feed = subscribed()
        val row = db.podcasts().episodeList(feed.id).first { it.guid == "2" }
        db.podcasts().savePosition(row.id, 760_000, false)
        eventually("on the shelf") { controller.model.shelves?.continuing?.size == 1 }
        val card = controller.model.shelves!!.continuing.single()
        assertNull(controller.model.shelves!!.playing)
        // the player opens it where it was left
        player.positionMs = 757_000
        controller.togglePlay(card.feed, card.episode)
        assertEquals(listOf("Gece Yayını/Bölüm 2"), played)
        assertEquals("its card waits meanwhile", row.id, controller.model.shelves!!.startingId)
        eventually("it plays") { controller.model.shelves!!.let { it.playing == PagePlaying(row.id, playing = true) && it.startingId == null } }
        controller.togglePlay(card.feed, card.episode)
        eventually("paused") { controller.model.shelves!!.playing?.playing == false }
        assertEquals("not started again", 1, played.size)
    }

    @Test
    fun aNewEpisodeOpensOverItsShow() {
        val feed = subscribed()
        val row = db.podcasts().episodeList(feed.id).first()
        controller.openShelved(feed.id, row.id)
        eventually("both pages") { controller.model.episode?.episode?.id == row.id && controller.model.page?.listing != null }
        assertEquals(feed.id, controller.model.page!!.summary.feed.id)
        controller.closeEpisode()
        assertEquals(feed.id, controller.model.page!!.summary.feed.id)
    }

    // ------------------------------------------------------------ OPML

    private fun file(name: String, text: String): Uri = Uri.fromFile(folder.newFile(name).also { it.writeText(text) })

    @Test
    fun anOpmlFileIsImportedAndSummed() {
        serve("https://a.example.org/rss", "A")
        serve("https://b.example.org/rss", "B")
        feeds["https://c.example.org/rss"] = { throw FeedFailure.Invalid(InvalidReason.NoEpisodes) }
        val opml = Opml.write(
            listOf(OpmlFeed("https://a.example.org/rss", "A"), OpmlFeed("https://b.example.org/rss", "B"), OpmlFeed("https://c.example.org/rss", "C")),
            "Test", 0,
        )
        controller.importFile(file("list.opml", opml))
        eventually("done") { controller.model.importing is ImportUi.Done }
        val summary = (controller.model.importing as ImportUi.Done).summary
        assertEquals(2, summary.added)
        assertEquals(listOf("C"), summary.failed.map { it.title })
        eventually("listed") { controller.model.subscriptions?.size == 2 }

        // again: both are subscribed to already
        controller.dismissImport()
        eventually("dismissed") { controller.model.importing == null }
        controller.importFile(file("again.opml", opml))
        eventually("done again") { controller.model.importing is ImportUi.Done }
        val second = (controller.model.importing as ImportUi.Done).summary
        assertEquals(0, second.added)
        assertEquals(2, second.already)
    }

    @Test
    fun aFileThatIsNoOpmlIsSaidSo() {
        controller.importFile(file("page.html", "<html><body>hello</body></html>"))
        eventually("unusable") { controller.model.importing is ImportUi.Unusable }
        assertEquals(OpmlProblem.NotOpml, (controller.model.importing as ImportUi.Unusable).problem)
        assertTrue(db.podcasts().feedList().isEmpty())
    }

    @Test
    fun aFileThatIsGoneIsUnreadable() {
        controller.importFile(Uri.fromFile(File(folder.root, "missing.opml")))
        eventually("unusable") { controller.model.importing is ImportUi.Unusable }
        assertNull((controller.model.importing as ImportUi.Unusable).problem)
    }

    @Test
    fun subscriptionsAreExportedToTheChosenFile() {
        serve("https://a.example.org/rss", "A")
        controller.subscribe(hit("https://a.example.org/rss", "A"))
        eventually("subscribed") { controller.model.subscriptions?.size == 1 }
        val target = folder.newFile("out.opml")
        controller.export(Uri.fromFile(target))
        eventually("written") { target.length() > 0 }
        val list = Opml.parse(target.inputStream())
        assertEquals(listOf("https://a.example.org/rss"), list.feeds.map { it.feedUrl })
        assertNotNull(list.title)
    }

    @Test
    fun anExportToAFileThatCannotBeWrittenSaysSoAndLeavesNothing() {
        serve("https://a.example.org/rss", "A")
        controller.subscribe(hit("https://a.example.org/rss", "A"))
        eventually("subscribed") { controller.model.subscriptions?.size == 1 }
        // a provider that is not there: the export fails the way a provider that refuses the mode does, and does not crash
        controller.export(Uri.parse("content://app.nagmedar.no.such.provider/document/1"))
        eventually("said") {
            shadowOf(Looper.getMainLooper()).idle()
            ShadowToast.getTextOfLatestToast() == context.getString(app.nagmedar.ui.R.string.nag_pod_export_failed)
        }
    }

    @Test
    fun theUndoStillWorksWhenTheScreenHasBeenLeft() {
        serve("https://a.example.org/rss", "A")
        controller.subscribe(hit("https://a.example.org/rss", "A"))
        eventually("subscribed") { controller.model.subscriptions?.size == 1 }
        // the screen's scope goes away with the screen; the undo bar belongs to the shell and stays
        scope.cancel()
        undo.messages.single().onUndo()
        eventually("taken back") { db.podcasts().feedList().isEmpty() }
    }

    @Test
    fun anUnsubscribingUndoneAfterTheScreenWasLeftBringsEverythingBack() {
        serve("https://a.example.org/rss", "A")
        controller.subscribe(hit("https://a.example.org/rss", "A"))
        eventually("subscribed") { controller.model.subscriptions?.size == 1 }
        val id = db.podcasts().feedList().single().id
        val episode = db.podcasts().episodeList(id).first()
        db.podcasts().setPlayed(episode.id, true)
        undo.messages.clear()
        controller.unsubscribe(id)
        eventually("away") { db.podcasts().feedList().isEmpty() }
        scope.cancel()
        undo.messages.single().onUndo()
        eventually("back") { db.podcasts().feedList().size == 1 }
        val back = db.podcasts().feedList().single()
        assertTrue(db.podcasts().episodeList(back.id).single { it.guid == episode.guid }.played)
    }

    @Test
    fun anImportGoesOnAndKeepsItsSummaryWhenTheScreenIsLeft() {
        serve("https://a.example.org/rss", "A")
        serve("https://b.example.org/rss", "B")
        val file = file("two.opml", """<opml version="2.0"><body><outline type="rss" text="A" xmlUrl="https://a.example.org/rss"/><outline type="rss" text="B" xmlUrl="https://b.example.org/rss"/></body></opml>""")
        controller.importFile(file)
        scope.cancel()
        eventually("done") { imports.state.value is ImportUi.Done }
        assertEquals(2, (imports.state.value as ImportUi.Done).summary.added)
        assertEquals(2, db.podcasts().feedList().size)
    }

    @Test
    fun aResultReachedByAnOldAddressIsSubscribedAndOpensItsPage() {
        feeds["https://old.example.org/feed"] = {
            FeedFetch.Fresh(ParsedFeed(title = "Gece", episodes = listOf(episode("1", 10))), "https://new.example.org/rss", "https://new.example.org/rss", null, null)
        }
        val result = hit("https://old.example.org/feed", "Gece")
        controller.subscribe(result)
        eventually("subscribed") { FeedUrl.key(result.feedUrl) in controller.model.subscribedKeys }
        assertEquals("https://new.example.org/rss", db.podcasts().feedList().single().feedUrl)
        // the row opens the page, and a second tap on "subscribe" says it is already there and opens it too
        controller.openShow(result)
        assertNull(controller.model.page!!.preview)
        controller.closePage()
        assertNull(controller.model.page)
        controller.subscribe(result)
        eventually("opened") { controller.model.page != null }
        assertEquals(1, db.podcasts().feedList().size)
        assertNull(controller.model.subscribing[FeedUrl.key(result.feedUrl)])
    }

    /**
     * 1.0.8 (the independent review): one round over the subscriptions at a time in the app. A screen opened again
     * while a round runs (a pull's, the periodic job's) shows it and starts no other; once it ends a pull asks again.
     */
    @Test
    fun aRoundRunningInTheAppIsShownAndNotStartedAgain() {
        val running = MutableStateFlow(true)
        var rounds = 0
        val repository = PodcastRepository(db.podcasts(), source, io = Dispatchers.Unconfined)
        val search = PodcastSearch(directory({ true }) { emptyList() }, directory({ true }) { emptyList() })
        val again = PodcastController(
            repository, search, scope, context, undo, background, imports,
            services = EpisodeServices(refreshAll = { rounds++; null }, refreshing = running, orders = orders),
            discovery = PodcastDiscovery(source, { emptyList() }), chartCountry = country,
        ) { _, _ -> }
        val following = scope.launch { again.follow() }
        assertTrue(again.model.refreshing)
        again.refreshAll()
        assertEquals(0, rounds)
        running.value = false
        assertFalse(again.model.refreshing)
        // the app's round may still be running elsewhere (null: none started, nothing said)
        again.refreshAll()
        assertEquals(1, rounds)
        assertFalse(again.model.refreshing)
        following.cancel()
    }
}
