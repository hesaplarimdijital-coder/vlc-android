package app.nagmedar.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 1.6.0: back and forward by seconds stay inside what plays, never end it, and quick presses add up. */
class SkipRuleTest {

    private val length = 600_000L

    @Test
    fun aSkipStaysInsideWhatPlays() {
        assertEquals(45_000L, SkipRule.target(60_000, -15_000, length))
        assertEquals(0L, SkipRule.target(9_000, -15_000, length))
        assertEquals(90_000L, SkipRule.target(60_000, 30_000, length))
    }

    @Test
    fun forwardNeverEndsIt() {
        assertEquals(599_000L, SkipRule.target(569_000, 30_000, length))
        assertNull(SkipRule.target(570_000, 30_000, length))
        assertNull(SkipRule.target(590_000, 30_000, length))
        // back is always there
        assertEquals(575_000L, SkipRule.target(590_000, -15_000, length))
    }

    @Test
    fun forwardStopsShortOfASkippedOutro() {
        assertEquals(529_000L, SkipRule.target(499_000, 30_000, length, endMs = 530_000))
        assertNull(SkipRule.target(505_000, 30_000, length, endMs = 530_000))
        // back out of it, by as much as it was pressed
        assertEquals(545_000L, SkipRule.target(560_000, -15_000, length, endMs = 530_000))
    }

    @Test
    fun nothingIsSoughtBeforeTheLengthIsKnown() {
        for (unknown in listOf(0L, -1L)) {
            assertNull(SkipRule.target(0, 30_000, unknown))
            assertNull(SkipRule.target(2_400_000, -15_000, unknown))
        }
    }

    /** Presses one after the other on a player that says [clock] of its time at each: where they go. */
    private fun presses(byMs: Long, vararg clock: Pair<Long, Long>, rate: Float = 1f): List<Long> {
        val chain = SkipChain()
        return clock.map { (now, time) ->
            val to = SkipRule.target(chain.from("a", time, now, rate), byMs, length)!!
            chain.went("a", time, to, now)
            to
        }
    }

    @Test
    fun quickPressesAddUpWhileTheStreamSeeks() {
        // the old place goes on, or stands still while the stream buffers
        assertEquals(listOf(130_000L, 160_000L, 190_000L), presses(30_000, 0L to 100_000L, 400L to 100_400L, 900L to 101_100L))
        assertEquals(listOf(130_000L, 160_000L, 190_000L), presses(30_000, 0L to 100_000L, 400L to 100_000L, 6_000L to 100_000L))
        assertEquals(listOf(85_000L, 70_000L), presses(-15_000, 0L to 100_000L, 400L to 100_300L))
        // the keys' small steps
        assertEquals(listOf(103_000L, 106_000L), presses(3_000, 0L to 100_000L, 300L to 100_000L))
        assertEquals(listOf(97_000L, 94_000L), presses(-3_000, 0L to 100_000L, 5_000L to 100_000L))
        // an episode at 2x
        assertEquals(listOf(130_000L, 160_000L), presses(30_000, 0L to 100_000L, 3_000L to 106_000L, rate = 2f))
    }

    @Test
    fun onceTheSeekIsDoneThePlayersWordCounts() {
        assertEquals(listOf(130_000L, 163_000L), presses(30_000, 0L to 100_000L, 3_000L to 133_000L))
        assertEquals(listOf(85_000L, 73_000L), presses(-15_000, 0L to 100_000L, 3_000L to 88_000L))
        assertEquals(listOf(130_000L, 160_000L), presses(30_000, 0L to 100_000L, 200L to 130_000L))
        // the stream never took it
        assertEquals(listOf(130_000L, 141_000L), presses(30_000, 0L to 100_000L, 11_000L to 111_000L))
        // started over meanwhile
        assertEquals(listOf(130_000L, 31_000L), presses(30_000, 0L to 100_000L, 2_000L to 1_000L))
    }

    @Test
    fun aChainIsOneMedias() {
        val chain = SkipChain()
        chain.went("a", 100_000, 130_000, 0)
        assertEquals(100_000L, chain.from("b", 100_000, 100))
        assertEquals(130_000L, chain.from("a", 100_000, 100))
        chain.clear()
        assertEquals(100_000L, chain.from("a", 100_000, 100))
    }
}
