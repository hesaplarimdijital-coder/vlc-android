package app.nagmedar.ui.podcast

import androidx.compose.runtime.Immutable
import app.nagmedar.data.DownloadState
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.data.PodcastFeedSummary
import app.nagmedar.ui.playback.PlayButton
import app.nagmedar.ui.playback.PlaybackRules
import java.util.Calendar

/** 1.6.0: the Podcasts page's two lists: the shows subscribed to, and the popular ones of a country. */
enum class PodcastTab {
    Subscriptions, Discover;

    companion object {
        /** The one the page opens on: Keşfet while nothing is subscribed to. */
        fun first(subscriptions: List<PodcastFeedSummary>): PodcastTab = if (subscriptions.isEmpty()) Discover else Subscriptions
    }
}

/** 1.6.0: a country's popular shows, as Keşfet has them. */
sealed interface ChartUi {
    data object Loading : ChartUi

    data class Ready(val shows: List<ChartShow>) : ChartUi

    data class Failed(val reason: SearchFailure) : ChartUi
}

/** 1.6.0: Keşfet: the popular shows of [country] (a storefront's code; [home] is the device's), of one [category] of theirs (its id) or of all. */
@Immutable
data class DiscoverUi(
    val country: String = ApplePodcasts.DEFAULT_COUNTRY,
    val home: String = country,
    val chart: ChartUi = ChartUi.Loading,
    val category: Int? = null,
)

/** What the search shows. */
sealed interface SearchUi {
    /** Nothing asked: the page's tab shows. */
    data object Idle : SearchUi

    data object Searching : SearchUi

    /** [hits] for [term]; 1.6.0: [searching], they stay while the search of what has been typed since is under way. */
    data class Found(val term: String, val hits: List<PodcastHit>, val searching: Boolean = false) : SearchUi

    data class Failed(val term: String, val reason: SearchFailure) : SearchUi
}

/** Why a search found nothing to show. */
enum class SearchFailure { Offline, Busy, Server }

/** One search result being subscribed to. */
sealed interface SubscribeUi {
    data object Working : SubscribeUi

    data class Failed(val failure: FeedFailure) : SubscribeUi
}

/** The "add by address" window: [working] while the feed is fetched; [failure] when it was not a feed. */
@Immutable
data class AddUi(val input: String = "", val working: Boolean = false, val failure: FeedFailure? = null)

/** An OPML import, from the file being read to the word on how it went. */
sealed interface ImportUi {
    data object Reading : ImportUi

    data class Running(val done: Int, val total: Int) : ImportUi

    data class Done(val summary: ImportSummary) : ImportUi

    /** The file is not a list of podcasts, or could not be read at all ([problem] null). */
    data class Unusable(val problem: OpmlProblem?) : ImportUi
}

/**
 * The podcast page: the show and its episodes (null while they are read). 1.6.0: a show not subscribed to has the same
 * page, with [preview]; [head] is the episode the page's own play button is about, [playing] the one the player has.
 * The page lists its [listing]: the episodes as [view] has them (null while they are worked out for the first time).
 */
@Immutable
data class PodcastPage(
    val summary: PodcastFeedSummary,
    val episodes: List<PodcastEpisode>?,
    val preview: PreviewUi? = null,
    val playing: PagePlaying? = null,
    val head: PodcastEpisode? = headEpisode(episodes.orEmpty(), playing?.episodeId),
    /** The episode whose play button was pressed and that the player is opening. */
    val startingId: Long? = null,
    val view: EpisodeView = EpisodeView(),
    val listing: EpisodeListing? = episodes?.let { EpisodeListing.of(it, view) },
) {
    /** It is [head] that is being opened. */
    val starting: Boolean get() = startingId != null && startingId == head?.id
}

/** 1.6.0: a page opened before "Abone ol" ([hit]: what the button subscribes to): how that goes ([subscribing]), why its feed could not be read ([failure]). */
@Immutable
data class PreviewUi(val hit: PodcastHit, val subscribing: SubscribeUi? = null, val failure: FeedFailure? = null)

/**
 * 1.6.0: the episode of the open page that the player has loaded: playing, or paused at [positionMs] (told only while it
 * is paused, so that a page following this does not follow every second of it).
 */
@Immutable
data class PagePlaying(val episodeId: Long, val playing: Boolean, val positionMs: Long = 0, val lengthMs: Long = 0) {
    fun listening() = Listening(positionMs, lengthMs, playing)
}

/**
 * 1.6.0: whether the place kept of an episode is where one counts as played: one heard to its end by a version before,
 * which took the mark away again, or marked unplayed since. A press starts it from its beginning
 * ([PlaybackRules.startMs]), so it is not one left in the middle, nor a new one.
 */
internal val PodcastEpisode.leftAtItsEnd: Boolean get() = PlaybackRules.isPlayed(positionMs, durationMs, outroSeconds = 0)

/**
 * 1.6.0: the episode a show's page offers with one button: the one the player has ([loaded]), else the one left in the
 * middle, the last listened to first ([heard]: ids in that order; those not in it after, the newest first), else the
 * newest. [episodes] are the newest first.
 */
