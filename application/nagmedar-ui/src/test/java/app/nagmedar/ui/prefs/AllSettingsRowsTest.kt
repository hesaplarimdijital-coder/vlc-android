package app.nagmedar.ui.prefs

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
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

/**
 * 1.6.0 (Y12) in "All settings": a preference's short summary stays under its title; a long one is behind the line's ⓘ,
 * and the search still finds the line by its words.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w390dp-h844dp-hdpi")
class AllSettingsRowsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aShortSummaryIsAStateAndALongOneAnExplanation() {
        assertFalse(isExplanation("Sürüm 1.6.0"))
        assertTrue(isExplanation("Düğmeleri bozuk bir kulaklık kullanıyorsanız işe yarayabilir"))
        assertTrue(isExplanation("İki satır\nkısa da olsa"))
    }

    @Test
    fun theSearchFindsWhatIsBehindTheButton() {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) { AllSettingsScreen({}, {}) }
        }
        // the pages are read off the main thread
        compose.waitUntil(10_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasSetTextAction()).performTextInput("bozuk kulaklık")
        compose.waitForIdle()
        val title = "Kulaklık düğmesine basma yok sayılsın"
        val summary = "Düğmeleri bozuk bir kulaklık kullanıyorsanız işe yarayabilir"
        compose.onNode(hasText(title)).assertExists()
        compose.onNode(hasText(summary)).assertDoesNotExist()
        compose.onNodeWithContentDescription("$title: açıklama").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasText(summary)).assertExists()
    }
}
