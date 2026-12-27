package app.nagmedar.ui.podcast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** S-1104: what follows the playing episode asks of the player and the database, look by look. */
class EpisodeTrackerTest {

    private val tracker = EpisodeTracker()
    private val length = 600_000L
    private var now = 1_000_000L

    private fun episode(
        speed: Float = 1f,
        intro: Int = 0,
        outro: Int = 0,
        position: Long = 0,
        played: Boolean = false,
        id: Long = 7,
        feed: Long = 3,
    ) = EpisodeContext(id, feed, speed, intro, outro, position, played, length)

    /** A look [afterMs] after the last one. */
    private fun look(
        context: EpisodeContext? = episode(),
        time: Long = 0,
        playing: Boolean = true,
        rate: Float = 1f,
        location: String? = "https://cdn.example.org/a.mp3",
        afterMs: Long = 1_000,
        lengthMs: Long = length,
    ): List<TrackerCommand> {
        now += afterMs
        return tracker.sample(location, context, time, lengthMs, playing, rate, now)
    }

    @Test
    fun theShowsSpeedIsSetOnceTheEpisodeHasStarted() {
        assertEquals(listOf(TrackerCommand.SetRate(1.5f)), look(episode(speed = 1.5f), time = 800))
        assertTrue(look(episode(speed = 1.5f), time = 1_800, rate = 1.5f).isEmpty())
    }

    @Test
    fun noCommandWhenTheSpeedIsAlreadyRight() {
        assertTrue(look(episode(speed = 1f), time = 500).isEmpty())
    }

    @Test
    fun aMediaThatIsNoEpisodeIsLeftAlone() {
        repeat(5) { assertTrue(look(context = null, time = it * 1_000L).isEmpty()) }
        assertTrue(tracker.end().isEmpty())
    }

    @Test
    fun anEpisodeStartedFromTheBeginningSkipsItsIntro() {
        assertEquals(listOf(TrackerCommand.SeekTo(20_000)), look(episode(intro = 20), time = 300))
    }

    @Test
    fun anEpisodeAlreadyStartedAfterTheIntroIsNotSoughtAgain() {
        assertTrue(look(episode(intro = 20), time = 20_100).isEmpty())
    }

    @Test
    fun anEpisodeStartedFromTheBeginningFindsItsPlace() {
        assertEquals(listOf(TrackerCommand.SeekTo(297_000)), look(episode(position = 300_000), time = 200))
    }

    @Test
    fun theContextArrivingLaterStillApplies() {
        assertTrue(look(context = null, time = 100).isEmpty())
        assertEquals(listOf(TrackerCommand.SetRate(2f)), look(episode(speed = 2f), time = 1_100))
    }

    @Test
    fun thePlaceIsSavedEveryFewSeconds() {
        look(episode(), time = 100)
        assertTrue(look(time = 1_100, afterMs = 1_000).isEmpty())
        assertTrue(look(time = 4_100, afterMs = 3_000).isEmpty())
        assertEquals(listOf(TrackerCommand.SavePosition(7, 6_100)), look(time = 6_100, afterMs = 2_000))
        assertTrue(look(time = 7_100, afterMs = 1_000).isEmpty())
    }

    @Test
    fun thePlaceIsSavedWhenItPauses() {
        look(episode(), time = 100)
        look(time = 2_100)
        assertEquals(listOf(TrackerCommand.SavePosition(7, 2_100)), look(time = 2_100, playing = false))
        assertTrue(look(time = 2_100, playing = false).isEmpty())
    }

    @Test
    fun thePlaceIsSavedWhenAnotherMediaStarts() {
        look(episode(), time = 100)
        look(time = 90_100)
        val commands = look(context = episode(id = 8), time = 300, location = "https://cdn.example.org/b.mp3")
        assertEquals(listOf(TrackerCommand.SavePosition(7, 90_100)), commands)
    }

    @Test
    fun thePlaceIsSavedWhenTheServiceGoes() {
        look(episode(), time = 100)
        look(time = 45_100)
        assertEquals(listOf(TrackerCommand.SavePosition(7, 45_100)), tracker.end())
        assertTrue(tracker.end().isEmpty())
    }

    @Test
    fun anEpisodeThatWasNeverStartedSavesNothingWhenLeft() {
        look(context = null, time = 0)
        assertTrue(look(context = null, location = "https://cdn.example.org/b.mp3").isEmpty())
    }

