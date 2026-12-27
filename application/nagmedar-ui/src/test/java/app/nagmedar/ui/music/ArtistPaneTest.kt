package app.nagmedar.ui.music

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.library.ScanState
import app.nagmedar.ui.components.rememberInspectorState
import app.nagmedar.ui.playback.PlayFrom
import app.nagmedar.ui.playback.PlaySource
import app.nagmedar.ui.shell.LocalWidthClass
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 1.6.0 (the owner, 27 Dec: "sanatçıya tıkladığımda tek bir liste var, ben sanatçıların albümlerini de görmeliyim"): the
 * artist's page on a phone and on a wide window, artist → album → Back, an open group's own Oynat, Karıştır and menu, the
 * wide page's top folding over it, the chosen tab tapped again.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w360dp-h780dp-mdpi")
class ArtistPaneTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private class Played(val titles: List<String>, val index: Int, val from: PlaySource?)

    private val played = mutableListOf<Played>()
    private val queued = mutableListOf<List<String>>()

    private val actions = object : MusicActions {
        override fun play(tracks: List<Track>, index: Int) = play(tracks, index, null)

        override fun play(tracks: List<Track>, index: Int, from: PlaySource?) {
            played += Played(tracks.map { it.title }, index, from)
        }

        override fun queue(tracks: List<Track>) {
            queued += tracks.map { it.title }
        }

        override fun menu(track: Track, play: () -> Unit, select: (() -> Unit)?): List<MenuEntry> = emptyList()
    }

    private val library = ArtistSamples.library

    private var width by mutableStateOf(WidthClass.Compact)
    private var converting by mutableStateOf<List<Track>?>(null)

    /** The page as the app has it in [width]: a phone's with its chips, a wide window's with its band and masthead. */
    private fun show(state: MusicBrowserState, first: WidthClass = WidthClass.Compact, input: InputMode = InputMode.Touch, shown: MusicLibrary = library): MusicBrowserState {
        width = first
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = input) {
                CompositionLocalProvider(LocalWidthClass provides width) {
                    if (width == WidthClass.Compact) {
                        PhoneMusicPage(
                            shown, ScanState.Idle, state, actions, EbruInks.Default, probing = 0, stats = ArtistSamples.stats,
                            recent = emptyList(), converting = converting, onConverted = { converting = null }, onAddFolder = {}, onSearch = {},
                        )
                    } else {
                        WideMusicPage(
                            shown, ScanState.Idle, state, actions, EbruInks.Default, probing = 0, stats = ArtistSamples.stats,
                            recent = emptyList(), converting = null, onConverted = {}, onAddFolder = {}, onSearch = {}, inspector = null,
                            inspectorState = rememberInspectorState(),
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        return state
    }

    private fun artists(layout: MusicLayout = MusicLayout.Grid) = MusicBrowserState(view = MusicView.Artists, layout = layout)

    private fun ada(layout: MusicLayout = MusicLayout.Grid) = MusicBrowserState(view = MusicView.Artists, group = ArtistSamples.ada, layout = layout)

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /** Through its own click: a row scrolled to the list's top lies under a phone's chips. */
    private fun tap(text: String) {
        compose.onAllNodes(hasText(text) and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    /** The page's list: a phone's own, a wide window's in its table. */
    private fun page() = compose.onNode(hasScrollToNodeAction() and (hasTestTag("music-artist") or hasAnyAncestor(hasTestTag("music-artist"))))

    private fun scrollTo(text: String) {
        page().performScrollToNode(hasText(text))
        compose.waitForIdle()
    }

    /** A link is looked for off the main thread: until the page has taken it. */
    private fun linkTaken() {
        compose.waitForIdle()
        compose.waitUntil(5_000) { MusicLinks.pending == null }
        compose.waitForIdle()
    }

    private fun follow(link: MusicLink) {
        compose.runOnIdle { MusicLinks.open(link) }
        linkTaken()
    }

    /** The artist's name in an album's header. */
    private fun tapTheAlbumsArtist() {
        compose.onNode(hasText("Ada Karan") and hasClickAction() and hasTestTag("link")).performClick()
        linkTaken()
    }

    /** Whether [text] is on the screen now, a covered page's not. */
    private fun onScreen(text: String): Boolean {
        val window = compose.onAllNodes(isRoot())[0].fetchSemanticsNode().boundsInRoot
        return compose.onAllNodesWithText(text).fetchSemanticsNodes().any { it.layoutInfo.isPlaced && it.boundsInRoot.let { b -> b.height > 0f && b.overlaps(window) } }
    }

    private fun headings(): List<String> = compose.onAllNodes(isHeading()).fetchSemanticsNodes().flatMap { node ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    }

    // ------------------------------------------------------------ on a phone

    @Test
    fun aPhonesArtistShowsTheAlbumsThenTheTracksUnderThem() {
        val state = show(artists())
        compose.onNodeWithTag("music-grid").performScrollToNode(hasText("Ada Karan"))
        tap("Ada Karan")
        assertEquals(ArtistSamples.ada, state.group)
        assertTrue(onScreen("Albümler"))
        assertTrue(onScreen("Tuz ve Kül") && onScreen("Gece Mavisi"))
        assertTrue(onScreen("2023 · 10 parça"))
        assertTrue(onScreen("4 albüm · 38 parça"))
        scrollTo("Uzak Sinyal")
        assertTrue(onScreen("Kuzey Ekibi · 2021"))
        scrollTo("Rüzgâra Karşı")
        // the track by its number on its album under the album's name, without the artist's again
        assertTrue(onScreen("4"))
        assertFalse(onScreen("Ada Karan · 2:53"))
        scrollTo("Kuyu")
        compose.onNode(isHeading() and hasText("Gece Mavisi") and hasText("2019")).assertExists()
    }

    @Test
    fun anAlbumOpensOverTheArtistAndBackReturnsToThem() {
        val state = show(ada())
        tap("Gece Mavisi")
        assertEquals(ArtistSamples.album("Gece Mavisi"), state.album?.group)
        // the tab is the artists' still, the album's page its own
        assertEquals(MusicView.Artists, state.view)
        compose.onNodeWithTag("music-tracks").assertIsDisplayed()
        assertTrue(onScreen("Yakamoz"))
        assertFalse(onScreen("Yer aldığı albümler"))
        compose.onNode(hasContentDescription("Sanatçıya dön")).assertExists()
        back()
        assertNull(state.album)
        assertEquals(ArtistSamples.ada, state.group)
        assertTrue(onScreen("4 albüm · 38 parça"))
        // the way back is the artists' now
        compose.onNode(hasContentDescription("Listeye dön")).performClick()
        compose.waitForIdle()
        assertNull(state.group)
        compose.onNodeWithTag("music-grid").assertIsDisplayed()
    }

    @Test
    fun theWayBackFromAnAlbumIsTheArtist() {
        val state = show(ada())
        scrollTo("Uzak Sinyal")
        tap("Uzak Sinyal")
        assertEquals(ArtistSamples.album("Uzak Sinyal"), state.album?.group)
        // the whole album, its guest named on her track
        assertTrue(onScreen("Parazit") && onScreen("Kuzey Ekibi feat. Ada Karan"))
        compose.onNode(hasContentDescription("Sanatçıya dön")).performClick()
        compose.waitForIdle()
        assertNull(state.album)
        assertTrue(onScreen("Uzak Sinyal"))
        // from far down the page: back where it was left, not at its top
        scrollTo("Kuyu")
        assertFalse(onScreen("4 albüm · 38 parça"))
        compose.onNode(isHeading() and hasText("Gece Mavisi") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(ArtistSamples.album("Gece Mavisi"), state.album?.group)
        back()
        assertNull(state.album)
        assertTrue(onScreen("Kuyu"))
        assertFalse(onScreen("4 albüm · 38 parça"))
    }

    @Test
    fun theTracksOrderIsThePagesAndOynatsAndIsKept() {
        var kept: ArtistOrder? = null
        val state = show(MusicBrowserState(view = MusicView.Artists, group = ArtistSamples.ada, keepArtistOrder = { kept = it }))
        compose.onNodeWithTag("music-play").performClick()
        compose.waitForIdle()
        assertEquals(38, played.last().titles.size)
        assertEquals(listOf("Tuz ve Kül", "Fener"), played.last().titles.take(2))
        assertEquals(PlaySource(PlayFrom.Artist, "Ada Karan"), played.last().from)
        page().performScrollToNode(hasTestTag("artist-order"))
        compose.onNodeWithTag("artist-order").performClick()
        compose.waitForIdle()
        tap("En çok çalınan")
        assertEquals(ArtistOrder.Plays, state.artistOrder)
        assertEquals(ArtistOrder.Plays, kept)
        // without the albums' headings, each with its album
        scrollTo("Fener")
        compose.onNode(isHeading() and hasText("2023")).assertDoesNotExist()
        compose.onAllNodes(hasText("Tuz ve Kül ·", substring = true)).onFirst().assertExists()
        tap("Fener")
        assertEquals(listOf("Sabaha Kadar (Canlı, Kadıköy Sahnesi 2019)", "Gece Mavisi", "Tuz ve Kül", "Fener"), played.last().titles.take(4))
        assertEquals(3, played.last().index)
        // another artist opens in it too
        compose.runOnIdle { state.group = MusicLibrary.artistKey("Kuzey Ekibi") }
        compose.waitForIdle()
        assertEquals(ArtistOrder.Plays, state.artistOrder)
    }

    @Test
    fun theAlbumsTurnOldestFirst() {
        show(ada())
        compose.onNodeWithText("Yeniden eskiye").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Eskiden yeniye").assertExists()
        val first = compose.onAllNodes(hasText("İlk Kayıtlar")).onFirst().fetchSemanticsNode().boundsInRoot
        val last = compose.onAllNodes(hasText("Gece Mavisi")).onFirst().fetchSemanticsNode().boundsInRoot
        assertTrue(first.top < last.top)
        compose.onNodeWithTag("music-play").performClick()
        compose.waitForIdle()
        assertEquals("Oda", played.last().titles.first())
    }

    /** Y3: a phone's "⋮" on a group's page is the group's own; the library's filters are not in it. */
    @Test
    fun aPhonesOpenGroupHasItsOwnMenu() {
        val state = show(ada())
        compose.onNodeWithTag("music-options").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Filtrele").assertDoesNotExist()
        compose.onNodeWithText("Yarım kalanlar").assertDoesNotExist()
        compose.onNodeWithText("Sıraya ekle").performClick()
        compose.waitForIdle()
        assertEquals(38, queued.last().size)
        compose.runOnIdle { state.openAlbum(ArtistSamples.ada, ArtistSamples.album("Liman Işıkları")) }
        compose.waitForIdle()
        compose.onNodeWithTag("music-options").performClick()
        compose.waitForIdle()
        // the album's: its cover, its artist
        compose.onNodeWithText("Kapağı değiştir…").assertExists()
        compose.onNodeWithText("Sanatçıya git").assertExists()
        compose.onNodeWithText("Sıraya ekle").performClick()
        compose.waitForIdle()
        assertEquals(9, queued.last().size)
        compose.runOnIdle { state.group = null }
        compose.waitForIdle()
        compose.onNodeWithTag("music-options").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Filtrele").assertExists()
    }

    /** O3: from the library's menus an album of the artist opens over their page; an album's artist's name leads to theirs. */
    @Test
    fun theMenusLinksStayOnTheArtistsPage() {
        val state = show(ada())
        val kuyu = ArtistSamples.tracks.first { it.title == "Kuyu" }
        follow(MusicLinks.albumOf(kuyu)!!)
        assertEquals(MusicView.Artists, state.view)
        assertEquals(ArtistSamples.album("Gece Mavisi"), state.album?.group)
        // the artist's name on the album's page: back on the artist's
        tapTheAlbumsArtist()
        assertNull(state.album)
        assertEquals(ArtistSamples.ada, state.group)
        // a player's album link goes to the albums, as before
        follow(MusicLink(MusicView.Albums, listOf(ArtistSamples.album("Gece Mavisi"))))
        assertEquals(MusicView.Albums, state.view)
        assertEquals(ArtistSamples.album("Gece Mavisi"), state.group)
        // from there the artist's name opens the artist
        tapTheAlbumsArtist()
        assertEquals(MusicView.Artists, state.view)
        assertEquals(ArtistSamples.ada, state.group)
    }

    /** An artist on a compilation alone is not among the artists, and "Sanatçıya git" finds them all the same. */
    @Test
    fun aGuestHasAPageToGoTo() {
        val state = show(MusicBrowserState(view = MusicView.Albums, group = ArtistSamples.album("Boğaz'da Bir Akşam")))
        val track = ArtistSamples.tracks.first { it.title == "Vapur Saati" }
        follow(MusicLinks.artistOf(track)!!)
        assertEquals("deniz su", state.group)
        assertTrue(onScreen("Yer aldığı albümler") && onScreen("Boğaz'da Bir Akşam") && onScreen("Vapur Saati"))
        assertFalse("Albümler" in headings())
        back()
        compose.onNodeWithTag("music-grid").assertIsDisplayed()
    }

    /** The page's name in the way back once the header has scrolled away (the design's scrolled artist page). */
    @Test
    fun theWayBackNamesThePageOnceItsHeaderHasGone() {
        show(ada())
        compose.onNodeWithTag("music-section", useUnmergedTree = true).assertDoesNotExist()
        scrollTo("Kuyu")
        compose.onNode(hasTestTag("music-section") and hasText("Ada Karan"), useUnmergedTree = true).assertIsDisplayed()
    }

    /** O4: with no group open the chosen tab takes the list to its top. */
    @Test
    fun theChosenTabTakesTheListToItsTop() {
        val state = show(MusicBrowserState(view = MusicView.Artists, layout = MusicLayout.List))
        compose.onNodeWithTag("music-groups").performScrollToNode(hasText("Kuzey Ekibi"))
        compose.waitForIdle()
        compose.runOnIdle { state.again() }
        compose.waitForIdle()
        compose.onNodeWithTag("music-views").assertIsDisplayed()
        assertNull(state.group)
    }

    // ------------------------------------------------------------ on a wide window

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun aWideWindowsTopFoldsOverAnOpenGroupAndComesBack() {
        val state = show(artists(), WidthClass.Large)
        compose.onNodeWithText("Müzik").assertIsDisplayed()
        compose.onNodeWithTag("music-toolbar").assertIsDisplayed()
        tap("Ada Karan")
        assertEquals(ArtistSamples.ada, state.group)
        compose.onNodeWithText("Müzik").assertDoesNotExist()
        compose.onNodeWithTag("music-toolbar").assertDoesNotExist()
        // the tabs stay, under the band's strip with the search field
        compose.onNodeWithTag("music-views").assertIsDisplayed()
        compose.onNodeWithTag("music-search").assertIsDisplayed()
        // it says what the page it opens says
        compose.onNodeWithText("Müzik, podcast ya da radyo ara", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("music-header").assertHeightIsEqualTo(68.dp)
        assertTrue(onScreen("Albümler") && onScreen("Yer aldığı albümler") && onScreen("Fener"))
        back()
        compose.onNodeWithText("Müzik").assertIsDisplayed()
        compose.onNodeWithTag("music-toolbar").assertIsDisplayed()
    }

    /** Y2: on an album's page Oynat and Karıştır are the album's, and the only ones. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi-keysexposed-qwerty")
    fun aWideAlbumPlaysItself() {
        show(MusicBrowserState(view = MusicView.Albums, group = ArtistSamples.album("Liman Işıkları")), WidthClass.Large, InputMode.Pointer)
        // with a pointer the menu bar has the search: nothing of the band is left
        compose.onNodeWithTag("music-header").assertHeightIsEqualTo(0.dp)
        assertEquals(1, compose.onAllNodesWithTag("music-play").fetchSemanticsNodes().size)
        compose.onNodeWithTag("music-play").performClick()
        compose.waitForIdle()
        assertEquals(9, played.last().titles.size)
        assertEquals(PlaySource(PlayFrom.Album, "Liman Işıkları"), played.last().from)
        compose.onNodeWithTag("music-shuffle").performClick()
        compose.waitForIdle()
        assertEquals(9, played.last().titles.size)
        // its own menu
        compose.onNode(hasAnyAncestor(hasTestTag("music-group-menu")) and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Sıraya ekle").performClick()
        compose.waitForIdle()
        assertEquals("Liman Işıkları", queued.last().first())
        assertEquals(9, queued.last().size)
    }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun aWideArtistsAlbumOpensOverTheirPage() {
        val state = show(ada(), WidthClass.Large)
        tap("Gece Mavisi")
        assertEquals(ArtistSamples.album("Gece Mavisi"), state.album?.group)
        assertTrue(onScreen("Yakamoz"))
        // an album's own columns, the artist's kept
        assertEquals(MusicColumn.ALBUM_DEFAULT, state.album?.columns)
        assertEquals(MusicColumn.ARTIST_DEFAULT, state.columns)
        compose.onNode(hasContentDescription("Sanatçıya dön")).performClick()
        compose.waitForIdle()
        assertNull(state.album)
        assertTrue(onScreen("4 albüm · 38 parça"))
        // and Back, from an album's heading over the tracks
        scrollTo("Kuyu")
        compose.onAllNodes(isHeading() and hasText("Gece Mavisi") and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(ArtistSamples.album("Gece Mavisi"), state.album?.group)
        back()
        assertNull(state.album)
        assertEquals(ArtistSamples.ada, state.group)
        back()
        assertNull(state.group)
    }

    /** O4: on a wide window the tabs stay over an open group: its tab closes it, the album over an artist with it. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun theChosenTabClosesTheOpenGroup() {
        val state = show(ada(), WidthClass.Large)
        tap("Gece Mavisi")
        tap("Sanatçılar")
        assertNull(state.album)
        assertNull(state.group)
        compose.onNodeWithTag("music-grid").assertIsDisplayed()
    }

    /** Beside the groups: another artist's page takes the place of the one with an album open; Back closes the album alone. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun besideTheArtistsTheAlbumOpensInThePane() {
        val state = show(artists(MusicLayout.List), WidthClass.Large)
        // the first artist's page unasked, the library's Oynat gone beside it; 1.6.0 (the second sweep): the band and the title
        // folded as over a page, the toolbar there for the list
        assertNull(state.group)
        assertEquals(1, compose.onAllNodesWithTag("music-play").fetchSemanticsNodes().size)
        assertFalse(onScreen("Müzik"))
        compose.onNodeWithTag("music-header").assertHeightIsEqualTo(68.dp)
        compose.onNodeWithTag("music-toolbar").assertIsDisplayed()
        // one button for the table's columns, not the page's and the toolbar's
        assertEquals(1, compose.onAllNodesWithTag("music-columns").fetchSemanticsNodes().size)
        compose.onNodeWithText("Sütunlar").assertExists()
        tap("Gece Mavisi")
        assertEquals(ArtistSamples.ada, state.group)
        assertTrue(onScreen("Yakamoz") && onScreen("Cemre Kaya"))
        back()
        assertNull(state.album)
        assertTrue(onScreen("Yer aldığı albümler"))
        tap("Gece Mavisi")
        tap("Kuzey Ekibi")
        assertNull(state.album)
        assertEquals("kuzey ekibi", state.group)
        assertTrue(onScreen("Uzak Sinyal"))
    }

    /** A window crossing a width keeps the artist's page and the album open over it, and Back still closes the album first. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun aWindowCrossingAWidthKeepsTheAlbumOverTheArtist() {
        val state = show(ada(MusicLayout.List), WidthClass.Large)
        tap("Gece Mavisi")
        width = WidthClass.Compact
        compose.waitForIdle()
        assertEquals(ArtistSamples.album("Gece Mavisi"), state.album?.group)
        compose.onNodeWithTag("music-tracks").assertIsDisplayed()
        back()
        assertNull(state.album)
        assertEquals(ArtistSamples.ada, state.group)
        assertTrue(onScreen("4 albüm · 38 parça"))
        width = WidthClass.Large
        compose.waitForIdle()
        assertEquals(ArtistSamples.ada, state.group)
        assertTrue(onScreen("Yer aldığı albümler"))
    }

    // ------------------------------------------------------------ for every hand

    /** What can be tapped on the page is a finger's size (S-1407: 48 dp) and has a name. */
    private fun assertAFingersTargets() {
        val density = compose.density
        val nodes = compose.onAllNodes(hasClickAction() and (hasAnyAncestor(hasTestTag("music-artist")) or hasAnyAncestor(hasTestTag("music-group-header")))).fetchSemanticsNodes()
        assertTrue(nodes.size > 5)
        val small = nodes.filter { with(density) { it.size.width.toDp() < 47.5.dp || it.size.height.toDp() < 47.5.dp } }
        assertTrue(small.joinToString { "${it.config} ${it.size}" }, small.isEmpty())
        val unnamed = nodes.filter {
            it.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() && it.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty()
        }
        assertTrue(unnamed.joinToString { "${it.config}" }, unnamed.isEmpty())
    }

    @Test
    fun aPhonesTargetsAreAFingers() {
        show(ada())
        assertAFingersTargets()
        scrollTo("Rüzgâra Karşı")
        assertAFingersTargets()
    }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun aTabletsTargetsAreAFingers() {
        show(ada(), WidthClass.Large)
        assertAFingersTargets()
    }

    // ------------------------------------------------------------ the review's and the second sweep's, at the owner's phone's size

    private fun named(name: String) = compose.onNode(hasTestTag("music-section") and hasText(name), useUnmergedTree = true)

    /** Opened from a list at its top, whose header lies composed under the page: the way back names the page all the same. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun theWayBackNamesAPageOpenedFromAListAtItsTop() {
        show(artists())
        compose.onNodeWithTag("music-views").assertIsDisplayed()
        tap("Ada Karan")
        compose.onNodeWithTag("music-section", useUnmergedTree = true).assertDoesNotExist()
        scrollTo("Kuyu")
        named("Ada Karan").assertIsDisplayed()
        // and an album from the artist's first screen
        page().performScrollToNode(hasTestTag("music-group-header"))
        compose.waitForIdle()
        tap("Gece Mavisi")
        compose.onNodeWithTag("music-section", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("music-tracks").performScrollToNode(hasText("Şafak"))
        compose.waitForIdle()
        named("Gece Mavisi").assertIsDisplayed()
        back()
        compose.onNodeWithTag("music-section", useUnmergedTree = true).assertDoesNotExist()
    }

    /** "Dönüştür…" of a page whose list was never laid out under it (or is scrolled past its header): the window opens. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun theConverterOpensOverAPhonesPage() {
        show(ada())
        compose.onNodeWithTag("music-header").assertDoesNotExist()
        compose.runOnIdle { converting = library.tracks.take(3) }
        compose.waitForIdle()
        compose.onNodeWithTag("convert-dialog").assertExists()
        compose.runOnIdle { converting = null }
        compose.waitForIdle()
        compose.onNodeWithTag("convert-dialog").assertDoesNotExist()
        // from the library itself, its header in sight: one window, not two
        back()
        compose.runOnIdle { converting = library.tracks.take(3) }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithTag("convert-dialog").fetchSemanticsNodes().size)
    }

    /** A long name takes its second line in every order; the most played say how often. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun aPhonesTracksHaveTheirNamesAndTheirCounts() {
        val long = "Sabaha Kadar (Canlı, Kadıköy Sahnesi 2019)"
        val state = show(ada())
        ArtistOrder.entries.forEach { order ->
            compose.runOnIdle { state.changeArtistOrder(order) }
            compose.waitForIdle()
            scrollTo(long)
            val laid = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            compose.onNodeWithText(long, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(laid) }
            assertEquals("$order", 2, laid.first().lineCount)
            assertFalse("$order", laid.first().isLineEllipsized(1))
            assertEquals("$order", order == ArtistOrder.Plays, compose.onAllNodesWithText("34 çalınma", substring = true).fetchSemanticsNodes().isNotEmpty())
        }
    }

    /** The columns' menu ticks what the table shows in every order, and a choice starts from it. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun theColumnsMenuIsOfTheColumnsShown() {
        val state = show(MusicBrowserState(view = MusicView.Artists, group = ArtistSamples.ada, artistOrder = ArtistOrder.Plays), WidthClass.Large)
        assertEquals(MusicColumn.ARTIST_FLAT_DEFAULT, state.tableColumns)
        val labels = MusicColumn.entries.associateWith { it.name }
        val ticked = columnMenu(state, labels).filterIsInstance<MenuEntry.Item>().filter { it.checked == true }.map { it.label }
        assertEquals(setOf("Album", "Plays", "Duration"), ticked.toSet())
        compose.runOnIdle { state.toggle(MusicColumn.Album) }
        assertEquals(listOf(MusicColumn.Title, MusicColumn.Plays, MusicColumn.Duration), state.columns)
    }

    /** A long list of artists, to fold the wide page's top by scrolling. */
    private val many = MusicLibrary(
        (1..60).flatMap { i -> (1..3).map { n -> Track(i * 10L + n, "file:///m/$i-$n.flac", "Parça $n", "Sanatçı %02d".format(i), null, "Albüm %02d".format(i), "Pop", 2000, n, 1, 200_000, "/m") } },
        java.util.Locale.forLanguageTag("tr"),
    )

    /** Opened from a list whose scroll has folded the top: in no frame do the band and the title come back. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun noFrameShowsTheWholeTopWhenAGroupOpensFromAScrolledList() {
        val state = show(MusicBrowserState(view = MusicView.Albums), WidthClass.Large, shown = many)
        fun tabs() = compose.onNodeWithTag("music-views").fetchSemanticsNode().boundsInRoot.top
        val whole = tabs()
        assertTrue(whole > 200f)
        compose.onNodeWithTag("music-grid").performTouchInput { swipeUp(durationMillis = 400) }
        compose.waitForIdle()
        val folded = tabs()
        assertTrue("$folded", folded < 40f)
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { state.group = many.groups(MusicView.Albums).first { it.title == "Albüm 20" }.key }
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            // the strip and the tabs' own space over them, never the band
            assertTrue("frame $it: the tabs at ${tabs()}", tabs() <= 68f + folded + 1f)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithTag("music-header").assertHeightIsEqualTo(68.dp)
        compose.onNodeWithTag("music-search").assertIsDisplayed()
        // and back: the list as it was left, its top folded
        back()
        assertNull(state.group)
        assertTrue("${tabs()}", tabs() < 40f)
    }

    /** O4 by the tab itself. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun theChosenTabTappedGoesToTheTop() {
        show(MusicBrowserState(view = MusicView.Albums), shown = many)
        compose.onNodeWithTag("music-grid").performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.7f, durationMillis = 600) }
        compose.waitForIdle()
        tap("Albümler")
        val header = compose.onNodeWithTag("music-header").fetchSemanticsNode()
        assertEquals(0f, header.positionInRoot.y, 1f)
    }

    /** An album's page on the owner's phone: the artist's name whole, the rest under it where they do not share a line. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun anAlbumsArtistIsWholeInItsHeader() {
        val state = show(MusicBrowserState(view = MusicView.Albums, group = ArtistSamples.album("Boğaz'da Bir Akşam")))
        fun whole(name: String) {
            val laid = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            compose.onNode(hasText(name) and hasAnyAncestor(hasTestTag("link")), useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(laid) }
            assertFalse(name, laid.first().isLineEllipsized(laid.first().lineCount - 1))
        }
        whole("Çeşitli Sanatçılar")
        // no line starts with the dot
        compose.onNodeWithText("2018 · 2 parça · 8 dk", useUnmergedTree = true).assertIsDisplayed()
        compose.runOnIdle { state.group = ArtistSamples.album("Itrî'nin İzinde") }
        compose.waitForIdle()
        whole("Kadri Erdem")
    }

    /** The same on a tablet, where the header's buttons leave the line little room (the emulator walk's "Na… · 2023 · 8 tracks"). */
    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
    fun aWideAlbumsArtistIsWholeInItsHeader() {
        val names = listOf("Çeşitli Sanatçılar ve Boğaziçi Oda Orkestrası", "Nağmedar Walk", "U2")
        var name by mutableStateOf(names[0])
        width = WidthClass.Expanded
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                CompositionLocalProvider(LocalWidthClass provides width) {
                    // the page's width beside the docked panel
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.width(650.dp)) {
                        WideGroupHeader(
                            library.groups(MusicView.Albums).first { it.title == "Tuz ve Kül" }.copy(artist = name), MusicView.Albums, emptyMap(), null,
                            onPlay = {}, onShuffle = {}, menu = { emptyList() }, onBack = {}, onArtist = {}, tools = { ColumnsIconButton(ada()) },
                        )
                    }
                }
            }
        }
        names.forEach {
            name = it
            compose.waitForIdle()
            val laid = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            compose.onNode(hasText(it) and hasAnyAncestor(hasTestTag("link")), useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { get -> get(laid) }
            assertFalse(it, laid.first().isLineEllipsized(laid.first().lineCount - 1))
            // the rest whole too, short of the buttons
            val rest = compose.onNodeWithText("2023 · 10 parça", substring = true, useUnmergedTree = true).fetchSemanticsNode()
            assertTrue(it, rest.boundsInRoot.right <= compose.onNodeWithTag("music-play").fetchSemanticsNode().boundsInRoot.left)
        }
    }
}
