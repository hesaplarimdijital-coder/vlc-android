package app.nagmedar.ui.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.playback.RadioMetadata
import app.nagmedar.ui.AppOwnTop
import app.nagmedar.ui.TestShell
import app.nagmedar.ui.radio.FakeDirectory
import app.nagmedar.ui.radio.FakeLibrary
import app.nagmedar.ui.radio.RadioController
import app.nagmedar.ui.radio.inlineClicks
import app.nagmedar.ui.radio.RadioFailure
import app.nagmedar.ui.radio.RadioNow
import app.nagmedar.ui.radio.RadioPage
import app.nagmedar.ui.radio.RadioPlayer
import app.nagmedar.ui.radio.RadioSamples
import app.nagmedar.ui.radio.RecordingSink
import app.nagmedar.ui.radio.Station
import app.nagmedar.ui.radio.StationFilters
import app.nagmedar.ui.radio.StationOrder
import app.nagmedar.ui.shell.Destination
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * S-1105, for approval: the radio directory's page (1.6.0: Keşfet): the stations with their monograms
 * (the logos are fetched only in the app) in DeX, on a phone in English and on a tablet with
 * filters on; and the offline, empty and loading states.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RadioScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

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
        compose.runOnIdle { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save(name, bitmap)
    }

    private val more = listOf(
        Station("e5-sabah", "Sabah Seansı", "https://yayin.example/sabah", countryCode = "TR", country = "Turkey", language = "turkish", tags = listOf("pop", "sabah", "yerli"), codec = "AAC+", bitrate = 96, votes = 640),
        Station("f6-nostalji", "Nostalji FM", "https://yayin.example/nostalji", countryCode = "TR", country = "Turkey", language = "turkish", tags = listOf("oldies", "türkü"), codec = "MP3", bitrate = 192, votes = 412),
        Station("g7-rock", "Kıyı Rock", "https://yayin.example/rock", countryCode = "TR", country = "Turkey", language = "turkish", tags = listOf("rock", "alternative"), codec = "MP3", bitrate = 128, votes = 255),
    )

    @Composable
    private fun Radio(
        directory: FakeDirectory = FakeDirectory().apply { onSearch = { RadioSamples.all + more } },
        filters: StationFilters? = null,
        order: StationOrder? = null,
        onAir: RadioNow? = null,
    ) {
        val scope = rememberCoroutineScope()
        val controller = remember {
            val library = FakeLibrary()
            RadioController(directory, library, RadioPlayer(directory, library, RecordingSink(), clickScope = inlineClicks()), scope, debounceMs = 0, playingNow = flowOf(onAir), home = "TR").also {
                if (filters != null) it.search.filter(filters)
                if (order != null) it.search.sort(order)
            }
        }
        RadioPage(controller, now = { 1_760_000_000_000L })
    }

    @Test @Config(qualifiers = "tr-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun dex() {
        capture("radio-dex-dark", ThemeMode.Dark, InputMode.Pointer) {
            TestShell(WidthClass.Large, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ -> Radio() }
        }
    }

    @Test @Config(qualifiers = "en-w360dp-h780dp-xhdpi")
    fun phoneEnglish() {
        capture("radio-phone-light-en", ThemeMode.Light, InputMode.Touch) {
            TestShell(WidthClass.Compact, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ -> Radio() }
        }
    }

    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun tabletFiltered() {
        val directory = FakeDirectory().apply { onSearch = { listOf(RadioSamples.classical) } }
        capture("radio-tablet-light-filtered", ThemeMode.Light, InputMode.Touch) {
            TestShell(WidthClass.Expanded, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ ->
                Radio(directory, StationFilters(countryCode = "DE", codec = "OGG", minBitrate = 192), StationOrder.Bitrate)
            }
        }
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phoneOffline() {
        val directory = FakeDirectory().apply { onSearch = { throw RadioFailure.Offline() } }
        capture("radio-phone-dark-offline", ThemeMode.Dark, InputMode.Touch) {
            TestShell(WidthClass.Compact, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ -> Radio(directory) }
        }
        assertRetryIsClear()
    }

    /** 1.6.0: a small phone in large text: more than the room left; it scrolls clear of the mini player. */
    @Test @Config(qualifiers = "tr-w360dp-h640dp-xhdpi")
    fun smallPhoneOfflineInLargeText() {
        val directory = FakeDirectory().apply { onSearch = { throw RadioFailure.Offline() } }
        capture("radio-phone-small-large-text-dark-offline", ThemeMode.Dark, InputMode.Touch) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                TestShell(WidthClass.Compact, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ -> Radio(directory) }
            }
        }
        // dragged up over the mini player: the page's top folds away, then the state goes to its own end
        repeat(3) { compose.onRoot().performTouchInput { swipe(Offset(centerX, height * 0.7f), Offset(centerX, height * 0.2f)) } }
        compose.waitForIdle()
        assertRetryIsClear()
    }

    /** The offline page's one action is not under the mini player. */
    private fun assertRetryIsClear() {
        val retry = compose.onNodeWithText("Yeniden dene").getUnclippedBoundsInRoot()
        val player = compose.onNodeWithTag("mini-player").getUnclippedBoundsInRoot()
        assertTrue("$retry over $player", retry.bottom <= player.top)
    }

    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun tabletNothingFound() {
        val directory = FakeDirectory().apply { onSearch = { emptyList() } }
        capture("radio-tablet-dark-empty", ThemeMode.Dark, InputMode.Touch) {
            TestShell(WidthClass.Expanded, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ ->
                Radio(directory, StationFilters(tag = "gregoryen", minBitrate = 320))
            }
        }
    }

    @Test @Config(qualifiers = "en-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun dexLoadingEnglish() {
        val never = CompletableDeferred<List<Station>>()
        val directory = FakeDirectory().apply { onSearch = { never.await() } }
        capture("radio-dex-light-loading-en", ThemeMode.Light, InputMode.Pointer) {
            TestShell(WidthClass.Large, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ -> Radio(directory) }
        }
    }

    // --- 1.6.0

    /** The mockup's phone: Keşfet on the device's country, a station of it on the air. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phoneDiscover() {
        capture("radio-phone-dark-discover", ThemeMode.Dark, InputMode.Touch) {
            TestShell(WidthClass.Compact, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ ->
                Radio(onAir = RadioNow(RadioSamples.news, RadioMetadata.display(RadioSamples.news.name, null), playing = true))
            }
        }
    }

    /** A station that still connects: marked, neither "Çalıyor" nor "Duraklatıldı"; the filter's button marked for the order. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun phoneConnecting() {
        capture("radio-phone-dark-connecting", ThemeMode.Dark, InputMode.Touch) {
            TestShell(WidthClass.Compact, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ ->
                Radio(order = StationOrder.Bitrate, onAir = RadioNow(RadioSamples.news, RadioMetadata.display(RadioSamples.news.name, null), playing = false))
            }
        }
    }

    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun tabletByVotes() {
        capture("radio-tablet-dark-votes", ThemeMode.Dark, InputMode.Touch) {
            TestShell(WidthClass.Expanded, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ ->
                Radio(filters = StationFilters(countryCode = "TR", tag = "jazz", language = "turkish"), order = StationOrder.Votes)
            }
        }
    }

    /** Filtrele open under its button: a window of its own, drawn over the activity's. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun phoneFilterPanel() {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) {
                    TestShell(WidthClass.Compact, startDestination = Destination.Radio, ownTop = AppOwnTop) { _, _ ->
                        Radio(filters = StationFilters(countryCode = "TR", codec = "MP3", minBitrate = 128))
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("radio-filter").performClick()
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { drawWindows(Canvas(bitmap)) }
        ShellScreenshotTest.save("radio-phone-dark-filter-panel", bitmap)
    }

    /** Every window up, the activity's first, each where it is: a popover is a window of its own. */
    private fun drawWindows(canvas: Canvas) {
        val global = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
        val roots = global.javaClass.getDeclaredField("mRoots").apply { isAccessible = true }.get(global) as List<*>
        roots.forEach { root ->
            val view = root?.javaClass?.getMethod("getView")?.invoke(root) as? android.view.View ?: return@forEach
            val at = IntArray(2)
            view.getLocationOnScreen(at)
            canvas.save()
            canvas.translate(at[0].toFloat(), at[1].toFloat())
            view.draw(canvas)
            canvas.restore()
        }
    }
}
