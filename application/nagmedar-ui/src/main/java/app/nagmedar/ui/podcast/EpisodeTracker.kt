package app.nagmedar.ui.podcast

import app.nagmedar.data.PodcastDao
import app.nagmedar.ui.playback.PlaybackRules

/** S-1104: what the show of the playing episode asks of its playback. */
data class EpisodeContext(
    val episodeId: Long,
    val feedId: Long,
    val speed: Float,
    val introSeconds: Int,
    val outroSeconds: Int,
    val positionMs: Long,
    val played: Boolean,
    val durationMs: Long,
    /** The show's volume boost ([VolumeBoost]): the observer applies it, the tracker does not look at it. */
    val volumeBoost: Int = VolumeBoost.OFF,
)

/** S-1104: what [EpisodeTracker] asks the playback service and the database to do. */
sealed interface TrackerCommand {
    data class SetRate(val rate: Float) : TrackerCommand

    data class SeekTo(val ms: Long) : TrackerCommand

    /**
     * The place reached. [played]: true marks the episode played too, false takes the mark away; 1.6.0: null leaves it as
     * it is, which every save does that has nothing new to say of it ([save] writes it).
     */
    data class SavePosition(val episodeId: Long, val positionMs: Long, val played: Boolean? = null) : TrackerCommand

    /** The speed the listener chose: the show's from now on. */
    data class SaveSpeed(val feedId: Long, val speed: Float) : TrackerCommand

    /** The outro began: the next episode, or stop when there is none. */
    data object Finish : TrackerCommand
}

/** 1.6.0: [command] in Room: the place, and the played mark only when the command has a word on it. Off the main thread. */
internal fun PodcastDao.save(command: TrackerCommand.SavePosition) {
    val played = command.played
    if (played == null) savePositionOnly(command.episodeId, command.positionMs) else savePosition(command.episodeId, command.positionMs, played)
}

/**
 * S-1104: follows the media the playback service plays, a look at a time, and says what a podcast episode
 * needs: its show's speed once it has started, the intro skipped (or the place it was left found) when it was
 * not started at the right place, the place saved every few seconds and whenever it pauses, stops or changes,
 * the episode marked played in its last 5 % or its outro, and the next one started when the outro begins. 1.6.0: the
 * mark is made once and stays: a played episode loses it when it is started again from its beginning (a repeat of it by
 * the player is no such start), and one marked in this playback also when the listener goes back out of its last part (a
 * look at the end is no hearing of it); what the listener marks meanwhile is left alone. A
 * speed the listener sets while it plays becomes the show's. It holds no clock and no service: the caller gives
 * the facts of each look and does what comes back, so every rule is tested.
 */
class EpisodeTracker {
    private var location: String? = null
    private var context: EpisodeContext? = null
    private var startedAt = 0L
    private var applied = false
    private var desiredRate = 1f
    private var lastRate = 1f
    private var reapplied = 0
    private var lastSavedAt = 0L
    private var lastTime = 0L
    private var lastLength = 0L
    private var wasPlaying = false
    private var markedPlayed = false

    /** 1.6.0: a played episode was started again: the next save takes its mark away. */
    private var startedAgain = false

    /** 1.6.0: it was started again in this playback: played before, it is not so now. */
    private var begunAgain = false

    /** 1.6.0: the mark was given in this playback, to an episode that had none. */
    private var given = false

    /** 1.6.0: the place last saved; null before the first save. */
    private var savedAt: Long? = null
    private var finished = false
    private var reopening = false

