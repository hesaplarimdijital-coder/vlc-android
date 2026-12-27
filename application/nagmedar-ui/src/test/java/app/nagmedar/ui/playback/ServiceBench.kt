package app.nagmedar.ui.playback

import org.videolan.vlc.media.ResumeHook
import app.nagmedar.ui.podcast.EpisodeOutro
import android.content.Context
import android.net.Uri
import android.os.Looper
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.lifecycle.MutableLiveData
import androidx.test.core.app.ApplicationProvider
import app.nagmedar.playback.EngineHost
import app.nagmedar.playback.EngineId
import app.nagmedar.playback.EngineMedia
import app.nagmedar.playback.EngineRouter
import app.nagmedar.playback.PlaybackEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.SendChannel
import org.junit.Assert.assertTrue
import org.junit.rules.ExternalResource
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import org.videolan.libvlc.FactoryManager
import org.videolan.libvlc.MediaFactory
import org.videolan.libvlc.interfaces.IMediaFactory
import org.videolan.medialibrary.MLServiceLocator
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.tools.Settings
import org.videolan.vlc.PlaybackService
import org.videolan.vlc.media.EpisodeLookup
import org.videolan.vlc.media.MusicEngineController
import org.videolan.vlc.media.PlayerController
import org.videolan.vlc.media.PlaylistManager
import org.videolan.vlc.media.Progress
import org.videolan.vlc.media.RadioHook

/** An engine that notes where it is sent; its clock stands where the test puts it, as a stream's does while it seeks. */
class BenchEngine : PlaybackEngine {
    val seeks = mutableListOf<Long>()
    var timeMs = 0L
    var lengthMs = 0L
    var paused = false
    private var level = 100

    override val engineId = EngineId.LibVlc
    override var seekable = true
    override var pausable = true

    override fun canPlay(media: EngineMedia) = true
    override fun play() = Unit
    override fun pause(): Boolean {
        if (pausable) paused = true
        return pausable
    }

    var stops = 0

    override fun stop() {
        stops++
    }
    override fun isPlaying() = !paused
    override fun isPaused() = paused
    override fun setTime(time: Long, fast: Boolean) {
        seeks += time
    }

    override fun getCurrentTime() = timeMs
    override fun getLength() = lengthMs
    override fun getRate() = 1f
    override fun setRate(rate: Float, save: Boolean) = Unit
    override fun getVolume() = level
    override fun setVolume(volume: Int): Int {
        level = volume
        return 0
    }

    override fun release() = Unit
}

/**
 * 1.6.0: the app's own [PlaybackService] and [PlaylistManager] on a [BenchEngine]: what a press does behind the buttons,
 * which a recorder in the service's place does not reach. The service is made but not started (its libVLC, its
 * medialibrary and its session need a device); the queue, the rules and the callbacks are the real ones.
 */
class ServiceBench : ExternalResource() {
    val engine = BenchEngine()
    lateinit var service: PlaybackService
        private set
    val manager: PlaylistManager get() = service.playlistManager

    /** The addresses Room has an episode for. */
    val episodes = mutableSetOf<String>()

    private val lookups = Job()

    override fun before() {
        val app = ApplicationProvider.getApplicationContext<Context>()
        FactoryManager.registerFactory(IMediaFactory.factoryId, MediaFactory())
        PlaylistManager.repeating.value = PlaybackStateCompat.REPEAT_MODE_NONE
        service = Robolectric.buildService(PlaybackService::class.java).get()
        service.detectHeadset = false
        val manager = PlaylistManager(service)
        // neither engine of the app's: both are native
        val player = unmade(PlayerController::class.java)
        val progress = MutableLiveData(Progress())
        ReflectionHelpers.setField(player, "progress\$delegate", lazyOf(progress))
        ReflectionHelpers.setField(manager, "player\$delegate", lazyOf(player))
        ReflectionHelpers.setField(manager, "musicEngine\$delegate", lazyOf(unmade(MusicEngineController::class.java)))
        ReflectionHelpers.setField(manager, "engines\$delegate", lazyOf(EngineHost(EngineRouter(listOf(engine)))))
        ReflectionHelpers.setField(service, "playlistManager", manager)
        ReflectionHelpers.setField(service, "settings", Settings.getInstance(app))
        ReflectionHelpers.setField(service, "episodes", EpisodeLookup(CoroutineScope(Dispatchers.Main + lookups), { it in episodes }) {})
        ReflectionHelpers.setField(
            service, "carConnection",
            ReflectionHelpers.callConstructor(Class.forName("androidx.car.app.connection.CarConnection"), ClassParameter.from(Context::class.java, app)),
        )
        ReflectionHelpers.callInstanceMethod<Any?>(service, "setupScope")
        PlaybackService.serviceFlow.value = service
        idle()
    }

