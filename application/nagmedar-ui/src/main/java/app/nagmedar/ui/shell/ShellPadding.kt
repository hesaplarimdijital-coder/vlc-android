package app.nagmedar.ui.shell

import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import app.nagmedar.ui.components.FocusMemory
import app.nagmedar.ui.theme.NagTheme
import kotlin.math.roundToInt

/**
 * Sizes of the chrome lying over the content, measured by the shell (Desktop Kit 1.0). On a phone
 * the top bar, the player strip and the bottom bar cover the content's edges; on tablet and DeX
 * only a floating player does. 1.0.1: a phone's full page (Settings and its pages) has no bottom
 * bar and no player strip ([barsHidden] while one is on screen). 1.0.3 (Desktop Kit 2.0): on a
 * phone the system's navigation bar at the window's bottom ([systemBottomPx]) covers the content
 * too, full pages included: the shell draws behind it.
 */
@Stable
internal class ShellChromeMetrics {
    var topPx by mutableIntStateOf(0)
    var navPx by mutableIntStateOf(0)
    var playerPx by mutableIntStateOf(0)

    /** Content lies under the top bar (phone). */
    var underTop by mutableStateOf(false)

    /** Content lies under the bottom bar and the player strip (phone). */
    var underBottom by mutableStateOf(false)

    /** The page on screen is a full page: the phone's bottom bar and player strip are away. */
    var barsHidden by mutableStateOf(false)

    /** 1.0.8 (Desktop Kit 2.8.0): the phone's floating action button with its margin ([ShellPrimaryAction]), 0 without one. */
    var actionPx by mutableIntStateOf(0)

    /** Content lies under a floating player (tablet, DeX); its margin is added. */
    var underFloatingPlayer by mutableStateOf(false)
    var floatingMarginPx by mutableIntStateOf(0)

    /**
     * 1.0.3: the system's navigation bar at the window's bottom (the three buttons or the gesture
     * handle) the shell draws behind, in px; read while measuring.
     */
    var systemBottomPx: () -> Int by mutableStateOf({ 0 })

    val topPadPx: Int get() = if (underTop) topPx else 0

    /** What covers the bottom of the page on screen. */
    val bottomPadPx: Int get() = bottomPadPx(bars = !barsHidden)

    /**
     * What covers the bottom of a page that has the phone's bottom bar and player strip ([bars]) or not; on a phone the
     * system's navigation bar as well (a tablet's content ends above it).
     */
    fun bottomPadPx(bars: Boolean): Int = when {
        underBottom -> (if (bars) navPx + playerPx else 0) + systemBottomPx().coerceAtLeast(0)
        underFloatingPlayer && playerPx > 0 -> playerPx + 2 * floatingMarginPx
        else -> 0
    }
}

/**
 * The covered edges as padding; read while measuring, so a change re-measures without recomposing.
 * [bars]: those of a page with or without the phone's bottom bar; null, those of the page on screen.
 */
private class ShellPaddingValues(private val metrics: ShellChromeMetrics, private val density: Density, private val bars: Boolean?) : PaddingValues {
    private val bottomPx: Int get() = if (bars == null) metrics.bottomPadPx else metrics.bottomPadPx(bars)
    override fun calculateTopPadding(): Dp = with(density) { metrics.topPadPx.toDp() }
    // 1.0.8: a list under the bars ends above the floating action button too, so its last row can be read
    override fun calculateBottomPadding(): Dp = with(density) { (bottomPx + if (metrics.underBottom) metrics.actionPx else 0).toDp() }
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp = 0.dp
    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp = 0.dp
    override fun toString() = "ShellPaddingValues(top=${metrics.topPadPx}px, bottom=${bottomPx}px)"
}

internal fun shellPaddingValues(metrics: ShellChromeMetrics, density: Density, bars: Boolean? = null): PaddingValues =
    ShellPaddingValues(metrics, density, bars)

/**
 * How much of the screen the shell's chrome covers: on a phone the top bar (top) and the bottom
 * bar with the player strip (bottom); on tablet and DeX the floating player, if any. Zero outside
 * the shell.
 */
val LocalShellContentPadding = staticCompositionLocalOf<PaddingValues> { PaddingValues(0.dp) }

