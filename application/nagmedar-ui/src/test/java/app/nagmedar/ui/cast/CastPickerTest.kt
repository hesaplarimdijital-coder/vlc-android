package app.nagmedar.ui.cast

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.network.LocalNetworkState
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
import androidx.compose.ui.input.InputMode as ComposeInputMode

/**
 * S-1302: the device picker: the devices found and this device, chosen by mouse, finger or
 * keyboard; the one cast to marked; what to check when nothing answers; what is not cast as it is.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
class CastPickerTest {

    @get:Rule
    val compose = createComposeRule()

    private val salon = CastDevice.of("Salon TV", "chromecast")
    private val kitchen = CastDevice.of("Mutfak", "stream_out_dlna")
    private val chosen = mutableListOf<CastDevice>()
    private var here = 0
    private var searchedAgain = 0
    private lateinit var inputModes: InputModeManager

    private var allowed = 0

    private fun show(
        view: CastPickerView,
        active: CastDevice? = null,
        notices: List<CastNotice> = emptyList(),
        access: LocalNetworkState = LocalNetworkState.Granted,
    ) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Pointer) {
                inputModes = LocalInputModeManager.current
                CastPickerSurface(
                    view = view,
                    active = active,
                    notices = notices,
                    onChoose = { chosen += it },
                    onThisDevice = { here++ },
                    onClose = {},
                    onSearchAgain = { searchedAgain++ },
                    access = access,
                    onAllowLocalNetwork = { allowed++ },
                )
            }
        }
        compose.waitForIdle()
    }

    private fun row(name: String) = compose.onNode(hasText(name) and hasClickAction())

    @Test
    fun aDeviceIsChosenAndThisDeviceTakesItBack() {
        show(CastPickerView.Devices(listOf(salon, kitchen), searching = true))
        compose.onNodeWithText("Chromecast").assertExists()
        compose.onNodeWithText("DLNA cihazı").assertExists()
        // 1.6.0: a bar alone says it is still looking; its words are for a screen reader
        compose.onNodeWithContentDescription("Cihazlar yanıt verdikçe görünür").assertExists()
        compose.onNodeWithText("Cihazlar yanıt verdikçe görünür").assertDoesNotExist()
        row("Bu cihaz").assertIsSelected()
        row("Mutfak").performClick()
        assertEquals(listOf(kitchen), chosen)
        row("Bu cihaz").performClick()
        assertEquals(1, here)
    }

    @Test
    fun theDeviceCastToIsMarked() {
        show(CastPickerView.Devices(listOf(salon, kitchen), searching = false), active = salon)
        row("Salon TV").assertIsSelected()
        row("Mutfak").assertIsNotSelected()
        row("Bu cihaz").assertIsNotSelected()
        compose.onNodeWithText("Yayınlanıyor · Chromecast").assertExists()
        compose.onNodeWithText("Yayın durur; burada sürer").assertExists()
    }

    @Test
    fun theKeyboardChoosesWithEnter() {
        show(CastPickerView.Devices(listOf(salon, kitchen), searching = false))
        // a hardware key takes the window out of touch mode; injected keys do not
        compose.runOnIdle { inputModes.requestInputMode(ComposeInputMode.Keyboard) }
        row("Salon TV").requestFocus()
        row("Salon TV").assertIsFocused()
        row("Salon TV").performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals(listOf(salon), chosen)
    }

    @Test
    fun searching() {
        show(CastPickerView.Searching)
        compose.onNodeWithText("Bu ağdaki cihazlar aranıyor…").assertExists()
        row("Bu cihaz").assertIsSelected()
    }

    @Test
    fun nothingFoundSaysWhatToCheck() {
        show(CastPickerView.Empty)
        compose.onNodeWithText("Cihaz bulunamadı").assertExists()
        compose.onNodeWithText("Yeniden ara").performClick()
        assertEquals(1, searchedAgain)
        // 1.6.0: what to check is asked for, by mouse, finger or keyboard, and put away again
        val tip = "Bu cihaz ve TV aynı Wi-Fi'de, misafir ağında değil."
        val why = compose.onNodeWithTag("cast-why")
        compose.onNodeWithText(tip).assertDoesNotExist()
        why.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand)).performClick()
        compose.onNodeWithText(tip).assertExists()
        compose.onNodeWithText("Bu ağdaki Chromecast", substring = true).assertExists()
        compose.runOnIdle { inputModes.requestInputMode(ComposeInputMode.Keyboard) }
        why.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse)).requestFocus()
        why.performKeyInput { pressKey(Key.Enter) }
        compose.onNodeWithText(tip).assertDoesNotExist()
    }

    /** 1.6.0: the devices first, one line under them for all that is not cast as it is. */
    @Test
    fun theDevicesComeFirstAndOneLineUnderThem() {
        show(CastPickerView.Devices(listOf(salon, kitchen), searching = false), notices = listOf(CastNotice.DsdAsPcm, CastNotice.EngineSettings))
        val note = compose.onNodeWithTag("cast-notice")
        assertTrue(note.fetchSemanticsNode().boundsInRoot.top >= row("Mutfak").fetchSemanticsNode().boundsInRoot.bottom)
        compose.onNodeWithText("DSD, PCM olarak gönderilir; DSP ve ReplayGain uygulanmaz.").assertExists()
    }

    @Test
    fun withoutTheLocalNetworkPermissionItSaysWhyAndAsks() {
        show(CastPickerView.NoPermission, access = LocalNetworkState.Denied)
        compose.onNodeWithTag("cast-permission").assertExists()
        compose.onNodeWithText("Yerel ağ izni kapalı").assertExists()
        // this device is still there to choose
        row("Bu cihaz").assertIsSelected()
        compose.onNodeWithText("İzin ver").performClick()
        assertEquals(1, allowed)
    }

    @Test
    fun onceAndroidNoLongerAsksTheSettingsOpen() {
        show(CastPickerView.NoPermission, access = LocalNetworkState.Blocked)
        compose.onNodeWithText("Ayarları aç").performClick()
        assertEquals(1, allowed)
    }

    @Test
    fun whatCannotBeCastIsSaid() {
        show(CastPickerView.Devices(listOf(salon), searching = false), notices = listOf(CastNotice.TrackerHere))
        compose.onNodeWithTag("cast-notice").assertExists()
        compose.onNodeWithText("Bu parça bir tracker modülü: yalnızca bu cihazda çalar. Ondan sonraki parçalar yayınlanır.").assertExists()
    }
}
