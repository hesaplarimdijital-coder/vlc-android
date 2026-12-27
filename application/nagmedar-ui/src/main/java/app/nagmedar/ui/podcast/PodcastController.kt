package app.nagmedar.ui.podcast

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.data.PodcastFeedSummary
import app.nagmedar.ui.R
import app.nagmedar.ui.components.UndoBarState
import app.nagmedar.ui.input.ShortcutId
import app.nagmedar.ui.input.ShortcutRegistry
import app.nagmedar.ui.playback.PlaybackRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException
import java.util.Locale
import org.videolan.tools.Notices

/**
 * S-1102: the OPML import that is running or has just finished, kept apart from the screen: leaving the
 * Podcasts screen neither stops the import nor loses its summary, which is there when the screen is back.
 */
class ImportTracker {
    val state = MutableStateFlow<ImportUi?>(null)

    internal var job: Job? = null
}

/**
 * S-1103, S-1104, S-205: what the episode pages need beside the repository: the download queue and its progress, the
 * chapters and transcripts, the player's controls, and Settings › Podcasts. Without them (tests of other things)
 * downloads do nothing, chapters and transcripts are missing, and nothing plays.
 */
class EpisodeServices(
    val downloads: DownloadManager? = null,
    val extras: EpisodeExtras? = null,
    val control: EpisodeControl = NoEpisodeControl,
    val progress: StateFlow<Map<Long, DownloadProgress>> = MutableStateFlow(emptyMap()),
    val settings: () -> PodcastSettings = { PodcastSettings() },
    /** Heard when the subscriptions change from none to some or back: the refresh job is scheduled or cancelled. */
    val onSubscribed: (Boolean) -> Unit = {},
    /**
     * 1.0.8: a round over every subscription, the periodic job's ([PodcastRefresher]), for a pull on the list; none
     * without it. Null when a round is running already (the app's, [refreshing]).
     */
    val refreshAll: (suspend () -> RefreshReport?)? = null,
    /** 1.0.8: a round over the subscriptions is running, the app's (a pull's or the periodic job's). */
    val refreshing: StateFlow<Boolean> = MutableStateFlow(false),
    /** 1.6.0: the episodes in the order they were last listened to ([ListenedEpisodes]): which one a show's page goes on with. */
    val heard: () -> List<Long> = { emptyList() },
    /** 1.6.0: the shows listed the oldest episode first; asked for by name, as one left out would be forgotten with the page. */
    val orders: ShowOrders,
)

/**
 * S-1101, S-1102: what the Podcasts screen is doing: the subscriptions, the search and its results,
 * the podcast page that is open, the "add by address" window and an OPML import in progress. It
 * keeps them as Compose state ([model]) and does the work through the [repository] and [search],
 * on [scope]; the screen only draws [model] and calls back.
 *
 * 1.6.0: and what is not subscribed to, through [discovery]: Keşfet's popular shows of [chartCountry], and a show's page
 * before "Abone ol" ([FeedPreview]): opened from a result, a popular show or a pasted address, its episodes play, and
 * nothing of it is written to Room; subscribed to, the page stays open and is the subscription's.
 *
 * [undo] (when the shell has an undo bar) brings back a subscription taken away and takes back one
 * just made. What must not stop when the screen is left (a subscription once asked for, the undo, the import, the
 * export, the unsubscribing and the played marks) runs on [background], which outlives it (the app's scope in the app);
 * what only matters while the screen is there (the search, the page) runs on [scope], and cancelling it cancels the
 * network call under it.
 */
