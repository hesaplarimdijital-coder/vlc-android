package app.nagmedar.ui.music

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.R
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.pressScale
import app.nagmedar.ui.covers.CoverTrack
import app.nagmedar.ui.covers.rememberCover
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.currentWidthClass
import app.nagmedar.ui.shell.plus
import app.nagmedar.ui.stats.TrackStats
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.SemiBoldPlus
import java.util.Calendar
import kotlin.math.min
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

/** 1.1.0 (Ebru): how the library shows its groups: their covers in a grid, or rows beside their tracks. */
enum class MusicLayout { Grid, List }

/**
 * 1.1.0 (Ebru): the quick filters over a way in's groups: all of them; those listened to in part ("Yarım kalanlar");
 * those never played; those with a track added this year.
 */
enum class QuickFilter(val label: Int?) {
    All(null),
    Unfinished(R.string.nag_music_quick_unfinished),
    Unheard(R.string.nag_music_quick_unheard),
    ThisYear(R.string.nag_music_quick_new),
}

/** These groups through [filter], by the play counts of [stats] and the tracks' dates added in [year]. */
internal fun List<MusicGroup>.quick(filter: QuickFilter, stats: Map<String, TrackStats>, year: Int): List<MusicGroup> = when (filter) {
    QuickFilter.All -> this
    QuickFilter.Unfinished -> filter { group ->
        val heard = group.tracks.count { (stats[it.uri]?.plays ?: 0) > 0 }
        heard in 1 until group.tracks.size
    }
    QuickFilter.Unheard -> filter { group -> group.tracks.none { (stats[it.uri]?.plays ?: 0) > 0 } }
    QuickFilter.ThisYear -> filter { group -> group.tracks.any { yearAdded(it.addedAt) == year } }
}

/** The year a track was added in (seconds or milliseconds, [epochMillis]); -1 for a track without the date. */
internal fun yearAdded(addedAt: Long): Int {
    if (addedAt <= 0) return -1
    return Calendar.getInstance().apply { timeInMillis = epochMillis(addedAt) }.get(Calendar.YEAR)
}

internal fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

/** A narrow window's one button to the other way of showing the groups, named and drawn for it. */
@Composable
internal fun LayoutSwitch(state: MusicBrowserState) {
    val grid = state.layout == MusicLayout.Grid
    NagIconButton(
        if (grid) NagIcons.ListView else NagIcons.Grid,
        stringResource(if (grid) R.string.nag_music_layout_list else R.string.nag_music_layout_grid),
        { state.changeLayout(if (grid) MusicLayout.List else MusicLayout.Grid) },
        modifier = Modifier.testTag("music-layout"),
    )
}

/** The grid and the list as two buttons, the one shown pressed. */
@Composable
internal fun LayoutToggle(state: MusicBrowserState) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val grid = state.layout == MusicLayout.Grid
        NagIconButton(
            NagIcons.Grid, stringResource(R.string.nag_music_layout_grid), { state.changeLayout(MusicLayout.Grid) },
            modifier = Modifier.testTag("music-layout-grid").semantics { selected = grid }, selected = grid,
        )
        NagIconButton(
            NagIcons.ListView, stringResource(R.string.nag_music_layout_list), { state.changeLayout(MusicLayout.List) },
            modifier = Modifier.testTag("music-layout-list").semantics { selected = !grid }, selected = !grid,
        )
    }
}

/**
 * 1.1.0 (Ebru): a group's listening trace: a tick for each track (at most [MAX_TICKS]: a longer album's tracks share
 * them in turn), those played in the text's colour, those never played in a controls' edge's (each at least 3:1 on the
 * page, apart from each other), the one that plays taller in the accent. TalkBack hears how many of the tracks were
 * played.
 */
