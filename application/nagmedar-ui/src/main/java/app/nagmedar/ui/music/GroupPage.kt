package app.nagmedar.ui.music

import android.content.res.Resources
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import app.nagmedar.ui.R
import app.nagmedar.ui.components.LinkText
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MenuPopup
import app.nagmedar.ui.components.MoreButton
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.TooltipArea
import app.nagmedar.ui.components.toActionGroups
import app.nagmedar.ui.covers.CoverTrack
import app.nagmedar.ui.covers.rememberCover
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.library.formatDuration
import app.nagmedar.ui.shell.OnReselect
import app.nagmedar.ui.stats.TrackStats
import app.nagmedar.ui.theme.BodoniHeadline
import app.nagmedar.ui.theme.NagTheme
import kotlinx.coroutines.flow.SharedFlow

// 1.6.0: what every open group's page has (an album's, an artist's, a genre's…): a menu of its own, its header on a wide
// window with Oynat and Karıştır of its own tracks, an artist's round picture; and the chosen tab tapped again.

/** 1.6.0: the group's page on screen, its own [menu] with it: a phone's chips show both. */
@Stable
internal class OpenedGroup(val view: MusicView, val group: MusicGroup, val menu: () -> List<MenuEntry>)

/**
 * 1.6.0: runs [action], which takes a list to its top, when Müzik's entry is tapped again ([OnReselect]) or the chosen tab
 * is with no group open ([tops], [MusicBrowserState.again]); not while a page covers the list ([enabled] false).
 */
@Composable
internal fun OnAgain(tops: SharedFlow<Unit>?, enabled: Boolean = true, action: suspend () -> Unit) {
    val active by rememberUpdatedState(enabled)
    val latest by rememberUpdatedState(action)
    OnReselect { if (active) latest() }
    LaunchedEffect(tops) { tops?.collect { if (active) latest() } }
}

/**
 * 1.6.0: an open group's own menu (its "⋮"): its [tracks] in the page's order next, to the queue, to a list, converted,
 * their tags; an album's artist; [cover]'s entries (an album's); their files shared, shown, deleted. Its "Oynat" is the
 * page's own button.
 */
internal fun pageMenu(res: Resources, view: MusicView, group: MusicGroup, tracks: List<Track>, actions: MusicActions, cover: List<MenuEntry>): List<MenuEntry> =
    tracksMenu(
        res, tracks, actions, play = false, more = artistEntry(res, view, group) + (if (cover.isEmpty()) cover else listOf(MenuEntry.Separator) + cover),
        delete = actions.deleting(view, group),
    )

/** 1.6.0: "Sanatçıya git" of an album's menu; nothing for another group, or an album without an artist. */
internal fun artistEntry(res: Resources, view: MusicView, group: MusicGroup): List<MenuEntry> {
    val link = (if (view == MusicView.Albums) MusicLinks.artistOf(group) else null) ?: return emptyList()
    return listOf(MenuEntry.Separator, MenuEntry.Item(res.getString(R.string.nag_music_go_artist), { MusicLinks.open(link) }, icon = NagIcons.Artists))
}

/**
 * A group page's line after an album's artist: "1999 · 3 parça · 20 dk", "4 albüm · 38 parça", "3 parça · 20 dk" (1.6.0:
 * the length once; it was there twice).
 */
@Composable
internal fun pageLine(group: MusicGroup, view: MusicView): String {
    val tracks = pluralStringResource(R.plurals.nag_tracks_count, group.tracks.size, group.tracks.size)
    val minutes = remember(group) { (group.tracks.sumOf { it.durationMs.coerceAtLeast(0) } / 60_000).toInt() }
    val length = if (minutes > 0) stringResource(R.string.nag_duration_minutes, minutes) else formatDuration(group.durationMs)
    return when (view) {
        MusicView.Albums -> listOfNotNull(group.year?.toString(), tracks, length)
        MusicView.Artists -> listOf(groupLine(group, view))
        MusicView.Folders -> listOf(groupLine(group, view), length)
        else -> listOf(tracks, length)
    }.joinToString(" · ")
}

/**
 * 1.6.0 (the design's artist): an artist's picture, round, where an album's is square: the newest album's cover; the
 * initial on the selection's colour while there is none. [letter]: the initial's size.
 */