    /**
     * One look. [location] is what the service plays (null for nothing); [context] the episode that is, once
     * known (null for a media that is no episode, or not yet asked); [timeMs], [lengthMs], [playing] and [rate]
     * its state; [nowMs] the clock. The commands come back in the order they are done.
     */
    fun sample(location: String?, context: EpisodeContext?, timeMs: Long, lengthMs: Long, playing: Boolean, rate: Float, nowMs: Long): List<TrackerCommand> {
        val out = ArrayList<TrackerCommand>(2)
        if (location != this.location) {
            leave(out)
            this.location = location
            this.context = null
            startedAt = nowMs
            applied = false
            reapplied = 0
            lastSavedAt = nowMs
            lastTime = 0
            lastLength = 0
            wasPlaying = false
            markedPlayed = false
            startedAgain = false
            begunAgain = false
            given = false
            savedAt = null
            finished = false
            reopening = false
        }
        val held = this.context
        if (held == null) {
            this.context = context
        } else if (context != null && context.episodeId != held.episodeId) {
            // 1.6.0: its show was unsubscribed from and is back (or subscribed to again): its rows are new ones
            this.context = context
            markedPlayed = false
            given = false
            savedAt = null
        }
        val episode = this.context ?: return out
        if (reopening) return reopenedLook(timeMs, lengthMs, playing, rate, nowMs, out)
        // nothing is decided before it plays at a time: a media being opened says 0 a moment (the one before it
        // stopping resets the time), and a seek to the place it was opened at would only open the stream again
        if (lengthMs <= 0 || location == null || (!applied && (!playing || timeMs <= 0))) {
            wasPlaying = playing
            return out
        }
        if (!applied) {
            applied = true
            startedAt = nowMs
            lastSavedAt = nowMs
            desiredRate = PlaybackRules.clampSpeed(episode.speed)
            lastRate = desiredRate
            if (!PlaybackRules.sameSpeed(rate, desiredRate)) out += TrackerCommand.SetRate(desiredRate)
            // started from the beginning by something that knew nothing of the show: the intro skipped, the place found
            val start = PlaybackRules.startMs(episode.positionMs, episode.played, lengthMs, episode.introSeconds, episode.outroSeconds)
            if (timeMs < PlaybackRules.RESUME_MIN_MS && start - timeMs > PlaybackRules.RESUME_MIN_MS) out += TrackerCommand.SeekTo(start)
            if (episode.played && atTheBeginning(episode, timeMs, lengthMs)) startAgain()
            wasPlaying = playing
            lastTime = timeMs
            lastLength = lengthMs
            return out
        }
        // the player went back to 0 after the end of the media: that is not a place to keep
        if (timeMs == 0L && !playing && lastTime > PlaybackRules.RESUME_MIN_MS) {
            wasPlaying = false
            return out
        }
        val atBeginning = atTheBeginning(episode, timeMs, lengthMs)
        // at its beginning after its very end (or its outro): it is the player that repeats it
        val repeated = atBeginning && (finished || lastLength - lastTime <= REPEAT_MS)
        val wentBack = given && PlaybackRules.isPlayed(lastTime, lastLength, episode.outroSeconds) && !PlaybackRules.isPlayed(timeMs, lengthMs, episode.outroSeconds)
        val fromItsBeginning = playing && (markedPlayed || context?.played == true) && atBeginning && !atTheBeginning(episode, lastTime, lengthMs)
        if (!repeated && (wentBack || fromItsBeginning)) startAgain()
        if (!markedPlayed) given = begunAgain || !(context ?: episode).played
        lastTime = timeMs
        lastLength = lengthMs
        followRate(episode, rate, nowMs, out)
        if (playing && !finished) {
            val outro = PlaybackRules.outroStartMs(lengthMs, episode.outroSeconds)
            if (outro != null && timeMs >= outro) {
                finished = true
                out += save(episode, timeMs, played = true)
                out += TrackerCommand.Finish
                wasPlaying = playing
                return out
            }
        }
        val played = !markedPlayed && PlaybackRules.isPlayed(timeMs, lengthMs, episode.outroSeconds)
        val due = playing && nowMs - lastSavedAt >= SAVE_EVERY_MS
        val paused = wasPlaying && !playing
        if (played || due || paused) {
            out += save(episode, timeMs, played)
            lastSavedAt = nowMs
        }
        wasPlaying = playing
        return out
    }