@Composable
internal fun ListeningTrace(
    tracks: List<Track>,
    stats: Map<String, TrackStats>,
    playing: String?,
    modifier: Modifier = Modifier,
    /** 1.1.1 (the design): each tick this wide, [gap] apart (a row's); null: the ticks share the whole width (a cover's). */
    tick: Dp? = null,
    gap: Dp = 3.dp,
    /** 1.1.2 (the design's tablet page): the trace's height, the one that plays as tall; the others [low] (at most as tall). */
    height: Dp = 8.dp,
    low: Dp = 4.dp,
) {
    val colors = NagTheme.colors
    // 1.1.1 (the design): the playing group's played ticks in the ink, another's in the third text colour, the unplayed faint
    val playsHere = remember(tracks, playing) { playing != null && tracks.any { it.uri == playing } }
    val accent = colors.accent
    val heard = if (playsHere) accent else colors.textTertiary
    val unheard = colors.text.copy(alpha = 0.14f)
    val played = remember(tracks, stats) { tracks.count { (stats[it.uri]?.plays ?: 0) > 0 } }
    val said = stringResource(R.string.nag_music_trace, played, tracks.size)
    Canvas(modifier.height(height).clearAndSetSemantics { contentDescription = said }) {
        val total = tracks.size
        val gap = gap.toPx()
        // a row's ticks as many as its width holds, a longer album's spread over them
        val fits = tick?.let { ((size.width + gap) / (it.toPx() + gap)).toInt().coerceAtLeast(1) } ?: MAX_TICKS
        val count = min(total, min(MAX_TICKS, fits))
        if (count == 0) return@Canvas
        val width = tick?.toPx() ?: ((size.width - gap * (count - 1)) / count).coerceAtLeast(1f)
        val tall = size.height
        val low = low.toPx().coerceAtMost(tall)
        for (i in 0 until count) {
            // the tracks this tick stands for: one each up to MAX_TICKS, else a run of them; the one that plays is never
            // left out, and a run counts as played once half of it was
            val from = i * total / count
            val to = (i + 1) * total / count
            var heardHere = 0
            var now = false
            for (k in from until to) {
                if ((stats[tracks[k].uri]?.plays ?: 0) > 0) heardHere++
                if (tracks[k].uri == playing) now = true
            }
            val height = if (now) tall else low
            val colour = when {
                now -> accent
                heardHere * 2 >= to - from -> heard
                else -> unheard
            }
            drawRoundRect(colour, Offset(i * (width + gap), (size.height - height) / 2), Size(width, height), CornerRadius(2.dp.toPx()))
        }
    }
}

