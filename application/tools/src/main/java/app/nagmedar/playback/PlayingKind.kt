package app.nagmedar.playback

/**
 * 1.6.0: what plays, as far as buttons go: the one rule of the app's players (their buttons, the swipes) and of the
 * playback service ("next" of a headset, the notification, the widget).
 */
enum class PlayingKind {
    /** Music, and any file: shuffle, previous, next, repeat. Anything in a queue with other items too, a stream as well. */
    Track,

    /** A podcast's episode: its speed, back and forward by seconds, the sleep timer. */
    Episode,

    /** A station on the air: play and stop alone; there is nothing before it or after it. */
    Station;

    companion object {
        /**
         * [episode]: the audio of a podcast's episode, streamed or not; [live]: a stream without a length ([Companion.live]);
         * [radio]: what the Radio pages started; [others]: the queue holds other items beside it (the entries of a
         * station's own playlist are none). A length missing alone makes no station of a queue's item: the next track of a
         * folder on the network has none until it is open.
         */
        fun of(episode: Boolean, live: Boolean, radio: Boolean = false, others: Boolean = false): PlayingKind = when {
            episode -> Episode
            others -> Track
            radio || live -> Station
            else -> Track
        }

        /** An address played from the network (a station, a stream), not a file of this device. */
        fun isStream(scheme: String?): Boolean = scheme != null && scheme.lowercase() !in LOCAL

        /** On the air as far as is known: a stream with no length; a file of a share (SMB, FTP, NFS) only has not told its length yet. */
        fun live(lengthMs: Long, scheme: String?): Boolean = lengthMs <= 0L && isStream(scheme) && scheme?.lowercase() !in SHARES

        private val LOCAL = setOf("file", "content", "android.resource")
        private val SHARES = setOf("smb", "ftp", "ftps", "ftpes", "sftp", "nfs")
    }
}

/** What a press of pause comes to ([PauseRule]). */
enum class PausePress {
    /** Paused where it is. */
    Pauses,

    /** Stopped, but still there: play starts it again. */
    Stops,

    /** Nothing: it cannot be paused, and stopped it would lose its place. */
    Stays,
}

/**
 * 1.6.0: what pause does, the same for every surface that has it. Some stations cannot be paused, and the button did
 * nothing on them: what is on the air ([onAir]) has no place to lose, so it is stopped, and play starts it again.
 */
object PauseRule {
    fun of(pausable: Boolean, onAir: Boolean): PausePress = when {
        pausable -> PausePress.Pauses
        onAir -> PausePress.Stops
        else -> PausePress.Stays
    }
}
