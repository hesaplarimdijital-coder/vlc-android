package app.nagmedar.ui.playback

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.NoPlayerActions
import app.nagmedar.ui.SamplePlayerBar
import app.nagmedar.ui.podcast.Chapter
import app.nagmedar.ui.samplePlayerInfo
import app.nagmedar.ui.shell.NavKind
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 1.6.0 (Y1, Y9): the buttons of what plays, the same rule on every bar: music's, a podcast's (its speed, back and
 * forward by seconds, the sleep timer), a station's (play alone); next cannot be pressed with nothing after the track.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlayingTransportTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private val actions = object : PlayerBarActions by NoPlayerActions {
        override fun next() {
            calls += "next"
        }

        override fun skip(seconds: Int) {
            calls += "skip $seconds"
        }

        override fun setSpeed(speed: Float) {
            calls += "speed $speed"
        }

        override fun openShow() {
            calls += "show"
        }
    }

    private val episode = samplePlayerInfo.copy(
        title = "117 · Son vapuru kaçıranlar",
        subtitle = "Gece Kuşları",
        lengthMs = 3_720_000,
        chapters = listOf(Chapter(0, "Açılış"), Chapter(900_000, "İskelede bekleyenler")),
        transport = PlayingTransport(PlayingKind.Episode, backSeconds = 10, forwardSeconds = 45, speed = 1.25f),
    )
    private val station = samplePlayerInfo.copy(title = "Gece Cazı", subtitle = "Canlı yayın", lengthMs = 0, transport = PlayingTransport(PlayingKind.Station))
    private val lastTrack = samplePlayerInfo.copy(transport = PlayingTransport(canNext = false))

    private fun bar(kind: NavKind, info: PlayerBarInfo, input: InputMode = InputMode.Touch) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = input) { Box(Modifier.fillMaxSize()) { SamplePlayerBar(kind, info, actions) } }
        }
        compose.waitForIdle()
    }

    private fun gone(vararg names: String) = names.forEach { compose.onNodeWithContentDescription(it).assertDoesNotExist() }

    private val musicsOwn = arrayOf("Karıştır", "Önceki parça", "Sonraki parça", "Tekrarla")

    @Test
    fun whatPlaysDecides() {
        assertEquals(PlayingKind.Track, PlayingKind.of(episode = false, live = false))
        assertEquals(PlayingKind.Station, PlayingKind.of(episode = false, live = true))
        // an episode streamed, its length not known yet, is no station
        assertEquals(PlayingKind.Episode, PlayingKind.of(episode = true, live = false))
        assertEquals(PlayingKind.Episode, PlayingKind.of(episode = true, live = true))
        // the steps the swipes ask for
        assertTrue(PlayingTransport().run { previous && next })
        assertTrue(PlayingTransport(canNext = false).run { previous && !next })
        assertFalse(PlayingTransport(PlayingKind.Episode).run { previous || next })
        assertFalse(PlayingTransport(PlayingKind.Station).run { previous || next })
        // the bars' "Canlı yayın" is the same decision
        assertTrue(station.live)
        assertFalse(episode.live || lastTrack.live)
    }

    @Test @Config(qualifiers = "tr-w384dp-h832dp-mdpi")
    fun thePhonesCardGoesOnByTheEpisodesSeconds() {
        bar(NavKind.BottomBar, episode)
        gone(*musicsOwn)
        compose.onNodeWithContentDescription("45 saniye ileri").performClick()
        assertEquals(listOf("skip 45"), calls)
    }

    @Test @Config(qualifiers = "tr-w384dp-h832dp-mdpi")
    fun thePhonesCardHasPlayAloneForAStation() {
        bar(NavKind.BottomBar, station)
        gone(*musicsOwn)
        compose.onNodeWithTag("mini-player-play").assertExists()
        compose.onNodeWithTag("skip-forward").assertDoesNotExist()
    }

    @Test @Config(qualifiers = "tr-w384dp-h832dp-mdpi")
    fun nextIsThereButNotToBePressedAfterTheLastTrack() {
        bar(NavKind.BottomBar, lastTrack)
        compose.onNodeWithContentDescription("Sonraki parça").assertIsNotEnabled().performClick()
        assertEquals(emptyList<String>(), calls)
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
    fun theTransportBarHasThePodcastsFive() {
        bar(NavKind.Sidebar, episode)
        gone(*musicsOwn)
        compose.onNodeWithTag("skip-back").assertContentDescriptionEquals("10 saniye geri").performClick()
        compose.onNodeWithTag("skip-forward").performClick()
        assertEquals(listOf("skip -10", "skip 45"), calls)
        // each a finger's target, the speed's and the moon's too
        for (tag in listOf("player-speed", "skip-back", "skip-forward", "player-sleep")) {
            val bounds = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            assertTrue(tag, bounds.width >= 47.5.dp && bounds.height >= 47.5.dp)
        }
        // by touch the chapters, the volume and the format pushed these two out of the bar
        for (last in listOf("Sıradaki", "Oynatıcıyı aç")) {
            val bounds = compose.onNode(hasContentDescription(last) and hasClickAction() and hasAnySibling(hasTestTag("chapter-buttons"))).getUnclippedBoundsInRoot()
            assertTrue("$last: $bounds", bounds.width >= 47.5.dp && bounds.right <= 1280.dp)
        }
        // the show's name leads to its page
        compose.onNodeWithText("Gece Kuşları", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("link").performClick()
        assertEquals("show", calls.last())
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
    fun theSpeedIsChosenFromTheShowsSpeeds() {
        bar(NavKind.Sidebar, episode)
        compose.onNodeWithTag("player-speed").assertContentDescriptionEquals("Hız: 1,25×").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("0,5×").assertExists()
        compose.onNodeWithText("1,75×").performClick()
        assertEquals(listOf("speed 1.75"), calls)
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
    fun theMoonOpensTheSleepTimer() {
        bar(NavKind.Sidebar, episode)
        compose.onNodeWithTag("player-sleep").assertContentDescriptionEquals("Uyku zamanlayıcısı").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("sleep-dialog").assertExists()
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun theTransportBarHasPlayAloneForAStation() {
        bar(NavKind.Sidebar, station, InputMode.Pointer)
        gone(*musicsOwn)
        compose.onNodeWithTag("play-pause").assertExists()
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun theTransportBarsNextRestsAfterTheLastTrack() {
        bar(NavKind.Sidebar, lastTrack, InputMode.Pointer)
        compose.onNodeWithContentDescription("Sonraki parça").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Önceki parça").assertIsEnabled()
        compose.onNodeWithContentDescription("Tekrarla").assertExists()
    }

    /** A rail's bar: back and forward always; the speed and the timer where it is wide. */
    @Test @Config(qualifiers = "tr-w600dp-h1000dp-mdpi")
    fun aNarrowRailsBarSkipsByTouch() {
        bar(NavKind.Rail, episode)
        gone(*musicsOwn)
        compose.onNodeWithTag("skip-back").assertExists()
        compose.onNodeWithTag("skip-forward").assertExists()
        compose.onNodeWithTag("player-speed").assertDoesNotExist()
    }

    @Test @Config(qualifiers = "tr-w840dp-h1000dp-mdpi")
    fun aWideRailsBarHasThemAll() {
        bar(NavKind.Rail, episode)
        for (tag in listOf("player-speed", "skip-back", "skip-forward", "player-sleep")) compose.onNodeWithTag(tag).assertExists()
    }

    @Test @Config(qualifiers = "tr-w840dp-h1000dp-mdpi")
    fun theRailsBarHasPlayAloneForAStation() {
        bar(NavKind.Rail, station)
        gone(*musicsOwn)
        compose.onNodeWithContentDescription("Duraklat").assertExists()
    }
}
