package app.nagmedar.ui.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.SampleScreen
import app.nagmedar.ui.TestShell
import app.nagmedar.ui.search.PaletteItem
import app.nagmedar.ui.search.SearchCommands
import app.nagmedar.ui.search.SearchContent
import app.nagmedar.ui.search.SearchSamples
import app.nagmedar.ui.search.commandItems
import app.nagmedar.ui.search.screenItems
import app.nagmedar.ui.shell.Destination
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * S-311: the search page in the shell: "ada" in a DeX window finds the artist's tracks; on a
 * tablet and a phone the same. 1.6.0: the syntax opened by its button, the commands by their chip.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String, widthClass: WidthClass, theme: ThemeMode, input: InputMode, query: String, tap: String? = null) {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = theme, inputMode = input) {
                Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) {
                    TestShell(widthClass, startDestination = Destination.Search) { destination, _ ->
                        if (destination == Destination.Search) {
                            SearchContent(
                                data = SearchSamples.data,
                                query = query,
                                onQueryChange = {},
                                onPlayTrack = { _, _ -> },
                                saved = SearchSamples.saved,
                                commands = SearchCommands { sampleCommands() },
                                work = Dispatchers.Unconfined,
                            )
                        } else {
                            SampleScreen(destination)
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        if (tap != null) {
            compose.onNodeWithTag(tap).performClick()
            compose.waitForIdle()
        }
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save(name, bitmap)
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun dex() = capture("search-dex-dark", WidthClass.Large, ThemeMode.Dark, InputMode.Pointer, "ada")

    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun tablet() = capture("search-tablet-dark", WidthClass.Expanded, ThemeMode.Dark, InputMode.Touch, "ada")

    @Test @Config(qualifiers = "tr-w411dp-h891dp-hdpi")
    fun phone() = capture("search-phone-light", WidthClass.Compact, ThemeMode.Light, InputMode.Touch, "ada")

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun syntax() = capture("search-empty-light", WidthClass.Large, ThemeMode.Light, InputMode.Pointer, "", tap = "search-syntax")

    /** 1.6.0: on a phone the podcasts and the stations under the music, and the commands behind their chip. */
    @Test @Config(qualifiers = "tr-w411dp-h891dp-hdpi")
    fun phoneEveryKind() = capture("search-phone-dark-all", WidthClass.Compact, ThemeMode.Dark, InputMode.Touch, "gece")

    @Test @Config(qualifiers = "tr-w411dp-h891dp-hdpi")
    fun phoneCommands() = capture("search-phone-light-commands", WidthClass.Compact, ThemeMode.Light, InputMode.Touch, "", tap = "search-commands")

    @Test @Config(qualifiers = "tr-w411dp-h891dp-hdpi")
    fun phoneEmpty() = capture("search-phone-light-empty", WidthClass.Compact, ThemeMode.Light, InputMode.Touch, "")

    /** 1.6.0: a tablet's wide window by touch opens the page too, not the palette. */
    @Test @Config(qualifiers = "tr-w1400dp-h900dp-mdpi")
    fun wideTablet() = capture("search-tablet-wide-dark", WidthClass.Large, ThemeMode.Dark, InputMode.Touch, "gece")

    /** S-1501: in English, the results (English capitals: MUSIC) and the syntax. */
    @Test @Config(qualifiers = "en-w1000dp-h800dp-mdpi")
    fun tabletEnglish() = capture("search-tablet-dark-en", WidthClass.Expanded, ThemeMode.Dark, InputMode.Touch, "ada")

    @Test @Config(qualifiers = "en-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun syntaxEnglish() = capture("search-empty-light-en", WidthClass.Large, ThemeMode.Light, InputMode.Pointer, "", tap = "search-syntax")

    @Composable
    private fun sampleCommands(): List<PaletteItem> {
        val res = LocalContext.current.resources
        return remember { commandItems(res, { true }, {}) + screenItems(res) {} }
    }
}
