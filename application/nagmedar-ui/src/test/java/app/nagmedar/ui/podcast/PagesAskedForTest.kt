package app.nagmedar.ui.podcast

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.data.NagmedarDatabase
import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.playback.PlayerLinks
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * 1.6.0: a player's links to the Podcasts, from the link to the page: the show's name opens the show's page, of a show
 * not subscribed to as well, and "Bölüm notları" the playing episode's page over it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PagesAskedForTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: NagmedarDatabase
    private lateinit var scope: CoroutineScope
    private lateinit var follower: Job
    private lateinit var controller: PodcastController

    /** While set, the feed answers only once it is completed. */
    private var gate: CompletableDeferred<Unit>? = null

    private val source = object : FeedSource {
        override suspend fun fetch(url: String, etag: String?, lastModified: String?): FeedFetch {
            gate?.await()
            val episodes = listOf("2" to 20L, "1" to 10L).map { (guid, at) -> ParsedEpisode(guid, "Bölüm $guid", "https://example.org/$guid.mp3", publishedAt = at) }
            return FeedFetch.Fresh(ParsedFeed(title = "Gece Yayını", episodes = episodes), url, null, null, null)
        }
    }
    private var now = 1_760_000_000_000L
    private val turkey = object : ChartCountry {
        override val home = "tr"
        override fun read() = home
        override fun write(country: String) = Unit
    }
    private val nothing = object : PodcastDirectory {
        override val available = true
        override suspend fun search(term: String, limit: Int): List<PodcastHit> = emptyList()
    }

    @Before
    fun open() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NagmedarDatabase::class.java).allowMainThreadQueries().build()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        controller = PodcastController(
            PodcastRepository(db.podcasts(), source, io = Dispatchers.Unconfined), PodcastSearch(nothing, nothing), scope, context, null, scope, ImportTracker(),
            services = EpisodeServices(orders = ShowOrders.InMemory()),
            discovery = PodcastDiscovery(source, { emptyList() }, now = { now }, io = Dispatchers.Unconfined),
            chartCountry = turkey,
        ) { _, _ -> }
        follower = scope.launch { controller.follow() }
        letGo()
        compose.setContent { PagesAskedFor(controller) }
    }

    @After
    fun close() {
        scope.cancel()
        runBlocking { follower.join() }
        db.close()
        letGo()
    }

    /** No request is left, by this test or by one before it. */
    private fun letGo() {
        PlayerLinks.showTaken()
        PlayerLinks.takeEpisode()
        PlayerLinks.showAddress?.let(PlayerLinks::showAddressTaken)
        PodcastCenter.opened()
        PodcastCenter.setPlaying(null)
        EpisodeAddresses.forget()
    }

    /** Waits for [condition], the requests composed and their effects run meanwhile (compose.waitUntil alone runs no looper). */
    private fun eventually(what: String, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 5_000
        compose.waitForIdle()
        while (!condition()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            Thread.sleep(10)
            compose.waitForIdle()
        }
    }

    /** A player's link tapped while [location] plays, as the shell takes it: the show's name, or its episode's [notes]. */
    private fun tap(location: String, notes: Boolean = false) {
        compose.runOnIdle {
            if (notes) PlayerLinks.openEpisode() else PlayerLinks.openShow()
            PlayerLinks.showTaken()
            PlayerLinks.openShowPage(location)
        }
        compose.waitForIdle()
    }

    /** The show opened from a directory, and its older episode started: where that plays from. The page is closed again. */
    private fun playPreviewed(): String {
        controller.openAddress(FEED)
        eventually("read") { controller.model.page?.episodes?.size == 2 }
        val page = controller.model.page!!
        val location = EpisodeMedia.of(page.summary.feed, page.episodes!!.first { it.guid == "1" }).location
        controller.closePage()
        return location
    }

    private fun subscribe(): PodcastFeed {
        controller.subscribe(PodcastHit(FEED, "Gece Yayını"))
        eventually("subscribed") { controller.model.subscriptions?.size == 1 }
        return controller.model.subscriptions!!.single().feed
    }

    @Test
    fun theNameOfAShowNotSubscribedToOpensItsPage() {
        val location = playPreviewed()
        tap(location)
        eventually("the show's page") { controller.model.page?.episodes?.size == 2 }
        assertNotNull(controller.model.page!!.preview)
        assertNull("the show's, not the episode's", controller.model.episodeId)
        assertNull("taken", PlayerLinks.showAddress)
        assertEquals("nothing is subscribed to", 0, db.podcasts().feedList().size)
    }

    @Test
    fun aSearchOnShowStaysAsItIs() {
        val location = playPreviewed()
        controller.onQueryChange("yok")
        controller.runSearch()
        eventually("searched") { controller.model.search is SearchUi.Found }
        tap(location)
        eventually("the show's page") { controller.model.page != null }
        assertEquals("yok", controller.model.query)
        assertEquals("yok", (controller.model.search as SearchUi.Found).term)
    }

    @Test
    fun theNotesOpenTheEpisodeOnceItsShowIsRead() {
        val location = playPreviewed()
        gate = CompletableDeferred()
        // the feed as it was read is not kept so long: it is on its way as the page opens
        now += PodcastDiscovery.FEED_KEEP_MS
        tap(location, notes = true)
        eventually("the show's page, without its episodes") { controller.model.page.let { it != null && it.episodes == null } }
        assertNull(controller.model.episodeId)
        gate!!.complete(Unit)
        eventually("the episode's page") { controller.model.episode?.episode?.guid == "1" }
        // Back goes to the show, and stays there
        controller.closeEpisode()
        compose.waitForIdle()
        assertNotNull(controller.model.page)
        assertNull(controller.model.episodeId)
    }

    @Test
    fun aSubscriptionsNotesAndNameLeadToItsOwnPages() {
        val feed = subscribe()
        controller.open(feed.id)
        eventually("episodes") { controller.model.page?.episodes?.size == 2 }
        val location = EpisodeMedia.of(feed, controller.model.page!!.episodes!!.first { it.guid == "1" }).location
        controller.closePage()
        tap(location, notes = true)
        eventually("the episode's page") { controller.model.episode?.episode?.guid == "1" }
        assertEquals(feed.id, controller.model.page!!.summary.feed.id)
        // from there the show's name leads to the show, whose page is open under it
        tap(location)
        eventually("the show's page alone") { controller.model.episodeId == null }
        assertEquals(feed.id, controller.model.page!!.summary.feed.id)
        assertNull("taken", PodcastCenter.openRequest.value)
    }

    @Test
    fun whatWasPreviewedAndIsSubscribedToByNowOpensAsTheSubscription() {
        val location = playPreviewed()
        val feed = subscribe()
        tap(location, notes = true)
        eventually("the episode's page") { controller.model.episode?.episode?.guid == "1" }
        assertEquals(feed.id, controller.model.page!!.summary.feed.id)
        assertNull(controller.model.page!!.preview)
    }

    private companion object {
        const val FEED = "https://example.org/feed"
    }
}
