package app.nagmedar.ui.radio.record

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.NagmedarPreferences
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.6.0: that a cut can be a second or two off is said where the padding that cures it is set, behind the card's ⓘ. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RadioRecordingSectionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun opens(button: String, note: String) {
        val prefs = NagmedarPreferences(compose.activity.getSharedPreferences("radio-recording-section-test", Context.MODE_PRIVATE))
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Light, inputMode = InputMode.Touch) { RadioRecordingSection(prefs) }
        }
        compose.waitForIdle()
        compose.onNode(hasText(note, substring = true)).assertDoesNotExist()
        compose.onNodeWithContentDescription(button).performClick()
        compose.waitForIdle()
        compose.onNode(hasText(note, substring = true)).assertExists()
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun theCutsNoteIsBehindTheCardsButton() = opens("Radyo: açıklama", "kesim bir iki saniye kayabilir")

    @Test @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun inEnglishToo() = opens("Radio: explanation", "a second or two off")
}
