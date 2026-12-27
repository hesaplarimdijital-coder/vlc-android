package app.nagmedar.ui.podcast

import app.nagmedar.ui.shell.ChromeGlass
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.AppOwnTop
import app.nagmedar.ui.TestShell
import app.nagmedar.ui.shell.BOTTOM_GLASS_TAG
import app.nagmedar.ui.shell.Destination
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * 1.0.5, the owner's report from his phone (Galaxy S24, 1080 × 2340 at 480 dpi; 12 Nov, with a screen recording):
 * "Podcastte sayfası böyle oluyor." He taps his show's row on the Podcasts, its page slides in, and in the frame the
 * opening ends everything of the page is gone; only Back brings the list again. It was so since 1.0.3, whose
 * shared elements (the row's cover flies to the page's) came with it.
 *
 * The Podcasts in the phone's shell as the app has them, in a window of his phone's size: nothing open, a show's row
 * tapped. Its page must be in its place when all has landed, scroll, let an episode's page over it come and go,
 * leave on Back, and open again. In this window the last row's page was lost in 1.0.4's code (the page a whole
 * width beyond the end edge: the tests here that open it were red); on his phone, and on an emulator of its size,
 * his one show's too ([app.nagmedar.ui.shell.DetailDepthTest] has the mechanism alone). Where the page was not
 * lost (the one the app opens once a show is followed, a tile's) it would not scroll: his "ilk yüklediğimde
 * açılmıştı, o zaman da aşağı scroll yapılmıyordu". The tests of 1.0.3 and 1.0.4 began with the page already open.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
class PodcastPageOpensTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()
    private var model by mutableStateOf(PodcastSamples.model())

    /** A show's page as long as the owner's: forty episodes. */
    private fun page(feedId: Long) = PodcastPage(
        PodcastSamples.summaries.first { it.feed.id == feedId },
        List(40) { PodcastSamples.episodes[it % PodcastSamples.episodes.size].let { e -> e.copy(id = 100L + it, feedId = feedId, guid = "bölüm-$it") } },
    )

    private val actions = PodcastActions(
        onOpen = { id ->
            calls += "open"
            model = model.copy(page = page(id))
        },
        onRetryChart = { calls += "chart" },
        onClosePage = {
            calls += "close-page"
            model = model.copy(page = null)
        },
        onOpenEpisode = { id ->
            calls += "open-episode"
            model = model.copy(episodeId = id, episode = PodcastSamples.episodePage())
        },
        onEpisodeQuery = { query ->
            calls += "find:$query"
            model = model.copy(page = model.page!!.let { it.copy(view = it.view.copy(query = query)) })
        },
        onCloseEpisode = {
            calls += "close-episode"
            model = model.copy(episodeId = null, episode = null)
        },
    )

    /** The phone's shell on its Podcasts tab, the sample shows followed, none open. */
    private fun phone() {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                // glass B, whose one surface the bars' slide is read from (the product's opaque chrome slides the same way)
                TestShell(WidthClass.Compact, startDestination = Destination.Podcasts, chromeGlass = ChromeGlass.Bottom, ownTop = AppOwnTop) { _, _ -> PodcastsContent(model, actions) }
            }
        }
        compose.waitForIdle()
    }

    private fun there(tag: String): Boolean = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    /** The shows' rows as a screen reader finds them: none while a page covers the list (its semantics are cleared then). */
    private fun rowsReadOut(): Int = compose.onAllNodesWithTag("podcast-row").fetchSemanticsNodes().size

    /** Where the first [tag] is drawn in the window: its layers' slide counted in, and not cut at the window's edge. */
    private fun drawn(tag: String): Rect {
        val coordinates = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().first().layoutInfo.coordinates
        return coordinates.findRootCoordinates().localBoundingBoxOf(coordinates, clipBounds = false)
    }

    /** The window's width in pixels (the phone's content is as wide). */
    private fun width(): Float = compose.onAllNodesWithTag("podcast-page", useUnmergedTree = true).fetchSemanticsNodes().first()
        .layoutInfo.coordinates.findRootCoordinates().size.width.toFloat()

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /** The show's page fills the content's width from its start edge, and its episodes are there. */
    private fun assertThePageIsInItsPlace(message: String) {
        assertTrue("$message: the show's page is there", there("podcast-page"))
        val page = drawn("podcast-page")
        val width = width()
        assertTrue(
            "$message: the page is in its place, from edge to edge of a window $width px wide, not beyond it: $page",
            abs(page.left) <= 0.5f && abs(page.right - width) <= 0.5f,
        )
        assertTrue("$message: its episodes are there", there("podcast-episode"))
        val episode = drawn("podcast-episode")
        assertTrue("$message: an episode is drawn in the window: $episode", episode.left >= 0f && episode.right <= width + 0.5f && episode.height > 0f)
        assertEquals("$message: the list is covered, none of its rows is read out", 0, rowsReadOut())
    }

    /**
     * A swipe up the page, as long as the page: its top (the header, with its back arrow) must go out of sight. A list
     * that no longer takes the scroll gives some 25 dp, what its rows in sight have left, and stands still. 1.1.3: the
     * page lies under the bars, as the app lays it out (Podcastler draws its own top): the finger starts just above them.
     */
    private fun assertThePageScrolls(message: String) {
        assertTrue("$message: the page is at its top", there("podcast-page-close"))
        val before = drawn("podcast-episode")
        val page = drawn("podcast-page")
        val bars = drawn(BOTTOM_GLASS_TAG).top
        compose.onNodeWithTag("podcast-page").performTouchInput { swipeUp(startY = bars - page.top - 20f, endY = top + 20f, durationMillis = 400) }
        compose.waitForIdle()
        assertThePageIsInItsPlace("$message, swiped")
        val after = drawn("podcast-episode")
        assertTrue(
            "$message: the page follows the finger and its top goes out of sight (the first episode was at $before, the first is now at $after)",
            !there("podcast-page-close"),
        )
    }

    /**
     * Taps the row of the show that is [index]th in the list, and lets its opening play to the end. 1.1.3: the band and
     * the masthead over the shows leave the last ones under the player in this window: a finger first scrolls them up,
     * the top folding away.
     */
    private fun tapRow(index: Int) {
        if (index > 0) {
            compose.onAllNodesWithTag("podcast-row")[0].performTouchInput { swipeUp(startY = centerY, endY = centerY - 600f, durationMillis = 400) }
            compose.waitForIdle()
        }
        compose.onAllNodesWithTag("podcast-row")[index].performClick()
        compose.waitForIdle()
    }

    @Test
    fun aShowsPageOpenedFromARowFarDownTheListIsThereAndStays() {
        phone()
        val rows = compose.onAllNodesWithTag("podcast-row").fetchSemanticsNodes().size
        assertTrue("the sample shows' rows fill the list: $rows", rows >= 4)
        tapRow(rows - 1)
        assertEquals(listOf("open"), calls)
        assertThePageIsInItsPlace("opened from the last row")
        // and it stays, frames on
        compose.mainClock.autoAdvance = false
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }
        compose.mainClock.autoAdvance = true
        assertThePageIsInItsPlace("twenty frames on")
    }

    @Test
    fun thePageOpenedFromItsRowScrolls() {
        phone()
        tapRow(compose.onAllNodesWithTag("podcast-row").fetchSemanticsNodes().size - 1)
        assertThePageIsInItsPlace("opened from the last row")
        assertThePageScrolls("opened from the last row")
    }

    /** The shortest way in the list: there too the page is in its place and scrolls. */
    @Test
    fun thePageOpenedFromTheFirstRowScrollsToo() {
        phone()
        tapRow(0)
        assertThePageIsInItsPlace("opened from the first row")
        assertThePageScrolls("opened from the first row")
    }

    /** 1.6.0: Keşfet without a network, on this window: "Yeniden dene" lies under the player at first, and a finger brings it up. */
    @Test
    fun theButtonOfAListThatCouldNotBeReadIsNotLeftUnderThePlayer() {
        model = PodcastSamples.model(tab = PodcastTab.Discover, discover = PodcastSamples.discover(chart = ChartUi.Failed(SearchFailure.Offline)))
        phone()
        val bars = drawn(BOTTOM_GLASS_TAG).top
        repeat(2) {
            compose.onNodeWithTag("ebru-page").performTouchInput { swipeUp(startY = bars - 20f, endY = bars - 900f, durationMillis = 400) }
            compose.waitForIdle()
        }
        val retry = compose.onNodeWithText(compose.activity.getString(app.nagmedar.ui.R.string.nag_pod_retry))
        val place = retry.fetchSemanticsNode().boundsInRoot
        assertTrue("above the bars at $bars: $place", place.height > 0f && place.bottom <= bars)
        retry.performClick()
        assertEquals(listOf("chart"), calls)
    }

    /**
     * Scrolling down the page slides the phone's bottom bar away, as everywhere. Back on the shows it is there again:
     * the shows, too few to scroll, could not have called it back.
     */
    @Test
    fun backFromAScrolledPageShowsTheBottomBarAgain() {
        phone()
        val shown = drawn(BOTTOM_GLASS_TAG).top
        tapRow(compose.onAllNodesWithTag("podcast-row").fetchSemanticsNodes().size - 1)
        assertThePageIsInItsPlace("opened from the last row")
        assertEquals("the bottom bar is where it was while the page is at its top", shown, drawn(BOTTOM_GLASS_TAG).top, 1f)
        assertThePageScrolls("opened from the last row")
        val away = drawn(BOTTOM_GLASS_TAG).top
        assertTrue("scrolling down the page slides the bottom bar away: its glass from $shown to $away", away > shown + 60f)
        back()
        assertTrue("the list is there again", rowsReadOut() > 0)
        assertEquals("back on the shows the bottom bar is shown again", shown, drawn(BOTTOM_GLASS_TAG).top, 1f)
        // and a page opened then starts with the bars shown
        tapRow(0)
        assertThePageIsInItsPlace("opened again")
        assertEquals("a page opened starts with the bottom bar shown", shown, drawn(BOTTOM_GLASS_TAG).top, 1f)
    }

    /** 1.6.0: Back closes the search of the show's episodes first, and then the page; over an episode it is the episode's. */
    @Test
    fun backLeavesTheEpisodeThenTheSearchThenThePage() {
        phone()
        tapRow(0)
        compose.onNodeWithTag("podcast-episode-search-open").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithTag("podcast-episode")[0].performClick()
        compose.waitForIdle()
        repeat(3) { back() }
        assertEquals(listOf("open", "find:", "open-episode", "close-episode", "find:null", "close-page"), calls)
        assertTrue("the list is there again", rowsReadOut() > 0)
    }

    @Test
    fun anEpisodeComesAndGoesOverThePageAndBackLeavesItAndItOpensAgain() {
        phone()
        val last = compose.onAllNodesWithTag("podcast-row").fetchSemanticsNodes().size - 1
        tapRow(last)
        assertThePageIsInItsPlace("opened from the last row")

        compose.onAllNodesWithTag("podcast-episode")[0].performClick()
        compose.waitForIdle()
        assertTrue("the episode's page is open", there("episode-detail"))
        back()
        assertEquals(listOf("open", "open-episode", "close-episode"), calls)
        assertTrue("the episode's page is gone", !there("episode-detail"))
        assertThePageIsInItsPlace("back from the episode")
        assertThePageScrolls("back from the episode")

        back()
        assertEquals(listOf("open", "open-episode", "close-episode", "close-page"), calls)
        assertTrue("Back leaves the show's page", !there("podcast-page"))
        assertTrue("the list is there again", rowsReadOut() > 0)
        val row = drawn("podcast-row")
        assertTrue("the list is in its place: $row", row.left >= 0f && row.width > 0f)

        // the second opening: from the first row (the shortest way), then from the last again
        tapRow(0)
        assertThePageIsInItsPlace("opened again, from the first row")
        back()
        assertTrue("the list is there again", rowsReadOut() > 0)
        tapRow(last)
        assertThePageIsInItsPlace("opened a third time, from the last row")
        assertThePageScrolls("opened a third time, from the last row")
    }
}
