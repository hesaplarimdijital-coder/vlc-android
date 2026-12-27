package app.nagmedar.ui.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** S-803: the library's ways through the tracks, and its depth and rate filter. */
class MusicLibraryTest {

    private val turkish = Locale.forLanguageTag("tr")

    private fun track(
        id: Long,
        title: String,
        artist: String? = null,
        album: String? = null,
        albumArtist: String? = null,
        genre: String? = null,
        year: Int? = null,
        disc: Int = 1,
        number: Int = 0,
        folder: String = "/Music",
        tech: TrackTech? = null,
    ) = Track(id, "file://$folder/$id.flac", title, artist, albumArtist, album, genre, year, number, disc, 200_000, folder, tech = tech)

    private val flac24 = TrackTech("flac", "flac", 96_000, 24, 2, false, composer = "Buhûrîzâde Mustafa Itrî")
    private val flac16 = TrackTech("flac", "flac", 44_100, 16, 2, false)
    private val mp3 = TrackTech("mp3", "mp3", 44_100, 0, 2, true, bitrate = 320_000)
    private val dsd = TrackTech("dsd_lsbf_planar", "dsf", 352_800, 0, 2, true, dsdRate = 2_822_400)

    private val tracks = listOf(
        track(1, "Neva Kâr", "Kadri Erdem", "Itrî", genre = "Klasik", year = 1999, number = 2, tech = flac24),
        track(2, "Segâh Tekbîr", "Kadri Erdem", "Itrî", genre = "klasik", year = 1999, number = 1, tech = flac24),
        track(3, "Gece", "Cemre Kaya", "Gece Yolcusu", genre = "Rock", year = 1977, tech = mp3),
        track(4, "Yağmur", "Cemre Kaya", "Gece Yolcusu", genre = "Rock", year = 1977, tech = flac16),
        track(5, "Uzak", "Çağla Akın", "Tek", genre = "Pop", year = 1988, tech = dsd),
        track(6, "Duet", "Deniz Su", "Konuk", albumArtist = "Çeşitli Sanatçılar", genre = "Pop", year = 2004, folder = "/Music/Konuk"),
        track(7, "İsimsiz", folder = "/Download"),
    )

    private val library = MusicLibrary(tracks, turkish)

    @Test
    fun theRecentViewListsTheHistoryItIsGivenInItsOrder() {
        // 1.0: the history is not the library's; a new one is given, the library stays the same
        val recent = listOf(tracks[3].uri, "file:///gone.flac", tracks[0].uri)
        val group = library.recentGroups(recent).single()
        assertEquals(MusicLibrary.RECENT_KEY, group.key)
        assertEquals(listOf("Yağmur", "Neva Kâr"), group.tracks.map { it.title })
        // the filter applies to it as to the other views: the lossy and the 16-bit go
        assertEquals(listOf("Neva Kâr"), library.recentGroups(recent, TechFilter(depths = setOf(Depth.Bits24))).single().tracks.map { it.title })
        assertEquals(emptyList<Track>(), library.recentGroups(emptyList()).single().tracks)
    }

    @Test
    fun artistsInTurkishOrderUnknownLast() {
        val artists = library.groups(MusicView.Artists)
        // the album artist files the duet; "Ç" after "C", before "D"; the untagged track last
        assertEquals(listOf("Cemre Kaya", "Çağla Akın", "Çeşitli Sanatçılar", "Kadri Erdem", null), artists.map { it.title })
        assertEquals(listOf(4L, 3L), artists[0].tracks.map { it.id }.sortedDescending())
    }

    @Test
    fun albumsByArtistThenYearTracksInAlbumOrder() {
        val albums = library.groups(MusicView.Albums)
        assertEquals("Gece Yolcusu", albums.first().title)
        val itri = albums.single { it.title == "Itrî" }
        assertEquals("Kadri Erdem", itri.artist)
        assertEquals(1999, itri.year)
        // track 1 before track 2
        assertEquals(listOf("Segâh Tekbîr", "Neva Kâr"), itri.tracks.map { it.title })
        assertNull(albums.last().title)
    }

