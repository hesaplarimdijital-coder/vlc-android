package app.nagmedar.ui.audio

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.audio.SignalPath
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.videolan.tools.NAGMEDAR_MUSIC_ENGINE
import org.videolan.tools.NAGMEDAR_REPLAYGAIN_CLIP
import org.videolan.tools.NAGMEDAR_REPLAYGAIN_MODE
import org.videolan.tools.NAGMEDAR_REPLAYGAIN_TRACK

/** 1.6.0, Settings › Music without its paragraphs: what is a state stays on the page, and a row's words are written once. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w390dp-h844dp-hdpi")
class MusicSettingsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun path(sink: String, bitPerfect: Boolean, because: String) = SignalPath.parse(
        """{"state":1,"source":{"id":7,"url":"/a.flac","codec":"flac","container":"flac","rate":96000,"channels":2,"bits":24,"float":false,"duration_ms":3000,"bitrate":2110618},"output":{"sink":"$sink","rate":96000,"channels":2,"format":"s32","bits":32,"exclusive":true},"volume":1.0,"crossfade_ms":0,"replaygain":{"mode":"off","preamp_db":0,"gain_db":0,"tagged":false,"clipping_prevented":false},"tempo":1.0,"pitch":0,"balance":0,"mono":false,"dsp":[],"dsp_active":false,"dsp_level_db":0,"ab_side":"A","ab_gain_db":0,"bit_perfect":$bitPerfect,"not_bit_perfect_because":"$because"}""",
    )

    private fun show(signalPath: SignalPath?): SharedPreferences {
        val settings = compose.activity.getSharedPreferences("music-settings-test", Context.MODE_PRIVATE)
        settings.edit().clear().putBoolean(NAGMEDAR_MUSIC_ENGINE, true).putString(NAGMEDAR_REPLAYGAIN_MODE, NAGMEDAR_REPLAYGAIN_TRACK).commit()
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    MusicSection(engineAvailable = true, settings = settings, usbDacs = emptyList(), signalPath = signalPath, outputDevice = "Topping D90", onOpenEqualizer = {})
                }
            }
        }
        compose.waitForIdle()
        return settings
    }

    /** "Bit-perfect" is one of the outputs offered; under them it is what the output is now. */
    @Test
    fun thePageSaysThatTheOutputIsBitPerfect() {
        show(path("usb", bitPerfect = true, because = ""))
        compose.onNodeWithText("Şu an:", substring = true).assertExists()
        compose.onAllNodesWithText("Bit-perfect").assertCountEquals(2)
    }

    @Test
    fun whereItIsNotAndNobodyAskedForItNothingIsSaid() {
        show(path("aaudio", bitPerfect = false, because = "replaygain"))
        compose.onNodeWithText("Şu an:", substring = true).assertExists()
        compose.onAllNodesWithText("Bit-perfect").assertCountEquals(1)
        compose.onAllNodesWithText("Bit-perfect değil", substring = true).assertCountEquals(0)
    }

    @Test
    fun clippingIsNamedOnceAndItsSwitchSaysOnOrOff() {
        val settings = show(null)
        compose.onAllNodesWithText("Kırpılmayı önle").assertCountEquals(1)
        compose.onNode(hasText("Açık") and isToggleable()).performScrollTo().performClick()
        compose.waitForIdle()
        assertFalse(settings.getBoolean(NAGMEDAR_REPLAYGAIN_CLIP, true))
    }
}
