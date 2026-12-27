package app.nagmedar.ui.components

import android.text.TextDirectionHeuristics
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.theme.NagTheme
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** How a playing item's name stands in the room it has ([NameScroll.fit]). */
internal enum class NameFit {
    /** On one line, or on the lines it may wrap to. */
    Whole,

    /** Too long for them: it scrolls. */
    Scrolls,

    /** Too long, and nothing moves ("Remove animations"): the text wraps to its lines and ends in "…". */
    Cut,
}

/**
 * 1.6.0 (the owner: "playerda isimler sığmayınca … gözüküyor, onu kayar şekilde yapalım. Tüm isimler gözüksün"): the
 * rules of a scrolling name ([PlayingName]), free of Compose so that they can be tested on their own.
 */
internal object NameScroll {
    /** How many times a name goes round before it rests at its start; under the pointer as many again. */
    const val RUNS = 3

    /** How long the start of the name rests before each run. */
    const val REST_MS = 2_000L

    /** With a pointer over it, the first run starts this soon. */
    const val HOVER_REST_MS = 300L

    /** How far it goes in a second. */
    val SPEED = 30.dp

    /** Between the end of the name and its second copy. */
    val GAP = 48.dp

    /** The soft edges the name goes under. */
    val FADE = 16.dp

    /** How a name [natural] px wide stands in [room] px; [wraps]: whether the lines it may take hold it; [reduced]: "Remove animations". */
    fun fit(natural: Int, room: Int, reduced: Boolean, wraps: () -> Boolean): NameFit = when {
        natural <= room || wraps() -> NameFit.Whole
        reduced -> NameFit.Cut
        else -> NameFit.Scrolls
    }

    /** The runs still to make: under the pointer all of them, playing what is left of them, paused none. */
    fun runsLeft(playing: Boolean, hovered: Boolean, done: Int): Int = when {
        hovered -> RUNS
        playing -> (RUNS - done).coerceAtLeast(0)
        else -> 0
    }

    /** How much of the edge the name leaves by has faded, 0..1, [at] px into a run of [span]: none at the start, which is whole. */
    fun startFade(at: Float, span: Float, fade: Float): Float = (min(at, span - at) / fade).coerceIn(0f, 1f)
}

/**
 * One name's way: where it is, and how many runs it has made. Its [play] is started again whenever the item, the
 * playing or the pointer changes, and goes on from where the name is.
 */
@Stable
internal class NameRun {
    /** How far the name has gone, in px. */
    var offset by mutableFloatStateOf(0f)
        private set

    var done = 0
        private set

    private var wasHovered = false

    /** Back at its start, its runs to make again. */
    fun rest() {
        offset = 0f
        done = 0
        wasHovered = false
    }

    /**
     * The runs of [span] px at [speed] px a millisecond: [NameScroll.RUNS] while it plays, each after the start has
     * rested; under the pointer sooner, also when paused or done. Left by the pointer or paused, the name is back at
     * its start. The [turns] are the lines' that scroll together: one goes at a time.
     */
    suspend fun play(playing: Boolean, hovered: Boolean, span: Float, speed: Float, turns: NameTurns) {
        if (!hovered && (wasHovered || !playing)) offset = 0f
        if (!hovered && !playing) done = 0
        wasHovered = hovered
        var rest = if (hovered) NameScroll.HOVER_REST_MS else NameScroll.REST_MS
        repeat(NameScroll.runsLeft(playing, hovered, done)) {
            // caught on its way by the pointer it goes on
            if (offset == 0f) delay(rest)
            turns.mutex.withLock { run(span, speed) }
            if (!hovered) done++
            rest = NameScroll.REST_MS
        }
    }

    /** To the second copy, which stands where the name started. An infinite animation's frames: a test's clock does not wait on them. */
    private suspend fun run(span: Float, speed: Float) {
        var last = -1L
        while (offset < span) {
            withInfiniteAnimationFrameMillis { now ->
                if (last >= 0) offset = min(span, offset + (now - last) * speed)
                last = now
            }
        }
        offset = 0f
    }
}

/** The turns of the lines that name one item (the title, the artist): they scroll one after the other, the first line first. */
@Stable
class NameTurns {
    internal val mutex = Mutex()
}

@Composable
fun rememberNameTurns(): NameTurns = remember { NameTurns() }

/**
 * Whether the names here keep still, asked while something covers them: the phone's mini player under its open full
 * player. The full player and the strip's copy in its sheet know it themselves ([LocalPlayerSheet]).
 */
internal val LocalNamesStill = compositionLocalOf<() -> Boolean> { { false } }

/** What [PlayingName] found while it was laid out. */
@Stable
private class NamePlace {
    var fit by mutableStateOf(NameFit.Whole)
    var natural by mutableIntStateOf(0)
}

/**
 * 1.6.0: the name of what plays (a title, an artist, an album, a station), whole: it scrolls where it does not fit,
 * instead of ending in "…". It wraps to [lines] first and scrolls, on one line, only when they do not hold it either.
 * It waits, goes to its second copy at a walking pace, [NameScroll.RUNS] times, then rests at its start with a soft
 * edge; it does so again for another [item] and when the playing goes on; paused, it rests. A pointer over it, or over
 * what it is in ([hovered]), starts it whether it plays or not. Lines given the same [turns] scroll in turn.
 *
 * With the system's "Remove animations" nothing scrolls: it wraps to its [lines] and ends in "…". A screen reader and
 * the tests have one text, the whole name. At rest (as in a screenshot: a test's clock does not run the animation) it
 * is the name from its start. `Modifier.basicMarquee` is not used: it neither heeds "Remove animations" nor fades,
 * wraps first, or stops where a pause and the pointer ask it to.
 *
 * Only for what plays: the names in lists stay as they are.
 */
