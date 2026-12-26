package app.nagmedar.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.6.0: a scrolling name's decisions: whether it fits, wraps, scrolls or is cut; how many runs; how its edges fade; the line two names share. */
class NameScrollTest {

    @Test
    fun aNameThatFitsStaysAndOneThatDoesNotScrolls() {
        assertEquals(NameFit.Whole, NameScroll.fit(100, 100, reduced = false) { false })
        assertEquals(NameFit.Scrolls, NameScroll.fit(101, 100, reduced = false) { false })
        // the lines it may wrap to come first
        assertEquals(NameFit.Whole, NameScroll.fit(180, 100, reduced = false) { true })
    }

    @Test
    fun withoutAnimationsNothingScrolls() {
        assertEquals(NameFit.Cut, NameScroll.fit(101, 100, reduced = true) { false })
        assertEquals(NameFit.Whole, NameScroll.fit(100, 100, reduced = true) { false })
        assertEquals(NameFit.Whole, NameScroll.fit(180, 100, reduced = true) { true })
    }

    @Test
    fun threeRunsWhilePlayingNonePausedAndAllUnderThePointer() {
        assertEquals(3, NameScroll.runsLeft(playing = true, hovered = false, done = 0))
        assertEquals(1, NameScroll.runsLeft(playing = true, hovered = false, done = 2))
        assertEquals(0, NameScroll.runsLeft(playing = true, hovered = false, done = 3))
        assertEquals(0, NameScroll.runsLeft(playing = false, hovered = false, done = 0))
        assertEquals(3, NameScroll.runsLeft(playing = false, hovered = true, done = 0))
        assertEquals(3, NameScroll.runsLeft(playing = true, hovered = true, done = 3))
    }

    @Test
    fun theStartFadesOnlyOnItsWay() {
        assertEquals(0f, NameScroll.startFade(0f, 300f, 16f), 0f)
        assertEquals(0.5f, NameScroll.startFade(8f, 300f, 16f), 0.001f)
        assertEquals(1f, NameScroll.startFade(150f, 300f, 16f), 0f)
        // its second copy comes in whole, where the first one stood
        assertEquals(0f, NameScroll.startFade(300f, 300f, 16f), 0f)
    }

    @Test
    fun theArtistAndTheAlbumShareTheLine() {
        assertEquals(60 to 90, shareLine(60, 90, 200))
        assertEquals("the shorter one whole", 60 to 140, shareLine(60, 400, 200))
        assertEquals(140 to 60, shareLine(400, 60, 200))
        assertEquals(100 to 100, shareLine(400, 300, 200))
    }
}