    /**
     * 1.6.0: whether an episode at [timeMs] has just been started from its beginning (after the show's intro): the first
     * look at it may come some seconds late, more of them at a high speed.
     */
    private fun atTheBeginning(episode: EpisodeContext, timeMs: Long, lengthMs: Long): Boolean {
        val begin = PlaybackRules.startMs(0, played = true, lengthMs, episode.introSeconds, episode.outroSeconds)
        return timeMs < begin + BEGINNING_MS && !PlaybackRules.isPlayed(timeMs, lengthMs, episode.outroSeconds)
    }

    private fun startAgain() {
        startedAgain = true
        begunAgain = true
        markedPlayed = false
    }

    /** The save of [timeMs]: the mark is given once ([played], reached now) or taken away once ([startedAgain]), else left alone. */
    private fun save(episode: EpisodeContext, timeMs: Long, played: Boolean): TrackerCommand.SavePosition {
        val mark = if (played && !markedPlayed) true else if (startedAgain) false else null
        if (played) markedPlayed = true
        startedAgain = false
        savedAt = timeMs
        return TrackerCommand.SavePosition(episode.episodeId, timeMs, mark)
    }

    /**
     * The episode is opened again where its stream dropped ([DropoutRecovery]): until it plays there nothing is saved
     * (the place it reached stays the one to keep), and its show's speed is set again once it does, the player having
     * opened it at normal speed.
     */
    fun reopened(nowMs: Long) {
        if (context == null || !applied) return
        reopening = true
        startedAt = nowMs
        reapplied = 0
    }

    private fun reopenedLook(timeMs: Long, lengthMs: Long, playing: Boolean, rate: Float, nowMs: Long, out: MutableList<TrackerCommand>): List<TrackerCommand> {
        if (lengthMs <= 0 || !playing || timeMs <= 0) return out
        reopening = false
        startedAt = nowMs
        lastSavedAt = nowMs
        if (!PlaybackRules.sameSpeed(rate, desiredRate)) out += TrackerCommand.SetRate(desiredRate)
        lastRate = desiredRate
        wasPlaying = true
        lastTime = timeMs
        lastLength = lengthMs
        return out
    }

    /** The service is going: the place of the episode that was playing. */
    fun end(): List<TrackerCommand> {
        val out = ArrayList<TrackerCommand>(1)
        leave(out)
        location = null
        context = null
        return out
    }

    private fun followRate(episode: EpisodeContext, rate: Float, nowMs: Long, out: MutableList<TrackerCommand>) {
        if (PlaybackRules.sameSpeed(rate, lastRate)) return
        // the player resets the speed to normal as a media starts: the show's speed goes back, a few times at most
        if (nowMs - startedAt < GRACE_MS && PlaybackRules.sameSpeed(rate, 1f) && reapplied < MAX_REAPPLY) {
            reapplied++
            out += TrackerCommand.SetRate(desiredRate)
            return
        }
        val chosen = PlaybackRules.clampSpeed(rate)
        desiredRate = chosen
        lastRate = rate
        out += TrackerCommand.SaveSpeed(episode.feedId, chosen)
    }

    /**
     * The episode that was playing is left: where it got to, played when it went far enough. 1.6.0: nothing when that is
     * said already: marked unplayed while it was paused at its end, it has no place any more, and gets none back.
     */
    private fun leave(out: MutableList<TrackerCommand>) {
        val episode = context ?: return
        if (!applied || lastLength <= 0) return
        val played = PlaybackRules.isPlayed(lastTime, lastLength, episode.outroSeconds)
        if (lastTime == savedAt && !startedAgain && (markedPlayed || !played)) return
        out += save(episode, lastTime, played)
    }

    companion object {
        /** The place is saved this often while an episode plays. */
        const val SAVE_EVERY_MS = 5_000L

        /** For this long after an episode starts, a speed reset to normal is the player's, not the listener's. */
        const val GRACE_MS = 8_000L
        private const val MAX_REAPPLY = 3

        /** 1.6.0: so near its beginning a played episode was started again: the slowest look (4 s) at the highest speed, and some. */
        const val BEGINNING_MS = 15_000L

        /** 1.6.0: so near its end the last look before an episode ends may be, a second at the highest speed, and some. */
        const val REPEAT_MS = 10_000L
    }
}
