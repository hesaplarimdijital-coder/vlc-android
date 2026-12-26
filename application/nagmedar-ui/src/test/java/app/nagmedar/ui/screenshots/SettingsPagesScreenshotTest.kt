package app.nagmedar.ui.screenshots

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.audio.latency.AppliedLatency
import app.nagmedar.audio.latency.LatencyProfile
import app.nagmedar.audio.latency.LatencyProfiles
import app.nagmedar.audio.latency.OutputDeviceKey
import app.nagmedar.ui.NagmedarPreferences
import app.nagmedar.ui.R
import app.nagmedar.ui.audio.MusicSection
import app.nagmedar.ui.audio.latency.LatencySection
import app.nagmedar.ui.audio.latency.MemoryLatencyStore
import app.nagmedar.ui.backup.BackupSection
import app.nagmedar.ui.covers.CoversSection
import app.nagmedar.ui.lab.LabSection
import app.nagmedar.ui.library.LibraryScopes
import app.nagmedar.ui.library.LibrarySection
import app.nagmedar.ui.library.LibrarySourcesSection
import app.nagmedar.ui.library.SourceActions
import app.nagmedar.ui.library.SourceFolder
import app.nagmedar.ui.lyrics.LyricsSection
import app.nagmedar.ui.perf.PerformanceCard
import app.nagmedar.ui.perf.samplePerfView
import app.nagmedar.ui.podcast.CleanupPlan
import app.nagmedar.ui.podcast.PodcastSection
import app.nagmedar.ui.podcast.PodcastSettings
import app.nagmedar.ui.podcast.StorageUsage
import app.nagmedar.ui.prefs.AllSettingsScreen
import app.nagmedar.ui.radio.record.RadioRecordingSection
import app.nagmedar.ui.remoteaccess.RemoteAccessControl
import app.nagmedar.ui.remoteaccess.RemoteAccessSection
import app.nagmedar.ui.remoteaccess.RemoteAccessSettings
import app.nagmedar.ui.screens.AppearanceSection
import app.nagmedar.ui.screens.DeveloperRow
import app.nagmedar.ui.screens.HelpSection
import app.nagmedar.ui.screens.InputSection
import app.nagmedar.ui.screens.SettingsSection
import app.nagmedar.ui.screens.ShortcutEditor
import app.nagmedar.ui.scrobble.ScrobbleActions
import app.nagmedar.ui.scrobble.ScrobbleContent
import app.nagmedar.ui.scrobble.ScrobbleRow
import app.nagmedar.ui.scrobble.ScrobbleServiceId
import app.nagmedar.ui.scrobble.SignInState
import app.nagmedar.ui.sleep.Alarm
import app.nagmedar.ui.sleep.AlarmSection
import app.nagmedar.ui.tags.TagEditorSection
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import app.nagmedar.ui.visual.VisualizerSection
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.videolan.tools.NAGMEDAR_CROSSFADE_MS
import org.videolan.tools.NAGMEDAR_MUSIC_ENGINE
import org.videolan.tools.NAGMEDAR_REPLAYGAIN_ALBUM
import org.videolan.tools.NAGMEDAR_REPLAYGAIN_MODE

