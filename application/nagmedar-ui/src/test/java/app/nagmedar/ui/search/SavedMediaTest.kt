package app.nagmedar.ui.search

import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.radio.RadioLabels
import app.nagmedar.ui.radio.RadioSamples
import app.nagmedar.ui.radio.Station
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    /** 1.6.0: the line under a station is the Radyo page's: a tag that only repeats its country or its language is passed over. */
    @Test
    fun aStationsLineIsTheRadioPages() {
        val station = RadioSamples.jazz.copy(tags = listOf("turkish", "turkey", "pop"))
        val item = savedMedia(emptyList(), listOf(station), turkish).stationIndex.single().value
        assertEquals("Türkiye · pop", item.line)
        assertEquals(RadioLabels.line(station, turkish), item.line)
    }

    /** 1.6.0: the podcasts are read again each time an episode's place is kept: the same ones are no change. */
    @Test
    fun whatIsReadAgainUnchangedDoesNotCome() = runBlocking {
        val reads = flow {
            emit(listOf(show))
            emit(listOf(show.copy()))
            emit(listOf(show.copy(title = "Işık Hızı")))
        }
        val came = savedMediaFlow({ reads }, { flowOf(listOf(RadioSamples.jazz)) }, turkish).toList()
        assertTrue("${came.size}", came.size <= 2)
        assertEquals(came.distinct().size, came.size)
        assertEquals(listOf("Işık Hızı"), came.last().found("isik"))
        assertEquals(savedMedia(listOf(show), emptyList(), turkish), savedMedia(listOf(show.copy()), emptyList(), turkish))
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
