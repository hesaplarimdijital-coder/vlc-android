package app.nagmedar.ui.lab

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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

/** 1.6.0: SP-02's three choices (the rate, the bits, how long) are whole on a phone, on as many lines as they need. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LabSectionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun aToolsChoicesAreAllOnThePhonesScreen() {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                Column(Modifier.verticalScroll(rememberScrollState())) { LabSection(section = { title, content -> SettingsSection(title, content = content) }) }
            }
        }
        compose.waitForIdle()
        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        listOf("96 kHz", "192 kHz", "24 bit", "16 bit", "32 bit", "10 sn", "10 dk").forEach {
            val choice = compose.onNodeWithText(it).getUnclippedBoundsInRoot()
            assertTrue("$it $choice in $screen", choice.left >= screen.left && choice.right <= screen.right && choice.right > choice.left)
        }
        // none squeezed: a line's choices stand side by side
        val bits = listOf("24 bit", "16 bit", "32 bit").map { compose.onNodeWithText(it).getUnclippedBoundsInRoot().top }
        assertEquals(1, bits.distinct().size)
    }
}
