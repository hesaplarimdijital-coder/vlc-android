package app.nagmedar.ui.screenshots

import app.nagmedar.ui.sleep.Sleep
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.NoPlayerActions
import app.nagmedar.ui.TestShell
import app.nagmedar.ui.components.InspectorState
import app.nagmedar.ui.lyrics.LyricsLoad
import app.nagmedar.ui.lyrics.LyricsPane
import app.nagmedar.ui.lyrics.LyricsSamples
import app.nagmedar.ui.music.InspectorSubject
import app.nagmedar.ui.music.MusicInspectorContent
import app.nagmedar.ui.music.MusicInspectorPane
import app.nagmedar.ui.music.MusicSamples
import app.nagmedar.ui.music.NowPlayingInfo
import app.nagmedar.ui.music.NowPlayingPanel
import app.nagmedar.ui.music.PanelStrip
import app.nagmedar.ui.music.PanelTransport
import app.nagmedar.ui.music.PhonePlayer
import app.nagmedar.ui.playback.Artwork
import app.nagmedar.ui.playback.FakeQueue
import app.nagmedar.ui.playback.PlayFrom
import app.nagmedar.ui.playback.PlaySource
import app.nagmedar.ui.playback.PlayingKind
import app.nagmedar.ui.playback.PlayingTransport
import app.nagmedar.ui.playback.QueuePanel
import app.nagmedar.ui.podcast.Chapter
import app.nagmedar.ui.samplePlayerInfo
import app.nagmedar.ui.shell.Destination
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.sleep.SleepTimer
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.videolan.medialibrary.MLServiceLocator
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.vlc.media.PlaylistManager