    @Test
    fun theLastFiveShareMarksItPlayedOnce() {
        look(episode(), time = 100)
        look(time = 500_000)
        assertEquals(listOf(TrackerCommand.SavePosition(7, 570_000, true)), look(time = 570_000))
        // nothing more for the same episode until the next save is due
        assertTrue(look(time = 571_000).isEmpty())
    }

    @Test
    fun leavingNearTheEndMarksItPlayed() {
        look(episode(), time = 100)
        look(time = 560_000, afterMs = 1_000)
        assertEquals(listOf(TrackerCommand.SavePosition(7, 560_000)), look(time = 560_000, playing = false))
        look(time = 575_000, playing = true)
        val commands = look(context = episode(id = 8), time = 100, location = "https://cdn.example.org/b.mp3")
        // it was already marked played at 575 s; leaving only keeps the place (1.6.0: it said "not played", and Room took it at its word)
        assertEquals(listOf(TrackerCommand.SavePosition(7, 575_000)), commands)
    }

    /** 1.6.0: once marked, no save has a word on it: not the next one due, nor a pause, nor the last. */
    @Test
    fun theMarkIsMadeOnceAndNoLaterSaveSpeaksOfIt() {
        look(episode(), time = 100)
        assertEquals(listOf(TrackerCommand.SavePosition(7, 575_000, true)), look(time = 575_000))
        assertEquals(listOf(TrackerCommand.SavePosition(7, 580_000)), look(time = 580_000, afterMs = 5_000))
        assertEquals(listOf(TrackerCommand.SavePosition(7, 581_000)), look(time = 581_000, playing = false))
        assertEquals(listOf(TrackerCommand.SavePosition(7, 581_000)), tracker.end())
    }

    /** 1.6.0: started again a played episode is not played: said once, with its first save. */
    @Test
    fun aPlayedEpisodeStartedFromItsBeginningIsBegunAgain() {
        assertTrue(look(episode(played = true, position = 590_000, intro = 20), time = 21_000).isEmpty())
        assertEquals(listOf(TrackerCommand.SavePosition(7, 26_000, false)), look(time = 26_000, afterMs = 5_000))
        assertEquals(listOf(TrackerCommand.SavePosition(7, 31_000)), look(time = 31_000, afterMs = 5_000))
        // and is played again at its end
        assertEquals(listOf(TrackerCommand.SavePosition(7, 575_000, true)), look(time = 575_000))
    }

    @Test
    fun aPlayedEpisodeStartedFurtherOnStaysPlayed() {
        // a chapter of it, a line of its transcript
        assertTrue(look(episode(played = true), time = 300_000).isEmpty())
        assertEquals(listOf(TrackerCommand.SavePosition(7, 305_000)), look(episode(played = true), time = 305_000, afterMs = 5_000))
        // and then gone back to its beginning
        assertTrue(look(episode(played = true), time = 1_000).isEmpty())
        assertEquals(listOf(TrackerCommand.SavePosition(7, 2_000, false)), look(episode(played = true), time = 2_000, playing = false))
    }

    /** 1.6.0: its show unsubscribed from and brought back while it plays: the place goes to the row it has now. */
    @Test
    fun anEpisodeWithANewRowIsFollowedThere() {
        look(episode(), time = 100)
        look(time = 90_000)
        // away: nothing is known of it; back: another row
        assertEquals(listOf(TrackerCommand.SavePosition(7, 96_000)), look(context = null, time = 96_000, afterMs = 6_000))
        assertEquals(listOf(TrackerCommand.SavePosition(12, 102_000)), look(episode(id = 12, feed = 4), time = 102_000, afterMs = 6_000))
        // the speed chosen is the new row's show's too, and neither its start nor its speed is set again
        assertEquals(listOf(TrackerCommand.SaveSpeed(4, 1.5f)), look(episode(id = 12, feed = 4), time = 103_000, rate = 1.5f))
        assertEquals(listOf(TrackerCommand.SavePosition(12, 103_000)), tracker.end())
    }

    @Test
    fun aNewRowOfAnEpisodeAtItsEndIsMarkedToo() {
        look(episode(), time = 100)
        assertEquals(listOf(TrackerCommand.SavePosition(7, 575_000, true)), look(time = 575_000))
        assertEquals(listOf(TrackerCommand.SavePosition(12, 576_000, true)), look(episode(id = 12), time = 576_000))
    }

