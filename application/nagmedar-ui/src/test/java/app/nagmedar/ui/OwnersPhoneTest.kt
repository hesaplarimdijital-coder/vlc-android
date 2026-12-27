package app.nagmedar.ui

import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.convert.ConvertOptions
import app.nagmedar.ui.convert.ConvertPreset
import app.nagmedar.ui.convert.ConvertProgress
import app.nagmedar.ui.convert.ConvertReason
import app.nagmedar.ui.convert.ConvertStatus
import app.nagmedar.ui.convert.ConvertStatusBar
import app.nagmedar.ui.convert.ConvertSurface
import app.nagmedar.ui.input.KeyChord
import app.nagmedar.ui.input.ShortcutId
import app.nagmedar.ui.input.ShortcutRegistry
import app.nagmedar.ui.music.MusicSamples
import app.nagmedar.ui.music.SmartListSurface
import app.nagmedar.ui.music.Track
import app.nagmedar.ui.music.TrackTech
import app.nagmedar.ui.network.LanState
import app.nagmedar.ui.network.NetworkProtocol
import app.nagmedar.ui.network.NetworkSamples
import app.nagmedar.ui.network.SampleNetworkBrowser
import app.nagmedar.ui.network.ServerDialogSurface
import app.nagmedar.ui.network.ServerDraft
import app.nagmedar.ui.radio.record.FakeControl
import app.nagmedar.ui.radio.record.FakeEnvironment
import app.nagmedar.ui.radio.record.FakeRecordingsData
import app.nagmedar.ui.radio.record.FakeTrackPlayer
import app.nagmedar.ui.radio.record.FolderState
import app.nagmedar.ui.radio.record.RecordedTrack
import app.nagmedar.ui.radio.record.RecordingSamples
import app.nagmedar.ui.radio.record.RecordingSchedule
import app.nagmedar.ui.radio.record.RecordingSettings
import app.nagmedar.ui.radio.record.RecordingsController
import app.nagmedar.ui.radio.record.RecordingsTab
import app.nagmedar.ui.radio.record.Repeat
import app.nagmedar.ui.screens.ShortcutEditor
import app.nagmedar.ui.search.PaletteSurface
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import app.nagmedar.ui.visual.VisualizerKind
import app.nagmedar.ui.visual.VisualizerPane
import app.nagmedar.ui.visual.VisualizerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 1.6.0: what did not fit the owner's phone (a Galaxy S24, 360 × 780 dp; the phone tests are 411 dp wide): texts cut,
 * a button left out, controls cut or broken over two rows, buttons under the mini player.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
class OwnersPhoneTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @After
    fun reset() {
        ShortcutRegistry.resume()
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) { content() }
            }
        }
        compose.waitForIdle()
    }

    private fun button(text: String) = compose.onNode(hasText(text) and hasClickAction())

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val found = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(found)
        return found.single()
    }

    /** Words left out at its end. (Not hasVisualOverflow: that is true for a fraction of a pixel, too.) */
    private val TextLayoutResult.cut get() = multiParagraph.didExceedMaxLines || (0 until lineCount).any { isLineEllipsized(it) }

    private val SemanticsNodeInteraction.box get() = fetchSemanticsNode().boundsInRoot

    /** Nothing of it is outside the window or cut by what scrolls. */
    private fun SemanticsNodeInteraction.assertWhole() {
        val node = fetchSemanticsNode()
        assertEquals("cut on its way across: ${node.config}", node.size.width.toFloat(), node.boundsInRoot.width, 1f)
        assertEquals("cut on its way down: ${node.config}", node.size.height.toFloat(), node.boundsInRoot.height, 1f)
    }

    private fun assertOneRow(nodes: List<SemanticsNodeInteraction>) {
        nodes.forEach { it.assertWhole(); it.assertHeightIsAtLeast(47.5.dp) }
        assertEquals("not on one row", 1, nodes.map { it.box.top }.distinct().size)
    }

    // ------------------------------------------------------------ Dönüştür

    private val lossy = List(3) { index ->
        Track(
            id = index.toLong(), uri = "file:///m/$index.mp3", title = "Parça $index", artist = "Şebnem Ağaoğlu", albumArtist = null, album = "Gece Yolcusu",
            genre = null, year = 1997, trackNumber = index + 1, discNumber = 1, durationMs = 241_000, folder = "/m",
            tech = TrackTech("mp3", "mp3", 44_100, 0, 2, isFloat = true),
        )
    }

    @Test
    fun whatAWaitingJobWaitsForIsWhole() {
        show {
            // the page's margins beside it
            Column(Modifier.padding(horizontal = 16.dp)) {
                ConvertStatusBar(
                    ConvertStatus.Running("a1", ConvertProgress(7, 12, "Göç", 0.1, 6, 1, 0, waiting = ConvertReason.Battery), queued = 0),
                    onCancel = {}, onDetails = {}, onDismiss = {},
                )
            }
        }
        val line = compose.onNodeWithText("Bekliyor: pil azaldı; şarj olunca sürecek.").layout()
        assertFalse(line.cut)
        assertEquals(2, line.lineCount)
    }

    /** The list under the line does not move at each track: as high for a long title as for a short one, the queue whole. */
    @Test
    fun aRunningJobsLineIsAsHighForEveryTitle() {
        var title by mutableStateOf("Göç")
        show {
            Column(Modifier.padding(horizontal = 16.dp)) {
                ConvertStatusBar(ConvertStatus.Running("a1", ConvertProgress(7, 12, title, 0.1, 6, 1, 0), queued = 2), onCancel = {}, onDetails = {}, onDismiss = {})
            }
        }
        val height = compose.onNodeWithTag("convert-status").box.height
        title = "Bir Başka Tepeden Bakınca Görünen Şehrin Uzun ve Kederli Akşamüstü Türküsü"
        compose.waitForIdle()
        assertEquals(height, compose.onNodeWithTag("convert-status").box.height, 0f)
        assertEquals(1, compose.onNodeWithTag("convert-status-line").layout().lineCount)
        assertFalse(compose.onNodeWithText("2 iş daha bekliyor").apply { assertWhole() }.layout().cut)
    }

    private fun assertTheWarningIsSeen() {
        show {
            // the window without the phone's status and navigation bars
            Box(Modifier.fillMaxSize().padding(top = 32.dp, bottom = 48.dp), contentAlignment = Alignment.Center) {
                ConvertSurface(lossy, ConvertOptions(ConvertPreset.Mp3V0), {}, engineAvailable = true, onPickFolder = {}, onStart = {}, onDismiss = {})
            }
        }
        // without scrolling: the warning, the folder that is still to be chosen, the buttons
        listOf("convert-lossy", "convert-folder", "convert-pick-folder", "convert-start").forEach { compose.onNodeWithTag(it).assertWhole() }
        // the sample rates on one row
        val rates = compose.onNodeWithTag("convert-rate").fetchSemanticsNode().children.map { it.positionInRoot.y }
        assertEquals(1, rates.distinct().size)
    }

    @Test
    fun theLossyWarningIsSeenWithoutScrolling() = assertTheWarningIsSeen()

    @Test @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun theLossyWarningIsSeenWithoutScrollingInEnglish() = assertTheWarningIsSeen()

    // ------------------------------------------------------------ Kısayollar

    private fun assertNamesFit(overrides: Map<ShortcutId, KeyChord?>) {
        show { Column(Modifier.verticalScroll(rememberScrollState())) { ShortcutEditor(overrides, {}) } }
        val res = compose.activity.resources
        ShortcutRegistry.defaults.forEach { shortcut ->
            val name = res.getString(shortcut.label)
            val text = compose.onNode(hasText(name) and hasAnyAncestor(hasTestTag("shortcut-${shortcut.id.name}")) and !hasClickAction())
            assertTrue("$name: ${text.layout().lineCount} lines", text.layout().lineCount <= 2)
        }
        val one = res.getString(ShortcutRegistry.default(ShortcutId.OpenNetwork).label)
        assertEquals(one, 1, compose.onNode(hasText(one) and !hasClickAction()).layout().lineCount)
    }

    @Test
    fun aCommandsNameTakesTwoLinesAtMost() = assertNamesFit(emptyMap())

    /** Every row with the way back to its default under it. */
    @Test
    fun aChangedCommandsNameTakesTwoLinesAtMost() = assertNamesFit(ShortcutId.entries.associateWith { null })

    @Test @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun aCommandsNameTakesTwoLinesAtMostInEnglish() {
        show { Column(Modifier.verticalScroll(rememberScrollState())) { ShortcutEditor(emptyMap(), {}) } }
        val res = compose.activity.resources
        ShortcutRegistry.defaults.forEach { shortcut ->
            val name = res.getString(shortcut.label)
            val lines = compose.onNode(hasText(name) and hasAnyAncestor(hasTestTag("shortcut-${shortcut.id.name}")) and !hasClickAction()).layout().lineCount
            assertTrue("$name: $lines lines", lines <= 2)
        }
    }

    // ------------------------------------------------------------ Ağ

    @Test
    fun allFiveProtocolsAreWhole() {
        show {
            ServerDialogSurface(ServerDraft().apply { protocol = NetworkProtocol.WebDav }, onSave = {}, onCancel = {})
        }
        assertOneRow(listOf("SMB", "FTP", "SFTP", "NFS", "WebDAV").map(::button))
        val control = compose.onNodeWithTag("server-protocol").apply { assertWhole() }.box
        val dialog = compose.onNodeWithTag("server-dialog").box
        assertTrue("$control in $dialog", control.right <= dialog.right)
    }

    /** A saved server changed: its removal on a line of its own, the two answers beside each other at the end of the next. */
    @Test
    fun aServersThreeButtonsAreWhole() {
        show { ServerDialogSurface(ServerDraft.of(NetworkSamples.store().rows.value.first()), onSave = {}, onCancel = {}) }
        val cancel = button("Vazgeç").apply { assertWhole() }.box
        val save = compose.onNodeWithTag("server-save").apply { assertWhole() }.box
        button("Sunucuyu kaldır").assertWhole()
        assertEquals(cancel.top, save.top)
        assertTrue("$cancel then $save", cancel.right < save.left)
    }

    @Test
    fun theSignInsButtonsRestClearOfTheMiniPlayer() {
        val player = 160.dp
        show {
            CompositionLocalProvider(LocalShellBottomPadding provides PaddingValues(bottom = player)) {
                SampleNetworkBrowser(lan = LanState.Available) { model -> model.open(NetworkSamples.store().rows.value.first { it.id == 1L }) }
            }
        }
        // the form's last choice is seen as well
        compose.onNode(hasText("Bu cihazda hatırla (şifreli)") and hasClickAction()).assertWhole()
        val top = compose.activity.window.decorView.height - with(compose.density) { player.toPx() }
        listOf(button("Vazgeç"), compose.onNodeWithTag("network-sign-in-go")).forEach {
            it.assertWhole()
            assertTrue("${it.box} under the player at $top", it.box.bottom <= top)
        }
    }

    /** About 154 dp for the form: the page's own top, the keyboard and the mini player take the rest. */
    @Test
    fun theFieldTypedInIsWholeOverTheKeyboard() {
        lateinit var view: View
        show {
            view = LocalView.current
            CompositionLocalProvider(LocalShellBottomPadding provides PaddingValues(bottom = 448.dp)) {
                SampleNetworkBrowser(lan = LanState.Available) { model -> model.open(NetworkSamples.store().rows.value.first { it.id == 1L }) }
            }
        }
        fun keyboard(height: Int) {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, height))
                .setVisible(WindowInsetsCompat.Type.ime(), height > 0)
                .build()
            compose.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(view, insets) }
            compose.waitForIdle()
        }
        val go = compose.onNodeWithTag("network-sign-in-go")
        // closed: the buttons are in sight
        go.assertWhole()
        keyboard(900)
        // open: they scroll with the form, and both fields are whole when they are typed in
        assertTrue(go.box.height < go.fetchSemanticsNode().size.height)
        listOf("server-user", "server-password").forEach {
            compose.onNodeWithTag(it).performScrollTo().performTextInput("arsiv")
            compose.waitForIdle()
            compose.onNodeWithTag(it).assertWhole()
        }
        go.performScrollTo().assertWhole()
        keyboard(0)
        go.assertWhole()
    }

    // ------------------------------------------------------------ Radyo › Kayıtlar

    private val zone = ZoneId.of("Europe/Istanbul")
    private val now = ZonedDateTime.of(2026, 10, 14, 9, 20, 0, 0, zone).toInstant().toEpochMilli()
    private val environment = FakeEnvironment()
    private lateinit var controller: RecordingsController

    private fun schedule() = RecordingSchedule.of(RecordingSamples.sabah, LocalDate.of(2026, 10, 14), 7, 30, 90, Repeat.Weekdays, zone, now, id = 1)

    private fun recordings(tracks: List<RecordedTrack> = emptyList(), onChooseFolder: () -> Unit = {}) {
        controller = RecordingsController(
            FakeRecordingsData(tracks, listOf(schedule())), FakeControl(), { RecordingSettings() }, environment, FakeTrackPlayer(),
            CoroutineScope(Dispatchers.Unconfined + SupervisorJob()), { now }, { zone }, Dispatchers.Unconfined,
        )
        show { RecordingsTab(controller, autoRefresh = false, zone = zone, onChooseFolder = onChooseFolder) }
    }

    @Test
    fun bothWaysOutOfALostFolderAreThere() {
        environment.place = FolderState.NoPermission("Müzik/Radyo kayıtları")
        var asked = 0
        recordings(onChooseFolder = { asked++ })
        val default = button("Varsayılan klasörü kullan").apply { assertWhole() }.box
        val choose = button("Klasör seç…").apply { assertWhole() }
        assertTrue("$default and ${choose.box}", choose.box.top >= default.bottom)
        choose.performClick()
        assertEquals(1, asked)
        // the card is as high as both of them need
        assertTrue(compose.onNodeWithTag("recordings-folder-denied").box.bottom > choose.box.bottom)
    }

    @Test
    fun aRecordedTracksNameHasItsRow() {
        recordings(listOf(RecordingSamples.track(1, RecordingSamples.sabah, "morning", now - 7_200_000, 0, "Sezen Aksu", "Hadi Bakalım", minutes = 2, complete = false)))
        val title = compose.onNodeWithText("Hadi Bakalım", useUnmergedTree = true)
        assertEquals(1, title.layout().lineCount)
        assertFalse(title.layout().cut)
        // the badge is on the line under the name; sharing is in the row's menu
        assertTrue(compose.onNodeWithTag("track-partial-1", useUnmergedTree = true).box.top >= title.box.bottom)
        compose.onNodeWithTag("track-share-1").assertDoesNotExist()
        compose.onNode(hasContentDescription("Hadi Bakalım için diğer işlemler")).performClick()
        compose.onNodeWithText("Paylaş").assertExists()
    }

    /** The window as the app opens it, over the page and its mini player, with every line it can have; the last case is a landscape phone. */
    private fun assertTheEditorsButtonsAreSeen() {
        recordings()
        compose.runOnIdle { controller.edit(schedule()) }
        compose.waitForIdle()
        listOf("schedule-delete", "schedule-cancel", "schedule-save").forEach { compose.onNodeWithTag(it).assertWhole() }
        compose.onNodeWithTag("schedule-save").assertIsDisplayed()
        listOf("Vazgeç", "Güncelle", "Zamanlamayı sil").forEach {
            assertFalse(it, compose.onNodeWithText(it, useUnmergedTree = true).layout().cut)
        }
    }

    @Test
    fun theEditorsButtonsAreSeen() = assertTheEditorsButtonsAreSeen()

    @Test @Config(qualifiers = "tr-w360dp-h480dp-xxhdpi")
    fun theEditorsButtonsAreSeenInAShortWindow() = assertTheEditorsButtonsAreSeen()

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi", fontScale = 1.5f)
    fun theEditorsButtonsAreSeenWithLargeText() {
        recordings()
        compose.runOnIdle { controller.schedule() }
        compose.waitForIdle()
        listOf("schedule-cancel", "schedule-save").forEach { compose.onNodeWithTag(it).assertWhole() }
    }

    // ------------------------------------------------------------ the rest

    /** As wide as the phone's player gives it. */
    private fun assertTheKindsAreOneRow(vararg names: String) {
        show { VisualizerPane(VisualizerKind.Vu, VisualizerState(), onKind = {}, modifier = Modifier.width(312.dp).height(460.dp), onFullScreen = {}) }
        assertOneRow(names.map(::button))
        names.forEach { assertEquals(it, 1, compose.onNodeWithText(it, useUnmergedTree = true).layout().lineCount) }
        assertOneRow(listOf(compose.onNodeWithTag("visualizer-full-screen")))
    }

    @Test
    fun theVisualizersKindsAreOneRow() = assertTheKindsAreOneRow("Spektrum", "VU metre", "Osiloskop")

    @Test @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun theVisualizersKindsAreOneRowInEnglish() = assertTheKindsAreOneRow("Spectrum", "VU meter", "Scope")

    private fun assertThePlaceholderIsWhole(text: String) {
        show { PaletteSurface(emptyList(), emptyList(), onRun = {}, onDismiss = {}) }
        assertFalse(compose.onNodeWithText(text).layout().cut)
    }

    @Test
    fun thePalettesPlaceholderIsWhole() = assertThePlaceholderIsWhole("Komut ya da ayar ara")

    @Test @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun thePalettesPlaceholderIsWholeInEnglish() = assertThePlaceholderIsWhole("Command or setting")

    @Test @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun aSmartListsCountIsOneLine() {
        show {
            Box(Modifier.fillMaxSize().padding(top = 32.dp, bottom = 48.dp), contentAlignment = Alignment.Center) {
                SmartListSurface(null, MusicSamples.tracks, MusicSamples.stats, 1_760_000_000_000L, onSave = {}, onDismiss = {})
            }
        }
        val count = compose.onNodeWithTag("smart-count").apply { assertWhole() }
        assertEquals(1, count.layout().lineCount)
        val save = compose.onNodeWithTag("smart-save").apply { assertWhole() }
        val cancel = button("Cancel").apply { assertWhole() }
        // beside the buttons where the three share the row, over them otherwise
        assertTrue("${count.box} and ${cancel.box}", count.box.right <= cancel.box.left || count.box.bottom <= save.box.top)
    }
}
