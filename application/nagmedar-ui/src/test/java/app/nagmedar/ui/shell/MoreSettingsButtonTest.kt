package app.nagmedar.ui.shell

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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

/** 1.6.0: on the owner's phone the tile of Settings can lie under the mini player: "Daha fazla" has them in its header too. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
class MoreSettingsButtonTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navigator: ShellNavigator

    @Test
    fun settingsAreInTheHeaderOverTheMiniPlayer() {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) {
                    TestShell(WidthClass.Compact, screen = { destination, nav ->
                        navigator = nav
                        SampleScreen(
                            destination, nav,
                            listOf(MoreActionGroup("Oynatma", listOf("Sıradaki", "Ekolayzer", "Uyku zamanlayıcısı").map { MoreAction(it, NagIcons.Sleep, {}) })),
                        )
                    })
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("top-bar-settings").assertDoesNotExist()
        val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        compose.onNode(tab and hasText("Daha fazla")).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("mini-player").assertIsDisplayed()
        val button = compose.onNodeWithContentDescription("Ayarlar").assertIsDisplayed().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        val search = compose.onNodeWithContentDescription("Ara ya da komut çalıştır").assertIsDisplayed().getBoundsInRoot()
        assertTrue(button.getBoundsInRoot().right <= search.left + 0.5.dp)
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save("compact-more-page-settings-dark", bitmap)
        // the tile stays
        compose.onNodeWithTag("more-page").performScrollToNode(hasText("Ayarlar"))
        button.performClick()
        compose.waitForIdle()
        assertEquals(Destination.Settings.route, navigator.currentRoute)
        compose.onNodeWithTag("top-bar-settings").assertDoesNotExist()
        compose.runOnIdle { navigator.back() }
        compose.waitForIdle()
        assertEquals(Destination.More.route, navigator.currentRoute)
    }
}
