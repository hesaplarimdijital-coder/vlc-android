package app.nagmedar.ui.playback

import org.junit.Assert.assertEquals
import org.junit.Test

/** 1.6.0 (O6): a bar never loses the station's name, whatever its stream says is on. */
class StationWordsTest {

    private fun words(nowPlaying: String?, station: String? = "Gece Cazı") = stationWords(station, nowPlaying, "Canlı yayın")

    @Test
    fun theSongOverItsArtistAndTheStation() {
        assertEquals(BarWords("So What", "Miles Davis · Gece Cazı"), words("Miles Davis - So What"))
    }

    @Test
    fun aSongWithoutAnArtistOverTheStation() {
        assertEquals(BarWords("Sabah haberleri", "Gece Cazı"), words("Sabah haberleri"))
    }

    @Test
    fun withoutASongTheStationIsLive() {
        val station = BarWords("Gece Cazı", "Canlı yayın")
        assertEquals(station, words(null))
        assertEquals(station, words(" - "))
        // what stations send between songs: their own name
        assertEquals(station, words("GECE CAZI"))
    }

    @Test
    fun aStreamWithoutANameKeepsItsSong() {
        assertEquals(BarWords("So What", "Miles Davis"), words("Miles Davis - So What", station = null))
        assertEquals(BarWords("Haberler", "Canlı yayın"), words("Haberler", station = ""))
    }
}
