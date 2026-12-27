package app.nagmedar.ui.shell

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.SampleScreen
import app.nagmedar.ui.TestShell
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.screens.MoreAction
import app.nagmedar.ui.screens.MoreActionGroup
import app.nagmedar.ui.screenshots.ShellScreenshotTest
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 1.6.0: a phone held sideways has the rail in a window too low for all its entries: those shown are whole, the others
 * are in "Daha fazla", and none is in neither ("Çalma listeleri" lay under the rail's foot).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShortRailTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navigator: ShellNavigator
    private var searches = 0
    private var width by mutableStateOf(WidthClass.Compact)

    private fun shell(widthClass: WidthClass, height: HeightClass) {
        width = widthClass
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                CompositionLocalProvider(LocalHeightClass provides height) {
                    Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) {
                        TestShell(width, onSearch = { searches++ }, screen = { destination, nav ->
                            navigator = nav
                            // as the app's page has it
                            if (destination == Destination.Playlists) ShellPrimaryAction("Yeni liste", NagIcons.Plus) {}
                            SampleScreen(
                                destination, nav,
                                listOf(MoreActionGroup("Oynatma", listOf("Sıradaki", "Ekolayzer", "Uyku zamanlayıcısı").map { MoreAction(it, NagIcons.Sleep, {}) })),
                            )
                        })
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    /** The rail's entries, top to bottom, each whole in the window and none over another. */
    private fun entries(): List<String> {
        val window = compose.onRoot().getBoundsInRoot()
        val nodes = compose.onAllNodes(tab).fetchSemanticsNodes().sortedBy { it.boundsInRoot.top }
        val names = nodes.map { it.config[SemanticsProperties.Text].joinToString("") }
        var above = 0.dp
        names.forEach { name ->
            val bounds = compose.onNode(tab and hasText(name)).assertIsDisplayed().getBoundsInRoot()
            assertTrue("$name begins at ${bounds.top}, over the one before ($above)", bounds.top >= above - 0.5.dp)
            assertTrue("$name is ${bounds.bottom - bounds.top} high", bounds.bottom - bounds.top >= 52.dp)
            assertTrue("$name ends at ${bounds.bottom} of ${window.bottom}", bounds.bottom <= window.bottom + 0.5.dp)
            above = bounds.bottom
        }
        return names
    }

    private fun save(name: String) {
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save(name, bitmap)
    }

    @Test @Config(qualifiers = "tr-w780dp-h360dp-land-xxhdpi")
    fun onAPhoneOnItsSideThePlaylistsAreInMore() {
        shell(WidthClass.fromWidth(780f), HeightClass.Compact)
        assertEquals(listOf("Müzik", "Podcastler", "Radyo", "Daha fazla", "Ayarlar"), entries())
        save("medium-phone-sideways-dark")
        compose.onNode(tab and hasText("Daha fazla")).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("more-page").assertIsDisplayed()
        compose.onNodeWithText("Çalma listeleri").assertIsDisplayed()
        // "Ara" has no room either: it is there too, and opens the search page
        compose.onNodeWithTag("rail-search").assertDoesNotExist()
        compose.onNodeWithTag("more-page").performScrollToNode(hasText("Ara"))
        compose.onNode(hasText("Ara") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(Destination.Search.route, navigator.currentRoute)
        compose.runOnIdle { navigator.back() }
        compose.waitForIdle()
        compose.onNodeWithTag("more-page").performScrollToNode(hasText("Çalma listeleri"))
        save("medium-phone-sideways-more-dark")
        compose.onNodeWithText("Çalma listeleri").performClick()
        compose.waitForIdle()
        assertEquals(Destination.Playlists.route, navigator.currentRoute)
        // the entry it is found under is lit, and leads back to the others
        compose.onNode(tab and hasText("Daha fazla")).assertIsSelected().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("more-page").assertIsDisplayed()
    }

    /** The playlists' own button takes the mark's place: it costs the rail no entry, under a status bar neither. */
    @Test @Config(qualifiers = "tr-w780dp-h336dp-land-xxhdpi")
    fun aScreensActionCostsTheRailNoEntry() {
        shell(WidthClass.fromWidth(780f), HeightClass.Compact)
        val before = entries()
        assertEquals(listOf("Müzik", "Podcastler", "Radyo", "Daha fazla", "Ayarlar"), before)
        compose.runOnIdle { navigator.show(Destination.Playlists) }
        compose.waitForIdle()
        assertEquals(before, entries())
        compose.onNodeWithTag("rail-mark", useUnmergedTree = true).assertDoesNotExist()
        val button = compose.onNodeWithTag("primary-action").assertIsDisplayed().getBoundsInRoot()
        assertTrue("$button", button.top >= 0.dp && button.bottom - button.top >= 47.5.dp)
        assertTrue("$button", button.bottom <= compose.onNode(tab and hasText("Müzik")).getBoundsInRoot().top + 0.5.dp)
        save("medium-phone-sideways-playlists-dark")
    }

    /** The window changes its kind with a page open: a phone turned sideways on the playlists of "Daha fazla". */
    @Test @Config(qualifiers = "tr-w780dp-h360dp-land-xxhdpi")
    fun aPageOpenWhileThePhoneTurnsLeadsBack() {
        shell(WidthClass.Compact, HeightClass.Compact)
        compose.onNode(tab and hasText("Daha fazla")).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("more-page").performScrollToNode(hasText("Çalma listeleri"))
        compose.onNode(hasText("Çalma listeleri") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(Destination.Playlists.route, navigator.currentRoute)
        width = WidthClass.fromWidth(780f)
        compose.waitForIdle()
        compose.onNode(tab and hasText("Daha fazla")).assertIsSelected().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("more-page").performScrollToNode(hasText("Walkman'e aktar"))
        // and upright again
        width = WidthClass.Compact
        compose.waitForIdle()
        assertEquals(Destination.More.route, navigator.currentRoute)
        compose.onNode(tab and hasText("Müzik")).performClick()
        compose.waitForIdle()
        assertEquals(Destination.Music.route, navigator.currentRoute)
    }

    /** A tablet's window has room for all: "Daha fazla" does not list what the rail has. */
    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun aTabletsRailHasThemAll() {
        shell(WidthClass.Expanded, HeightClass.Expanded)
        assertEquals(listOf("Müzik", "Podcastler", "Radyo", "Çalma listeleri", "Daha fazla", "Ayarlar"), entries())
        compose.onNode(tab and hasText("Daha fazla")).performClick()
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodes(hasText("Çalma listeleri")).fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodes(hasText("Ara")).fetchSemanticsNodes().size)
    }

    /** The owner's tablet upright: "Ara" over "Daha fazla", one tap away on every page. */
    @Test @Config(qualifiers = "tr-w924dp-h1480dp-mdpi")
    fun aTabletUprightHasTheSearchOnItsRail() {
        shell(WidthClass.fromWidth(924f), HeightClass.Expanded)
        assertEquals(listOf("Müzik", "Podcastler", "Radyo", "Çalma listeleri", "Daha fazla", "Ayarlar"), entries())
        val search = compose.onNode(hasText("Ara") and hasClickAction()).assertIsDisplayed()
        val more = compose.onNode(tab and hasText("Daha fazla")).getBoundsInRoot()
        val bounds = search.getBoundsInRoot()
        assertTrue("$bounds over $more", bounds.bottom <= more.top + 0.5.dp && bounds.bottom > more.top - 8.dp)
        save("expanded-tablet-upright-dark")
        search.performClick()
        assertEquals(1, searches)
    }
}
