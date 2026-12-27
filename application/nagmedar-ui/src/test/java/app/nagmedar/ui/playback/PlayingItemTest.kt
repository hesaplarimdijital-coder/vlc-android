package app.nagmedar.ui.playback

import app.nagmedar.ui.shell.ShellNavigator
import app.nagmedar.ui.playback.QueuePanelState
import app.nagmedar.ui.input.DropTargets
import app.nagmedar.ui.components.ScreenCommands
import app.nagmedar.ui.components.rememberMenuBarState
import app.nagmedar.ui.components.rememberUndoBarState
import app.nagmedar.ui.WindowKeys
import app.nagmedar.ui.NagmedarPreferences
import app.nagmedar.ui.AppActions
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import android.view.KeyEvent
import org.robolectric.util.ReflectionHelpers
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.NoPlayerActions
import app.nagmedar.ui.SamplePlayerBar
import app.nagmedar.ui.playback.ServiceBench.Companion.says
import app.nagmedar.ui.radio.FakeLibrary
import app.nagmedar.ui.radio.PlaylistStation
import app.nagmedar.ui.radio.RadioSession
import app.nagmedar.ui.radio.Station
import app.nagmedar.ui.radio.StationStream
import app.nagmedar.ui.shell.Destination
import app.nagmedar.ui.shell.NavKind
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.videolan.medialibrary.interfaces.media.MediaWrapper

