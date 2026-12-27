package app.nagmedar.ui.playback

import android.content.Context
import android.os.Looper
import android.support.v4.media.session.PlaybackStateCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.ILibVLC
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.vlc.media.MediaPlayerEventListener
import org.videolan.vlc.media.PlayerController
import java.lang.reflect.Proxy
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * 1.6.0: what the app says of libVLC's playing is what libVLC does. The emulator's walk heard music while every surface
 * said "paused" and no pause stopped it, for item after item: a paused item had been replaced, and libVLC's one Playing
 * for the new one came while the listener was off.
 *
 * The app's own [PlayerController] over [LibVlc], which does what libVLC 4 does with its state (src/player/input.c,
 * vlc_player_input_HandleState) and says it through libVLC's own Java classes: they drop what comes without a listener.
 */
@RunWith(AndroidJUnit4::class)
class LibVlcStateTest {

    private lateinit var vlc: LibVlc
    private lateinit var controller: PlayerController

    /** What the playlist and the service heard. */
    private val heard = mutableListOf<Int>()

    /** The playlist is busy with an event (it reads the medialibrary on Playing): the next ones wait until this is done. */
    private var busy: CompletableDeferred<Unit>? = null
    private val listener = object : MediaPlayerEventListener {
        override suspend fun onEvent(event: MediaPlayer.Event) {
            heard += event.type
            busy?.await()
        }
    }

    @Before
    fun setUp() {
        vlc = LibVlc.create()
        controller = PlayerController(ApplicationProvider.getApplicationContext<Context>()) { vlc }
        // the state is the app's one, for every player: from a stop
        controller.stop()
    }