/** One screen of the shell; counts the calls that place the content under the bars themselves. */
@Stable
internal class ShellScreenState {
    var handlers by mutableIntStateOf(0)
}

internal val LocalShellScreen = staticCompositionLocalOf<ShellScreenState?> { null }

/**
 * Desktop Kit 1.0: the padding a screen needs so nothing stays hidden under the phone's bars, for
 * a screen that lays its content out under them: pass it to a list
 * (`LazyColumn(contentPadding = padding + PaddingValues(…))`) so the first and last items can rest
 * clear of the bars while the rest scrolls beneath the bars; a header above the list takes its
 * top ([topOnly]).
 *
 * Calling this tells the shell that the screen handles the padding itself. Screens that never
 * call it are padded by the shell as before and look the same; only those screens re-measure
 * while the bars slide.
 */
@Composable
fun rememberShellContentPadding(): PaddingValues {
    val screen = LocalShellScreen.current
    DisposableEffect(screen) {
        screen?.let { it.handlers++ }
        onDispose { screen?.let { it.handlers-- } }
    }
    return LocalShellContentPadding.current
}

/**
 * The bottom of the shell's padding, for the lists (and the states in the lists' place) of a
 * screen in [UnderShellBars]: `contentPadding = PaddingValues(…) + LocalShellBottomPadding.current`.
 * Zero elsewhere, so a list outside such a screen is never padded twice.
 */
val LocalShellBottomPadding = staticCompositionLocalOf<PaddingValues> { PaddingValues(0.dp) }

/**
 * 1.0.8 (Desktop Kit 2.8.0): the room the phone's floating action button takes over the screen's bottom ([ShellPrimaryAction]):
 * the notices sit over it. Zero without one, and on tablet and DeX.
 */
val LocalShellActionPadding = compositionLocalOf { 0.dp }

/**
 * The top of the shell's padding, for the list of a screen in [UnderShellBars] with `listOnTop`:
 * the list that is the screen's first thing scrolls beneath the top bar as well. Zero elsewhere.
 */
val LocalShellTopPadding = staticCompositionLocalOf<PaddingValues> { PaddingValues(0.dp) }

/**
 * A whole screen laid out under the phone's bars (Desktop Kit 1.0): it asks for the shell's
 * padding ([rememberShellContentPadding]), keeps its top (the header, the toolbar) below the top
 * bar and hands the bottom to its lists through [LocalShellBottomPadding], so they scroll
 * beneath the bottom bar and the player strip and their last rows rest clear of them. A screen
 * that is one list from the top ([listOnTop]: Settings, Search, More) gets the top through
 * [LocalShellTopPadding] too and scrolls beneath the top bar. On tablet and DeX the
 * padding is zero and nothing changes. 1.1.1 (the design's phone page): a page with its own top
 * ([ownTop]: Müzik on a phone, which has no top bar) gets no top at all: it lies from the window's
 * top, under the status bar.
 */
@Composable
fun UnderShellBars(listOnTop: Boolean = false, ownTop: Boolean = false, content: @Composable () -> Unit) {
    val padding = rememberShellContentPadding()
    val top = remember(padding) { padding.topOnly() }
    val bottom = remember(padding) { padding.bottomOnly() }
    val none = remember { PaddingValues(0.dp) }
    Box(Modifier.fillMaxSize().then(if (listOnTop || ownTop) Modifier else Modifier.padding(top)), propagateMinConstraints = true) {
        CompositionLocalProvider(
            LocalShellBottomPadding provides bottom,
            LocalShellTopPadding provides if (listOnTop && !ownTop) top else none,
            content = content,
        )
    }
}

/** [rememberShellContentPadding] as padding: for a screen that does not scroll. */
@Composable
fun Modifier.shellContentPadding(): Modifier = padding(rememberShellContentPadding())

/** [this] padding plus [other], side by side; for `contentPadding = shellPadding + PaddingValues(8.dp)`. */
operator fun PaddingValues.plus(other: PaddingValues): PaddingValues = object : PaddingValues {
    override fun calculateTopPadding() = this@plus.calculateTopPadding() + other.calculateTopPadding()
    override fun calculateBottomPadding() = this@plus.calculateBottomPadding() + other.calculateBottomPadding()
    override fun calculateLeftPadding(layoutDirection: LayoutDirection) =
        this@plus.calculateLeftPadding(layoutDirection) + other.calculateLeftPadding(layoutDirection)
    override fun calculateRightPadding(layoutDirection: LayoutDirection) =
        this@plus.calculateRightPadding(layoutDirection) + other.calculateRightPadding(layoutDirection)
}

