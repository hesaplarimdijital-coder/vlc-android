package app.nagmedar.ui.playback

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 1.6.0: what a player asks the shell to open besides music (that is [app.nagmedar.ui.music.MusicLinks]): the page of the
 * show whose episode plays, a playlist by its name. The shell closes the phone's player and goes there; a playlist's
 * request stays for the page, which opens the list and takes it.
 */
object PlayerLinks {
    /** The playing episode's show was asked for; the shell takes it. */
    var show by mutableStateOf(false)
        private set

    /** The playlist asked for, and not opened yet. */
    var playlist: String? by mutableStateOf(null)
        private set

    fun openShow() {
        show = true
    }

    fun openPlaylist(name: String) {
        playlist = name
    }

    internal fun showTaken() {
        show = false
    }

    internal fun playlistTaken(name: String) {
        if (playlist == name) playlist = null
    }
}
