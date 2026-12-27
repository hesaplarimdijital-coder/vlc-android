package app.nagmedar.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import app.nagmedar.ui.theme.NagTheme

/**
 * Words that open something (an album's artist on its page): underlined under the pointer and with the focus, which
 * draws the ring around them; reached by Tab, opened by Enter or Space; [clickLabel] says what a click does. Without
 * [onClick], plain text. Too long, they end in "…": only the name of what plays scrolls ([PlayingLink]).
 */
@Composable
fun LinkText(
    text: String,
    onClick: (() -> Unit)?,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    clickLabel: String? = null,
    maxLines: Int = 1,
) {
    if (onClick == null) {
        Text(text, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier)
        return
    }
    LinkTarget(onClick, style, color, modifier, clickLabel) { linkStyle, linkColor, _ ->
        Text(text, style = linkStyle, color = linkColor, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * 1.6.0: a [LinkText] that names what plays (the players' artist and album), which scrolls where it does not fit
 * ([PlayingName]): only the words move, what takes the click stays where it is.
 */
@Composable
private fun PlayingLink(
    text: String,
    onClick: (() -> Unit)?,
    style: TextStyle,
    color: Color,
    playing: Boolean,
    item: Any?,
    turns: NameTurns,
    modifier: Modifier = Modifier,
    clickLabel: String? = null,
    /** How far the words stand below the middle of their target, in px. */
    lower: () -> Int = { 0 },
) {
    if (onClick == null) {
        PlayingName(text, style, color, playing, modifier, item = item, turns = turns)
        return
    }
    LinkTarget(onClick, style, color, modifier, clickLabel) { linkStyle, linkColor, hovered ->
        PlayingName(
            text,
            style = linkStyle,
            color = linkColor,
            playing = playing,
            modifier = Modifier.offset { IntOffset(0, lower()) },
            item = item,
            hovered = hovered,
            turns = turns,
        )
    }
}

/** What takes a link's click; [words] are given the style and the colour of its state, and whether the pointer is over it. */
@Composable
private fun LinkTarget(
    onClick: () -> Unit,
    style: TextStyle,
    color: Color,
    modifier: Modifier,
    clickLabel: String?,
    words: @Composable (style: TextStyle, color: Color, hovered: Boolean) -> Unit,
) {
    val colors = NagTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val lit = state.hovered || state.focused
    // a target's least size (S-1407): 24 dp with a pointer, 48 dp for a finger, more than the line's own height
    val target = NagTheme.dimens.minTarget
    Box(
        modifier
            .sizeIn(minWidth = target, minHeight = target)
            .focusRing(state, RoundedCornerShape(NagTheme.dimens.radiusSmall))
            .nagClickable(interaction, onClick, onClickLabel = clickLabel)
            .testTag("link"),
        contentAlignment = Alignment.CenterStart,
    ) {
        words(if (lit) style.copy(textDecoration = TextDecoration.Underline) else style, if (lit || state.pressed) colors.text else color, state.hovered)
    }
}

/**
 * How the artist and the album share a line [room] px wide, free of Compose so that it can be tested: each its own
 * width while both fit; else the shorter one whole and the other the rest, or a half each when both are longer.
 */
internal fun shareLine(first: Int, second: Int, room: Int): Pair<Int, Int> {
    val half = room / 2
    return when {
        first + second <= room -> first to second
        first <= half -> first to room - first
        second <= half -> room - second to second
        else -> half to room - half
    }
}

/**
 * "Artist · Album", each a link (S-1001: the players' line under the title). Either may be missing. 1.6.0: a name too
 * long for its part of the line scrolls ([playing], [item], [turns]: [PlayingName]'s); with [stacked] (the full player,
 * the side panel) the two stand under each other when one line does not hold them both.
 */
@Composable
fun ArtistAlbumLine(
    artist: String?,
    album: String?,
    style: TextStyle,
    color: Color,
    playing: Boolean,
    modifier: Modifier = Modifier,
    onArtist: (() -> Unit)? = null,
    onAlbum: (() -> Unit)? = null,
    artistLabel: String? = null,
    albumLabel: String? = null,
    stacked: Boolean = false,
    item: Any? = null,
    turns: NameTurns = rememberNameTurns(),
) {
    val shownArtist = artist?.takeIf { it.isNotBlank() }
    val shownAlbum = album?.takeIf { it.isNotBlank() }
    if (shownArtist == null && shownAlbum == null) return
    // under each other, the words come together and their targets reach away from each other
    var artistLower by remember { mutableIntStateOf(0) }
    var albumLower by remember { mutableIntStateOf(0) }
    Layout(
        modifier = modifier,
        content = {
            if (shownArtist != null) {
                PlayingLink(shownArtist, onArtist, style, color, playing, item, turns, Modifier.layoutId(ARTIST), artistLabel) { artistLower }
            }
            if (shownArtist != null && shownAlbum != null) Text(" · ", style = style, color = color, maxLines = 1, modifier = Modifier.layoutId(DOT))
            if (shownAlbum != null) {
                PlayingLink(shownAlbum, onAlbum, style, color, playing, item, turns, Modifier.layoutId(ALBUM), albumLabel) { albumLower }
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        fun part(id: String) = measurables.firstOrNull { it.layoutId == id }
        val first = part(ARTIST)
        val second = part(ALBUM)
        if (first == null || second == null) {
            val only = (first ?: second)!!.measure(loose)
            artistLower = 0
            albumLower = 0
            return@Layout layout(constraints.constrainWidth(only.width), only.height) { only.place(0, 0) }
        }
        val dot = part(DOT)!!.measure(loose)
        val wants = first.maxIntrinsicWidth(Constraints.Infinity) to second.maxIntrinsicWidth(Constraints.Infinity)
        val room = if (constraints.hasBoundedWidth) (constraints.maxWidth - dot.width).coerceAtLeast(0) else Constraints.Infinity
        if (!stacked || room == Constraints.Infinity || wants.first + wants.second <= room) {
            val (a, b) = if (room == Constraints.Infinity) wants else shareLine(wants.first, wants.second, room)
            val row = listOf(first.measure(loose.copy(maxWidth = a)), dot, second.measure(loose.copy(maxWidth = b)))
            artistLower = 0
            albumLower = 0
            val height = row.maxOf(Placeable::height)
            layout(constraints.constrainWidth(row.sumOf(Placeable::width)), height) {
                var x = 0
                row.forEach { part ->
                    part.place(x, (height - part.height) / 2)
                    x += part.width
                }
            }
        } else {
            val top = first.measure(loose)
            val bottom = second.measure(loose)
            // the dot is a line high: what a target has more than that lies half above its words and half under them
            val above = ((top.height - dot.height) / 2).coerceAtLeast(0)
            val under = ((bottom.height - dot.height) / 2).coerceAtLeast(0)
            artistLower = above
            albumLower = -under
            val middle = top.height - above
            layout(constraints.constrainWidth(maxOf(top.width, bottom.width)), middle + bottom.height - under) {
                top.place(0, middle - top.height)
                bottom.place(0, middle)
            }
        }
    }
}

private fun Constraints.constrainWidth(width: Int): Int = width.coerceIn(minWidth, maxWidth)

private const val ARTIST = "artist"
private const val DOT = "dot"
private const val ALBUM = "album"
