package app.nagmedar.ui.podcast

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.relocation.BringIntoViewModifierNode
import androidx.compose.ui.relocation.bringIntoView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.R
import app.nagmedar.ui.components.ChipRow
import app.nagmedar.ui.components.FilterChip
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.StatePanel
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.theme.NagTheme

/**
 * 1.6.0: what stands over a show's episodes and stays there as they scroll under it: "Bölümler", the order ("En yeni",
 * a tap turns it round), the magnifier of "Bölümlerde ara", and which are listed (Tümü · Dinlenmemiş · İndirilen): two
 * lines on a phone and in a narrow pane, one in a wide one. Of a show not subscribed to nothing is known to be played or
 * downloaded, so it has no chips. The search takes the first line's place.
 */
@Composable
internal fun EpisodeTools(page: PodcastPage, actions: PodcastActions) {
    val dimens = NagTheme.dimens
    val view = page.view
    // opened by a press the field takes the keyboard; shown again beside an episode's page it does not
    var pressed by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val chips: (@Composable (Modifier, PaddingValues) -> Unit)? = if (page.preview != null) null else ({ modifier, padding -> FilterChips(view.filter, actions, modifier, padding) })
    val field: @Composable (Modifier) -> Unit = { modifier ->
        PodcastField(
            query = view.query.orEmpty(),
            placeholder = stringResource(R.string.nag_pod_episode_search),
            onChange = actions.onEpisodeQuery,
            onEscape = {
                actions.onEpisodeQuery(null)
                true
            },
            focus = focus,
            tag = "podcast-episode-search",
            closeLabel = stringResource(R.string.nag_pod_episode_search_close),
            onClose = { actions.onEpisodeQuery(null) },
            modifier = modifier,
        )
        LaunchedEffect(Unit) {
            if (pressed) {
                pressed = false
                focus.requestFocus()
            }
        }
    }
    val buttons: @Composable () -> Unit = {
        OrderButton(view.oldestFirst, actions)
        NagIconButton(
            NagIcons.Search,
            stringResource(R.string.nag_pod_episode_search),
            {
                pressed = true
                actions.onEpisodeQuery("")
            },
            modifier = Modifier.testTag("podcast-episode-search-open"),
        )
    }
    val margin = dimens.pagePadding
    BoxWithConstraints(Modifier.fillMaxWidth().background(NagTheme.colors.background).testTag("podcast-episode-tools")) {
        if (maxWidth >= OneLine) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = LINE).padding(start = margin, end = margin - ROW_PAD, bottom = dimens.gapXs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.gapS),
            ) {
                if (view.searching) {
                    field(Modifier.weight(1f, fill = false).widthIn(max = 372.dp))
                    chips?.invoke(Modifier, PaddingValues(0.dp))
                } else {
                    EpisodesHeading(Modifier.padding(end = dimens.gapS))
                    Box(Modifier.weight(1f)) { chips?.invoke(Modifier, PaddingValues(0.dp)) }
                    buttons()
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(bottom = dimens.gapXs)) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = LINE).padding(start = margin, end = if (view.searching) margin else margin - ROW_PAD),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (view.searching) {
                        field(Modifier.weight(1f))
                    } else {
                        EpisodesHeading(Modifier.weight(1f))
                        buttons()
                    }
                }
                chips?.invoke(Modifier.fillMaxWidth().padding(top = if (view.searching) dimens.gapXs else 0.dp), PaddingValues(horizontal = margin))
            }
        }
    }
}

/** The room the tools need for one line, and that line's height. */
private val OneLine = 600.dp
private val LINE = 48.dp

