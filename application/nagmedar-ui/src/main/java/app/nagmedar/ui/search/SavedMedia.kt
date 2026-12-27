package app.nagmedar.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.ui.platform.LocalContext
import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.library.ScreenMemory
import app.nagmedar.ui.library.currentLocale
import app.nagmedar.ui.library.rememberRead
import app.nagmedar.ui.podcast.PodcastCenter
import app.nagmedar.ui.radio.RadioCenter
import app.nagmedar.ui.radio.RadioLabels
import app.nagmedar.ui.radio.Station
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.util.Locale

/** 1.6.0: a followed podcast as the search page finds it, by its title and who makes it; it opens the show's page. */
@Immutable
data class ShowItem(val id: Long, val title: String, val author: String = "", val coverUrl: String? = null)

/** 1.6.0: a favourite station as the search page finds it, by its name, its country and its tags; [line] is what is under the name. */
@Immutable
data class StationItem(val station: Station, val line: String = "")

/**
 * 1.6.0 (Y14): what the search page looks in besides the music: the podcasts followed and the favourite stations, both
 * kept on the device; the directories on the network are asked by the Podcastler and Radyo pages alone. Beside
 * [SearchData], not in it: the command palette, which shares that, stays the music's. Equal to another that holds the
 * same, as [SearchData] is.
 */
@Immutable
class SavedMedia(private val shows: List<ShowItem>, private val stations: List<StationItem>) {
    internal val showIndex = shows.map { Searchable(it, SearchKind.Podcast, it.title, it.author) }
    internal val stationIndex = stations.map { item ->
        Searchable(item, SearchKind.Radio, item.station.name, (listOf(item.line) + item.station.tags).joinToString(" "))
    }

    override fun equals(other: Any?): Boolean = other === this || other is SavedMedia && other.shows == shows && other.stations == stations

    override fun hashCode(): Int = 31 * shows.hashCode() + stations.hashCode()

    companion object {
        val None = SavedMedia(emptyList(), emptyList())
    }
}

internal fun savedMedia(shows: List<PodcastFeed>, stations: List<Station>, locale: Locale) = SavedMedia(
    shows.map { ShowItem(it.id, it.title, it.author.orEmpty(), it.imageUrl) },
    // the line it has on the Radyo page
    stations.map { station -> StationItem(station, RadioLabels.line(station, locale)) },
)

/**
 * The podcasts followed and the favourite stations, following every change; what cannot be read is left out. [memory]
 * keeps them for the page's next opening, as it keeps the library ([rememberSearchData]); null until they are read.
 */
@Composable
internal fun rememberSavedMedia(memory: ScreenMemory?): State<SavedMedia?> {
    val app = LocalContext.current.applicationContext
    val locale = currentLocale()
    return rememberRead<SavedMedia>(memory, "search-saved", app, locale) {
        savedMediaFlow(
            { PodcastCenter.repository(app).subscriptions().map { all -> all.map { it.feed } } },
            { RadioCenter.library(app).favourites() },
            locale,
        ).collect { value = it }
    }
}

/**
 * [shows] and [stations] as the search looks at them; one that cannot be read lists nothing and leaves the other. Only
 * what changed comes: the podcasts are read again each time an episode's place is kept, every few seconds while one plays.
 */
internal fun savedMediaFlow(shows: () -> Flow<List<PodcastFeed>>, stations: () -> Flow<List<Station>>, locale: Locale): Flow<SavedMedia> {
    fun <T> kept(source: () -> Flow<List<T>>): Flow<List<T>> = runCatching(source).getOrDefault(flowOf(emptyList())).catch { emit(emptyList()) }
    return combine(kept(shows), kept(stations)) { s, r -> savedMedia(s, r, locale) }.distinctUntilChanged().flowOn(Dispatchers.Default)
}
