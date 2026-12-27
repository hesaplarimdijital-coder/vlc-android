package app.nagmedar.ui.podcast

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.data.NagmedarDatabase
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.playback.PlaybackRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 1.6.0 (the independent review): what the tracker asks for, as Room has it after: an episode heard to its end lost its
 * "played" with the save after the one that marked it, and stood on "Devam et" and among the new ones again. The looks go
 * to [EpisodeTracker] as [PodcastPlaybackObserver] sends them, its commands to the DAO's own SQL.
 */
@RunWith(AndroidJUnit4::class)
class EpisodeMarkTest {
    private lateinit var db: NagmedarDatabase
    private val dao get() = db.podcasts()
    private val tracker = EpisodeTracker()
    private var id = 0L
    private var now = 1_000_000L

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), NagmedarDatabase::class.java).allowMainThreadQueries().build()
        // a new episode: added by a refresh after the subscription
        val feed = dao.subscribeWith(PodcastFeed(feedUrl = "https://example.org/feed", title = "Gece Yayını", subscribedAt = 1_000), emptyList())
        dao.addEpisodes(listOf(PodcastEpisode(feedId = feed, guid = "1", title = "Bölüm 1", audioUrl = AUDIO, durationMs = LENGTH, publishedAt = 2_000, addedAt = 2_000)))
        id = dao.episodeList(feed).single().id
    }

    @After
    fun close() = db.close()

    private fun row() = dao.episode(id)!!

    /** What the observer knows of the episode as it starts. */
    private fun context(outro: Int = 0) = row().let { EpisodeContext(it.id, it.feedId, 1f, 0, outro, it.positionMs, it.played, it.durationMs) }

    private fun carryOut(commands: List<TrackerCommand>) = commands.filterIsInstance<TrackerCommand.SavePosition>().forEach(dao::save)

    /** A look a second from [from] to [to], as the episode plays. */
    private fun play(from: Long, to: Long, context: EpisodeContext = context()) {
        for (at in from..to step 1_000) {
            now += 1_000
            carryOut(tracker.sample(AUDIO, context, at, LENGTH, true, 1f, now))
        }
    }

    private fun pause(at: Long, context: EpisodeContext = context()) {
        now += 1_000
        carryOut(tracker.sample(AUDIO, context, at, LENGTH, false, 1f, now))
    }

    /** Nothing is loaded any more. */
    private fun leave() {
        now += 1_000
        carryOut(tracker.sample(null, null, 0, 0, false, 1f, now))
    }

    private fun assertFinished(what: String) {
        assertTrue("$what: played", row().played)
        assertTrue("$what: since when", row().playedAt > 0)
        assertEquals("$what: not left in the middle", emptyList<Long>(), dao.inProgress().map { it.id })
        assertEquals("$what: not new", emptyList<Long>(), dao.newEpisodeList(10).map { it.id })
    }

    @Test
    fun anEpisodeHeardToItsEndStaysPlayed() {
        play(1_000, 569_000)
        assertFalse(row().played)
        assertEquals(listOf(id), dao.inProgress().map { it.id })
        play(570_000, 571_000)
        assertFinished("at 95 %")
        val since = row().playedAt
        play(572_000, 598_000)
        assertFinished("half a minute on")
        leave()
        assertFinished("left")
        assertEquals("the place is kept on", 598_000L, row().positionMs)
        assertEquals("marked once", since, row().playedAt)
    }

    @Test
    fun oneStoppedInItsLastMinuteStaysPlayed() {
        play(500_000, 580_000)
        pause(580_000)
        assertFinished("paused")
        leave()
        assertFinished("left")
        assertEquals(580_000L, row().positionMs)
    }

    @Test
    fun oneThatReachedItsOutroStaysPlayed() {
        val context = context(outro = 60)
        play(500_000, 541_000, context)
        assertFinished("at its outro")
        leave()
        assertFinished("the next one started")
    }

    @Test
    fun oneMarkedUnplayedWhileItEndsIsLeftSo() {
        play(500_000, 575_000)
        assertTrue(row().played)
        dao.setPlayed(id, false)
        play(576_000, 590_000)
        leave()
        assertFalse("the listener's word", row().played)
        // but heard on to its end, it is at its end
        assertEquals(emptyList<Long>(), unplayed())
        assertEquals(0, newCount())
    }

    /** Paused in its last minutes and marked unplayed, then something else is played: it is unplayed, and stays so. */
    @Test
    fun oneMarkedUnplayedWhilePausedAtItsEndIsUnplayed() {
        play(500_000, 580_000)
        pause(580_000)
        assertEquals(0, newCount())
        dao.setPlayed(id, false)
        pause(580_000)
        leave()
        assertFalse(row().played)
        assertEquals(listOf(id), unplayed())
        assertEquals(1, newCount())
        assertEquals(0L, row().positionMs)
    }

    /** The timeline dragged to the end and back, or the last chapter looked at: the episode is where it was, half heard. */
    @Test
    fun aLookAtTheEndDoesNotMakeItPlayed() {
        for (end in listOf(575_000L, 597_000L)) {
            play(390_000, 400_000)
            play(end, end)
            play(400_000, 410_000)
            pause(410_000)
            assertHalfHeard(410_000)
        }
        leave()
        assertHalfHeard(410_000)
    }

    @Test
    fun norDoesOneWhileItIsPaused() {
        play(390_000, 400_000)
        pause(400_000)
        pause(580_000)
        pause(400_000)
        leave()
        assertHalfHeard(400_000)
    }

    /** Not played, on "Devam et", and the next press goes on from there. */
    private fun assertHalfHeard(at: Long) {
        val row = row()
        assertFalse(row.played)
        assertEquals(at, row.positionMs)
        assertEquals(listOf(id), PodcastShelves.continuing(dao.inProgress(), emptyList()).map { it.id })
        assertEquals(at - PlaybackRules.REWIND_MS, PlaybackRules.startMs(row.positionMs, row.played, row.durationMs, 0, 0))
    }

    @Test
    fun oneMarkedPlayedWhileItPlaysIsLeftSo() {
        play(1_000, 60_000)
        dao.setPlayed(id, true)
        play(61_000, 80_000)
        pause(80_000)
        assertFinished("marked by hand")
    }

    @Test
    fun aPlayedOneStartedAgainFromItsBeginningIsBegun() {
        dao.savePosition(id, 598_000, true)
        play(1_000, 40_000)
        pause(40_000)
        assertFalse(row().played)
        assertEquals(0L, row().playedAt)
        assertEquals(40_000L, row().positionMs)
        assertEquals(listOf(id), dao.inProgress().map { it.id })
        // heard to the end once more
        play(560_000, 590_000)
        leave()
        assertFinished("again")
    }

    @Test
    fun goneBackToItsBeginningItIsBegunAgain() {
        play(500_000, 575_000)
        play(1_000, 30_000)
        leave()
        assertFalse(row().played)
        assertEquals(30_000L, row().positionMs)
    }

    /** "Tekrarla" is on for the music, and the player starts the one episode it has over: nobody asked to hear it again. */
    @Test
    fun repeatedByThePlayerItStaysPlayed() {
        play(500_000, 599_000)
        // between the two the player says 0 a moment
        now += 1_000
        carryOut(tracker.sample(AUDIO, context(), 0, LENGTH, false, 1f, now))
        play(1_000, 30_000)
        leave()
        assertFinished("repeated")
    }

    @Test
    fun aPartOfAPlayedOneHeardAgainLeavesItPlayed() {
        dao.savePosition(id, 598_000, true)
        play(300_000, 330_000)
        leave()
        assertFinished("its middle heard again")
        // to its end and back in it, too: it was played before
        play(300_000, 310_000)
        play(580_000, 580_000)
        play(300_000, 320_000)
        leave()
        assertFinished("its end looked at")
    }

    private fun newCount() = runBlocking { dao.summaries().first() }.single().newCount

    /** The show's "Dinlenmemiş", over the rows as Room gives them. */
    private fun unplayed() = EpisodeListing.of(dao.episodeList(row().feedId), EpisodeView(EpisodeFilter.Unplayed)).episodes.map { it.id }

    /** As a version before left it: heard to its end, its mark gone. It is not unplayed anywhere, and nothing is written of it. */
    @Test
    fun oneFinishedInAVersionBeforeIsNeitherUnplayedNorNew() {
        assertEquals(1, newCount())
        dao.savePosition(id, LENGTH * 95 / 100 - 1, false)
        assertEquals("short of its end", 1, newCount())
        assertEquals(listOf(id), unplayed())
        assertEquals(listOf(id), dao.newEpisodeList(10).map { it.id })
        dao.savePosition(id, LENGTH * 95 / 100, false)
        assertEquals(0, newCount())
        // Android Auto's "Yeni bölümler", and the page's
        assertEquals(emptyList<Long>(), dao.newEpisodeList(10).map { it.id })
        assertEquals(emptyList<Long>(), runBlocking { dao.observeNewEpisodes(10).first() }.map { it.id })
        assertEquals(emptyList<Long>(), unplayed())
        // a place far beyond the feed's length proves that length wrong
        dao.savePosition(id, LENGTH * 2, false)
        assertEquals(0, newCount())
        dao.savePosition(id, LENGTH * 2 + 1, false)
        assertEquals(1, newCount())
        assertEquals(listOf(id), unplayed())
        // the mark downloads are deleted by is as it was
        assertFalse(row().played)
        assertEquals(0L, row().playedAt)
    }

    /** Marked unplayed by hand it is, whatever its place was; one left in the middle keeps its place. */
    @Test
    fun oneMarkedUnplayedIsUnplayedAndNewAgain() {
        dao.savePosition(id, 598_000, true)
        dao.setPlayed(id, false)
        assertEquals(1, newCount())
        assertEquals(listOf(id), unplayed())
        assertEquals(0L, row().positionMs)
        dao.savePosition(id, 60_000, true)
        dao.setPlayed(id, false)
        assertEquals(60_000L, row().positionMs)
    }

    private companion object {
        const val AUDIO = "https://example.org/1.mp3"
        const val LENGTH = 600_000L
    }
}
