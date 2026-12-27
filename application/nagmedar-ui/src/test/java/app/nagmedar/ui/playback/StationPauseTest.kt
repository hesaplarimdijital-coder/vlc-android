package app.nagmedar.ui.playback

import android.content.Context
import android.support.v4.media.session.PlaybackStateCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.playback.EngineHost
import app.nagmedar.playback.EngineRouter
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers
import org.videolan.libvlc.MediaPlayer
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.vlc.media.DropoutGuard
import org.videolan.vlc.media.MediaPlayerEventListener
import org.videolan.vlc.media.PlayerController
import org.videolan.vlc.media.PlaylistManager
import org.videolan.vlc.media.RadioHook
import org.videolan.vlc.media.ResumeHook

/**
 * 1.6.0: a station that cannot be paused is stopped and shown as paused, beside the rule that the app says of libVLC what
 * libVLC does ([LibVlcStateTest]): the app's service and playlist ([ServiceBench]) with the app's own libVLC player over
 * the test's libVLC, and another engine beside it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StationPauseTest {

    @get:Rule
    val bench = ServiceBench()

    private lateinit var vlc: LibVlcStateTest.LibVlc
    private lateinit var controller: PlayerController

    /** The other engine, silent unless a test makes it play. */
    private val other get() = bench.engine

    private val heard = mutableListOf<Int>()
    private val listener = object : MediaPlayerEventListener {
        override suspend fun onEvent(event: MediaPlayer.Event) {
            heard += event.type
        }
    }

    /** The guard of dropped streams, which keeps the station for play. */
    private val guard = object : DropoutGuard {
        var waits = false
        var opens = 0
        override fun takesOver(location: String, timeMs: Long, lengthMs: Long, error: Boolean) = waits
        override fun stopped() {
            waits = false
        }

        override val reopenPending get() = waits
        override val recovering = false
        override fun park(location: String): Boolean {
            waits = true
            return true
        }

        override fun playRequested() {
            opens++
        }
    }

    @Before
    fun aStationPlays() {
        vlc = LibVlcStateTest.LibVlc.create()
        controller = PlayerController(ApplicationProvider.getApplicationContext<Context>()) { vlc }
        controller.stop()
        other.paused = true
        val manager = bench.manager
        ReflectionHelpers.setField(manager, "player\$delegate", lazyOf(controller))
        // the last one is where a host starts
        ReflectionHelpers.setField(manager, "engines\$delegate", lazyOf(EngineHost(EngineRouter(listOf(other, controller)))))
        // in the foreground already: play has nothing to start
        ReflectionHelpers.setField(bench.service, "isForeground", true)
        ResumeHook.dropout = guard
        RadioHook.station = STATION
        bench.queue(ServiceBench.media(STATION, MediaWrapper.TYPE_STREAM))
        start()
        assertTrue(vlc.sounds && bench.service.isPlaying)
    }

    @After
    fun tearDown() {
        controller.stop()
        controller.cancel()
        PlaylistManager.enginePlaying.value = false
    }

    private fun start() {
        val job = controller.launch { controller.startPlayback(LibVlcStateTest.anItem(), listener, 0L) }
        val until = System.currentTimeMillis() + 10_000L
        while (!job.isCompleted) {
            assertTrue("the start did not end", System.currentTimeMillis() < until)
            bench.idle()
            Thread.sleep(2)
        }
        bench.idle()
    }

    /** A press on pause of a station that cannot be paused. */
    private fun park() {
        vlc.cannotBePaused()
        bench.idle()
        heard.clear()
        bench.asked { bench.manager.pause() }
    }

    private fun assertShownAsPaused() {
        assertTrue("paused, for every button", bench.service.isPaused)
        assertFalse(bench.service.isPlaying)
        assertEquals("and for the session", PlaybackStateCompat.STATE_PAUSED, PlayerController.playbackState)
        assertFalse(PlaylistManager.enginePlaying.value)
    }

    @Test
    fun aStationThatCannotBePausedIsStoppedAndStaysShownAsPaused() {
        park()
        assertFalse("nothing sounds", vlc.sounds)
        assertShownAsPaused()
        // whatever libVLC still says, of its stop and of the time before it
        vlc.timeRuns(9_000L)
        bench.idle()
        assertShownAsPaused()
        assertEquals("neither an end nor a Playing for the playlist", emptyList<Int>(), heard)
        assertEquals("still loaded", STATION, bench.service.currentMediaLocation)
        // a call, the headphones: a second pause leaves it as it is
        bench.asked { bench.manager.pause() }
        bench.idle()
        assertShownAsPaused()
    }

    @Test
    fun playOpensItAgain() {
        park()
        bench.idle()
        bench.asked { bench.manager.play() }
        assertEquals("the guard is asked to open it", 1, guard.opens)
        assertTrue("shown as playing meanwhile", bench.service.isPlaying)
        assertFalse(bench.service.isPaused)
        // as the guard's opening does, through the playlist
        guard.waits = false
        start()
        assertTrue("it sounds", vlc.sounds)
        assertTrue(bench.service.isPlaying)
        assertEquals("said once", 1, heard.count { it == MediaPlayer.Event.Playing })
        // and is paused as before
        park()
        assertFalse(vlc.sounds)
        assertShownAsPaused()
    }

    @Test
    fun aPauseSilencesTheOtherEngineTooWhateverBecomesOfTheStation() {
        other.paused = false
        park()
        assertTrue("the other engine, as the station is stopped", other.paused)
        assertFalse(vlc.sounds)
        assertShownAsPaused()
        // and while the station waits
        other.paused = false
        bench.asked { bench.manager.pause() }
        assertTrue(other.paused)
        // and with a station that can be paused
        guard.waits = false
        start()
        other.paused = false
        bench.asked { bench.manager.pause() }
        bench.idle()
        assertTrue(other.paused)
        assertFalse(vlc.sounds)
    }

    private companion object {
        const val STATION = "https://radio.example.org/duraksiz"
    }
}
