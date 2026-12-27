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
 * another name with a track the artist is named on ([performers]), as whole albums, in the same order. An album is in one
 * of the two: a track by "Ada feat. Deniz" or "Ada & Deniz" without an album artist's tag, on an album by the name of one of
 * Ada's own and in its folder, is on hers and among her tracks ([leads]). Tracks without an album's name are in neither, only among the tracks.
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
        val shown = ownAlbums(oldest) + appearsOn
        val places = HashMap<String, String>()
        shown.forEach { album -> album.tracks.forEach { places.putIfAbsent(it.uri, album.key) } }
        val byAlbum = artist.tracks.groupBy { places[it.uri] }
        val under = shown.mapNotNull { album -> byAlbum[album.key]?.let { ArtistSection(album, it) } }
        val loose = byAlbum[null] ?: return under
        return under + ArtistSection(null, loose)
    }

    /** The page's album with the key [key], or the artist's own that has the tracks filed under it; null for one not on the page. */
    fun album(key: String): MusicGroup? =
        (albums + appearsOn).firstOrNull { it.key == key } ?: albums.firstOrNull { key in MusicLibrary.albumKeys(it) }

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

/**
 * 1.6.0: whose [name] is, its guests left out: "Ada feat. Deniz" is Ada's; with [joined] the first of several names too, "Ada &
 * Deniz" the two's and Ada's. (Of an album artist that is written, "Ada & Deniz" is the two's alone.)
 */
internal fun leads(name: String, joined: Boolean = true): List<String> {
    val main = FEATURED.split(name).firstNotNullOfOrNull { part -> part.trim().trimEnd(')', ']').trim().takeIf { it.isNotEmpty() } } ?: name.trim()
    val first = if (joined) JOINED.split(main).firstNotNullOfOrNull { it.trim().takeIf { one -> one.isNotEmpty() } } else null
    return listOfNotNull(main, first).distinct()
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
 * [artist]'s page of [library] under [filter], null when it has none: made at once when nothing of the artist is on screen
 * yet and it is ready ([MusicLibrary.artistsReady]; until then the artist's own albums, [MusicLibrary.ownPage]), off the main thread when only the library changed (as the groups are); meanwhile the page on screen is cut to what
 * [library] still has of it ([MusicLibrary.still]): no track that has left it is shown, played or deleted from it.
 */
@Composable
internal fun rememberArtistPage(library: MusicLibrary, artist: String?, filter: TechFilter): ArtistPage? {
    val held = remember { HeldArtist() }
    if (artist == null) return null
    library.madeArtistPage(artist, filter)?.let { return held.keep(artist, filter, it) }
    val last = held.page.takeIf { held.artist == artist && held.filter == filter }
    val now = (if (last == null) null else remember(library, last) { library.still(last, filter) })
        ?: if (library.artistsReady(filter)) null else remember(library, artist, filter) { library.ownPage(artist, filter) }
    if (now == null) return library.artistPage(artist, filter)?.let { held.keep(artist, filter, it) }
    val made by produceState<MadePage?>(null, library, artist, filter) {
        value = MadePage(library, artist, filter, withContext(Dispatchers.Default) { library.artistPage(artist, filter) })
    }
    val page = made?.takeIf { it.library === library && it.artist == artist && it.filter == filter } ?: return now
    return page.page?.let { held.keep(artist, filter, it) }
}

/** What was made off the main thread, and what of: the state it is in outlives its keys. */
private class MadePage(val library: MusicLibrary, val artist: String, val filter: TechFilter, val page: ArtistPage?)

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
