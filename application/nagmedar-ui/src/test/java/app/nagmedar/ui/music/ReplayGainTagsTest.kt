package app.nagmedar.ui.music

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.data.AudioTechEntry
import app.nagmedar.ui.playback.Artwork
import app.nagmedar.ui.screenshots.ShellScreenshotTest
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 1.0.3: the inspector's tags tab shows a file's ReplayGain tags (the track's and the album's gain
 * and peak) as the probe read them, "—" for a tag the file has not; a probe of an earlier version
 * has not read them, and the rows wait for the file to be read again.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReplayGainTagsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val turkish = Locale.forLanguageTag("tr-TR")

    @Test
    fun gainsAndPeaksAreWordedAsTheTypographyAsks() {
        val lines = replayGainLines(ReplayGainTags(-6.62, 0.988312, 3.0, 1.12), turkish, "—")
        // the minus sign of the typography rules, the Turkish decimal comma, a space before the unit
        assertEquals("−6,6 dB", lines.trackGain)
        assertEquals("0,988 · −0,1 dBFS", lines.trackPeak)
        assertEquals("+3 dB", lines.albumGain)
        // a peak over full scale (a lossy file's) says so
        assertEquals("1,120 · +1 dBFS", lines.albumPeak)
        assertEquals("0.988 · −0.1 dBFS", replayGainLines(ReplayGainTags(trackPeak = 0.988312), Locale.ENGLISH, "—").trackPeak)
    }

    @Test
    fun whatTheFileHasNotIsADash() {
        val none = replayGainLines(ReplayGainTags(), turkish, "—")
        assertEquals(ReplayGainLines("—", "—", "—", "—"), none)
        // an Opus file's R128 gain has no peak; a silent file's peak is no level in dB
        val opus = replayGainLines(ReplayGainTags(trackGainDb = 0.0, trackPeak = 0.0, albumGainDb = Double.NaN), turkish, "—")
        assertEquals("0 dB", opus.trackGain)
        assertEquals("0,000", opus.trackPeak)
        assertEquals("—", opus.albumGain)
    }

    private fun row(version: Int, gain: Double? = -6.62) = AudioTechEntry(
        "file:///storage/emulated/0/Music/Itrî/Neva Kâr.flac", fileSize = 31_200_000, modifiedAt = 1_700_000_000_000,
        probeVersion = version, codec = "flac", container = "flac", rate = 96_000, channels = 2, bits = 24, isFloat = false,
        dsdRate = 0, bitrate = 2_620_000, durationMs = 498_000, composer = null, probedAt = 5,
        trackGainDb = gain, trackPeak = 0.988312, albumGainDb = null, albumPeak = null,
    )

    @Test
    fun aRowOfAnEarlierProbeKeepsItsTechAndWaitsForTheTags() {
        with(TrackTechIndex) {
            // read again in the background; meanwhile the table keeps the format, depth and rate it showed
            val earlier = row(version = 1, gain = null)
            assertEquals(24, earlier.toTech()!!.bits)
            assertNull("not read for them yet", earlier.gains())
            // read again, the file's technical side is the same: the music list is not made again for it
            val read = row(version = TrackTechIndex.PROBE_VERSION)
            assertEquals(earlier.toTech(), read.toTech())
            assertEquals(ReplayGainTags(trackGainDb = -6.62, trackPeak = 0.988312), read.gains())
            // a file the probe could not read, a row of a later version (an older app's database)
            assertNull(read.copy(rate = 0).toTech())
            assertNull(read.copy(rate = 0).gains())
            assertNull(row(version = TrackTechIndex.PROBE_VERSION + 1).toTech())
            assertNull(row(version = TrackTechIndex.PROBE_VERSION + 1).gains())
        }
    }

    private val neva = MusicSamples.tracks.first { it.title == "Neva Kâr" }
    private val yagmur = MusicSamples.tracks.first { it.title == "Yağmur" }

    private fun tags(track: Track, gains: ReplayGainTags?) {
        compose.setContent {
            NagmedarTheme(inputMode = InputMode.Pointer) {
                Box(Modifier.width(384.dp)) { TrackTags(track, replayGain = gains) }
            }
        }
        compose.waitForIdle()
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun theTagsTabShowsTheGainsAndPeaks() {
        tags(neva, MusicSamples.gains[neva.uri])
        compose.onNodeWithText("Parça kazancı").assertExists()
        compose.onNodeWithText("−6,6 dB").assertExists()
        compose.onNodeWithText("0,988 · −0,1 dBFS").assertExists()
        compose.onNodeWithText("Albüm kazancı").assertExists()
        compose.onNodeWithText("−7,1 dB").assertExists()
        compose.onNodeWithText("Albüm tepesi").assertExists()
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun anUntaggedFileShowsDashes() {
        tags(yagmur, MusicSamples.gains[yagmur.uri])
        compose.onNodeWithText("Parça tepesi").assertExists()
        compose.onAllNodesWithText("—").assertCountEquals(4)
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun aFileNotReadForThemYetShowsNoRows() {
        tags(neva, null)
        compose.onAllNodesWithText("Parça kazancı").assertCountEquals(0)
        compose.onAllNodesWithText("—").assertCountEquals(0)
    }

    /** The selected track's tags tab as a DeX window's inspector shows it: what the rows look like. */
    private fun capture(name: String, track: Track, theme: ThemeMode) {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = theme, inputMode = InputMode.Pointer) {
                Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) {
                    Box(Modifier.width(384.dp).fillMaxHeight().background(NagTheme.colors.surface).testTag("pane")) {
                        TrackInspector(
                            track = track,
                            selected = 1,
                            waveform = MusicSamples.waveform,
                            rating = MusicSamples.stats[track.statsKey]?.rating ?: 0,
                            onRate = {},
                            stats = MusicSamples.stats,
                            replayGain = MusicSamples.gains[track.uri],
                            cover = { size -> Artwork(null, size, corner = 8.dp, video = false) },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val pane = compose.onNodeWithTag("pane").fetchSemanticsNode().boundsInWindow
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { window.draw(Canvas(bitmap)) }
        val left = pane.left.roundToInt().coerceIn(0, bitmap.width - 1)
        val top = pane.top.roundToInt().coerceIn(0, bitmap.height - 1)
        val picture = Bitmap.createBitmap(
            bitmap, left, top,
            pane.width.roundToInt().coerceIn(1, bitmap.width - left),
            pane.height.roundToInt().coerceIn(1, bitmap.height - top),
        )
        ShellScreenshotTest.save(name, picture)
    }

    @Test @Config(qualifiers = "tr-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun taggedScreenshot() = capture("inspector-replaygain-dex-dark", neva, ThemeMode.Dark)

    @Test @Config(qualifiers = "en-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun untaggedScreenshot() = capture("inspector-replaygain-dex-light-en", yagmur, ThemeMode.Light)

    @Test @Config(qualifiers = "en-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun inEnglish() {
        tags(neva, MusicSamples.gains[neva.uri])
        compose.onNodeWithText("Track gain").assertExists()
        compose.onNodeWithText("−6.6 dB").assertExists()
        compose.onNodeWithText("Album peak").assertExists()
        compose.onNodeWithText("0.999 · 0 dBFS").assertExists()
    }

    /** 1.6.0: the panel's heading says "Seçili parça"; the tab under it only how many are selected with it. */
    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun theSelectedTrackIsNamedOnceByThePanel() {
        var selected by mutableStateOf(1)
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Pointer) {
                TrackInspector(track = yagmur, selected = selected, waveform = null, rating = 0, onRate = null)
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("inspector-note").assertDoesNotExist()
        compose.onAllNodesWithText("Seçili parça").assertCountEquals(0)
        selected = 3
        compose.waitForIdle()
        compose.onNodeWithTag("inspector-note").assertExists()
    }
}
