package app.nagmedar.ui.podcast

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.R
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.covers.CoverTile
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import kotlinx.coroutines.launch

// 1.6.0: the shelves over the subscriptions, a way back to what was half heard and to what is new; only Android Auto had it.

/** The new episodes listed before "Tümü": on a phone, in a wide window. */
internal const val FRESH_PHONE = 3
internal const val FRESH_WIDE = 5

/** The new episodes of one item of the list: all of them opened are laid out as they scroll into view. */
private const val FRESH_CHUNK = 10

/** A shelf as the pieces of a list or a grid, each with its key. */
internal class ShelfPiece(val key: String, val content: @Composable () -> Unit)

/**
 * The shelves as the first items of the subscriptions' list or grid, none when both are empty: "Devam et", at most ten
 * cards side by side; "Yeni bölümler", the first [few] of them and "Tümü" ([all]: every one, the list grown in place);
 * then the subscriptions' own heading, which without shelves the page's tab is. [pad]: what an item of that list or
 * grid keeps for itself around its words, for its hover and focus, so that they stand on the page's [margin].
 */
@Composable
internal fun shelfPieces(shelves: PodcastShelves, downloads: Map<Long, DownloadProgress>, actions: PodcastActions, year: Int, margin: Dp, pad: Dp, few: Int, all: Boolean, onAll: (Boolean) -> Unit): List<ShelfPiece> {
    if (shelves.isEmpty) return emptyList()
    val dates = rememberEpisodeDates(year)
    return buildList {
        if (shelves.continuing.isNotEmpty()) add(ShelfPiece("shelf-continue") { ContinueShelf(shelves, downloads, actions, dates, margin, pad) })
        if (shelves.fresh.isNotEmpty()) {
            val shown = if (all) shelves.fresh else shelves.fresh.take(few)
            shown.chunked(FRESH_CHUNK).forEachIndexed { index, rows ->
                add(
                    ShelfPiece("shelf-new-$index") {
                        Column {
                            if (index == 0) {
                                ShelfHead(stringResource(R.string.nag_pod_shelf_new), pad, Modifier.widthIn(max = ShelfWidth)) {
                                    if (shelves.fresh.size > few) {
                                        ShelfLink(stringResource(if (all) R.string.nag_pod_less else R.string.nag_pod_shelf_all), { onAll(!all) }, Modifier.testTag("podcast-shelf-all"))
                                    }
                                }
                            }
                            rows.forEach { ShelfRow(it, shelves, downloads, actions, dates, pad, Modifier.widthIn(max = ShelfWidth)) }
                        }
                    },
                )
            }
        }
        add(ShelfPiece("shelf-subscriptions") { ShelfHead(stringResource(R.string.nag_pod_tab_subscriptions), pad) {} })
    }
}

/** The widest a new episode's row gets, as the lists of the page. */
private val ShelfWidth = 960.dp

/** A shelf's name, on the page's margin as its rows' words are, and what is at its end. */
@Composable
private fun ShelfHead(title: String, pad: Dp, modifier: Modifier = Modifier, end: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = NagTheme.dimens.minTarget.coerceAtLeast(40.dp)).padding(start = pad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = NagTheme.type.title, color = NagTheme.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).semantics { heading() })
        end()
    }
}

@Composable
private fun ShelfLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .heightIn(min = dimens.minTarget.coerceAtLeast(dimens.controlHeight))
            .widthIn(min = dimens.minTarget)
            .focusRing(state, shape)
            .background(stateBackground(state), shape)
            .nagClickable(interaction, onClick, role = Role.Button)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = NagTheme.type.label, color = NagTheme.colors.accentText, maxLines = 1)
    }
}

// ---------------------------------------------------------------- "Devam et"

@Composable
private fun ContinueShelf(shelves: PodcastShelves, downloads: Map<Long, DownloadProgress>, actions: PodcastActions, dates: EpisodeDates, margin: Dp, pad: Dp) {
    val row = rememberLazyListState()
    // another episode listened to comes first: a shelf not moved by hand shows it
    row.StayAtStart(shelves.continuing.firstOrNull()?.episode?.id)
    Column(Modifier.padding(bottom = NagTheme.dimens.gapS)) {
        ShelfHead(stringResource(R.string.nag_pod_shelf_continue), pad) {
            // a mouse has no way to push the cards along
            if (NagTheme.inputMode == InputMode.Pointer && (row.canScrollBackward || row.canScrollForward)) ShelfSteps(row)
        }
        LazyRow(
            state = row,
            // from edge to edge of the page: a card cut at the margin looks like the last one
            modifier = Modifier.bleed(margin - pad).testTag("podcast-shelf-continue"),
            contentPadding = PaddingValues(horizontal = margin),
            horizontalArrangement = Arrangement.spacedBy(NagTheme.dimens.gapS),
        ) {
            items(shelves.continuing, key = { it.episode.id }) { ContinueCard(it, shelves, downloads, actions, dates) }
        }
    }
}

@Composable
private fun ShelfSteps(row: LazyListState) {
    val scope = rememberCoroutineScope()
    val reduced = NagTheme.motion.reduced
    fun step(forward: Boolean) {
        val last = row.layoutInfo.visibleItemsInfo.size.minus(1).coerceAtLeast(1)
        val to = (row.firstVisibleItemIndex + if (forward) last else -last).coerceAtLeast(0)
        scope.launch { if (reduced) row.scrollToItem(to) else row.animateScrollToItem(to) }
    }
    NagIconButton(NagIcons.ChevronLeft, stringResource(R.string.nag_pod_shelf_back), { step(false) }, enabled = row.canScrollBackward)
    NagIconButton(NagIcons.ChevronRight, stringResource(R.string.nag_pod_shelf_forward), { step(true) }, enabled = row.canScrollForward)
}