/** A group's cover: its first track's album cover, or a sign of an album on the raised surface while there is none. */
@Composable
internal fun GroupCover(group: MusicGroup, modifier: Modifier = Modifier, corner: Dp = 6.dp, read: Dp = 176.dp) {
    val colors = NagTheme.colors
    val first = group.tracks.firstOrNull()
    val track = remember(first) { first?.let(CoverTrack::of) }
    val px = with(LocalDensity.current) { read.roundToPx() }
    val image = rememberCover(track, px)
    Box(modifier.clip(RoundedCornerShape(corner)).background(colors.surfaceRaised), contentAlignment = Alignment.Center) {
        if (image != null) {
            Image(image, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(NagIcons.Albums, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(28.dp))
        }
    }
}

/**
 * What the grid needs of the browser: a group's name and line; [letters], the groups are in the alphabet's order (the
 * albums, the artists, the genres, the composers) and go under their first letters.
 */
@Immutable
internal class GroupGridWords(
    val title: @Composable (MusicGroup) -> String,
    val line: @Composable (MusicGroup) -> String,
    val letters: Boolean = false,
    /** The name the groups are in order by: an album's artist, another group's own name. */
    val sortName: (MusicGroup) -> String? = { it.title },
    /** The heading of the groups without that name, at the end ("Bilinmeyen sanatçı"). */
    val nameless: @Composable () -> String = { "#" },
    /** How many groups a letter has, as TalkBack hears it ("5 albüm"). */
    val count: @Composable (Int) -> String = { it.toString() },
    /** 1.6.0: the artists: their pictures are round ([ArtistArt]), an album's cover square. */
    val round: Boolean = false,
)

/**
 * [items] in runs under their first letters, as the reader's alphabet ([locale]) tells letters apart: in Turkish "Ç" apart
 * from "C" and "İ" from "I", in English "Ç" (and a letter that does not come apart into a letter and its marks, as "Ø"
 * may, when the alphabet files it there) under "C", as the items' order has them; one that starts with a digit or a
 * sign under "#"; those without the name at all (the order puts them last) under [nameless].
 */
internal fun <T> letterRanges(items: List<T>, name: (T) -> String?, locale: java.util.Locale, nameless: String): List<Pair<String, IntRange>> {
    val collator = java.text.Collator.getInstance(locale).apply { strength = java.text.Collator.PRIMARY }
    fun letter(item: T): String = name(item)?.takeIf { it.isNotBlank() }?.let { letterOf(it, locale, collator) } ?: nameless
    val out = ArrayList<Pair<String, IntRange>>(30)
    var i = 0
    while (i < items.size) {
        val letter = letter(items[i])
        var j = i + 1
        while (j < items.size && sameLetter(letter(items[j]), letter, collator, nameless)) j++
        out += letter to (i until j)
        i = j
    }
    return out
}

/** Whether [a] goes under the heading [b]: the same, or letters the alphabet does not tell apart. */
private fun sameLetter(a: String, b: String, collator: java.text.Collator, nameless: String): Boolean =
    a == b || (a != "#" && b != "#" && a != nameless && b != nameless && collator.equals(a, b))

/**
 * A name's first letter in capitals; one its alphabet ([collator], at primary strength) does not tell from the letter
 * without its marks goes under that one ("Ç" under "C" in English, apart in Turkish). "#" for a name without a letter
 * first.
 */
internal fun letterOf(title: String?, locale: java.util.Locale, collator: java.text.Collator): String {
    val first = title?.trim()?.firstOrNull() ?: return "#"
    if (!first.isLetter()) return "#"
    val letter = first.toString().uppercase(locale)
    // a single letter left once the marks go: a Hangul syllable falls apart into its jamo, and stays whole
    val bare = java.text.Normalizer.normalize(letter, java.text.Normalizer.Form.NFD).replace(MARKS, "")
    return if (bare.length == 1 && bare != letter && collator.equals(bare, letter)) bare else letter
}

/** The combining marks a decomposed letter carries. */
private val MARKS = Regex("\\p{M}+")

/**
 * 1.1.0 (Ebru): a way in's groups as their covers, two across on a phone and as many as fit on a wider window; under
 * each its name, its line and its [ListeningTrace]. A tap opens it ([onOpen]); a right click or a long press its menu.
 * [leading] (the page's band, a phone's header) spans the grid above them, edge to edge, scrolling with it. 1.1.1 (the
 * design's phone page): on a phone the covers are two across between 16 dp at the start and the room of the letters'
 * wave at the end ([LetterWave]), under the chips at the top ([chipsRoom]: where a letter or a group scrolled to stops).
 * 1.6.0 (Y8): one grid from the first cover to the last: a letter no longer starts a row (with two across every letter
 * with an odd number of albums left a hole); the wave alone tells the letters.
 */
@Composable
internal fun GroupGrid(
    groups: List<MusicGroup>,
    words: GroupGridWords,
    stats: Map<String, TrackStats>,
    playing: String?,
    onOpen: (MusicGroup) -> Unit,
    menu: (MusicGroup) -> List<MenuEntry>,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    /** A group to scroll to once (a player's link), [onRevealed] when it is in sight. */
    reveal: String? = null,
    onRevealed: () -> Unit = {},
    /** 1.1.1: what a phone's chips cover at the grid's top. */
    chipsRoom: Dp = 0.dp,
    /** 1.1.2 (the design's tablet page): a group played from its cover's button, which a pointer resting on it brings. */
    onPlay: ((MusicGroup) -> Unit)? = null,
    /** 1.6.0: the chosen tab tapped again ([OnAgain]). */
    tops: SharedFlow<Unit>? = null,
) {
    val dimens = NagTheme.dimens
    val compact = currentWidthClass() == WidthClass.Compact
    val gridState = rememberLazyGridState()
    val reduced = NagTheme.motion.reduced
    val density = LocalDensity.current
    val room = with(density) { chipsRoom.roundToPx() }
    OnAgain(tops) { if (reduced) gridState.scrollToItem(0) else gridState.animateScrollToItem(0) }
    val side = dimens.pagePadding
    val locale = app.nagmedar.ui.library.currentLocale()
    val nameless = words.nameless()
    val first = if (leading != null) 1 else 0
    // 1.1.1: the letters' wave down a phone's grid; 1.1.2: a tablet's too, its letters written
    val alphabet = rememberAlphabet()
    // 1.6.0: a letter is where its first cover is
    val letters = remember(groups, words.letters, words.sortName, locale, nameless, alphabet, first) {
        if (!words.letters) emptyList() else waveLetters(
            letterRanges(groups, words.sortName, locale, nameless).map { (letter, range) -> LetterRun(letter, range.last - range.first + 1, range.first + first) },
            alphabet,
        )
    }
    val wave = letters.count { it.count > 0 } >= 2
    LaunchedEffect(reveal, groups) {
        val key = reveal ?: return@LaunchedEffect
        val index = groups.indexOfFirst { it.key == key }
        if (index >= 0) {
            val item = index + first
            if (reduced) gridState.scrollToItem(item, -room) else gridState.animateScrollToItem(item, -room)
            onRevealed()
        }
    }
    // the covers the reader was at stay in sight as the number of columns changes (the inspector sliding in, a window
    // resized, the sidebar folding): each new number starts the first line where it puts the first item shown, a line
    // earlier at a time, and a slide of several steps would carry the grid back towards its top
    val anchor = remember { GridAnchor() }
    val currentGroups by rememberUpdatedState(groups)
    val hasLeading by rememberUpdatedState(leading != null)
    LaunchedEffect(gridState) {
        launch {
            snapshotFlow { gridState.isScrollInProgress }.collect { scrolling ->
                if (scrolling) return@collect
                // the reader's own scroll (a fling, a tap on a letter, the reveal), not the grid's own way back
                if (anchor.restoring) anchor.restoring = false else anchor.key = firstFullyShown(gridState)
            }
        }
        snapshotFlow { gridState.layoutInfo.maxSpan }.collect { span ->
            val key = anchor.key
            if (anchor.span != 0 && span != anchor.span && key != null) {
                val index = if (key == GRID_LEADING) 0 else currentGroups.indexOfFirst { it.key == key }.let { i ->
                    if (i < 0) -1 else i + if (hasLeading) 1 else 0
                }
                if (index >= 0) {
                    anchor.restoring = true
                    gridState.scrollToItem(index)
                }
            }
            anchor.span = span
        }
    }
    // 1.1.2 (the design's tablet page): a tablet's covers between the page's margin and the wave's room, five across
    val start = if (compact) 16.dp else WIDE_MARGIN
    val end = if (compact) (if (wave) WAVE_ROOM else 16.dp) else if (wave) WIDE_WAVE_ROOM else WIDE_MARGIN
    val bottom = LocalShellBottomPadding.current
    val scope = rememberCoroutineScope()
    Box(modifier) {
        LazyVerticalGrid(
            columns = if (compact) GridCells.Fixed(2) else GridCells.Adaptive(128.dp),
            modifier = Modifier.fillMaxSize().testTag("music-grid"),
            state = gridState,
            contentPadding = PaddingValues(start = start, end = end, top = 0.dp, bottom = 16.dp) + bottom,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
            // the rows keep their gaps themselves: a phone's 18 dp under the covers, a tablet's 16 (the design's)
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            if (leading != null) {
                item(key = GRID_LEADING, span = { GridItemSpan(maxLineSpan) }, contentType = GRID_LEADING) {
                    // edge to edge: past the grid's side padding
                    Box(Modifier.bleed(start, end)) { leading() }
                }
            }
            items(groups, key = { it.key }, contentType = { GRID_GROUP }) { group ->
                ContextMenuArea(entries = { menu(group) }, accessibilityLabel = stringResource(R.string.nag_more_actions)) {
                    GroupCard(
                        group, words.title(group), words.line(group), stats, playing,
                        Modifier.padding(bottom = if (compact) 18.dp else 16.dp),
                        wide = !compact,
                        onPlay = onPlay?.let { play -> { play(group) } },
                        round = words.round,
                    ) { onOpen(group) }
                }
            }
        }
        if (wave) {
            val waveGap = with(density) { 8.dp.roundToPx() }
            // 1.6.0: the letter jumped to stays the wave's until the grid moves: its first cover may stand after another
            // letter's in the row now at the top, or at the grid's end below it (TalkBack's slider would never pass it)
            val jumped = remember(letters) { mutableStateOf<GridJump?>(null) }
            LetterWave(
                letters,
                current = {
                    val items = gridState.layoutInfo.visibleItemsInfo
                    val under = items.firstOrNull { it.offset.y + it.size.height > room }?.index ?: gridState.firstVisibleItemIndex
                    jumped.value?.takeIf { it.at(gridState) }?.letter ?: currentWaveLetter(letters, under)
                },
                onJump = { letter ->
                    scope.launch {
                        gridState.scrollToItem(letter.index, -room)
                        jumped.value = GridJump(letters.indexOf(letter), gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
                    }
                },
                top = {
                    val head = gridState.layoutInfo.visibleItemsInfo.firstOrNull()?.takeIf { it.index == 0 && leading != null }
                    maxOf(room, (head?.let { it.offset.y + it.size.height } ?: 0) + if (compact) waveGap else 0)
                },
                bottom = { gridState.layoutInfo.viewportSize.height - with(density) { bottom.calculateBottomPadding().roundToPx() } - waveGap },
                modifier = Modifier.align(Alignment.TopEnd).padding(end = if (compact) 0.dp else WIDE_MARGIN),
                style = if (compact) WaveStyle.Phone else WaveStyle.Named,
                // a tablet's letters in sight: from the first row's to the last's
                range = if (compact) null else ({
                    val info = gridState.layoutInfo
                    val items = info.visibleItemsInfo
                    val first = items.firstOrNull { it.offset.y + it.size.height > room }?.index ?: gridState.firstVisibleItemIndex
                    val last = items.lastOrNull { it.offset.y < info.viewportEndOffset - info.afterContentPadding }?.index ?: first
                    currentWaveLetter(letters, first)..currentWaveLetter(letters, last)
                }),
            )
        }
    }
}

/** 1.6.0: the wave's [letter] (its place among the letters) the grid was taken to, and where the grid stood then. */
private class GridJump(val letter: Int, private val item: Int, private val offset: Int) {
    fun at(state: LazyGridState): Boolean = state.firstVisibleItemIndex == item && state.firstVisibleItemScrollOffset == offset
}

/** What the grid shows first, all of it: the item a change of columns keeps in sight ([GroupGrid]). */
private class GridAnchor {
    var key: Any? = null
    var span = 0
    var restoring = false
}

/** The key of the first item [state] shows whole (its top in sight), else of the first shown at all. */
private fun firstFullyShown(state: LazyGridState): Any? {
    val items = state.layoutInfo.visibleItemsInfo
    return (items.firstOrNull { it.offset.y >= 0 } ?: items.firstOrNull())?.key
}

/**
 * A letter over the rows it starts: the letter large in Bodoni's italic and a rule; a heading for TalkBack, which hears how
 * many there are ([said]: "C, 5 albüm"; written at the rule's end until 1.6.0).
 */
@Composable
internal fun LetterHeading(letter: String, said: String, modifier: Modifier = Modifier) {
    val colors = NagTheme.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 40.dp).clearAndSetSemantics {
            heading()
            contentDescription = "$letter, $said"
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // a letter in the ink, or the nameless groups' words ("Bilinmeyen sanatçı"): the rule keeps its room
        Text(letter, style = letterStyle(), color = colors.accentText, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 280.dp))
        Box(Modifier.padding(start = 12.dp).weight(1f).height(1.dp).background(colors.borderStrong))
    }
}

