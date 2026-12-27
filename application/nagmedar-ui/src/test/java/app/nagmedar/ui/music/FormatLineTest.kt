package app.nagmedar.ui.music

import app.nagmedar.audio.SignalPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 1.6.0: the players' format is the file's alone ("FLAC 24/96"); how it reaches the output is "Sinyal yolu"'s. */
class FormatLineTest {

    @Test
    fun theFileWithoutTheOutput() {
        assertEquals("FLAC 24/96", formatLine(MusicSamples.usbPath))
        assertEquals("MP3 320 kb/s", formatLine(MusicSamples.usbPath.copy(source = SignalPath.Source(1, "file:///music/a.mp3", "mp3", "mp3", 44_100, 2, 0, false, 1_000, 320_000, 0, false))))
    }

    @Test
    fun nothingWhileNothingPlays() = assertNull(formatLine(MusicSamples.usbPath.copy(source = null)))
}