/** An episode left in the middle: its cover, its title, how much of it is left. A tap goes on with it, or pauses it while it plays. */
@Composable
private fun ContinueCard(item: ShelfEpisode, shelves: PodcastShelves, downloads: Map<Long, DownloadProgress>, actions: PodcastActions, dates: EpisodeDates) {
    val context = LocalContext.current
    val res = context.resources
    val colors = NagTheme.colors
    val (feed, episode) = item
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(NagTheme.dimens.radiusCard)
    val play = rowPlay(res, episode, shelves.playing, shelves.startingId)
    ContextMenuArea(
        entries = { shelfMenu(context, item, play, downloads, actions) },
        accessibilityLabel = res.getString(R.string.nag_pod_actions),
    ) {
        Row(
            Modifier
                .width(CARD_WIDTH)
                .heightIn(min = CARD_COVER + 16.dp)
                .focusRing(state, shape)
                .background(colors.surface, shape)
                .background(stateBackground(state), shape)
                .border(1.dp, colors.border, shape)
                .nagClickable(interaction, { if (!play.waiting) actions.onTogglePlay(feed, episode) }, role = Role.Button, onClickLabel = play.word)
                .padding(8.dp)
                .testTag("podcast-continue"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box {
                EpisodeCover(item, CARD_COVER)
                // what a tap does, on the page's colour so that it reads on any cover
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(4.dp).size(24.dp).background(if (play.loaded) colors.accent else colors.background.copy(alpha = 0.86f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(play.icon, contentDescription = null, tint = if (play.loaded) colors.onAccent else colors.text, modifier = Modifier.size(14.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(episode.title, style = NagTheme.type.bodyStrong, color = if (play.loaded) colors.accentText else colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                EpisodeLineView(episodeLine(res, dates, episode, shelves.playing?.takeIf { it.episodeId == episode.id }))
            }
        }
    }
}

private val CARD_WIDTH = 272.dp
private val CARD_COVER = 64.dp

// ---------------------------------------------------------------- "Yeni bölümler"

/** A new episode of any show: its cover and title, its date, length and show; a tap opens it, its button plays it. */
@Composable
private fun ShelfRow(item: ShelfEpisode, shelves: PodcastShelves, downloads: Map<Long, DownloadProgress>, actions: PodcastActions, dates: EpisodeDates, pad: Dp, modifier: Modifier) {
    val context = LocalContext.current
    val res = context.resources
    val colors = NagTheme.colors
    val (feed, episode) = item
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(NagTheme.dimens.radiusControl)
    val play = rowPlay(res, episode, shelves.playing, shelves.startingId)
    ContextMenuArea(
        entries = { shelfMenu(context, item, play, downloads, actions) },
        accessibilityLabel = res.getString(R.string.nag_pod_actions),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .focusRing(state, shape)
                .background(stateBackground(state), shape)
                .nagClickable(interaction, { actions.onOpenShelved(feed.id, episode.id) }, onClickLabel = res.getString(R.string.nag_pod_open_episode))
                .padding(start = pad, end = (pad - PLAY_ROOM).coerceAtLeast(0.dp), top = 6.dp, bottom = 6.dp)
                .testTag("podcast-shelf-new"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EpisodeCover(item, 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(episode.title, style = NagTheme.type.bodyStrong, color = if (play.loaded) colors.accentText else colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val line = episodeLine(res, dates, episode, shelves.playing?.takeIf { it.episodeId == episode.id })
                // the show last: where there is no room for all of it, its cover tells it
                EpisodeLineView(if (line.heard == null) EpisodeLine(listOf(line.text, feed.title).filter { it.isNotEmpty() }.joinToString(" · ")) else line)
            }
            RowPlayButton(play) { actions.onTogglePlay(feed, episode) }
        }
    }
}

private fun shelfMenu(context: android.content.Context, item: ShelfEpisode, play: RowPlay, downloads: Map<Long, DownloadProgress>, actions: PodcastActions) = episodeMenu(
    context, item.feed, item.episode, play, DownloadUi.of(item.episode, downloads[item.episode.id]), actions,
    onOpen = { actions.onOpenShelved(item.feed.id, item.episode.id) },
    onShow = { actions.onOpen(item.feed.id) },
)

/** An episode's own picture, else its show's. */
@Composable
private fun EpisodeCover(item: ShelfEpisode, side: Dp) {
    val cover = rememberPodcastCover(item.episode.imageUrl ?: item.feed.imageUrl, with(LocalDensity.current) { side.roundToPx() })
    CoverTile(cover, side, corner = NagTheme.dimens.radiusControl, placeholder = NagIcons.Podcasts)
}

// ---------------------------------------------------------------- a list at its start stays there

/**
 * A list that stands at its start stays there when what is first in it is another ([first]): rows that come over the
 * first one would be out of sight, as the list keeps to the row it shows.
 */
@Composable
internal fun LazyListState.StayAtStart(first: Any?) = StayAtStart(first, { firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0 }) { requestScrollToItem(0) }

@Composable
internal fun StayAtStart(first: Any?, atStart: () -> Boolean, toStart: () -> Unit) {
    val seen = remember { arrayOf(first) }
    SideEffect {
        if (seen[0] != first) {
            seen[0] = first
            if (atStart()) toStart()
        }
    }
}

/** Wider than its place by [side] at both ends: over the margins its list keeps. */
private fun Modifier.bleed(side: Dp): Modifier = layout { measurable, constraints ->
    val extra = side.roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + 2 * extra, maxWidth = constraints.maxWidth + 2 * extra))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}
