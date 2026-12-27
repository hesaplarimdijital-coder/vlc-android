package org.videolan.vlc.media

import androidx.annotation.MainThread
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

/**
 * Nağmedar's podcast episodes (S-1104) follow their show's own resume rule (where they were left, or after the show's
 * intro), set by the player that starts them: VLC's classic "resume playback" setting (ask, always, never) does not
 * apply to them, and its dialog never shows before one. Kept by the new interface's module, which this one does not
 * see, whose observer of the playback service ([PlaybackObserver]) sets [owner] while the service lives.
 */
fun interface ResumeOwner {
    /** Whether the media at [location] is an episode of a subscribed show. Called off the main thread. */
    fun ownsResume(location: String): Boolean
}

/**
 * A show's volume boost (S-1104) is the engine's volume raised above the listener's: [restore] puts it back. The playlist
 * calls it before any other media starts, so that nothing but the episode ever plays boosted. While a boost holds the
 * engine, the volume the user sees and sets is still their own ([listenerVolume], [engineVolume]): the boosted one is
 * never kept as theirs.
 */
fun interface VolumeRestorer {
    /** Gives the engines the volume the listener set. Called on the main thread; cheap when nothing is boosted. */
    fun restore()

    /** The listener's own volume while the engine plays at [engine]: without the boost, while one holds it. */
    fun listenerVolume(engine: Int): Int = engine

    /** The listener sets [volume]: the engine's volume for it, raised by the boost that holds it now (which goes on over [volume]). */
    fun engineVolume(volume: Int): Int = volume
}

/**
 * libVLC ends a stream, or fails on it, when its connection drops (the network lost, Wi-Fi handed over to mobile data)
 * as it does at the media's real end. The guard, kept by the new interface's podcast observer, tells one from the other
 * for the media it knows (podcast episodes, live streams such as radio): when it [takesOver], the playlist neither takes
 * the media as ended nor goes on, and the guard opens it again where it was ([PlaylistManager.reopenCurrent]). A stream
 * that stalls it stops itself ([PlaylistManager.dropStalled]). Called on the main thread; never blocks.
 */
interface DropoutGuard {
    /** libVLC ended ([error] false) or failed on the media at [location], last at [timeMs] of [lengthMs] (0: unknown). */
    fun takesOver(location: String, timeMs: Long, lengthMs: Long, error: Boolean): Boolean

    /** The playlist stops: a media waiting to be opened again is left. */
    fun stopped()

    /**
     * Whether an opening again is pending: libVLC stopped on the media, which is not opened yet. The playlist then shows
     * it playing or paused as it was ([DropoutHold]); a pause makes it open paused, a stop leaves it.
     */
    val reopenPending: Boolean

    /**
     * Whether the service holds on for the media: an opening again pending, or opened and not playing on yet (not
     * while it is paused). The service stays in the foreground, the Wi-Fi awake.
     */
    val recovering: Boolean

    /** 1.6.0: the live stream at [location] is stopped by the listener's pause: opened again when they play ([playRequested]). */
    fun park(location: String): Boolean = false

    /** The listener plays while an opening is [reopenPending]: one given up while it was paused is opened now. */
    fun playRequested() {}
}

/**
 * 1.6.0: what Nağmedar's Radio pages started: the address of their last station's stream. The service asks it whether what
 * plays is a station, as the app's players do ([PlaybackService.playingKind]).
 */
object RadioHook {
    @Volatile
    var station: String? = null
}

object ResumeHook {
    @Volatile
    var owner: ResumeOwner? = null

    @Volatile
    var volume: VolumeRestorer? = null

    @Volatile
    var dropout: DropoutGuard? = null

    /**
     * 1.6.0: where the episode at a location, of a length in ms, is over because its show's outro is skipped; null where
     * it is not. A skip forward stops short of it ([PlaybackService.skip]). Main thread; never blocks.
     */
    @Volatile
    var outroStart: ((String, Long) -> Long?)? = null

    private val halts = LinkedHashMap<String, Int>()
    private var haltCount = 0

    /** libVLC's playback of the media at [location] ended, failed or was stopped. */
    @Synchronized
    fun halted(location: String) {
        halts.remove(location)
        halts[location] = ++haltCount
        if (halts.size > KEPT_HALTS) halts.remove(halts.keys.first())
    }

    /** A number that grows each time the media at [location] halts ([halted]); 0 before the first. */
    @Synchronized
    fun haltStamp(location: String): Int = halts[location] ?: 0

    private const val KEPT_HALTS = 8

    private val changing = AtomicInteger()

    /** Another media is being started: the volume is given back first, and no boost is applied until [mediaChanged]. */
    fun mediaChanging() {
        changing.incrementAndGet()
        volume?.restore()
    }

    fun mediaChanged() {
        if (changing.decrementAndGet() < 0) changing.set(0)
    }

    /** Whether a media is being started now. */
    val switching: Boolean get() = changing.get() > 0
}

/**
 * 1.0: whether the media at a location is a podcast episode, as [ResumeHook.owner] says: asked off the main thread once
 * per location and kept, so that the session's buttons (an episode's 15 s back and 30 s forward) are chosen on the main
 * thread without a query. Until the answer comes the media counts as none; [changed] is called on the main thread when it
 * turns out to be one. No answer (no owner yet) is asked again next time.
 */
class EpisodeLookup(
    private val scope: CoroutineScope,
    private val ask: (String) -> Boolean? = { location -> ResumeHook.owner?.ownsResume(location) },
    private val changed: () -> Unit,
) {
    private val known = object : LinkedHashMap<String, Boolean>(KEPT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean = size > KEPT
    }
    private val asking = HashSet<String>()

    /** Whether [location] is an episode, as far as is known now. Main thread. */
    @MainThread
    fun isEpisode(location: String?): Boolean {
        if (location == null) return false
        known[location]?.let { return it }
        if (asking.add(location)) scope.launch(Dispatchers.IO) {
            val answer = try {
                ask(location)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            withContext(Dispatchers.Main) {
                asking.remove(location)
                if (answer != null) {
                    known[location] = answer
                    if (answer) changed()
                }
            }
        }
        return false
    }

    private companion object {
        const val KEPT = 32
    }
}