/**
 * One group of the grid: its cover, name, line and trace, one target. 1.1.2 (the design's tablet page): a tablet's
 * ([wide]) name a size smaller; a pointer resting on it (or the keyboard's focus) brings the ink's play button on its
 * cover, which plays it ([onPlay]). 1.6.0: an artist's picture [round], the words in the middle under it; without its
 * listening [trace] on an artist's page; a long name takes a second line (D2).
 */
@Composable
internal fun GroupCard(
    group: MusicGroup,
    title: String,
    line: String,
    stats: Map<String, TrackStats>,
    playing: String?,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
    onPlay: (() -> Unit)? = null,
    round: Boolean = false,
    trace: Boolean = true,
    onOpen: () -> Unit,
) {
    val colors = NagTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(10.dp)
    val playsHere = remember(group, playing) { playing != null && group.tracks.any { it.uri == playing } }
    val glyph = remember { MutableInteractionSource() }
    val glyphState = glyph.collectState()
    Column(
        modifier
            .fillMaxWidth()
            .pressScale(state.pressed)
            .focusRing(state, shape)
            .nagClickable(interaction, onOpen),
    ) {
        // 1.1.1 (the design): the playing group's cover in the ink's ring
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            if (round) {
                ArtistArt(group, letter = 56f, Modifier.fillMaxSize().roundRing(playsHere, colors.accent), read = 176.dp)
            } else {
                GroupCover(group, Modifier.fillMaxSize().coverRing(playsHere, colors.accent, 6.dp))
            }
            if (onPlay != null && (state.hovered || state.focused || glyphState.hovered || glyphState.focused)) {
                InkPlayButton(stringResource(R.string.nag_play) + ": " + title, onPlay, Modifier.align(Alignment.BottomEnd).padding(8.dp), side = 44.dp, interaction = glyph)
            }
        }
        Spacer(Modifier.height(10.dp))
        val words = if (round) Modifier.fillMaxWidth() else Modifier
        val align = if (round) TextAlign.Center else TextAlign.Start
        Text(title, style = if (wide) designText(14f, 19f, SemiBoldPlus) else designText(15f, 20f, SemiBoldPlus), color = colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis,
            textAlign = align, modifier = words)
        ArtistFirstLine(line, group.artist, designText(13f, 18f), colors.textSecondary, words, maxLines = if (largeText()) 2 else 1, align = align)
        if (trace) {
            Spacer(Modifier.height(8.dp))
            ListeningTrace(group.tracks, stats, playing, Modifier.fillMaxWidth())
        }
    }
}

