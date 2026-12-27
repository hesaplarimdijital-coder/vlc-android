package app.nagmedar.playback

import org.junit.Assert.assertEquals
import org.junit.Test

/** 1.6.0: Next never stops what plays, whatever plays and wherever it was pressed. */
class NextRuleTest {

    private fun press(hasNext: Boolean, itself: Boolean = false, episode: Boolean = false, seekable: Boolean = true, timeMs: Long = 60_000, lengthMs: Long = 600_000) =
        NextRule.of(if (episode) PlayingKind.Episode else PlayingKind.Track, hasNext, itself, seekable, timeMs, lengthMs)

    @Test
    fun withSomethingAfterItNextGoesThere() {
        assertEquals(NextPress.Goes, press(hasNext = true))
        // an episode put in a queue with others, a station among streams
        assertEquals(NextPress.Goes, press(hasNext = true, episode = true))
        assertEquals(NextPress.Goes, press(hasNext = true, seekable = false, lengthMs = 0))
        // one track repeated starts over
        assertEquals(NextPress.Goes, press(hasNext = true, itself = true))
    }

    @Test
    fun theLastTrackPlaysOn() {
        assertEquals(NextPress.Stays, press(hasNext = false))
    }

    @Test
    fun anEpisodeAloneGoesForwardButNeverPastItsEnd() {
        assertEquals(NextPress.Forward, press(hasNext = false, episode = true))
        assertEquals(NextPress.Forward, press(hasNext = false, episode = true, timeMs = 569_000))
        assertEquals(NextPress.Stays, press(hasNext = false, episode = true, timeMs = 570_000))
        assertEquals(NextPress.Stays, press(hasNext = false, episode = true, timeMs = 599_000))
        // its length not known yet, or its stream not to be seeked
        assertEquals(NextPress.Stays, press(hasNext = false, episode = true, lengthMs = 0))
        assertEquals(NextPress.Stays, press(hasNext = false, episode = true, seekable = false))
        // the music's "repeat all" does not start it over
        assertEquals(NextPress.Forward, press(hasNext = true, itself = true, episode = true))
    }

    @Test
    fun aStationPlaysOn() {
        // "repeat all" does not start it over, nor do its playlist's other addresses follow it
        for (itself in listOf(true, false)) for (hasNext in listOf(true, false)) {
            assertEquals(NextPress.Stays, NextRule.of(PlayingKind.Station, hasNext, itself, seekable = true, timeMs = 60_000, lengthMs = 7_200_000))
            assertEquals(NextPress.Stays, NextRule.of(PlayingKind.Station, hasNext, itself, seekable = false, timeMs = 60_000, lengthMs = 0))
        }
        // a stream alone that cannot be sought in is not started over either
        assertEquals(NextPress.Stays, press(hasNext = true, itself = true, seekable = false, lengthMs = 0))
    }
}
