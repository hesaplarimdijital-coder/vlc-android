package app.nagmedar.ui.music

import androidx.compose.runtime.saveable.SaverScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.6.0: where the library is, two levels deep: the group open in a way in, an album over an artist's page; what is kept. */
class MusicBrowserStateTest {

    private val saver = MusicBrowserState.saver(keep = { _, _ -> })

    /** The state as a window made anew has it (turned, resized on DeX). */
    private fun MusicBrowserState.remade(): MusicBrowserState =
        saver.restore(with(saver) { SaverScope { true }.save(this@remade) }!!)!!

    @Test
    fun aLevelBackAtATime() {
        val state = MusicBrowserState(view = MusicView.Artists)
        state.openAlbum("ada", "album:ada\u0000bir")
        assertEquals("ada", state.group)
        assertEquals("album:ada\u0000bir", state.album?.group)
        assertEquals(MusicView.Albums, state.album?.view)
        state.back()
        assertNull(state.album)
        assertEquals("ada", state.group)
        state.back()
        assertNull(state.group)
    }

    @Test
    fun anotherGroupOrTabClosesTheAlbum() {
        val state = MusicBrowserState(view = MusicView.Artists)
        state.openAlbum("ada", "album:ada\u0000bir")
        state.group = "deniz"
        assertNull(state.album)
        state.openAlbum("deniz", "album:deniz\u0000iki")
        state.open(MusicView.Genres)
        assertNull(state.album)
        assertNull(state.group)
        // only an artist has albums over their page
        state.openAlbum("caz", "album:deniz\u0000iki")
        assertNull(state.album)
        assertNull(state.group)
    }

    @Test
    fun aLinkToTheArtistClosesTheAlbumOverThem() {
        val state = MusicBrowserState(view = MusicView.Artists)
        state.openAlbum("ada", "album:ada\u0000bir")
        state.show(MusicView.Artists, "ada", clearFilter = false)
        assertNull(state.album)
        assertEquals("ada", state.group)
        assertEquals("ada", state.reveal)
        state.reveal = null
        // one who is not among the artists: nothing to scroll the list to
        state.show(MusicView.Artists, "konuk", clearFilter = false, listed = false)
        assertNull(state.reveal)
    }

    @Test
    fun theTabTappedAgain() {
        val state = MusicBrowserState(view = MusicView.Artists)
        state.openAlbum("ada", "album:ada\u0000bir")
        state.again()
        assertNull(state.group)
        assertNull(state.album)
        assertEquals(MusicView.Artists, state.view)
    }

    @Test
    fun aWindowMadeAnewIsWhereItWas() {
        val state = MusicBrowserState(view = MusicView.Artists)
        state.openAlbum("ada", "album:ada\u0000bir")
        state.changeArtistOrder(ArtistOrder.Name)
        state.sort = MusicSort(MusicColumn.Duration, false)
        state.oldestFirst = true
        state.album!!.sort = MusicSort(MusicColumn.Title, true)
        state.album!!.toggle(MusicColumn.Format)
        val again = state.remade()
        assertEquals("ada", again.group)
        assertEquals("album:ada\u0000bir", again.album?.group)
        assertEquals(MusicSort(MusicColumn.Title, true), again.album?.sort)
        assertEquals(state.album!!.columns, again.album?.columns)
        assertEquals(ArtistOrder.Name, again.artistOrder)
        assertEquals(MusicSort(MusicColumn.Duration, false), again.sort)
        assertTrue(again.oldestFirst)
        // the tracks without an artist are a page of their own, whose key is ""
        assertEquals("", MusicBrowserState(view = MusicView.Artists, group = "").remade().group)
        assertNull(MusicBrowserState(view = MusicView.Artists).remade().group)
    }

    /** The columns of an album over an artist's page are the albums' and kept as theirs; the tab kept stays the artists'. */
    @Test
    fun theAlbumsColumnsAreKeptAsTheAlbums() {
        val views = mutableListOf<MusicView>()
        val columns = mutableMapOf<MusicView, List<MusicColumn>>()
        val state = MusicBrowserState(
            view = MusicView.Artists, keep = { view, _ -> views += view }, keepColumns = { view, chosen -> columns[view] = chosen },
            columnsOf = { view -> if (view == MusicView.Albums) listOf(MusicColumn.Title, MusicColumn.Duration) else MusicColumn.defaultFor(view) },
        )
        state.openAlbum("ada", "album:ada\u0000bir")
        assertEquals(listOf(MusicColumn.Title, MusicColumn.Duration), state.album?.columns)
        state.album!!.toggle(MusicColumn.Duration)
        assertEquals(listOf(MusicColumn.Title), columns[MusicView.Albums])
        assertTrue(views.isEmpty())
        assertEquals(MusicColumn.ARTIST_DEFAULT, state.columns)
        assertEquals("nagmedar_music_columns_artist_page", columnsKey(MusicView.Artists))
    }

    @Test
    fun anOrderChosenGoesOverATablesColumn() {
        var kept = 0
        val state = MusicBrowserState(view = MusicView.Artists, keepArtistOrder = { kept++ })
        state.sort = MusicSort(MusicColumn.Duration, true)
        state.changeArtistOrder(ArtistOrder.Album)
        assertNull(state.sort)
        // the one there was already: nothing to keep
        assertEquals(0, kept)
        state.changeArtistOrder(ArtistOrder.Plays)
        assertEquals(1, kept)
    }
}
