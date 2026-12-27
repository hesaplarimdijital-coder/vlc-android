package app.nagmedar.ui.podcast

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import app.nagmedar.data.DownloadState
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.data.PodcastFeedSummary
import app.nagmedar.data.leftAtItsEnd
import app.nagmedar.ui.auto.CarPodcasts
import app.nagmedar.ui.playback.PlaybackRules
import app.nagmedar.ui.search.foldForSearch

// 1.6.0: the lists of episodes the Podcasts page draws: a show's, narrowed and turned round, and the two shelves over
// the subscriptions.

/** 1.6.0: which of a show's episodes its page lists. */
enum class EpisodeFilter {
    All, Unplayed, Downloaded;

    fun takes(episode: PodcastEpisode): Boolean = when (this) {
        All -> true
        Unplayed -> !episode.played && !episode.leftAtItsEnd
        Downloaded -> episode.downloadState == DownloadState.DONE
    }
}

/** 1.6.0: how a show's page lists its episodes: which, the oldest first or the newest, and the words looked for; [query] null: the search is closed. */
@Immutable
data class EpisodeView(val filter: EpisodeFilter = EpisodeFilter.All, val oldestFirst: Boolean = false, val query: String? = null) {
    /** Whether the search is open: the page gives its room to it. */
    val searching: Boolean get() = query != null

    /** Every episode, as they come from Room: nothing to work out. */
    val plain: Boolean get() = filter == EpisodeFilter.All && !oldestFirst && query.isNullOrBlank()
}

/**
 * 1.6.0: a show's [episodes] as [view] has them. A show has up to 5,000: [of] is run off the main thread
 * ([PodcastController]), and two listings are told apart by what they are, not by comparing their rows (no data class).
 */
@Immutable
class EpisodeListing(val view: EpisodeView, val episodes: List<PodcastEpisode>) {
    companion object {
        /** [rows], the newest first, as [view] has them; every word looked for is in the title, in any order, as the app's searches fold them. */
        fun of(rows: List<PodcastEpisode>, view: EpisodeView): EpisodeListing {
            if (view.plain) return EpisodeListing(view, rows)
            val words = foldForSearch(view.query.orEmpty()).split(' ').filter { it.isNotBlank() }
            val kept = rows.filter { row ->
                view.filter.takes(row) && (words.isEmpty() || foldForSearch(row.title).let { title -> words.all(title::contains) })
            }
            return EpisodeListing(view, if (view.oldestFirst) kept.asReversed() else kept)
        }
    }
}

/** 1.6.0: the shows whose episodes are listed the oldest first, by the addresses a feed goes by ([addressKeys]): remembered per show ([ShowOrderStore] in the app). */
interface ShowOrders {
    fun oldestFirst(keys: Collection<String>): Boolean

    fun write(keys: Collection<String>, oldestFirst: Boolean)

    /** Remembered as long as this is kept: without the app's preferences (tests of other things). */
    class InMemory : ShowOrders {
        private val oldest = HashSet<String>()

        @Synchronized
        override fun oldestFirst(keys: Collection<String>) = keys.any(oldest::contains)

        @Synchronized
        override fun write(keys: Collection<String>, oldestFirst: Boolean) {
            if (oldestFirst) oldest += keys else oldest -= keys.toSet()
        }
    }
}

/** [ShowOrders] in preferences of its own (no column of Room's; not in the backup, as the subscriptions are not). Read and written off the main thread. */
class ShowOrderStore(context: Context) : ShowOrders {
    private val prefs: SharedPreferences by lazy { context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    override fun oldestFirst(keys: Collection<String>): Boolean = oldest().let { kept -> keys.any(kept::contains) }

    override fun write(keys: Collection<String>, oldestFirst: Boolean) = synchronized(LOCK) {
        val before = oldest()
        val next = if (oldestFirst) before + keys else before - keys.toSet()
        if (next != before) prefs.edit().putStringSet(KEY, next).apply()
    }

    private fun oldest(): Set<String> = prefs.getStringSet(KEY, null).orEmpty().toSet()

    private companion object {
        const val PREFS = "nagmedar_podcast_orders"
        const val KEY = "oldest_first"
        val LOCK = Any()
    }
}

/** 1.6.0: an episode on a shelf over the subscriptions, with its show. */
@Immutable
data class ShelfEpisode(val feed: PodcastFeed, val episode: PodcastEpisode)

/**
 * 1.6.0: what stands over the subscriptions: "Devam et", the episodes left in the middle, the one listened to last first,
 * and "Yeni bölümler", the new ones, the newest first. [playing]: which of them the player has; [startingId]: the one
 * it is opening.
 */
@Immutable
data class PodcastShelves(
    val continuing: List<ShelfEpisode> = emptyList(),
    val fresh: List<ShelfEpisode> = emptyList(),
    val playing: PagePlaying? = null,
    val startingId: Long? = null,
) {
    val isEmpty: Boolean get() = continuing.isEmpty() && fresh.isEmpty()

    companion object {
        /** The cards of "Devam et". */
        const val MAX_CONTINUING = 10

        /** The new episodes asked for, as many as Android Auto lists. */
        const val MAX_FRESH = 100

        /**
         * The episodes left in the middle, in Android Auto's order ([CarPodcasts.continuing]; [heard]: as they were last
         * listened to), at most [MAX_CONTINUING]: those with a place to resume from, as a card says "Devam et".
         */
        fun continuing(inProgress: List<PodcastEpisode>, heard: List<Long>): List<PodcastEpisode> =
            CarPodcasts.continuing(inProgress.filter { it.positionMs >= PlaybackRules.RESUME_MIN_MS }, heard) { null }.take(MAX_CONTINUING)

        /** The shelves of the shows subscribed to; a new episode that is on the first shelf is not on the second as well, nor one heard to its end ([leftAtItsEnd]). */
        fun of(shows: List<PodcastFeedSummary>, continuing: List<PodcastEpisode>, fresh: List<PodcastEpisode>): PodcastShelves {
            val feeds = shows.associate { it.feed.id to it.feed }
            val begun = continuing.mapTo(HashSet()) { it.id }
            fun List<PodcastEpisode>.shelf() = mapNotNull { row -> feeds[row.feedId]?.let { ShelfEpisode(it, row) } }
            return PodcastShelves(continuing.shelf(), fresh.filter { it.id !in begun && !it.leftAtItsEnd }.shelf())
        }
    }
}
