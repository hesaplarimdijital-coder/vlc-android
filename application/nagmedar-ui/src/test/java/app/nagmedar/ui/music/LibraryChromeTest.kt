package app.nagmedar.ui.music

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.rememberInspectorState
import app.nagmedar.ui.library.ScanState
import app.nagmedar.ui.playback.FakeQueue
import app.nagmedar.ui.playback.QueueEntry
import app.nagmedar.ui.playback.QueueSheet
import app.nagmedar.ui.shell.LocalShellOverlayHost
import app.nagmedar.ui.shell.LocalWidthClass
import app.nagmedar.ui.shell.ShellOverlayHost
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.coveredEnd
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import java.util.Locale
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 1.6.0: what stands around the library's lists: the phone's lower header (Y6), one grid of covers (Y8), the tabs by use
 * (O1), the order button by its field (O2), a table's columns by its room (O14, O18), names whole (D2, Y13), every filter
 * in one place (D13) and the counts and lines that were cut.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w411dp-h891dp-mdpi")
class LibraryChromeTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val actions = object : MusicActions {
        override fun play(tracks: List<Track>, index: Int) = Unit

        override fun queue(tracks: List<Track>) = Unit

        override fun menu(track: Track, play: () -> Unit, select: (() -> Unit)?): List<MenuEntry> = emptyList()
    }

    private val library = MusicLibrary(MusicSamples.tracks, Locale.forLanguageTag("tr"))
    private val queue = FakeQueue(listOf(QueueEntry("a#1", "Neva Kâr", "Kadri Erdem", 498_000), QueueEntry("b#1", "Yağmur", "Cemre Kaya", 231_000)), 0)
    private var queueOpen by mutableStateOf(false)

    /** The page as the app has it in [width], "Sıradaki" over its end while [queueOpen]. */
    private fun show(state: MusicBrowserState, width: WidthClass = WidthClass.Compact, input: InputMode = InputMode.Touch, shown: MusicLibrary = library): MusicBrowserState {
        val host = ShellOverlayHost()
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = input) {
                CompositionLocalProvider(LocalWidthClass provides width, LocalShellOverlayHost provides host) {
                    Measure()
                    Box(Modifier.fillMaxSize()) {
                        if (width == WidthClass.Compact) {
                            PhoneMusicPage(
                                shown, ScanState.Idle, state, actions, EbruInks.Default, probing = 0, stats = emptyMap(),
                                recent = emptyList(), converting = null, onConverted = {}, onAddFolder = {}, onSearch = {},
                            )
                        } else {
                            WideMusicPage(
                                shown, ScanState.Idle, state, actions, EbruInks.Default, probing = 0, stats = emptyMap(),
                                recent = emptyList(), converting = null, onConverted = {}, onAddFolder = {}, onSearch = {}, inspector = null,
                                inspectorState = rememberInspectorState(),
                            )
                        }
                        if (queueOpen) QueueSheet(queue.entries, queue.current, queue, compact = false, onClose = {}, modifier = Modifier.align(Alignment.TopEnd))
                    }
                }
            }
        }
        compose.waitForIdle()
        return state
    }

    private fun albums(layout: MusicLayout = MusicLayout.Grid) = MusicBrowserState(view = MusicView.Albums, layout = layout)

    private fun tab(label: String) = compose.onNode(hasText(label) and hasAnyAncestor(hasTestTag("music-views")))

    /** How [text] was laid out. */
    private fun layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(results)
        return results.first()
    }

    private fun assertWhole(text: String) {
        val layout = layoutOf(text)
        // (what is cut, not a line's height a pixel off)
        assertFalse("$text is cut", (0 until layout.lineCount).any { layout.isLineEllipsized(it) } || layout.getLineEnd(layout.lineCount - 1) < text.length)
    }

    // ------------------------------------------------------------ the header

    @Test
    fun aPhonesHeaderIsLowAndCountsNothing() {
        show(albums())
        val header = compose.onNodeWithTag("music-header").getUnclippedBoundsInRoot()
        // the band's 88, the masthead, the tabs and the toolbar: 338 until 1.5.0
        assertTrue("the header is ${header.bottom} tall", header.bottom.value <= 262f)
        compose.onNodeWithText("albüm", substring = true).assertDoesNotExist()
    }

    @Test
    fun theTabsComeByUseAndEachWayInHasOne() {
        show(albums())
        val left = listOf("Albümler", "Sanatçılar", "Parçalar", "Son çalınanlar", "Türler").map { tab(it).getUnclippedBoundsInRoot().left.value }
        assertEquals(left.sorted(), left)
        // the four most used whole in a phone's window
        assertTrue(tab("Son çalınanlar").getUnclippedBoundsInRoot().right.value <= 411f)
        assertEquals(MusicView.entries.toSet(), PHONE_VIEWS.toSet())
        assertEquals(MusicView.entries.size, PHONE_VIEWS.size)
    }

    /** A tab kept from the last start, now past the window's edge: open, and brought into sight. */
    @Test
    fun theLastTabKeptIsOpenAndInSight() {
        show(MusicBrowserState(view = MusicView.Folders))
        tab("Klasörler").assertIsDisplayed()
        assertTrue(tab("Klasörler").getUnclippedBoundsInRoot().right.value <= 411f)
    }

    @Test
    fun theOrderButtonNamesItsField() {
        val state = show(MusicBrowserState(view = MusicView.Tracks))
        fun label(text: String) = compose.onNode(hasText(text) and hasAnyAncestor(hasTestTag("music-sort")), useUnmergedTree = true).assertExists()
        label("Sanatçı")
        listOf(MusicColumn.Title to "Ad", MusicColumn.Album to "Albüm", MusicColumn.Duration to "Süre").forEach { (column, name) ->
            compose.runOnIdle { state.sort = MusicSort(column, false) }
            compose.waitForIdle()
            label(name)
        }
        compose.runOnIdle { state.open(MusicView.Albums) }
        compose.waitForIdle()
        label("Ad")
        compose.runOnIdle { state.groupSort = GroupSort(GroupOrder.Artist, true) }
        compose.waitForIdle()
        label("Sanatçı")
    }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun aWideMastheadCountsTheOpenTabAlone() {
        val state = show(albums(), WidthClass.Large)
        compose.onNodeWithText("5 albüm").assertIsDisplayed()
        listOf(MusicView.Tracks to "11 parça", MusicView.Artists to "5 sanatçı", MusicView.Recent to "0 parça").forEach { (view, count) ->
            compose.runOnIdle { state.open(view) }
            compose.waitForIdle()
            compose.waitUntil(5_000) { compose.onAllNodes(hasText(count)).fetchSemanticsNodes().isNotEmpty() }
        }
    }

    @Test
    fun nothingPlayedYetIsSaidOnce() {
        show(MusicBrowserState(view = MusicView.Recent))
        compose.onNodeWithText("Henüz parça çalınmadı").assertExists()
        compose.onNodeWithText("Dinlediğiniz", substring = true).assertDoesNotExist()
    }

    // ------------------------------------------------------------ the covers

    @Test
    fun theCoversAreOneGridWhateverTheirLetters() {
        show(albums())
        val first = compose.onNodeWithText("Demo").getUnclippedBoundsInRoot()
        val second = compose.onNodeWithText("Gece Yolcusu").getUnclippedBoundsInRoot()
        assertEquals(first.top.value, second.top.value, 1f)
        assertTrue(second.left > first.right)
        compose.onNode(hasContentDescription("D, 1 albüm")).assertDoesNotExist()
    }

    /** The wave's letter whose first cover stands second in its row is the one shown once jumped to: the slider can go on from it. */
    @Test
    fun theWaveStaysAtTheLetterJumpedTo() {
        show(albums(), shown = manyAlbums())
        fun letter() = compose.onNodeWithTag("music-wave").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        val alphabet = "ABCÇDEFGĞHIİJKLMNOÖPRSŞTUÜVYZ"
        listOf('B', 'C', 'D', 'M', 'N', 'Z').forEach { c ->
            compose.onNodeWithTag("music-wave").performSemanticsAction(SemanticsActions.SetProgress) { it(alphabet.indexOf(c).toFloat()) }
            compose.waitForIdle()
            assertEquals(c.toString(), letter())
            compose.onNodeWithText("${c}lbüm").assertIsDisplayed()
        }
        // the reader's own scroll: the letter at the top again
        compose.onNodeWithTag("music-grid").performScrollToNode(hasText("Albüm"))
        compose.waitForIdle()
        assertEquals("A", letter())
    }

    /** An album for each letter, the odd ones in the first column. */
    private fun manyAlbums() = MusicLibrary(
        "ABCÇDEFGHIİKLMNOÖPRSŞTUÜVYZ".mapIndexed { i, c ->
            Track(i + 1L, "file:///m/$i.flac", "Bir", "Ada", null, "${c}lbüm", "Pop", 2000, 1, 1, 200_000, "/m")
        },
        Locale.forLanguageTag("tr"),
    )

    @Test
    fun aLongAlbumNameTakesTwoLinesInTheGrid() {
        val long = "Gece Yolcusu (Yeniden Düzenlenmiş Baskı)"
        show(albums(), shown = MusicLibrary(MusicSamples.tracks.map { if (it.album == "Gece Yolcusu") it.copy(album = long) else it }, Locale.forLanguageTag("tr")))
        assertEquals(2, layoutOf(long).lineCount)
        assertWhole(long)
    }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun aWideRowSaysTheArtistAndTheYear() {
        show(albums(MusicLayout.List), WidthClass.Large)
        compose.onNodeWithText("Kadri Erdem · 1999").assertIsDisplayed()
        compose.onNodeWithText("Kadri Erdem · 1999 · 3 parça").assertDoesNotExist()
    }

    // ------------------------------------------------------------ the filters

    @Test
    fun aPhonesQuickFiltersAreInTheFiltersPanel() {
        val state = show(albums())
        compose.onNodeWithTag("music-options").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Hiç çalınmayanlar").assertDoesNotExist()
        compose.onNodeWithText("Filtrele").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Hızlı filtreler").assertExists()
        compose.onNodeWithText("Hiç çalınmayanlar").performClick()
        compose.waitForIdle()
        assertEquals(QuickFilter.Unheard, state.quick)
        assertTrue(state.filtering)
        // one at a time, and off again
        compose.onNodeWithText("Bu yıl eklenenler").performClick()
        compose.waitForIdle()
        assertEquals(QuickFilter.ThisYear, state.quick)
        compose.onNodeWithText("Bu yıl eklenenler").performClick()
        compose.waitForIdle()
        assertEquals(QuickFilter.All, state.quick)
        assertFalse(state.filtering)
    }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun aWideFilterButtonSaysWhatHoldsTheListAndLetsItGo() {
        // as a window made anew has it: the quick filter kept from before is held, and shown
        val saver = MusicBrowserState.saver(keep = { _, _ -> })
        val before = MusicBrowserState(view = MusicView.Albums, quick = QuickFilter.Unheard, filter = TechFilter(depths = setOf(Depth.Bits24)))
        val saved = with(saver) { SaverScope { true }.save(before) }!!
        val state = show(saver.restore(saved)!!, WidthClass.Large)
        compose.onNodeWithText("Yarım kalanlar").assertDoesNotExist()
        val said = compose.onNode(hasContentDescription("Filtrele") and hasClickAction()).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        assertEquals("Filtre açık: Hiç çalınmayanlar, 24 bit", said)
        compose.onNodeWithTag("music-filter-clear").performClick()
        compose.waitForIdle()
        assertEquals(QuickFilter.All, state.quick)
        assertEquals(TechFilter(), state.filter)
        compose.onNodeWithTag("music-filter-clear").assertDoesNotExist()
        // the tracks are no groups: the panel has the format's filters alone
        compose.runOnIdle { state.open(MusicView.Tracks) }
        compose.waitForIdle()
        compose.onNodeWithTag("music-filter").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Bit derinliği").assertExists()
        compose.onNodeWithText("Hızlı filtreler").assertDoesNotExist()
    }

    // ------------------------------------------------------------ the tables' columns

    private fun header(title: String) = compose.onNode(hasText(title) and isHeading())

    /** O18: "Sıradaki" opened over the library's end: the table is as wide as it leaves it, the names and the artists in it. */
    @Test @Config(qualifiers = "tr-w1040dp-h800dp-mdpi-keysexposed-qwerty")
    fun theQueueBesideTheLibraryLeavesTheArtists() {
        val state = show(MusicBrowserState(view = MusicView.Tracks), WidthClass.Large, InputMode.Pointer)
        listOf("Ad", "Sanatçı", "Albüm", "Yıl", "Biçim", "Süre", "Puan").forEach { header(it).assertIsDisplayed() }
        val wide = header("Ad").getUnclippedBoundsInRoot().width
        queueOpen = true
        compose.waitForIdle()
        val sheet = 1040f - 380f
        listOf("Ad", "Sanatçı", "Süre").forEach { title ->
            header(title).assertIsDisplayed()
            assertTrue("$title lies under the queue", header(title).getUnclippedBoundsInRoot().right.value <= sheet)
        }
        val narrow = header("Ad").getUnclippedBoundsInRoot().width
        assertTrue("the name went from $wide to $narrow", narrow < wide && narrow.value >= 180f)
        header("Yıl").assertDoesNotExist()
        // the choice is as it was, and comes back with the room
        assertEquals(MusicColumn.DEFAULT, state.columns)
        assertTrue(MusicColumn.Year in state.noRoom)
        queueOpen = false
        compose.waitForIdle()
        header("Yıl").assertIsDisplayed()
        assertEquals(emptyList<MusicColumn>(), state.noRoom)
    }

    @Test
    fun whatAPanelCoversOfAPage() {
        val page = Rect(240f, 40f, 1280f, 800f)
        assertEquals(380, coveredEnd(page, Rect(900f, 40f, 1280f, 800f), rtl = false))
        // the page's own panel under it, or none
        assertEquals(0, coveredEnd(Rect(240f, 40f, 896f, 800f), Rect(900f, 40f, 1280f, 800f), rtl = false))
        assertEquals(0, coveredEnd(page, null, rtl = false))
        assertEquals(380, coveredEnd(Rect(0f, 40f, 1040f, 800f), Rect(0f, 40f, 380f, 800f), rtl = true))
    }

    // ------------------------------------------------------------ large text

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi", fontScale = 2f)
    fun withLargeTextAWideTablesArtistStandsUnderTheName() {
        show(MusicBrowserState(view = MusicView.Tracks), WidthClass.Large)
        header("Sanatçı").assertDoesNotExist()
        header("Ad").assertExists()
        val name = compose.onNodeWithText("Yağmur", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val artists = compose.onAllNodes(hasText("Cemre Kaya"), useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        assertTrue(artists.any { abs(it.left - name.left.value) < 1f && abs(it.top - name.bottom.value) < 4f })
        assertWhole("Yağmur")
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-mdpi", fontScale = 2f)
    fun withLargeTextAPhonesNamesAreWhole() {
        show(MusicBrowserState(view = MusicView.Tracks))
        listOf("Yağmur", "Gece Yolcusu", "Segâh Tekbîr", "Neva Kâr").forEach { title ->
            compose.onNodeWithTag("music-tracks").performScrollToNode(hasText(title))
            compose.waitForIdle()
            assertWhole(title)
        }
        // the artist whole too, without the album
        compose.onNodeWithTag("music-tracks").performScrollToNode(hasText("Kadri Erdem"))
        // Karıştır's sign alone beside the order's word: all of the toolbar in the window
        compose.onNodeWithTag("music-tracks").performScrollToNode(hasTestTag("music-header"))
        compose.onNode(hasContentDescription("Karıştır")).assertIsDisplayed()
        assertTrue(compose.onNodeWithTag("music-sort").getUnclippedBoundsInRoot().right.value <= 360f)
    }

    // ------------------------------------------------------------ the second sweep

    /** The count under the title is of what the filter lets through; the whole tab's again without it. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun theCountIsOfWhatIsShown() {
        val state = show(albums(), WidthClass.Large)
        compose.onNodeWithText("5 albüm").assertIsDisplayed()
        compose.runOnIdle { state.filter = TechFilter(depths = setOf(Depth.Bits24)) }
        compose.waitForIdle()
        compose.onNodeWithText("2 albüm").assertIsDisplayed()
        compose.runOnIdle { state.clearFilters() }
        compose.waitForIdle()
        compose.onNodeWithText("5 albüm").assertIsDisplayed()
    }

    /** The recently played have an order of their own: no button that says "Ad". */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun theRecentlyPlayedHaveNoOrderButton() {
        val state = show(MusicBrowserState(view = MusicView.Tracks))
        compose.onNodeWithTag("music-sort").assertExists()
        compose.runOnIdle { state.open(MusicView.Recent) }
        compose.waitForIdle()
        compose.onNodeWithTag("music-sort").assertDoesNotExist()
        compose.onNodeWithTag("music-shuffle").assertExists()
    }

    /** How tall and wide [line] stands as a card's (its text is one to TalkBack), and what one line of it is. */
    private fun lineBounds(line: String) = compose.onAllNodes(hasText(line), useUnmergedTree = true).onFirst().getUnclippedBoundsInRoot()

    /**
     * Large text on the owner's phone, covers and rows: the artist whole on the first line, the year on the second by itself;
     * one line where the two share it.
     */
    private fun assertArtistsWhole(layout: MusicLayout, list: String) {
        show(albums(layout))
        // 13 sp on 18 at this scale: a line's height, with a pixel's rounding
        listOf("Ece Duru · 2023", "Cemre Kaya · 2016", "Çeşitli Sanatçılar · 2004").forEach { line ->
            compose.onNodeWithTag(list).performScrollToNode(hasText(line))
            compose.waitForIdle()
            val stands = lineBounds(line)
            val artist = line.substringBefore(" · ")
            val room = if (layout == MusicLayout.Grid) 140f else 200f
            assertTrue("$line: ${stands.width}", stands.width.value <= room)
            // the whole artist's name is no narrower than what is laid out for it
            val whole = measured[artist] ?: error(artist)
            assertTrue("$line: ${stands.width} of $whole", stands.width.value >= whole - 1f)
        }
    }

    /** The artists' names' widths in the cards' style at this text size. */
    private val measured = mutableMapOf<String, Float>()

    @Composable
    private fun Measure() {
        val measurer = rememberTextMeasurer()
        val style = designText(13f, 18f)
        val density = LocalDensity.current
        listOf("Ece Duru", "Cemre Kaya", "Çeşitli Sanatçılar").forEach { measured[it] = with(density) { measurer.measure(it, style, softWrap = false).size.width.toDp().value } }
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi", fontScale = 1.3f)
    fun withLargeTextACoversArtistIsWholeOverItsYear() = assertArtistsWhole(MusicLayout.Grid, "music-grid")

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi", fontScale = 1.3f)
    fun withLargeTextARowsArtistIsWholeOverItsYear() = assertArtistsWhole(MusicLayout.List, "music-groups")

    /** The line alone: two lines where it may, one where it must or where one is enough. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun theYearNeverStandsBehindADot() {
        val line = "Çeşitli Sanatçılar · 2004"
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                Column {
                    listOf(Triple("two", 140.dp, 2), Triple("room", 300.dp, 2), Triple("one", 110.dp, 1), Triple("narrow", 90.dp, 2)).forEach { (tag, width, lines) ->
                        Box(Modifier.width(width)) { ArtistFirstLine(line, "Çeşitli Sanatçılar", TextStyle(fontSize = 15.sp, lineHeight = 20.sp), Color.White, Modifier.testTag(tag), maxLines = lines) }
                    }
                }
            }
        }
        val one = compose.onNodeWithTag("room").assert(hasText(line)).getUnclippedBoundsInRoot()
        val two = compose.onNodeWithTag("two").assert(hasText(line)).getUnclippedBoundsInRoot()
        val cut = compose.onNodeWithTag("one").assert(hasText(line)).getUnclippedBoundsInRoot()
        assertEquals(one.height.value * 2, two.height.value, 1f)
        assertTrue(two.width < one.width)
        assertEquals(one.height.value, cut.height.value, 1f)
        assertTrue(cut.width <= 110.dp)
        // no room for the name on a line: the name on two, the year under it
        // (a text's first and last lines are a little lower than those between)
        assertEquals(one.height.value * 3, compose.onNodeWithTag("narrow").getUnclippedBoundsInRoot().height.value, 6f)
    }

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi", fontScale = 2f)
    fun aNarrowSearchFieldSaysAra() {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) { Box(Modifier.width(300.dp)) { WideBand(EbruInks.Default, 168.dp, onSearch = {}) } }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Ara", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Müzik, podcast ya da radyo ara", useUnmergedTree = true).assertDoesNotExist()
    }

    /** An album's name beside a title's room; the columns a narrow table keeps are those it kept. */
    @Test
    fun theAlbumsColumnIsWiderThanTheArtists() {
        fun share(column: MusicColumn) = (column.width as app.nagmedar.ui.components.ColumnWidth.Weight).weight
        val shown = listOf(MusicColumn.Title, MusicColumn.Artist, MusicColumn.Album, MusicColumn.Duration)
        // the name's 196 dp come first (O14): what is left of a table too narrow for all four is the name, the artist, the length
        assertEquals(shown - MusicColumn.Album, MusicColumns.fitting(shown, 480.dp))
        for (width in 300..1400 step 7) for (columns in listOf(shown, MusicColumn.DEFAULT, MusicColumn.ALBUM_DEFAULT, MusicColumn.entries.toList())) {
            val fit = MusicColumns.fitting(columns, width.dp)
            // (nothing more to hide: the name and the artist never are)
            if (fit.any { it != MusicColumn.Title && it != MusicColumn.Artist }) assertTrue("$width: $fit", MusicColumns.nameIn(fit, width.dp) >= 196.dp)
        }
        assertEquals(shown, MusicColumns.fitting(shown, 560.dp))
        assertTrue(share(MusicColumn.Title) >= share(MusicColumn.Album))
        // DeX's album table: a composer's name does not take the title's room (at 1.6 it cut "Nihâvend Saz Semâîsi")
        assertTrue(349f * share(MusicColumn.Title) / (share(MusicColumn.Title) + share(MusicColumn.Composer)) >= 190f)
    }

    /** The owner's phone: a long title on two lines, whole, in the library's list as on an album's page. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun aPhonesLongTitleIsWhole() {
        val long = "Sabaha Kadar (Kadıköy, 2019)"
        val some = MusicLibrary(MusicSamples.tracks.map { if (it.title == "Yağmur") it.copy(title = long) else it }, Locale.forLanguageTag("tr"))
        val state = show(MusicBrowserState(view = MusicView.Tracks), shown = some)
        compose.onNodeWithTag("music-tracks").performScrollToNode(hasText(long))
        assertEquals(2, layoutOf(long).lineCount)
        assertWhole(long)
        compose.runOnIdle { state.show(MusicView.Albums, some.groups(MusicView.Albums).first { it.title == "Gece Yolcusu" }.key, clearFilter = false) }
        compose.waitForIdle()
        assertWhole(long)
    }

    /**
     * In a card of the owner's phone (140 dp) two lines are the limit, by decision: a longer name ends in "…" there (its album's
     * page has it whole), rather than a third line that would push the next row away. The year under it is whole at any size.
     */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun aNarrowCardsNameStopsAtTwoLines() {
        val long = "Gece Yolcusu (Yeniden Düzenlenmiş Baskı)"
        show(albums(), shown = MusicLibrary(MusicSamples.tracks.map { if (it.album == "Gece Yolcusu") it.copy(album = long) else it }, Locale.forLanguageTag("tr")))
        val name = layoutOf(long)
        assertEquals(2, name.lineCount)
        assertTrue(name.isLineEllipsized(1))
        compose.onNodeWithTag("music-grid").performScrollToNode(hasText("Çeşitli Sanatçılar · 2004", substring = true))
        // the artist gives way, on one line
        val line = compose.onNodeWithText("Çeşitli Sanatçılar · 2004", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("${line.width} × ${line.height}", line.width <= 142.dp && line.height < 24.dp)
    }

    /** The albums' and the artists' rows: a long name on two lines. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun aPhonesRowsNamesTakeTwoLines() {
        val long = "Gece Yolcusu (Yeniden Düzenlenmiş)"
        val some = MusicLibrary(MusicSamples.tracks.map { if (it.album == "Gece Yolcusu") it.copy(album = long, artist = "Cemre Kaya ve Uzak Şehirler Orkestrası") else it }, Locale.forLanguageTag("tr"))
        val state = show(albums(MusicLayout.List), shown = some)
        compose.onNodeWithTag("music-groups").performScrollToNode(hasText(long))
        assertEquals(2, layoutOf(long).lineCount)
        assertWhole(long)
        compose.runOnIdle { state.open(MusicView.Artists) }
        compose.waitForIdle()
        assertEquals(2, layoutOf("Cemre Kaya ve Uzak Şehirler Orkestrası").lineCount)
    }
}