@Composable
internal fun ArtistArt(group: MusicGroup, letter: Float, modifier: Modifier = Modifier, read: Dp = 96.dp) {
    val colors = NagTheme.colors
    val track = remember(group.key, group.tracks) { group.tracks.maxByOrNull { it.year ?: 0 }?.let(CoverTrack::of) }
    val image = rememberCover(track, with(LocalDensity.current) { read.roundToPx() })
    Box(modifier.clip(CircleShape).background(colors.selection), contentAlignment = Alignment.Center) {
        if (image != null) {
            Image(image, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(
                initialOf(group.title),
                style = TextStyle(fontFamily = BodoniHeadline, fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic, fontSize = NagTheme.type.size(letter)),
                color = colors.onSelection,
                maxLines = 1,
                // the name stands beside it
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

/** A name's first letter or digit in capitals; "#" for none. */
internal fun initialOf(title: String?): String = title?.trim()?.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "#"

/** The playing artist's round picture in the ink's ring ([coverRing]'s). */
internal fun Modifier.roundRing(on: Boolean, color: Color, gap: Dp = 3.dp, width: Dp = 2.dp): Modifier =
    if (!on) this else drawBehind { drawCircle(color, radius = size.minDimension / 2f + gap.toPx() + width.toPx() / 2f, style = Stroke(width.toPx())) }

/** From this width a group's header is one line: its picture and name, then its buttons. */
private val ONE_LINE_FROM = 640.dp

/**
 * An open group's header on a wide window (1.1.2, the design's album pane; 1.6.0, the design's artist page): the way back
 * ([onBack]: over the groups; none beside them), the album's cover (its menu changes it) or the artist's picture, the name
 * in Bodoni's italic and its line, an album's artist a link to their page ([onArtist]) and its listening trace; Oynat and
 * Karıştır of the group's own tracks (until 1.5.0 the page's own played every group listed), [tools], and "⋯" with the
 * group's [menu], a right click's too. In a narrow pane the buttons stand under the name.
 */
@Composable
internal fun WideGroupHeader(
    group: MusicGroup,
    view: MusicView,
    stats: Map<String, TrackStats>,
    playing: String?,
    onPlay: (() -> Unit)?,
    onShuffle: (() -> Unit)?,
    menu: () -> List<MenuEntry>,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backLabel: String = stringResource(R.string.nag_music_back),
    onArtist: (() -> Unit)? = null,
    tools: @Composable () -> Unit = {},
) {
    val title = groupTitle(group, view)
    ContextMenuArea(entries = menu, modifier = modifier.fillMaxWidth().testTag("music-group-header"), accessibilityLabel = stringResource(R.string.nag_more_actions)) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            val oneLine = maxWidth >= ONE_LINE_FROM
            // what stands first without the way back is in line with what the page has under it
            val start = Modifier.padding(start = 8.dp)
            val back: @Composable () -> Unit = {
                if (onBack != null) NagIconButton(NagIcons.ChevronLeft, backLabel, onBack, Modifier.testTag("music-back"))
            }
            val pills: @Composable () -> Unit = {
                PlayPill(onPlay)
                ShufflePill(onShuffle)
            }
            val more: @Composable () -> Unit = {
                MoreButton(groups = { menu().toActionGroups() }, modifier = Modifier.testTag("music-group-menu"), title = title)
            }
            if (oneLine) {
                Row(Modifier.fillMaxWidth().then(if (onBack == null) start else Modifier), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    back()
                    GroupPicture(group, view, 80.dp)
                    GroupWords(group, view, title, stats, playing, onArtist, large = true, Modifier.weight(1f).padding(start = 6.dp))
                    pills()
                    tools()
                    more()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth().then(if (onBack == null) start else Modifier), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        back()
                        GroupPicture(group, view, 64.dp)
                        GroupWords(group, view, title, stats, playing, onArtist, large = false, Modifier.weight(1f).padding(start = 6.dp))
                        more()
                    }
                    Row(start.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pills()
                        Box(Modifier.weight(1f))
                        tools()
                    }
                }
            }
        }
    }
}

/** An album's cover, a click on it its menu; an artist's round picture; another group's sign. */
@Composable
internal fun GroupPicture(group: MusicGroup, view: MusicView, side: Dp) {
    when (view) {
        MusicView.Albums -> AlbumCover(group, side = side)
        MusicView.Artists -> ArtistArt(group, side.value * 0.42f, Modifier.size(side), read = side * 1.5f)
        else -> GroupSign(view, group.title, side)
    }
}

@Composable
private fun GroupWords(
    group: MusicGroup,
    view: MusicView,
    title: String,
    stats: Map<String, TrackStats>,
    playing: String?,
    onArtist: (() -> Unit)?,
    large: Boolean,
    modifier: Modifier,
) {
    val colors = NagTheme.colors
    val type = NagTheme.type
    Column(modifier) {
        Text(
            title,
            style = if (large) {
                type.masthead.copy(fontSize = type.size(42f), lineHeight = type.size(46f), letterSpacing = (-0.01).em)
            } else {
                TextStyle(fontFamily = BodoniHeadline, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = type.size(28f), lineHeight = type.size(34f))
            },
            color = colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        PageLine(group, view, onArtist)
        if (view == MusicView.Albums && group.tracks.isNotEmpty()) {
            // 1.6.0: how many of the tracks were played, said by the ticks alone; in words under a resting pointer (and to TalkBack)
            val played = remember(group, stats) { group.tracks.count { (stats[it.uri]?.plays ?: 0) > 0 } }
            TooltipArea(stringResource(R.string.nag_music_trace, played, group.tracks.size), Modifier.padding(top = 6.dp), showOnFocus = false) {
                ListeningTrace(group.tracks, stats, playing, Modifier.width(traceWidth(group.tracks.size, 8.dp, 2.dp)), tick = 8.dp, gap = 2.dp, height = 6.dp)
            }
        }
    }
}

/** A group page's line, an album's artist in it a link to their page. */
@Composable
internal fun PageLine(group: MusicGroup, view: MusicView, onArtist: (() -> Unit)?, size: Float = 14f, line: Float = 20f) {
    val colors = NagTheme.colors
    val style = designText(size, line)
    val rest = pageLine(group, view)
    val artist = group.artist?.takeIf { view == MusicView.Albums && it.isNotBlank() }
    if (artist == null) {
        Text(rest, style = style, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        return
    }
    val link: @Composable (Int) -> Unit = { lines ->
        LinkText(artist, onArtist, style, colors.textSecondary, clickLabel = stringResource(R.string.nag_music_go_artist), maxLines = lines)
    }
    // the artist's name whole: where the two do not share a line, the rest stands under it ("Kadri Erde… · 1999" on a phone)
    val measurer = rememberTextMeasurer()
    BoxWithConstraints {
        val room = constraints.maxWidth
        // (a short name's link is a target's width all the same)
        val least = if (onArtist == null) 0 else with(LocalDensity.current) { NagTheme.dimens.minTarget.roundToPx() }
        val together = remember(artist, rest, style, room, least) {
            fun wide(text: String) = measurer.measure(text, style, maxLines = 1, softWrap = false).size.width
            maxOf(wide(artist), least) + wide(" · $rest") <= room
        }
        if (together) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                link(1)
                Text(" · $rest", style = style, color = colors.textSecondary, maxLines = 1, softWrap = false)
            }
        } else {
            // the link is a finger's height: the line under it comes up to the name, not to the target's foot
            val air = if (onArtist == null) 0.dp else ((NagTheme.dimens.minTarget - line.dp) / 2 - 2.dp).coerceAtLeast(0.dp)
            Column(verticalArrangement = Arrangement.spacedBy(-air)) {
                // as many lines as it takes: beside a wide header's buttons there may be 120 dp
                link(Int.MAX_VALUE)
                Text(rest, style = style, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** 1.6.0: the table's columns from an open group's page, whose toolbar has gone with the groups: an icon, the toolbar's menu. */
@Composable
internal fun ColumnsIconButton(state: MusicBrowserState) {
    val labels = MusicColumn.entries.associateWith { stringResource(it.label) }
    val words = rememberColumnMenuWords()
    var open by remember { mutableStateOf(false) }
    var anchor by remember { mutableIntStateOf(0) }
    Box(Modifier.onSizeChanged { anchor = it.height }) {
        NagIconButton(NagIcons.Columns, stringResource(R.string.nag_music_columns), { open = true }, Modifier.testTag("music-columns"), selected = open)
        MenuPopup(visible = open, onDismiss = { open = false }, entries = if (open) columnMenu(state, labels, words) else emptyList(), offset = IntOffset(0, anchor))
    }
}

/** 1.6.0: the bars of the track that plays, in place of its number. */
@Composable
internal fun PlayingBars(modifier: Modifier = Modifier, side: Dp = 14.dp) {
    val ink = NagTheme.colors.accent
    Box(
        modifier.size(side).drawBehind {
            val w = size.width * 2.6f / 16f
            val r = CornerRadius(size.width / 16f)
            listOf(2f to 6f, 6.7f to 2f, 11.4f to 8f).forEach { (x, top) ->
                drawRoundRect(
                    ink, Offset(size.width * x / 16f, size.height * top / 16f),
                    Size(w, size.height * (14f - top) / 16f), r,
                )
            }
        },
    )
}
