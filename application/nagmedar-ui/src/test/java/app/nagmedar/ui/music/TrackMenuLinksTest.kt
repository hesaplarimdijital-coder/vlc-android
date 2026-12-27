package app.nagmedar.ui.music

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.components.MenuEntry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.videolan.medialibrary.MLServiceLocator
import org.videolan.medialibrary.interfaces.media.MediaWrapper

/** 1.6.0 (O3): "Albüme git" and "Sanatçıya git" in the app's own menus, without the way to the page one is on. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "tr")
class TrackMenuLinksTest {

    private val context: Application = ApplicationProvider.getApplicationContext()

    private val kuyu = ArtistSamples.tracks.first { it.title == "Kuyu" }

    private val actions = ServiceMusicActions(
        context,
        ArtistSamples.tracks.associate { track ->
            track.uri to MLServiceLocator.getAbstractMediaWrapper(Uri.parse(track.uri)).apply {
                type = MediaWrapper.TYPE_AUDIO
                title = track.title
            }
        },
        onAddToPlaylist = {},
        canDelete = true,
    )

    @After
    fun taken() {
        MusicLinks.pending?.let(MusicLinks::taken)
    }

    private fun List<MenuEntry>.labels() = filterIsInstance<MenuEntry.Item>().map { it.label }

    private fun List<MenuEntry>.click(label: String) = filterIsInstance<MenuEntry.Item>().first { it.label == label }.onClick()

    @Test
    fun aTracksMenuLeadsToItsAlbumAndItsArtist() {
        // as the playlists ask for it: nowhere in particular
        val menu = actions.menu(kuyu, play = {}, select = null)
        val labels = menu.labels()
        assertTrue(labels.toString(), labels.indexOf("Listeye ekle…") < labels.indexOf("Albüme git"))
        assertEquals(labels.indexOf("Albüme git") + 1, labels.indexOf("Sanatçıya git"))
        assertTrue(labels.toString(), labels.indexOf("Sanatçıya git") < labels.indexOf("Medya bilgisi"))
        assertEquals("Sil…", labels.last())
        menu.click("Albüme git")
        assertEquals(MusicLink(MusicView.Albums, listOf(ArtistSamples.album("Gece Mavisi")), within = true), MusicLinks.pending)
        menu.click("Sanatçıya git")
        assertEquals(MusicLink(MusicView.Artists, listOf(ArtistSamples.ada)), MusicLinks.pending)
    }

    @Test
    fun noWayToThePageOneIsOn() {
        val onAlbum = actions.menu(kuyu, play = {}, select = null, here = setOf(ArtistSamples.album("Gece Mavisi"))).labels()
        assertFalse("Albüme git" in onAlbum)
        assertTrue("Sanatçıya git" in onAlbum)
        val onArtist = actions.menu(kuyu, play = {}, select = null, here = setOf(ArtistSamples.ada)).labels()
        assertTrue("Albüme git" in onArtist)
        assertFalse("Sanatçıya git" in onArtist)
    }

    /** What plays from a group's page keeps the page's name for the player, and the menu's ways out with it. */
    @Test
    fun aGroupsActionsHaveTheSameMenu() {
        val album = ArtistSamples.library.groups(MusicView.Albums).first { it.title == "Gece Mavisi" }
        val sourced = actions.playingFrom(groupSource(MusicView.Albums, album))
        assertFalse("Albüme git" in sourced.menu(kuyu, {}, null, setOf(album.key)).labels())
        // the album's own menu: its artist, once; an artist's has none
        val res = context.resources
        assertEquals(1, groupMenu(res, album, sourced, MusicView.Albums).labels().count { it == "Sanatçıya git" })
        val ada = ArtistSamples.library.groups(MusicView.Artists).first { it.key == ArtistSamples.ada }
        assertFalse("Sanatçıya git" in pageMenu(res, MusicView.Artists, ada, ada.tracks, actions, emptyList()).labels())
        // the page's menu leaves "Oynat" to the page's button
        assertEquals("Hemen sonra oynat", pageMenu(res, MusicView.Albums, album, album.tracks, actions, emptyList()).labels().first())
    }
}