/** Only the top of [this] (still read while measuring): for the header above a list that takes the bottom. */
fun PaddingValues.topOnly(): PaddingValues = object : PaddingValues {
    override fun calculateTopPadding() = this@topOnly.calculateTopPadding()
    override fun calculateBottomPadding() = 0.dp
    override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 0.dp
    override fun calculateRightPadding(layoutDirection: LayoutDirection) = 0.dp
}

/** Only the bottom of [this] (still read while measuring): for a list under a header that took the top. */
fun PaddingValues.bottomOnly(): PaddingValues = object : PaddingValues {
    override fun calculateTopPadding() = 0.dp
    override fun calculateBottomPadding() = this@bottomOnly.calculateBottomPadding()
    override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 0.dp
    override fun calculateRightPadding(layoutDirection: LayoutDirection) = 0.dp
}

/**
 * Wraps one screen of the shell, on an opaque background (a page opened slides over the one under
 * it). A screen that never asks for [rememberShellContentPadding] is kept clear of the bars, as in
 * 0.2.0: padded by the covered edges, and the bottom padding shrinks while the bars slide away (the
 * only case where scrolling re-measures). [bars]: the screen has the phone's bottom bar and player
 * strip; a full page (1.0.1) has none and reaches down to the window's edge. The screen's
 * [LocalShellContentPadding] says the same.
 */
@Composable
internal fun ShellScreenFrame(metrics: ShellChromeMetrics, scroll: ShellScrollState, bars: Boolean, content: @Composable () -> Unit) {
    val screen = remember { ShellScreenState() }
    val density = LocalDensity.current
    val padding = remember(metrics, density, bars) { shellPaddingValues(metrics, density, bars) }
    // 1.0.8 (Desktop Kit 2.8.0): read here as well as while measuring. A screen that asks for the padding from a
    // subcomposition (BoxWithConstraints, SubcomposeLayout) asks while this frame is being measured: the change can no
    // longer re-measure the frame (Compose drops a node's own re-measure request while it measures), and the padding
    // stayed doubled for good. Read in composition, the change recomposes the frame and the new layout below measures
    // again on the next frame
    val handled = screen.handlers > 0
    CompositionLocalProvider(LocalShellScreen provides screen, LocalShellContentPadding provides padding) {
        Box(
            Modifier
                .fillMaxSize()
                .background(NagTheme.colors.background)
                .layout { measurable, constraints ->
                    if (handled || screen.handlers > 0) {
                        val placeable = measurable.measure(constraints)
                        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    }
                    val top = metrics.topPadPx
                    val hidden = if (metrics.underBottom && bars) scroll.offsetPx.roundToInt().coerceIn(0, metrics.navPx) else 0
                    val bottom = (metrics.bottomPadPx(bars) - hidden).coerceAtLeast(0)
                    val maxHeight = if (constraints.hasBoundedHeight) (constraints.maxHeight - top - bottom).coerceAtLeast(0) else constraints.maxHeight
                    val inner = constraints.copy(minHeight = constraints.minHeight.coerceAtMost(maxHeight), maxHeight = maxHeight)
                    val placeable = measurable.measure(inner)
                    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else placeable.height + top + bottom
                    // asked for during this very measure (see above): the screen pads itself, so it starts at the
                    // window's top for the one frame until it is measured again with the whole window
                    val y = if (screen.handlers > 0) 0 else top
                    layout(placeable.width, height) { placeable.place(0, y) }
                },
        ) { content() }
    }
}

/**
 * A layer over the whole shell, for what must cover the bars as well: the expanded player and
 * the sheets ([app.nagmedar.ui.components.GlassBottomSheet]) register layers here.
 */
@Stable
internal class ShellOverlayHost {
    /**
     * One thing drawn over the shell; the later ones over the earlier ones. [PLAYER] layers lie
     * under the screen's own overlays (the lyrics, "Sıradaki" and the notices opened from the
     * player come over it), [SHEET] layers over everything.
     */
    class Layer(val z: Int, val content: @Composable () -> Unit)

