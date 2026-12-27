package app.nagmedar.ui.music

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.6.0: what an artist's page holds: the artist's albums, the others' the artist is on, the tracks in their orders. */
class ArtistPageTest {

    private val tr = Locale.forLanguageTag("tr")
    private val library = ArtistSamples.library
    private val page = library.artistPage(ArtistSamples.ada)!!

    private fun track(id: Long, title: String, artist: String?, album: String?, year: Int? = null, number: Int = 1, albumArtist: String? = null) =
        Track(id, "file:///m/$id.flac", title, artist, albumArtist, album, null, year, number, 1, 200_000, "/m")

    @Test
    fun theOwnAlbumsNewestFirstTheUndatedLast() {
        assertEquals(listOf("Tuz ve Kül", "Gece Mavisi", "Liman Işıkları", "İlk Kayıtlar"), page.albums.map { it.title })
        assertEquals(listOf("İlk Kayıtlar", "Liman Işıkları", "Gece Mavisi", "Tuz ve Kül"), page.ownAlbums(oldest = true).map { it.title })
        val some = MusicLibrary(
            listOf(
                track(1, "a", "Ada", "Tarihsiz"), track(2, "b", "Ada", "Eski", 1990), track(3, "c", "Ada", "Yeni", 2020),
                track(4, "d", "Ada", "Ağaç", 2020), track(5, "e", "Ada", null, 2021),
            ),
            tr,
        ).artistPage("ada")!!
        // of one year by name; the undated last either way; the track without an album in none
        assertEquals(listOf("Ağaç", "Yeni", "Eski", "Tarihsiz"), some.albums.map { it.title })
        assertEquals(listOf("Eski", "Ağaç", "Yeni", "Tarihsiz"), some.ownAlbums(oldest = true).map { it.title })
        assertEquals(listOf("d", "c", "b", "a", "e"), some.tracks(ArtistOrder.Album, false, null, tr, emptyMap()).map { it.title })
        assertEquals(null, some.sections().last().album)
        assertEquals(4, some.artist.namedAlbums)
    }

    /** A guest named in the track's artist, another artist's track on a compilation; whole albums, under their own names. */
    @Test
    fun theAlbumsOfOthersTheArtistIsOn() {
        assertEquals(listOf("Uzak Sinyal" to "Kuzey Ekibi", "Boğaz'da Bir Akşam" to "Çeşitli Sanatçılar"), page.appearsOn.map { it.title to it.artist })
        assertEquals(listOf(2, 2), page.appearsOn.map { it.tracks.size })
        // their tracks are not among the artist's own, nor their albums on the page of who has none of others
        assertEquals(38, page.artist.tracks.size)
        assertTrue(library.artistPage(MusicLibrary.artistKey("Cemre Kaya"))!!.appearsOn.isEmpty())
        // the name in the album's own artist ("A & B") counts too
        val joined = MusicLibrary(
            listOf(track(1, "a", "Barış", "Tek", 1975), track(2, "b", "Barış ve Kurtalan", "Birlikte", 1985), track(3, "c", "Barışcan", "Başka", 2000)), tr,
        )
        assertEquals(listOf("Birlikte"), joined.artistPage("barış")!!.appearsOn.map { it.title })
    }

    @Test
    fun theNamesANameStandsFor() {
        assertEquals(listOf("Kuzey Ekibi feat. Ada Karan", "Kuzey Ekibi", "Ada Karan"), performers("Kuzey Ekibi feat. Ada Karan"))
        assertEquals(listOf("A (ft. B & C)", "A", "B & C", "B", "C"), performers("A (ft. B & C)"))
        assertEquals(listOf("Ada; Deniz", "Ada", "Deniz"), performers("Ada; Deniz"))
        assertEquals(listOf("Ada ve Deniz", "Ada", "Deniz"), performers("Ada ve Deniz"))
        // no name is cut inside its words
        assertEquals(listOf("Steve Ekşi"), performers("Steve Ekşi"))
        assertEquals(listOf("Oğuz Fethiye"), performers("Oğuz Fethiye"))
        assertEquals(listOf("Lefter"), performers(" Lefter "))
    }

