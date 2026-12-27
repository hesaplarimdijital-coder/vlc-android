package app.nagmedar.ui.audio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import androidx.activity.ComponentActivity
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.InputMode as ComposeInputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.audio.DspSettings
import app.nagmedar.audio.GraphicPresets
import app.nagmedar.audio.HeadphoneProfile
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.videolan.tools.NAGMEDAR_DSP
import org.videolan.tools.NAGMEDAR_DSP_PROFILES

/** S-906: what the equaliser's controls write for the engine. */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w1280dp-h1700dp-mdpi-keysexposed-qwerty")
class EqualizerScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var settings: SharedPreferences
    private lateinit var inputModes: InputModeManager

    private val written: DspSettings get() = DspSettings.fromJson(settings.getString(NAGMEDAR_DSP, null))

    @Before
    fun show() {
        settings = compose.activity.getSharedPreferences("eq-test", Context.MODE_PRIVATE)
        settings.edit().clear().apply()
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Pointer) {
                inputModes = LocalInputModeManager.current
                EqualizerScreen(state = rememberEqualizerState(settings), meter = null)
            }
        }
        compose.waitForIdle()
    }

    /** 1.6.0: a closed section's line, which opens it. */
    private fun section(title: String) = compose.onNode(hasText(title) and hasClickAction())

    private fun top(node: SemanticsNodeInteraction) = node.fetchSemanticsNode().boundsInRoot.top

    /** 1.6.0: the preset and the graphic equaliser come first; the finer parts come closed, without a paragraph. */
    @Test
    fun thePresetAndTheGraphicEqualiserComeFirst() {
        val preset = top(compose.onNode(hasContentDescription("Ön ayar")))
        val graphic = top(compose.onNode(hasText("Grafik ekolayzer") and hasClickAction()))
        val response = top(compose.onNodeWithText("Frekans yanıtı"))
        assertTrue(preset < graphic && graphic < response)
        listOf("Parametrik ekolayzer", "Kulaklık profili", "Sınırlayıcı").forEach { section(it).assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand)) }
        listOf("Bant ekle", "Yapıştır", "Eşik").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
        listOf("Tüm zincir", "Zincirin en büyük", "Yirmi yarım", "Kendi bantlarınız").forEach { compose.onNodeWithText(it, substring = true).assertDoesNotExist() }
    }

    /** 1.6.0: a closed section says what it is set to, works its switch, and opens and closes in place, by keyboard too. */
    @Test
    fun aSectionOpensAndCloses() {
        val limiter = section("Sınırlayıcı")
        compose.onNodeWithText("−1 dBFS").assertExists()
        compose.onNode(hasContentDescription("Sınırlayıcı") and isToggleable()).performClick()
        compose.waitForIdle()
        assertTrue(written.limiterEnabled)
        compose.onNodeWithText("Eşik").assertDoesNotExist()
        // a hardware key takes the window out of touch mode; injected keys do not
        compose.runOnIdle { inputModes.requestInputMode(ComposeInputMode.Keyboard) }
        limiter.requestFocus()
        limiter.performKeyInput { pressKey(Key.Enter) }
        compose.onNodeWithText("Eşik").assertExists()
        limiter.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
        limiter.performClick()
        compose.onNodeWithText("Eşik").assertDoesNotExist()
    }

    /** 1.6.0: what a card explains is behind its ⓘ. */
    @Test
    fun theExplanationIsBehindTheInfoButton() {
        val info = compose.onNode(hasContentDescription("Grafik ekolayzer: açıklama") and hasClickAction())
        info.performClick()
        compose.onNodeWithText("Yirmi yarım oktav bant", substring = true).assertExists()
        info.performClick()
        compose.onNodeWithText("Yirmi yarım oktav bant", substring = true).assertDoesNotExist()
    }

    /** 1.6.0: turned on with nothing in it, a section opens where a band is added. */
    @Test
    fun anEmptySectionTurnedOnOpens() {
        compose.onNode(hasContentDescription("Parametrik ekolayzer") and isToggleable()).performClick()
        compose.waitForIdle()
        assertTrue(written.parametricEnabled)
        compose.onNodeWithText("Henüz bant yok.").assertExists()
    }

    @Test
    fun aGraphicBandMoves() {
        // the graphic EQ is off at first: its switch turns it on
        compose.onNode(hasText("Grafik ekolayzer") and hasClickAction()).performScrollTo().performClick()
        compose.onNode(hasContentDescription("1,6 kHz bandı")).performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.75f) }
        compose.waitForIdle()
        val dsp = written
        assertTrue(dsp.graphicEnabled)
        assertEquals(6.0, dsp.graphicDb[12], 0.0)
    }

    @Test
    fun vlcsPresetsAndTheBypass() {
        compose.onNode(hasContentDescription("Ön ayar")).performClick()
        compose.onNodeWithText("Rock").performClick()
        compose.waitForIdle()
        assertEquals(GraphicPresets.bands("rock"), written.graphicDb)
        assertTrue(written.graphicEnabled)
        compose.onNode(hasText("Zinciri atla") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertTrue(written.bypass)
        compose.onNodeWithText("Zincir atlandı: ayarları saklanıyor, müzik olduğu gibi çalıyor.").assertExists()
    }

    @Test
    fun aBandIsAddedAndRemoved() {
        section("Parametrik ekolayzer").performScrollTo().performClick()
        compose.onNode(hasText("Bant ekle") and hasClickAction()).performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(1, written.parametric.size)
        assertTrue(written.parametricEnabled)
        compose.onNode(hasContentDescription("Bandı kaldır")).performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(0, written.parametric.size)
    }

    @Test
    fun aProfileIsPasted() {
        val text = "Preamp: -6.4 dB\nFilter 1: ON PK Fc 105 Hz Gain -3.2 dB Q 0.70\nFilter 2: ON HSC Fc 10000 Hz Gain 2.0 dB Q 0.70\n"
        val clipboard = compose.activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("AutoEq", text))
        section("Kulaklık profili").performScrollTo().performClick()
        compose.onNode(hasText("Yapıştır") and hasClickAction()).performScrollTo().performClick()
        compose.waitForIdle()
        val dsp = written
        assertTrue(dsp.profileEnabled)
        assertEquals("Yapıştırılan profil", dsp.profileName)
        assertEquals(-6.4, dsp.profilePreampDb, 0.0)
        assertEquals(2, dsp.profile.size)
        assertEquals(listOf("Yapıştırılan profil"), HeadphoneProfile.listFromJson(settings.getString(NAGMEDAR_DSP_PROFILES, null)).map { it.name })
        // removed: forgotten and out of the chain
        compose.onNode(hasContentDescription("Profili kaldır")).performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(false, written.profileEnabled)
        assertTrue(HeadphoneProfile.listFromJson(settings.getString(NAGMEDAR_DSP_PROFILES, null)).isEmpty())
    }

    private fun bounds(node: SemanticsNodeInteraction) = node.getUnclippedBoundsInRoot()

    private val sliders = listOf("Frekans", "Kazanç", "Q")

    private fun openABand() {
        section("Parametrik ekolayzer").performClick()
        compose.onNodeWithText("Bant ekle").performClick()
        compose.waitForIdle()
    }

    /** 1.6.0: in a narrow column (beside the chain here, on a phone) a band's sliders are one width, the card's. */
    @Test
    fun aNarrowCardsSlidersFillIt() {
        openABand()
        val all = sliders.map { bounds(compose.onNode(hasContentDescription(it))) }
        assertEquals(1, all.map { it.left }.distinct().size)
        assertEquals(1, all.map { it.right }.distinct().size)
        assertTrue("one under the other", all.zipWithNext().all { (a, b) -> a.bottom <= b.top })
        section("Sınırlayıcı").performClick()
        val limiter = listOf("Eşik", "Bırakma", "Önden bakış").map { bounds(compose.onNode(hasContentDescription(it))) }
        assertEquals(1, limiter.map { it.right }.distinct().size)
        // the band's box is 8 dp inside the card's column, the limiter's sliders are not
        assertEquals(all[0].right.value + 8, limiter[0].right.value, 1f)
    }

    /** Where there is room they stand side by side, as before. */
    @Test @Config(qualifiers = "tr-w800dp-h1700dp-mdpi-keysexposed-qwerty")
    fun aWideCardsSlidersStandSideBySide() {
        openABand()
        val all = sliders.map { bounds(compose.onNode(hasContentDescription(it))) }
        assertEquals(1, all.map { it.top }.distinct().size)
        assertTrue(all.zipWithNext().all { (a, b) -> a.right < b.left })
    }

    /** 1.6.0: an open card's ⓘ over the closed sections' arrows, which end 32 dp after the line that opens them. */
    @Test @Config(qualifiers = "tr-w800dp-h1700dp-mdpi-keysexposed-qwerty")
    fun theInfoSignsAndTheArrowsAreOneColumn() {
        val arrow = bounds(section("Sınırlayıcı")).right + 32.dp - 8.dp
        val info = bounds(compose.onNode(hasContentDescription("Grafik ekolayzer: açıklama") and hasClickAction()))
        assertEquals(arrow.value, ((info.left + info.right) / 2).value, 1f)
    }
}