/** 1.6.0: the players follow what plays while it plays: a station's songs, a title, a length found late, the queue, the volume. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlayingItemTest {

    @get:Rule(order = 0)
    val bench = ServiceBench()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    /** The owner's list: names by address. */
    private val names = mutableMapOf<String, String>()
    private lateinit var source: (Context, String) -> Flow<String?>

    @Before
    fun pretendList() {
        source = StationNames.source
        StationNames.source = { _, address -> flowOf(names[address]) }
    }

    @After
    fun giveListBack() {
        StationNames.source = source
        if (PlayerLinks.show) PlayerLinks.showTaken()
    }

    private fun bar(kind: NavKind, media: MediaWrapper) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                Box(Modifier.fillMaxSize()) { SamplePlayerBar(kind, rememberPlayerBarInfo(media, playing = true), NoPlayerActions) }
            }
        }
        compose.waitForIdle()
    }

    private fun report() {
        compose.runOnUiThread { bench.report() }
        compose.waitForIdle()
    }

    private fun shows(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).assertExists()

    private fun gone(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).assertDoesNotExist()

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
    fun theBarFollowsAStationsSongs() {
        val media = ServiceBench.media("https://radio.example.org/caz", MediaWrapper.TYPE_STREAM, "Gece Cazı")
        bench.queue(media)
        bar(NavKind.Sidebar, media)
        shows("Gece Cazı")
        media.says("Bill Evans - Waltz for Debby")
        report()
        shows("Waltz for Debby")
        shows("Bill Evans · Gece Cazı")
        media.says("Chet Baker - Almost Blue")
        report()
        shows("Almost Blue")
        gone("Waltz for Debby")
        // between the songs
        media.says(null)
        report()
        shows("Gece Cazı")
    }

    @Test @Config(qualifiers = "tr-w384dp-h832dp-mdpi")
    fun thePhonesCardFollowsThemToo() {
        val media = ServiceBench.media("https://radio.example.org/kart", MediaWrapper.TYPE_STREAM, "Gece Cazı")
        bench.queue(media)
        bar(NavKind.BottomBar, media)
        media.says("Bill Evans - Waltz for Debby")
        report()
        shows("Waltz for Debby")
    }

    @Test
    fun theSongIsReadFromTheQueuesOwnObject() {
        // the medialibrary's object took the place of the one the players were given: equal by its address
        val given = ServiceBench.media("https://radio.example.org/es", MediaWrapper.TYPE_STREAM, "Gece Cazı")
        val queued = ServiceBench.media("https://radio.example.org/es", MediaWrapper.TYPE_STREAM, "Gece Cazı")
        bench.queue(queued)
        queued.says("Bill Evans - Waltz for Debby")
        assertEquals("Bill Evans - Waltz for Debby", PlayingItem.of(bench.service, given).nowPlaying)
        // another one's words are not this one's
        val other = ServiceBench.media("file:///music/a.flac", MediaWrapper.TYPE_AUDIO, "Neva")
        assertEquals("Neva", PlayingItem.of(bench.service, other).title)
    }

    /** N7: until it is open the engine still has the length of what played before. */
    @Test
    fun aTrackThatOpensDoesNotShowTheLastOnesLength() {
        val media = ServiceBench.media("http://nas.example.org/album/3.flac", MediaWrapper.TYPE_AUDIO)
        bench.queue(media)
        bench.engine.lengthMs = 240_000
        ReflectionHelpers.setField(bench.manager, "opening", true)
        assertEquals(0L, PlayingItem.of(bench.service, media).lengthMs)
        ReflectionHelpers.setField(bench.manager, "opening", false)
        assertEquals(240_000L, PlayingItem.of(bench.service, media).lengthMs)
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
    fun aTrackOfTheNetworkHasItsButtonsAndThenItsLength() {
        val media = ServiceBench.media("http://nas.example.org/album/1.flac", MediaWrapper.TYPE_AUDIO, "Bir")
        bench.queue(media, ServiceBench.media("http://nas.example.org/album/2.flac", MediaWrapper.TYPE_AUDIO, "İki"))
        bar(NavKind.Sidebar, media)
        for (button in listOf("Karıştır", "Önceki parça", "Sonraki parça", "Tekrarla")) compose.onNodeWithContentDescription(button).assertExists()
        compose.onNodeWithContentDescription("Sonraki parça").assertIsEnabled()
        bench.engine.lengthMs = 240_000
        report()
        compose.onNodeWithTag("bar-live").assertDoesNotExist()
        // the title its tags give it once it is open
        media.title = "Birinci"
        report()
        shows("Birinci")
    }

    @Test
    fun aStreamInAQueueKeepsTheQueuesSteps() {
        val media = ServiceBench.media("https://radio.example.org/bir", MediaWrapper.TYPE_STREAM)
        bench.queue(media)
        lateinit var seen: PlayingTransport
        compose.setContent { seen = rememberPlayingTransport(media) }
        compose.waitForIdle()
        assertEquals("alone", PlayingKind.Station, seen.kind)
        // another is put after it while it plays
        compose.runOnUiThread { bench.queue(media, ServiceBench.media("https://radio.example.org/iki", MediaWrapper.TYPE_STREAM)) }
        report()
        assertEquals(PlayingKind.Track, seen.kind)
        assertTrue(seen.previous && seen.next)
        assertTrue("still on the air: no seek bar", seen.live)
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
    fun theOwnersNameForTheStationWins() {
        val address = "https://radio.example.org/benim"
        names[address] = "Benim cazım"
        val media = ServiceBench.media(address, MediaWrapper.TYPE_STREAM, "JAZZ 24/7 128k AAC")
        bench.queue(media)
        bar(NavKind.Sidebar, media)
        shows("Benim cazım")
        gone("JAZZ 24/7 128k AAC")
        media.says("Bill Evans - Waltz for Debby")
        report()
        shows("Bill Evans · Benim cazım")
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
    fun aStationNotKeptHasTheNameItWasStartedWith() {
        val address = "https://radio.example.org/yeni"
        RadioSession.started(StationStream(Station(uuid = "u", name = "Açık Radyo", streamUrl = address), address))
        val media = ServiceBench.media(address, MediaWrapper.TYPE_STREAM, "stream title")
        bench.queue(media)
        bar(NavKind.Sidebar, media)
        shows("Açık Radyo")
    }

    @Test
    fun theImportedNameComesFirst() = runBlocking {
        val library = FakeLibrary()
        val address = "https://radio.example.org/liste"
        assertNull(StationNames.kept(library, address).first())
        library.played(Station(uuid = "u", name = "JAZZ FM", streamUrl = address), 1L)
        assertEquals("JAZZ FM", StationNames.kept(library, address).first())
        library.import(listOf(PlaylistStation(name = "Benim cazım", url = address)))
        assertEquals("Benim cazım", StationNames.kept(library, address).first())
        assertNull(StationNames.kept(library, "https://radio.example.org/baska").first())
    }

    @Test
    fun theVolumeFollowsTheKeys() {
        bench.queue(ServiceBench.media("file:///music/a.flac", MediaWrapper.TYPE_AUDIO, lengthMs = 240_000))
        var seen: Int? = null
        compose.setContent { seen = rememberUserVolume() }
        compose.waitForIdle()
        assertEquals(100, seen)
        // as Ctrl+↓ and the mute key set it
        for (level in listOf(95, 0, 95)) {
            compose.runOnUiThread { bench.service.setUserVolume(level) }
            compose.waitForIdle()
            assertEquals(level, seen)
        }
    }

    @Test @Config(qualifiers = "tr")
    fun theSpeakerBringsBackTheVolumeTheKeysSet() {
        var volume by mutableIntStateOf(70)
        val sent = mutableListOf<Int>()
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Pointer) {
                // side by side, as in the bar: over each other the slider would take the click
                Row {
                    VolumeControl(volume, {
                        sent += it
                        volume = it
                    })
                }
            }
        }
        volume = 40
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        // muted with the key: the speaker says so, and one click brings the sound back
        volume = 0
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Sesi aç").performClick()
        compose.waitForIdle()
        assertEquals(listOf(40), sent)
    }

    /** N5: Alt+→ held steps at its pace, pressed again and again it adds up. */
    @Test
    fun aHeldSeekKeyStepsAtItsPace() {
        bench.queue(ServiceBench.media("file:///music/uzun.flac", MediaWrapper.TYPE_AUDIO, lengthMs = 3_000_000))
        bench.engine.lengthMs = 3_000_000
        lateinit var actions: AppActions
        compose.setContent {
            val context = LocalContext.current
            val nav = rememberNavController()
            val undo = rememberUndoBarState()
            val menuBar = rememberMenuBarState()
            actions = remember {
                val prefs = NagmedarPreferences(context.getSharedPreferences("nagmedar-held-key", Context.MODE_PRIVATE))
                AppActions(context, prefs, ShellNavigator(nav), undo, menuBar, ScreenCommands(), DropTargets(), QueuePanelState(), {}, {}, {})
            }
        }
        compose.waitForIdle()
        val keys = WindowKeys({ actions }, { false })
        fun down(repeat: Int, at: Long) = compose.runOnUiThread {
            keys.beforeViews(KeyEvent(1_000, at, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, repeat, KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON), rtl = false)
        }
        repeat(3) { assertTrue(down(0, 1_000L + it * 80L)) }
        assertEquals("three presses", listOf(10_000L, 20_000L, 30_000L), bench.engine.seeks)
        bench.engine.seeks.clear()
        // a second of repeats, twenty of them
        for (i in 1..20) assertTrue("used up, not the views'", down(i, 1_500L + i * 50L))
        assertTrue("${bench.engine.seeks}", bench.engine.seeks.size in 3..5)
    }

    @Test
    fun aWindowMadeWideOpensAnEpisodesShow() {
        var panel = 0
        PlayerLinks.openWide(Destination.Podcasts) { panel++ }
        assertTrue(PlayerLinks.show)
        assertEquals(0, panel)
        PlayerLinks.showTaken()
        PlayerLinks.openWide(Destination.Music) { panel++ }
        assertFalse(PlayerLinks.show)
        assertEquals(1, panel)
    }
}