internal fun headEpisode(episodes: List<PodcastEpisode>, loaded: Long? = null, heard: List<Long> = emptyList()): PodcastEpisode? {
    if (loaded != null) episodes.firstOrNull { it.id == loaded }?.let { return it }
    val left = episodes.filter { !it.leftAtItsEnd && PlaybackRules.playButton(it.positionMs, it.played, now = null, durationMs = it.durationMs) is PlayButton.Resume }
    return left.minByOrNull { episode -> heard.indexOf(episode.id).let { if (it < 0) Int.MAX_VALUE else it } } ?: episodes.firstOrNull()
}

/** S-1103: how an episode's download stands, for its buttons and rows. */
sealed interface DownloadUi {
    data object None : DownloadUi

    /** Waiting for the work to start (a network, a battery that is not low). */
    data object Queued : DownloadUi

    /** Being downloaded; [progress] null before the first bytes. */
    data class Running(val progress: DownloadProgress?) : DownloadUi

    data class Done(val bytes: Long) : DownloadUi

    /** The last try failed; the button says "Tekrar dene". */
    data object Failed : DownloadUi

    companion object {
        fun of(episode: PodcastEpisode, running: DownloadProgress?): DownloadUi = when (episode.downloadState) {
            DownloadState.QUEUED -> Queued
            DownloadState.RUNNING -> Running(running)
            DownloadState.DONE -> Done(episode.downloadBytes)
            DownloadState.FAILED -> Failed
            else -> None
        }
    }
}

/** S-1104, S-205: what an episode's chapters or transcript are: being read, there, missing, or out of reach for want of a network. */
sealed interface ExtraUi<out T> {
    data object Loading : ExtraUi<Nothing>

    data class Ready<T>(val value: T) : ExtraUi<T>

    data object None : ExtraUi<Nothing>

    data object Offline : ExtraUi<Nothing>
}

/** S-205: the episode that plays and where it is: what the detail screen's timeline, chapters and transcript follow. */
@Immutable
data class Listening(val positionMs: Long, val lengthMs: Long, val playing: Boolean)

/** S-205: everything an episode's page draws. [listening] is null unless the player has this very episode loaded. */
@Immutable
data class EpisodeDetailUi(
    val feed: PodcastFeed,
    val episode: PodcastEpisode,
    /** The show notes after sanitising; empty for an episode with none, and while they are read ([notesLoading]). */
    val notes: List<NoteBlock>,
    val chapters: ExtraUi<List<Chapter>>,
    val transcript: ExtraUi<Transcript>,
    val download: DownloadUi,
    val listening: Listening? = null,
    /** Its play button was pressed and the player is opening it: the button waits, as "Duraklat", until it plays. */
    val starting: Boolean = false,
    /** The seconds the skip back and skip forward buttons go. */
    val skipBackSeconds: Int = 15,
    val skipForwardSeconds: Int = 30,
    /** The device has no network: what is not downloaded cannot be played or read. */
    val offline: Boolean = false,
    /** 1.6.0: the feed has notes for it, and they are being read: their tab has its place already. */
    val notesLoading: Boolean = false,
) {
    /** 1.6.0: the episode of a show not subscribed to: it plays, and has no download, no played mark, no show's settings. */
    val preview: Boolean get() = episode.previewed
}

/** Everything the Podcasts screen draws. */
@Immutable
data class PodcastScreenModel(
    /** The subscriptions; null while they are read. */
    val subscriptions: List<PodcastFeedSummary>?,
    val query: String = "",
    val search: SearchUi = SearchUi.Idle,
    /** The results being subscribed to or refused, by [FeedUrl.key]. */
    val subscribing: Map<String, SubscribeUi> = emptyMap(),
    val page: PodcastPage? = null,
    val add: AddUi? = null,
    val importing: ImportUi? = null,
    /** S-205: the episode whose page is open (null for none); [episode] is its page, null while it is read. */
    val episodeId: Long? = null,
    val episode: EpisodeDetailUi? = null,
    /** S-1103: the downloads that are running, by episode id. */
    val downloads: Map<Long, DownloadProgress> = emptyMap(),
    /** S-1103, S-1104: the show whose settings window is open. */
    val showSettings: PodcastFeed? = null,
    /** 1.0.8: every subscription being read again on a pull ([PodcastActions.onRefresh]). */
    val refreshing: Boolean = false,
    /** 1.0.8: the show being read again on a pull on its page ([PodcastActions.onRefreshShow]). */
    val refreshingShow: Long? = null,
    /** 1.6.0: the tab chosen; null until one is: [shownTab]. */
    val tab: PodcastTab? = null,
    val discover: DiscoverUi = DiscoverUi(),
    /** 1.6.0: what stands over the subscriptions; null while it is read. */
    val shelves: PodcastShelves? = PodcastShelves(),
    /** 1.6.0: this year: a date of it is said without its year. */
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
) {
    /** 1.6.0: the tab the page shows; null while the subscriptions, which tell it, are read. */
    val shownTab: PodcastTab? get() = tab ?: subscriptions?.let(PodcastTab::first)

    /** 1.6.0: the shows of [chart][DiscoverUi.chart] and the results tell the open one by its address, by [FeedUrl.key]. */
    val openKeys: Set<String> = page?.summary?.feed?.addressKeys().orEmpty().toSet()

    /** The feeds subscribed to, by [FeedUrl.key]: each under the address it is stored at and the ones it was reached by. */
    val subscribedKeys: Set<String> = subscriptions.orEmpty().flatMapTo(HashSet()) { it.feed.addressKeys() }

    /** 1.0.8: whether [page]'s show is being read again: on its own pull, or with every subscription. */
    fun refreshingOf(page: PodcastPage): Boolean = refreshing || refreshingShow == page.summary.feed.id
}

