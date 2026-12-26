package app.nagmedar.ui.podcast

import android.content.Context
import android.content.SharedPreferences
import android.telephony.TelephonyManager
import app.nagmedar.ui.audio.locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** 1.6.0: a feed read without subscribing to it: [url], the address that answered, and what came. */
class ReadFeed(val url: String, val fetch: FeedFetch.Fresh) {
    /** The addresses the show goes by, by [FeedUrl.key]: the one asked for and the one it moved to for good. */
    val keys: Set<String> = setOfNotNull(FeedUrl.key(url), fetch.permanentUrl?.let(FeedUrl::key))
}

/**
 * The first of [candidates] (one address, or the spellings a typed one may stand for) that gives a feed. Throws
 * [FeedFailure]: why the first of them gave none.
 */
internal suspend fun readFirst(candidates: List<String>, fetch: suspend (String) -> FeedFetch): ReadFeed {
    if (candidates.isEmpty()) throw FeedFailure.BadAddress()
    var failure: FeedFailure? = null
    for (url in candidates) {
        try {
            // asked with no validators, a server has no 304 to give; one that does gives nothing to read
            return ReadFeed(url, fetch(url) as? FeedFetch.Fresh ?: continue)
        } catch (e: FeedFailure) {
            failure = failure ?: e
            // a page that is no feed is none over http either; an address that did not answer may over the other scheme
            if (e is FeedFailure.Invalid) break
        }
    }
    throw failure ?: FeedFailure.Invalid(InvalidReason.Empty)
}

/**
 * 1.6.0: the shows not subscribed to, as the Podcasts page (Keşfet, a show's page before "Abone ol") and Android Auto
 * (since 1.0.3) read them: a country's popular shows ([ITunesDirectory.top], through the app's one iTunes client and its
 * pace), kept [CHART_KEEP_MS] in memory and in [files], and the feeds, kept [FEED_KEEP_MS] so that a list and the episode
 * chosen in it are the same. Nothing of them goes to Room.
 */
class PodcastDiscovery(
    private val source: FeedSource,
    private val top: suspend (country: String) -> List<ChartShow>,
    private val files: ChartFiles? = null,
    private val now: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val charts = ConcurrentHashMap<String, KeptChart>()

    /** One chart is asked for at a time: the page's and Android Auto's same question is one answer. */
    private val chartTurn = Mutex()

    private class KeptFeed(val feed: ReadFeed, val at: Long)

    /** The feeds read last, the one longest unused let go first: a long show's notes are megabytes. */
    private val feeds = object : LinkedHashMap<String, KeptFeed>(MAX_FEEDS_KEPT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, KeptFeed>?): Boolean = size > MAX_FEEDS_KEPT
    }

    /** The most listened shows of the storefront [country] ([ApplePodcasts]). Throws [DirectoryFailure]. */
    suspend fun chart(country: String): List<ChartShow> = chartTurn.withLock {
        kept(country)?.takeIf { fresh(it.at, CHART_KEEP_MS) }?.let { return@withLock it.shows }
        val shows = top(country)
        val chart = KeptChart(shows, now())
        charts[country] = chart
        if (files != null && shows.isNotEmpty()) withContext(io) { files.write(country, chart) }
        shows
    }

    /** The shows [chart] last gave for [country], however long ago; null when it never did: Keşfet's while the network answers, or does not. */
    suspend fun lastChart(country: String): List<ChartShow>? = kept(country)?.shows?.takeIf { it.isNotEmpty() }

    private suspend fun kept(country: String): KeptChart? =
        charts[country] ?: files?.let { files -> withContext(io) { files.read(country) } }?.also { charts[country] = it }

    /**
     * The feed at [address] (as typed or as a directory gave it) as a subscription reads it: the app's User-Agent, its size
     * cap; [again] asks the network whatever is kept. Throws [FeedFailure].
     */
    suspend fun feed(address: String, again: Boolean = false): ReadFeed {
        val key = FeedUrl.key(address)
        if (!again) synchronized(feeds) { feeds[key] }?.takeIf { fresh(it.at, FEED_KEEP_MS) }?.let { return it.feed }
        val read = readFirst(FeedUrl.candidates(address)) { source.fetch(it) }
        synchronized(feeds) { feeds[key] = KeptFeed(read, now()) }
        return read
    }

    /** Whether what was read [at] is no older than [keep] (nor from after now: a clock set back). */
    private fun fresh(at: Long, keep: Long): Boolean = now() - at in 0 until keep

    companion object {
        const val CHART_KEEP_MS = 6 * 60 * 60_000L
        const val FEED_KEEP_MS = 30 * 60_000L
        const val MAX_FEEDS_KEPT = 8
    }
}