    override fun after() {
        PlaybackService.serviceFlow.value = null
        PlaybackService.userVolumeSet.value = null
        RadioHook.station = null
        ResumeHook.outroStart = null
        ResumeHook.dropout = null
        EpisodeOutro.plays(null, 0)
        lookups.cancel()
        while (manager.getMediaListSize() > 0) manager.remove(0)
        manager.currentIndex = -1
        idle()
        PlaylistManager.currentPlayedMedia.value = null
        PlaylistManager.nextAvailable.value = true
        PlaylistManager.repeating.value = PlaybackStateCompat.REPEAT_MODE_NONE
    }

    /** The queue is [media], the one at [at] plays; what follows it is found as the app finds it. */
    fun queue(vararg media: MediaWrapper, at: Int = 0, repeat: Int = PlaybackStateCompat.REPEAT_MODE_NONE) {
        while (manager.getMediaListSize() > 0) manager.remove(0)
        media.forEachIndexed { i, item -> manager.insertItem(i, item) }
        manager.currentIndex = at
        PlaylistManager.repeating.value = repeat
        manager.setRepeatType(repeat)
        idle()
    }

    /** [address] is a podcast's episode, and the service has had Room's answer. */
    fun episode(address: String, lengthMs: Long = 600_000L): MediaWrapper {
        episodes += address
        val lookup = ReflectionHelpers.getField<EpisodeLookup>(service, "episodes")
        var tries = 0
        while (!lookup.isEpisode(address) && tries++ < 500) {
            Thread.sleep(10)
            idle()
        }
        assertTrue("the service knows the episode", lookup.isEpisode(address))
        engine.lengthMs = lengthMs
        return media(address, MediaWrapper.TYPE_AUDIO)
    }

    /** The service tells its callbacks that something changed, as it does for a stream's metadata. */
    fun report() {
        val update = ReflectionHelpers.getStaticField<Any>(Class.forName("org.videolan.vlc.CbUpdate"), "INSTANCE")
        ReflectionHelpers.getField<SendChannel<Any>>(service, "cbActor").trySend(update)
        idle()
    }

    /** What the service asks of its actor from now on, by name, instead of doing it (the notification needs a device). */
    fun asked(block: () -> Unit): List<String> {
        val channel = Channel<Any>(Channel.UNLIMITED)
        ReflectionHelpers.setField(service, "cbActor", channel)
        block()
        return generateSequence { channel.tryReceive().getOrNull() }.map { it.javaClass.simpleName }.toList()
    }

    /** The media session's callback, where a headset's keys and the notification's buttons arrive. */
    val session: MediaSessionCompat.Callback by lazy {
        ReflectionHelpers.callConstructor(Class.forName("org.videolan.vlc.MediaSessionCallback"), ClassParameter.from(PlaybackService::class.java, service)) as MediaSessionCompat.Callback
    }

    fun idle() = shadowOf(Looper.getMainLooper()).idle()

    companion object {
        fun media(address: String, type: Int, title: String? = null, lengthMs: Long = 0L): MediaWrapper =
            MLServiceLocator.getAbstractMediaWrapper(Uri.parse(address)).apply {
                this.type = type
                if (title != null) this.title = title
                length = lengthMs
            }

        /** What a station's stream says is on, written into the media as libVLC's metadata is. */
        fun MediaWrapper.says(song: String?) = ReflectionHelpers.setField(this, "mNowPlaying", song)

        /** A [type] without its constructor. */
        private fun <T> unmade(type: Class<T>): T {
            val unsafe = Class.forName("sun.misc.Unsafe")
            val the = unsafe.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
            return type.cast(unsafe.getMethod("allocateInstance", Class::class.java).invoke(the, type))!!
        }
    }
}
