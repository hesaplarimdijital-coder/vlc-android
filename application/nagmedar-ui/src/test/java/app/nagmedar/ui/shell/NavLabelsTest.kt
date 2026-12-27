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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.TestShell
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.screens.MoreAction
import app.nagmedar.ui.screens.MoreActionGroup
import app.nagmedar.ui.screens.moreColumns
import app.nagmedar.ui.screenshots.ShellScreenshotTest
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.6.0 (Y13, O13): the bottom bar's and the rail's labels are whole at every text size, and so are "Daha fazla"'s tiles. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavLabelsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun shell(widthClass: WidthClass, fontScale: Float) {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                    Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) {
                        TestShell(
                            widthClass,
                            moreActions = listOf(MoreActionGroup("Oynatma", listOf("Sıradaki", "Ekolayzer", "Uyku zamanlayıcısı").map { MoreAction(it, NagIcons.Sleep, {}) })),
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun layoutOf(node: SemanticsNode): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    private val tab = SemanticsMatcher.expectValue(SemanticsProperties.Role, androidx.compose.ui.semantics.Role.Tab)

    /** The navigation's labels as laid out, by their words. */
    private fun labels(): Map<String, TextLayoutResult> =
        compose.onAllNodes(tab).fetchSemanticsNodes().associate { it.config.getOrNull(SemanticsProperties.Text)!!.joinToString("") to layoutOf(it) }

    /** Nothing cut, and no word broken over two lines. */
    private fun assertWhole(label: String, layout: TextLayoutResult) {
        // not hasVisualOverflow, which a line a fraction of a pixel wider or higher than its whole pixels sets too
        val last = layout.lineCount - 1
        assertFalse("$label ends in …", (0..last).any { layout.isLineEllipsized(it) })
        assertEquals("$label is cut", label.length, layout.getLineEnd(last, visibleEnd = true))
        val widest = (0..last).maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }
        assertTrue("$label: $widest px in ${layout.size.width}", widest <= layout.size.width + 1f)
        (0 until layout.lineCount - 1).forEach { line ->
            assertTrue("$label breaks inside a word", label[layout.getLineEnd(line) - 1] == ' ' || label.getOrNull(layout.getLineEnd(line)) == ' ')
        }
    }

    private fun save(name: String) {
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save(name, bitmap)
    }

    private fun bottomBar(fontScale: Float) {
        shell(WidthClass.Compact, fontScale)
        val labels = labels()
        assertEquals(setOf("Müzik", "Podcastler", "Radyo", "Daha fazla"), labels.keys)
        labels.forEach { (label, layout) ->
            assertWhole(label, layout)
            assertEquals("$label on one line", 1, layout.lineCount)
        }
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun theBottomBarsLabelsAreWholeAtTheNormalSize() = bottomBar(1f)

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun theBottomBarsLabelsAreWholeAtTwiceTheSize() {
        bottomBar(2f)
        compose.onNodeWithText("Daha fazla").performClick()
        compose.waitForIdle()
        // the tiles too, one under the other where two have no room
        listOf("Çalma listeleri", "Ekolayzer", "Uyku zamanlayıcısı", "İndirmeler", "Bu cihaz").forEach { name ->
            assertWhole(name, layoutOf(compose.onNodeWithText(name).fetchSemanticsNode()))
        }
        save("compact-more-page-large-text-dark")
    }

    /** A narrow split-screen window. */
    @Test @Config(qualifiers = "tr-w260dp-h780dp-xhdpi")
    fun theBottomBarsLabelsAreWholeInANarrowWindow() = bottomBar(2f)

    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun theRailsLabelsAreWholeAtTwiceTheSize() {
        shell(WidthClass.Expanded, 2f)
        val labels = labels()
        assertEquals(setOf("Müzik", "Podcastler", "Radyo", "Çalma listeleri", "Daha fazla", "Ayarlar"), labels.keys)
        labels.forEach { (label, layout) -> assertWhole(label, layout) }
        save("expanded-large-text-dark")
    }

    @Test
    fun aLabelGrowsToItsCapAndNoWiderThanItsRoom() {
        assertEquals(12.dp, navLabelSize(asked = 12.dp, base = 12.dp, widest = 60.dp, room = 86.dp))
        assertEquals(12.dp * NAV_LABEL_MAX_SCALE, navLabelSize(asked = 24.dp, base = 12.dp, widest = 60.dp, room = 86.dp))
        assertEquals(13.2f, navLabelSize(asked = 24.dp, base = 12.dp, widest = 60.dp, room = 66.dp).value, 0.01f)
        assertEquals("smaller than normal when asked", 10.dp, navLabelSize(asked = 10.dp, base = 12.dp, widest = 60.dp, room = 86.dp))
    }

    @Test
    fun theTilesAreTwoOnAPhoneAndMoreOnAWideWindow() {
        assertEquals(2, moreColumns(328.dp, 8.dp, word = 90.dp))
        assertEquals("large text", 1, moreColumns(328.dp, 8.dp, word = 130.dp))
        assertEquals(4, moreColumns(880.dp, 8.dp, word = 90.dp))
    }
}
