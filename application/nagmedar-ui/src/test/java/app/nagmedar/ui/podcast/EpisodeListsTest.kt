package app.nagmedar.ui.podcast

import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.data.DownloadState
import app.nagmedar.data.PodcastEpisode
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 1.6.0: the lists of episodes the Podcasts page draws: a show's narrowed and turned round, the shelves, and what a row says. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "tr")
class EpisodeListsTest {
    private val res: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources
    private val dates = EpisodeDates(Locale.forLanguageTag("tr"), 2026)

    private fun titles(listing: EpisodeListing) = listing.episodes.map { it.title }

    private fun of(view: EpisodeView, rows: List<PodcastEpisode> = PodcastSamples.begun) = EpisodeListing.of(rows, view)

    @Test
    fun aShowsEpisodesAreNarrowedAndTurnedRound() {
        val rows = PodcastSamples.begun
        // as they are there is nothing to work out
        assertSame(rows, of(EpisodeView()).episodes)
        assertSame(rows, of(EpisodeView(query = "  ")).episodes)
        assertEquals(listOf(10L, 9L, 8L), of(EpisodeView(EpisodeFilter.Unplayed)).episodes.map { it.id })
        assertEquals(listOf(8L), of(EpisodeView(EpisodeFilter.Downloaded)).episodes.map { it.id })
        assertEquals(rows.map { it.id }.reversed(), of(EpisodeView(oldestFirst = true)).episodes.map { it.id })
        assertEquals(listOf(8L, 9L, 10L), of(EpisodeView(EpisodeFilter.Unplayed, oldestFirst = true)).episodes.map { it.id })
        // one waiting for its download is not on the device
        val waiting = rows.map { it.copy(downloadState = DownloadState.QUEUED) }
        assertTrue(of(EpisodeView(EpisodeFilter.Downloaded), waiting).episodes.isEmpty())
    }

    @Test
    fun theSearchReadsTheTitlesTheTurkishWay() {
        assertEquals(listOf("İkinci gece: Itrî ve mirası"), titles(of(EpisodeView(query = "ITRI gece"))))
        assertEquals(listOf("Üçüncü gece: Neva Kâr"), titles(of(EpisodeView(query = "ucuncu kar"))))
        assertTrue(of(EpisodeView(query = "itrî sohbet")).episodes.isEmpty())
        // within what is filtered
        assertTrue(of(EpisodeView(EpisodeFilter.Downloaded, query = "itri")).episodes.isEmpty())
    }

