package app.nagmedar.ui.audio

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.6.0: by touch in a window just wide enough for two columns, the button that removes a band keeps a finger's width. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w1000dp-h1700dp-mdpi")
class BandEditorWidthTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theDeleteButtonIsNotSqueezed() {
        val settings = compose.activity.getSharedPreferences("eq-width-test", Context.MODE_PRIVATE)
        settings.edit().clear().apply()
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                EqualizerScreen(state = rememberEqualizerState(settings), meter = null)
            }
        }
        compose.waitForIdle()
        compose.onNode(hasText("Parametrik ekolayzer") and hasClickAction()).performScrollTo().performClick()
        compose.onNode(hasText("Bant ekle") and hasClickAction()).performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNode(hasContentDescription("Bandı kaldır")).performScrollTo().assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }
}
