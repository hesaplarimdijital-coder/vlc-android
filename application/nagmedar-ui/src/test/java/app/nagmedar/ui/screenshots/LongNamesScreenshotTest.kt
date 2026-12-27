package app.nagmedar.ui.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.NoPlayerActions
import app.nagmedar.ui.TestShell
import app.nagmedar.ui.components.PlayingName
import app.nagmedar.ui.components.rememberNameTurns
import app.nagmedar.ui.music.MusicSamples
import app.nagmedar.ui.music.NowPlayingInfo
import app.nagmedar.ui.music.NowPlayingPanel
import app.nagmedar.ui.music.PanelTransport
import app.nagmedar.ui.music.PhonePlayer
import app.nagmedar.ui.music.SignalPathSurface
import app.nagmedar.ui.playback.Artwork
import app.nagmedar.ui.playback.FakeQueue
import app.nagmedar.ui.playback.PlayFrom
import app.nagmedar.ui.playback.PlaySource
import app.nagmedar.ui.playback.PlayingKind
import app.nagmedar.ui.playback.PlayingTransport
import app.nagmedar.ui.playback.QueueEntry
import app.nagmedar.ui.playback.QueuePanel
import app.nagmedar.ui.samplePlayerInfo
import app.nagmedar.ui.shell.Destination
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import app.nagmedar.playback.RadioMetadata
import kotlinx.coroutines.flow.flowOf
import app.nagmedar.ui.radio.FakeDirectory
import app.nagmedar.ui.radio.FakeLibrary
import app.nagmedar.ui.radio.RadioController
import app.nagmedar.ui.radio.RadioNow
import app.nagmedar.ui.radio.RadioPage
import app.nagmedar.ui.radio.RadioPlayer
import app.nagmedar.ui.radio.RadioSamples
import app.nagmedar.ui.radio.RecordingSink
import app.nagmedar.ui.radio.inlineClicks
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 1.6.0 (the owner: "playerda isimler sığmayınca … gözüküyor, onu kayar şekilde yapalım. Tüm isimler gözüksün"): names
 * too long for their places, wherever what plays is named: at rest, as they stand before and after they scroll (the
 * component's own board has them on their way too); the full player and the panel, which wrap them first.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LongNamesScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** [movedMillis]: the test's own clock, so far on its way; null: the names at rest. */
    private fun capture(name: String, theme: ThemeMode, input: InputMode, movedMillis: Long? = null, content: @Composable () -> Unit) {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        if (movedMillis != null) compose.mainClock.autoAdvance = false
        compose.setContent {
            NagmedarTheme(themeMode = theme, inputMode = input) {
                Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) { content() }
            }
        }
        if (movedMillis != null) compose.mainClock.advanceTimeBy(movedMillis)
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save(name, bitmap)
    }

    private val bar = samplePlayerInfo.copy(title = TITLE, subtitle = ARTIST, album = ALBUM, linked = true)

    private val playing = NowPlayingInfo(TITLE, ARTIST, ALBUM, "FLAC 24/96", 258_000, playing = true, rating = 4, bitPerfect = true)

    // ---------------------------------------------------------------- the component

    /** A name that fits, one that does not, one on two lines, one too long for two. */
    @Composable
    private fun Names() {
        val colors = NagTheme.colors
        Column(Modifier.padding(24.dp).width(240.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            PlayingName("Neva Kâr", NagTheme.type.bodyStrong, colors.text, playing = true)
            Column {
                val turns = rememberNameTurns()
                PlayingName(TITLE, NagTheme.type.bodyStrong, colors.text, playing = true, turns = turns)
                PlayingName("$ARTIST · $ALBUM", NagTheme.type.body, colors.textSecondary, playing = true, turns = turns)
            }
            PlayingName(TITLE, NagTheme.type.headline, colors.text, playing = true, lines = 2)
            PlayingName(VERY_LONG, NagTheme.type.headline, colors.text, playing = true, lines = 2)
            // written from the right: it starts there
            PlayingName("أغنية طويلة جدا من مقام النهاوند مع الفرقة الموسيقية العربية", NagTheme.type.bodyStrong, colors.text, playing = true)
        }
    }

    @Test @Config(qualifiers = "tr-w411dp-h500dp-xhdpi")
    fun namesAtRest() = capture("names-rest-phone-dark", ThemeMode.Dark, InputMode.Touch) { Names() }

    @Test @Config(qualifiers = "tr-w411dp-h500dp-xhdpi")
    fun namesOnTheirWay() = capture("names-moving-phone-light", ThemeMode.Light, InputMode.Touch, movedMillis = 5_000) { Names() }

    // ---------------------------------------------------------------- the bars

    @Test @Config(qualifiers = "tr-w384dp-h832dp-xhdpi")
    fun phoneCard() = capture("names-card-phone-dark", ThemeMode.Dark, InputMode.Touch) {
        TestShell(WidthClass.Compact, startDestination = Destination.Podcasts, playerInfo = bar)
    }

    /** O6: a song on the air over its artist and the station. */
    @Test @Config(qualifiers = "tr-w384dp-h832dp-xhdpi")
    fun phoneCardStation() = capture("names-card-phone-station-light", ThemeMode.Light, InputMode.Touch) {
        TestShell(
            WidthClass.Compact,
            startDestination = Destination.Podcasts,
            playerInfo = samplePlayerInfo.copy(title = "Waltz for Debby (Take 2)", subtitle = "Bill Evans Trio · Gece Cazı", lengthMs = 0L, format = null, transport = PlayingTransport(PlayingKind.Station)),
        )
    }

    @Test @Config(qualifiers = "tr-w700dp-h1000dp-mdpi")
    fun railBar() = capture("names-rail-tablet-light", ThemeMode.Light, InputMode.Touch) {
        TestShell(WidthClass.Medium, startDestination = Destination.Podcasts, playerInfo = bar, floatingPlayer = true)
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun transportBar() = capture("names-transport-dex-dark", ThemeMode.Dark, InputMode.Pointer) {
        TestShell(WidthClass.Large, startDestination = Destination.Podcasts, playerInfo = bar, floatingPlayer = true)
    }

    /** O8: by touch the seek row is a finger's height. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun transportBarTouch() = capture("names-transport-tablet-light", ThemeMode.Light, InputMode.Touch) {
        TestShell(WidthClass.Large, startDestination = Destination.Podcasts, playerInfo = bar, floatingPlayer = true)
    }

    // ---------------------------------------------------------------- the side panel

    @Composable
    private fun Panel(info: NowPlayingInfo?) {
        Box(Modifier.width(376.dp).fillMaxHeight().background(NagTheme.colors.surface)) {
            NowPlayingPanel(
                info = info,
                progress = { 0.4f },
                waveform = MusicSamples.waveform,
                upNext = FakeQueue.sample.drop(1),
                onSeek = {},
                onPlayUpNext = {},
                artwork = { size -> Artwork(null, size, corner = 8.dp, video = false) },
                onRate = {},
                onSignalPath = {},
                onOpenArtist = {},
                onOpenAlbum = {},
                transport = PanelTransport(shuffling = true, repeating = false, repeatOne = false, {}, {}, {}, {}, {}),
                upNextFrom = 1,
            )
        }
    }

    @Test @Config(qualifiers = "tr-w376dp-h924dp-xhdpi-keysexposed-qwerty")
    fun panelDex() = capture("names-panel-dex-dark", ThemeMode.Dark, InputMode.Pointer) { Panel(playing) }

    @Test @Config(qualifiers = "tr-w376dp-h924dp-xhdpi")
    fun panelTouch() = capture("names-panel-tablet-light", ThemeMode.Light, InputMode.Touch) { Panel(playing.copy(title = VERY_LONG, bitPerfect = false)) }

    @Test @Config(qualifiers = "tr-w376dp-h400dp-xhdpi")
    fun panelEmpty() = capture("names-panel-empty-dark", ThemeMode.Dark, InputMode.Touch) { Panel(null) }

    // ---------------------------------------------------------------- the phone's full player

    @Composable
    private fun Player(info: NowPlayingInfo) = PhonePlayer(
        info = info,
        progress = { 0.42f },
        waveform = MusicSamples.waveform,
        actions = NoPlayerActions,
        onClose = {},
        artwork = { size -> Artwork(null, size, corner = NagTheme.dimens.radiusCard, video = false) },
        onRate = {},
        tint = Color(0xFFC0392B),
        from = PlaySource(PlayFrom.Album, ALBUM),
        onOpenArtist = {},
        onOpenAlbum = {},
        onAddToPlaylist = {},
        onShare = {},
        onSignalPath = {},
        onEqualizer = {},
    )

    @Test @Config(qualifiers = "tr-w384dp-h832dp-xhdpi")
    fun phonePlayer() = capture("names-player-phone-dark", ThemeMode.Dark, InputMode.Touch) { Player(playing) }

    @Test @Config(qualifiers = "en-w360dp-h700dp-xhdpi")
    fun phonePlayerVeryLong() = capture("names-player-phone-light-en", ThemeMode.Light, InputMode.Touch) {
        Player(playing.copy(title = VERY_LONG, artist = "Kudsi Erguner ve Ensemble al-Kindî ile Topkapı Saray Heyeti", bitPerfect = false))
    }

    @Test @Config(qualifiers = "tr-w832dp-h384dp-land-xhdpi")
    fun phonePlayerSideways() = capture("names-player-phone-landscape-dark", ThemeMode.Dark, InputMode.Touch) { Player(playing) }

    /** "Sinyal yolu", from the format under the controls. */
    @Test @Config(qualifiers = "tr-w384dp-h832dp-xhdpi")
    fun signalPath() = capture("signal-path-phone-dark", ThemeMode.Dark, InputMode.Touch) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { SignalPathSurface(MusicSamples.usbPath, "USB DAC") }
    }

    // ---------------------------------------------------------------- the radio's strip

    /** D6: the radio page's own strip, its song and the line under it as in the player; a wide window's (a phone has none). */
    @Test @Config(qualifiers = "tr-w700dp-h1000dp-mdpi")
    fun radioStrip() = capture("names-radio-strip-tablet-dark", ThemeMode.Dark, InputMode.Touch) {
        val scope = rememberCoroutineScope()
        val now = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", "Bill Evans Trio with Scott LaFaro - $VERY_LONG"), playing = true)
        val controller = remember {
            val directory = FakeDirectory().apply { onSearch = { RadioSamples.all } }
            val library = FakeLibrary()
            RadioController(directory, library, RadioPlayer(directory, library, RecordingSink(), clickScope = inlineClicks()), scope, debounceMs = 0, playingNow = flowOf(now))
        }
        RadioPage(controller, now = { 1_760_000_000_000L })
    }

    // ---------------------------------------------------------------- the queue

    /** The playing row's title takes a second line; the rows of the list keep theirs. */
    @Test @Config(qualifiers = "tr-w384dp-h832dp-xhdpi")
    fun queue() = capture("names-queue-phone-light", ThemeMode.Light, InputMode.Touch) {
        val queue = FakeQueue(listOf(QueueEntry("n#1", TITLE, "$ARTIST · $ALBUM", 258_000)) + FakeQueue.sample.drop(1), current = 0)
        QueuePanel(queue.entries, queue.current, queue, onClose = {}, modifier = Modifier.fillMaxWidth().fillMaxHeight(), page = true)
    }

    private companion object {
        const val TITLE = "Sabaha Kadar (Canlı, Kadıköy Sahnesi 2019)"
        const val ARTIST = "Ada Karan"
        const val ALBUM = "Tuz ve Kül (10. Yıl Özel Baskısı, Yeniden Düzenlenmiş)"
        const val VERY_LONG = "Nihâvend Saz Semâîsi ve Hicazkâr Longa üzerine doğaçlamalar (Cemal Reşit Rey Konser Salonu, 14 Mayıs 1998, ikinci gece, dijital olarak yenilenmiş kayıt)"
    }
}
