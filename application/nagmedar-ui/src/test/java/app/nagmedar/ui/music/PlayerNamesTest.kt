package app.nagmedar.ui.music

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.NoPlayerActions
import app.nagmedar.ui.SamplePlayerBar
import app.nagmedar.ui.components.InspectorState
import app.nagmedar.ui.playback.FakeQueue
import app.nagmedar.ui.shell.NavKind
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
 * 1.6.0: the side panel and the phone's full player: the artist and the album under each other where one line does not
 * hold them, each still a link of its own; the stars one target that opens the rating's window; the format alone, which
 * opens the signal path; no keys at the panel's foot, play's in its tooltip; the transport bar's seek row a finger high.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w400dp-h1000dp-mdpi-keysexposed-qwerty")
class PlayerNamesTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private val short = NowPlayingInfo("Neva Kâr", "Kadri Erdem", "Itrî", "FLAC 24/96", 498_000, playing = true, rating = 4, bitPerfect = true)
    private val long = short.copy(album = "Tuz ve Kül (10. Yıl Özel Baskısı, Yeniden Düzenlenmiş)")

    private fun panel(info: NowPlayingInfo?, input: InputMode) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = input) {
                Box(Modifier.width(376.dp).fillMaxHeight()) {
                    NowPlayingPanel(
                        info, { 0.4f }, null, FakeQueue.sample.drop(1), {}, {},
                        onRate = { calls += "rate" },
                        onSignalPath = { calls += "signal" },
                        onOpenArtist = { calls += "artist" },
                        onOpenAlbum = { calls += "album" },
                        transport = PanelTransport(shuffling = true, repeating = false, repeatOne = false, {}, {}, {}, {}, {}),
                        upNextFrom = 1,
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun top(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot().top.value

    @Test
    fun theArtistAndTheAlbumShareALineThatHoldsThem() {
        panel(short, InputMode.Touch)
        assertEquals(top("Kadri Erdem"), top("Itrî"), 0.5f)
    }

    @Test
    fun aLongAlbumGoesUnderTheArtistAndBothStayLinks() {
        panel(long, InputMode.Touch)
        // one line under the other, as close as lines are, though each is a finger's target
        assertEquals(20f, top(long.album!!) - top("Kadri Erdem"), 1f)
        val links = compose.onAllNodesWithTag("link")
        for (i in 0..1) assertTrue("a finger's target", links[i].getUnclippedBoundsInRoot().height >= 47.5.dp)
        // a finger in the middle of either's words opens it
        for (name in listOf("Kadri Erdem", long.album!!)) {
            compose.onNodeWithText(name, useUnmergedTree = true).performTouchInput { down(center); up() }
        }
        assertEquals(listOf("artist", "album"), calls)
    }

    @Test
    fun theStarsAreOneTargetThatOpensTheRating() {
        panel(short, InputMode.Touch)
        val stars = compose.onNodeWithTag("now-playing-rating")
        assertTrue("a finger's target", stars.getUnclippedBoundsInRoot().height >= 47.5.dp)
        stars.assertContentDescriptionEquals("Puan: 5 üzerinden 4")
        stars.performClick()
        assertEquals(listOf("rate"), calls)
    }

    @Test
    fun theFormatOpensTheSignalPath() {
        panel(short, InputMode.Touch)
        compose.onNodeWithText("Bit-perfect", useUnmergedTree = true).assertExists()
        val format = compose.onNodeWithTag("now-playing-format")
        assertTrue("a finger's target", format.getUnclippedBoundsInRoot().height >= 47.5.dp)
        format.performClick()
        assertEquals(listOf("signal"), calls)
    }

    /** From inside the panel the format turns it to its view "Sinyal yolu". */
    @Test
    fun aViewOfThePanelIsOpenedFromInsideIt() {
        val state = InspectorState(376f)
        val content = MusicInspectorContent(
            tags = {
                val open = LocalMusicPanelView.current!!
                NowPlayingPanel(short, { 0f }, null, emptyList(), {}, {}, onSignalPath = { open(InspectorTabs.SIGNAL) },
                    transport = PanelTransport(false, false, false, {}, {}, {}, {}, {}))
            },
            signal = { androidx.compose.material3.Text("USB DAC") },
            lyrics = {},
            queue = {},
        )
        compose.setContent { NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Pointer) { MusicInspectorPane(state, content, InspectorSubject(null)) } }
        compose.onNodeWithTag("now-playing-format").performClick()
        compose.waitForIdle()
        assertEquals(1, state.selectedTab)
        compose.onNodeWithText("USB DAC").assertExists()
    }

    @Test
    fun noKeysAtTheFootPlaysAreInItsTooltip() {
        panel(short, InputMode.Pointer)
        compose.onNodeWithText("Boşluk", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("10 saniye", useUnmergedTree = true).assertDoesNotExist()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("panel-play").performMouseInput { moveTo(center) }
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
        compose.onNodeWithText("Boşluk", useUnmergedTree = true).assertExists()
    }

    @Test
    fun nothingPlaysInAFewWords() {
        panel(null, InputMode.Touch)
        compose.onNodeWithText("Çalan bir şey yok").assertExists()
    }

    private fun seekRow(input: InputMode): Float {
        compose.setContent { NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = input) { SamplePlayerBar(NavKind.Sidebar, actions = NoPlayerActions) } }
        compose.waitForIdle()
        return compose.onNode(hasContentDescription("Parça konumu") and SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).getUnclippedBoundsInRoot().height.value
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
    fun byTouchTheTransportBarsSeekRowIsAFingersHeight() = assertEquals(48f, seekRow(InputMode.Touch), 0.5f)

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
    fun withAPointerItStaysSlim() = assertEquals(24f, seekRow(InputMode.Pointer), 0.5f)

    /** On the phone the format opens the signal path too. */
    @Test @Config(qualifiers = "tr-w384dp-h832dp-mdpi")
    fun thePhonesFormatOpensTheSignalPath() {
        val opened = mutableIntStateOf(0)
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                PhonePlayer(short, { 0.4f }, null, NoPlayerActions, {}, onSignalPath = { opened.intValue++ })
            }
        }
        val format = compose.onNodeWithTag("phone-format")
        assertTrue("a finger's target", format.getUnclippedBoundsInRoot().height >= 47.5.dp)
        format.performClick()
        assertEquals(1, opened.intValue)
    }
}
