package app.nagmedar.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainWidth
import kotlin.math.roundToInt

/** 1.6.0 (O18): a panel over the screen's end ("Sıradaki" on a wide window) tells the page where it lies while it is there. */
@Composable
internal fun Modifier.tellsSideSheet(): Modifier {
    val host = LocalShellOverlayHost.current ?: return this
    DisposableEffect(host) { onDispose { host.sideSheet = null } }
    return onGloballyPositioned { host.sideSheet = it.inWindow() }
}

/**
 * 1.6.0 (O18): a page as wide as the panel over the screen's end leaves it ([ShellOverlayHost.sideSheet]): a table keeps its
 * columns beside the panel instead of under it. All of its width with no panel there, or with one over something else (the
 * page's own inspector).
 */
@Composable
internal fun Modifier.clearOfSideSheet(): Modifier {
    val host = LocalShellOverlayHost.current ?: return this
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var place by remember { mutableStateOf<Rect?>(null) }
    return onGloballyPositioned { place = it.inWindow() }.layout { measurable, constraints ->
        val covered = coveredEnd(place, host.sideSheet, rtl).coerceAtMost(constraints.maxWidth)
        val width = constraints.maxWidth - covered
        val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth.coerceAtMost(width), maxWidth = width))
        layout(constraints.constrainWidth(placeable.width + covered), placeable.height) { placeable.placeRelative(0, 0) }
    }
}

/** How much of [page]'s end lies under [sheet], px: the part from the sheet's start to the page's end. */
internal fun coveredEnd(page: Rect?, sheet: Rect?, rtl: Boolean): Int {
    if (page == null || sheet == null) return 0
    val covered = if (rtl) sheet.right - page.left else page.right - sheet.left
    return covered.coerceIn(0f, page.width).roundToInt()
}

private fun LayoutCoordinates.inWindow(): Rect {
    val at = positionInWindow()
    return Rect(at.x, at.y, at.x + size.width, at.y + size.height)
}
