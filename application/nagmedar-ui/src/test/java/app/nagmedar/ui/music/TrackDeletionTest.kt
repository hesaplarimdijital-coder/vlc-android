package app.nagmedar.ui.music

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.tags.ContentRef
import app.nagmedar.tags.TagMap
import app.nagmedar.ui.tags.LibraryIndexer
import app.nagmedar.ui.tags.MemoryTags
import app.nagmedar.ui.tags.TagCenter
import app.nagmedar.ui.theme.NagmedarTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.videolan.medialibrary.MLServiceLocator
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.tools.Notices

/** 1.3.0: "Sil…" asks first, says how many files go and that a CUE sheet's tracks stay; Delete hands over the files. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w1280dp-h800dp-mdpi")
class TrackDeletionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun track(id: Long, uri: String, title: String) =
        Track(id, uri, title, "Moğollar", null, "Moğollar", null, 1971, id.toInt(), 1, 200_000, "/storage/emulated/0/Music")

    private fun media(uri: String): MediaWrapper = MLServiceLocator.getAbstractMediaWrapper(Uri.parse(uri)).apply { type = MediaWrapper.TYPE_AUDIO }

    private val garip = "file:///storage/emulated/0/Music/02%20Garip.flac"
    private val cue = "file:///storage/emulated/0/Music/album.flac#cue=3"

    @Test
    fun theQuestionCountsTheFilesAndDeleteHandsThemOver() {
        val deleted = mutableListOf<List<MediaWrapper>>()
        TrackDeleteRequest.ask(listOf(track(2, garip, "Garip"), track(3, cue, "Haliç")), listOf(media(garip), media(cue)))
        compose.setContent { NagmedarTheme { TrackDeleteHost(delete = { deleted += it }) } }
        compose.onNodeWithText("1 parça silinsin mi?").assertExists()
        compose.onNodeWithText("Garip · Moğollar").assertExists()
        compose.onNodeWithText("CUE sayfasındaki 1 parça silinmez: albümün tamamı tek dosyadadır.").assertExists()
        compose.onNodeWithTag("delete-confirm").performClick()
        compose.waitForIdle()
        assertEquals(listOf(garip), deleted.single().map { it.uri.toString() })
        assertNull(TrackDeleteRequest.pending)
    }

    @Test
    fun cancelDeletesNothingAndACueSheetsTrackAloneCannotBe() {
        val deleted = mutableListOf<List<MediaWrapper>>()
        TrackDeleteRequest.ask(listOf(track(3, cue, "Haliç")), listOf(media(cue)))
        compose.setContent { NagmedarTheme { TrackDeleteHost(delete = { deleted += it }) } }
        compose.onNodeWithTag("delete-confirm").assertIsNotEnabled()
        compose.onNodeWithTag("delete-cancel").performClick()
        compose.waitForIdle()
        assertEquals(emptyList<List<MediaWrapper>>(), deleted)
        assertNull(TrackDeleteRequest.pending)
    }

    // ------------------------------------------------------------ 1.6.0: a whole group's "Sil…"

    @After
    fun nothingAsked() {
        TagCenter.forgetWritten()
        Notices.shown.value.forEach { Notices.dismiss(it.id) }
        Notices.hostStopped(this)
        TrackDeleteRequest.answered()
    }

    private val gece = listOf("Sis", "Kuyu", "Ayaz").mapIndexed { i, title ->
        Track(i + 1L, "file:///m/$i.flac", title, "Ada", null, "Gece", "Pop", 2019, i + 1, 1, 200_000, "/m")
    }
    private var library by mutableStateOf(MusicLibrary(gece))

    private fun askForGece() {
        val actions = ServiceMusicActions(compose.activity, gece.associate { it.uri to media(it.uri) }, canDelete = true, library = { library })
        val album = library.groups(MusicView.Albums).single { it.title == "Gece" }
        actions.deleteOf(MusicView.Albums, album, album.tracks)
    }

    private val deleted = mutableListOf<List<String>>()

    private fun answer() {
        compose.onNodeWithTag("delete-confirm").performClick()
        compose.waitForIdle()
    }

    /** The library read again under the open question: the track that has left the album is neither named nor deleted. */
    @Test
    fun aTrackThatLeavesTheAlbumUnderTheQuestionStays() {
        askForGece()
        compose.setContent { NagmedarTheme { TrackDeleteHost(delete = { files -> deleted += files.map { it.uri.toString() } }) } }
        compose.onNodeWithText("3 parça silinsin mi?").assertExists()
        compose.runOnIdle { library = MusicLibrary(gece.map { if (it.title == "Kuyu") it.copy(album = "Başka") else it }) }
        compose.waitForIdle()
        compose.onNodeWithText("2 parça silinsin mi?").assertExists()
        compose.onNodeWithText("Kuyu · Ada").assertDoesNotExist()
        answer()
        assertEquals(listOf(listOf(gece[0].uri, gece[2].uri)), deleted)
    }

    /** Saved in the tag editor a moment ago, the library not having read it yet: out of the album already. */
    @Test
    fun aTrackJustRetaggedIsNotDeletedWithItsOldAlbum() {
        val tags = MemoryTags()
        val kuyu = ContentRef(gece[1].uri)
        tags.put(kuyu, "TITLE" to listOf("Kuyu"), "ARTIST" to listOf("Ada"), "ALBUM" to listOf("Başka"))
        // a title alone changed: on the album still
        tags.put(ContentRef(gece[0].uri), "TITLE" to listOf("Sisli"), "ARTIST" to listOf("Ada"), "ALBUM" to listOf("Gece"), "DATE" to listOf("2019"))
        runBlocking { LibraryIndexer(compose.activity, tags, quietMs = 3_600_000).rescan(listOf(kuyu, ContentRef(gece[0].uri))) }
        askForGece()
        compose.setContent { NagmedarTheme { TrackDeleteHost(delete = { files -> deleted += files.map { it.uri.toString() } }) } }
        compose.onNodeWithText("2 parça silinsin mi?").assertExists()
        answer()
        assertEquals(listOf(listOf(gece[0].uri, gece[2].uri)), deleted)
        // put back by "Geri al": on it again
        TagCenter.wrote(kuyu, TagMap.of("ARTIST" to listOf("Ada"), "ALBUM" to listOf("Gece")))
        askForGece()
        assertEquals(3, TrackDeleteRequest.pending!!.deletable.size)
    }

    /** All of it moved away: the question goes, and says why; asked after, there is none. */
    @Test
    fun nothingLeftIsNotAskedAbout() {
        // a window that shows the notices
        Notices.hostStarted(this)
        fun said() = Notices.shown.value.count { it.text == "Burada silinecek parça yok" }.also { Notices.shown.value.forEach { n -> Notices.dismiss(n.id) } }
        askForGece()
        compose.setContent { NagmedarTheme { TrackDeleteHost(delete = { files -> deleted += files.map { it.uri.toString() } }) } }
        compose.onNodeWithTag("delete-confirm").assertExists()
        compose.runOnIdle { library = MusicLibrary(gece.map { it.copy(artist = "Deniz") }) }
        compose.waitForIdle()
        compose.onNodeWithTag("delete-confirm").assertDoesNotExist()
        assertNull(TrackDeleteRequest.pending)
        assertEquals(1, said())
        library = MusicLibrary(gece)
        // each just written, as the library may name an untagged compilation's artist itself
        gece.forEach { TagCenter.wrote(ContentRef(it.uri), TagMap.of("ARTIST" to listOf("Ece"), "ALBUM" to listOf("Gece"))) }
        askForGece()
        assertNull(TrackDeleteRequest.pending)
        assertEquals(1, said())
        assertEquals(emptyList<List<String>>(), deleted)
    }
}