/**
 * 1.6.0: a name as it stands and moves ([PlayingName]): still at first, on its way after two seconds, three times
 * round, then at its start; again for another item and when the playing goes on; under the pointer also while paused;
 * never with "Remove animations"; a screen reader's text is whole throughout.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w400dp-h300dp-mdpi")
class PlayingNameTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var text by mutableStateOf(LONG)
    private var item by mutableStateOf("1")
    private var playing by mutableStateOf(true)
    private var still by mutableStateOf(false)

    private fun name(lines: Int = 1, second: String? = null) {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        // the clock is the test's from the start: an infinite animation runs only so
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Pointer) {
                CompositionLocalProvider(LocalNamesStill provides { still }) {
                    Box(Modifier.padding(40.dp)) {
                        Column(Modifier.width(200.dp)) {
                            val turns = rememberNameTurns()
                            PlayingName(text, NagTheme.type.bodyStrong, NagTheme.colors.text, playing, Modifier.testTag("name"), lines = lines, item = item, turns = turns)
                            if (second != null) PlayingName(second, NagTheme.type.body, NagTheme.colors.text, playing, Modifier.testTag("second"), turns = turns)
                        }
                    }
                }
            }
        }
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    /** What is drawn at [tag]. */
    private fun picture(tag: String = "name"): IntArray {
        compose.waitForIdle()
        val b = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { window.draw(Canvas(bitmap)) }
        val w = b.width.value.toInt()
        val h = b.height.value.toInt()
        return IntArray(w * h).also { bitmap.getPixels(it, 0, w, b.left.value.toInt(), b.top.value.toInt(), w, h) }
    }

    private fun after(millis: Long) {
        compose.mainClock.advanceTimeBy(millis)
        compose.waitForIdle()
    }

    /** [change] seen by the composition before the clock moves on. */
    private fun change(change: () -> Unit) {
        compose.runOnUiThread {
            change()
            Snapshot.sendApplyNotifications()
        }
        compose.waitForIdle()
    }

    private fun assertRests(rest: IntArray, tag: String = "name") = assertArrayEquals(rest, picture(tag))

    private fun assertMoves(rest: IntArray, tag: String = "name") = assertFalse("$tag moved", rest.contentEquals(picture(tag)))

    /** How long one run of [LONG] takes: its width (measured on one line) and the gap, at 30 dp a second. */
    private fun runMillis(): Long {
        val layout = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        val node = compose.onNodeWithTag("name").fetchSemanticsNode()
        compose.runOnUiThread { node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!(layout) }
        return ((layout.single().size.width + 48) / 30f * 1000).toLong()
    }

    @Test
    fun itWaitsTwoSecondsGoesRoundThreeTimesAndRests() {
        name()
        val rest = picture()
        after(1_800)
        assertRests(rest)
        after(1_200)
        assertMoves(rest)
        val run = runMillis()
        // three runs, each after two seconds of rest, begun a second ago
        after(run - 400)
        assertRests(rest)
        after(2_400)
        assertMoves(rest)
        after(run + 2_600)
        assertMoves(rest)
        after(run + 1_000)
        assertRests(rest)
        after(20_000)
        assertRests(rest)
    }

    @Test
    fun aNameThatFitsNeverMoves() {
        text = "Neva Kâr"
        name()
        val rest = picture()
        after(5_000)
        assertRests(rest)
    }

    @Test
    fun pausedItIsAtItsStartAndGoesAgainWhenThePlayingGoesOn() {
        name()
        val rest = picture()
        after(4_000)
        assertMoves(rest)
        change { playing = false }
        after(100)
        assertRests(rest)
        after(10_000)
        assertRests(rest)
        change { playing = true }
        after(4_000)
        assertMoves(rest)
    }

    @Test
    fun anotherItemStartsItAgain() {
        name()
        val rest = picture()
        after(60_000)
        assertRests(rest)
        change { item = "2" }
        after(100)
        assertRests(rest)
        after(4_000)
        assertMoves(rest)
    }

    @Test
    fun aPointerStartsItAlsoWhilePausedAndLeavingBringsItBack() {
        playing = false
        name()
        val rest = picture()
        compose.onNodeWithTag("name").performMouseInput { moveTo(center) }
        after(200)
        assertRests(rest)
        after(1_000)
        assertMoves(rest)
        compose.onRoot().performMouseInput { moveTo(Offset(390f, 290f)) }
        after(100)
        assertRests(rest)
        after(5_000)
        assertRests(rest)
    }

    @Test
    fun coveredItKeepsStill() {
        still = true
        name()
        val rest = picture()
        after(5_000)
        assertRests(rest)
    }

    @Test
    fun theLineUnderItWaitsForItsTurn() {
        name(second = "Kudsi Erguner ve Ensemble al-Kindî ile birlikte")
        val title = picture()
        val line = picture("second")
        after(4_000)
        assertMoves(title)
        assertRests(line, "second")
        // the title is round: the line under it goes while the title rests
        after(runMillis())
        assertRests(title)
        assertMoves(line, "second")
    }

    @Test
    fun itWrapsBeforeItScrolls() {
        name(lines = 2)
        val b = compose.onNodeWithTag("name").getUnclippedBoundsInRoot()
        assertTrue("two lines: ${b.height}", b.height > 34.dp)
        val rest = picture()
        after(5_000)
        assertRests(rest)
    }

    @Test
    fun tooLongForTwoLinesItScrollsOnOne() {
        text = "$LONG, $LONG"
        name(lines = 2)
        val b = compose.onNodeWithTag("name").getUnclippedBoundsInRoot()
        assertTrue("one line: ${b.height}", b.height < 30.dp)
        val rest = picture()
        after(4_000)
        assertMoves(rest)
    }

    @Test
    fun withRemoveAnimationsItKeepsStill() {
        Settings.Global.putFloat(compose.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        try {
            name()
            val rest = picture()
            after(5_000)
            assertRests(rest)
            compose.onNodeWithTag("name").performMouseInput { moveTo(center) }
            after(2_000)
            assertRests(rest)
        } finally {
            Settings.Global.putFloat(compose.activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }
    }

    @Test
    fun aScreenReaderHasTheWholeName() {
        name()
        compose.onNodeWithTag("name").assertTextEquals(LONG)
        after(4_000)
        compose.onNodeWithTag("name").assertTextEquals(LONG)
    }

    private companion object {
        const val LONG = "Sabaha Kadar (Canlı, Kadıköy Sahnesi 2019)"
    }
}
