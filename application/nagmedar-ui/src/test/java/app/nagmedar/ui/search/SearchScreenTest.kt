package app.nagmedar.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.library.ScreenMemory
import app.nagmedar.ui.music.MusicView
import app.nagmedar.ui.radio.RadioSamples
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale
import kotlin.coroutines.CoroutineContext

/**
 * S-311: tracks found the Turkish way; network shares only when asked; nothing found said so.
 * 1.0.7: the artists and the albums are found too (an album by its artist as well) and open. 1.6.0: so are the podcasts
 * followed and the favourite stations; the commands are behind a chip, the syntax behind ⓘ.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w1280dp-h1200dp-mdpi-keysexposed-qwerty")
class SearchScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val played = mutableListOf<String>()
    private val opened = mutableListOf<GroupItem>()
    private var query by mutableStateOf("")
    private val ran = mutableListOf<String>()

    private fun page(data: SearchData = SearchSamples.data, commands: SearchCommands? = null) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Pointer) {
                SearchContent(
                    data = data,
                    query = query,
                    onQueryChange = { query = it },
                    onPlayTrack = { track, _ -> played += "track:${track.title}" },
                    onOpenGroup = { opened += it },
                    saved = SearchSamples.saved,
                    onOpenShow = { played += "show:${it.id}" },
                    onPlayStation = { played += "station:${it.station.name}" },
                    commands = commands,
                    work = Dispatchers.Unconfined,
                )
            }
        }
        compose.waitForIdle()
    }

    private fun shown(text: String) = compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().size

    private fun scrollTo(text: String) = compose.onNodeWithTag("search").performScrollToNode(hasText(text, substring = true))

    /** 1.6.0: the syntax's card, once always there, opens and closes by its button. */
    @Test
    fun theSyntaxIsBehindItsButton() {
        page()
        compose.onNodeWithText("Müzik, podcast ya da radyo ara").assertExists()
        compose.onNodeWithText("-canlı").assertDoesNotExist()
        compose.onNodeWithContentDescription("Arama sözdizimi").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("-canlı").assertExists()
        compose.onNodeWithTag("search-syntax").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("-canlı").assertDoesNotExist()
        query = "ada"
        compose.waitForIdle()
        compose.onNodeWithText("-canlı").assertDoesNotExist()
        compose.onNodeWithText(" ms", substring = true).assertDoesNotExist()
    }

    /** 1.6.0: a podcast followed by its title or its author, a favourite station by its name, its country or a tag. */
    @Test
    fun thePodcastsFollowedAndTheFavouriteStationsAreFound() {
        page()
        query = "gece"
        compose.waitForIdle()
        listOf("ALBÜMLER · 1", "PARÇALAR · 2", "PODCASTLER · 1", "RADYO · 1").forEach { compose.onNodeWithText(it).assertExists() }
        compose.onNodeWithText("“gece” için 5 sonuç").assertExists()
        compose.onNode(hasText("Gece Yarısı Sohbetleri") and hasClickAction()).performClick()
        compose.onNode(hasText("Gece Cazı") and hasClickAction()).performClick()
        assertEquals(listOf("show:7", "station:Gece Cazı"), played)
        query = "türkiye"
        compose.waitForIdle()
        compose.onNodeWithText("RADYO · 2").assertExists()
        query = "defne"
        compose.waitForIdle()
        compose.onNodeWithText("PODCASTLER · 1").assertExists()
        // the music alone
        query = "gece tür:müzik"
        compose.waitForIdle()
        compose.onNodeWithText("RADYO", substring = true).assertDoesNotExist()
    }

    /** 1.6.0: a kind with others under it shows its best six, all of them when asked; the last kind shows all it has. */
    @Test
    fun aLongKindLeavesRoomForTheNext() {
        page(SearchData((1..40).map { TrackItem("file:///Music/$it.flac", "Gece $it", "Ada Karan", "Gece Mavisi", 1_000) }))
        query = "gece"
        compose.waitForIdle()
        compose.onNodeWithText("PARÇALAR · 40").assertExists()
        scrollTo("Gece Cazı")
        compose.onNodeWithText("Gece Cazı").assertExists()
        scrollTo("40 sonucun hepsini göster")
        compose.onNodeWithText("40 sonucun hepsini göster").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("40 sonucun hepsini göster").assertDoesNotExist()
        scrollTo("Gece 40")
        // nothing after the tracks: every one is listed
        query = "gece karan"
        compose.waitForIdle()
        compose.onNodeWithText("sonucun hepsini göster", substring = true).assertDoesNotExist()
    }

    /** 1.6.0: the commands are out of the way until their chip is on; then the page finds them alone, as the palette does. */
    @Test
    fun theCommandsAreBehindTheirChip() {
        fun item(kind: PaletteKind, label: String) = PaletteItem("${kind.name}:$label", kind, label, run = {})
        val items = listOf(item(PaletteKind.Command, "Geri al"), item(PaletteKind.Command, "Yayınla…"), item(PaletteKind.Screen, "Ayarlar"), item(PaletteKind.Setting, "Tema: Koyu"))
        page(commands = SearchCommands(recent = listOf("Command:Yayınla…"), run = { ran += it.label }) { items })
        query = "geri"
        compose.waitForIdle()
        compose.onNodeWithText("Geri al").assertDoesNotExist()
        compose.onNodeWithText("Komutlar").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Komut, ekran ya da ayar ara").assertExists()
        compose.onNodeWithText("KOMUTLAR · 1").assertExists()
        compose.onNodeWithText("Geri al").performClick()
        assertEquals(listOf("Geri al"), ran)
        // no media among them, nor the chip and the button that are the media's
        query = "ada"
        compose.waitForIdle()
        compose.onNodeWithText("SANATÇILAR", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Ağdakiler de").assertDoesNotExist()
        compose.onNodeWithTag("search-syntax").assertDoesNotExist()
        // without a query: what ran lately, then the commands
        query = ""
        compose.waitForIdle()
        compose.onNodeWithText("SON KULLANILANLAR · 1").assertExists()
        compose.onNodeWithText("KOMUTLAR · 1").assertExists()
        compose.onNodeWithText("Komutlar").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Geri al").assertDoesNotExist()
    }

    /**
     * 1.6.0: the search is made on its own dispatcher, not in composition, and again only when the query or what it looks
     * in changes: the libraries read again as they were (each five seconds while a podcast plays) start none.
     */
    @Test
    fun theSearchIsHandedToItsDispatcherAndMadeOnlyWhenSomethingChanged() {
        // what is handed over waits until the test runs it: on a thread of its own the test rule would take the result there
        val waiting = ArrayDeque<Runnable>()
        val held = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                waiting += block
            }
        }
        var searches = 0
        fun work() {
            compose.runOnIdle { while (waiting.isNotEmpty()) waiting.removeFirst().run() }
            compose.waitForIdle()
        }
        var data by mutableStateOf(SearchSamples.data)
        var saved by mutableStateOf(SearchSamples.saved)
        query = "gece"
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Pointer) {
                SearchContent(
                    data = data, query = query, onQueryChange = {}, onPlayTrack = { _, _ -> }, saved = saved, work = held,
                    search = { d, q, network, s ->
                        searches++
                        searchLibrary(d, q, network, s)
                    },
                )
            }
        }
        compose.waitForIdle()
        assertEquals("searched while the page was composed", 0, searches)
        work()
        compose.onNodeWithText("“gece” için 5 sonuç").assertExists()
        assertEquals(1, searches)
        // read again, the same
        data = SearchData(data.tracks.map { it.copy() }, data.groups.map { it.copy() })
        saved = SavedMedia(saved.showIndex.map { it.value.copy() }, saved.stationIndex.map { it.value.copy() })
        compose.waitForIdle()
        work()
        assertEquals(1, searches)
        // one podcast less
        saved = SavedMedia(emptyList(), saved.stationIndex.map { it.value })
        compose.waitForIdle()
        work()
        compose.onNodeWithText("“gece” için 4 sonuç").assertExists()
        assertEquals(2, searches)
        // until another query is searched the page keeps what it has, under that one's words
        query = "ada"
        compose.waitForIdle()
        compose.onNodeWithText("“gece” için 4 sonuç").assertExists()
        assertEquals(2, searches)
        work()
        compose.onNodeWithText("“ada” için", substring = true).assertExists()
        assertEquals(3, searches)
    }

    /** 1.6.0: back on the page (from an artist, say): what was found is there at once, "hepsini göster" still answered, and nothing searched again. */
    @Test
    fun thePageComesBackAsItWasLeft() {
        val memory = ScreenMemory()
        val pages = mutableStateOf(true)
        var searches = 0
        val data = SearchData((1..40).map { TrackItem("file:///Music/$it.flac", "Gece $it", "Ada Karan", "Gece Mavisi", 1_000) })
        query = "gece"
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Pointer) {
                val holder = rememberSaveableStateHolder()
                if (pages.value) {
                    holder.SaveableStateProvider("search") {
                        SearchContent(
                            data = data, query = query, onQueryChange = {}, onPlayTrack = { _, _ -> }, saved = SearchSamples.saved,
                            memory = memory, work = Dispatchers.Unconfined,
                            search = { d, q, network, s ->
                                searches++
                                searchLibrary(d, q, network, s)
                            },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        scrollTo("40 sonucun hepsini göster")
        compose.onNodeWithText("40 sonucun hepsini göster").performClick()
        compose.waitForIdle()
        scrollTo("Gece 40")
        pages.value = false
        compose.waitForIdle()
        compose.onNodeWithTag("search").assertDoesNotExist()
        pages.value = true
        compose.waitForIdle()
        compose.onNodeWithText("Gece 40").assertExists()
        assertEquals(1, searches)
    }

    @Test
    fun tracksAreFoundTheTurkishWay() {
        page()
        query = "kuzey"
        compose.waitForIdle()
        compose.onNodeWithText("“kuzey” için", substring = true).assertExists()
        compose.onNodeWithText("PARÇALAR · 1").assertExists()
        // no artist and no album is called so
        compose.onNodeWithText("SANATÇILAR", substring = true).assertDoesNotExist()
        compose.onNodeWithText("ALBÜMLER", substring = true).assertDoesNotExist()
        compose.onNode(hasText("Kuzeyden Esen", substring = true) and hasClickAction()).performClick()
        assertEquals(listOf("track:Kuzeyden Esen"), played)
        // "isik" finds "Işık"
        query = "isik"
        compose.waitForIdle()
        assertTrue(shown("Işıklar") >= 1)
    }

    /** 1.0.7: the artist by the name, the album by its artist's, then the artist's tracks; each of the two opens. */
    @Test
    fun artistsAndAlbumsAreFoundAndOpen() {
        page()
        query = "ada"
        compose.waitForIdle()
        compose.onNodeWithText("“ada” için 5 sonuç", substring = true).assertExists()
        compose.onNodeWithText("SANATÇILAR · 1").assertExists()
        compose.onNodeWithText("ALBÜMLER · 1").assertExists()
        compose.onNodeWithText("PARÇALAR · 2").assertExists()
        // "1 albüm · 2 parça" under the artist, "Ada Karan · 2 parça" under the album
        compose.onNode(hasText("1 albüm · 2 parça") and hasClickAction()).performClick()
        compose.onNode(hasText("Ada Karan · 2 parça") and hasClickAction()).performClick()
        assertEquals(listOf(MusicView.Artists to "Ada Karan", MusicView.Albums to "Gece Mavisi"), opened.map { it.view to it.title })
        assertTrue(played.isEmpty())
        // the album by its own name
        query = "liman"
        compose.waitForIdle()
        compose.onNodeWithText("ALBÜMLER · 1").assertExists()
        compose.onNodeWithText("SANATÇILAR", substring = true).assertDoesNotExist()
    }

    /** 1.0.7: a library read again that has not changed equals the one that is kept, so it stays; a changed one does not. */
    @Test
    fun aLibraryReadAgainIsTheOneKeptUntilItChanges() {
        val kept = SearchSamples.data
        fun again(tracks: List<TrackItem> = kept.tracks.map { it.copy() }, groups: List<GroupItem> = kept.groups.map { it.copy() }) = SearchData(tracks, groups)
        assertEquals(kept, again())
        assertEquals(kept.hashCode(), again().hashCode())
        assertNotEquals(kept, again(tracks = kept.tracks.dropLast(1)))
        assertNotEquals(kept, again(tracks = kept.tracks.map { if (it.title == "Fener") it.copy(title = "Fener (Canlı)") else it }))
        assertNotEquals(kept, again(groups = kept.groups.map { if (it.view == MusicView.Artists) it.copy(tracks = it.tracks + 1) else it }))
    }

    /** 1.0.7: the palette's media items are made once of a read, in a language: of that very read, not of one that equals it. */
    @Test
    fun thePalettesMediaAreMadeOnceOfAReadInALanguage() {
        val read = SearchSamples.data
        val turkish = Locale.forLanguageTag("tr")
        val media = PaletteMedia(read, turkish, emptyList())
        assertTrue(media.madeOf(read, turkish))
        assertFalse(media.madeOf(read, Locale.ENGLISH))
        assertFalse(media.madeOf(SearchData(read.tracks, read.groups), turkish))
    }

    @Test
    fun networkSharesOnlyWhenAsked() {
        page()
        query = "fener"
        compose.waitForIdle()
        // the track on the device is found, the copy on the NAS is counted
        scrollTo("Ağda 1 dosya daha")
        compose.onNodeWithText("Ağda 1 dosya daha").assertExists()
        compose.onNode(hasText("Ağdakileri de göster") and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Ağda 1 dosya daha").assertDoesNotExist()
        assertTrue(shown("Fener (NAS)") >= 1)
    }

    /** S-1501: in English the syntax's examples are English, and the groups' titles English capitals. */
    @Test @Config(qualifiers = "en-w1280dp-h1200dp-mdpi-keysexposed-qwerty")
    fun inEnglishTheSyntaxAndTheTitlesAreEnglish() {
        page()
        compose.onNodeWithTag("search-syntax").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("\"night blue\"").assertExists()
        compose.onNodeWithText("-live").assertExists()
        query = "type:music kuzey"
        compose.waitForIdle()
        assertEquals(1, shown("TRACKS ·"))
    }

    @Test
    fun nothingFoundSaysSo() {
        page()
        query = "zzzz"
        compose.waitForIdle()
        compose.onNodeWithText("“zzzz” için sonuç yok").assertExists()
    }
}

/** Four tracks, one of them on a NAS; 1.0.7: their two artists and two albums; 1.6.0: two podcasts and two stations. */
object SearchSamples {
    val saved: SavedMedia by lazy {
        savedMedia(
            listOf(
                PodcastFeed(id = 7, feedUrl = "https://yayin.example/gece.xml", title = "Gece Yarısı Sohbetleri", author = "Defne Işık"),
                PodcastFeed(id = 8, feedUrl = "https://yayin.example/ada.xml", title = "Ada Vapuru", author = "Kuzey Ekibi"),
            ),
            listOf(RadioSamples.jazz, RadioSamples.news),
            Locale.forLanguageTag("tr"),
        )
    }
    val data: SearchData by lazy {
        SearchData(
            tracks = listOf(
                TrackItem("file:///Music/Ada Karan/Sabaha Kadar.flac", "Sabaha Kadar", "Ada Karan", "Gece Mavisi", 258_000),
                TrackItem("file:///Music/Ada Karan/Kuzeyden Esen.flac", "Kuzeyden Esen", "Ada Karan", "Gece Mavisi", 231_000),
                TrackItem("file:///Music/Deniz Aral/Fener.flac", "Fener", "Deniz Aral", "Liman Işıkları", 302_000),
                TrackItem("smb://nas/Muzik/Deniz Aral/Fener (NAS).flac", "Fener (NAS)", "Deniz Aral", "Liman Işıkları", 302_000),
            ),
            groups = listOf(
                GroupItem("artist:ada karan", MusicView.Artists, "ada karan", "Ada Karan", albums = 1, tracks = 2),
                GroupItem("artist:deniz aral", MusicView.Artists, "deniz aral", "Deniz Aral", albums = 1, tracks = 2),
                GroupItem("album:ada karan/gece mavisi", MusicView.Albums, "album:ada karan\u0000gece mavisi", "Gece Mavisi", artist = "Ada Karan", tracks = 2),
                GroupItem("album:deniz aral/liman isiklari", MusicView.Albums, "album:deniz aral\u0000liman ışıkları", "Liman Işıkları", artist = "Deniz Aral", tracks = 2),
            ),
        )
    }
}
