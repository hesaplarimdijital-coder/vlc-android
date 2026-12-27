package app.nagmedar.ui.prefs

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.videolan.tools.SLEEP_TIMER_DEFAULT_INTERVAL
import org.videolan.tools.SLEEP_TIMER_DEFAULT_RESET_INTERACTION
import org.videolan.tools.SLEEP_TIMER_DEFAULT_WAIT
import org.videolan.tools.Settings

/**
 * 1.6.0 (Y12) in "All settings": a preference's short summary stays under its title; a long one is behind the line's ⓘ,
 * and the search still finds the line by its words. What a line is set to is shown however long it is.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
class AllSettingsRowsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aShortSummaryIsAStateAndALongOneAnExplanation() {
        assertFalse(isExplanation("Sürüm 1.6.0"))
        assertTrue(isExplanation("Düğmeleri bozuk bir kulaklık kullanıyorsanız işe yarayabilir"))
        assertTrue(isExplanation("İki satır\nkısa da olsa"))
    }

    private fun show() {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) { AllSettingsScreen({}, {}) }
        }
        // the pages are read off the main thread
        compose.waitUntil(10_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun open(page: String) {
        compose.onNodeWithTag("all-settings").performScrollToNode(hasText(page) and hasClickAction())
        compose.onNode(hasText(page) and hasClickAction()).performClick()
        compose.waitForIdle()
    }

    /** The default sleep timer's summary is longer than a state's line, and the only place that says what is set. */
    @Test
    fun theDefaultSleepTimerShowsWhatItIsSetTo() {
        val settings = Settings.getInstance(ApplicationProvider.getApplicationContext())
        settings.edit()
            .putLong(SLEEP_TIMER_DEFAULT_INTERVAL, 30 * 60_000L)
            .putBoolean(SLEEP_TIMER_DEFAULT_WAIT, true)
            .putBoolean(SLEEP_TIMER_DEFAULT_RESET_INTERACTION, false)
            .commit()
        try {
            show()
            open("Arayüz")
            val value = "30:00, ortam sonunda bekleme: Evet, etkileşimde sıfırlama: Hayır"
            assertTrue("a summary as long as this is what the rule is about", isExplanation(value))
            compose.onNodeWithTag("all-settings").performScrollToNode(hasText("Uyku zamanlayıcı"))
            compose.onNode(hasText(value)).assertIsDisplayed()
            compose.onNodeWithContentDescription("Uyku zamanlayıcı: açıklama").assertDoesNotExist()
        } finally {
            settings.edit().remove(SLEEP_TIMER_DEFAULT_INTERVAL).remove(SLEEP_TIMER_DEFAULT_WAIT).remove(SLEEP_TIMER_DEFAULT_RESET_INTERACTION).commit()
        }
    }

    /** The second line of the first card on both pages: opened on the one, it is not open on the other. */
    @Test
    fun anExplanationOpenedOnOnePageIsNotOpenOnAnother() {
        show()
        compose.onNodeWithTag("all-settings").performScrollToNode(hasText("Otomatik yeniden tarama"))
        compose.onNodeWithContentDescription("Otomatik yeniden tarama: açıklama").performClick()
        compose.waitForIdle()
        compose.onNode(hasText("Uygulama başlatıldığında aygıt", substring = true)).assertExists()
        open("Gelişmiş")
        compose.onNode(hasText("SMB 1 yeğlensin")).assertExists()
        compose.onNode(hasText("SMB sunucunuza erişmekte", substring = true)).assertDoesNotExist()
        compose.onNodeWithContentDescription("SMB 1 yeğlensin: açıklama").performClick()
        compose.waitForIdle()
        compose.onNode(hasText("SMB sunucunuza erişmekte", substring = true)).assertExists()
    }

    @Test
    fun theSearchFindsWhatIsBehindTheButton() {
        show()
        compose.onNode(hasSetTextAction()).performTextInput("bozuk kulaklık")
        compose.waitForIdle()
        val title = "Kulaklık düğmesini yok say"
        val summary = "Düğmeleri bozuk bir kulaklık kullanıyorsanız işe yarayabilir"
        compose.onNode(hasText(title)).assertExists()
        // four lines on the phone before 1.6.0's shorter name; the ⓘ takes its room from the name, not from the switch: three
        val layout = mutableListOf<TextLayoutResult>()
        compose.onNode(hasText(title)).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layout)
        assertTrue("${layout.single().lineCount} lines", layout.single().lineCount <= 3)
        compose.onNode(hasText(summary)).assertDoesNotExist()
        compose.onNodeWithContentDescription("$title: açıklama").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasText(summary)).assertExists()
    }
}