    val layers = mutableStateListOf<Layer>()

    /** Where the overlay lies in the window; set by the shell. */
    var coordinates by mutableStateOf<LayoutCoordinates?>(null)

    /** The root view of the shell's window: a sheet opened in a dialog or a pop-up of it is not drawn here. */
    var rootView: View? = null

    /** 0 collapsed … 1 expanded; the shell slides the bottom bar away with it. Read while drawing. */
    var expandProgress: () -> Float by mutableStateOf({ 0f })

    /**
     * 1.0.3: the system's navigation bar the overlay reaches behind (px, read while measuring): what
     * lies over the whole window keeps its controls above it.
     */
    var systemBottomPx: () -> Int by mutableStateOf({ 0 })

    /**
     * How far the bars have slid down now (px, a state read): the phone's player strip is drawn that
     * much lower than it is laid out, and its sheet opens from and lands on where it is drawn (1.0.3).
     */
    var navigationOffset: () -> Float = { 0f }

    /**
     * 1.0.1: the pages of the screen's overlay that take the whole window ([WindowPage]), each with
     * whether it covers it now (open and at rest).
     */
    val windowPages = mutableStateMapOf<Any, Boolean>()

    /**
     * 1.6.0 (O18): where "Sıradaki" lies beside the screen on a wide window (in the window, px), over the page's end; null
     * while it is closed. A page that has room for both keeps clear of it ([clearOfSideSheet]).
     */
    var sideSheet by mutableStateOf<Rect?>(null)

    /** A [WindowPage] is shown: the screen's overlays take the whole window, bars included. */
    val windowPageShown: Boolean get() = windowPages.isNotEmpty()

    /** A [WindowPage] covers the window: the bars and the screen under it are neither drawn nor read out. */
    val windowCovered: Boolean get() = windowPages.containsValue(true)

    /**
     * 1.0.3 (Desktop Kit 2.3): where the keyboard focus was before a layer took it (a sheet, a page over
     * the window): the layer gives it back there when it closes.
     */
    val focusMemory = FocusMemory()

    /** 1.0.8 (Desktop Kit 2.8.0): an open sheet, the sheet it was opened from, if any, and how to close it. */
    private class OpenSheet(val token: Any, val parent: Any?, val dismiss: () -> Unit)

    /** 1.0.8: the sheets that are up: one, or one opened from another's content (a row's "⋯" in the inspector's sheet). */
    private val sheets = ArrayList<OpenSheet>()

    /**
     * 1.0.8: the sheet [token] opened from the content of the sheet [parent] (null: from the screen): every other sheet
     * that is up closes, so sheets never pile up, but not the ones it was opened from: their content holds it.
     */
    fun sheetOpened(token: Any, parent: Any?, dismiss: () -> Unit) {
        val ancestors = generateSequence(parent) { p -> sheets.firstOrNull { it.token === p }?.parent }.toList()
        val others = sheets.filter { open -> open.token !== token && ancestors.none { it === open.token } }
        sheets.removeAll { it.token === token }
        sheets += OpenSheet(token, parent, dismiss)
        others.forEach { it.dismiss() }
    }

    fun sheetClosed(token: Any) {
        sheets.removeAll { it.token === token }
    }

    companion object {
        /** The expanded player: over the bars, under the screen's overlays. */
        const val PLAYER = 0

        /** The glass sheets: over everything. */
        const val SHEET = 1
    }
}

internal val LocalShellOverlayHost = staticCompositionLocalOf<ShellOverlayHost?> { null }

/**
 * 1.0.3 (Desktop Kit 2.0): pads the bottom by [px] pixels, read while measuring (a changing inset
 * re-measures without recomposing): what lies over the whole window (a sheet, the expanded player)
 * keeps its controls above the system's navigation bar while its surface reaches behind it.
 */
fun Modifier.bottomInsetPadding(px: () -> Int): Modifier = layout { measurable, constraints ->
    val bottom = px().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.offset(vertical = -bottom))
    val height = (placeable.height + bottom).coerceIn(constraints.minHeight, constraints.maxHeight)
    layout(placeable.width, height) { placeable.place(0, 0) }
}
