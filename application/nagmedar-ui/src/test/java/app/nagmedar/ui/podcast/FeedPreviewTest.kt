package app.nagmedar.ui.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.6.0: a show's page before "Abone ol": the ids its episodes go by, what it says of itself, and which episode its button plays. */
class FeedPreviewTest {

    private fun parsed(vararg guids: String) = ParsedFeed(
        title = "Gece Kuşları", description = "Haftalık sohbetler", link = "https://gece.example.org",
        episodes = guids.map { ParsedEpisode(it, "Bölüm $it", "https://example.org/$it.mp3", publishedAt = 1_000, notesHtml = "<p>$it</p>") },
    )

    private fun read(vararg guids: String) = ReadFeed("https://example.org/feed", FeedFetch.Fresh(parsed(*guids), "https://example.org/feed", null, "\"e\"", null))

    private val hit = PodcastHit("https://example.org/feed", "Gece Kuşları (iTunes)", "Deniz Ak", "https://example.org/kapak.jpg", episodeCount = 118)

    @Test
    fun beforeItsFeedThePageSaysWhatTheDirectoryDoes() {
        val page = FeedPreview.of(hit)
        assertEquals("Gece Kuşları (iTunes)", page.summary.feed.title)
        assertEquals(118, page.summary.episodeCount)
        assertNull(page.episodes)
        val whole = page.with(read("3", "2", "1"))
        // the feed's own words, and the directory's where it has none
        assertEquals("Gece Kuşları", whole.feed.title)
        assertEquals("Deniz Ak", whole.feed.author)
        assertEquals("https://example.org/kapak.jpg", whole.feed.imageUrl)
        assertEquals("https://gece.example.org", whole.feed.link)
        assertEquals(3, whole.summary.episodeCount)
        assertEquals(0, whole.summary.newCount)
        // the page goes on being the same one
        assertEquals(page.feed.id, whole.feed.id)
    }

    @Test
    fun everyPreviewedEpisodeHasAnIdOfItsOwnAndRoomHasNone() {
        val one = FeedPreview.of(hit).with(read("3", "2", "1"))
        val other = FeedPreview.of(hit.copy(feedUrl = "https://example.org/other")).with(read("3", "2", "1"))
        val ids = (one.episodes!! + other.episodes!!).map { it.id } + one.feed.id + other.feed.id
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { PreviewIds.owns(it) && it < 0 })
        assertTrue(one.episodes!!.all { it.previewed && it.feedId == one.feed.id && it.addedAt == 0L })
        assertFalse(PreviewIds.owns(0))
        assertFalse(PreviewIds.owns(1))
    }

    @Test
    fun aFeedReadAgainKeepsTheIdsOfItsEpisodes() {
        val before = FeedPreview.of(hit).with(read("2", "1"))
        val after = before.with(read("3", "2", "1"))
        assertEquals(before.episodes!!.map { it.id }, after.episodes!!.drop(1).map { it.id })
        assertFalse(after.episodes!!.first().id in before.episodes!!.map { it.id })
    }

    @Test
    fun anAddressTypedStandsForTheShowUntilItsFeedIsRead() {
        val page = FeedPreview.at(" feed://gece.example.org/rss ")!!
        assertEquals("gece.example.org", page.feed.title)
        assertEquals("feed://gece.example.org/rss", page.address)
        assertEquals(setOf("gece.example.org/rss"), page.keys)
        assertNull(FeedPreview.at("gece kuşları"))
    }

    // ------------------------------------------------------------ the page's own play button

    private fun row(id: Long, positionMs: Long = 0, played: Boolean = false) =
        parsed("$id").episodes.single().toEntity(1, 0).copy(id = id, positionMs = positionMs, played = played, durationMs = 3_600_000)

    @Test
    fun theButtonGoesOnWithTheEpisodeLastListenedTo() {
        val rows = listOf(row(9), row(8, positionMs = 600_000), row(7, positionMs = 900_000), row(6, positionMs = 60_000, played = true))
        // in the order they were listened to; a played one is no longer in the middle
        assertEquals(7L, headEpisode(rows, heard = listOf(6, 7, 8))?.id)
        // none noted: the newest of them
        assertEquals(8L, headEpisode(rows)?.id)
        // the player has another: that one
        assertEquals(6L, headEpisode(rows, loaded = 6, heard = listOf(7))?.id)
    }

    @Test
    fun withNoneInTheMiddleItIsTheNewest() {
        assertEquals(9L, headEpisode(listOf(row(9), row(8, played = true)))?.id)
        // a few seconds in, or at the very end, is not the middle
        assertEquals(9L, headEpisode(listOf(row(9), row(8, positionMs = 2_000), row(7, positionMs = 3_599_000)))?.id)
        assertNull(headEpisode(emptyList()))
    }
}
