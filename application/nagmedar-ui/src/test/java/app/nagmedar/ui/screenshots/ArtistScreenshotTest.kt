package app.nagmedar.ui.screenshots

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.TestShell
import app.nagmedar.ui.components.rememberInspectorState
import app.nagmedar.ui.components.rememberListAppear
import app.nagmedar.ui.components.rememberMultiSelection
import app.nagmedar.ui.covers.CoverCenter
import app.nagmedar.ui.covers.CoverTrack
import app.nagmedar.ui.library.ScanState
import app.nagmedar.ui.music.ArtistOrder
import app.nagmedar.ui.music.ArtistSamples
import app.nagmedar.ui.music.EbruInks
import app.nagmedar.ui.music.MusicActions
import app.nagmedar.ui.music.MusicBrowserState
import app.nagmedar.ui.music.MusicColumn
import app.nagmedar.ui.music.MusicSort
import app.nagmedar.ui.music.MusicInspectorContent
import app.nagmedar.ui.music.MusicLayout
import app.nagmedar.ui.music.MusicLibrary
import app.nagmedar.ui.music.MusicSamples
import app.nagmedar.ui.music.MusicView
import app.nagmedar.ui.music.NowPlayingInfo
import app.nagmedar.ui.music.NowPlayingPanel
import app.nagmedar.ui.music.PanelTransport
import app.nagmedar.ui.music.PhoneMusicPage
import app.nagmedar.ui.music.PhoneTrackList
import app.nagmedar.ui.music.Track
import app.nagmedar.ui.music.WideMusicPage
import app.nagmedar.ui.playback.Artwork
import app.nagmedar.ui.shell.Destination
import app.nagmedar.ui.shell.UnderShellBars
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.videolan.tools.NAGMEDAR_COVERS_ONLINE
import org.videolan.tools.Settings

