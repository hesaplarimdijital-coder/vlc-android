package app.nagmedar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.components.SectionCaption
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.components.verticalScrollbar
import app.nagmedar.ui.shell.Destination
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.shell.LocalShellTopPadding
import app.nagmedar.ui.shell.NavSection
import app.nagmedar.ui.shell.plus
import app.nagmedar.ui.shell.rememberWidest
import app.nagmedar.ui.theme.NagTheme

/** An entry of a "More" page's own groups (1.0.1: "Oynatma"), beside the pages. */
@Immutable
data class MoreAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/** A titled group of [MoreAction]s. */
@Immutable
data class MoreActionGroup(val title: String, val actions: List<MoreAction>)

/**
 * "More" (the phone's "⋯" tab, "Daha fazla", and the rail's): every destination that the current
 * navigation chrome does not show, by section under their captions ([Destination.moreSection]), and [actions]' groups.
 *
 * 1.6.0 (the design): tiles two by two (more on a wider window), a page's icon and its name alone, where it was a
 * list with descriptions; [actions] come after the library, so that the playlists, the equaliser and the sleep timer
 * are on a phone's screen without scrolling (they lay under the mini player).
 */
@Composable
fun MoreScreen(destinations: List<Destination>, onSelect: (Destination) -> Unit, actions: List<MoreActionGroup> = emptyList()) {
    val dimens = NagTheme.dimens
    fun pages(section: NavSection) = destinations.filter { it.moreSection == section }
    val groups = buildList {
        NavSection.entries.forEach { section ->
            val pages = pages(section)
            val title = section.title
            if (pages.isNotEmpty() && title != null) {
                add(MoreActionGroup(stringResource(title), pages.map { page -> MoreAction(stringResource(page.label), page.icon) { onSelect(page) } }))
            }
            if (section == NavSection.Library) addAll(actions.filter { it.actions.isNotEmpty() })
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val words = remember(groups.map { g -> g.actions.map { it.label } }) { groups.flatMap { g -> g.actions.flatMap { it.label.split(' ') } } }
        val word = rememberWidest(words, tileStyle()) * LocalDensity.current.scaleOf(NagTheme.type.label.fontSize)
        val columns = moreColumns(maxWidth - dimens.pagePadding * 2, dimens.gapS, word)
        // the list scrolls under the phone's bars (Desktop Kit 1.0); 1.0.8 (Desktop Kit 2.8.0): a scrollbar for the mouse
        val list = rememberLazyListState()
        LazyColumn(
            Modifier.fillMaxSize().testTag("more-page").verticalScrollbar(list),
            state = list,
            contentPadding = LocalShellTopPadding.current + PaddingValues(bottom = dimens.gapL) + LocalShellBottomPadding.current,
        ) {
            groups.forEachIndexed { g, group ->
                item(key = "group:$g", contentType = "caption") {
                    SectionCaption(group.title, Modifier.padding(start = dimens.pagePadding, end = dimens.pagePadding, top = 14.dp, bottom = dimens.gapS).semantics { heading() })
                }
                group.actions.chunked(columns).forEachIndexed { r, tiles ->
                    item(key = "tiles:$g:$r", contentType = "tiles") {
                        // the tiles of a row are as tall as the tallest: a name on two lines
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = dimens.pagePadding).padding(top = if (r == 0) 0.dp else dimens.gapS).height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(dimens.gapS),
                        ) {
                            tiles.forEach { MoreTile(it) }
                            // the last row's tiles keep the width of the others
                            repeat(columns - tiles.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun tileStyle() = NagTheme.type.label.copy(fontWeight = FontWeight.SemiBold)

/** How much larger than at the normal text size [size] is drawn (Android grows a large size less than a small one). */
private fun Density.scaleOf(size: TextUnit): Float = size.toDp().value / size.value

/**
 * How many tiles stand side by side in [width]: two on a phone; one when large text leaves no room for the longest
 * [word] beside its icon ("zamanlayıcısı"), up to four on a wide window.
 */
internal fun moreColumns(width: Dp, gap: Dp, word: Dp): Int {
    val narrowest = TILE_PADDING * 2 + TILE_ICON + TILE_ICON_GAP + word
    val fitting = ((width + gap) / (narrowest + gap)).toInt()
    val wide = (width / WIDE_TILE).toInt()
    return if (fitting < 2) 1 else wide.coerceIn(2, 4).coerceAtMost(fitting)
}

@Composable
private fun RowScope.MoreTile(action: MoreAction) {
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val colors = NagTheme.colors
    val shape = RoundedCornerShape(NagTheme.dimens.radiusCard)
    Row(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .heightIn(min = TILE_HEIGHT)
            .focusRing(state, shape)
            .background(stateBackground(state, rest = colors.surface), shape)
            .nagClickable(interaction, action.onClick, role = Role.Button)
            .padding(horizontal = TILE_PADDING, vertical = NagTheme.dimens.gapS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(action.icon, contentDescription = null, tint = colors.text, modifier = Modifier.size(TILE_ICON))
        Spacer(Modifier.width(TILE_ICON_GAP))
        Text(action.label, style = tileStyle(), color = colors.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** The design's tile: 60 dp, a 22 dp icon, 12 dp at its sides and before its name. */
private val TILE_HEIGHT = 60.dp
private val TILE_ICON = 22.dp
private val TILE_ICON_GAP = 12.dp
private val TILE_PADDING = 12.dp

/** From here on a wide window has another column. */
private val WIDE_TILE = 220.dp
