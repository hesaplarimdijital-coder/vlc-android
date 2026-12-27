package app.nagmedar.playback

/**
 * Playback engines behind the one PlaybackService and media session (ADR-05):
 * libVLC for video, streams, radio and podcasts, and the Nağmedar audio engine for the local
 * music library (ADR-06, MVP2).
 */
enum class EngineId { LibVlc, NagmedarAudio }

/** What an engine needs to know to decide whether it can play an item. */
data class EngineMedia(
    val uri: String,
    val isAudio: Boolean,
    /** file:// or content:// on this device, as opposed to network streams. */
    val isLocal: Boolean,
    val mimeType: String? = null,
)

/**
 * Transport contract shared by both engines. It is the subset of the classic PlayerController
 * that PlaylistManager uses to drive playback, so the libVLC player implements it as is.
 */
interface PlaybackEngine {
    val engineId: EngineId

    /** Whether this engine plays [media]. */
    fun canPlay(media: EngineMedia): Boolean

    /** Whether the playing item can be seeked, and paused. */
    val seekable: Boolean
    val pausable: Boolean

    fun play()

    /** Pauses; false when the media cannot be paused. */
    fun pause(): Boolean

    fun stop()

    fun isPlaying(): Boolean

    fun isPaused(): Boolean

    /** 1.6.0: the engine itself plays now, whatever the app's state says. */
    val sounds: Boolean get() = isPlaying()

    fun setTime(time: Long, fast: Boolean = false)

    fun getCurrentTime(): Long

    fun getLength(): Long

    fun getRate(): Float

    fun setRate(rate: Float, save: Boolean)

    fun getVolume(): Int

    fun setVolume(volume: Int): Int

    fun release()
}

/**
 * Chooses the engine for an item: the first engine that accepts it, [default] (the last one,
 * libVLC, which accepts everything) otherwise.
 */
class EngineRouter(internal val engines: List<PlaybackEngine>, val default: PlaybackEngine = engines.last()) {

    init {
        require(engines.isNotEmpty()) { "at least one engine" }
    }

    fun engineFor(media: EngineMedia): PlaybackEngine = engines.firstOrNull { it.canPlay(media) } ?: default
}

/**
 * Keeps the current engine for the playback service. Switching engines between items stops the
 * previous one and carries volume and rate over; the service, its media session and the
 * notification stay the same object, so controllers (lock screen, Bluetooth, Android Auto)
 * never see the switch.
 */
class EngineHost(private val router: EngineRouter, private val onEngineChanged: (from: EngineId, to: EngineId) -> Unit = { _, _ -> }) {

    var current: PlaybackEngine = router.default
        private set

    fun prepareFor(media: EngineMedia): PlaybackEngine {
        val next = router.engineFor(media)
        if (next !== current) {
            val previous = current
            val volume = previous.getVolume()
            val rate = previous.getRate()
            previous.stop()
            next.setVolume(volume)
            next.setRate(rate, false)
            current = next
            onEngineChanged(previous.engineId, next.engineId)
        }
        return current
    }

    /** 1.6.0: a pause silences every engine that sounds: any but the current one, which plays though it should not, here (stopped where it cannot be paused). */
    fun pauseOthers() {
        router.engines.forEach { if (it !== current && it.sounds && !it.pause()) it.stop() }
    }
}

/**
 * What Previous does, the same for both engines and every surface (the bars, the keys, the
 * notification, the media session, the widget): a press restarts the track playing; the track
 * before plays when the press comes within [WINDOW_MS] of the track's start or of the last
 * restart, when the item cannot be seeked, or when [force]d. Without a track before, it restarts.
 */
object PreviousRule {
    /** VLC's PREVIOUS_LIMIT_DELAY, as the media session's own (Media3's maxSeekToPreviousPosition). */
    const val WINDOW_MS = 3_000L

    /** True: to the track before; false: to the start of this one. [sinceRestartMs] null: no restart before. */
    fun goesBack(force: Boolean, hasPrevious: Boolean, seekable: Boolean, timeMs: Long, sinceRestartMs: Long?): Boolean {
        if (!hasPrevious) return false
        if (force || !seekable) return true
        if (sinceRestartMs != null && sinceRestartMs in 0 until WINDOW_MS) return true
        return timeMs in 0 until WINDOW_MS
    }
}

/** What a press of Next comes to ([NextRule]). */
enum class NextPress {
    /** To the next item of the queue. */
    Goes,

    /** Forward in the podcast episode that plays, as its own button: [SessionButtons.EPISODE_FORWARD_S]. */
    Forward,

    /** Nothing: what plays goes on. */
    Stays,
}

/**
 * 1.6.0 (the owner's finding Y1): what Next does, the same for every surface that has it (the bars, the keys, a headset,
 * the notification, the media session, Android Auto, the widget, remote access). It never stops what plays: with nothing
 * after it, music goes on as it was, a station always does, and a podcast episode goes
 * [SessionButtons.EPISODE_FORWARD_S] on, as the button in Next's place does, but never past its end ([SkipRule]).
 */
object NextRule {
    /**
     * [kind]: what plays, by the players' own rule. [hasNext]: something follows, itself again when the queue of one
     * repeats ([itself]): an episode would lose its place by that and a stream (not [seekable]) its sound for a moment,
     * so neither starts over.
     */
    fun of(kind: PlayingKind, hasNext: Boolean, itself: Boolean, seekable: Boolean, timeMs: Long, lengthMs: Long): NextPress = when {
        kind == PlayingKind.Station -> NextPress.Stays
        hasNext && !(itself && (kind == PlayingKind.Episode || !seekable)) -> NextPress.Goes
        kind == PlayingKind.Episode && seekable && SkipRule.target(timeMs, SessionButtons.EPISODE_FORWARD_S * 1_000L, lengthMs) != null -> NextPress.Forward
        else -> NextPress.Stays
    }
}
