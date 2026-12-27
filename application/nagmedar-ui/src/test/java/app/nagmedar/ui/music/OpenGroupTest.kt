package app.nagmedar.ui.music

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.rightClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.components.InspectorState
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.rememberInspectorState
import app.nagmedar.ui.library.ScanState
import app.nagmedar.ui.shell.LocalWidthClass
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.tags.TagEditRequest
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 1.6.0 (the independent review's blocker): the library made again under an open group (a delete, a tag edit, a scan). What
 * the page shows, plays, queues and above all deletes is what is in the group in the library as it is, at once and once
 * the new groups are made; a group with nothing left closes to where Back goes.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w411dp-h891dp-mdpi")
class OpenGroupTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val tr = Locale.forLanguageTag("tr")
    private var library by mutableStateOf(MusicLibrary(ArtistSamples.tracks, tr))
    private var width by mutableStateOf(WidthClass.Compact)

    private lateinit var open: MusicBrowserState
    private lateinit var panelState: InspectorState
    private var techKnown by mutableStateOf(true)

    private val played = mutableListOf<Pair<List<String>, Int>>()
    private val queued = mutableListOf<List<String>>()
    private val deleted = mutableListOf<List<String>>()

    private val actions = object : MusicActions {
        override fun play(tracks: List<Track>, index: Int) {
            played += tracks.map { it.title } to index
        }

        override fun queue(tracks: List<Track>) {
            queued += tracks.map { it.title }
        }

        override fun menu(track: Track, play: () -> Unit, select: (() -> Unit)?): List<MenuEntry> = emptyList()

        override val delete: (List<Track>) -> Unit get() = { tracks -> deleted += tracks.map { it.title } }

        override val editTags: (List<Track>) -> Unit get() = { tracks -> TagEditRequest.toInspector(tracks) }
    }

    /** What the panel's editor was given. */
    private val panel = MusicInspectorContent(
        tags = { subject -> Text("etiketler ${subject.track?.title ?: "çalan"}") },
        signal = { _ -> }, lyrics = { _ -> }, queue = {},
        edit = { subject, _ -> Text("düzenle: " + subject.tracks.joinToString { it.title }.ifEmpty { "çalan" }) },
    )

    private fun show(state: MusicBrowserState, first: WidthClass = WidthClass.Compact, input: InputMode = InputMode.Touch, inspector: Boolean = false): MusicBrowserState {
        width = first
        open = state
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = input) {
                CompositionLocalProvider(LocalWidthClass provides width) {
                    if (width == WidthClass.Compact) {
                        PhoneMusicPage(
                            library, ScanState.Idle, state, actions, EbruInks.Default, probing = 0, stats = ArtistSamples.stats,
                            recent = emptyList(), converting = null, onConverted = {}, onAddFolder = {}, onSearch = {}, techKnown = techKnown,
                        )
                    } else {
                        WideMusicPage(
                            library, ScanState.Idle, state, actions, EbruInks.Default, probing = 0, stats = ArtistSamples.stats,
                            recent = emptyList(), converting = null, onConverted = {}, onAddFolder = {}, onSearch = {}, inspector = panel.takeIf { inspector },
                            inspectorState = rememberInspectorState().also { panelState = it }, techKnown = techKnown,
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        return state
    }

    private fun albums(title: String, sort: MusicSort? = null) = MusicBrowserState(view = MusicView.Albums, group = ArtistSamples.album(title), sort = sort)

    private fun ada(layout: MusicLayout = MusicLayout.Grid) = MusicBrowserState(view = MusicView.Artists, group = ArtistSamples.ada, layout = layout)

    /** The library read again: [change] made to its tracks; then [check]ed in the first frame it is in, and with its groups made. */
    private fun changed(change: (List<Track>) -> List<Track>, check: () -> Unit) {
        compose.runOnIdle { library = MusicLibrary(change(library.tracks), tr) }
        compose.waitForIdle()
        check()
        // what is made off the main thread
        repeat(4) {
            Thread.sleep(50)
            compose.waitForIdle()
        }
        // (the way in on screen has its groups made; an artist's page its albums with it)
        compose.waitUntil(5_000) { library.madeGroups(open.view, open.filter) != null }
        compose.waitForIdle()
        check()
    }

    /** [title]'s tags changed: another album, still the same file. */
    private fun retagged(title: String, album: String): (List<Track>) -> List<Track> = { all -> all.map { if (it.title == title) it.copy(album = album) else it } }

    private fun without(gone: (Track) -> Boolean): (List<Track>) -> List<Track> = { all -> all.filterNot(gone) }

    private fun onScreen(text: String): Boolean {
        val window = compose.onAllNodes(isRoot())[0].fetchSemanticsNode().boundsInRoot
        return compose.onAllNodesWithText(text).fetchSemanticsNodes().any { it.layoutInfo.isPlaced && it.boundsInRoot.let { b -> b.height > 0f && b.overlaps(window) } }
    }

    private fun tap(text: String) {
        compose.onAllNodes(hasText(text) and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    /** The open page's own menu: a phone's chips' "⋮", a wide header's "⋯". */
    private fun menu(entry: String) {
        if (width == WidthClass.Compact) compose.onNodeWithTag("music-options").performClick()
        else compose.onNode(hasAnyAncestor(hasTestTag("music-group-menu")) and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText(entry).performClick()
        compose.waitForIdle()
    }

    /** Everything the page acts with has [titles], and nothing else. */
    private fun assertActsOn(titles: List<String>) {
        compose.onNodeWithTag("music-play").performClick()
        compose.waitForIdle()
        assertEquals(titles, played.last().first)
        compose.onNodeWithTag("music-shuffle").performClick()
        compose.waitForIdle()
        assertEquals(titles.toSet(), played.last().first.toSet())
        assertEquals(titles.size, played.last().first.size)
        menu("Sıraya ekle")
        assertEquals(titles, queued.last())
        menu("Sil…")
        assertEquals(titles, deleted.last())
    }

    private fun titles(album: String) = ArtistSamples.tracks.filter { it.album == album }.map { it.title }

    // ------------------------------------------------------------ an album

    /** The review's case: one track retagged out of the open album; "Sil…" must not take its file. */
    @Test
    fun aTrackRetaggedOutOfAnOpenAlbumIsNotDeletedWithIt() {
        show(albums("Gece Mavisi"))
        assertActsOn(titles("Gece Mavisi"))
        val left = titles("Gece Mavisi") - "Kuyu"
        changed(retagged("Kuyu", "Başka")) {
            assertTrue(onScreen("2019 · 10 parça", part = true))
            assertFalse(onScreen("Kuyu"))
            assertActsOn(left)
        }
        // left and come back to: the same library's list is not the old one either
        assertFalse(deleted.drop(1).any { "Kuyu" in it })
    }

    private fun onScreen(text: String, part: Boolean): Boolean = compose.onAllNodes(hasText(text, substring = part)).fetchSemanticsNodes().any { it.layoutInfo.isPlaced }

    /** A sorted table's order is of the tracks the library has now, not of what was asked for first. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun aSortedAlbumOnAWideWindowFollowsTheLibrary() {
        val state = show(albums("Gece Mavisi", MusicSort(MusicColumn.Title, false)), WidthClass.Large)
        fun sorted(titles: List<String>) = sortTracks(ArtistSamples.tracks.filter { it.title in titles && it.album == "Gece Mavisi" }, state.sort, tr).map { it.title }
        assertActsOn(sorted(titles("Gece Mavisi")))
        changed(retagged("Kuyu", "Başka")) { assertActsOn(sorted(titles("Gece Mavisi") - "Kuyu")) }
        changed(without { it.title == "Sis" }) { assertActsOn(sorted(titles("Gece Mavisi") - "Kuyu" - "Sis")) }
        // and one come into it
        changed(retagged("Oda", "Gece Mavisi")) {}
        assertActsOn(sortTracks(library.tracks.filter { it.album == "Gece Mavisi" }, state.sort, tr).map { it.title })
        assertTrue("Oda" in deleted.last())
    }

    /** A tap after a delete plays the row tapped. */
    @Test
    fun aTapUnderADeletedTrackPlaysItsRow() {
        show(albums("Gece Mavisi"))
        changed(without { it.title == "Sabaha Kadar" }) {
            tap("Kuyu")
            val (list, index) = played.last()
            assertEquals("Kuyu", list[index])
            assertFalse("Sabaha Kadar" in list)
            // a double tap's guard
            Thread.sleep(700)
        }
    }

    @Test
    fun anAlbumWithNothingLeftClosesToTheAlbums() {
        val state = show(albums("Liman Işıkları"))
        compose.onNode(hasContentDescription("Listeye dön")).assertExists()
        changed(without { it.album == "Liman Işıkları" }) {
            assertNull(state.group)
            // the chips are the library's again, their menu too
            compose.onNode(hasContentDescription("Listeye dön")).assertDoesNotExist()
            compose.onNodeWithTag("music-brand").assertExists()
        }
        compose.onNodeWithTag("music-grid").assertExists()
        assertFalse(onScreen("Martı"))
    }

    /** Its last track filed elsewhere, not deleted: the album is gone all the same. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun anAlbumWhoseLastTrackWasRetaggedCloses() {
        val state = show(albums("Gece Yolcusu"), WidthClass.Large)
        assertTrue(onScreen("Yağmur"))
        changed(retagged("Yağmur", "Başka")) { assertNull(state.group) }
        compose.onNodeWithText("Müzikler").assertExists()
        assertFalse(onScreen("Yağmur"))
    }

    /** Beside the groups: one the filter hides waits for it, one the library lost gives its place to the first. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun besideTheGroupsAFilterDoesNotCloseTheOpenOne() {
        val state = show(MusicBrowserState(view = MusicView.Albums, group = ArtistSamples.album("Gece Yolcusu"), layout = MusicLayout.List), WidthClass.Large)
        compose.runOnIdle { state.filter = TechFilter(depths = setOf(Depth.Dsd)) }
        compose.waitForIdle()
        Thread.sleep(100)
        compose.waitForIdle()
        assertEquals(ArtistSamples.album("Gece Yolcusu"), state.group)
        compose.runOnIdle { state.clearFilters() }
        compose.waitForIdle()
        assertTrue(onScreen("Yağmur"))
        changed(without { it.album == "Gece Yolcusu" }) { assertNull(state.group) }
        assertNotNull(state.opened)
        assertFalse(onScreen("Yağmur"))
    }

    /** Other ways in than the albums and the artists: a year's and a folder's page the same. */
    @Test
    fun aYearsPageFollowsTheLibraryToo() {
        val state = show(MusicBrowserState(view = MusicView.Years, group = "year:2016"))
        assertEquals(10, library.groups(MusicView.Years).first { it.key == state.group }.tracks.size)
        changed({ all -> all.map { if (it.title == "Demir") it.copy(year = 2017) else it } }) {
            menu("Sil…")
            assertEquals(9, deleted.last().size)
            assertFalse("Demir" in deleted.last())
        }
    }

    // ------------------------------------------------------------ an artist

    @Test
    fun anArtistsPageFollowsTheLibrary() {
        show(ada())
        assertTrue(onScreen("4 albüm · 38 parça"))
        val lost = titles("Liman Işıkları")
        val left = library.artistPage(ArtistSamples.ada)!!.artist.tracks.map { it.title }.size - lost.size
        // an album deleted from its cover's menu: its tracks go from "Parçalar" with it
        changed(without { it.album == "Liman Işıkları" }) {
            assertTrue(onScreen("3 albüm · $left parça"))
            compose.onNodeWithTag("music-play").performClick()
            compose.waitForIdle()
            assertEquals(left, played.last().first.size)
            assertFalse(played.last().first.any { it in lost })
            menu("Sil…")
            assertEquals(left, deleted.last().size)
            assertFalse(deleted.last().any { it in lost })
        }
        // one retagged to another artist: theirs now
        changed({ all -> all.map { if (it.title == "Kuyu") it.copy(artist = "Cemre Kaya") else it } }) {
            menu("Sil…")
            assertEquals(left - 1, deleted.last().size)
            assertFalse("Kuyu" in deleted.last())
        }
        compose.onNode(hasScrollToNodeAction() and hasTestTag("music-artist")).performScrollToNode(hasText("Yakamoz"))
        assertFalse(onScreen("Kuyu"))
    }

    /** With none of their own music left an artist named on others' albums keeps the page; with nothing at all it closes. */
    @Test
    fun anArtistWithNothingLeftClosesToTheArtists() {
        val state = show(ada())
        changed(without { it.filedArtist == "Ada Karan" }) {
            assertEquals(ArtistSamples.ada, state.group)
            assertTrue(onScreen("Yer aldığı albümler"))
            assertFalse(onScreen("Fener"))
            menu("Sil…")
            assertEquals(setOf("Parazit", "Rıhtımda"), deleted.last().toSet())
        }
        changed(without { it.artist?.contains("Ada Karan") == true }) { assertNull(state.group) }
        compose.onNode(hasContentDescription("Listeye dön")).assertDoesNotExist()
        compose.onNodeWithTag("music-grid").assertExists()
    }

    /** The first artist beside the artists is open unasked: the same holds of the page. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun theArtistOpenUnaskedFollowsTheLibraryToo() {
        val state = show(MusicBrowserState(view = MusicView.Artists, layout = MusicLayout.List), WidthClass.Large)
        assertNull(state.group)
        changed(without { it.album == "Gece Mavisi" }) {
            menu("Sil…")
            assertEquals(27, deleted.last().size)
            assertFalse("Kuyu" in deleted.last())
        }
        changed(without { it.artist?.contains("Ada Karan") == true }) {}
        // the next one in their place
        menu("Sil…")
        assertEquals(listOf("Yağmur"), deleted.last())
    }

    // ------------------------------------------------------------ an album opened on an artist's page

    @Test
    fun anAlbumOverItsArtistFollowsTheLibraryAndClosesToTheArtist() {
        val state = show(ada().apply { openAlbum(ArtistSamples.ada, ArtistSamples.album("Gece Mavisi")) })
        assertActsOn(titles("Gece Mavisi"))
        changed(retagged("Kuyu", "Başka")) { assertActsOn(titles("Gece Mavisi") - "Kuyu") }
        assertFalse(deleted.drop(1).any { "Kuyu" in it })
        changed(without { it.album == "Gece Mavisi" }) {
            assertNull(state.album)
            assertEquals(ArtistSamples.ada, state.group)
        }
        // the artist's page, with the track in its new album
        compose.onNode(hasContentDescription("Listeye dön")).assertExists()
        menu("Sil…")
        assertEquals(28, deleted.last().size)
        assertTrue("Kuyu" in deleted.last())
    }

    /** The artist's guest track leaves another's album open over the page: the album is there still, and stays open. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun anothersAlbumStaysOpenWhenTheGuestTrackGoes() {
        val state = show(ada().apply { openAlbum(ArtistSamples.ada, ArtistSamples.album("Uzak Sinyal")) }, WidthClass.Large)
        assertActsOn(listOf("Uzak Sinyal", "Parazit"))
        changed(without { it.title == "Parazit" }) {
            assertEquals(ArtistSamples.album("Uzak Sinyal"), state.album?.group)
            assertActsOn(listOf("Uzak Sinyal"))
        }
        // the artist and the album gone together: all the way back
        changed(without { it.artist?.contains("Ada Karan") == true || it.album == "Uzak Sinyal" }) {
            assertNull(state.album)
            assertNull(state.group)
        }
    }

    // ------------------------------------------------------------ "Etiketleri düzenle…" on a cover

    private fun cover(text: String) = compose.onAllNodes(hasText(text) and hasClickAction()).onFirst()

    /** The review's second finding: the editor opened on what plays; the album's tracks are none of the page's rows. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi-keysexposed-qwerty")
    fun aCoversTagsAreItsOwnTracksOnAnArtistsPage() {
        show(ada(), WidthClass.Large, InputMode.Pointer, inspector = true)
        compose.onNodeWithText("etiketler çalan").assertExists()
        cover("Kuzey Ekibi · 2021").performMouseInput { rightClick(center) }
        compose.waitForIdle()
        compose.onNodeWithText("Etiketleri düzenle…").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("düzenle: Uzak Sinyal, Parazit").assertExists()
        // and no selection of rows the page does not have
        compose.onNodeWithText("0 parça seçili").assertDoesNotExist()
        // an album of the artist's own: its tracks, selected in the page
        cover("2012 · 8 parça").performMouseInput { rightClick(center) }
        compose.waitForIdle()
        compose.onNodeWithText("Etiketleri düzenle…").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("düzenle: " + titles("İlk Kayıtlar").joinToString()).assertExists()
    }

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi-keysexposed-qwerty")
    fun aCoversTagsAreItsOwnTracksInTheGrid() {
        show(MusicBrowserState(view = MusicView.Albums), WidthClass.Large, InputMode.Pointer, inspector = true)
        cover("Cemre Kaya · 2016").performMouseInput { rightClick(center) }
        compose.waitForIdle()
        compose.onNodeWithText("Etiketleri düzenle…").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("düzenle: Yağmur").assertExists()
        // its file gone meanwhile: the editor says so itself, it does not go to another
        changed(without { it.title == "Yağmur" }) { compose.onNodeWithText("düzenle: Yağmur").assertExists() }
    }

    // ------------------------------------------------------------ the editor after a save, a page after a cold start

    private fun editing(titles: String) = compose.onNodeWithText("düzenle: $titles").assertExists()

    /** Saved into another album, the track leaves the page as the library reads it: the editor stays on it, not on what plays. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi-keysexposed-qwerty")
    fun theEditorStaysOnATrackSavedOutOfThePage() {
        show(albums("Gece Mavisi"), WidthClass.Large, InputMode.Pointer, inspector = true)
        val kuyu = library.tracks.first { it.title == "Kuyu" }
        compose.runOnIdle { TagEditRequest.toInspector(listOf(kuyu)) }
        compose.waitForIdle()
        editing("Kuyu")
        changed(retagged("Kuyu", "Başka")) {
            assertFalse(onScreen("Kuyu"))
            editing("Kuyu")
        }
        // and once more, and back on the album
        changed(without { it.title == "Sis" }) { editing("Kuyu") }
        changed(retagged("Kuyu", "Gece Mavisi")) { editing("Kuyu") }
        // another asked for: that one
        compose.runOnIdle { TagEditRequest.toInspector(library.tracks.filter { it.title == "Buğu" || it.title == "Ayaz" }) }
        compose.waitForIdle()
        editing("Buğu, Ayaz")
        // one of the two saved away: both still, as they were saved; one of them let go of by the user: the other
        changed(retagged("Buğu", "Başka")) { editing("Buğu, Ayaz") }
        // the view left: nothing held
        compose.runOnIdle { panelState.selectedTab = 0 }
        compose.waitForIdle()
        compose.onNodeWithText("etiketler Ayaz").assertExists()
    }

    /** A row selected and "Düzenle" opened from the panel: the same; the user's own change of the selection is followed. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi-keysexposed-qwerty")
    fun theEditorFollowsTheUsersSelectionAndNotThePages() {
        show(albums("Gece Mavisi"), WidthClass.Large, InputMode.Pointer, inspector = true)
        fun row(title: String) = compose.onNode(hasText(title) and hasClickAction() and !hasAnyAncestor(hasTestTag("inspector")))
        row("Kuyu").performClick()
        compose.runOnIdle { panelState.selectedTab = MUSIC_EDIT_TAB }
        compose.waitForIdle()
        editing("Kuyu")
        row("Ayaz").performClick()
        compose.waitForIdle()
        editing("Ayaz")
        changed(retagged("Ayaz", "Başka")) { editing("Ayaz") }
        row("Buğu").performClick()
        compose.waitForIdle()
        editing("Buğu")
        compose.runOnIdle { TagEditRequest.toInspector(library.tracks.filter { it.title in setOf("Kuyu", "Buğu") }) }
        compose.waitForIdle()
        editing("Kuyu, Buğu")
        // of the two selected the user keeps one: not both edited
        row("Kuyu").performClick()
        compose.waitForIdle()
        editing("Kuyu")
    }

    /** Restored before what the engine read is loaded: a filtered album and a composer's page wait, and are there once it is. */
    @Test
    fun aRestoredPageWaitsForWhatIsNotKnownYet() {
        val known = library
        library = MusicLibrary(known.tracks.map { it.copy(tech = null) }, tr)
        techKnown = false
        val state = show(MusicBrowserState(view = MusicView.Albums, group = ArtistSamples.album("Gece Mavisi"), filter = TechFilter(depths = setOf(Depth.Bits24))))
        assertEquals(ArtistSamples.album("Gece Mavisi"), state.group)
        compose.runOnIdle {
            library = known
            techKnown = true
        }
        compose.waitForIdle()
        assertEquals(ArtistSamples.album("Gece Mavisi"), state.group)
        assertTrue(onScreen("Kuyu"))
        // a composer's
        compose.runOnIdle {
            techKnown = false
            state.clearFilters()
            state.open(MusicView.Composers)
            state.group = "itrî"
        }
        compose.waitForIdle()
        assertEquals("itrî", state.group)
        // known, and there is none: it closes
        compose.runOnIdle { techKnown = true }
        compose.waitForIdle()
        assertNull(state.group)
    }
}