@Composable
private fun EpisodesHeading(modifier: Modifier) {
    Text(
        stringResource(R.string.nag_pod_episodes_title),
        style = NagTheme.type.title,
        color = NagTheme.colors.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun FilterChips(chosen: EpisodeFilter, actions: PodcastActions, modifier: Modifier, padding: PaddingValues) {
    ChipRow(modifier.testTag("podcast-episode-filters"), contentPadding = padding, wrap = false) {
        EpisodeFilter.entries.forEach { filter ->
            val name = when (filter) {
                EpisodeFilter.All -> R.string.nag_pod_filter_all
                EpisodeFilter.Unplayed -> R.string.nag_pod_filter_unplayed
                EpisodeFilter.Downloaded -> R.string.nag_pod_filter_downloaded
            }
            FilterChip(stringResource(name), filter == chosen, { actions.onEpisodeFilter(filter) }, single = true)
        }
    }
}

/** "En yeni" or "En eski", whichever is first; a tap puts the other first. */
@Composable
private fun OrderButton(oldestFirst: Boolean, actions: PodcastActions) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(50)
    val newest = stringResource(R.string.nag_pod_order_newest)
    val oldest = stringResource(R.string.nag_pod_order_oldest)
    val chosen = if (oldestFirst) oldest else newest
    val label = stringResource(R.string.nag_pod_order, chosen)
    Row(
        Modifier
            .heightIn(min = dimens.minTarget.coerceAtLeast(dimens.controlHeight))
            .focusRing(state, shape)
            .background(stateBackground(state), shape)
            .nagClickable(interaction, { actions.onEpisodeOrder(!oldestFirst) }, role = Role.Button, onClickLabel = if (oldestFirst) newest else oldest)
            .semantics { contentDescription = label }
            .padding(horizontal = 8.dp)
            .testTag("podcast-episode-order"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(NagIcons.Sort, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
        Text(chosen, style = NagTheme.type.label, color = colors.textSecondary, maxLines = 1)
    }
}

/** Nothing of the show's is listed: what was looked for, or what there is none of. */
@Composable
internal fun NoEpisodes(view: EpisodeView) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val query = view.query?.trim().orEmpty()
        StatePanel(
            tone = StateTone.Neutral,
            // what there is none of; a ringed "i" looked like a button
            icon = when {
                query.isNotEmpty() -> NagIcons.SearchOff
                view.filter == EpisodeFilter.Downloaded -> NagIcons.Downloads
                else -> NagIcons.Check
            },
            title = when {
                query.isNotEmpty() -> stringResource(R.string.nag_pod_episode_no_match, query)
                view.filter == EpisodeFilter.Downloaded -> stringResource(R.string.nag_pod_downloaded_none)
                else -> stringResource(R.string.nag_pod_unplayed_none)
            },
            modifier = Modifier.testTag("podcast-episodes-none"),
        )
    }
}

// ---------------------------------------------------------------- a row brought into view under what stays over the rows

/**
 * 1.6.0: the rows under the tools of [list] (its item [key], which stays at its top): a row the keyboard's focus comes to
 * is brought under them, not behind them, where the list would leave it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun UnderPinned(list: LazyListState, key: Any, content: @Composable (pinned: @Composable (@Composable () -> Unit) -> Unit) -> Unit) {
    val usual = LocalBringIntoViewSpec.current
    val spec = remember(list, key) { UnderPinnedSpec { list.pinnedHeight(key) } }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec) {
        content { item ->
            // what scrolls within the pinned item does it as everywhere, and nothing in it moves the list while it is pinned
            CompositionLocalProvider(LocalBringIntoViewSpec provides usual) {
                Box(Modifier.then(KeptInPlace { list.pinnedHeight(key) > 0 })) { item() }
            }
        }
    }
}

/** How much of the list's top the item [key] stands over, in px: its height while it is pinned there, else 0. */
private fun LazyListState.pinnedHeight(key: Any): Int = layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }?.takeIf { it.offset <= 0 }?.size ?: 0

@OptIn(ExperimentalFoundationApi::class)
internal class UnderPinnedSpec(private val covered: () -> Int) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val top = covered().toFloat()
        val end = offset + size
        return when {
            offset >= top && end <= containerSize -> 0f
            // taller than the room: as much of it as there is room for is in sight already
            offset < top && end > containerSize -> 0f
            offset < top -> offset - top
            else -> minOf(end - containerSize, offset - top)
        }
    }
}

/** What asks to be brought into view from within is not passed on to the list while [still] (it is in view). */
private data class KeptInPlace(val still: () -> Boolean) : ModifierNodeElement<KeptInPlaceNode>() {
    override fun create() = KeptInPlaceNode(still)

    override fun update(node: KeptInPlaceNode) {
        node.still = still
    }
}

private class KeptInPlaceNode(var still: () -> Boolean) : Modifier.Node(), BringIntoViewModifierNode {
    override suspend fun bringIntoView(childCoordinates: LayoutCoordinates, boundsProvider: () -> Rect?) {
        if (still()) return
        bringIntoView {
            val bounds = boundsProvider()
            if (bounds == null || !isAttached || !childCoordinates.isAttached) null else bounds.translate(requireLayoutCoordinates().localPositionOf(childCoordinates))
        }
    }
}
