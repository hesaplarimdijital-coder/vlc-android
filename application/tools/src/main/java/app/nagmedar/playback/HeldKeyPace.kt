package app.nagmedar.playback

/**
 * 1.6.0: the pace of a held seek key. Its presses add up ([SkipChain]), and a held key repeats twenty times a second and
 * more: it steps [STEP_MS] apart at the least, while every press of its own counts.
 */
class HeldKeyPace {
    private var steppedAt = 0L

    /** Whether a key-down at [timeMs] steps; [repeatCount]: 0 for a press, more for what the held key sends after it. */
    fun steps(repeatCount: Int, timeMs: Long): Boolean {
        if (repeatCount > 0 && timeMs - steppedAt in 0 until STEP_MS) return false
        steppedAt = timeMs
        return true
    }

    companion object {
        const val STEP_MS = 250L
    }
}