    @Test
    fun theTracksInTheirThreeOrders() {
        fun titles(order: ArtistOrder, sort: MusicSort? = null) = page.tracks(order, false, sort, tr, ArtistSamples.stats).map { it.title }
        val byAlbum = titles(ArtistOrder.Album)
        assertEquals(38, byAlbum.size)
        assertEquals(listOf("Tuz ve Kül", "Fener"), byAlbum.take(2))
        assertEquals("Sabaha Kadar", byAlbum[10])
        assertEquals("Işık", byAlbum.last())
        assertEquals(listOf(10, 11, 9, 8), page.sections().map { it.tracks.size })
        // the most played first, the unplayed after them as their albums are
        assertEquals(listOf("Sabaha Kadar (Canlı, Kadıköy Sahnesi 2019)", "Gece Mavisi", "Tuz ve Kül", "Fener", "Liman Işıkları"), titles(ArtistOrder.Plays).take(5))
        assertEquals("Işık", titles(ArtistOrder.Plays).last())
        // by name, as Turkish reads: "Avlu", "Ayaz", "Buğu", "Çapa"
        assertEquals(listOf("Avlu", "Ayaz", "Buğu", "Çapa"), titles(ArtistOrder.Name).take(4))
        // a table's column over any of them: the last number first, "Şafak", the 11th of its album
        assertEquals("Şafak", titles(ArtistOrder.Name, MusicSort(MusicColumn.Number, false)).first())
    }

    /** On a compilation alone: no group of the Artists view, and a page all the same ("Sanatçıya git"). */
    @Test
    fun anArtistOnOthersAlbumsAloneHasAPage() {
        val deniz = MusicLibrary.artistKey("Deniz Su")
        assertTrue(library.groups(MusicView.Artists).none { it.key == deniz })
        val guest = library.artistPage(deniz)!!
        assertEquals("Deniz Su", guest.artist.title)
        assertEquals(listOf("Vapur Saati"), guest.artist.tracks.map { it.title })
        assertTrue(guest.albums.isEmpty())
        assertEquals(listOf("Boğaz'da Bir Akşam"), guest.appearsOn.map { it.title })
        assertEquals(listOf("Boğaz'da Bir Akşam"), guest.sections().map { it.album?.title })
        assertNull(library.artistPage("yok böyle biri"))
        // nor one the filter leaves nothing of
        assertNull(library.artistPage(deniz, TechFilter(depths = setOf(Depth.Dsd))))
        assertNotNull(library.artistPage(deniz, TechFilter(depths = setOf(Depth.Bits24))))
    }

    @Test
    fun theTracksWithoutAnArtistAreAPageToo() {
        val some = MusicLibrary(listOf(track(1, "a", null, "Kayıt", 2001), track(2, "b", null, null), track(3, "c", "Ada", "Kayıt", 2002)), tr)
        val nameless = some.artistPage("")!!
        assertNull(nameless.artist.title)
        assertEquals(listOf(2001), nameless.albums.map { it.year })
        assertEquals(listOf("a", "b"), nameless.tracks(ArtistOrder.Album, false, null, tr, emptyMap()).map { it.title })
    }

    /** "Albüme git" and "Sanatçıya git": where a track leads. */
    @Test
    fun whereATrackLeads() {
        fun of(title: String) = ArtistSamples.tracks.first { it.title == title }
        assertEquals(listOf(ArtistSamples.album("Gece Mavisi")), MusicLinks.albumOf(of("Kuyu"))!!.keys)
        assertTrue(MusicLinks.albumOf(of("Kuyu"))!!.within)
        assertEquals(listOf(ArtistSamples.ada), MusicLinks.artistOf(of("Kuyu"))!!.keys)
        // a guest on an artist's track: the album's artist
        assertEquals("kuzey ekibi", MusicLinks.artistOf(of("Parazit"))!!.keys.first())
        // another artist's track on a compilation: that artist, before the compilation's name
        assertEquals(listOf("ada karan", "çeşitli sanatçılar"), MusicLinks.artistOf(of("Rıhtımda"))!!.keys)
        assertEquals("deniz su", MusicLinks.artistOf(of("Vapur Saati"))!!.keys.first())
        assertNull(MusicLinks.albumOf(track(1, "a", "Ada", " ")))
        assertNull(MusicLinks.artistOf(track(1, "a", null, "Tek")))
    }

    @Test
    fun aLongDiscographyShowsItsFirstRows() {
        val twelve = (1..12).toList()
        assertEquals(6, firstOf(twelve, perRow = 2, rows = 3, all = false).size)
        assertEquals(12, firstOf(twelve, perRow = 2, rows = 3, all = true).size)
        // a row more is shown rather than asked for
        assertEquals(8, firstOf(twelve.take(8), perRow = 2, rows = 3, all = false).size)
    }

    @Test
    fun thePageIsMadeOnce() {
        assertTrue(library.artistPage(ArtistSamples.ada) === page)
    }

