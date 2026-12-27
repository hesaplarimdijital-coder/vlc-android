package app.nagmedar.playback

import kotlin.math.abs

/**
 * 1.6.0: where back and forward by seconds go, the same for every surface (a podcast's buttons, the keys, a headset, the
 * notification, Android Auto, the widget, remote access). Forward never ends what plays, and nothing is sought before
 * the length is known: a place past it is, to libVLC, the end.
 */
object SkipRule {
    /** Forward stops this short of the end: closer, what plays would be over at once. */
    const val END_MS = 1_000L

    /**
     * The place [byMs] on from [fromMs] (back when negative) in a media of [lengthMs]; null: the press does nothing.
     * [endMs]: where it is over for the listener, before its end where its show's outro is skipped.
     */
    fun target(fromMs: Long, byMs: Long, lengthMs: Long, endMs: Long = lengthMs): Long? = when {
        lengthMs <= 0L -> null
        byMs < 0L -> (fromMs + byMs).coerceIn(0L, lengthMs)
        else -> (fromMs + byMs).takeIf { it <= minOf(endMs, lengthMs) - END_MS }
    }
}

/**
 * 1.6.0: quick presses add up. A stream says where it is only once its seek is done and it plays again; until then, and
 * whatever old place it still reports meanwhile, the next press counts from where the last one went.
 */
class SkipChain {
    private var location: String? = null
    private var before = 0L
    private var target = 0L
    private var pressedAt = 0L

    /** Where a press at [nowMs] (a monotonic clock) counts from: the player says [timeMs] of [location], playing at [rate] (0: paused). */
    fun from(location: String, timeMs: Long, nowMs: Long, rate: Float = 1f): Long {
        val waited = nowMs - pressedAt
        if (location != this.location || waited !in 0L..HOLD_MS) return timeMs
        val played = (waited * rate).toLong()
        return if (seekPending(timeMs, played)) target else timeMs
    }

    /**
     * Whether [timeMs], [played] after the press, is still the old place's, going on or standing still while the stream
     * buffers, rather than the new one's. A place that is neither (what plays was started over) is taken as it is.
     */
    private fun seekPending(timeMs: Long, played: Long): Boolean {
        val old = away(timeMs, before, played)
        val new = away(timeMs, target, played)
        if (old > SLACK_MS) return false
        return if (old == new) abs(timeMs - before) < abs(timeMs - target) else old < new
    }

    /** How far [timeMs] is from what a clock that was at [start] can show [played] later. */
    private fun away(timeMs: Long, start: Long, played: Long): Long = maxOf(start - timeMs, timeMs - (start + played), 0L)

    /** A press at [nowMs] went to [targetMs]; the player said [timeMs]. */
    fun went(location: String, timeMs: Long, targetMs: Long, nowMs: Long) {
        this.location = location
        before = timeMs
        target = targetMs
        pressedAt = nowMs
    }

    /** The place was set some other way: the next press counts from what the player says. */
    fun clear() {
        location = null
    }

    companion object {
        /** After this long the player's own word counts again: the stream did not take the seek. */
        const val HOLD_MS = 10_000L

        /** libVLC tells its time in steps of about a second. */
        private const val SLACK_MS = 2_000L
    }
}
