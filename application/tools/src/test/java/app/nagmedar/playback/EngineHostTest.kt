package app.nagmedar.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** S-501: routing between the two engines and the hand-over when the engine changes. */
class EngineHostTest {

    private class FakeEngine(override val engineId: EngineId, private val accepts: (EngineMedia) -> Boolean) : PlaybackEngine {
        var playing = false
        var level = 100
        var speed = 1f
        var stops = 0
        var pauses = 0
        var canPause = true

        override fun canPlay(media: EngineMedia) = accepts(media)
        override val seekable = true
        override val pausable = true
        override fun play() {
            playing = true
        }

        override fun pause(): Boolean {
            if (!canPause) return false
            playing = false
            pauses++
            return true
        }

        override fun stop() {
            playing = false
            stops++
        }

        override fun isPlaying() = playing
        override fun isPaused() = !playing
        override fun setTime(time: Long, fast: Boolean) = Unit
        override fun getCurrentTime() = 0L
        override fun getLength() = 0L
        override fun getRate() = speed
        override fun setRate(rate: Float, save: Boolean) {
            speed = rate
        }

        override fun getVolume() = level
        override fun setVolume(volume: Int): Int {
            level = volume
            return 0
        }

        override fun release() = Unit
    }

    private val localFlac = EngineMedia("file:///music/a.flac", isAudio = true, isLocal = true, mimeType = "audio/flac")
    private val stream = EngineMedia("https://radio.example/stream", isAudio = true, isLocal = false)
    private val movie = EngineMedia("file:///movies/b.mkv", isAudio = false, isLocal = true)

    private fun libVlc() = FakeEngine(EngineId.LibVlc) { true }

    private fun audioEngine() = FakeEngine(EngineId.NagmedarAudio) { it.isAudio && it.isLocal }

    @Test
    fun routesLocalMusicToTheAudioEngineAndTheRestToLibVlc() {
        val vlc = libVlc()
        val audio = audioEngine()
        val router = EngineRouter(listOf(audio, vlc))
        assertSame(audio, router.engineFor(localFlac))
        assertSame(vlc, router.engineFor(stream))
        assertSame(vlc, router.engineFor(movie))
    }

    /** 1.6.0: a pause silences an engine that plays though it is no longer the current one; the current one has its own rules. */
    @Test
    fun aPauseSilencesTheOtherEngines() {
        val vlc = libVlc()
        val audio = audioEngine()
        val host = EngineHost(EngineRouter(listOf(audio, vlc)))
        host.prepareFor(localFlac)
        audio.play()
        host.pauseOthers()
        assertEquals("an engine that is silent is left alone, and so is the current one", listOf(0, 0), listOf(audio.pauses, vlc.pauses))
        // libVLC started late, under the music engine's track
        vlc.play()
        host.pauseOthers()
        assertEquals(listOf(true, false), listOf(audio.playing, vlc.playing))
        // a stream that cannot be paused is stopped
        vlc.play()
        vlc.pauses = 0
        vlc.canPause = false
        host.pauseOthers()
        assertEquals(listOf(true, false), listOf(audio.playing, vlc.playing))
    }

    @Test
    fun aStubEngineLeavesEverythingToLibVlc() {
        val vlc = libVlc()
        val stub = FakeEngine(EngineId.NagmedarAudio) { false }
        val host = EngineHost(EngineRouter(listOf(stub, vlc)))
        assertSame(vlc, host.current)
        for (media in listOf(localFlac, stream, movie)) assertSame(vlc, host.prepareFor(media))
        assertEquals(0, vlc.stops)
    }

    @Test
    fun handOverBetweenItems() {
        val vlc = libVlc()
        val audio = audioEngine()
        val changes = mutableListOf<Pair<EngineId, EngineId>>()
        val host = EngineHost(EngineRouter(listOf(audio, vlc))) { from, to -> changes += from to to }
        // libVLC until an item asks for the other
        assertSame(vlc, host.current)
        assertSame(audio, host.prepareFor(localFlac))
        changes.clear()

        audio.level = 64
        audio.speed = 1.25f
        audio.play()
        // a stream goes to libVLC: the audio engine stops, libVLC takes its volume and rate
        assertSame(vlc, host.prepareFor(stream))
        assertEquals(EngineId.NagmedarAudio to EngineId.LibVlc, changes.last())
        assertEquals(1, audio.stops)
        assertTrue(!audio.isPlaying())
        assertEquals(64, vlc.level)
        assertEquals(1.25f, vlc.speed)

        // back to local music: the state flows the other way
        vlc.level = 30
        assertSame(audio, host.prepareFor(localFlac))
        assertEquals(EngineId.LibVlc to EngineId.NagmedarAudio, changes.last())
        assertEquals(30, audio.level)

        // same engine again: no hand-over
        val before = changes.size
        host.prepareFor(localFlac)
        assertEquals(before, changes.size)
    }
}