    /** The review: without album artists' tags a guest's name on a track must not make the artist's album another's. */
    @Test
    fun anAlbumIsTheArtistsOwnOrOneTheyAppearOnNeverBoth() {
        val some = MusicLibrary(
            listOf(
                track(1, "a", "Ada", "Gece", 2019, 1), track(2, "b", "Ada feat. Deniz", "Gece", 2019, 2), track(3, "c", "Ada & Cem", "gece ", 2019, 3),
                track(4, "d", "Ada", "Tek", 2020), track(5, "e", "Deniz feat. Ada", "Gece", 2018),
                // the two's own album, named as theirs: another one by the same name
                track(6, "f", "Ada & Cem", "Tek", 2010, albumArtist = "Ada & Cem"),
            ),
            tr,
        )
        val ada = some.artistPage("ada")!!
        assertEquals(listOf("Tek", "Gece"), ada.albums.map { it.title })
        assertEquals(listOf("a", "b", "c"), ada.albums.last().tracks.map { it.title })
        assertEquals(listOf("Ada & Cem", "Deniz feat. Ada"), ada.appearsOn.map { it.artist }.sortedBy { it })
        // each track once, under its album
        assertEquals(listOf("d", "a", "b", "c"), ada.tracks(ArtistOrder.Album, false, null, tr, emptyMap()).map { it.title })
        assertEquals(listOf(1, 3), ada.sections().map { it.tracks.size })
        // the track's "Albüme git" finds the album it is on
        assertEquals("Gece", ada.album(MusicLinks.albumOf(some.track("file:///m/2.flac")!!)!!.keys.first())?.title)
        // on Deniz's page Ada's album is one they appear on
        assertEquals(listOf("Gece"), some.artistPage("deniz")!!.appearsOn.map { it.title }.distinct())
    }

    /** Two albums of one title: only a loose track in the folder of the artist's own is on it, and "Sil…" takes no other. */
    @Test
    fun anotherAlbumOfTheSameTitleIsNotMerged() {
        fun live(id: Long, artist: String, folder: String, year: Int) = track(id, "t$id", artist, "Live", year, id.toInt()).copy(folder = folder)
        val some = MusicLibrary(
            listOf(
                live(1, "Ada", "/m/Ada/Live", 1995), live(2, "Ada feat. Deniz", "/m/Ada/Live", 1995), live(3, "Ada & Cem", "/m/Ada & Cem/Live", 2010),
                live(4, "Ada & Cem", "/m/Ada & Cem/Live", 2010),
            ),
            tr,
        )
        val ada = some.artistPage("ada")!!
        assertEquals(listOf("t1", "t2"), ada.albums.single().tracks.map { it.title })
        assertEquals(listOf("t1", "t2"), ada.artist.tracks.map { it.title })
        assertEquals("Ada & Cem", ada.appearsOn.single().artist)
        assertEquals(listOf("t3", "t4"), ada.appearsOn.single().tracks.map { it.title })
        // moved out of the folder under an open page: not hers any more
        val moved = MusicLibrary(some.tracks.map { if (it.id == 2L) it.copy(folder = "/m/Deniz") else it }, tr)
        assertEquals(listOf("t1"), moved.still(MusicView.Albums, ada.albums.single()).map { it.title })
        assertEquals(listOf("t1"), moved.artistPage("ada")!!.albums.single().tracks.map { it.title })
        // files whose folder is not known: apart
        assertEquals(1, MusicLibrary(some.tracks.map { it.copy(folder = "") }, tr).artistPage("ada")!!.albums.single().tracks.size)
    }

    @Test
    fun whoseANameIs() {
        assertEquals(listOf("Ada"), leads("Ada feat. Deniz"))
        assertEquals(listOf("Ada & Cem", "Ada"), leads("Ada & Cem (ft. Deniz)"))
        assertEquals(listOf("Ada & Cem"), leads("Ada & Cem", joined = false))
        assertEquals(listOf("Lefter"), leads(" Lefter "))
    }

    /** "Sanatçıya git" on a compilation's "A feat. B": A's page, not one named "A feat. B". */
    @Test
    fun aGuestsNameDoesNotMakeAnArtist() {
        val mixed = "Karışık"
        val some = MusicLibrary(
            listOf(
                track(1, "a", "Ada", "Gece"), track(2, "b", "Ada feat. Deniz", mixed, albumArtist = "Çeşitli"), track(3, "c", "Cem & Ada", mixed, albumArtist = "Çeşitli"),
                track(4, "d", "Ece & Efe", mixed, albumArtist = "Çeşitli"), track(5, "e", "Can feat. Ada", mixed, albumArtist = "Çeşitli"),
                track(6, "f", "Ada feat. Deniz", "Başka"),
            ),
            tr,
        )
        fun leads(id: Int) = some.find(MusicLinks.artistOf(some.track("file:///m/$id.flac")!!)!!)
        assertEquals("ada", leads(2))
        // of the two the one with music of their own; neither has any: the two's page
        assertEquals("ada", leads(3))
        assertEquals("ece & efe", leads(4))
        // the guest has music of their own, the track is Can's all the same
        assertEquals("can", leads(5))
        assertEquals("ada", leads(6))
        assertNull(some.find(MusicLink(MusicView.Artists, listOf("yok"))))
    }
}
