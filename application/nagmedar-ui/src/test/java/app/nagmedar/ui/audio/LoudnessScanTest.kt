package app.nagmedar.ui.audio

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.videolan.tools.NAGMEDAR_MUSIC_ENGINE
import org.videolan.vlc.media.ReplayGainScan

/** 1.6.0: the loudness scan writes into the music files: its line in Settings › Music says so before it is started. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LoudnessScanTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show() {
        val settings = compose.activity.getSharedPreferences("loudness-scan-test", Context.MODE_PRIVATE)
        settings.edit().clear().putBoolean(NAGMEDAR_MUSIC_ENGINE, true).apply()
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                MusicSection(
                    engineAvailable = true, settings = settings, usbDacs = emptyList(), signalPath = null, outputDevice = null,
                    scan = ReplayGainScan.Progress(), onOpenEqualizer = {},
                )
            }
        }
        compose.waitForIdle()
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun theLineSaysThatTheFilesAreWritten() {
        show()
        compose.onNodeWithText("Kütüphaneyi tara").assertExists()
        compose.onNodeWithText("Dosyalara ReplayGain etiketi yazar").assertExists()
        // the rest is still behind the ⓘ
        compose.onNode(hasText("Her albümü ölçer", substring = true)).assertDoesNotExist()
        compose.onNodeWithContentDescription("Gürlük taraması: açıklama").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNode(hasText("Her albümü ölçer", substring = true)).assertExists()
    }

    @Test @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun inEnglishToo() {
        show()
        compose.onNodeWithText("Writes ReplayGain tags to the files").assertExists()
    }
}
