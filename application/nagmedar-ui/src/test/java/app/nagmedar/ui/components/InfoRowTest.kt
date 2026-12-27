package app.nagmedar.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.screens.SettingsSection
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

/**
 * 1.6.0 (Y12): a setting's explanation behind its ⓘ: closed at first, opened and closed in place by a 48 dp button
 * that names what it explains and says its state; the row's state line stays; the ⓘ never lies on the control.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w390dp-h844dp-hdpi")
class InfoRowTest {

    @get:Rule
    val compose = createComposeRule()

    private val explanation = "Sonraki parça, çalanın sonunun üstüne girer."

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) { Column { content() } }
        }
    }

    private fun state(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    private fun button() = compose.onNodeWithTag(INFO_BUTTON_TAG)

    @Test
    fun theExplanationIsClosedUntilTheButtonOpensIt() {
        show { SettingRow("Çapraz geçiş", subtitle = "Şu an: 4 sn", info = explanation) }
        compose.onNodeWithText(explanation).assertDoesNotExist()
        compose.onNodeWithText("Şu an: 4 sn").assertExists()
        button()
            .assertContentDescriptionEquals("Çapraz geçiş: açıklama")
            .assert(state("Gizli"))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        button().performClick()
        compose.onNodeWithText(explanation).assertExists()
        button().assert(state("Gösteriliyor")).assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))

        button().performClick()
        compose.onNodeWithText(explanation).assertDoesNotExist()
        button().assert(state("Gizli"))
    }

    @Test
    fun aRowWithoutAnExplanationHasNoButton() {
        show { SettingRow("Tek kanal", subtitle = "Kapalı") }
        button().assertDoesNotExist()
    }

    @Test
    fun underItsTitleAWideControlStaysClearOfTheButton() {
        show {
            SettingRow("Çıkış", Modifier.width(328.dp).testTag("row"), info = explanation) {
                SegmentedChoice(listOf(1 to "Otomatik", 2 to "AAudio", 3 to "Bit-perfect", 4 to "USB DAC"), 1, {}, Modifier.testTag("control"))
            }
        }
        val info = button().getUnclippedBoundsInRoot()
        val control = compose.onNodeWithTag("control").getUnclippedBoundsInRoot()
        assertTrue("the ⓘ ($info) lies on the control ($control)", info.bottom <= control.top)
        // at the end of the title's line, its sign at the row's edge (the target reaches past it)
        val row = compose.onNodeWithTag("row").getUnclippedBoundsInRoot()
        assertTrue("the ⓘ ($info) is not at the end of the row ($row)", info.right > row.right)
    }

    @Test
    fun besideItsLabelTheButtonFollowsTheTitle() {
        show {
            SettingRow("Tek kanal", Modifier.width(328.dp), info = explanation) {
                NagSwitch(false, {}, "Kapalı", Modifier.testTag("control"))
            }
        }
        val info = button().getUnclippedBoundsInRoot()
        val title = compose.onNodeWithText("Tek kanal").getUnclippedBoundsInRoot()
        val control = compose.onNodeWithTag("control").getUnclippedBoundsInRoot()
        assertTrue("$title then $info then $control", title.right <= info.left && info.right <= control.left)
    }

    @Test
    fun aWholeCardsExplanationOpensUnderItsTitle() {
        show { SettingsSection("Scrobble", info = explanation) { SettingRow("Last.fm") } }
        compose.onNodeWithText(explanation).assertDoesNotExist()
        button().assertContentDescriptionEquals("Scrobble: açıklama").assertHeightIsAtLeast(48.dp).performClick()
        val text = compose.onNodeWithText(explanation).getUnclippedBoundsInRoot()
        val title = compose.onNodeWithText("Scrobble").getUnclippedBoundsInRoot()
        val row = compose.onNodeWithText("Last.fm").getUnclippedBoundsInRoot()
        assertTrue(title.bottom <= text.top && text.bottom <= row.top)
    }

    /** A 360 dp phone's card: with the ⓘ, too, the control stays at the end of the title's line, and no word breaks. */
    @Test
    fun onAPhoneTheControlStaysOnTheTitlesLine() {
        val titles = listOf("Kütüphane denetimi", "Dinlenenleri sil", "Ekran dışına kaydırılınca durdurulsun", "Kulaklık düğmesine basma yok sayılsın")
        show {
            titles.forEach { title ->
                SettingRow(title, Modifier.width(296.dp).testTag("row $title"), info = explanation) { NagSwitch(false, {}, "Kapalı", Modifier.testTag("control $title")) }
            }
        }
        titles.forEachIndexed { i, title ->
            val row = compose.onNodeWithTag("row $title").getUnclippedBoundsInRoot()
            val control = compose.onNodeWithTag("control $title").getUnclippedBoundsInRoot()
            val label = compose.onNodeWithText(title)
            val words = label.getUnclippedBoundsInRoot()
            val info = compose.onAllNodesWithTag(INFO_BUTTON_TAG)[i].getUnclippedBoundsInRoot()
            assertEquals("$title: the control ends the line", row.right.value, control.right.value, 1f)
            assertTrue("$title ($words): the control ($control) is under it", control.top < words.bottom && words.top < control.bottom)
            assertTrue("$title ($words) then $info then $control", words.right <= info.left && info.right <= control.left)
            val lines = mutableListOf<TextLayoutResult>()
            label.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(lines)
            val layout = lines.single()
            (0 until layout.lineCount - 1).forEach { line -> assertEquals("$title breaks inside a word", ' ', title[layout.getLineEnd(line) - 1]) }
        }
    }

    /** A control that needs the whole line still goes under the title, the ⓘ at the title's end. */
    @Test
    fun aControlThatLeavesTheTitleNoRoomGoesUnderIt() {
        show {
            SettingRow("ReplayGain", Modifier.width(296.dp), info = explanation) {
                SegmentedChoice(listOf(1 to "Kapalı", 2 to "Parçaya göre", 3 to "Albüme göre"), 1, {}, Modifier.testTag("control"))
            }
        }
        val title = compose.onNodeWithText("ReplayGain").getUnclippedBoundsInRoot()
        assertTrue(compose.onNodeWithTag("control").getUnclippedBoundsInRoot().top >= title.bottom)
    }
}
