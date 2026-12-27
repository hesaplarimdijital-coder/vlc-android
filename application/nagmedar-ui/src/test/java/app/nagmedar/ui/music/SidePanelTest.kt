package app.nagmedar.ui.music

import app.nagmedar.ui.podcast.Chapter
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsDisplayed
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.components.InspectorState
import app.nagmedar.ui.components.LocalScreenCommands
import app.nagmedar.ui.components.ScreenCommands
import app.nagmedar.ui.playback.FakeQueue
import app.nagmedar.ui.playback.PlayingKind
import app.nagmedar.ui.playback.PlayingTransport
import app.nagmedar.ui.sleep.SleepTimer
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.videolan.medialibrary.MLServiceLocator
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.vlc.media.PlaylistManager

/**
 * 1.6.0: the side panel's transport in a panel dragged narrow (B1: repeat was squeezed out) and a podcast's; the volume
 * with a pointer alone (O7); its views' own buttons, Ctrl+L and "Tümü" (O5); the sleep timer in its menu and header (O7);
 * the strip of what plays under every view but "Şimdi çalıyor" (Y10).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w400dp-h1000dp-mdpi-keysexposed-qwerty")
class SidePanelTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private val track = NowPlayingInfo("Neva Kâr", "Kadri Erdem", "Itrî", "FLAC 24/96", 498_000, playing = true, rating = 4)
    private val episode = NowPlayingInfo(
        "117 · Son vapuru kaçıranlar", "Gece Kuşları", null, null, 3_720_000, playing = true,
        transport = PlayingTransport(PlayingKind.Episode),
    )
    private val transport = PanelTransport(
        shuffling = false, repeating = true, repeatOne = false,
        onTogglePlay = { calls += "play" }, onPrevious = { calls += "previous" }, onNext = { calls += "next" },
        onShuffle = { calls += "shuffle" }, onRepeat = { calls += "repeat" },
        onSkip = { calls += "skip $it" }, onSpeed = { calls += "speed $it" },
        volume = 70, onVolume = { calls += "volume $it" },
    )

    @After
    fun nothingPlays() {
        compose.runOnUiThread { PlaylistManager.currentPlayedMedia.value = null }
    }

    private fun panel(info: NowPlayingInfo, width: Dp = 376.dp, input: InputMode = InputMode.Touch) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = input) {
                Box(Modifier.width(width).fillMaxHeight()) {
                    NowPlayingPanel(info, { 0.4f }, null, FakeQueue.sample.drop(1), {}, {}, transport = transport, upNextFrom = 1, onQueue = { calls += "queue" })
                }
            }
        }
        compose.waitForIdle()
    }

    /** Every button of [tags] is whole inside a panel [width] wide, a finger's target, and none lies on another. */
    private fun allThere(width: Dp, tags: List<String>) {
        val bounds = tags.map { it to compose.onNodeWithTag(it).getUnclippedBoundsInRoot() }
        for ((tag, at) in bounds) {
            assertTrue("$tag is a target: $at", at.width >= 47.5.dp && at.height >= 47.5.dp)
            assertTrue("$tag is in the panel: $at", at.left >= 0.dp && at.right <= width)
        }
        for ((i, a) in bounds.withIndex()) for (b in bounds.drop(i + 1)) {
            val apart = a.second.right <= b.second.left + 0.5.dp || b.second.right <= a.second.left + 0.5.dp ||
                a.second.bottom <= b.second.top + 0.5.dp || b.second.bottom <= a.second.top + 0.5.dp
            assertTrue("${a.first} and ${b.first} lie on each other", apart)
        }
    }

    // ---------------------------------------------------------------- B1: the transport of a narrow panel

    @Test
    fun aNarrowPanelKeepsEveryButton() {
        panel(track, 255.dp)
        val tags = listOf("panel-shuffle", "panel-previous", "panel-play", "panel-next", "panel-repeat")
        allThere(255.dp, tags)
        tags.forEach { compose.onNodeWithTag(it).performClick() }
        assertEquals(listOf("shuffle", "previous", "play", "next", "repeat"), calls)
    }

    @Test
    fun aNarrowPanelKeepsAPodcastsToo() {
        panel(episode, 255.dp)
        allThere(255.dp, listOf("player-speed", "skip-back", "panel-play", "skip-forward", "player-sleep"))
    }

    @Test
    fun aStationHasPlayAloneInThePanelToo() {
        panel(track.copy(transport = PlayingTransport(PlayingKind.Station)))
        for (tag in listOf("panel-shuffle", "panel-previous", "panel-next", "panel-repeat")) compose.onNodeWithTag(tag).assertDoesNotExist()
        compose.onNodeWithTag("panel-play").performClick()
        assertEquals(listOf("play"), calls)
    }

    /** V2: between its two buttons the chapter's name has nearly all there is. */
    @Test
    fun aNarrowPanelsChapterHasTheRoomThereIs() {
        panel(episode.copy(chapters = listOf(Chapter(0, "İskelede bekleyenler"))), 255.dp)
        val name = compose.onNodeWithTag("chapter-name", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val back = compose.onNodeWithTag("chapter-previous").getUnclippedBoundsInRoot()
        val on = compose.onNodeWithTag("chapter-next").getUnclippedBoundsInRoot()
        assertTrue("$name between $back and $on", name.width >= on.left - back.right - 36.dp)
    }

    /** V4: the heading is whole on one line, or not there. */
    @Test
    fun aNarrowPanelGoesWithoutItsHeading() {
        play()
        pane(width = 255.dp)
        compose.onNodeWithText("Şimdi çalıyor").assertIsNotDisplayed()
        for (tag in listOf("inspector-open-lyrics", "inspector-open-queue", "inspector-menu")) compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    @Test
    fun aPanelOfItsUsualWidthHasItsHeading() {
        play()
        pane()
        compose.onNodeWithText("Şimdi çalıyor").assertIsDisplayed()
    }

    /** V6: the panel's heading says "Seçili parça"; of several, how many is still said here. */
    @Test
    fun oneSelectedTrackIsSaidOnce() {
        var selected by mutableIntStateOf(1)
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) { TrackInspector(MusicSamples.tracks.first(), selected, null, 0, null) }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("inspector-note").assertDoesNotExist()
        selected = 3
        compose.waitForIdle()
        compose.onNodeWithTag("inspector-note").assertExists()
    }

    @Test
    fun theDesignsPanelHasThemInOneRow() {
        panel(track)
        allThere(376.dp, listOf("panel-shuffle", "panel-previous", "panel-play", "panel-next", "panel-repeat"))
        compose.onNodeWithTag("panel-transport").getUnclippedBoundsInRoot().let { assertEquals(64f, it.height.value, 0.5f) }
    }

    // ---------------------------------------------------------------- what plays, the volume, the queue

    @Test
    fun aPodcastHasItsOwnButtons() {
        panel(episode)
        for (tag in listOf("panel-shuffle", "panel-previous", "panel-next", "panel-repeat")) compose.onNodeWithTag(tag).assertDoesNotExist()
        compose.onNodeWithTag("skip-back").performClick()
        compose.onNodeWithTag("skip-forward").performClick()
        assertEquals(listOf("skip -15", "skip 30"), calls)
    }

    @Test
    fun nextRestsAfterTheLastTrack() {
        panel(track.copy(transport = PlayingTransport(canNext = false)))
        compose.onNodeWithTag("panel-next").assertIsNotEnabled()
    }

    @Test
    fun aMouseHasTheVolumeAFingerHasNot() {
        panel(track, input = InputMode.Pointer)
        compose.onNodeWithTag("panel-volume").assertExists()
    }

    @Test
    fun byTouchTheTabletsKeysAreTheVolume() {
        panel(track, input = InputMode.Touch)
        compose.onNodeWithTag("panel-volume").assertDoesNotExist()
    }

    @Test
    fun theNextTracksHeadingLeadsToTheWholeQueue() {
        panel(track)
        compose.onNodeWithText("Tümü", useUnmergedTree = true).assertExists()
        val heading = compose.onNodeWithTag("panel-up-next")
        assertTrue(heading.getUnclippedBoundsInRoot().height >= 47.5.dp)
        heading.performClick()
        assertEquals(listOf("queue"), calls)
    }

    // ---------------------------------------------------------------- the panel's views

    private val state = InspectorState(376f)
    private val commands = ScreenCommands()
    private val timer = SleepTimer(target = { null }, scope = CoroutineScope(Job().apply { cancel() }), now = { 1_000_000L })
    private val content = MusicInspectorContent(
        tags = { Text("etiketler ${it.track?.title ?: "çalan"}") },
        signal = { Text("sinyal") },
        lyrics = { Text("sözler") },
        queue = { Text("sıra") },
        edit = { _, _ -> Text("düzenle") },
        strip = { onOpen -> PanelStrip(track, { 0.4f }, transport, onOpen, artwork = {}) },
    )

    private fun play() {
        val media = MLServiceLocator.getAbstractMediaWrapper(Uri.parse("file:///music/neva.flac")).apply { type = MediaWrapper.TYPE_AUDIO }
        compose.runOnUiThread { PlaylistManager.currentPlayedMedia.value = media }
    }

    private fun pane(subject: InspectorSubject = InspectorSubject(null), width: Dp = 376.dp) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                CompositionLocalProvider(LocalScreenCommands provides commands) {
                    Box(Modifier.width(width).fillMaxHeight()) { MusicInspectorPane(state, content, subject, timer) }
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun theLyricsAndTheQueueHaveTheirButtons() {
        pane()
        val lyrics = compose.onNodeWithTag("inspector-open-lyrics")
        lyrics.assertContentDescriptionEquals("Sözler").assertIsNotSelected().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("sözler").assertExists()
        lyrics.assertIsSelected()
        compose.onNodeWithTag("inspector-open-queue").assertContentDescriptionEquals("Sıra").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("sıra").assertExists()
        // pressed again: back on what plays
        compose.onNodeWithTag("inspector-open-queue").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("etiketler çalan").assertExists()
    }

    @Test
    fun aNarrowHeaderKeepsItsButtons() {
        pane(width = 255.dp)
        allThere(255.dp, listOf("inspector-open-lyrics", "inspector-open-queue", "inspector-menu"))
    }

    /** Ctrl+L while the panel is on screen; the window's own "Sıradaki" is asked for otherwise. */
    @Test
    fun ctrlLTurnsThePanelToTheQueueAndBack() {
        pane()
        assertTrue(compose.runOnIdle { commands.toggleQueue() })
        compose.waitForIdle()
        compose.onNodeWithText("sıra").assertExists()
        assertTrue(compose.runOnIdle { commands.toggleQueue() })
        compose.waitForIdle()
        compose.onNodeWithText("etiketler çalan").assertExists()
        assertFalse("no panel, no queue of its own", ScreenCommands().toggleQueue())
    }

    @Test
    fun theSleepTimerIsInTheMenuAndWhatIsLeftInTheHeader() {
        pane()
        compose.onNodeWithTag("inspector-status").assertDoesNotExist()
        compose.onNodeWithTag("inspector-menu").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Uyku zamanlayıcısı…").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("sleep-dialog").assertExists()
        compose.onNodeWithTag("sleep-start").performClick()
        compose.waitForIdle()
        val status = compose.onNodeWithTag("inspector-status")
        status.assertContentDescriptionEquals("Uyku zamanlayıcısı: 30:00")
        assertTrue(status.getUnclippedBoundsInRoot().height >= 47.5.dp)
        status.performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("sleep-dialog").assertExists()
    }

    @Test
    fun whatPlaysStaysUnderEveryViewButItsOwn() {
        play()
        pane()
        compose.onNodeWithTag("panel-strip").assertDoesNotExist()
        for (view in 1..4) {
            compose.runOnIdle { state.selectedTab = view }
            compose.waitForIdle()
            compose.onNodeWithTag("panel-strip").assertExists()
        }
        val strip = compose.onNodeWithTag("panel-strip").getUnclippedBoundsInRoot()
        assertEquals("64 dp", 64f, strip.height.value, 1f)
        assertEquals("at the panel's foot", 1000f, strip.bottom.value, 1f)
        allThere(376.dp, listOf("panel-strip-open", "panel-previous", "panel-play", "panel-next"))
        compose.onNodeWithTag("panel-previous").performClick()
        compose.onNodeWithTag("panel-play").performClick()
        compose.onNodeWithTag("panel-next").performClick()
        assertEquals(listOf("previous", "play", "next"), calls)
        // its name leads back
        compose.onNodeWithTag("panel-strip-open").performClick()
        compose.waitForIdle()
        assertEquals(0, state.selectedTab)
        compose.onNodeWithTag("panel-strip").assertDoesNotExist()
    }

    /** A track selected in the table has the panel's first view: what plays is not in sight there either. */
    @Test
    fun aSelectedTracksTagsHaveTheStripTooAndItAsksForWhatPlays() {
        play()
        pane(InspectorSubject(MusicSamples.tracks[1]))
        compose.onNodeWithText("etiketler Neva Kâr").assertExists()
        assertFalse(MusicPanelRequest.pending)
        compose.onNodeWithTag("panel-strip-open").performClick()
        compose.waitForIdle()
        assertTrue("the page lets go of its selection", MusicPanelRequest.pending)
        MusicPanelRequest.taken()
    }

    @Test
    fun aNarrowPanelsStripKeepsItsButtons() {
        play()
        compose.runOnUiThread { state.selectedTab = 2 }
        pane(width = 255.dp)
        allThere(255.dp, listOf("panel-previous", "panel-play", "panel-next"))
        assertTrue(compose.onNodeWithTag("panel-strip-open").getUnclippedBoundsInRoot().width >= 80.dp)
    }

    @Test
    fun withNothingPlayingThereIsNoStrip() {
        pane()
        compose.runOnIdle { state.selectedTab = 2 }
        compose.waitForIdle()
        compose.onNodeWithTag("panel-strip").assertDoesNotExist()
    }
}