    @Test
    fun theOutroFinishesTheEpisode() {
        look(episode(outro = 45), time = 100)
        look(episode(outro = 45), time = 400_000)
        val commands = look(episode(outro = 45), time = 556_000)
        assertEquals(listOf(TrackerCommand.SavePosition(7, 556_000, true), TrackerCommand.Finish), commands)
        // once: the service moves on, a second look at the same place does not ask again
        assertTrue(look(episode(outro = 45), time = 557_000).none { it == TrackerCommand.Finish })
    }

    @Test
    fun theOutroIsNotActedOnWhilePaused() {
        look(episode(outro = 45), time = 100)
        assertTrue(look(episode(outro = 45), time = 560_000, playing = false).none { it == TrackerCommand.Finish })
    }

    @Test
    fun aSpeedTheListenerSetsBecomesTheShows() {
        look(episode(speed = 1.5f), time = 100)
        look(time = 20_000, rate = 1.5f, afterMs = 20_000)
        assertEquals(listOf(TrackerCommand.SaveSpeed(3, 2f)), look(time = 21_000, rate = 2f))
        assertTrue(look(time = 22_000, rate = 2f).isEmpty())
    }

    @Test
    fun theReturnToNormalSpeedAtTheStartIsThePlayersAndIsUndone() {
        look(episode(speed = 1.5f), time = 100, rate = 1f)
        assertEquals(listOf(TrackerCommand.SetRate(1.5f)), look(time = 1_100, rate = 1f))
    }

    @Test
    fun theReturnToNormalSpeedLaterIsTheListeners() {
        look(episode(speed = 1.5f), time = 100, rate = 1f)
        look(time = 1_100, rate = 1.5f)
        assertEquals(listOf(TrackerCommand.SaveSpeed(3, 1f)), look(time = 30_000, rate = 1f, afterMs = 29_000).filterIsInstance<TrackerCommand.SaveSpeed>())
    }

    @Test
    fun theReturnToNormalIsUndoneThreeTimesAtMost() {
        look(episode(speed = 1.5f), time = 100, rate = 1f)
        var undone = 0
        repeat(6) { if (look(time = 1_000L + it, rate = 1f, afterMs = 500).isNotEmpty()) undone++ }
        // three undone, then it is taken as the listener's
        assertEquals(4, undone)
    }

    @Test
    fun aResetToZeroAfterTheEndIsNotAPlace() {
        look(episode(), time = 100)
        look(time = 590_000)
        assertTrue(look(time = 0, playing = false).isEmpty())
        val commands = look(context = episode(id = 8), time = 100, location = "https://cdn.example.org/b.mp3")
        assertEquals(1, commands.count { it is TrackerCommand.SavePosition })
        assertEquals(590_000L, (commands.single { it is TrackerCommand.SavePosition } as TrackerCommand.SavePosition).positionMs)
    }

    @Test
    fun nothingHappensBeforeTheLengthIsKnown() {
        assertTrue(look(episode(speed = 2f, intro = 30), time = 0, lengthMs = 0).isEmpty())
        assertEquals(listOf(TrackerCommand.SetRate(2f), TrackerCommand.SeekTo(30_000)), look(episode(speed = 2f, intro = 30), time = 100))
    }

    @Test
    fun anEpisodeOpenedAgainAfterADropoutKeepsItsPlaceUntilItPlays() {
        look(episode(speed = 1.5f), time = 100)
        look(time = 300_000, rate = 1.5f)
        // the stream dropped: libVLC stopped where it was, the place is kept as when it pauses
        assertEquals(listOf(TrackerCommand.SavePosition(7, 300_000)), look(time = 300_000, playing = false, rate = 1.5f))
        tracker.reopened(now)
        // opening again: the player says 0, then plays at normal speed; nothing is saved, the speed is no listener's
        assertTrue(look(time = 0, playing = false, afterMs = 6_000).isEmpty())
        assertTrue(look(time = 0, playing = true, lengthMs = 0, afterMs = 6_000).isEmpty())
        assertEquals(listOf(TrackerCommand.SetRate(1.5f)), look(time = 297_000, rate = 1f, afterMs = 6_000))
        assertTrue(look(time = 298_000, rate = 1.5f).isEmpty())
        // the service goes meanwhile: the place it played to
        assertEquals(listOf(TrackerCommand.SavePosition(7, 298_000)), tracker.end())
    }

    @Test
    fun theServiceGoingWhileItIsOpenedAgainKeepsThePlaceItReached() {
        look(episode(), time = 100)
        look(time = 120_000)
        look(time = 120_000, playing = false)
        tracker.reopened(now)
        look(time = 0, playing = false)
        assertEquals(listOf(TrackerCommand.SavePosition(7, 120_000)), tracker.end())
    }
}
