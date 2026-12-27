package app.nagmedar.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.6.0: a held seek key steps about four times a second; quick presses all count. */
class HeldKeyPaceTest {

    @Test
    fun aHeldKeyStepsFourTimesASecond() {
        val pace = HeldKeyPace()
        // down, then after the system's delay a repeat every 50 ms, for two seconds of them
        val steps = (listOf(0 to 1_000L) + (1..40).map { it to 1_450L + it * 50L }).count { (count, at) -> pace.steps(count, at) }
        assertTrue("$steps steps", steps in 8..10)
    }

    @Test
    fun quickPressesAllCount() {
        val pace = HeldKeyPace()
        assertEquals(5, (0 until 5).count { pace.steps(0, 1_000L + it * 60L) })
    }
}