/** What the screen asks of its owner; every one does nothing by default, so that previews and tests give only what they look at. */
class PodcastActions(
    val onQueryChange: (String) -> Unit = {},
    val onSearch: () -> Unit = {},
    val onClearSearch: () -> Unit = {},
    val onSubscribe: (PodcastHit) -> Unit = {},
    val onOpen: (Long) -> Unit = {},
    /** 1.6.0: a directory's show opened: its subscription's page, else its page before "Abone ol". */
    val onOpenShow: (PodcastHit) -> Unit = {},
    val onClosePage: () -> Unit = {},
    val onUnsubscribe: (Long) -> Unit = {},
    val onCopy: (String) -> Unit = {},
    val onSetPlayed: (Long, Boolean) -> Unit = { _, _ -> },
    val onAdd: () -> Unit = {},
    val onAddSubmit: (String) -> Unit = {},
    val onAddDismiss: () -> Unit = {},
    val onImport: () -> Unit = {},
    val onImportDismiss: () -> Unit = {},
    val onExport: () -> Unit = {},
    val onOpenLink: (String) -> Unit = {},
    /** S-205: the episode's page, and back from it. */
    val onOpenEpisode: (Long) -> Unit = {},
    val onCloseEpisode: () -> Unit = {},
    /** S-205: play or pause the episode that is loaded, else start it. 1.6.0: every episode's play button, a row's too. */
    val onTogglePlay: (PodcastFeed, PodcastEpisode) -> Unit = { _, _ -> },
    /** S-205: play the episode from [ms] (a chapter, a line of the transcript). */
    val onPlayAt: (PodcastFeed, PodcastEpisode, Long) -> Unit = { _, _, _ -> },
    /** S-205: the timeline's seek, to [ms] of the episode that plays. */
    val onSeekTo: (Long) -> Unit = {},
    /** S-1104: skip by the given milliseconds (negative back), and to the next or previous chapter. */
    val onSkip: (Long) -> Unit = {},
    val onStepChapter: (Boolean) -> Unit = {},
    /** S-1103: download, stop a download, delete a downloaded file. */
    val onDownload: (Long) -> Unit = {},
    val onCancelDownload: (Long) -> Unit = {},
    val onDeleteDownload: (Long) -> Unit = {},
    val onShare: (PodcastFeed, PodcastEpisode) -> Unit = { _, _ -> },
    /** S-205: the chapters or the transcript asked for again after the network failed. */
    val onRetryExtras: () -> Unit = {},
    /** S-1103, S-1104: the show's settings window, and what it changes. */
    val onShowSettings: (Long) -> Unit = {},
    val onDismissShowSettings: () -> Unit = {},
    val onSetNotify: (Long, Boolean) -> Unit = { _, _ -> },
    val onSetAutoDownload: (Long, Boolean, Int) -> Unit = { _, _, _ -> },
    val onSetKeepLatest: (Long, Int) -> Unit = { _, _ -> },
    val onSetPlayback: (Long, Float, Int, Int) -> Unit = { _, _, _, _ -> },
    /** S-1104: the show's volume boost ([VolumeBoost]). */
    val onSetVolumeBoost: (Long, Int) -> Unit = { _, _ -> },
    /** 1.0.8 (Desktop Kit 2.8.0): a finger pulled the subscriptions down: every one read again now. */
    val onRefresh: () -> Unit = {},
    /** 1.0.8: a finger pulled a show's page down: the show read again now; 1.6.0: also after its feed could not be read. */
    val onRefreshShow: (Long) -> Unit = {},
    /** 1.6.0: Abonelikler or Keşfet; the search, if any, is over. */
    val onTab: (PodcastTab) -> Unit = {},
    /** 1.6.0: Keşfet's country (a storefront's code) and category (null for all), and its shows asked for again. */
    val onCountry: (String) -> Unit = {},
    val onCategory: (Int?) -> Unit = {},
    val onRetryChart: () -> Unit = {},
    /** 1.6.0: which of the open show's episodes are listed, in which order (the oldest first), and the words looked for (null closes the search). */
    val onEpisodeFilter: (EpisodeFilter) -> Unit = {},
    val onEpisodeOrder: (Boolean) -> Unit = {},
    val onEpisodeQuery: (String?) -> Unit = {},
    /** 1.6.0: an episode of the shelves opened: the page of its show (the first id) with the episode's own over it. */
    val onOpenShelved: (Long, Long) -> Unit = { _, _ -> },
)
