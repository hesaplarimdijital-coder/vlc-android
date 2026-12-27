package app.nagmedar.ui.shell

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * S-408: the mouse's back button leaves a screen the forward button returns to; going elsewhere forgets it.
 * 1.0.1: tabs keep their own pages, a page opened goes on its tab's stack, the tab chosen again goes to its
 * first page, Back from another tab's first page goes to Müzik.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShellNavigatorTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var navigator: ShellNavigator
    private lateinit var navController: NavHostController

    private fun shell() {
        compose.setContent {
            val controller = rememberNavController()
            navController = controller
            navigator = ShellNavigator(controller)
            NavHost(controller, startDestination = Destination.Music.route) {
                Destination.entries.forEach { destination ->
                    composable(destination.route) { Text(destination.name) }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun on(destination: Destination) = assertEquals(destination.route, compose.runOnIdle { navigator.currentRoute })

    @Test
    fun backThenForwardReturns() {
        shell()
        compose.runOnIdle { navigator.navigate(Destination.Podcasts) }
        on(Destination.Podcasts)
        compose.runOnIdle { assertTrue(navigator.back()) }
        on(Destination.Music)
        compose.runOnIdle { assertTrue(navigator.forward()) }
        on(Destination.Podcasts)
        // nowhere further
        compose.runOnIdle { assertFalse(navigator.forward()) }
    }

    /**
     * 1.6.0: a podcast tapped among the results: the Podcastler tab was last left with the search page on it, and
     * comes back with it; [ShellNavigator.show] goes on to the tab's own page, in one tap.
     */
    @Test
    fun aPageShownIsNotTheOneLeftOnItsTab() {
        shell()
        for (tab in listOf(Destination.Podcasts, Destination.Music)) {
            val other = if (tab == Destination.Music) Destination.Podcasts else Destination.Music
            compose.runOnIdle { navigator.show(tab) }
            compose.runOnIdle { navigator.open(Destination.Search) }
            compose.runOnIdle { navigator.selectTab(other) }
            compose.runOnIdle { if (navigator.currentRoute != Destination.Search.route) navigator.open(Destination.Search) }
            on(Destination.Search)
            compose.runOnIdle { navigator.show(tab) }
            on(tab)
        }
    }

    /** The player's link to its playlist, where the playlists are a tab (the rail) and where they are a page of "Daha fazla" (a phone). */
    @Test
    fun thePlayersLinkToAPlaylistShowsThePlaylists() {
        shell()
        compose.runOnIdle { navigator.navKind = NavKind.Rail }
        compose.runOnIdle { navigator.show(Destination.Playlists) }
        compose.runOnIdle { navigator.open(Destination.Search) }
        compose.runOnIdle { navigator.selectTab(Destination.Radio) }
        compose.runOnIdle { navigator.show(Destination.Playlists) }
        on(Destination.Playlists)
        compose.runOnIdle { navigator.selectTab(Destination.Music) }
        compose.runOnIdle { navigator.navKind = NavKind.BottomBar }
        compose.runOnIdle { navigator.show(Destination.Playlists) }
        on(Destination.Playlists)
        compose.runOnIdle { assertTrue(navigator.back()) }
        on(Destination.Music)
    }

    /** "Dosyada göster" beside the sidebar, where Bu cihaz is a tab: its folders, not the search page left on it. */
    @Test
    fun aFileShownInItsFolderIsNotTheSearchLeftThere() {
        shell()
        compose.runOnIdle { navigator.navKind = NavKind.Sidebar }
        compose.runOnIdle { navigator.selectTab(Destination.Device) }
        compose.runOnIdle { navigator.open(Destination.Search) }
        compose.runOnIdle { navigator.selectTab(Destination.Music) }
        compose.runOnIdle { navigator.show(Destination.Device) }
        on(Destination.Device)
    }

    /** A phone turned sideways, a window widened: what was a page is a tab there; the tab under it and Back still answer. */
    private fun turned(to: NavKind) = compose.runOnIdle { navigator.navKind = to }

    @Test
    fun thePlaylistsOpenedFromThePlayerThenThePhoneTurned() {
        for (away in listOf<() -> Unit>({ navigator.back() }, { navigator.selectTab(Destination.Music) }, { navigator.show(Destination.Music) })) {
            if (!::navigator.isInitialized) shell()
            turned(NavKind.BottomBar)
            compose.runOnIdle { navigator.show(Destination.Playlists) }
            on(Destination.Playlists)
            turned(NavKind.Rail)
            compose.runOnIdle { away() }
            on(Destination.Music)
            // and Müzik does not bring them again from another tab
            compose.runOnIdle { navigator.selectTab(Destination.Podcasts) }
            compose.runOnIdle { navigator.selectTab(Destination.Music) }
            on(Destination.Music)
        }
    }

    @Test
    fun aPageOfMoreThenThePhoneTurned() {
        shell()
        for (page in listOf(Destination.Playlists, Destination.Settings)) {
            turned(NavKind.BottomBar)
            compose.runOnIdle { navigator.selectTab(Destination.More) }
            compose.runOnIdle { navigator.open(page) }
            on(page)
            turned(NavKind.Rail)
            compose.runOnIdle { navigator.selectTab(Destination.More) }
            on(Destination.More)
            // the same after Back
            turned(NavKind.BottomBar)
            compose.runOnIdle { navigator.open(page) }
            turned(NavKind.Rail)
            compose.runOnIdle { navigator.back() }
            on(Destination.Music)
            compose.runOnIdle { navigator.selectTab(Destination.More) }
            on(Destination.More)
        }
    }

    /** The other way: the rail's tab is a page over Müzik on the phone upright; a page that is no tab stays where it was left. */
    @Test
    fun aTabOfTheRailThenThePhoneTurnedUpright() {
        shell()
        turned(NavKind.Rail)
        for (page in listOf(Destination.Playlists, Destination.Settings)) {
            turned(NavKind.Rail)
            compose.runOnIdle { navigator.selectTab(page) }
            on(page)
            turned(NavKind.BottomBar)
            compose.runOnIdle { navigator.selectTab(Destination.More) }
            on(Destination.More)
            compose.runOnIdle { navigator.selectTab(Destination.Music) }
            compose.runOnIdle { if (navigator.currentRoute != Destination.Music.route) navigator.selectTab(Destination.Music) }
            on(Destination.Music)
            turned(NavKind.Rail)
            compose.runOnIdle { navigator.selectTab(page) }
            turned(NavKind.BottomBar)
            compose.runOnIdle { assertTrue(navigator.back()) }
            on(Destination.Music)
        }
        compose.runOnIdle { navigator.selectTab(Destination.More) }
        compose.runOnIdle { navigator.open(Destination.Network) }
        turned(NavKind.Rail)
        compose.runOnIdle { navigator.selectTab(Destination.Radio) }
        compose.runOnIdle { navigator.selectTab(Destination.More) }
        on(Destination.Network)
    }

    /** From the tab's own search page it goes back to the page under it; on that page already nothing moves, its list neither. */
    @Test
    fun aPageShownFromItsOwnTab() {
        shell()
        compose.runOnIdle { navigator.navigate(Destination.Podcasts) }
        compose.runOnIdle { navigator.open(Destination.Search) }
        compose.runOnIdle { navigator.show(Destination.Podcasts) }
        on(Destination.Podcasts)
        compose.runOnIdle { navigator.show(Destination.Podcasts) }
        on(Destination.Podcasts)
        compose.runOnIdle { assertTrue(navigator.back()) }
        on(Destination.Music)
    }

    @Test
    fun goingElsewhereForgetsForward() {
        shell()
        compose.runOnIdle { navigator.navigate(Destination.Podcasts) }
        compose.runOnIdle { navigator.back() }
        compose.runOnIdle { navigator.navigate(Destination.Radio) }
        compose.runOnIdle { assertFalse(navigator.forward()) }
        on(Destination.Radio)
        // a back the system made is remembered too
        compose.runOnIdle {
            val from = navigator.currentRoute
            navController.popBackStack()
            navigator.wentBack(from)
        }
        on(Destination.Music)
        compose.runOnIdle { assertTrue(navigator.forward()) }
        on(Destination.Radio)
    }

    @Test
    fun aPageOpensOnItsTabsStackAndBackReturnsToTheOneThatOpenedIt() {
        shell()
        compose.runOnIdle { navigator.selectTab(Destination.More) }
        compose.runOnIdle { navigator.open(Destination.Settings) }
        on(Destination.Settings)
        compose.runOnIdle {
            assertEquals(NavMove.Open, navigator.lastMove)
            assertEquals(Destination.More, navigator.tab)
        }
        compose.runOnIdle { navigator.open(Destination.About) }
        compose.runOnIdle { assertTrue(navigator.back()) }
        on(Destination.Settings)
        compose.runOnIdle { assertTrue(navigator.back()) }
        on(Destination.More)
        // the first page of another tab: Back goes to Müzik, and there no further
        compose.runOnIdle { assertTrue(navigator.back()) }
        on(Destination.Music)
        compose.runOnIdle { assertFalse(navigator.back()) }
        on(Destination.Music)
    }

    @Test
    fun eachTabKeepsItsPages() {
        shell()
        compose.runOnIdle { navigator.selectTab(Destination.More) }
        compose.runOnIdle { navigator.open(Destination.Network) }
        compose.runOnIdle { navigator.selectTab(Destination.Podcasts) }
        on(Destination.Podcasts)
        // back on "⋯": the page it had open
        compose.runOnIdle { navigator.selectTab(Destination.More) }
        on(Destination.Network)
        compose.runOnIdle { assertEquals(NavMove.Tab, navigator.lastMove) }
        // chosen again: its first page (Android's reselect)
        compose.runOnIdle { navigator.selectTab(Destination.More) }
        on(Destination.More)
        compose.runOnIdle { assertEquals(NavMove.Reselect, navigator.lastMove) }
    }

    @Test
    fun theEqualizerFromThePlayerStaysInMusic() {
        shell()
        compose.runOnIdle { navigator.open(Destination.Equalizer) }
        on(Destination.Equalizer)
        compose.runOnIdle { assertEquals(Destination.Music, navigator.tab) }
        compose.runOnIdle { navigator.selectTab(Destination.Radio) }
        compose.runOnIdle { navigator.selectTab(Destination.Music) }
        on(Destination.Equalizer)
        compose.runOnIdle { navigator.selectTab(Destination.Music) }
        on(Destination.Music)
    }

    @Test
    fun aPageOpenedAgainIsReturnedTo() {
        shell()
        compose.runOnIdle { navigator.open(Destination.Settings) }
        compose.runOnIdle { navigator.open(Destination.Guide) }
        compose.runOnIdle { navigator.open(Destination.ShortcutCard) }
        // the card leads to the guide, which is under it already: back to it, not a third page
        compose.runOnIdle { navigator.open(Destination.Guide) }
        on(Destination.Guide)
        compose.runOnIdle { assertEquals(NavMove.Back, navigator.lastMove) }
        compose.runOnIdle { assertTrue(navigator.back()) }
        on(Destination.Settings)
    }

    @Test
    fun navigatePicksTabOrPageByTheWindow() {
        shell()
        // a phone: Settings is a page, opened over Müzik
        compose.runOnIdle { navigator.navigate(Destination.Settings) }
        on(Destination.Settings)
        compose.runOnIdle { assertEquals(Destination.Music, navigator.tab) }
        // a desktop window: Settings is a tab of the sidebar
        compose.runOnIdle {
            navigator.navKind = NavKind.Sidebar
            navigator.navigate(Destination.Playlists)
        }
        on(Destination.Playlists)
        compose.runOnIdle {
            assertEquals(Destination.Playlists, navigator.tab)
            assertEquals(NavMove.Tab, navigator.lastMove)
        }
    }
}
