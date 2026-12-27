package app.nagmedar.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.6.0: a station is what the Radio pages started or a live stream alone; a queue keeps the music's buttons. */
class PlayingKindTest {

    @Test
    fun aStationIsTheRadiosOrALiveStreamAlone() {
        assertEquals(PlayingKind.Station, PlayingKind.of(episode = false, live = true))
        assertEquals(PlayingKind.Station, PlayingKind.of(episode = false, live = true, radio = true))
        // a station whose stream names a length (HLS with a window to go back in)
        assertEquals(PlayingKind.Station, PlayingKind.of(episode = false, live = false, radio = true))
    }

    @Test
    fun aQueueKeepsTheMusicsButtons() {
        // several streams, a folder of the network whose next track has not told its length, a station with tracks after it
        assertEquals(PlayingKind.Track, PlayingKind.of(episode = false, live = true, others = true))
        assertEquals(PlayingKind.Track, PlayingKind.of(episode = false, live = true, radio = true, others = true))
        assertEquals(PlayingKind.Track, PlayingKind.of(episode = false, live = false))
    }

    @Test
    fun anEpisodeIsOneAnywhere() {
        for (others in listOf(true, false)) for (live in listOf(true, false)) {
            assertEquals(PlayingKind.Episode, PlayingKind.of(episode = true, live = live, others = others))
        }
    }

    @Test
    fun aStreamWithoutALengthIsLiveAndAFileIsNot() {
        assertTrue(PlayingKind.live(0L, "https"))
        assertTrue(PlayingKind.live(-1L, "HTTP"))
        assertFalse(PlayingKind.live(183_000L, "https"))
        for (scheme in listOf("file", "content", null)) assertFalse(PlayingKind.live(0L, scheme))
        // a share's file only has not told its length yet
        for (scheme in listOf("smb", "SFTP", "ftp", "nfs")) assertFalse(PlayingKind.live(0L, scheme))
        assertTrue(PlayingKind.isStream("smb"))
    }

    @Test
    fun pauseIsNeverDeadOnTheAir() {
        assertEquals(PausePress.Pauses, PauseRule.of(pausable = true, onAir = true))
        assertEquals(PausePress.Pauses, PauseRule.of(pausable = true, onAir = false))
        assertEquals(PausePress.Stops, PauseRule.of(pausable = false, onAir = true))
        // anything else would lose its place
        assertEquals(PausePress.Stays, PauseRule.of(pausable = false, onAir = false))
    }
}
