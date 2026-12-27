package app.nagmedar.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints

/** What parts the parts of a line: "Hafta içi · 07:30–09:00 · 1 sa 30 dk". */
private const val DOT = " · "

/**
 * 1.6.0: [parts] on one line, parted by dots; where they do not fit (the owner's 360 dp phone) the line breaks between
 * two parts and the dot there goes: no line ends in one, and a time, a length or a size is never split. A part wider than
 * the whole width wraps within itself.
 */
@Composable
internal fun PartsText(parts: List<String>, style: TextStyle, color: Color, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val width = constraints.maxWidth
        val text = remember(parts, style, width, measurer) {
            partLines(parts, width) { measurer.measure(it, style, softWrap = false, maxLines = 1).size.width }.joinToString("\n")
        }
        Text(text, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * [parts] by line: on each as many as fit in [width] with a dot between them, [measure] giving a line's width. A part may
 * hold dots of its own ("2:00 · 4 MB"): it stays together where it has a line's room, and is taken apart where it has not.
 */
internal fun partLines(parts: List<String>, width: Int, measure: (String) -> Int): List<String> {
    val lines = mutableListOf<String>()
    for (part in parts.flatMap { if (DOT in it && measure(it) > width) it.split(DOT) else listOf(it) }) {
        val longer = lines.lastOrNull()?.let { it + DOT + part }
        if (longer != null && measure(longer) <= width) lines[lines.lastIndex] = longer else lines += part
    }
    return lines
}

/**
 * 1.6.0: a file's [path], on two lines at most: a longer one loses folders from its beginning ("…/Gece Yolcusu/07
 * Şafak.opus"). The file's own name is always whole, on as many lines as it takes.
 */
@Composable
internal fun PathText(path: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val width = constraints.maxWidth
        val text = remember(path, style, width, measurer) {
            shortPath(path) { measurer.measure(it, style, constraints = Constraints(maxWidth = width)).lineCount <= PATH_LINES }
        }
        Text(text, style = style, color = color)
    }
}

private const val PATH_LINES = 2

/** [path], or as much of its end as [fits] with "…/" before it; at the least the file's name. */
internal fun shortPath(path: String, fits: (String) -> Boolean): String {
    if (fits(path)) return path
    var rest = path
    while ('/' in rest) {
        rest = rest.substringAfter('/')
        if ('/' !in rest) break
        val shown = "…/$rest"
        if (fits(shown)) return shown
    }
    return "…/$rest".takeIf(fits) ?: rest
}