/**
 * 1.6.0: the players' buttons by what plays: a podcast in the phone's player and the bars, a station, the last track of a
 * queue; the side panel with its views' buttons, its strip of what plays, the sleep timer's rest in its header, dragged
 * as narrow as it goes.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlayerControlsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @After
    fun nothingPlays() {
        compose.runOnUiThread { PlaylistManager.currentPlayedMedia.value = null }
    }

    private fun capture(name: String, theme: ThemeMode, input: InputMode, content: @Composable () -> Unit) {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = theme, inputMode = input) {
                Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) { content() }
            }
        }
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save(name, bitmap)
    }

    private val chapters = listOf(
        Chapter(0, "Açılış"), Chapter(480_000, "Son vapur"), Chapter(1_300_000, "İskelede bekleyenler"), Chapter(2_100_000, "Dinleyici mektupları"),
    )
    private val podcast = PlayingTransport(PlayingKind.Episode)
    private val episode = NowPlayingInfo(
        "117 · Son vapuru kaçıranlar", "Gece Kuşları", null, "MP3 128", 3_720_000, playing = true, chapters = chapters, transport = podcast,
    )
    private val track = NowPlayingInfo(
        "Sabaha Kadar (Canlı, Kadıköy Sahnesi 2019)", "Ada Karan", "Tuz ve Kül (10. Yıl Özel Baskısı, Yeniden Düzenlenmiş)", "FLAC 24/96", 258_000,
        playing = true, rating = 4, bitPerfect = true,
    )
    private val bar = samplePlayerInfo.copy(
        title = "117 · Son vapuru kaçıranlar", subtitle = "Gece Kuşları", album = null, format = "MP3 128", lengthMs = 3_720_000, chapters = chapters, transport = podcast,
    )

    // ---------------------------------------------------------------- the phone's full player

    @Composable
    private fun Player(info: NowPlayingInfo, from: PlaySource) {
        val music = info.transport.kind != PlayingKind.Episode
        PhonePlayer(
            info = info,
            progress = { 0.38f },
            waveform = MusicSamples.waveform.takeIf { music },
            actions = NoPlayerActions,
            onClose = {},
            artwork = { size -> Artwork(null, size, corner = NagTheme.dimens.radiusCard, video = false) },
            tint = Color(0xFFB93E2B),
            canCast = true,
            from = from,
            onOpenFrom = {},
            lyrics = if (music) ({}) else null,
            onLyricsShown = {},
            onOpenArtist = {},
            onNotes = {},
            onOpenAlbum = {},
            onAddToPlaylist = if (music) ({}) else null,
            onShare = {},
            onSignalPath = {},
            onEqualizer = {},
        )
    }

    private val show = PlaySource(PlayFrom.Podcast, "Gece Kuşları")

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun podcastPhone() = capture("player-podcast-phone-dark", ThemeMode.Dark, InputMode.Touch) { Player(episode, show) }

    /** A speed of its own, other seconds, a small phone. */
    @Test @Config(qualifiers = "en-w320dp-h640dp-xhdpi")
    fun podcastSmallPhone() = capture("player-podcast-phone-small-light-en", ThemeMode.Light, InputMode.Touch) {
        Player(episode.copy(playing = false, transport = podcast.copy(backSeconds = 10, forwardSeconds = 45, speed = 1.75f)), show)
    }

    @Test @Config(qualifiers = "tr-w832dp-h384dp-land-xhdpi")
    fun podcastSideways() = capture("player-podcast-phone-landscape-dark", ThemeMode.Dark, InputMode.Touch) { Player(episode, show) }

    /** D3, Y1: the lyrics beside the cast button and the queue; the last track of its queue: next is faint. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun lastTrackPhone() = capture("player-last-track-phone-dark", ThemeMode.Dark, InputMode.Touch) {
        Player(track.copy(transport = PlayingTransport(canNext = false)), PlaySource(PlayFrom.Album, track.album!!))
    }

    /** V1: all the bottom row can hold on the owner's phone: the format whole, the buttons under it. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun sleepingPhone() {
        Sleep.timer.start(30, atTrackEnd = false, fade = false)
        try {
            capture("player-sleep-phone-dark", ThemeMode.Dark, InputMode.Touch) { Player(track, PlaySource(PlayFrom.Album, track.album!!)) }
        } finally {
            Sleep.timer.cancel()
        }
    }

    // ---------------------------------------------------------------- the bars

    @Test @Config(qualifiers = "tr-w384dp-h832dp-xhdpi")
    fun podcastCard() = capture("player-bar-podcast-phone-light", ThemeMode.Light, InputMode.Touch) {
        TestShell(WidthClass.Compact, startDestination = Destination.Podcasts, playerInfo = bar)
    }

    @Test @Config(qualifiers = "tr-w924dp-h1480dp-mdpi")
    fun podcastRail() = capture("player-bar-podcast-tablet-portrait-dark", ThemeMode.Dark, InputMode.Touch) {
        TestShell(WidthClass.Expanded, startDestination = Destination.Podcasts, playerInfo = bar, floatingPlayer = true)
    }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun podcastTablet() = capture("player-bar-podcast-tablet-light", ThemeMode.Light, InputMode.Touch) {
        TestShell(WidthClass.Large, startDestination = Destination.Podcasts, playerInfo = bar, floatingPlayer = true)
    }

    @Test @Config(qualifiers = "en-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun podcastDex() = capture("player-bar-podcast-dex-dark-en", ThemeMode.Dark, InputMode.Pointer) {
        TestShell(WidthClass.Large, startDestination = Destination.Podcasts, playerInfo = bar, floatingPlayer = true)
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun stationDex() = capture("player-bar-station-dex-light", ThemeMode.Light, InputMode.Pointer) {
        TestShell(
            WidthClass.Large, startDestination = Destination.Radio, floatingPlayer = true,
            playerInfo = samplePlayerInfo.copy(title = "Waltz for Debby", subtitle = "Bill Evans Trio · Gece Cazı", lengthMs = 0L, format = "AAC 128", transport = PlayingTransport(PlayingKind.Station)),
        )
    }

    // ---------------------------------------------------------------- the side panel

    private val buttons = PanelTransport(shuffling = true, repeating = false, repeatOne = false, {}, {}, {}, {}, {}, volume = 70)

    /** The timer as it is 19 seconds after it was set for 30 minutes; its coroutines never run. */
    private val timer = SleepTimer(target = { null }, scope = CoroutineScope(Job().apply { cancel() }), now = { time })
    private var time = 0L

    private fun content(info: NowPlayingInfo) = MusicInspectorContent(
        tags = {
            NowPlayingPanel(
                info = info, progress = { 0.4f }, waveform = MusicSamples.waveform,
                upNext = if (info.transport.kind == PlayingKind.Episode) emptyList() else FakeQueue.sample.drop(1),
                onSeek = {}, onPlayUpNext = {},
                artwork = { size -> Artwork(null, size, corner = 8.dp, video = false) },
                onRate = {}, onSignalPath = {}, onOpenArtist = {}, onOpenAlbum = {},
                transport = buttons, upNextFrom = 1, onQueue = {},
            )
        },
        signal = {},
        lyrics = {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                LyricsPane(LyricsLoad.Found(LyricsSamples.track, LyricsSamples.synced), timeMs = { 18_500L }, onSeek = {}, onDelay = {}, modifier = Modifier.fillMaxSize(), onFullScreen = {})
            }
        },
        queue = {
            val queue = FakeQueue(FakeQueue.sample, current = 0)
            QueuePanel(queue.entries, queue.current, queue, onClose = null, modifier = Modifier.fillMaxSize(), background = NagTheme.colors.surface)
        },
        strip = { onOpen -> PanelStrip(info, { 0.4f }, buttons, onOpen, artwork = { size -> Artwork(null, size, corner = 8.dp, video = false) }) },
    )

    private fun panel(name: String, theme: ThemeMode, input: InputMode, view: Int, info: NowPlayingInfo = track, width: Dp = 376.dp) {
        val media = MLServiceLocator.getAbstractMediaWrapper(Uri.parse("file:///music/sabaha-kadar.flac")).apply { type = MediaWrapper.TYPE_AUDIO }
        compose.runOnUiThread { PlaylistManager.currentPlayedMedia.value = media }
        val state = InspectorState(width.value, initialTab = view)
        val content = content(info)
        capture(name, theme, input) {
            Box(Modifier.width(width).fillMaxHeight()) { MusicInspectorPane(state, content, InspectorSubject(null), timer) }
        }
    }

    private fun sleeping() {
        timer.start(30, atTrackEnd = false, fade = true)
        time = 19_000
    }

    /** O5, O7: the views' buttons, what is left of the sleep timer, the volume with a mouse, "Tümü". */
    @Test @Config(qualifiers = "tr-w376dp-h924dp-xhdpi-keysexposed-qwerty")
    fun panelDex() {
        sleeping()
        panel("panel-playing-dex-dark", ThemeMode.Dark, InputMode.Pointer, view = 0)
    }

    @Test @Config(qualifiers = "tr-w376dp-h924dp-xhdpi")
    fun panelPodcast() {
        sleeping()
        panel("panel-podcast-tablet-light", ThemeMode.Light, InputMode.Touch, view = 0, info = episode)
    }

    @Test @Config(qualifiers = "tr-w376dp-h924dp-xhdpi")
    fun panelLyrics() = panel("panel-lyrics-tablet-dark", ThemeMode.Dark, InputMode.Touch, view = 2)

    @Test @Config(qualifiers = "en-w376dp-h924dp-xhdpi-keysexposed-qwerty")
    fun panelQueue() = panel("panel-queue-dex-light-en", ThemeMode.Light, InputMode.Pointer, view = 3)

    /** B1: as narrow as its divider goes (the walk's 1280 dp tablet had it at 255 dp). */
    @Test @Config(qualifiers = "tr-w255dp-h800dp-xhdpi")
    fun panelNarrow() {
        sleeping()
        panel("panel-narrow-tablet-dark", ThemeMode.Dark, InputMode.Touch, view = 0, width = 255.dp)
    }

    @Test @Config(qualifiers = "tr-w255dp-h800dp-xhdpi")
    fun panelNarrowPodcast() = panel("panel-narrow-podcast-light", ThemeMode.Light, InputMode.Touch, view = 0, info = episode, width = 255.dp)

    @Test @Config(qualifiers = "tr-w255dp-h800dp-xhdpi")
    fun panelNarrowLyrics() = panel("panel-narrow-lyrics-light", ThemeMode.Light, InputMode.Touch, view = 2, width = 255.dp)
}