    @Test
    fun genresFoldCaseYearsNewestFirst() {
        val genres = library.groups(MusicView.Genres)
        assertEquals(listOf("Klasik", "Pop", "Rock", null), genres.map { it.title })
        assertEquals(2, genres.first().tracks.size)
        assertEquals(listOf("2004", "1999", "1988", "1977", null), library.groups(MusicView.Years).map { it.title })
    }

    @Test
    fun composersFromTheProbeAndFolders() {
        val composers = library.groups(MusicView.Composers)
        assertEquals(listOf("Buhûrîzâde Mustafa Itrî", null), composers.map { it.title })
        assertEquals(2, composers.first().tracks.size)
        assertEquals(listOf("/Download", "/Music", "/Music/Konuk"), library.groups(MusicView.Folders).map { it.title })
    }

    @Test
    fun theDepthAndRateFilter() {
        assertEquals(Depth.Bits24, flac24.depth)
        assertEquals(RateBand.R96, flac24.rateBand)
        assertEquals(Depth.Lossy, mp3.depth)
        assertFalse(mp3.lossless)
        assertEquals(Depth.Dsd, dsd.depth)
        assertTrue(dsd.lossless)
        assertNull(dsd.rateBand)
        val hiRes = TechFilter(depths = setOf(Depth.Bits24, Depth.Dsd))
        assertEquals(setOf(1L, 2L, 5L), library.groups(MusicView.Tracks, hiRes).single().tracks.map { it.id }.toSet())
        val cd = TechFilter(depths = setOf(Depth.Bits16), rates = setOf(RateBand.R44))
        assertEquals(listOf(4L), library.groups(MusicView.Tracks, cd).single().tracks.map { it.id })
        // tracks the probe has not read pass only without a filter
        assertEquals(7, library.groups(MusicView.Tracks).single().tracks.size)
        assertEquals(listOf("Klasik"), library.groups(MusicView.Genres, TechFilter(rates = setOf(RateBand.R96))).map { it.title })
    }

    @Test
    fun releaseYearsFromTheMedialibrary() {
        // "date=2026" as the medialibrary keeps it: 1 January 2026, 00:00 UTC in seconds
        assertEquals(2026, releaseYearOf(1_767_225_600))
        assertEquals(1999, releaseYearOf(1999))
        assertEquals(9999, releaseYearOf(9999))
        assertNull(releaseYearOf(0))
        assertNull(releaseYearOf(-1))
    }

    // ------------------------------------------------------------ 1.6.0: a group of an older library, in a new one

    private fun MusicLibrary.uris(view: MusicView, key: String): List<String> = groups(view).firstOrNull { it.key == key }?.tracks.orEmpty().map { it.uri }