/**
 * 1.6.0 (Y12, İ4): every page of Settings without its paragraphs, as it opens and with every ⓘ opened: on a phone and a
 * wide window, dark and light. "general": help, appearance, input, library, music; "playback": latency, scrobble,
 * visualiser, alarm, podcasts; "files": radio recording, lyrics, covers, tags, remote access, backup, performance, Lab;
 * then the shortcuts, and VLC's pages ("All settings") with long summaries behind their ⓘ.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsPagesScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private object NoControl : RemoteAccessControl {
        override fun start() = Unit
        override fun stop() = Unit
        override fun restart() = Unit
        override fun showAddresses() = Unit
        override fun showHowItWorks() = Unit
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save(name, bitmap)
    }

    private fun run(name: String, theme: ThemeMode, input: InputMode, group: @Composable () -> Unit) {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = theme, inputMode = input) {
                Column(Modifier.fillMaxSize().background(NagTheme.colors.background).verticalScroll(rememberScrollState())) { group() }
            }
        }
        shot("settings-pages-$name")
        val buttons = compose.onAllNodes(hasTestTag("explain"))
        repeat(buttons.fetchSemanticsNodes().size) { buttons[it].performSemanticsAction(SemanticsActions.OnClick) }
        shot("settings-pages-$name-open")
    }

    private fun prefs(name: String) = NagmedarPreferences(compose.activity.getSharedPreferences("settings-pages-$name", Context.MODE_PRIVATE))

    @Composable
    private fun A() {
        HelpSection({}, {})
        AppearanceSection(remember { prefs("a") })
        InputSection(remember { prefs("i") })
        LibrarySourcesSection(
            LibraryScopes.Empty.plus(LibrarySection.Music, SourceFolder("/storage/emulated/0/Music")),
            SourceActions(emptyList(), emptyList(), {}, { _, _ -> }, { _, _ -> }, { _, _ -> }),
            {},
        )
        val music = compose.activity.getSharedPreferences("settings-pages-music", Context.MODE_PRIVATE)
        music.edit().putBoolean(NAGMEDAR_MUSIC_ENGINE, true).putInt(NAGMEDAR_CROSSFADE_MS, 4000).putString(NAGMEDAR_REPLAYGAIN_MODE, NAGMEDAR_REPLAYGAIN_ALBUM).commit()
        MusicSection(engineAvailable = true, settings = music, usbDacs = emptyList(), signalPath = null, outputDevice = null, onOpenEqualizer = {})
    }

    @Composable
    private fun B() {
        val buds = OutputDeviceKey(LatencyProfiles.TYPE_BLUETOOTH_A2DP, "Galaxy Buds2 Pro", "AA:BB:CC:DD:EE:FF")
        LatencySection(store = MemoryLatencyStore(listOf(LatencyProfile(buds, 180, measured = true, spreadMs = 4))), active = buds, applied = flowOf(AppliedLatency(buds, 180, null)))
        ScrobbleContent(
            listOf(
                ScrobbleRow(ScrobbleServiceId.LastFm, true, "ada_karan", true, 4, false),
                ScrobbleRow(ScrobbleServiceId.ListenBrainz, true, null, false, 0, false),
            ),
            SignInState.Open(ScrobbleServiceId.ListenBrainz),
            ScrobbleActions(),
        )
        VisualizerSection(remember { prefs("v") }, batteryWh = 44.66)
        AlarmSection(initial = Alarm(enabled = true, hour = 7, minute = 15), exact = false, playlists = emptyList())
        PodcastSection(settings = PodcastSettings(storageLimitGb = 2), usage = StorageUsage(3, 120_000_000, CleanupPlan(emptyList(), 120_000_000, 2_000_000_000, false)), notificationsBlocked = false)
    }

    @Composable
    private fun C() {
        RadioRecordingSection(remember { prefs("r") })
        LyricsSection(online = true, kept = 37)
        CoversSection(online = true, kept = 58)
        TagEditorSection(backups = 12 to 3_400_000L)
        val p = compose.activity.getSharedPreferences("settings-pages-ra", Context.MODE_PRIVATE)
        RemoteAccessSection(remember { RemoteAccessSettings(p, NoControl).also { it.enable(true) } })
        BackupSection(lastBackup = 1_790_000_000_000L)
        SettingsSection(stringResource(R.string.nag_perf_title)) { PerformanceCard(samplePerfView(), {}, {}) }
        DeveloperRow(true) {}
        LabSection(section = { title, content -> SettingsSection(title, content = content) })
    }

    @Composable
    private fun D() {
        ShortcutEditor(emptyMap(), {})
    }

    @Test @Config(qualifiers = "tr-w360dp-h3300dp-mdpi")
    fun generalPhoneDark() = run("general-phone-dark", ThemeMode.Dark, InputMode.Touch) { A() }

    @Test @Config(qualifiers = "tr-w360dp-h3300dp-mdpi")
    fun generalPhoneLight() = run("general-phone-light", ThemeMode.Light, InputMode.Touch) { A() }

    @Test @Config(qualifiers = "tr-w1280dp-h2200dp-mdpi-keysexposed-qwerty")
    fun generalWideDark() = run("general-wide-dark", ThemeMode.Dark, InputMode.Pointer) { A() }

    @Test @Config(qualifiers = "tr-w900dp-h2600dp-mdpi")
    fun generalWideLight() = run("general-wide-light", ThemeMode.Light, InputMode.Touch) { A() }

    @Test @Config(qualifiers = "tr-w360dp-h3300dp-mdpi")
    fun playbackPhoneDark() = run("playback-phone-dark", ThemeMode.Dark, InputMode.Touch) { B() }

    @Test @Config(qualifiers = "tr-w360dp-h3300dp-mdpi")
    fun playbackPhoneLight() = run("playback-phone-light", ThemeMode.Light, InputMode.Touch) { B() }

    @Test @Config(qualifiers = "tr-w1280dp-h2200dp-mdpi-keysexposed-qwerty")
    fun playbackWideDark() = run("playback-wide-dark", ThemeMode.Dark, InputMode.Pointer) { B() }

    @Test @Config(qualifiers = "tr-w900dp-h2600dp-mdpi")
    fun playbackWideLight() = run("playback-wide-light", ThemeMode.Light, InputMode.Touch) { B() }

    @Test @Config(qualifiers = "tr-w360dp-h4200dp-mdpi")
    fun filesPhoneDark() = run("files-phone-dark", ThemeMode.Dark, InputMode.Touch) { C() }

    @Test @Config(qualifiers = "tr-w360dp-h4200dp-mdpi")
    fun filesPhoneLight() = run("files-phone-light", ThemeMode.Light, InputMode.Touch) { C() }

    @Test @Config(qualifiers = "tr-w1280dp-h3200dp-mdpi-keysexposed-qwerty")
    fun filesWideDark() = run("files-wide-dark", ThemeMode.Dark, InputMode.Pointer) { C() }

    @Test @Config(qualifiers = "tr-w900dp-h3600dp-mdpi")
    fun filesWideLight() = run("files-wide-light", ThemeMode.Light, InputMode.Touch) { C() }

    @Test @Config(qualifiers = "tr-w360dp-h1600dp-mdpi")
    fun shortcutsPhoneDark() = run("shortcuts-phone-dark", ThemeMode.Dark, InputMode.Touch) { D() }

    @Test @Config(qualifiers = "tr-w360dp-h1600dp-mdpi")
    fun shortcutsPhoneLight() = run("shortcuts-phone-light", ThemeMode.Light, InputMode.Touch) { D() }

    @Test @Config(qualifiers = "tr-w1280dp-h900dp-mdpi-keysexposed-qwerty")
    fun shortcutsWideDark() = run("shortcuts-wide-dark", ThemeMode.Dark, InputMode.Pointer) { D() }

    @Test @Config(qualifiers = "tr-w900dp-h1100dp-mdpi")
    fun shortcutsWideLight() = run("shortcuts-wide-light", ThemeMode.Light, InputMode.Touch) { D() }

    /** VLC's own pages: a short summary stays on its line, a long one is behind the line's ⓘ. */
    private fun allSettings(name: String, theme: ThemeMode, input: InputMode) {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = theme, inputMode = input) {
                Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) { AllSettingsScreen({}, {}, requestedKey = "audio_ducking") }
            }
        }
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("explain")).fetchSemanticsNodes().isNotEmpty() }
        shot("settings-pages-all-$name")
        val buttons = compose.onAllNodes(hasTestTag("explain"))
        repeat(buttons.fetchSemanticsNodes().size) { buttons[it].performSemanticsAction(SemanticsActions.OnClick) }
        shot("settings-pages-all-$name-open")
    }

    @Test @Config(qualifiers = "tr-w360dp-h1800dp-mdpi")
    fun allSettingsPhoneDark() = allSettings("phone-dark", ThemeMode.Dark, InputMode.Touch)

    @Test @Config(qualifiers = "tr-w900dp-h1500dp-mdpi")
    fun allSettingsWideLight() = allSettings("wide-light", ThemeMode.Light, InputMode.Touch)
}