    @After
    fun tearDown() {
        controller.stop()
        controller.cancel()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** The playlist plays the next item: the media is given to libVLC on a worker thread, as in the app. */
    private fun startNext() = ends(start())

    private fun start(): Job = controller.launch { controller.startPlayback(item(), listener, 0L) }

    private fun ends(start: Job) {
        waitFor("the start did not end") { start.isCompleted }
        idle()
    }

    private fun waitFor(what: String, done: () -> Boolean) {
        val until = System.currentTimeMillis() + 10_000L
        while (!done()) {
            assertTrue(what, System.currentTimeMillis() < until)
            idle()
            Thread.sleep(2)
        }
    }

    private fun pause(): Boolean = controller.pause().also { idle() }

    private fun assertSaysPlaying() {
        assertTrue("libVLC plays", vlc.sounds)
        assertTrue("the app says so (the buttons' toggle, the headset, a call)", controller.isPlaying())
        assertFalse(controller.isPaused())
        assertEquals("the media session's state", PlaybackStateCompat.STATE_PLAYING, PlayerController.playbackState)
    }

    private fun assertPauseStopsTheSound() {
        assertTrue("the pause was taken", pause())
        assertFalse("nothing sounds", vlc.sounds)
        assertTrue(controller.isPaused())
        assertEquals(PlaybackStateCompat.STATE_PAUSED, PlayerController.playbackState)
    }

    @Test
    fun aPausedItemReplacedByOneThatStartsAtOnceIsSaidToPlay() {
        startNext()
        assertSaysPlaying()
        assertPauseStopsTheSound()
        heard.clear()
        // the next item: libVLC starts it by itself and says Playing before the listener is back
        startNext()
        assertSaysPlaying()
        assertEquals("the playlist and the service heard it once", 1, heard.count { it == MediaPlayer.Event.Playing })
        assertPauseStopsTheSound()
    }

    @Test
    fun theItemsAfterItAreSaidToPlayToo() {
        startNext()
        pause()
        startNext()
        // one playing item replaces another: libVLC's state does not change, and it says nothing
        repeat(3) {
            startNext()
            assertSaysPlaying()
        }
        assertPauseStopsTheSound()
    }

    @Test
    fun anItemThatStartsLaterIsSaidByLibVlcItself() {
        startNext()
        pause()
        heard.clear()
        vlc.opensLater = true
        startNext()
        assertFalse("not yet", controller.isPlaying())
        assertEquals(0, heard.count { it == MediaPlayer.Event.Playing })
        vlc.openPending()
        idle()
        assertSaysPlaying()
        assertEquals(1, heard.count { it == MediaPlayer.Event.Playing })
        assertPauseStopsTheSound()
    }

    /** Whatever lost the event: the pause asks libVLC. */
    @Test
    fun aPauseStopsWhatSoundsThoughTheAppWasNeverToldThatItPlays() {
        playsUntold()
        assertPauseStopsTheSound()
    }

    /** Whatever lost the event: the time that runs gives it away. */
    @Test
    fun theStateIsPutRightWhileItSounds() {
        playsUntold()
        heard.clear()
        vlc.timeRuns(1_500L)
        idle()
        assertSaysPlaying()
        assertEquals("the playlist and the service heard of it", 1, heard.count { it == MediaPlayer.Event.Playing })
        vlc.timeRuns(3_000L)
        idle()
        assertEquals("once", 1, heard.count { it == MediaPlayer.Event.Playing })
        assertEquals("the length it said to nobody", LibVlc.LENGTH_MS, controller.getLength())
        assertPauseStopsTheSound()
    }

    /** Play pressed on what already sounds: libVLC has nothing to do and says nothing; the state is put right. */
    @Test
    fun playOnWhatSoundsPutsTheStateRight() {
        playsUntold()
        controller.play()
        idle()
        assertSaysPlaying()
    }

    @Test
    fun aPausedItemStaysPausedWhateverComesLate() {
        startNext()
        pause()
        heard.clear()
        vlc.timeRuns(1_500L)
        idle()
        assertTrue(controller.isPaused())
        assertFalse(controller.isPlaying())
        assertEquals(PlaybackStateCompat.STATE_PAUSED, PlayerController.playbackState)
        assertEquals(0, heard.count { it == MediaPlayer.Event.Playing })
        assertFalse("nothing to pause", pause())
    }

    /** The music engine takes over: a pause of libVLC's still on its way, and its stop (said as an end), are not the new track's. */
    @Test
    fun whatLibVlcStillHadToSayIsNotAboutTheOtherEnginesTrack() {
        startNext()
        heard.clear()
        // the pause's event waits in the main thread's queue when the switch of engines stops libVLC
        controller.pause()
        controller.stop()
        val state = PlayerController.playbackState
        idle()
        assertEquals("libVLC's late pause overwrote the state", state, PlayerController.playbackState)
        assertEquals("the playlist would go on to the next track", emptyList<Int>(), heard)
    }

    /** The music engine takes over while libVLC is still being given its media: libVLC does not start under it. */
    @Test
    fun aStartOvertakenByAStopDoesNotSound() {
        startNext()
        vlc.gate = CountDownLatch(1)
        val start = start()
        controller.stop()
        assertFalse("the start is still under way", start.isCompleted)
        vlc.gate!!.countDown()
        ends(start)
        assertFalse("libVLC plays under the music engine", vlc.sounds)
        assertFalse(controller.isPlaying())
    }

    /** Nothing is put right in the middle of a start: the playlist marks the item new only after it. */
    @Test
    fun theStateIsPutRightOnlyOnceTheStartIsDone() {
        startNext()
        pause()
        heard.clear()
        vlc.gate = CountDownLatch(1)
        val start = start()
        waitFor("the item did not start by itself") { vlc.sounds }
        controller.play()
        idle()
        assertFalse(start.isCompleted)
        assertEquals("said in the middle of the start", emptyList<Int>(), heard)
        vlc.gate!!.countDown()
        ends(start)
        assertSaysPlaying()
        assertEquals(1, heard.count { it == MediaPlayer.Event.Playing })
    }

    /** The time that ran is heard just before libVLC's own Playing: nothing was lost, nothing is said twice. */
    @Test
    fun aPlayingOnItsWayIsNotSaidTwice() {
        startNext()
        pause()
        heard.clear()
        vlc.timeRuns(1_500L)
        controller.play()
        idle()
        assertSaysPlaying()
        assertEquals(1, heard.count { it == MediaPlayer.Event.Playing })
    }

    /** The same with the playlist still busy with the event before it. */
    @Test
    fun aPlayingThatWaitsForThePlaylistIsNotSaidTwice() {
        startNext()
        pause()
        heard.clear()
        busy = CompletableDeferred()
        vlc.timeRuns(1_500L)
        idle()
        controller.play()
        vlc.timeRuns(3_000L)
        idle()
        busy!!.complete(Unit)
        idle()
        assertSaysPlaying()
        assertEquals(1, heard.count { it == MediaPlayer.Event.Playing })
    }

    /** An item that plays while every event of its start went to nobody. */
    private fun playsUntold() {
        startNext()
        pause()
        vlc.opensLater = true
        startNext()
        vlc.untold { openPending() }
        idle()
        assertTrue(vlc.sounds)
        assertEquals("the app was not told", PlaybackStateCompat.STATE_PAUSED, PlayerController.playbackState)
    }

    private fun item(): IMedia = anItem()

    /**
     * libVLC 4's player without its native side: made without its constructor, which would load it ([create]), so nothing
     * here has a value of its own at the start but zero. The events go the way of the real ones, through
     * VLCObject.dispatchEventFromNative and its queue on the main thread.
     */
    internal class LibVlc private constructor() : MediaPlayer(null as ILibVLC?) {
        /** The state libVLC says (libvlc_state_t), and whether it was stopped since its last play. */
        @Volatile private var state = NOTHING
        private var started = false
        private var media = false
        private var pending = false
        private var untold = false

        /** The next item takes its time to open: it plays with [openPending]. */
        var opensLater = false

        val sounds: Boolean get() = state == PLAYING

        /** vlc_player_SetCurrentMedia: a player that was not stopped starts the next item by itself, whatever play() says later. */
        override fun setMedia(media: IMedia?) {
            synchronized(this) {
                this.media = true
                canPause = true
                if (started) open()
            }
            gate?.await(10, TimeUnit.SECONDS)
        }

        /** Holds the worker thread that gives libVLC the media, and so the start, until it is opened. */
        @Volatile var gate: CountDownLatch? = null

        /** libvlc_media_player_play: nothing for a player that is started, but going on from a pause of what it has open. */
        @Synchronized
        override fun play() {
            if (!started) {
                started = true
                open()
            } else if (state == PAUSED && !pending) {
                state = PLAYING
                say(Event.Playing)
            }
        }

        override fun pause() {
            if (state != PLAYING) return
            // libvlc_media_player_set_pause: what cannot be paused is stopped
            if (!canPause) return stop()
            state = PAUSED
            say(Event.Paused)
        }

        /** libvlc_media_player_stop_async, waited for: libVLC 4 says its Stopping first, which the Java side calls EndReached. */
        @Synchronized
        override fun stop() {
            if (!started) return
            started = false
            pending = false
            state = STOPPED
            say(Event.EndReached)
            say(Event.Stopped)
        }

        private fun open() {
            if (opensLater) pending = true else opened()
        }

        fun openPending() {
            if (!pending) return
            pending = false
            opened()
        }

        /** vlc_player_input_HandleState: STARTED and PLAYING are said only when the player's own state is not PLAYING yet. */
        private fun opened() {
            if (state != PLAYING) say(Event.Opening)
            say(Event.LengthChanged, LENGTH_MS)
            if (state != PLAYING) {
                state = PLAYING
                say(Event.Playing)
            }
        }

        private var canPause = false

        /** What plays now cannot be paused, and libVLC says so. */
        fun cannotBePaused() {
            canPause = false
            say(Event.PausableChanged, 0L)
        }

        fun timeRuns(ms: Long) = say(Event.TimeChanged, ms)

        /** What [block] makes libVLC say is lost. */
        fun untold(block: LibVlc.() -> Unit) {
            untold = true
            block()
            untold = false
        }

        private fun say(type: Int, arg: Long = 0L) {
            if (!untold) DISPATCH.invoke(this, type, arg, 0L, 0f, null)
        }

        override fun isReleased() = false
        override fun hasMedia() = media
        override fun getMedia(): IMedia? = null
        override fun isPlaying() = state == PLAYING
        override fun getPlayerState() = state
        override fun getLength() = if (state == PLAYING || state == PAUSED) LENGTH_MS else -1L
        override fun getTime() = 0L
        override fun getVolume() = 100
        override fun setVolume(volume: Int) = 0
        override fun getRate() = 1f
        override fun setRate(rate: Float) = Unit

        companion object {
            const val LENGTH_MS = 300_000L
            private const val NOTHING = 0
            private const val PLAYING = 3
            private const val PAUSED = 4
            private const val STOPPED = 5

            private val DISPATCH = Class.forName("org.videolan.libvlc.VLCObject").getDeclaredMethod(
                "dispatchEventFromNative", Int::class.java, Long::class.java, Long::class.java, Float::class.java, String::class.java,
            ).apply { isAccessible = true }

            fun create(): LibVlc {
                val unsafe = Class.forName("sun.misc.Unsafe")
                val instance = unsafe.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
                val vlc = unsafe.getMethod("allocateInstance", Class::class.java).invoke(instance, LibVlc::class.java) as LibVlc
                return vlc.apply { canPause = true }
            }
        }
    }

    internal companion object {
        /** An item: nothing of it is asked here but its length, which is not known before it is opened. */
        fun anItem(): IMedia = Proxy.newProxyInstance(IMedia::class.java.classLoader, arrayOf(IMedia::class.java)) { _, method, _ ->
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                else -> null
            }
        } as IMedia
    }
}