    /**
     * What an open group shows and deletes while the new library's groups are made: never a track the new library does not
     * have in it. Every group of every way in, over libraries changed at random (deleted, retagged, added).
     */
    @Test
    fun nothingThatLeftAGroupIsStillInIt() {
        val random = java.util.Random(16)
        val artists = listOf("Ada", "Ada feat. Deniz", "Deniz", "Ada & Cem", "Cem", null)
        val albums = listOf("Gece", "Tek", "gece", null)
        fun one(id: Long) = track(
            id, "t$id", artists[random.nextInt(artists.size)], albums[random.nextInt(albums.size)], albumArtist = artists[random.nextInt(artists.size)].takeIf { random.nextInt(3) == 0 },
            folder = listOf("/a", "/b")[random.nextInt(2)], genre = listOf("Pop", "Rock", null)[random.nextInt(3)], year = listOf(1999, 2004, null)[random.nextInt(3)], tech = listOf(flac24, mp3, null)[random.nextInt(3)],
        )
        var left = 0
        repeat(60) {
            val before = MusicLibrary((1L..24L).map(::one), turkish)
            fun changed() = MusicLibrary(before.tracks.mapNotNull { t -> when (random.nextInt(4)) { 0 -> null; 1 -> one(t.id); else -> t } } + (30L..33L).map(::one), turkish)
            MusicView.entries.filter { it.grouped }.forEach { view ->
                before.groups(view).forEach { group ->
                    val after = changed()
                    val still = after.still(view, group).map { it.uri }
                    val now = after.now(view, group)
                    assertTrue(after.uris(view, group.key).containsAll(still))
                    assertEquals(after.uris(view, group.key).isEmpty(), now == null)
                    // nor one more lost: those in both are kept
                    assertEquals(group.tracks.map { it.uri }.filter { it in after.uris(view, group.key) }, still)
                    left += group.tracks.size - still.size
                }
            }
            listOf("ada", "deniz", "cem", "ada & cem", "").forEach { artist ->
                val page = before.artistPage(artist) ?: return@forEach
                val after = changed()
                val cut = after.still(page) ?: return@forEach
                // (named on a track without an album alone: no page, the cut one goes when that is known)
                val exact = after.artistPage(artist) ?: return@forEach
                val its = exact.artist.tracks.map { it.uri }.toSet()
                if (exact.artist.by == cut.artist.by) assertTrue("$artist", its.containsAll(cut.artist.tracks.map { it.uri }))
                cut.albums.forEach { album ->
                    val same = exact.albums.firstOrNull { it.key == album.key }
                    assertTrue(same != null && same.tracks.map { it.uri }.containsAll(album.tracks.map { it.uri }))
                }
            }
        }
        assertTrue(left > 100)
    }

    /** A tap plays the row tapped though tracks before it are gone. */
    @Test
    fun theTrackTappedPlaysWhateverIsGoneBeforeIt() {
        fun there(gone: Set<Long>) = { t: Track -> t.title.takeIf { t.id !in gone } }
        assertEquals(listOf("Neva Kâr", "Yağmur", "Uzak") to 1, playable(tracks.take(5), 3, there(setOf(2L, 3L))))
        assertEquals("Uzak", playable(tracks.take(5), 3, there(setOf(4L))).let { (list, at) -> list[at] })
        assertEquals(1, playable(tracks.take(3), 2, there(setOf(3L))).second)
        assertEquals(emptyList<String>() to 0, playable(tracks.take(1), 0, there(setOf(1L))))
    }

    @Test
    fun anOldOrderOfNewTracks() {
        val old = listOf(tracks[2], tracks[0], tracks[1])
        val now = listOf(tracks[0].copy(title = "Yeni"), tracks[2], tracks[4])
        assertEquals(listOf("Gece", "Yeni", "Uzak"), old.orderOf(now).map { it.title })
    }

    /** An artist's page while the library is made ready: the artist's own albums at once, the whole page after; the small library's at once. */
    @Test
    fun aLargeLibrarysArtistIsNotMadeInTheTap() {
        val large = MusicLibrary(
            (1L..2_400L).map { i -> track(i, "t$i", "Sanatçı ${i / 12}", "Albüm ${i / 6}", number = (i % 6).toInt()) } + track(9_999, "konuk", "Başka feat. Sanatçı 7", "Konuk", albumArtist = "Başka"),
            turkish,
        )
        large.groups(MusicView.Artists)
        assertFalse(large.artistsReady())
        val key = MusicLibrary.artistKey("Sanatçı 7")
        val own = large.ownPage(key)!!
        assertEquals(12, own.artist.tracks.size)
        // nothing of the library was grouped for it
        assertNull(large.madeGroups(MusicView.Albums))
        large.prepareArtists()
        assertTrue(large.artistsReady())
        val whole = large.artistPage(key)!!
        assertEquals(whole.albums.map { a -> a.key to a.tracks.map { it.uri } }, own.albums.map { a -> a.key to a.tracks.map { it.uri } })
        assertEquals(listOf("Konuk"), whole.appearsOn.map { it.title })
        assertTrue(library.artistsReady())
    }
}
