package app.nagmedar.ui.shell

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.TestShell
import app.nagmedar.ui.screenshots.ShellScreenshotTest
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.6.0: the sidebar's names are whole in large text, on two lines where one is too short ("Walkman'e aktar" ended in "…"). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
class SidebarLabelsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    /** The names' line counts, none of them cut. */
    private fun lines(fontScale: Float): Map<String, Int> {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                    Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) { TestShell(WidthClass.Large) }
                }
            }
        }
        compose.waitForIdle()
        return compose.onAllNodes(tab).fetchSemanticsNodes().associate { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
            val name = layouts.first()
            val words = name.layoutInput.text.text
            assertFalse("$words is cut", (0 until name.lineCount).any { name.isLineEllipsized(it) })
            words to name.lineCount
        }
    }

    @Test
    fun aLongNameTakesASecondLineInLargeText() {
        assertEquals(2, lines(1.5f)["Walkman'e aktar"])
        compose.onNode(tab and hasText("Walkman'e aktar")).performScrollTo()
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save("sidebar-large-text-two-lines-dark", bitmap)
    }

    @Test
    fun atTheNormalSizeEachIsOnOneLine() {
        val lines = lines(1f)
        assertEquals("$lines", setOf(1), lines.values.toSet())
    }
}
