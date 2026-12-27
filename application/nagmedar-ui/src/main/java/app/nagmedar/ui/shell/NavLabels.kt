package app.nagmedar.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.theme.SemiBoldPlus

/** 1.6.0: how far the labels of the bottom bar and the rail grow with the system's text size, as Android's own bars cap theirs. */
internal const val NAV_LABEL_MAX_SCALE = 1.3f

/** The smallest a label gets where a window leaves its entry too little room; what is longer still ends in "…". */
private val NAV_LABEL_MIN = 9.dp

/** The width of the longest of [texts] in [style] at the system's normal text size. */
@Composable
internal fun rememberWidest(texts: List<String>, style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val real = LocalDensity.current
    return remember(measurer, texts, style, real.density) {
        val plain = Density(real.density, 1f)
        with(plain) { (texts.maxOfOrNull { measurer.measure(it, style, softWrap = false, maxLines = 1, density = plain).size.width } ?: 0).toDp() }
    }
}

/**
 * 1.6.0: [style] for the [labels] of a bar's entries, [room] wide each: they grow with the system's text size up to
 * [NAV_LABEL_MAX_SCALE] and no further than the longest one stays whole, all of them alike (at a large text size the
 * bar said "Podc…", "Daha…"). [wraps]: a label goes on a second line between its words, so only its words need the room.
 */
@Composable
internal fun rememberNavLabelStyle(labels: List<String>, style: TextStyle, room: Dp, wraps: Boolean = false): TextStyle {
    val density = LocalDensity.current
    val texts = remember(labels, wraps) { if (wraps) labels.flatMap { it.split(' ') } else labels }
    // the chosen entry's label is the widest it gets
    val widest = rememberWidest(texts, style.copy(fontWeight = SemiBoldPlus))
    return remember(style, widest, room, density) {
        val base = style.fontSize.value.dp
        val size = navLabelSize(with(density) { style.fontSize.toDp() }, base, widest, room)
        with(density) { style.copy(fontSize = size.toSp(), lineHeight = (size * (style.lineHeight.value / style.fontSize.value)).toSp()) }
    }
}

/** A label's size: [asked] by the system's text size, at most [NAV_LABEL_MAX_SCALE] times [base], and [widest] (at [base]) within [room]. */
internal fun navLabelSize(asked: Dp, base: Dp, widest: Dp, room: Dp): Dp {
    val fits = if (widest > 0.dp) base * (room / widest) else asked
    return minOf(asked, base * NAV_LABEL_MAX_SCALE, fits).coerceAtLeast(NAV_LABEL_MIN)
}