    @Test
    fun aShowIsKnownByAnyOfItsAddresses() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val orders = ShowOrderStore(context)
        assertFalse(orders.oldestFirst(listOf("a.org/feed")))
        orders.write(listOf("a.org/feed"), true)
        orders.write(listOf("b.org/feed"), true)
        // it has moved since; another store reads the same
        assertTrue(ShowOrderStore(context).oldestFirst(listOf("yeni.a.org/feed", "a.org/feed")))
        orders.write(listOf("yeni.a.org/feed", "a.org/feed"), false)
        assertFalse(orders.oldestFirst(listOf("a.org/feed")))
        assertTrue(orders.oldestFirst(listOf("b.org/feed")))
    }

    private fun left(id: Long, ms: Long, at: Long = id) = PodcastSamples.episodes[0].copy(id = id, positionMs = ms, publishedAt = at)

    @Test
    fun whatIsLeftInTheMiddleIsInTheOrderItWasHeard() {
        val rows = listOf(left(1, 60_000), left(2, 60_000), left(3, 60_000), left(4, 3_000), left(5, PodcastSamples.episodes[0].durationMs - 1_000))
        // the ones not noted after, the newest first; seconds in and at the very end there is nothing to go on with
        assertEquals(listOf(2L, 3L, 1L), PodcastShelves.continuing(rows, listOf(2)).map { it.id })
        assertEquals(PodcastShelves.MAX_CONTINUING, PodcastShelves.continuing(List(30) { left(it + 1L, 60_000) }, emptyList()).size)
    }

    /** 1.6.0: heard to its end before the mark stayed, an episode has none, and its place in the last minutes: it is on no shelf and is not what the page goes on with. */
    @Test
    fun whatWasHeardToItsEndIsNotLeftInTheMiddle() {
        val length = PodcastSamples.episodes[0].durationMs
        val finished = left(1, length * 96 / 100)
        val begun = left(2, length * 94 / 100)
        assertEquals(listOf(2L), PodcastShelves.continuing(listOf(finished, begun), listOf(1, 2)).map { it.id })
        val shelves = PodcastShelves.of(PodcastSamples.summaries, listOf(begun), listOf(begun, left(3, 0)))
        assertEquals(listOf(3L), shelves.fresh.map { it.episode.id })
        assertEquals(2L, headEpisode(listOf(left(3, 0), finished, begun), heard = listOf(1, 2))!!.id)
        // far beyond the length the feed gives: that one is wrong, and says nothing of the end
        assertEquals(emptyList<Long>(), EpisodeListing.of(listOf(left(1, length * 2)), EpisodeView(EpisodeFilter.Unplayed)).episodes.map { it.id })
        assertEquals(listOf(1L), EpisodeListing.of(listOf(left(1, length * 2 + 1)), EpisodeView(EpisodeFilter.Unplayed)).episodes.map { it.id })
        // how long it is not known: where it was left is all there is
        assertEquals(listOf(1L), PodcastShelves.continuing(listOf(finished.copy(durationMs = 0)), emptyList()).map { it.id })
    }

    @Test
    fun anEpisodeIsOnOneShelfAndNoneWithoutItsShow() {
        val begun = left(1, 60_000)
        val orphan = left(3, 0).copy(feedId = 999)
        val shelves = PodcastShelves.of(PodcastSamples.summaries, listOf(begun), listOf(begun, left(2, 0), orphan))
        assertEquals(listOf(1L), shelves.continuing.map { it.episode.id })
        assertEquals(listOf(2L), shelves.fresh.map { it.episode.id })
        assertEquals(PodcastSamples.gece, shelves.fresh.single().feed)
        assertTrue(PodcastShelves.of(emptyList(), listOf(begun), listOf(begun)).isEmpty)
    }

    // ------------------------------------------------------------ what a row says

    @Test
    fun aRowSaysItsDateAndLengthOrWhatIsLeft() {
        val row = PodcastSamples.episodes[0]
        assertEquals(EpisodeLine("11 Eki · 1 sa 2 dk"), episodeLine(res, dates, row))
        assertEquals("11 Eki 2026 · 1 sa 2 dk", episodeLine(res, EpisodeDates(Locale.forLanguageTag("tr"), 2027), row).text)
        assertEquals("11 Eki", episodeLine(res, dates, row.copy(durationMs = 0)).text)
        assertEquals("1 dk", episodeLine(res, dates, row.copy(durationMs = 20_000, publishedAt = 0)).text)
        val hour = row.copy(durationMs = 3_600_000)
        // rounded up: with thirty seconds to go there is a minute left
        assertEquals(EpisodeLine("23 dk kaldı", 2_250_000f / 3_600_000), episodeLine(res, dates, hour.copy(positionMs = 2_250_000)))
        assertEquals("1 dk kaldı", episodeLine(res, dates, hour.copy(positionMs = 3_570_000)).text)
        // its length not known: the place it was left
        assertEquals(EpisodeLine("Devam et · 12:40"), episodeLine(res, dates, row.copy(durationMs = 0, positionMs = 760_000)))
        // played, and seconds in: nothing is left in the middle
        assertNull(episodeLine(res, dates, hour.copy(positionMs = 2_250_000, played = true)).heard)
        assertNull(episodeLine(res, dates, hour.copy(positionMs = 3_000)).heard)
    }

    @Test
    fun thePlayersPlaceIsTheOnePausedAt() {
        val hour = PodcastSamples.episodes[0].copy(durationMs = 3_600_000, positionMs = 600_000)
        assertEquals("30 dk kaldı", episodeLine(res, dates, hour, PagePlaying(hour.id, false, 1_800_000, 3_600_000)).text)
        // while it plays, the one saved every few seconds
        assertEquals("50 dk kaldı", episodeLine(res, dates, hour, PagePlaying(hour.id, true)).text)
        // of a show not subscribed to nothing is kept
        val previewed = PodcastSamples.previewEpisodes[0]
        assertEquals("10 Eki · 54 dk", episodeLine(res, dates, previewed, PagePlaying(previewed.id, false, 1_800_000, 3_240_000)).text)
    }

    @Test
    fun aDotIsForANewEpisodeNotBegun() {
        val (new, old) = PodcastSamples.episodes[0] to PodcastSamples.episodes[0].copy(addedAt = PodcastSamples.gece.subscribedAt)
        assertTrue(isFresh(PodcastSamples.gece, new))
        assertFalse(isFresh(PodcastSamples.gece, old))
        assertFalse(isFresh(PodcastSamples.gece, new.copy(played = true)))
        assertFalse(isFresh(PodcastSamples.gece, new.copy(positionMs = 60_000)))
    }

    @Test
    fun theYearIsLeftOutOfADate() {
        assertEquals("d MMM", EpisodeDates.withoutYear("d MMM y"))
        assertEquals("MMM d", EpisodeDates.withoutYear("MMM d, y"))
        assertEquals("dd.MM", EpisodeDates.withoutYear("dd.MM.yyyy"))
    }

    // ------------------------------------------------------------ a row brought into view

    @Test
    fun aRowIsBroughtUnderTheToolsNotBehindThem() {
        var tools = 100
        val spec = UnderPinnedSpec { tools }
        assertEquals("in sight", 0f, spec.calculateScrollDistance(100f, 60f, 800f))
        assertEquals("behind the tools", -60f, spec.calculateScrollDistance(40f, 60f, 800f))
        assertEquals("over the top", -130f, spec.calculateScrollDistance(-30f, 60f, 800f))
        assertEquals("under the end", 20f, spec.calculateScrollDistance(760f, 60f, 800f))
        tools = 0
        assertEquals("with nothing over the rows, as every list", 0f, spec.calculateScrollDistance(40f, 60f, 800f))
    }
}