@Composable
fun PlayingName(
    text: String,
    style: TextStyle,
    color: Color,
    playing: Boolean,
    modifier: Modifier = Modifier,
    lines: Int = 1,
    /** What it names a part of: another one starts it again even when the words stay (the same artist's next track). */
    item: Any? = text,
    hovered: Boolean = false,
    turns: NameTurns = rememberNameTurns(),
) {
    val reduced = NagTheme.motion.reduced
    val whole = LocalTextStyle.current.merge(style)
    val measurer = rememberTextMeasurer(cacheSize = 2)
    val place = remember { NamePlace() }
    val run = remember(text, item) { NameRun() }
    val hover = remember { MutableInteractionSource() }
    val over by hover.collectIsHoveredAsState()
    val still = LocalNamesStill.current()
    val sheet = LocalPlayerSheet.current
    val inSight = !still && !inPlayerSheetStrip && sheet?.shown != false
    // a name written from the right starts at the right and goes the other way
    val fromRight = remember(text) { startsAtRight(text) }
    val (gap, speed) = with(LocalDensity.current) { NameScroll.GAP.toPx() to NameScroll.SPEED.toPx() / 1_000f }
    val scrolls = place.fit == NameFit.Scrolls
    val span = place.natural + gap
    val pointed = hovered || over
    LaunchedEffect(run, scrolls, inSight, playing, pointed, span, speed, turns) {
        if (scrolls && inSight) run.play(playing, pointed, span, speed, turns) else run.rest()
    }
    Text(
        text,
        style = style,
        color = color,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .hoverable(hover)
            // a layer of its own: a frame of the scroll draws the name again, not what it lies on
            .graphicsLayer { clip = place.fit == NameFit.Scrolls }
            .drawWithContent {
                if (place.fit == NameFit.Scrolls) drawScrolling(run.offset, place.natural, gap, fromRight) { this@drawWithContent.drawContent() } else drawContent()
            }
            .layout { measurable, constraints ->
                val room = constraints.maxWidth
                val natural = if (constraints.hasBoundedWidth) measurable.maxIntrinsicWidth(Constraints.Infinity) else 0
                val fit = NameScroll.fit(natural, room, reduced) { lines > 1 && measurer.holds(text, whole, room, lines) }
                val scrolling = fit == NameFit.Scrolls
                val placeable = measurable.measure(if (scrolling) constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity) else constraints)
                layout(if (scrolling) room else placeable.width, placeable.height) {
                    // told once it is placed: a parent that only asks for its size does not start it
                    place.natural = natural
                    place.fit = fit
                    placeable.place(0, 0)
                }
            },
    )
}

/** Whether [lines] lines of [room] px hold the whole of [text]. */
private fun TextMeasurer.holds(text: String, style: TextStyle, room: Int, lines: Int): Boolean =
    !measure(text, style, TextOverflow.Clip, maxLines = lines, constraints = Constraints(maxWidth = room)).hasVisualOverflow

/** Whether [text] is written from the right (Arabic, Hebrew): its first strong letter says so. */
private fun startsAtRight(text: String): Boolean =
    TextDirectionHeuristics.FIRSTSTRONG_LTR.isRtl(text, 0, text.length)

/**
 * The name [natural] px wide, [at] px on its way, and its second copy [gap] px after it; both edges soften it, the one
 * it leaves by only while it is on its way. The fade is cut out of the name itself, so it is right on any ground (the
 * bar's glass, the player's backdrop).
 */
private fun DrawScope.drawScrolling(at: Float, natural: Int, gap: Float, fromRight: Boolean, name: DrawScope.() -> Unit) {
    val canvas = drawContext.canvas
    val span = natural + gap
    val base = if (fromRight) size.width - natural else 0f
    val way = if (fromRight) 1f else -1f
    val fade = NameScroll.FADE.toPx().coerceAtMost(size.width / 3f)
    canvas.saveLayer(Rect(Offset.Zero, size), Paint())
    translate(left = base + way * at) { name() }
    if (at > 0f) translate(left = base + way * (at - span)) { name() }
    val start = NameScroll.startFade(at, span, fade)
    fadeEdge(left = !fromRight, fade, start)
    fadeEdge(left = fromRight, fade, 1f)
    canvas.restore()
}

/** Fades what is drawn towards the [left] or the right edge over [fade] px, by [amount]. */
private fun DrawScope.fadeEdge(left: Boolean, fade: Float, amount: Float) {
    if (amount <= 0f) return
    val edge = Color.Black.copy(alpha = 1f - amount)
    val from = if (left) 0f else size.width - fade
    val brush = Brush.horizontalGradient(if (left) listOf(edge, Color.Black) else listOf(Color.Black, edge), startX = from, endX = from + fade)
    drawRect(brush, Offset(from, 0f), Size(fade, size.height), blendMode = BlendMode.DstIn)
}