/** 1.6.0: a country's popular shows as they were [at] a time. */
class KeptChart(val shows: List<ChartShow>, val at: Long)

/**
 * 1.6.0: the popular shows last read, a file a country in the app's cache: Keşfet opens with them at once, and without a
 * network. The folder is asked of [folder] at the first read or write, off the main thread.
 */
class ChartFiles(folder: () -> File) {
    private val folder by lazy(folder)

    private fun file(country: String) = File(folder, "chart-$country.json")

    fun read(country: String): KeptChart? = try {
        file(country).takeIf { it.isFile }?.readText()?.let(::decode)
    } catch (e: IOException) {
        null
    }

    /** Best effort: a full disk costs only the next opening's wait. */
    fun write(country: String, chart: KeptChart) {
        try {
            folder.mkdirs()
            // whole or not at all: a process killed midway leaves the one before
            val draft = File(folder, "chart-$country.tmp")
            draft.writeText(encode(chart))
            if (!draft.renameTo(file(country))) draft.delete()
        } catch (e: IOException) {
            // the shows are in memory all the same
        }
    }

    internal companion object {
        fun encode(chart: KeptChart): String = JSONObject().put("at", chart.at).put(
            "shows",
            JSONArray().apply {
                chart.shows.forEach { show ->
                    val hit = show.hit
                    put(
                        JSONObject().put("feed", hit.feedUrl).put("title", hit.title)
                            .putOpt("author", hit.author).putOpt("image", hit.imageUrl).putOpt("episodes", hit.episodeCount)
                            .put("genres", JSONArray().apply { show.genres.forEach { put(JSONObject().put("id", it.id).put("name", it.name)) } }),
                    )
                }
            },
        ).toString()

        /** What [encode] wrote; null for anything else. */
        fun decode(text: String): KeptChart? = try {
            val root = JSONObject(text)
            val shows = root.getJSONArray("shows")
            KeptChart(
                (0 until shows.length()).map { index ->
                    val show = shows.getJSONObject(index)
                    val genres = show.getJSONArray("genres")
                    ChartShow(
                        PodcastHit(
                            feedUrl = show.getString("feed"),
                            title = show.getString("title"),
                            author = show.optString("author").ifEmpty { null },
                            imageUrl = show.optString("image").ifEmpty { null },
                            episodeCount = if (show.has("episodes")) show.getInt("episodes") else null,
                            source = HitSource.ITunes,
                        ),
                        (0 until genres.length()).map { n -> genres.getJSONObject(n).let { ChartGenre(it.getInt("id"), it.getString("name")) } },
                    )
                },
                root.getLong("at"),
            )
        } catch (e: JSONException) {
            null
        }
    }
}

/** 1.6.0: the country whose popular shows Keşfet lists: the one chosen there, else the device's ([home]). */
interface ChartCountry {
    val home: String

    fun read(): String

    fun write(country: String)
}

/** [ChartCountry] in the app's shared preferences; [device]: the device's own ([ApplePodcasts.deviceStorefront]). */
class ChartCountryStore(private val prefs: SharedPreferences, private val device: () -> String) : ChartCountry {
    override val home: String get() = device()

    override fun read(): String =
        ApplePodcasts.storefront(prefs.getString(KEY, null))?.takeIf { it in ApplePodcasts.COUNTRIES } ?: device()

    override fun write(country: String) = prefs.edit().putString(KEY, country).apply()

    companion object {
        const val KEY = "nagmedar_podcast_chart_country"
    }
}

/** The countries the device names, the likeliest first: its mobile network's, its SIM's, its language's region, the default's. */
internal fun deviceCountries(context: Context): List<String?> {
    val phone = runCatching { context.getSystemService(TelephonyManager::class.java) }.getOrNull()
    return listOf(
        runCatching { phone?.networkCountryIso }.getOrNull(),
        runCatching { phone?.simCountryIso }.getOrNull(),
        context.resources.locale().country,
        Locale.getDefault().country,
    )
}
