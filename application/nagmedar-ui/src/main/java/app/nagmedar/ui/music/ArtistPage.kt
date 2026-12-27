package app.nagmedar.ui.music

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import app.nagmedar.ui.R
import app.nagmedar.ui.stats.TrackStats
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// 1.6.0 (the owner, 27 Dec: "sanatçıya tıkladığımda tek bir liste var, ben sanatçıların albümlerini de görmeliyim"): what
// an artist's page shows: the artist's albums, the others' albums the artist appears on, the tracks in one of three orders.

/** 1.6.0: what an artist's "Parçalar" are in order by; the last one chosen is kept for every artist. */
enum class ArtistOrder(@StringRes val label: Int) {
    /** Under their albums' headings, the albums as the page has them. */
    Album(R.string.nag_sort_album),

    /** The most played first. */
    Plays(R.string.nag_sort_plays),
    Name(R.string.nag_sort_name),
}

/** 1.6.0: an artist's tracks of one album, under its heading; [album] null for those without one. */
@Immutable
class ArtistSection(val album: MusicGroup?, val tracks: List<Track>)

/**
 * 1.6.0: an artist's page ([artist], as the Artists view groups it: everything filed under the name). [albums]: the
 * artist's own, those filed under the artist, newest first and the undated last. [appearsOn]: the albums filed under
 * another name with a track the artist is named on ([performers]), as whole albums, in the same order. Tracks without an
 * album's name are in neither, only among the tracks.
 */
@Immutable
class ArtistPage(val artist: MusicGroup, val albums: List<MusicGroup>, val appearsOn: List<MusicGroup>) {

    /** The artist's own albums as the page shows them, [oldest] first when asked; the undated last either way. */
    fun ownAlbums(oldest: Boolean): List<MusicGroup> {
        if (!oldest) return albums
        val (dated, undated) = albums.partition { it.year != null }
        // by year alone: albums of one year keep the order of their names
        return dated.sortedBy { it.year } + undated
    }

    /** The tracks under their albums, the albums as the page has them; those without an album last. */
    fun sections(oldest: Boolean = false): List<ArtistSection> {
        val byAlbum = artist.tracks.filterNot { it.album.isNullOrBlank() }.groupBy { MusicLibrary.albumKey(it.filedArtist, it.album) }
        val under = (ownAlbums(oldest) + appearsOn).mapNotNull { album -> byAlbum[album.key]?.let { ArtistSection(album, it) } }
        val loose = artist.tracks.filter { it.album.isNullOrBlank() }
        return if (loose.isEmpty()) under else under + ArtistSection(null, loose)
    }

    /** The tracks as [sections] lists them, in [order], or by the table's column asked for ([sort]): what Oynat plays. */
    fun tracks(order: ArtistOrder, oldest: Boolean, sort: MusicSort?, locale: Locale, stats: Map<String, TrackStats>): List<Track> {
        val byAlbum = sections(oldest).flatMap { it.tracks }
        val by = sort ?: when (order) {
            ArtistOrder.Album -> null
            ArtistOrder.Plays -> MusicSort(MusicColumn.Plays, false)
            ArtistOrder.Name -> MusicSort(MusicColumn.Title, true)
        }
        return sortTracks(byAlbum, by, locale, stats)
    }
}

/** "feat.", "ft.", "featuring", in brackets or not. */
private val FEATURED = Regex("""\s*[(\[]?\s*\b(?:feat|ft|featuring)\b\.?\s+""", RegexOption.IGNORE_CASE)

/** What stands between the names of several artists: "A & B", "A, B", "A; B", "A / B", "A ve B", "A and B", "A x B". */
private val JOINED = Regex("""\s*[;,&/]\s*|\s+(?:ve|and|x)\s+""", RegexOption.IGNORE_CASE)

/**
 * 1.6.0: who a name in the tags stands for: the name itself first, then each of the artists it joins ("Kuzey Ekibi feat.
 * Ada Karan": that, "Kuzey Ekibi", "Ada Karan"). A band's name with a comma or an "&" is cut too: it matters only where
 * the library has an artist by the very name of a piece.
 */
internal fun performers(name: String): List<String> {
    val out = LinkedHashSet<String>()
    out += name.trim()
    FEATURED.split(name).forEach { part ->
        val bare = part.trim().trimEnd(')', ']').trim()
        if (bare.isEmpty()) return@forEach
        out += bare
        JOINED.split(bare).forEach { one -> one.trim().takeIf { it.isNotEmpty() }?.let { out += it } }
    }
    return out.toList()
}

/** An artist page's order of its tracks, as a key among the library's orders ([MusicLibrary.ordered]). */
internal class ArtistOrderKey(
    val artist: String,
    val filter: TechFilter,
    val order: ArtistOrder,
    val oldest: Boolean,
    val sort: MusicSort?,
    val locale: Locale,
    /** The statistics only where the order goes by them: a play does not sort the names again. */
    val stats: Map<String, TrackStats>,
) {
    override fun equals(other: Any?): Boolean =
        other is ArtistOrderKey && other.artist == artist && other.filter == filter && other.order == order && other.oldest == oldest &&
            other.sort == sort && other.locale == locale && other.stats === stats

    override fun hashCode(): Int =
        ((((artist.hashCode() * 31 + filter.hashCode()) * 31 + order.hashCode()) * 31 + oldest.hashCode()) * 31 + sort.hashCode()) * 31 +
            System.identityHashCode(stats)
}

/**
 * [artist]'s page of [library] under [filter]: made at once when nothing of the artist is on screen yet, off the main
 * thread when only the library changed (as the groups are).
 */
@Composable
internal fun rememberArtistPage(library: MusicLibrary, artist: String?, filter: TechFilter): ArtistPage? {
    val held = remember { HeldArtist() }
    if (artist == null) return null
    library.madeArtistPage(artist, filter)?.let { return held.keep(artist, filter, it) }
    val last = held.page
    if (last == null || held.artist != artist || held.filter != filter) return library.artistPage(artist, filter)?.let { held.keep(artist, filter, it) }
    val made by produceState<ArtistPage?>(null, library, artist, filter) {
        value = withContext(Dispatchers.Default) { library.artistPage(artist, filter) }
    }
    return made?.takeIf { it.artist.key == artist }?.let { held.keep(artist, filter, it) } ?: last
}

/** The page on screen and what it is of; plain, so keeping it never recomposes anything. */
private class HeldArtist {
    var artist: String? = null
    var filter: TechFilter? = null
    var page: ArtistPage? = null

    fun keep(artist: String, filter: TechFilter, page: ArtistPage): ArtistPage {
        this.artist = artist
        this.filter = filter
        this.page = page
        return page
    }
}
