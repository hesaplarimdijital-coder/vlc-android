package app.nagmedar.ui.radio

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.playback.RadioMetadata
import app.nagmedar.ui.shell.LocalWidthClass
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowToast

/** S-1105, 1.6.0: the radio screen's Keşfet: stations listed and played with a click or Enter, the row of lists, the filters, the menu, and its states. */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w1280dp-h900dp-mdpi-keysexposed-qwerty")
class RadioPageTest {

    @get:Rule
    val compose = createComposeRule()

    private val directory = FakeDirectory()
    private val library = FakeLibrary()
    private val sink = RecordingSink()
    private var now = 1_760_000_000_000L
    private val copied = mutableListOf<Station>()
    private var searchHandled = 0
    private lateinit var inputModes: InputModeManager
    private val onAir = MutableStateFlow<RadioNow?>(null)
    private var toggles = 0

    private fun show(searchRequested: Boolean = false, width: WidthClass = WidthClass.Large, home: String? = null): RadioController {
        val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        val controller = RadioController(directory, library, RadioPlayer(directory, library, sink, { now }, clickScope = inlineClicks()), scope, { now }, debounceMs = 0, playingNow = onAir, home = home)
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Pointer) {
                CompositionLocalProvider(LocalWidthClass provides width) {
                    inputModes = LocalInputModeManager.current
                    RadioPage(
                        controller,
                        searchRequested = searchRequested,
                        onSearchHandled = { searchHandled++ },
                        onCopyAddress = { copied += it },
                        onTogglePlay = { toggles++ },
                        now = { now },
                    )
                }
            }
        }
        compose.waitForIdle()
        return controller
    }

    @Test
    fun theStationsAreListedWithTheirCountryAndGenre() {
        directory.onSearch = { RadioSamples.all }
        val controller = show()
        compose.onNodeWithTag("station-a1-caz").assertExists()
        compose.onNodeWithText("Gece Cazı").assertExists()
        compose.onNodeWithText("Haber Hattı").assertExists()
        compose.onNodeWithText("Türkiye · jazz").assertExists()
        compose.onNodeWithText("Almanya · classical").assertExists()
        // the codec and the bitrate on a wide window; the votes only where the list is ordered by them
        compose.onNodeWithText("MP3 · 128 kbps").assertExists()
        compose.onNodeWithText("18.402 oy").assertDoesNotExist()
        controller.search.sort(StationOrder.Votes)
        compose.waitForIdle()
        compose.onNodeWithText("18.402 oy").assertExists()
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
    fun aPhonesRowHasNoCodecAndSaysTheVotesOnItsLine() {
        directory.onSearch = { RadioSamples.all }
        val controller = show(width = WidthClass.Compact)
        compose.onNodeWithText("Türkiye · jazz").assertExists()
        compose.onNodeWithText("MP3", substring = true).assertDoesNotExist()
        controller.search.sort(StationOrder.Votes)
        compose.waitForIdle()
        compose.onNodeWithText("Türkiye · jazz · 18.402 oy").assertExists()
    }

    @Test
    fun theStationOnTheAirIsMarkedAndAClickPausesIt() {
        directory.onSearch = { RadioSamples.all }
        show()
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", null), playing = true)
        compose.waitForIdle()
        compose.onNodeWithText("Çalıyor · Türkiye · jazz").assertExists()
        compose.onNodeWithTag("station-a1-caz").performClick()
        compose.waitForIdle()
        assertEquals(1, toggles)
        assertTrue("not started again", sink.played.isEmpty())
        // its menu says the same
        compose.onAllNodesWithContentDescription("Gece Cazı için diğer işlemler")[0].performClick()
        compose.onNodeWithText("Duraklat").performClick()
        assertEquals(2, toggles)
        // paused it stays marked, and a click resumes it
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", null), playing = false, paused = true)
        compose.waitForIdle()
        compose.onNodeWithText("Duraklatıldı · Türkiye · jazz").assertExists()
        compose.onNodeWithTag("station-a1-caz").performClick()
        assertEquals(3, toggles)
        // another one is started
        compose.onNodeWithTag("station-b2-haber").performClick()
        compose.waitForIdle()
        assertEquals("b2-haber", sink.played.single().station.uuid)
        assertEquals(3, toggles)
    }

    /** 1.6.0: a station tapped is the one on the air before its sound comes: marked, but not "Duraklatıldı". */
    @Test
    fun aStationThatConnectsIsNotCalledPaused() {
        directory.onSearch = { RadioSamples.all }
        show()
        onAir.value = RadioNow(RadioSamples.jazz, RadioMetadata.display("Gece Cazı", null), playing = false)
        compose.waitForIdle()
        compose.onNodeWithText("Duraklatıldı", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Çalıyor", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Türkiye · jazz").assertExists()
    }

    @Test
    fun itOpensOnTheDevicesCountryWithTheWorldOneTapAway() {
        show(home = "TR")
        assertEquals(StationQuery(filters = StationFilters(countryCode = "TR"), order = StationOrder.Popularity), directory.searches.single())
        chip("radio-filter-country", "Türkiye").assertIsSelected()
        chip("radio-popular", "Popüler").assertIsNotSelected().performClick()
        compose.waitForIdle()
        assertEquals(null, directory.searches.last().filters.countryCode)
        chip("radio-popular", "Popüler").assertIsSelected()
        // and the country one tap back
        chip("radio-filter-country", "Türkiye").assertIsNotSelected().performClick()
        compose.waitForIdle()
        assertEquals("TR", directory.searches.last().filters.countryCode)
        chip("radio-filter-country", "Türkiye").assertIsSelected()
    }

    /** The control with [text] in the element tagged [tag]. */
    private fun chip(tag: String, text: String) = compose.onNode(hasText(text) and hasClickAction() and hasAnyAncestor(hasTestTag(tag)))

    @Test
    fun aForeignNameNotFoundInTheCountryIsSearchedInTheWorld() {
        directory.onSearch = { query -> if (query.filters.countryCode == null) listOf(RadioSamples.classical) else emptyList() }
        show(home = "TR")
        compose.onNodeWithTag("radio-search-field").performTextInput("klasik")
        compose.waitForIdle()
        compose.onNodeWithTag("radio-none").assertExists()
        compose.onNodeWithText("Filtreleri temizle").assertDoesNotExist()
        compose.onNodeWithText("Bütün dünyada ara").performClick()
        compose.waitForIdle()
        assertEquals("klasik", directory.searches.last().text)
        compose.onNodeWithTag("station-c3-klasik").assertExists()
    }

    @Test
    fun aClickPlaysTheStation() {
        directory.onSearch = { RadioSamples.all }
        directory.onClick = { StationClick("https://cdn.example/live", null) }
        show()
        compose.onNodeWithTag("station-b2-haber").performClick()
        compose.waitForIdle()
        assertEquals("b2-haber", sink.played.single().station.uuid)
        assertEquals(listOf("b2-haber"), directory.clicks.toList())
    }

    @Test
    fun enterPlaysTheStationThatHasTheKeyboard() {
        directory.onSearch = { RadioSamples.all }
        show()
        // a focus ring needs the keyboard: the touch mode does not give it to a row
        compose.runOnIdle { inputModes.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
        compose.onNodeWithTag("station-c3-klasik").apply {
            requestFocus()
            performKeyInput { pressKey(Key.Enter) }
        }
        compose.waitForIdle()
        assertEquals("c3-klasik", sink.played.single().station.uuid)
    }

    @Test
    fun theMenuVotesAndCopiesTheAddress() {
        directory.onSearch = { listOf(RadioSamples.jazz) }
        show().search.sort(StationOrder.Votes)
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Gece Cazı için diğer işlemler")[0].performClick()
        compose.onNodeWithText("Akış adresini kopyala").performClick()
        compose.waitForIdle()
        assertEquals(listOf(RadioSamples.jazz.streamUrl), copied.map { it.streamUrl })
        compose.onAllNodesWithContentDescription("Gece Cazı için diğer işlemler")[0].performClick()
        compose.onNodeWithText("Bu radyoya oy ver").performClick()
        compose.waitForIdle()
        assertEquals(listOf("a1-caz"), directory.votes.toList())
        assertEquals("Gece Cazı için oy verdiniz", ShadowToast.getTextOfLatestToast())
        // the vote is counted in the row, and the menu says it was cast
        compose.onNodeWithText("18.403 oy").assertExists()
        compose.onAllNodesWithContentDescription("Gece Cazı için diğer işlemler")[0].performClick()
        compose.onNodeWithText("Son bir günde oy verildi").assertExists()
    }

    @Test
    fun theSearchShortcutPutsTheKeyboardInTheBox() {
        show(searchRequested = true)
        compose.onNodeWithTag("radio-search-field").assertIsFocused()
        assertEquals(1, searchHandled)
    }

    @Test
    fun whatIsTypedIsSearched() {
        val controller = show()
        compose.onNodeWithTag("radio-search-field").performTextInput("gece")
        compose.waitForIdle()
        assertEquals("gece", directory.searches.last().text)
        assertEquals("gece", controller.search.text)
    }

    @Test
    fun aCountryIsPickedFromTheDirectorysListWithTheDevicesFirst() {
        directory.countriesList = listOf(DirectoryCountry("Germany", "DE", 600), DirectoryCountry("Turkey", "TR", 800), DirectoryCountry("Austria", "AT", 300))
        val controller = show(home = "TR")
        chip("radio-filter-country", "Türkiye").performClick()
        compose.onNodeWithText("Avusturya").assertExists()
        compose.onNodeWithText("Almanya").performClick()
        compose.waitForIdle()
        assertEquals("DE", directory.searches.last().filters.countryCode)
        assertEquals("DE", controller.search.country)
        chip("radio-filter-country", "Almanya").assertIsSelected()
    }

    @Test
    fun withNoCountryKnownTheChipOffersTheList() {
        directory.countriesList = listOf(DirectoryCountry("Germany", "DE", 600))
        show()
        chip("radio-popular", "Popüler").assertIsSelected()
        chip("radio-filter-country", "Ülke").performClick()
        compose.onNodeWithText("Almanya").performClick()
        compose.waitForIdle()
        assertEquals("DE", directory.searches.last().filters.countryCode)
    }

    @Test
    fun aGenreIsPickedAndTheFiltersPanelClearsIt() {
        directory.tagsList = listOf(DirectoryTag("jazz", 400), DirectoryTag("pop", 900))
        show(home = "TR")
        chip("radio-filter-tag", "Tür").performClick()
        compose.onNodeWithText("jazz").performClick()
        compose.waitForIdle()
        assertEquals(StationFilters(countryCode = "TR", tag = "jazz"), directory.searches.last().filters)
        chip("radio-filter-tag", "jazz").assertIsSelected()
        compose.onNodeWithTag("radio-filter").performClick()
        compose.onNodeWithTag("radio-filters-clear").performClick()
        compose.waitForIdle()
        assertEquals(StationFilters(countryCode = "TR"), directory.searches.last().filters)
    }

    @Test
    fun aCodecAndABitrateAreFilters() {
        show()
        compose.onNodeWithTag("radio-filter-codec").assertDoesNotExist()
        compose.onNodeWithTag("radio-filter").performClick()
        compose.onNodeWithTag("radio-filter-codec").performClick()
        compose.onNodeWithText("FLAC").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("radio-filter-bitrate").performClick()
        compose.onNodeWithText("En az 192 kbps").performClick()
        compose.waitForIdle()
        val filters = directory.searches.last().filters
        assertEquals("FLAC", filters.codec)
        assertEquals(192, filters.minBitrate)
        // the button says that a filter is on
        compose.onNodeWithTag("radio-filter").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Filtre açık"))
    }

    @Test
    fun theOrderIsChosen() {
        val controller = show()
        val button = compose.onNodeWithTag("radio-filter")
        button.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        compose.onNodeWithTag("radio-filter").performClick()
        compose.onNodeWithTag("radio-sort").performClick()
        compose.onNodeWithText("En yüksek bit hızı").performClick()
        compose.waitForIdle()
        assertEquals(StationOrder.Bitrate, directory.searches.last().order)
        // 1.6.0: the button is marked while the list is not in the page's own order, and says which it is
        button.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Sıralama: En yüksek bit hızı"))
        controller.search.sort(StationOrder.Popularity)
        compose.waitForIdle()
        button.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun withoutAConnectionItSaysSoAndTriesAgain() {
        directory.onSearch = { throw RadioFailure.Offline() }
        show()
        compose.onNodeWithTag("radio-offline").assertExists()
        compose.onNodeWithText("Bağlantı yok").assertExists()
        directory.onSearch = { RadioSamples.all }
        compose.onNodeWithText("Yeniden dene").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("station-a1-caz").assertExists()
        compose.onNodeWithTag("radio-offline").assertDoesNotExist()
    }

    @Test
    fun aBusyDirectoryAndAnErrorEachSayWhat() {
        directory.onSearch = { throw RadioFailure.Busy(60_000) }
        val controller = show()
        compose.onNodeWithTag("radio-busy").assertExists()
        directory.onSearch = { throw RadioFailure.Server(503) }
        controller.search.retry()
        compose.waitForIdle()
        compose.onNodeWithTag("radio-error").assertExists()
        compose.onNodeWithText("Sunucu hata verdi (503).").assertExists()
    }

    @Test
    fun nothingFoundSaysItAndOffersToClearTheFilters() {
        directory.onSearch = { emptyList() }
        val controller = show()
        compose.onNodeWithTag("radio-none").assertExists()
        compose.onNodeWithText("Radyo bulunamadı").assertExists()
        controller.search.filter(StationFilters(tag = "yok"))
        compose.waitForIdle()
        compose.onNodeWithTag("radio-none").assertExists()
        // there is one "Filtreleri temizle" on the page (D10)
        compose.onNodeWithText("Filtreleri temizle").performClick()
        compose.waitForIdle()
        assertEquals(0, directory.searches.last().filters.count)
    }

    @Test
    fun whileItSearchesItSaysSo() {
        val never = CompletableDeferred<List<Station>>()
        directory.onSearch = { never.await() }
        show()
        compose.onNodeWithTag("radio-loading").assertExists()
        compose.onNodeWithText("Radyo rehberinde aranıyor…").assertExists()
        never.complete(emptyList())
        compose.waitForIdle()
        assertTrue(directory.searches.isNotEmpty())
    }

    @Test
    fun aFullPageOffersMore() {
        directory.onSearch = { query ->
            (query.offset until query.offset + query.limit).map { Station("u$it", "Radyo $it", "https://yayin.example/$it") }
        }
        show()
        compose.onNodeWithTag("radio-list").performScrollToNode(hasTestTag("radio-more"))
        compose.onNodeWithTag("radio-more").performClick()
        compose.waitForIdle()
        assertEquals(listOf(0, 50), directory.searches.map { it.offset })
        compose.onNodeWithTag("radio-list").performScrollToNode(hasTestTag("station-u99"))
        compose.onNodeWithTag("station-u99").assertExists()
    }
}