/**
 * 1.6.0: a group's [line]; in one that starts with its [artist] ("Çeşitli Sanatçılar · 2018") what follows, the year first, is
 * never cut and never starts a line with its dot. Where the two do not share a line: with two allowed ([maxLines], large
 * text) the artist has the first, the rest the second, without the dot; with one the artist is cut short. Any other line
 * takes [maxLines].
 */
@Composable
internal fun ArtistFirstLine(line: String, artist: String?, style: TextStyle, color: Color, modifier: Modifier = Modifier, maxLines: Int = 1, align: TextAlign = TextAlign.Start) {
    val rest = if (artist.isNullOrEmpty() || !line.startsWith("$artist · ")) null else line.substring(artist.length)
    if (rest == null) {
        Text(line, style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis, textAlign = align, modifier = modifier)
        return
    }
    if (maxLines > 1) {
        Layout(
            content = {
                // (a name wider than the line, at the largest text, wraps itself)
                Text(artist.orEmpty(), style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
                Text(rest, style = style, color = color, maxLines = 1, softWrap = false)
                Text(rest.removePrefix(" · "), style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = modifier.clearAndSetSemantics { text = AnnotatedString(line) },
        ) { (name, after, under), constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val together = name.maxIntrinsicWidth(Constraints.Infinity) + after.maxIntrinsicWidth(Constraints.Infinity) <= constraints.maxWidth
            val first = name.measure(loose)
            val second = (if (together) after else under).measure(loose)
            val width = if (together) first.width + second.width else maxOf(first.width, second.width)
            val height = if (together) maxOf(first.height, second.height) else first.height + second.height
            layout(constraints.constrainWidth(width), constraints.constrainHeight(height)) {
                first.placeRelative(0, 0)
                if (together) second.placeRelative(first.width, 0) else second.placeRelative(0, first.height)
            }
        }
        return
    }
    // one text to TalkBack
    Row(modifier.clearAndSetSemantics { text = AnnotatedString(line) }) {
        Text(artist.orEmpty(), style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Text(rest, style = style, color = color, maxLines = 1, softWrap = false)
    }
}

/** [start] and [end] wider than the room it is given: an item that reaches past its list's padding, edge to edge. */
internal fun Modifier.bleed(start: Dp, end: Dp = start): Modifier = layout { measurable, constraints ->
    val extra = (start + end).roundToPx()
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = (constraints.minWidth + extra).coerceAtLeast(0),
            maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth + extra else constraints.maxWidth,
        ),
    )
    layout(constraints.constrainWidth(placeable.width - extra), placeable.height) { placeable.placeRelative(-start.roundToPx(), 0) }
}

/** A group's ticks at most: a longer album's are spread over it. */
private const val MAX_TICKS = 24

/** The key of the grid's first item that is not a group; no group's key holds a NUL. */
private const val GRID_LEADING = "\u0000grid-leading"

/** Before a letter's first group's key: a letter's key in the grid. */
internal const val LETTER_KEY = "\u0000letter-"

/** The grid's kinds of items, for the lazy grid's reuse. */
private const val GRID_GROUP = "group"
