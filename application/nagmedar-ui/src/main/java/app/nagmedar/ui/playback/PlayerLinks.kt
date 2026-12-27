package app.nagmedar.ui.playback

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.podcast.PodcastCenter
import app.nagmedar.ui.shell.Destination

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

    /** Whether it is the playing episode's own page that was asked for ("Bölüm notları"), over its show's. */
    private var notes = false

    /** Where the episode asked for plays from, until the Podcasts take it ([takeEpisode]). */
    private var episode: String? = null

    fun openShow() {
        notes = false
        show = true
    }

    /** The player of what plays in a window wide enough for pages beside it: an episode's show, else Müzik's panel ([showPanel]). */
    fun openWide(page: Destination?, showPanel: () -> Unit) {
        if (page == Destination.Podcasts) openShow() else showPanel()
    }

    fun openEpisode() {
        notes = true
        show = true
    }

    /**
     * The feed's address of a show not subscribed to, whose page the Podcasts are to open ([openShowPage]) and take
     * ([showAddressTaken]).
     */
    var showAddress: String? by mutableStateOf(null)
        private set

    /**
     * The one place that opens the playing episode's show ([PlayingShows]), once the shell is going to the Podcasts: a
     * subscription's page as a notification's tap does, another's by its feed's address.
     */
    internal fun openShowPage(location: String?) {
        val show = PlayingShows.of(location)
        episode = location.takeIf { notes }
        when {
            show != null && show.feedId <= 0 -> showAddress = show.address
            show != null -> PodcastCenter.requestOpen(show.feedId)
            // left by an earlier run: the observer has looked its show up
            else -> PodcastCenter.playing.value?.let { PodcastCenter.requestOpen(it.feedId) } ?: takeEpisode()
        }
    }

    internal fun showAddressTaken(address: String) {
        if (showAddress == address) showAddress = null
    }

    /** The address of the episode whose page is to open over the show's; null: the show's alone was asked for. */
    internal fun takeEpisode(): String? = episode.also { episode = null }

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

/** 1.6.0: a playing episode's show: its row's id (0 or less: not subscribed to) and its feed's address. */
data class PlayingShow(val feedId: Long, val address: String)

/**
 * 1.6.0: the shows of the episodes handed to the player, by the episode's address (as [app.nagmedar.ui.podcast.EpisodeAddresses]
 * has their lengths): known as they start, of a show not subscribed to as well. The last [KEPT] are kept.
 */
object PlayingShows {
    private const val KEPT = 64

    private val known = object : LinkedHashMap<String, PlayingShow>(KEPT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PlayingShow>?): Boolean = size > KEPT
    }

    @Synchronized
    fun started(location: String, feed: PodcastFeed) {
        known[location] = PlayingShow(feed.id, feed.feedUrl)
    }

    @Synchronized
    fun of(location: String?): PlayingShow? = location?.let { known[it] }
}
