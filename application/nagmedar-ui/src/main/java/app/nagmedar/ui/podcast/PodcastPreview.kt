package app.nagmedar.ui.podcast

import androidx.compose.runtime.Immutable
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.data.PodcastFeedSummary
import java.util.concurrent.atomic.AtomicLong

/** The host of [url]: a show's name while nothing better is known. */
internal fun hostOf(url: String): String = FeedUrl.key(url).substringBefore('/').substringBefore('?')

/** The show a feed at [address] describes, as a row not stored yet; what the feed leaves out comes from [hit], the directory's word on it. */
internal fun ParsedFeed.toFeed(address: String, hit: PodcastHit?) = PodcastFeed(
    feedUrl = address,
    title = title.ifBlank { hit?.title ?: hostOf(address) },
    author = author ?: hit?.author,
    description = description ?: hit?.description,
    imageUrl = imageUrl ?: hit?.imageUrl,
    podcastIndexId = hit?.podcastIndexId,
    link = link,
    podcastGuid = podcastGuid,
    fundingUrl = fundingUrl,
    fundingMessage = fundingMessage,
)

/** The episode as a row of [feedId] not stored yet, first seen at [addedAt]. */
internal fun ParsedEpisode.toEntity(feedId: Long, addedAt: Long) = PodcastEpisode(
    feedId = feedId,
    guid = guid,
    title = title,
    audioUrl = audioUrl,
    mimeType = mimeType,
    durationMs = durationMs,
    publishedAt = publishedAt,
    description = description,
    addedAt = addedAt,
    sizeBytes = sizeBytes,
    imageUrl = imageUrl,
    season = season,
    episodeNumber = episodeNumber,
    chaptersUrl = chaptersUrl,
    transcriptUrl = transcriptUrl,
    transcriptType = transcriptType,
    notesHtml = notesHtml,
)

/** 1.6.0: whether this is an episode, or a show, of a page opened without a subscription: it has no row in Room. */
internal val PodcastEpisode.previewed: Boolean get() = PreviewIds.owns(id)
internal val PodcastFeed.previewed: Boolean get() = PreviewIds.owns(id)

/**
 * 1.6.0: the ids of what is only previewed: below zero, where Room gives none, and never the same twice while the app
 * runs. A list keys its rows by them, a page's state goes by them, and whatever keeps something by an episode's id
 * ([EpisodeExtras]) tells by them that there is no episode to keep it for.
 */
internal object PreviewIds {
    private val last = AtomicLong(0)

    fun next(): Long = last.decrementAndGet()

    fun owns(id: Long): Boolean = id < 0
}

/**
 * 1.6.0: a show opened before "Abone ol": what the directory says of it ([hit]), then its feed ([read]) and its episodes,
 * in memory alone: nothing of it is written to Room, so it has no places, no played marks, no downloads, no settings.
 * [failure]: why the feed could not be read.
 */
@Immutable
internal data class FeedPreview(
    val hit: PodcastHit,
    val feed: PodcastFeed,
    /** What is asked for the feed: the directory's address, or one as it was typed ([FeedUrl.candidates]). */
    val address: String = hit.feedUrl,
    val episodes: List<PodcastEpisode>? = null,
    val read: ReadFeed? = null,
    val failure: FeedFailure? = null,
) {
    /** The addresses it goes by, by [FeedUrl.key]. */
    val keys: Set<String> = read?.keys.orEmpty() + FeedUrl.key(hit.feedUrl)

    /** Whether [feed], a subscription, is this show. */
    fun isOf(feed: PodcastFeed): Boolean = feed.addressKeys().any { it in keys }

    val summary: PodcastFeedSummary get() = PodcastFeedSummary(feed, episodes?.size ?: hit.episodeCount ?: 0, 0)

    /** With its feed as it came: an episode listed already (the feed read again) keeps its id. */
    fun with(read: ReadFeed): FeedPreview {
        val parsed = read.fetch.feed
        val known = episodes.orEmpty().associate { it.guid to it.id }
        return copy(
            feed = parsed.toFeed(read.url, hit).copy(id = feed.id),
            episodes = parsed.episodes.map { it.toEntity(feed.id, addedAt = 0).copy(id = known[it.guid] ?: PreviewIds.next()) },
            read = read,
            failure = null,
        )
    }

    companion object {
        /** [hit]'s page before its feed is read: its cover, its name, what the directory says. */
        fun of(hit: PodcastHit, address: String = hit.feedUrl) = FeedPreview(
            hit,
            PodcastFeed(id = PreviewIds.next(), feedUrl = hit.feedUrl, title = hit.title, author = hit.author, description = hit.description, imageUrl = hit.imageUrl),
            address,
        )

        /** The show at [address], as it was typed or pasted: its host stands for its name until the feed is read; null when it is no address. */
        fun at(address: String): FeedPreview? = FeedUrl.normalize(address)?.let { of(PodcastHit(it, hostOf(it)), address.trim()) }
    }
}
