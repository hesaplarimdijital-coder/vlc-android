package app.nagmedar.ui.radio

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.playback.RadioMetadata
import app.nagmedar.ui.shell.LocalWidthClass
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowToast

/** S-1106: the radio screen's tabs (1.6.0: favourites, Keşfet, recent; the imported stations in its menu), the now-playing strip, and what the lists say while empty. */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w1280dp-h900dp-mdpi-keysexposed-qwerty")
class RadioTabsPageTest {

    @get:Rule
    val compose = createComposeRule()

    private val directory = FakeDirectory()
    private val library = FakeLibrary()
    private val sink = RecordingSink()
    private val onAir = MutableStateFlow<RadioNow?>(null)
    private var now = 1_760_000_000_000L
    private var imports = 0
    private var toggles = 0

    private fun show(width: WidthClass = WidthClass.Large, input: InputMode = InputMode.Pointer, onSearch: (() -> Unit)? = null): RadioController {
        val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        val controller = RadioController(directory, library, RadioPlayer(directory, library, sink, { now }, clickScope = inlineClicks()), scope, { now }, debounceMs = 0, playingNow = onAir, work = Dispatchers.Unconfined)
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = input) {
                CompositionLocalProvider(LocalWidthClass provides width) {
                    RadioPage(controller, onImport = { imports++ }, onTogglePlay = { toggles++ }, now = { now }, onSearch = onSearch)
                }
            }
        }
        compose.waitForIdle()
        return controller
    }

    private fun tab(name: String) {
        compose.onNodeWithTag("radio-tab-$name").performClick()
        compose.waitForIdle()
    }

    private fun options() {
        compose.onNodeWithContentDescription("Seçenekler").performClick()
        compose.waitForIdle()
    }

    @Test
    fun theTabsAreThereAndKesfetOpensWithNoFavourite() {
        show()
        listOf("favourites", "discover", "recent").forEach { compose.onNodeWithTag("radio-tab-$it").assertExists() }
        compose.onNodeWithTag("radio-tab-imported").assertDoesNotExist()
        compose.onNodeWithTag("radio-tab-recordings").assertDoesNotExist()
        compose.onNodeWithTag("radio-search-field").assertExists()
        compose.onNodeWithText("Radio Browser", substring = true).assertDoesNotExist()
    }

    @Test
    fun withAFavouriteItOpensOnTheFavouritesAndAsksTheDirectoryNothing() {
        runBlocking { library.favourite(RadioSamples.jazz, true) }
        show()
        compose.onNodeWithTag("station-a1-caz").assertExists()
        compose.onNodeWithTag("radio-search-field").assertDoesNotExist()
        assertEquals(0, directory.searches.size)
    }

    @Test
    fun theMenuHasTheImportAndTheImportedStationsWhenThereAreSome() {
        val controller = show()
        options()
        compose.onNodeWithText("İçe aktarılanlar").assertDoesNotExist()
        compose.onNodeWithText("Dosya içe aktar…").performClick()
        compose.waitForIdle()
        assertEquals(1, imports)
        controller.import(javaClass.getResourceAsStream("/radio/stations.m3u8")!!.use { it.readBytes() }, "stations.m3u8")
        tab("recent")
        options()
        compose.onNodeWithText("İçe aktarılanlar").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Nağmedar Test FM (MP3)").assertExists()
        // back to the tab it was opened from
        compose.onNodeWithTag("radio-imported-back").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("radio-empty-recent").assertExists()
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun onAPhoneTheFourTabsFitAndTheChipOpensTheRadioSearch() {
        runBlocking { library.favourite(RadioSamples.jazz, true) }
        var elsewhere = 0
        show(WidthClass.Compact, onSearch = { elsewhere++ })
        compose.onNodeWithTag("radio-search-field").assertDoesNotExist()
        compose.onNodeWithContentDescription("Radyo ara").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("radio-search-field").assertIsFocused()
        assertEquals(0, elsewhere)
        // on Keşfet the box is there: no second way to it
        compose.onNodeWithTag("music-search").assertDoesNotExist()
    }

    /** 1.6.0: one search field on a tablet's page: Keşfet's own, none of the app's over the band. */
    @Test @Config(qualifiers = "tr-w1280dp-h900dp-mdpi")
    fun aTabletsPageHasOneSearchField() {
        show(input = InputMode.Touch, onSearch = {})
        compose.onNodeWithTag("radio-search-field").assertExists()
        compose.onNodeWithTag("music-search").assertDoesNotExist()
        tab("favourites")
        compose.onNodeWithTag("music-search").assertDoesNotExist()
    }

    @Test
    fun emptyListsSayWhatTheyAreFor() {
        val controller = show()
        tab("favourites")
        compose.onNodeWithTag("radio-empty-favourites").assertExists()
        compose.onNodeWithText("Henüz favori radyo yok").assertExists()
        tab("recent")
        compose.onNodeWithText("Henüz bir şey çalınmadı").assertExists()
        controller.select(RadioTab.Imported)
        compose.waitForIdle()
        compose.onNodeWithText("İçe aktarılan radyo yok").assertExists()
    }

    @Test
    fun theEmptyListsOfferTheSearchAndTheImport() {
        val controller = show()
        tab("favourites")
        compose.onNodeWithText("Radyo ara").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("radio-search-field").assertExists()
        controller.select(RadioTab.Imported)
        compose.waitForIdle()
        compose.onNodeWithText("Dosya içe aktar…").performClick()
        assertEquals(1, imports)
    }

    @Test
    fun theStarPutsAStationInFavourites() {
        directory.onSearch = { listOf(RadioSamples.jazz) }
        show()
        compose.onNodeWithTag("favourite-a1-caz").performClick()
        compose.waitForIdle()
        tab("favourites")
        compose.onNodeWithTag("station-a1-caz").assertExists()
        // and takes it out again
        compose.onNodeWithTag("favourite-a1-caz").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("radio-empty-favourites").assertExists()
    }

    @Test
    fun theRecentTabListsWhatPlayedAndTheMenuForgetsIt() {
        directory.onSearch = { listOf(RadioSamples.jazz) }
        show()
        compose.onNodeWithTag("station-a1-caz").performClick()
        compose.waitForIdle()
        tab("recent")
        compose.onNodeWithTag("station-a1-caz").assertExists()
        compose.onAllNodesWithContentDescription("Gece Cazı için diğer işlemler")[0].performClick()
        compose.onNodeWithText("Son çalınanlardan kaldır").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("radio-empty-recent").assertExists()
        assertEquals("“Gece Cazı” kaldırıldı", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun importedStationsAreListedWithTheImportButtonAndRemovedFromTheMenu() {
        val controller = show()
        controller.import(javaClass.getResourceAsStream("/radio/stations.m3u8")!!.use { it.readBytes() }, "stations.m3u8")
        compose.waitForIdle()
        compose.onNodeWithTag("radio-import").assertExists()
        compose.onNodeWithText("Nağmedar Test FM (MP3)").assertExists()
        assertEquals("2 radyo içe aktarıldı", ShadowToast.getTextOfLatestToast())
        compose.onNodeWithTag("radio-import").performClick()
        assertEquals(1, imports)
        // an imported station has no directory id: there is no vote in its menu
        compose.onAllNodesWithContentDescription("için diğer işlemler", substring = true)[0].performClick()
        compose.onNodeWithText("Radyoyu kaldır").assertExists()
        compose.onNodeWithText("Bu radyoya oy ver").assertDoesNotExist()
        compose.onNodeWithText("Radyoyu kaldır").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Nağmedar Test FM (AAC)").assertDoesNotExist()
        compose.onNodeWithText("Nağmedar Test FM (MP3)").assertExists()
    }

    @Test
    fun anImportOfKnownStationsSaysTheyWereAlreadyThere() {
        val controller = show()
        val file = javaClass.getResourceAsStream("/radio/stations.m3u8")!!.use { it.readBytes() }
        controller.import(file, "stations.m3u8")
        compose.waitForIdle()
        controller.import(file, "stations.m3u8")
        compose.waitForIdle()
        assertEquals("2 radyo zaten kayıtlıydı", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun thereIsNoStripUntilSomethingPlays() {
        show()
        compose.onNodeWithTag("radio-now").assertDoesNotExist()
    }

    @Test
    fun theStripShowsTheStationAsLiveWhenTheStreamSendsNoTitle() {
        show()
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", null), playing = true)
        compose.waitForIdle()
        compose.onNodeWithTag("radio-now-title").assertTextEquals("Gece Cazı")
        compose.onNodeWithTag("radio-now-line").assertTextEquals("Canlı yayın")
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun aPhoneHasNoStripForItsMiniPlayerSaysIt() {
        directory.onSearch = { RadioSamples.all }
        show(WidthClass.Compact)
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", null), playing = true)
        compose.waitForIdle()
        compose.onNodeWithTag("radio-now").assertDoesNotExist()
        compose.onNodeWithText("Çalıyor · Türkiye · jazz").assertExists()
    }

    /** 1.6.0: with no strip on a phone, a new song is still said to a screen reader, once: a wide window's strip says it itself. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun aPhoneSaysANewSongToAScreenReader() {
        show(WidthClass.Compact)
        val said = compose.onNodeWithTag("radio-now-said")
        said.assertDoesNotExist()
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", "Miles Davis - So What"), playing = true)
        compose.waitForIdle()
        said.assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)).assertContentDescriptionEquals("So What, Miles Davis")
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", "Bill Evans - Waltz for Debby"), playing = true)
        compose.waitForIdle()
        said.assertContentDescriptionEquals("Waltz for Debby, Bill Evans")
    }

    @Test
    fun aWideWindowsStripSaysItAlone() {
        show()
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", "Miles Davis - So What"), playing = true)
        compose.waitForIdle()
        compose.onNodeWithTag("radio-now-said").assertDoesNotExist()
        compose.onNodeWithTag("radio-now-title").assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun everyControlOfAPhonesKesfetIsAThumbsSizeAndNamed() {
        directory.onSearch = { RadioSamples.all }
        show(WidthClass.Compact, input = InputMode.Touch)
        val nodes = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        val min = with(compose.density) { 47.5.dp.toPx() }
        // the search's text field is as high as its line: the box around it is the target
        val controls = nodes.filter { SemanticsProperties.EditableText !in it.config }
        val small = controls.filter { it.size.width < min || it.size.height < min }
        assertEquals(emptyList<String>(), small.map { "${it.config} ${it.size}" })
        val unnamed = controls.filter { SemanticsProperties.Text !in it.config && SemanticsProperties.ContentDescription !in it.config }
        assertEquals(emptyList<String>(), unnamed.map { "${it.config}" })
    }

    @Test
    fun theStripFollowsTheTitleTheStreamSends() {
        show()
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", "Miles Davis - So What"), playing = true)
        compose.waitForIdle()
        compose.onNodeWithTag("radio-now-title").assertTextEquals("So What")
        compose.onNodeWithTag("radio-now-line").assertTextEquals("Miles Davis · Gece Cazı")
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", "Bill Evans - Waltz for Debby"), playing = true)
        compose.waitForIdle()
        compose.onNodeWithTag("radio-now-title").assertTextEquals("Waltz for Debby")
    }

    @Test
    fun theStripPausesAndEndsWithTheStream() {
        show()
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", null), playing = true)
        compose.waitForIdle()
        compose.onNodeWithTag("radio-now-toggle").performClick()
        assertEquals(1, toggles)
        onAir.value = null
        compose.waitForIdle()
        compose.onNodeWithTag("radio-now").assertDoesNotExist()
    }

    private fun bounds(tag: String) = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    /** 1.6.0: the page's "⋮" belongs to its header: over the rows' "⋯", in the middle of the title's line; the strip ends where the box does. */
    @Test
    fun onAWideWindowTheHeadersEndIsTheRowsEnd() {
        directory.onSearch = { listOf(RadioSamples.classical) }
        val controller = show()
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", null), playing = true)
        compose.waitForIdle()
        val options = bounds("radio-options")
        val more = compose.onNodeWithContentDescription("${RadioSamples.classical.name} için diğer işlemler").getUnclippedBoundsInRoot()
        assertEquals(more.right.value, options.right.value, 1f)
        val title = compose.onNodeWithText("Radyo").getUnclippedBoundsInRoot()
        assertEquals(((title.top + title.bottom) / 2).value, ((options.top + options.bottom) / 2).value, 1f)
        // the box's words stand 12 dp inside it, the strip's content 8 dp inside the strip
        val end = bounds("radio-search-field").right.value + 12
        assertEquals(end, bounds("radio-now").right.value + 8, 1f)
        controller.import(javaClass.getResourceAsStream("/radio/stations.m3u8")!!.use { it.readBytes() }, "stations.m3u8")
        controller.select(RadioTab.Imported)
        compose.waitForIdle()
        assertEquals(end, bounds("radio-import").right.value, 1f)
    }

    /** A window narrower than the column: the header ends where the rows do there too. */
    @Test @Config(qualifiers = "tr-w800dp-h900dp-mdpi")
    fun inANarrowerWindowTheHeadersEndIsTheRowsEndToo() {
        directory.onSearch = { listOf(RadioSamples.classical) }
        show(WidthClass.Medium, InputMode.Touch)
        val more = compose.onNodeWithContentDescription("${RadioSamples.classical.name} için diğer işlemler").getUnclippedBoundsInRoot()
        assertEquals(more.right.value, bounds("radio-options").right.value, 1f)
    }
}
