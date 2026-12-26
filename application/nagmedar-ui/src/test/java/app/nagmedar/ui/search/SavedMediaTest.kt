package app.nagmedar.ui.search

import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.radio.RadioSamples
import app.nagmedar.ui.radio.Station
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** 1.6.0 (Y14): the podcasts followed and the favourite stations as the search page reads and finds them. */
class SavedMediaTest {

    private val turkish = Locale.forLanguageTag("tr")
    private val show = PodcastFeed(id = 3, feedUrl = "https://yayin.example/a.xml", title = "Işık Hızında", author = "Defne Kaya")

    private fun SavedMedia.found(query: String): List<String> {
        val results = searchLibrary(SearchData(emptyList()), query, includeNetwork = false, saved = this)
        return results.shows.map { it.title } + results.stations.map { it.station.name }
    }

    @Test
    fun aStationIsFoundByItsNameItsCountryAndItsTags() {
        val saved = savedMedia(emptyList(), listOf(RadioSamples.jazz, RadioSamples.news), turkish)
        assertEquals(listOf("Gece Cazı"), saved.found("cazi"))
        assertEquals(listOf("Gece Cazı"), saved.found("enstrumantal"))
        assertEquals(setOf("Gece Cazı", "Haber Hattı"), saved.found("turkiye").toSet())
        assertEquals(listOf("Türkiye · jazz", "Türkiye · haber"), saved.stationIndex.map { it.value.line })
    }

    @Test
    fun aShowIsFoundByItsTitleAndItsAuthor() {
        val saved = savedMedia(listOf(show), emptyList(), turkish)
        assertEquals(listOf("Işık Hızında"), saved.found("isik"))
        assertEquals(listOf("Işık Hızında"), saved.found("defne"))
        assertEquals(emptyList<String>(), saved.found("isik -hizinda"))
    }

    /** A database that cannot be read, or a repository that cannot be made, leaves the other one's results. */
    @Test
    fun oneThatCannotBeReadLeavesTheOther() = runBlocking {
        val stations = flowOf(listOf(RadioSamples.jazz))
        assertEquals(listOf("Gece Cazı"), savedMediaFlow({ error("no repository") }, { stations }, turkish).first().found("gece"))
        assertEquals(listOf("Gece Cazı"), savedMediaFlow({ flow { error("no table") } }, { stations }, turkish).first().found("gece"))
    }

    @Test
    fun aNewFavouriteIsFoundAtOnce() = runBlocking {
        val stations = MutableStateFlow(emptyList<Station>())
        val flow = savedMediaFlow({ flowOf(listOf(show)) }, { stations }, turkish)
        assertEquals(emptyList<String>(), flow.first().found("gece"))
        stations.value = listOf(RadioSamples.jazz)
        assertEquals(listOf("Gece Cazı"), flow.first { it.stationIndex.isNotEmpty() }.found("gece"))
    }
}