@Stable
class PodcastController(
    private val repository: PodcastRepository,
    private val search: PodcastSearch,
    private val scope: CoroutineScope,
    private val context: Context,
    private val undo: UndoBarState?,
    private val background: CoroutineScope = scope,
    private val imports: ImportTracker = ImportTracker(),
    private val services: EpisodeServices = EpisodeServices(orders = ShowOrders.InMemory()),
    private val discovery: PodcastDiscovery,
    private val chartCountry: ChartCountry,
    /** The tab the screen was left on; null for the one the subscriptions tell ([PodcastTab.first]). */
    firstTab: PodcastTab? = null,
    /** How long typing pauses before what is typed is searched for: iTunes answers some twenty requests a minute. */
    private val typingMs: Long = TYPING_MS,
    private val player: EpisodePlayer,
) {
    private val res get() = context.resources

    private var subscriptions by mutableStateOf<List<PodcastFeedSummary>?>(null)
    private var query by mutableStateOf("")
    private var found by mutableStateOf<SearchUi>(SearchUi.Idle)
    private val subscribing = mutableStateMapOf<String, SubscribeUi>()
    private var openId by mutableStateOf<Long?>(null)
    private var episodes by mutableStateOf<List<PodcastEpisode>?>(null)
    private var add by mutableStateOf<AddUi?>(null)
    private var importing by mutableStateOf<ImportUi?>(imports.state.value)
    private var openEpisodeId by mutableStateOf<Long?>(null)
    private var episodeRow by mutableStateOf<PodcastEpisode?>(null)
    private var notes by mutableStateOf<List<NoteBlock>>(emptyList())
    private var notesLoading by mutableStateOf(false)
    private var chapters by mutableStateOf<ExtraUi<List<Chapter>>>(ExtraUi.Loading)
    private var transcript by mutableStateOf<ExtraUi<Transcript>>(ExtraUi.Loading)
    private var settingsFeedId by mutableStateOf<Long?>(null)
    private var downloadProgress by mutableStateOf<Map<Long, DownloadProgress>>(emptyMap())
    private var listeningState by mutableStateOf<Listening?>(null)
    private var startingId by mutableStateOf<Long?>(null)
    private val startWait = StartWait()
    private var settingsNow by mutableStateOf(services.settings())
    private var episodeJob: Job? = null
    private var extrasJob: Job? = null

    /** 1.0.8 (Desktop Kit 2.8.0's pull to refresh): every subscription, or one show, being read again on a pull. */
    private var refreshingAll by mutableStateOf(false)
    private var refreshingShows by mutableStateOf<Set<Long>>(emptySet())

    /** 1.6.0: the page of a show not subscribed to, while it is the one open; [openId] is null then. */
    private var preview by mutableStateOf<FeedPreview?>(null)

    /** 1.6.0: the subscription made from a page opened before it, and that page: "Geri al" goes back to it. */
    private var subscribedFrom: Pair<Long, FeedPreview>? = null

    /** 1.6.0: the subscription a "Geri al" is taking away: Room may list it a moment more, and it is no page's any longer. */
    private var takenBack: Long? = null

    /** 1.6.0: where the episode plays from whose page a player asked for ([openOver]), until its show's episodes are there. */
    private var askedEpisode: String? = null

    /** 1.6.0: the page's own play button: its episode, and the page's episode the player has. */
    private var head by mutableStateOf<PodcastEpisode?>(null)
    private var playing by mutableStateOf<PagePlaying?>(null)
    private var heard: List<Long> = emptyList()
    private val pageLook = PlayerLook()
    private var startingRow: PodcastEpisode? = null

    /** 1.6.0: how the open page lists its episodes, and the list that came of it; worked out by [relist]. */
    private var view by mutableStateOf(EpisodeView())
    private var listing by mutableStateOf<EpisodeListing?>(null)
    private var listingJob: Job? = null

    /** 1.6.0: the shelves over the subscriptions; null until Room has answered for both. */
    private var continuing by mutableStateOf<List<PodcastEpisode>?>(null)
    private var fresh by mutableStateOf<List<PodcastEpisode>?>(null)
    private var shelfPlaying by mutableStateOf<PagePlaying?>(null)
    private val shelved: PodcastShelves? by derivedStateOf {
        val left = continuing
        val new = fresh
        if (left == null || new == null) null else PodcastShelves.of(subscriptions.orEmpty(), left, new)
    }
    private val shelfLook = PlayerLook()
    private val freshLook = PlayerLook()

    private var tab by mutableStateOf(firstTab)
    private var discover by mutableStateOf(DiscoverUi(country = ""))
    private var chartJob: Job? = null

    private var searchJob: Job? = null
    private var typingJob: Job? = null
    private var pageJob: Job? = null

    /** Counts the "add" windows opened and the addresses sent: only the latest one's subscription speaks in the window. */
    private var addTurn = 0

    val model: PodcastScreenModel
        get() {
            val list = subscriptions
            val open = preview
            val page = if (open != null) {
                PodcastPage(open.summary, open.episodes, PreviewUi(open.hit, subscribing[FeedUrl.key(open.hit.feedUrl)], open.failure), playing, head, startingId, view, listing)
            } else {
                openId?.let { id -> list?.firstOrNull { it.feed.id == id } }?.let { PodcastPage(it, episodes, null, playing, head, startingId, view, listing) }
            }
            val row = episodeRow
            val feed = row?.let { r -> open?.feed?.takeIf { it.id == r.feedId } ?: list?.firstOrNull { it.feed.id == r.feedId }?.feed }
            val detail = if (row != null && feed != null) {
                val chapterState = chapters
                val transcriptState = transcript
                EpisodeDetailUi(
                    feed = feed,
                    episode = row,
                    notes = notes,
                    chapters = chapterState,
                    transcript = transcriptState,
                    download = DownloadUi.of(row, downloadProgress[row.id]),
                    listening = listeningState,
                    starting = startingId == row.id,
                    skipBackSeconds = settingsNow.skipBackSeconds,
                    skipForwardSeconds = settingsNow.skipForwardSeconds,
                    offline = chapterState is ExtraUi.Offline || transcriptState is ExtraUi.Offline,
                    notesLoading = notesLoading,
                )
            } else {
                null
            }
            val shown = settingsFeedId?.let { id -> list?.firstOrNull { it.feed.id == id }?.feed }
            return PodcastScreenModel(
                list, query, found, subscribing.toMap(), page, add, importing, openEpisodeId, detail, downloadProgress, shown,
                refreshing = refreshingAll, refreshingShow = page?.summary?.feed?.id?.takeIf { it in refreshingShows }, tab = tab, discover = discover,
                shelves = shelved?.copy(playing = shelfPlaying, startingId = startingId),
            )
        }

    /** 1.6.0: the tab on show, kept by the screen for when it is opened again. */
    val shownTab: PodcastTab? get() = tab

    /** The place of the playing episode, read apart from [model] so that only the pages that draw it follow it. */
    fun listening(): Listening? = listeningState

    /** Follows the subscriptions, the downloads and the player in Room and the services until cancelled. */
    suspend fun follow() = coroutineScope {
        launch { imports.state.collect { importing = it } }
        // 1.0.8: the app's round, whoever started it: a screen opened again shows it too
        launch { services.refreshing.collect { refreshingAll = it } }
        launch { services.progress.collect { downloadProgress = it } }
        // 1.6.0: the shelves. The place of the episode that plays is saved every few seconds, so both are asked for as often:
        // the order they were listened to in is read then too, and the new ones are taken only when they are others
        launch { repository.inProgress().map { rows -> PodcastShelves.continuing(rows, services.heard()) }.distinctUntilChanged().flowOn(Dispatchers.IO).collect { continuing = it } }
        launch { repository.fresh().distinctUntilChanged().flowOn(Dispatchers.IO).collect { fresh = it } }
        launch {
            // the place of the episode whose page is open: a look a few times a second, only while one is
            while (true) {
                val row = episodeRow
                val now = row?.let { services.control.listening(it) }
                listeningState = now
                // 1.6.0: an episode started from the show's page is waited for too, whatever episode's page is beside it
                startingRow?.let { opened -> followStart(opened, if (opened.id == row?.id) now else services.control.listening(opened)) }
                lookAtPlayer()
                delay(LISTENING_MS)
            }
        }
        if (tab == PodcastTab.Discover) loadChart()
        var had: Boolean? = null
        repository.subscriptions().collect { list ->
            subscriptions = list
            endAdding()
            preview?.let { open -> ownerOf(open.keys)?.let { turnSubscribed(open, it.feed.id) } }
            if (tab == null) {
                tab = PodcastTab.first(list)
                if (tab == PodcastTab.Discover) loadChart()
            }
            val any = list.isNotEmpty()
            if (had != any) {
                had = any
                services.onSubscribed(any)
            }
        }
    }

    /** The subscription that goes by one of the addresses [keys]; not one being taken back. */
    private fun ownerOf(keys: Set<String>): PodcastFeedSummary? =
        subscriptions?.firstOrNull { summary -> summary.feed.id != takenBack && summary.feed.addressKeys().any { it in keys } }

    /**
     * A result is "Ekleniyor…" until it is in the list, then "Abone": never "Abone ol" for a moment in between. 1.6.0: so is
     * an open page, until it is the subscription's ([turnSubscribed]).
     */
    private fun endAdding() {
        val turning = preview?.keys.orEmpty()
        subscriptions.orEmpty().forEach { summary ->
            summary.feed.addressKeys().forEach { if (it !in turning && subscribing[it] == SubscribeUi.Working) subscribing.remove(it) }
        }
    }

    // ------------------------------------------------------------ search

    /**
     * What is typed is searched for once the typing pauses ([typingMs]), from [SEARCH_LETTERS] letters on (1.6.0; Enter
     * searches at once, and for less). An address put in whole (pasted) opens its show's page; one being typed waits for
     * Enter, as half of it is an address too. Pasted over another, it may differ from it in a few letters alone: some
     * letters that take the place of others at once (no key does that) open the page too, once the typing pauses.
     */
    fun onQueryChange(text: String) {
        val before = query.trim()
        query = text
        typingJob?.cancel()
        val term = text.trim()
        when {
            term.isEmpty() -> clearSearch()
            looksLikeAddress(term) -> {
                val (gone, come) = replaced(before, term)
                when {
                    come >= PASTED_LETTERS -> openTyped(term)
                    gone > 0 && come >= REPLACED_LETTERS -> typingJob = scope.launch {
                        delay(typingMs)
                        openTyped(term)
                    }
                }
            }
            term.length < SEARCH_LETTERS || term == (found as? SearchUi.Found)?.takeIf { !it.searching }?.term -> Unit
            else -> typingJob = scope.launch {
                delay(typingMs)
                search(term)
            }
        }
    }

    /** How many letters of [before] went and how many of [after] came, where the two differ. */
    private fun replaced(before: String, after: String): Pair<Int, Int> {
        val start = before.commonPrefixWith(after).length
        val end = before.drop(start).commonSuffixWith(after.drop(start)).length
        return before.length - start - end to after.length - start - end
    }

    fun clearSearch() {
        typingJob?.cancel()
        searchJob?.cancel()
        searchJob = null
        query = ""
        found = SearchUi.Idle
    }

    /** Searches at once for what is typed; an address typed there opens its show's page. */
    fun runSearch() {
        typingJob?.cancel()
        val term = query.trim()
        if (term.isEmpty()) return
        if (looksLikeAddress(term)) openTyped(term) else search(term)
    }

    private fun search(term: String) {
        searchJob?.cancel()
        // what is on show stays until the answer: the list does not blink with every pause
        found = (found as? SearchUi.Found)?.takeIf { it.hits.isNotEmpty() }?.copy(searching = true) ?: SearchUi.Searching
        searchJob = scope.launch {
            found = try {
                SearchUi.Found(term, search.search(term))
            } catch (e: DirectoryFailure) {
                SearchUi.Failed(term, e.reason())
            }
        }
    }

    private fun DirectoryFailure.reason(): SearchFailure = when (this) {
        is DirectoryFailure.Offline -> SearchFailure.Offline
        is DirectoryFailure.Busy -> SearchFailure.Busy
        is DirectoryFailure.Server -> SearchFailure.Server
    }

    /** "https://…", "feed:…", or (1.6.0) a host and a path without a scheme, as some apps copy them: "anchor.fm/s/1/podcast/rss". */
    private fun looksLikeAddress(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        return (ADDRESS_PREFIXES.any { lower.startsWith(it) } || HOST_AND_PATH.containsMatchIn(lower)) && FeedUrl.normalize(text) != null
    }

    // ------------------------------------------------------------ the tabs, Keşfet

    /** Abonelikler or Keşfet chosen: a search on show is over. */
    fun onTab(chosen: PodcastTab) {
        if (found != SearchUi.Idle || query.isNotEmpty()) clearSearch()
        tab = chosen
        if (chosen == PodcastTab.Discover) loadChart()
    }

    fun onCountry(country: String) {
        if (country == discover.country) return
        chartCountry.write(country)
        discover = DiscoverUi(country, discover.home)
        loadChart()
    }

    fun onCategory(category: Int?) {
        discover = discover.copy(category = category)
    }

    /**
     * The popular shows of the country, asked for when Keşfet opens (kept some hours: [PodcastDiscovery]). Those last
     * known are on show meanwhile, and stay when the directory cannot answer, or answers with none; without any the page
     * says why.
     */
    fun loadChart() {
        chartJob?.cancel()
        chartJob = scope.launch {
            if (discover.chart !is ChartUi.Ready) {
                val country = withContext(Dispatchers.IO) { chartCountry.read() }
                discover = DiscoverUi(country, withContext(Dispatchers.IO) { chartCountry.home }, category = discover.category)
                discovery.lastChart(country)?.let { discover = discover.copy(chart = ChartUi.Ready(it)) }
            }
            var failure = SearchFailure.Server
            val shows = try {
                discovery.chart(discover.country)
            } catch (e: DirectoryFailure) {
                failure = e.reason()
                emptyList()
            }
            val chart = if (shows.isNotEmpty()) ChartUi.Ready(shows) else (discover.chart as? ChartUi.Ready) ?: ChartUi.Failed(failure)
            discover = discover.copy(
                chart = chart,
                category = discover.category?.takeIf { id -> (chart as? ChartUi.Ready)?.shows.orEmpty().any { show -> show.genres.any { it.id == id } } },
            )
        }
    }

    // ------------------------------------------------------------ subscribing

    /**
     * One tap on a search result: subscribes; the result says "Abone" when it is done, or why it could not be. Once asked
     * for, the subscription is made even if the screen goes meanwhile.
     */
    fun subscribe(hit: PodcastHit) {
        val key = FeedUrl.key(hit.feedUrl)
        if (subscribing[key] == SubscribeUi.Working) return
        subscribing[key] = SubscribeUi.Working
        // from the show's page: the feed it has read is the one kept
        val open = preview?.takeIf { key in it.keys }
        background.launch {
            when (val result = repository.subscribe(open?.address ?: hit.feedUrl, hit, read = open?.read)) {
                // "Working" ends with the subscriptions' next word, which has it ([follow])
                is SubscribeResult.Added -> announce(result.feed)
                is SubscribeResult.Already -> {
                    subscribing.remove(key)
                    say(res.getString(R.string.nag_pod_already, result.feed.title))
                    open(result.feed.id)
                }
                is SubscribeResult.Failed -> subscribing[key] = SubscribeUi.Failed(result.failure)
            }
        }
    }

    /**
     * Subscribes to the address typed in the "add" window; the window stays with the reason when it is no feed. 1.0.1:
     * once sent, the subscription is made or refused even if the window is closed or the screen goes meanwhile (it runs
     * on [background]; closing the window used to cancel it after the feed was read, and nothing was saved): the window,
     * while it is still the one that sent it, closes onto the show's page or says why; a closed one's refusal is said in
     * a notice, its subscription in the undo bar.
     */
    fun submitAddress(text: String) {
        val turn = ++addTurn
        add = AddUi(text, working = true)
        background.launch {
            val result = repository.subscribe(text)
            val shown = addTurn == turn && add != null
            when (result) {
                is SubscribeResult.Added -> {
                    announce(result.feed)
                    if (shown) {
                        add = null
                        open(result.feed.id)
                    }
                }
                is SubscribeResult.Already -> {
                    say(res.getString(R.string.nag_pod_already, result.feed.title))
                    if (shown) {
                        add = null
                        open(result.feed.id)
                    }
                }
                is SubscribeResult.Failed -> if (shown) add = AddUi(text, failure = result.failure) else say(result.failure.describe(res), long = true)
            }
        }
    }

    fun openAdd() {
        addTurn++
        add = AddUi()
    }

    /** Closes the "add" window; a subscription it sent goes on and says how it went. */
    fun dismissAdd() {
        addTurn++
        add = null
    }

    /** "X eklendi · Geri al": the undo takes the subscription away again. */
    private fun announce(feed: PodcastFeed) {
        val text = res.getString(R.string.nag_pod_subscribed_to, feed.title)
        if (undo == null) {
            say(text)
        } else {
            undo.show(text, res.getString(R.string.nag_sc_undo), ShortcutRegistry.chordLabel(ShortcutId.Undo, res)) {
                takenBack = feed.id
                // 1.6.0: its page, opened before it was subscribed to, is that page again; its feed is read now if that was
                // cut short by the subscription
                subscribedFrom?.takeIf { (id, _) -> id == feed.id && openId == id }?.let { (_, page) ->
                    show(page, view.copy(filter = EpisodeFilter.All))
                    if (page.episodes == null) readPreview(again = false)
                }
                background.launch { repository.unsubscribe(feed.id) }
            }
        }
    }

    /** Takes the subscription away; the undo bar puts it back with its episodes. */
    fun unsubscribe(feedId: Long) {
        background.launch {
            val gone = repository.unsubscribe(feedId) ?: return@launch
            if (openId == feedId) closePage()
            val text = res.getString(R.string.nag_pod_unsubscribed, gone.feed.title)
            if (undo == null) {
                say(text)
            } else {
                undo.show(text, res.getString(R.string.nag_sc_undo), ShortcutRegistry.chordLabel(ShortcutId.Undo, res)) {
                    background.launch { repository.resubscribe(gone) }
                }
            }
        }
    }

    // ------------------------------------------------------------ the podcast page

    fun open(feedId: Long) {
        if (openId == feedId) return
        leavePage()
        openId = feedId
        val feed = subscriptions?.firstOrNull { it.feed.id == feedId }?.feed
        pageJob = scope.launch {
            recallOrder(feed ?: repository.feed(feedId).first())
            repository.episodes(feedId).collect { showEpisodes(it) }
        }
    }

    /** 1.6.0: an episode of the shelves: its show's page, and its own over it (beside it in a wide window): Back goes to the show. */
    fun openShelved(feedId: Long, episodeId: Long) {
        open(feedId)
        openEpisode(episodeId)
    }

    // ------------------------------------------------------------ 1.6.0: how the page lists its episodes

    /** The order [feed]'s episodes were last listed in, before the first of them is shown. */
    private suspend fun recallOrder(feed: PodcastFeed?) {
        val keys = feed?.addressKeys() ?: return
        val oldestFirst = withContext(Dispatchers.IO) { services.orders.oldestFirst(keys) }
        view = view.copy(oldestFirst = oldestFirst)
    }

    /**
     * The page's list again, after its episodes or its [view] changed: off the main thread (a show has up to 5,000
     * episodes), the one before on show meanwhile; as they are they need no work and are there at once.
     */
    private fun relist() {
        listingJob?.cancel()
        val rows = pageEpisodes()
        val asked = view
        if (rows == null || asked.plain) {
            listing = rows?.let { EpisodeListing.of(it, asked) }
            return
        }
        listingJob = scope.launch { listing = withContext(Dispatchers.Default) { EpisodeListing.of(rows, asked) } }
    }

    fun filterEpisodes(filter: EpisodeFilter) = look(view.copy(filter = filter))

    /** The order is the show's from now on; before "Abone ol" it is the open page's alone, and the subscription's once there is one. */
    fun orderEpisodes(oldestFirst: Boolean) {
        look(view.copy(oldestFirst = oldestFirst))
        val feed = subscriptions?.firstOrNull { it.feed.id == openId }?.feed ?: return
        keepOrder(feed, oldestFirst)
    }

    /** What is looked for in the titles; null closes the search. */
    fun searchEpisodes(query: String?) = look(view.copy(query = query))

    private fun look(next: EpisodeView) {
        if (next == view) return
        view = next
        relist()
    }

    private fun keepOrder(feed: PodcastFeed, oldestFirst: Boolean) {
        background.launch(Dispatchers.IO) { services.orders.write(feed.addressKeys(), oldestFirst) }
    }

    /**
     * 1.6.0: a show of a directory (a result, a popular one) chosen: its subscription's page, else its page before
     * "Abone ol": its cover and name at once, its episodes once its feed is read.
     */
    fun openShow(hit: PodcastHit) = openPreview(FeedPreview.of(hit))

    /** 1.6.0: the page of the show at an address typed or pasted in the search field, which it leaves once the feed is read. */
    private fun openTyped(address: String) {
        found = SearchUi.Idle
        searchJob?.cancel()
        openAddress(address)
    }

    /** The page of the show at [address], or its subscription's: a player's link too, which leaves a search as it is. */
    internal fun openAddress(address: String) {
        FeedPreview.at(address)?.let(::openPreview)
    }

    /**
     * 1.6.0: what a player asked for, its show's page just opened: the page of the episode it plays from [location] over
     * it, as soon as the show's episodes are there; null: the show's page alone.
     */
    internal fun openOver(location: String?) {
        askedEpisode = location
        if (location == null) closeEpisode() else openAsked()
    }

    private fun openAsked() {
        val location = askedEpisode ?: return
        pageEpisodes()?.firstOrNull { it.playsFrom(location) }?.let { openEpisode(it.id) }
    }

    private fun openPreview(show: FeedPreview) {
        val subscribed = ownerOf(show.keys)
        if (subscribed != null) {
            if (query.trim() == show.address) clearSearch()
            open(subscribed.feed.id)
            return
        }
        // the same show tapped again (its page beside the list)
        if (preview?.let { it.failure == null && it.keys.any(show.keys::contains) } == true) return
        show(show)
        readPreview(again = false)
    }

    private fun show(page: FeedPreview, listed: EpisodeView = EpisodeView()) {
        leavePage()
        preview = page
        view = listed
        chooseHead()
        relist()
    }

    /** Reads the feed of the page open before "Abone ol"; [again]: from the network whatever is kept (a pull, "Yeniden dene"). */
    private fun readPreview(again: Boolean) {
        val asked = preview?.copy(failure = null) ?: return
        preview = asked
        pageJob?.cancel()
        pageJob = scope.launch {
            if (asked.episodes != null) refreshingShows += asked.feed.id
            try {
                val read = discovery.feed(asked.address, again)
                if (query.trim() == asked.address) clearSearch()
                // subscribed to already, under the address it has moved to
                val owner = ownerOf(read.keys)
                if (owner != null) {
                    val wanted = askedEpisode
                    open(owner.feed.id)
                    if (wanted != null) openOver(wanted)
                    return@launch
                }
                val heardNow = withContext(Dispatchers.IO) { services.heard() }
                val page = withContext(Dispatchers.Default) { asked.with(read) }
                // subscribed to before, and listed the oldest first
                if (asked.episodes == null) recallOrder(page.feed)
                preview = page
                heard = heardNow
                chooseHead()
                relist()
                openAsked()
            } catch (e: FeedFailure) {
                if (asked.episodes == null) preview = asked.copy(failure = e) else Notices.show(context, R.string.nag_pod_refresh_show_failed, error = true)
            } finally {
                refreshingShows -= asked.feed.id
            }
        }
    }

    /**
     * 1.6.0: the show whose page is open has become the subscription [feedId] (its "Abone ol", the window, an import):
     * the page stays as it is and goes on as the subscription's, once its episodes are there to take the place of the
     * ones shown; so does an episode's page over it. An episode of it that plays keeps its place from here on.
     */
    private fun turnSubscribed(from: FeedPreview, feedId: Long) {
        pageJob?.cancel()
        pageJob = scope.launch {
            repository.episodes(feedId).collect { rows ->
                if (preview == null) {
                    showEpisodes(rows)
                    return@collect
                }
                val at = services.control.loaded()?.let { location -> rows.firstOrNull { it.playsFrom(location) } }
                    ?.let { row -> services.control.listening(row)?.let { row.id to it.positionMs } }
                if (at != null && at.second >= PlaybackRules.RESUME_MIN_MS) background.launch { repository.setPosition(at.first, at.second) }
                val heardNow = withContext(Dispatchers.IO) { services.heard() }
                val shown = episodeRow?.let { old -> rows.firstOrNull { it.guid == old.guid } }
                // the list in the same order, with the subscription's rows from the first moment
                val asked = view
                val listed = withContext(Dispatchers.Default) { EpisodeListing.of(rows, asked) }
                heard = heardNow
                episodes = rows
                openId = feedId
                listingJob?.cancel()
                listing = listed
                if (shown == null) {
                    closeEpisode()
                } else {
                    openEpisodeId = shown.id
                    episodeRow = shown
                    startWait.clear()
                    startingId = null
                    startingRow = null
                    episodeJob?.cancel()
                    episodeJob = scope.launch { repository.episode(shown.id).collect { episodeRow = it } }
                }
                subscribedFrom = feedId to from
                preview = null
                endAdding()
                if (view != asked) relist()
                subscriptions?.firstOrNull { it.feed.id == feedId }?.let { keepOrder(it.feed, view.oldestFirst) }
                lookAtPlayer()
                chooseHead()
                openAsked()
            }
        }
    }

    /** The open subscription's episodes as Room has them now, and the page's play button with them. */
    private suspend fun showEpisodes(rows: List<PodcastEpisode>) {
        heard = withContext(Dispatchers.IO) { services.heard() }
        episodes = rows
        chooseHead()
        relist()
        openAsked()
    }

    private fun pageEpisodes(): List<PodcastEpisode>? = preview.let { if (it != null) it.episodes else episodes }

    private fun chooseHead() {
        head = headEpisode(pageEpisodes().orEmpty(), playing?.episodeId, heard)
    }

    /**
     * One look at whether the player has an episode of the open page: its play button is about that one, and pauses it.
     * And whether it has one of the shelves': its card or row pauses it.
     */
    private fun lookAtPlayer() {
        val location = services.control.loaded()
        shelfPlaying = shelfLook.at(location, continuing) ?: freshLook.at(location, fresh)
        val next = pageLook.at(location, pageEpisodes())
        if (next == playing) return
        val another = next?.episodeId != playing?.episodeId
        playing = next
        if (another) chooseHead()
    }

    /** Which episode of a list the player has; looked for again only when the list or what is loaded is another. */
    private inner class PlayerLook {
        private var rows: List<PodcastEpisode>? = null
        private var location: String? = null
        private var row: PodcastEpisode? = null

        fun at(loaded: String?, list: List<PodcastEpisode>?): PagePlaying? {
            if (list !== rows || loaded != location) {
                rows = list
                location = loaded
                row = if (loaded == null) null else list?.firstOrNull { it.playsFrom(loaded) }
            }
            val found = row ?: return null
            val now = services.control.listening(found) ?: return null
            return if (now.playing) PagePlaying(found.id, playing = true) else PagePlaying(found.id, playing = false, now.positionMs, now.lengthMs)
        }
    }

    private fun leavePage() {
        closeEpisode()
        settingsFeedId = null
        pageJob?.cancel()
        pageJob = null
        openId = null
        episodes = null
        listingJob?.cancel()
        listing = null
        view = EpisodeView()
        preview = null
        endAdding()
        askedEpisode = null
        subscribedFrom = null
        playing = null
        head = null
    }

    fun closePage() = leavePage()

    // ------------------------------------------------------------ an episode's page

    /** The page of [episodeId]: its row followed in Room, its show notes read, its chapters and transcript asked for. */
    fun openEpisode(episodeId: Long) {
        askedEpisode = null
        if (openEpisodeId == episodeId) return
        val open = preview
        // 1.6.0: of a show not subscribed to: the page's own row, there is none in Room
        val previewed = open?.let { page -> page.episodes?.firstOrNull { it.id == episodeId } ?: return }
        episodeJob?.cancel()
        extrasJob?.cancel()
        openEpisodeId = episodeId
        episodeRow = null
        notes = emptyList()
        notesLoading = false
        chapters = ExtraUi.Loading
        transcript = ExtraUi.Loading
        settingsNow = services.settings()
        if (previewed != null) {
            listeningState = services.control.listening(previewed)
            episodeRow = previewed
            episodeJob = scope.launch { readEpisode(previewed, open.feed) }
            return
        }
        episodeJob = scope.launch {
            var first = true
            repository.episode(episodeId).collect { row ->
                // the player's place with the page's first frame, not a look later: the badge and the timeline come at once
                if (first && row != null) listeningState = services.control.listening(row)
                episodeRow = row
                if (first && row != null) {
                    first = false
                    readEpisode(row, subscriptions?.firstOrNull { it.feed.id == row.feedId }?.feed)
                }
            }
        }
    }

    /** What an episode's page shows beside its row: its notes, then its chapters and transcript. */
    private suspend fun readEpisode(row: PodcastEpisode, feed: PodcastFeed?) {
        val base = feed?.let { it.link ?: it.feedUrl }
        notesLoading = !row.notesHtml.isNullOrBlank() || !row.description.isNullOrBlank()
        notes = withContext(Dispatchers.Default) { ShowNotes.of(row.notesHtml, row.description, base) }
        notesLoading = false
        loadExtras(row)
    }

    fun closeEpisode() {
        episodeJob?.cancel()
        extrasJob?.cancel()
        episodeJob = null
        extrasJob = null
        openEpisodeId = null
        episodeRow = null
        listeningState = null
        startWait.clear()
        startingId = null
        startingRow = null
    }

    private fun loadExtras(row: PodcastEpisode) {
        val extras = services.extras
        extrasJob?.cancel()
        if (extras == null) {
            chapters = ExtraUi.None
            transcript = ExtraUi.None
            return
        }
        chapters = ExtraUi.Loading
        transcript = ExtraUi.Loading
        extrasJob = scope.launch {
            launch { chapters = extras.chapters(row).toUi() }
            launch { transcript = extras.transcript(row).toUi() }
        }
    }

    private fun <T> ExtraLoad<T>.toUi(): ExtraUi<T> = when (this) {
        is ExtraLoad.Ready -> ExtraUi.Ready(value)
        ExtraLoad.None -> ExtraUi.None
        ExtraLoad.Offline -> ExtraUi.Offline
    }

    /** Asks for the chapters and the transcript again, after the network failed. */
    fun retryExtras() {
        episodeRow?.let(::loadExtras)
    }

    /**
     * Pauses the episode playing, plays on the one the player has paused, else starts [episode] where it was left: also
     * when the player has it loaded but not started at that place (its playlist brought back after a restart, at 0), so
     * that it opens there instead of playing from the start and seeking. A press while it opens is no second start.
     */
    fun togglePlay(feed: PodcastFeed, episode: PodcastEpisode) {
        if (startingId == episode.id) return
        val now = services.control.listening(episode)
        val from = PlaybackRules.startMs(episode.positionMs, episode.played, episode.durationMs, feed.skipIntroSeconds, feed.skipOutroSeconds)
        when {
            now?.playing == true -> services.control.togglePlay()
            now != null && (now.positionMs >= PlaybackRules.RESUME_MIN_MS || from < PlaybackRules.RESUME_MIN_MS) -> {
                starting(episode, now.positionMs)
                services.control.togglePlay()
            }
            else -> {
                starting(episode, from)
                player.play(feed, episode)
            }
        }
    }

    /** [episode] is being opened at [targetMs]: its button waits ([followStart]). */
    private fun starting(episode: PodcastEpisode, targetMs: Long) {
        startWait.start(episode.id, targetMs, services.control.haltStamp(episode))
        startingId = episode.id
        startingRow = episode
    }

    /**
     * The one source of the button while an episode opens ([StartWait]): it waits until the player plays it at the place
     * it was opened at for two looks running, until it took too long (the stream failed: the button says what is so),
     * until the page went, or not at all once the player ended, failed on or stopped the episode.
     */
    private fun followStart(row: PodcastEpisode, now: Listening?) {
        startingId = startWait.look(row.id, now, services.control.haltStamp(row))
        if (startingId == null) startingRow = null
    }

    /** From [ms]: a seek when the player has the episode, else the episode started there. */
    fun playAt(feed: PodcastFeed, episode: PodcastEpisode, ms: Long) {
        val now = services.control.listening(episode)
        if (now == null || !now.playing) starting(episode, ms)
        if (now == null && episode.previewed) {
            player.playFrom(feed, episode, ms)
        } else if (now == null) {
            // the place is kept first: the playback observer reads it as the place to start from
            scope.launch {
                repository.setPosition(episode.id, ms)
                player.playFrom(feed, episode, ms)
            }
        } else {
            services.control.seekTo(ms)
            if (!now.playing) services.control.togglePlay()
        }
    }

    fun seekTo(ms: Long) = services.control.seekTo(ms)

    fun skip(deltaMs: Long) {
        val row = episodeRow ?: return
        val now = services.control.listening(row) ?: return
        services.control.seekTo((now.positionMs + deltaMs).coerceIn(0L, now.lengthMs.takeIf { it > 0 } ?: Long.MAX_VALUE))
    }

    fun stepChapter(forward: Boolean) {
        val row = episodeRow ?: return
        val list = (chapters as? ExtraUi.Ready)?.value ?: return
        val now = services.control.listening(row) ?: return
        Chapters.step(list, now.positionMs, forward)?.let { services.control.seekTo(list[it].startMs) }
    }

    fun download(episodeId: Long) {
        background.launch { services.downloads?.queue(listOf(episodeId)) }
    }

    fun cancelDownload(episodeId: Long) {
        background.launch { services.downloads?.cancel(episodeId) }
    }

    fun deleteDownload(episodeId: Long) {
        background.launch {
            val deleted = services.downloads?.delete(episodeId) ?: return@launch
            if (!deleted) say(res.getString(R.string.nag_pod_delete_failed))
        }
    }

    /** The sheet of the system: the episode's name, its show and its audio address. */
    fun share(feed: PodcastFeed, episode: PodcastEpisode) {
        val text = listOf(episode.title, feed.title, episode.audioUrl).joinToString("\n")
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text).putExtra(Intent.EXTRA_SUBJECT, episode.title)
        val chooser = Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(chooser)
        } catch (e: android.content.ActivityNotFoundException) {
            say(res.getString(R.string.nag_pod_share_failed))
        }
    }

    // ------------------------------------------------------------ the show's own settings

    fun showSettings(feedId: Long) {
        settingsFeedId = feedId
    }

    fun dismissShowSettings() {
        settingsFeedId = null
    }

    fun setNotify(feedId: Long, on: Boolean) {
        background.launch { repository.setNotify(feedId, on) }
    }

    fun setAutoDownload(feedId: Long, on: Boolean, count: Int) {
        background.launch { repository.setAutoDownload(feedId, on, count) }
    }

    fun setKeepLatest(feedId: Long, count: Int) {
        background.launch { repository.setKeepLatest(feedId, count) }
    }

    fun setPlayback(feedId: Long, speed: Float, introSeconds: Int, outroSeconds: Int) {
        background.launch { repository.setPlayback(feedId, speed, introSeconds, outroSeconds) }
    }

    fun setVolumeBoost(feedId: Long, boost: Int) {
        background.launch { repository.setVolumeBoost(feedId, boost) }
    }

    fun setPlayed(episodeId: Long, played: Boolean) {
        background.launch { repository.setPlayed(episodeId, played) }
    }

    // ------------------------------------------------------------ OPML

    /** Reads the OPML file at [uri] and subscribes to its feeds, saying how far it got; leaving the screen does not stop it. */
    fun importFile(uri: Uri) {
        imports.job?.cancel()
        imports.state.value = ImportUi.Reading
        imports.job = background.launch {
            val document = try {
                withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { Opml.parse(it) } }
            } catch (e: OpmlException) {
                imports.state.value = ImportUi.Unusable(e.problem)
                return@launch
            } catch (e: IOException) {
                imports.state.value = ImportUi.Unusable(null)
                return@launch
            } catch (e: SecurityException) {
                imports.state.value = ImportUi.Unusable(null)
                return@launch
            }
            if (document == null) {
                imports.state.value = ImportUi.Unusable(null)
                return@launch
            }
            imports.state.value = ImportUi.Running(0, document.feeds.size)
            val summary = repository.importFeeds(document.feeds) { done, total -> imports.state.value = ImportUi.Running(done, total) }
            imports.state.value = ImportUi.Done(summary)
        }
    }

    /** Closes the import's window; an import still running stops (what was subscribed to stays). */
    fun dismissImport() {
        imports.job?.cancel()
        imports.job = null
        imports.state.value = null
    }

    /** A short notice in the window in front, whichever thread the work ended on. */
    private fun say(message: String, long: Boolean = false) {
        Notices.show(context, message, long)
    }

    /** Writes the subscriptions as OPML to the file at [uri] and says so; leaving the screen does not cut the file short. */
    fun export(uri: Uri) {
        val count = subscriptions?.size ?: 0
        background.launch {
            val saved = withContext(Dispatchers.IO) {
                val ok = try {
                    val text = repository.exportOpml(res.getString(R.string.nag_pod_opml_title))
                    // "w", not "wt": a document the picker has just made is empty, and not every provider takes the truncating mode
                    context.contentResolver.openOutputStream(uri, "w")?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: RuntimeException) {
                    // providers also fail with SecurityException, IllegalArgumentException, UnsupportedOperationException
                    false
                } catch (e: IOException) {
                    false
                }
                if (!ok) discard(uri)
                ok
            }
            val message = if (saved) res.getQuantityString(R.plurals.nag_pod_exported, count, count) else res.getString(R.string.nag_pod_export_failed)
            say(message, long = true)
        }
    }

    /** A document the export made and could not fill is taken away again, not left empty in the person's files. */
    private fun discard(uri: Uri) {
        try {
            if (DocumentsContract.isDocumentUri(context, uri)) DocumentsContract.deleteDocument(context.contentResolver, uri)
        } catch (e: RuntimeException) {
            // a provider that will not delete it either: nothing more to do
        } catch (e: FileNotFoundException) {
            // gone already
        }
    }

    // ------------------------------------------------------------ refresh

    /**
     * 1.0.8 (Desktop Kit 2.8.0): every subscription read again now, as the periodic job reads them (the shows that
     * download by themselves get their newest queued); a notice says what came of it. Runs on [background]: leaving the
     * screen does not stop it. One round runs at a time in the app ([EpisodeServices.refreshing]): a pull while one runs,
     * from this screen or opened again, starts nothing more.
     */
    fun refreshAll() {
        val round = services.refreshAll ?: return
        if (refreshingAll) return
        // at once, before the app's round says it runs
        refreshingAll = true
        background.launch {
            try {
                // null: a round was running already (the periodic job's), which the disc shows
                val report = round() ?: return@launch
                Notices.show(
                    context,
                    when {
                        report.allFailed -> res.getString(R.string.nag_pod_refresh_failed)
                        report.news > 0 -> res.getQuantityString(R.plurals.nag_pod_refresh_news, report.news, report.news)
                        else -> res.getString(R.string.nag_pod_refresh_none)
                    },
                    // 1.1.0 (Ebru): a failure as an error
                    error = report.allFailed,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Notices.show(context, R.string.nag_pod_refresh_failed, error = true)
            } finally {
                refreshingAll = services.refreshing.value
            }
        }
    }

    /** 1.0.8: the open show read again now; only a failure is told (the new episodes show in its list). */
    fun refreshShow(feedId: Long) {
        // 1.6.0: another show being read, its page closed since, is no reason not to read this one
        if (feedId in refreshingShows) return
        if (PreviewIds.owns(feedId)) {
            if (preview?.feed?.id == feedId) readPreview(again = true)
            return
        }
        refreshingShows += feedId
        scope.launch {
            try {
                if (repository.refresh(feedId) is RefreshResult.Failed) Notices.show(context, R.string.nag_pod_refresh_show_failed, error = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Notices.show(context, R.string.nag_pod_refresh_show_failed, error = true)
            } finally {
                refreshingShows -= feedId
            }
        }
    }

    /** What the screen calls back to. */
    fun actions(onCopy: (String) -> Unit, onOpenLink: (String) -> Unit, onImport: () -> Unit, onExport: () -> Unit) = PodcastActions(
        onQueryChange = ::onQueryChange,
        onSearch = ::runSearch,
        onClearSearch = ::clearSearch,
        onSubscribe = ::subscribe,
        onOpen = ::open,
        onOpenShow = ::openShow,
        onClosePage = ::closePage,
        onUnsubscribe = ::unsubscribe,
        onCopy = onCopy,
        onSetPlayed = ::setPlayed,
        onAdd = ::openAdd,
        onAddSubmit = ::submitAddress,
        onAddDismiss = ::dismissAdd,
        onImport = onImport,
        onImportDismiss = ::dismissImport,
        onExport = onExport,
        onOpenLink = onOpenLink,
        onOpenEpisode = ::openEpisode,
        onCloseEpisode = ::closeEpisode,
        onTogglePlay = ::togglePlay,
        onPlayAt = ::playAt,
        onSeekTo = ::seekTo,
        onSkip = ::skip,
        onStepChapter = ::stepChapter,
        onDownload = ::download,
        onCancelDownload = ::cancelDownload,
        onDeleteDownload = ::deleteDownload,
        onShare = ::share,
        onRetryExtras = ::retryExtras,
        onShowSettings = ::showSettings,
        onDismissShowSettings = ::dismissShowSettings,
        onSetNotify = ::setNotify,
        onSetAutoDownload = ::setAutoDownload,
        onSetKeepLatest = ::setKeepLatest,
        onSetPlayback = ::setPlayback,
        onSetVolumeBoost = ::setVolumeBoost,
        onRefresh = ::refreshAll,
        onRefreshShow = ::refreshShow,
        onTab = ::onTab,
        onCountry = ::onCountry,
        onCategory = ::onCategory,
        onRetryChart = ::loadChart,
        onEpisodeFilter = ::filterEpisodes,
        onEpisodeOrder = ::orderEpisodes,
        onEpisodeQuery = ::searchEpisodes,
        onOpenShelved = ::openShelved,
    )

    companion object {
        /** 1.6.0: how long typing may pause before the search starts, and the letters it takes. */
        const val TYPING_MS = 700L
        const val SEARCH_LETTERS = 3

        /** More letters than this at once are pasted, not typed. */
        private const val PASTED_LETTERS = 6

        /** So many letters taking the place of others at once are pasted over them. */
        private const val REPLACED_LETTERS = 2
        private const val LISTENING_MS = 400L
        private val ADDRESS_PREFIXES = listOf("http://", "https://", "feed:", "itpc:", "pcast:", "podcast:")
        private val HOST_AND_PATH = Regex("^[a-z0-9-]+(\\.[a-z0-9-]+)+/\\S")
    }
}