/**
 * 1.6.0, for approval: the artist's page of the design (Main, PhoneArtist, PhoneArtistScrolled) on a phone, a tablet and in
 * DeX, with covers; an album open over it; the artists' round pictures in the grid; an open album under the folded top.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArtistScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private object NoMusicActions : MusicActions {
        override fun play(tracks: List<Track>, index: Int) = Unit

        override fun queue(tracks: List<Track>) = Unit

        override val addToPlaylist: (List<Track>) -> Unit get() = {}
        override val convert: (List<Track>) -> Unit get() = {}
        override val editTags: (List<Track>) -> Unit get() = {}
        override val share: (List<Track>) -> Unit get() = {}
        override val reveal: (Track) -> Unit get() = {}
        override val delete: (List<Track>) -> Unit get() = {}
    }

    /** Covers of the sample albums, two colours and a disc each; one album is left without. */
    @Before
    fun covers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // the one album without a cover asks no network for it
        Settings.getInstance(context).edit().putBoolean(NAGMEDAR_COVERS_ONLINE, false).commit()
        val finder = CoverCenter.finder(context)
        val colours = listOf(0xFF3B5BA5 to 0xFFE8B04A, 0xFF1B2440 to 0xFF6C8AE4, 0xFF7A2E2E to 0xFFE98A5B, 0xFF2E5E4E to 0xFFB7D8A6, 0xFF4B2E6B to 0xFFD48BC8, 0xFF20414D to 0xFFE0D6B8, 0xFF5B4A1E to 0xFFF2D58B)
        val albums = ArtistSamples.tracks.distinctBy { it.album }.filter { it.album != "İlk Kayıtlar" }
        runBlocking {
            albums.forEachIndexed { i, track ->
                val (from, to) = colours[i % colours.size]
                finder.choose(CoverTrack.of(track)!!, cover(from.toInt(), to.toInt(), i))
            }
        }
        CoverCenter.active = true
    }

    @After
    fun noCovers() {
        CoverCenter.active = false
    }

    private fun cover(from: Int, to: Int, turn: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawRect(0f, 0f, 400f, 400f, Paint().apply { shader = LinearGradient(0f, 0f, 400f, 400f, from, to, Shader.TileMode.CLAMP) })
        canvas.drawCircle(120f + turn * 25, 150f + turn * 20, 70f, Paint().apply { color = to; isAntiAlias = true })
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    private fun capture(name: String, theme: ThemeMode, input: InputMode, act: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = theme, inputMode = input) {
                Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) { content() }
            }
        }
        compose.waitForIdle()
        act()
        // the covers are read off the main thread
        repeat(6) {
            Thread.sleep(150)
            compose.waitForIdle()
        }
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save(name, bitmap)
    }

    private fun library(language: String) = MusicLibrary(ArtistSamples.tracks, Locale.forLanguageTag(language))

    private fun ada(layout: MusicLayout = MusicLayout.Grid, order: ArtistOrder = ArtistOrder.Album) =
        MusicBrowserState(view = MusicView.Artists, group = ArtistSamples.ada, layout = layout, artistOrder = order)

    @Composable
    private fun Phone(state: MusicBrowserState, language: String = "tr") {
        TestShell(WidthClass.Compact, startDestination = Destination.Music, ownTop = { it == Destination.Music }) { _, _ ->
            UnderShellBars(ownTop = true) {
                PhoneMusicPage(
                    library(language), ScanState.Idle, state, NoMusicActions, EbruInks.Default, probing = 0, stats = ArtistSamples.stats,
                    recent = emptyList(), converting = null, onConverted = {}, onAddFolder = {}, onSearch = {},
                )
            }
        }
    }

    private val panel = MusicInspectorContent(
        tags = { _ ->
            NowPlayingPanel(
                info = NowPlayingInfo("Sabaha Kadar", "Ada Karan", "Gece Mavisi", "FLAC 24/96", 258_000, playing = true, rating = 4),
                progress = { 0.38f }, waveform = MusicSamples.waveform, upNext = emptyList(), onSeek = {}, onPlayUpNext = {},
                artwork = { size -> Artwork(null, size, corner = 8.dp, video = false) }, onRate = {},
                transport = PanelTransport(shuffling = true, repeating = false, repeatOne = false, {}, {}, {}, {}, {}), upNextFrom = 1,
            )
        },
        signal = { _ -> }, lyrics = { _ -> }, queue = {},
    )

    @Composable
    private fun Wide(state: MusicBrowserState, width: WidthClass = WidthClass.Large, language: String = "tr") {
        TestShell(width, startDestination = Destination.Music, floatingPlayer = true) { _, _ ->
            UnderShellBars {
                WideMusicPage(
                    library(language), ScanState.Idle, state, NoMusicActions, EbruInks.Default, probing = 0,
                    stats = ArtistSamples.stats, recent = emptyList(), converting = null, onConverted = {}, onAddFolder = {}, onSearch = {},
                    inspector = panel, inspectorState = rememberInspectorState(defaultWidth = 376.dp),
                )
            }
        }
    }

    private fun scrollTo(text: String) {
        // a phone's own list, a wide window's in its table
        list().performScrollToNode(hasText(text))
        compose.waitForIdle()
    }

    private fun list() = compose.onNode(hasScrollToNodeAction() and (hasTestTag("music-artist") or hasAnyAncestor(hasTestTag("music-artist"))))

    // ------------------------------------------------------------ a phone

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phone() = capture("music-artist-phone-dark", ThemeMode.Dark, InputMode.Touch) { Phone(ada()) }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phoneScrolled() = capture("music-artist-phone-dark-tracks", ThemeMode.Dark, InputMode.Touch, act = { scrollTo("Martı") }) { Phone(ada()) }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phoneOthers() = capture("music-artist-phone-light-others", ThemeMode.Light, InputMode.Touch, act = { scrollTo("Rüzgâra Karşı") }) { Phone(ada()) }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phoneMostPlayed() = capture("music-artist-phone-light-plays", ThemeMode.Light, InputMode.Touch, act = { scrollTo("Oda") }) { Phone(ada(order = ArtistOrder.Plays)) }

    /** 1.6.0 (the second sweep): the owner's phone: the others' albums in sight; from the artists' list at its top, scrolled. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun ownersPhoneOthers() = capture("music-artist-phone-s24-dark-others", ThemeMode.Dark, InputMode.Touch, act = {
        // the tracks' heading at the top, then back down by the two albums and their heading; held at the end: no fling
        scrollTo("Parçalar")
        list().performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, 17.dp.toPx())) }
            advanceEventTime(500)
            moveBy(Offset.Zero)
            up()
        }
        compose.waitForIdle()
    }) { Phone(ada()) }

    /** The rows at that size: the tracks' list and an album with long names, normal and large text. */
    private fun rows(name: String, theme: ThemeMode, state: MusicBrowserState) = capture(name, theme, InputMode.Touch) { Phone(state) }

    private fun longAlbum() = MusicBrowserState(view = MusicView.Albums, group = ArtistSamples.album("Tuz ve Kül"))

    private fun longTracks() = MusicBrowserState(view = MusicView.Tracks, sort = MusicSort(MusicColumn.Plays, false))

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun ownersPhoneTracks() = rows("music-phone-s24-light-tracks", ThemeMode.Light, longTracks())

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi", fontScale = 1.3f)
    fun ownersPhoneTracksLargeText() = rows("music-phone-s24-large-text-dark-tracks", ThemeMode.Dark, longTracks())

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun ownersPhoneAlbum() = rows("music-phone-s24-dark-album", ThemeMode.Dark, longAlbum())

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi", fontScale = 1.3f)
    fun ownersPhoneAlbumLargeText() = rows("music-phone-s24-large-text-light-album", ThemeMode.Light, longAlbum())

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun ownersPhoneCompilation() = rows("music-phone-s24-light-compilation", ThemeMode.Light, MusicBrowserState(view = MusicView.Albums, group = ArtistSamples.album("Boğaz'da Bir Akşam")))

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi", fontScale = 1.3f)
    fun ownersPhoneArtistLargeText() = capture("music-artist-phone-s24-large-text-dark-tracks", ThemeMode.Dark, InputMode.Touch, act = { scrollTo("Rüzgâra Karşı") }) { Phone(ada()) }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun ownersPhoneFromTheList() = capture("music-artist-phone-s24-light-plays", ThemeMode.Light, InputMode.Touch, act = {
        compose.onAllNodes(hasText("Ada Karan") and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        scrollTo("Oda")
    }) { Phone(MusicBrowserState(view = MusicView.Artists, artistOrder = ArtistOrder.Plays)) }

    @Test @Config(qualifiers = "en-w360dp-h780dp-xhdpi")
    fun phoneEnglish() = capture("music-artist-phone-light-en", ThemeMode.Light, InputMode.Touch) { Phone(ada(), "en") }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi", fontScale = 1.3f)
    fun phoneNarrowLargeText() = capture("music-artist-phone-narrow-large-dark", ThemeMode.Dark, InputMode.Touch) { Phone(ada()) }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phoneAlbum() = capture("music-artist-phone-dark-album", ThemeMode.Dark, InputMode.Touch) {
        Phone(ada().apply { openAlbum(ArtistSamples.ada, ArtistSamples.album("Tuz ve Kül")) })
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phoneCompilation() = capture("music-artist-phone-light-compilation", ThemeMode.Light, InputMode.Touch) {
        Phone(MusicBrowserState(view = MusicView.Albums, group = ArtistSamples.album("Boğaz'da Bir Akşam")))
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phoneArtists() = capture("music-artists-phone-dark", ThemeMode.Dark, InputMode.Touch) { Phone(MusicBrowserState(view = MusicView.Artists)) }

    /** The track that plays on an album's page (the design's: its bars, on the selection's colour); nothing plays in the page's own shots. */
    @Composable
    private fun PlayingAlbum() {
        val library = library("tr")
        val album = library.groups(MusicView.Albums).first { it.title == "Tuz ve Kül" }
        PhoneTrackList(
            album, album.tracks, MusicBrowserState(view = MusicView.Albums, group = album.key), NoMusicActions, rememberMultiSelection(), rememberLazyListState(),
            leading = null, chipsRoom = 24.dp, playing = album.tracks[2].uri, page = true, appear = rememberListAppear(),
        )
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phonePlaying() = capture("music-album-phone-dark-playing", ThemeMode.Dark, InputMode.Touch) { PlayingAlbum() }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phonePlayingLight() = capture("music-album-phone-light-playing", ThemeMode.Light, InputMode.Touch) { PlayingAlbum() }

    // ------------------------------------------------------------ a tablet and DeX

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun tablet() = capture("music-artist-tablet-dark", ThemeMode.Dark, InputMode.Touch) { Wide(ada()) }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun tabletScrolled() = capture("music-artist-tablet-light-tracks", ThemeMode.Light, InputMode.Touch, act = { scrollTo("Kuyu") }) { Wide(ada()) }

    @Test @Config(qualifiers = "tr-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun dex() = capture("music-artist-dex-light", ThemeMode.Light, InputMode.Pointer) { Wide(ada()) }

    @Test @Config(qualifiers = "tr-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun dexMostPlayed() = capture("music-artist-dex-dark-plays", ThemeMode.Dark, InputMode.Pointer) { Wide(ada(order = ArtistOrder.Plays)) }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun tabletAlbum() = capture("music-artist-tablet-dark-album", ThemeMode.Dark, InputMode.Touch) {
        Wide(ada().apply { openAlbum(ArtistSamples.ada, ArtistSamples.album("Tuz ve Kül")) })
    }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun tabletBeside() = capture("music-artist-tablet-dark-list", ThemeMode.Dark, InputMode.Touch) { Wide(ada(MusicLayout.List)) }

    /** Narrower, beside the panel: the header's buttons under the name. */
    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun tabletUpright() = capture("music-artist-tablet-light-narrow", ThemeMode.Light, InputMode.Touch) { Wide(ada(), WidthClass.Expanded) }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun tabletArtists() = capture("music-artists-tablet-light", ThemeMode.Light, InputMode.Touch) { Wide(MusicBrowserState(view = MusicView.Artists)) }
}
