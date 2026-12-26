package app.nagmedar.ui.music

import app.nagmedar.ui.stats.TrackStats
import java.util.Locale

/**
 * 1.6.0: the design's artist (Main, PhoneArtist): Ada Karan with four albums and 38 tracks, on two albums of others (a
 * guest on "Uzak Sinyal", one of many on "Boğaz'da Bir Akşam"), among a few other artists.
 */
object ArtistSamples {

    private var ids = 1000L

    private fun track(title: String, artist: String, album: String?, year: Int?, number: Int, seconds: Int, albumArtist: String? = null, disc: Int = 1): Track {
        val id = ++ids
        return Track(
            id, "file:///storage/emulated/0/Music/${albumArtist ?: artist}/${album ?: "Albümsüz"}/$disc-$number.flac", title, artist, albumArtist, album, "Pop", year,
            number, disc, seconds * 1000L, "/storage/emulated/0/Music/${albumArtist ?: artist}/${album ?: "Albümsüz"}", 1_760_000_000L - id * 86_400,
            TrackTech("flac", "flac", 96_000, 24, 2, false, bitrate = 2_620_000),
        )
    }

    private fun album(artist: String, name: String, year: Int?, vararg titles: String): List<Track> =
        titles.mapIndexed { i, title -> track(title, artist, name, year, i + 1, 200 + (title.length * 37 + i * 11) % 130) }

    val tracks: List<Track> =
        album("Ada Karan", "Tuz ve Kül", 2023, "Tuz ve Kül", "Fener", "Sabaha Kadar (Canlı, Kadıköy Sahnesi 2019)", "Rüzgâra Karşı", "Eski Rıhtım",
            "Gece Vardiyası", "Kıyıya Vuranlar", "Yarım Kalan Mektup", "Poyraz", "Son Işık") +
            album("Ada Karan", "Gece Mavisi", 2019, "Sabaha Kadar", "Gece Mavisi", "Kuyu", "Yakamoz", "Uykusuz", "İki Kıyı", "Buğu", "Köprüden Önce", "Sis", "Ayaz", "Şafak") +
            album("Ada Karan", "Liman Işıkları", 2016, "Liman Işıkları", "Demir", "Halat", "Martı", "Lodos", "Çapa", "Mendirek", "Seyir", "Dönüş") +
            album("Ada Karan", "İlk Kayıtlar", 2012, "Oda", "Pencere", "Kaset", "Merdiven", "Avlu", "Zil", "Kapı", "Işık") +
            listOf(
                track("Uzak Sinyal", "Kuzey Ekibi", "Uzak Sinyal", 2021, 1, 241),
                track("Parazit", "Kuzey Ekibi feat. Ada Karan", "Uzak Sinyal", 2021, 2, 268, albumArtist = "Kuzey Ekibi"),
                track("Rıhtımda", "Ada Karan", "Boğaz'da Bir Akşam", 2018, 3, 305, albumArtist = "Çeşitli Sanatçılar"),
                track("Vapur Saati", "Deniz Su", "Boğaz'da Bir Akşam", 2018, 4, 222, albumArtist = "Çeşitli Sanatçılar"),
                track("Yağmur", "Cemre Kaya", "Gece Yolcusu", 2016, 1, 231),
                track("Neva Kâr", "Kadri Erdem", "Itrî'nin İzinde", 1999, 1, 498),
            )

    val library: MusicLibrary get() = MusicLibrary(tracks, Locale.forLanguageTag("tr"))

    val ada: String = MusicLibrary.artistKey("Ada Karan")

    fun album(title: String): String = tracks.first { it.album == title }.let { MusicLibrary.albumKey(it.filedArtist, it.album) }

    fun uri(title: String): String = tracks.first { it.title == title }.uri

    private val counts = mapOf(
        "Sabaha Kadar (Canlı, Kadıköy Sahnesi 2019)" to 34, "Tuz ve Kül" to 21, "Fener" to 17, "Eski Rıhtım" to 12, "Rüzgâra Karşı" to 9,
        "Gece Mavisi" to 28, "Liman Işıkları" to 15, "Oda" to 3,
    )

    val stats: Map<String, TrackStats> = tracks.mapNotNull { track ->
        counts[track.title]?.let { track.uri to TrackStats(rating = 0, plays = it, skips = 0, firstPlayedAt = 1_750_000_000_000L, lastPlayedAt = 1_760_000_000_000L) }
    }.toMap()
}
