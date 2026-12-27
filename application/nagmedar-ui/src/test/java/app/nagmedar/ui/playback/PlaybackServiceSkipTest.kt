package app.nagmedar.ui.playback

import org.videolan.vlc.media.DropoutGuard
import org.videolan.libvlc.MediaPlayer
import org.robolectric.util.ReflectionHelpers.ClassParameter
import android.os.PowerManager
import android.content.Context
import org.videolan.vlc.media.ResumeHook
import kotlinx.coroutines.Job
import app.nagmedar.ui.podcast.EpisodeOutro
import androidx.test.core.app.ApplicationProvider
import android.support.v4.media.session.MediaSessionCompat
import android.content.Intent
import android.support.v4.media.session.PlaybackStateCompat
import android.view.KeyEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.resources.CUSTOM_ACTION_EPISODE_BACK
import org.videolan.resources.CUSTOM_ACTION_EPISODE_FORWARD
import org.videolan.vlc.media.PlaylistManager
import org.videolan.vlc.media.RadioHook

/** 1.6.0: where the presses of next, back and forward end up in the service, whoever pressed. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlaybackServiceSkipTest {

    @get:Rule
    val bench = ServiceBench()

    private val seeks get() = bench.engine.seeks

    private fun playEpisode(timeMs: Long = 100_000L, lengthMs: Long = 600_000L, repeat: Int = PlaybackStateCompat.REPEAT_MODE_NONE): MediaWrapper {
        val media = bench.episode(EPISODE, lengthMs)
        bench.queue(media, repeat = repeat)
        bench.engine.timeMs = timeMs
        return media
    }

    @Test
    fun quickPressesOnAStreamedEpisodeAddUp() {
        playEpisode()
        // the stream has not answered the first when the next two come
        repeat(3) { PlaybackActions.skip(30) }
        assertEquals(listOf(130_000L, 160_000L, 190_000L), seeks)
        PlaybackActions.skip(-15)
        assertEquals(175_000L, seeks.last())
    }

    @Test
    fun aPlaceChosenOnTheBarEndsTheChain() {
        playEpisode()
        PlaybackActions.skip(30)
        PlaybackActions.seekToMs(400_000)
        bench.engine.timeMs = 400_000
        PlaybackActions.skip(30)
        assertEquals(listOf(130_000L, 400_000L, 430_000L), seeks)
    }

    @Test
    fun nothingIsSoughtWhileAnEpisodeOpens() {
        for (unknown in listOf(0L, -1L)) {
            playEpisode(timeMs = 0L, lengthMs = unknown)
            PlaybackActions.skip(30)
            PlaybackActions.skip(-15)
            PlaybackActions.seekToMs(90_000)
            bench.session.onCustomAction(CUSTOM_ACTION_EPISODE_FORWARD, null)
            bench.session.onSkipToNext()
        }
        assertEquals(emptyList<Long>(), seeks)
    }

    @Test
    fun forwardInTheLastSecondsPlaysOn() {
        playEpisode(timeMs = 580_000)
        PlaybackActions.skip(30)
        bench.session.onCustomAction(CUSTOM_ACTION_EPISODE_FORWARD, null)
        bench.session.onFastForward().also { bench.engine.timeMs = 595_000 }
        bench.session.onFastForward()
        PlaybackActions.next()
        // ten seconds on from 9:40 is inside it, the rest would have ended it
        assertEquals(listOf(590_000L), seeks)
        bench.engine.timeMs = 580_000
        bench.session.onCustomAction(CUSTOM_ACTION_EPISODE_BACK, null)
        assertTrue(seeks.last() < 580_000)
    }

    @Test
    fun aHeadsetsNextOnALoneEpisodeGoesThirtySecondsOn() {
        // over an hour long: the medialibrary's podcast mode took "next" for a jump to a bookmark
        val media = playEpisode(lengthMs = 4_200_000)
        media.length = 4_200_000
        assertTrue(bench.service.isPodcastMode)
        assertTrue("the key is the app's, not dropped", bench.session.onMediaButtonEvent(key(KeyEvent.ACTION_DOWN)))
        assertEquals(listOf(130_000L), seeks)
        assertTrue(bench.session.onMediaButtonEvent(key(KeyEvent.ACTION_UP)))
        assertEquals("once a press", listOf(130_000L), seeks)
        // the notification's
        bench.session.onSkipToNext()
        assertEquals(listOf(130_000L, 160_000L), seeks)
    }

    @Test
    fun nextOnALoneEpisodeDoesNotStartItOver() {
        playEpisode(repeat = PlaybackStateCompat.REPEAT_MODE_ALL)
        assertTrue(bench.service.hasNext())
        PlaybackActions.next()
        assertEquals(listOf(130_000L), seeks)
        assertEquals(0, bench.manager.currentIndex)
    }

    @Test
    fun aLongRecordingIsNoEpisode() {
        val concert = ServiceBench.media("file:///music/konser.flac", MediaWrapper.TYPE_AUDIO, lengthMs = 4_200_000)
        bench.engine.lengthMs = 4_200_000
        bench.engine.timeMs = 100_000
        bench.queue(ServiceBench.media("file:///music/neva.flac", MediaWrapper.TYPE_AUDIO, lengthMs = 240_000), concert, at = 1)
        assertTrue("the medialibrary takes it for a podcast", bench.service.isPodcastPlaying)
        assertEquals(PlayingKind.Track, bench.service.playingKind)
        bench.service.skipToNext()
        assertEquals("the last track plays on where it is", emptyList<Long>(), seeks)
        assertEquals(1, bench.manager.currentIndex)
    }

    @Test
    fun whatFollowsIsSaidToThePlayers() {
        val a = ServiceBench.media("file:///music/a.flac", MediaWrapper.TYPE_AUDIO, lengthMs = 240_000)
        val b = ServiceBench.media("file:///music/b.flac", MediaWrapper.TYPE_AUDIO, lengthMs = 240_000)
        bench.queue(a, b, at = 0)
        assertTrue(PlaylistManager.nextAvailable.value)
        bench.queue(a, b, at = 1)
        assertFalse(PlaylistManager.nextAvailable.value)
        bench.queue(a, b, at = 1, repeat = PlaybackStateCompat.REPEAT_MODE_ALL)
        assertTrue(PlaylistManager.nextAvailable.value)
    }

    @Test
    fun theServiceKnowsAStationAsThePlayersDo() {
        val radio = ServiceBench.media("https://radio.example.org/a", MediaWrapper.TYPE_STREAM)
        val other = ServiceBench.media("https://radio.example.org/b", MediaWrapper.TYPE_STREAM)
        bench.queue(radio)
        assertEquals("a live stream alone", PlayingKind.Station, bench.service.playingKind)
        bench.queue(radio, other)
        assertEquals("streams in a queue", PlayingKind.Track, bench.service.playingKind)
        // a stream that names a length is a station when the Radio pages started it
        bench.engine.lengthMs = 7_200_000
        bench.queue(radio)
        assertEquals(PlayingKind.Track, bench.service.playingKind)
        RadioHook.station = "https://radio.example.org/a"
        assertEquals(PlayingKind.Station, bench.service.playingKind)
        bench.queue(radio, other)
        assertEquals(PlayingKind.Track, bench.service.playingKind)
    }

    @Test
    fun theWidgetsNextOnAPausedLastTrackLetsTheServiceGo() {
        bench.engine.paused = true
        bench.queue(ServiceBench.media("file:///music/a.flac", MediaWrapper.TYPE_AUDIO, lengthMs = 240_000))
        val press = { ReflectionHelpers.callInstanceMethod<Any?>(bench.service, "widgetNext"); Unit }
        assertEquals(listOf("ShowNotification"), bench.asked(press))
        bench.engine.paused = false
        assertEquals(emptyList<String>(), bench.asked(press))
    }

    /** N1: a paused track with one after it: the next one starts, and nothing takes the service out of the foreground first. */
    @Test
    fun theWidgetsNextKeepsTheForegroundForATrackThatStarts() {
        bench.engine.paused = true
        val a = ServiceBench.media("file:///music/a.flac", MediaWrapper.TYPE_AUDIO, lengthMs = 240_000)
        bench.queue(a, ServiceBench.media("file:///music/b.flac", MediaWrapper.TYPE_AUDIO, lengthMs = 240_000))
        // the opening itself is libVLC's: it goes no further than the queue here
        bench.manager.coroutineContext[Job]!!.cancel()
        val asked = bench.asked { ReflectionHelpers.callInstanceMethod<Any?>(bench.service, "widgetNext") }
        assertEquals("the press went on", 1, bench.manager.currentIndex)
        assertTrue("still paused to the engine: a notification now would say so", bench.service.isPaused)
        assertFalse("$asked", "ShowNotification" in asked)
        // it plays: its notification follows, drawn with the service's own word that it does
        val power = ApplicationProvider.getApplicationContext<Context>().getSystemService(Context.POWER_SERVICE) as PowerManager
        ReflectionHelpers.setField(bench.service, "wakeLock", power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "bench:next"))
        // the focus is had already: Robolectric's audio manager does not take the words VLC asks for it with
        ReflectionHelpers.setField(ReflectionHelpers.getField<Lazy<Any>>(bench.service, "audioFocusHelper\$delegate").value, "hasAudioFocus", true)
        bench.engine.paused = false
        val playing = ReflectionHelpers.callConstructor(MediaPlayer.Event::class.java, ClassParameter.from(Int::class.javaPrimitiveType, MediaPlayer.Event.Playing))
        val then = bench.asked { bench.service.onMediaPlayerEvent(playing) }
        assertTrue("$then", "ShowNotification" in then)
        assertTrue(bench.service.isPlaying && !bench.service.isPaused)
    }

    /** N2: the show's outro is skipped, which ends a lone episode: forward stops short of it. */
    @Test
    fun forwardDoesNotLandInASkippedOutro() {
        playEpisode(timeMs = 505_000)
        ResumeHook.outroStart = EpisodeOutro::startOf
        EpisodeOutro.plays(EPISODE, 70)
        PlaybackActions.skip(30)
        PlaybackActions.next()
        bench.session.onCustomAction(CUSTOM_ACTION_EPISODE_FORWARD, null)
        assertEquals("the outro begins at 8:50", emptyList<Long>(), seeks)
        EpisodeOutro.plays("https://podcast.example.org/skip/another.mp3", 70)
        PlaybackActions.skip(30)
        assertEquals("another episode's is not this one's", listOf(535_000L), seeks)
    }

    /** N3: started over within the seconds a press waits for the stream: the next one counts from where it is. */
    @Test
    fun anItemStartedOverForgetsThePendingSkip() {
        playEpisode(timeMs = 1_000)
        PlaybackActions.skip(30)
        val session = MediaSessionCompat(ApplicationProvider.getApplicationContext(), "bench")
        ReflectionHelpers.setField(bench.service, "mediaSession", session)
        bench.service.onNewPlayback()
        ReflectionHelpers.setField(bench.service, "mediaSession", null)
        session.release()
        bench.engine.timeMs = 500
        PlaybackActions.skip(30)
        assertEquals(listOf(31_000L, 30_500L), seeks)
    }

    /** N6: with no length the place went to libVLC as a share of the whole, far past its end, and was said as sought. */
    @Test
    fun aPlaceIsNotSoughtWhileAnEpisodeOpens() {
        playEpisode(timeMs = 0L, lengthMs = 0L)
        bench.engine.paused = true
        assertEquals(emptyList<String>(), bench.asked { PlaybackActions.seekToMs(90_000) })
        bench.engine.lengthMs = 600_000
        assertEquals("known, it is sought and said", listOf("ShowNotification"), bench.asked { PlaybackActions.seekToMs(90_000) })
        assertEquals(listOf(90_000L), seeks)
    }

    /** N5: a remote's fast forward, held. */
    @Test
    fun aHeldFastForwardStepsAtItsPace() {
        playEpisode()
        fun down(repeat: Int, at: Long) = bench.session.onMediaButtonEvent(
            Intent(Intent.ACTION_MEDIA_BUTTON).putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(1_000, at, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, repeat)),
        )
        down(0, 1_000)
        for (i in 1..4) assertTrue("used up", down(i, 1_000L + i * 50))
        assertTrue("$seeks", seeks.size <= 1)
    }

    /** R3: the pause button of a station libVLC cannot pause stops it, and the station stays there for play. */
    @Test
    fun pauseStopsAStationThatCannotBePaused() {
        val parked = mutableListOf<String>()
        ResumeHook.dropout = object : DropoutGuard {
            override fun takesOver(location: String, timeMs: Long, lengthMs: Long, error: Boolean) = false
            override fun stopped() = Unit
            override val reopenPending get() = parked.isNotEmpty()
            override val recovering = false
            override fun park(location: String) = parked.add(location)
        }
        val address = "https://radio.example.org/duraksiz"
        bench.queue(ServiceBench.media(address, MediaWrapper.TYPE_STREAM))
        bench.engine.pausable = false
        PlaylistManager.enginePlaying.value = true
        val asked = bench.asked { PlaybackActions.togglePlayPause() }
        assertEquals("stopped", 1, bench.engine.stops)
        assertEquals(listOf(address), parked)
        assertEquals("still loaded", address, bench.service.currentMediaLocation)
        assertTrue("held as paused", bench.manager.dropoutHold.paused)
        assertFalse("the buttons show play", PlaylistManager.enginePlaying.value)
        assertTrue("$asked", "ShowNotification" in asked)
        assertTrue("play is its opening again", bench.manager.dropoutHold.play())
    }

    private fun key(action: Int) = Intent(Intent.ACTION_MEDIA_BUTTON).putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(action, KeyEvent.KEYCODE_MEDIA_NEXT))

    private companion object {
        const val EPISODE = "https://podcast.example.org/skip/117.mp3"
    }
}
