package app.nagmedar.ui.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import app.nagmedar.ui.R
import app.nagmedar.ui.components.HorizontalRule
import app.nagmedar.ui.components.HoverTooltip
import app.nagmedar.ui.components.InteractionState
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MenuPopup
import app.nagmedar.ui.components.MenuSpec
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.PaneDivider
import app.nagmedar.ui.components.SectionCaption
import app.nagmedar.ui.components.TooltipPlacement
import app.nagmedar.ui.components.VerticalRule
import app.nagmedar.ui.components.animateInteractionColor
import app.nagmedar.ui.components.animateStateColor
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.fadingFoot
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.pressScale
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.input.ShortcutId
import app.nagmedar.ui.input.keyHint
import app.nagmedar.ui.theme.BodoniHeadline
import app.nagmedar.ui.theme.GlassMode
import app.nagmedar.ui.theme.NagGlass
import app.nagmedar.ui.theme.LocalMotionTier
import app.nagmedar.ui.theme.NagDimens
import app.nagmedar.ui.theme.NagMotion
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.SemiBoldPlus
import app.nagmedar.ui.theme.glass

/** Item counts and badges shown next to sidebar entries ("4 812", "4 yeni"). */
typealias NavBadges = Map<Destination, String>

/**
 * 1.0.8 (Desktop Kit 2.8.0, DeskMail's request 1): a mark on a navigation entry's icon in the phone's bottom bar, the
 * rail and the collapsed sidebar, where there is no room for text: a count of new things ([count] above 0; "99+" past
 * 99) or, with a [count] of 0, a dot. TalkBack reads [description] after the entry's name ("Podcastler, 4 yeni bölüm");
 * without one the count ("4 yeni"). In the open sidebar the entry's text badge ([NavBadges]) says it instead.
 */
@Immutable
data class NavIconBadge(val count: Int = 0, val description: String? = null)

/** [NavIconBadge]s by destination. */
typealias NavIconBadges = Map<Destination, NavIconBadge>

/** [destination]'s badge; "Daha fazla" gets a dot when a page it lists has one. */
private fun badgeOf(destination: Destination, badges: NavIconBadges, shown: Collection<Destination>): NavIconBadge? =
    badges[destination] ?: if (destination == Destination.More && Destination.overflow(shown).any { badges[it] != null }) NavIconBadge() else null

/** What TalkBack says after an entry's name for [badge]. */
@Composable
private fun badgeDescription(badge: NavIconBadge): String = badge.description
    ?: if (badge.count > 0) pluralStringResource(R.plurals.nag_badge_new, badge.count, badge.count) else stringResource(R.string.nag_badge_dot)

/** TalkBack reads an entry with a [badge] as its [label] and the badge ("Podcastler, 4 yeni"). */
@Composable
private fun Modifier.badgeSemantics(label: String, badge: NavIconBadge?): Modifier {
    if (badge == null) return this
    val said = "$label, ${badgeDescription(badge)}"
    return semantics { contentDescription = said }
}

/**
 * The [badge] at the top end corner of a navigation icon of [iconSize]: a small accent pill with the count, or a dot.
 * Drawn over the icon (it takes no room), outlined in [ring] so it stands apart from the icon under it.
 */
@Composable
private fun BoxScope.IconBadge(badge: NavIconBadge?, iconSize: Dp, ring: Color) {
    if (badge == null) return
    val colors = NagTheme.colors
    val half = iconSize / 2
    if (badge.count > 0) {
        val text = if (badge.count > 99) "99+" else badge.count.toString()
        Box(
            Modifier
                .align(Alignment.Center)
                // its start edge a little inside the icon's end, its middle at the icon's top
                .offset(x = half + 4.dp, y = -half)
                .wrapContentSize(unbounded = true)
                .heightIn(min = 16.dp)
                .defaultMinSize(minWidth = 16.dp)
                .border(1.5.dp, ring, RoundedCornerShape(50))
                .background(colors.accent, RoundedCornerShape(50))
                .padding(horizontal = 4.dp)
                .testTag("nav-badge"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text,
                style = NagTheme.type.caption.copy(fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold),
                color = colors.onAccent,
                maxLines = 1,
            )
        }
    } else {
        Box(
            Modifier
                .align(Alignment.Center)
                .offset(x = half, y = -half + 1.dp)
                .size(9.dp)
                .border(1.5.dp, ring, CircleShape)
                .background(colors.accent, CircleShape)
                .testTag("nav-badge"),
        )
    }
}

/** 1.1.2 (the design's tablet page): the sidebar's brand without the menu bar: the mark and "Nağmedar" in Bodoni's italic. */
@Composable
fun SidebarBrand(collapsed: Boolean, mark: @Composable () -> Unit = { BrandMark(Modifier.size(22.dp)) }) {
    mark()
    if (!collapsed) {
        Spacer(Modifier.width(11.dp))
        Text(
            stringResource(R.string.nagmedar_shell_title),
            style = TextStyle(fontFamily = BodoniHeadline, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold, fontSize = NagTheme.type.size(25f), lineHeight = NagTheme.type.size(28f)),
            color = NagTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_nagmedar_mark),
        contentDescription = null,
        modifier = modifier,
    )
}

// ---------------------------------------------------------------- compact: bottom bar

/**
 * The phone's bottom bar: Müzik · Podcastler · Radyo · ⋯, a solid surface with a hairline over it
 * (1.0.1: it never takes the colour of what passes beneath). [selected] is the tab lit: the one
 * whose pages are on screen, none on the search page. 1.0.3 (Desktop Kit 2.0): at least its height,
 * taller with large text; 1.6.0: the labels grow only as far as they stay whole ([rememberNavLabelStyle]);
 * [onGlass]: it lies on the shell's bottom glass (the user's glass decision) and draws no surface.
 */
@Composable
fun BottomNavBar(
    selected: Destination?,
    onSelect: (Destination) -> Unit,
    modifier: Modifier = Modifier,
    onGlass: Boolean = false,
    /** 1.0.8: a count or a dot on the entries' icons ([NavIconBadge]). */
    iconBadges: NavIconBadges = emptyMap(),
) {
    val colors = NagTheme.colors
    val label = stringResource(R.string.nag_main_navigation)
    Column(modifier.fillMaxWidth().then(if (onGlass) Modifier else Modifier.background(colors.chrome))) {
        HorizontalRule()
        BoxWithConstraints {
            val entries = Destination.bottomBar
            val labelStyle = rememberNavLabelStyle(entries.map { stringResource(it.label) }, NagTheme.type.caption, maxWidth / entries.size - LABEL_GAP)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .semantics { paneTitle = label }
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                entries.forEach { destination ->
                    BottomBarItem(
                        destination,
                        selected = destination == selected,
                        badge = badgeOf(destination, iconBadges, entries),
                        labelStyle = labelStyle,
                        onClick = { onSelect(destination) },
                    )
                }
            }
        }
    }
}

/** Between two labels of the bottom bar, at the least. */
private val LABEL_GAP = 4.dp

@Composable
private fun RowScope.BottomBarItem(destination: Destination, selected: Boolean, badge: NavIconBadge?, labelStyle: TextStyle, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val pill = RoundedCornerShape(dimens.radiusPill)
    Column(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = dimens.bottomBarHeight)
            .fillMaxHeight()
            .semantics { this.selected = selected }
            .nagClickable(interaction, onClick, role = Role.Tab),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // 1.1.1 (the design): the pill 60 by 32
        NavIndicator(selected, state, pill, Modifier.width(60.dp).height(32.dp)) {
            Icon(
                // the phone's last tab is "⋯", the page of the other pages
                if (destination == Destination.More) NagIcons.MoreHorizontal else destination.icon,
                contentDescription = null,
                tint = animateStateColor(if (selected) colors.onSelection else colors.textSecondary, "navIcon"),
                modifier = Modifier.size(dimens.icon),
            )
            IconBadge(badge, dimens.icon, ring = colors.chrome)
        }
        Spacer(Modifier.height(4.dp))
        val name = stringResource(destination.label)
        Text(
            text = name,
            modifier = Modifier.badgeSemantics(name, badge),
            // the selected tab's label a shade heavier (Desktop Kit 0.2.0); 1.1.1 (the design): 650 and 500
            style = labelStyle.copy(fontWeight = if (selected) SemiBoldPlus else FontWeight.Medium),
            color = animateStateColor(if (selected) colors.text else colors.textSecondary, "navLabel"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The pill behind a navigation icon (Desktop Kit 0.2.0). Hover and press tint the whole pill; the
 * selection pill grows out from the middle on a soft spring when the item is chosen and shrinks
 * back when it is left, as in Android's navigation bar and rail. By touch a press also shrinks
 * the icon slightly. The pill is drawn behind, so its spring does not recompose the item.
 */
@Composable
private fun NavIndicator(selected: Boolean, state: InteractionState, shape: RoundedCornerShape, modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = NagTheme.colors
    // a fraction: the pill's spring stops a thousandth from its end (Part 2a's rule)
    val fraction = animateFloatAsState(if (selected) 1f else 0f, NagTheme.motion.spatial(NagMotion.FRACTION), label = "navIndicator")
    // with a mouse the hover and the press show at once, the selection still eases (Desktop Kit 0.2.1)
    val feedback by animateInteractionColor(
        when {
            state.pressed -> colors.pressed
            state.hovered && !selected -> colors.hover
            else -> Color.Transparent
        },
        selected,
    )
    val selection = colors.selection
    Box(
        modifier = modifier
            .pressScale(state.pressed, 0.94f)
            .focusRing(state, shape)
            .drawBehind {
                val f = fraction.value.coerceIn(0f, 1f)
                if (f > 0.001f) {
                    val width = size.width * (0.4f + 0.6f * f)
                    drawRoundRect(
                        color = selection.copy(alpha = selection.alpha * f),
                        topLeft = Offset((size.width - width) / 2f, 0f),
                        size = Size(width, size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
            }
            .background(feedback, shape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

// ---------------------------------------------------------------- medium/expanded: rail

/**
 * The rail of a medium or expanded window: the mark, the screen's main action, the entries. 1.1.5: where a desktop
 * window's [caption] bar has the system's app chip (the app's icon and name; DeX, Android's desktop windows) over the
 * rail's top, the rail's chrome reaches up under it and its mark and entries start below it (the two Nağmedar marks lay
 * one over the other there). 1.6.0: an entry the window has no room for (a phone on its side) is not cut at the foot or
 * hidden under it: it is in "Daha fazla", which is told by [onShown] which entries the rail has, and lit for it. "Ara"
 * ([onSearch]) is over "Daha fazla" where all the entries leave it room, as at the sidebar's foot.
 */
@Composable
fun NavRail(
    selected: Destination?,
    onSelect: (Destination) -> Unit,
    modifier: Modifier = Modifier,
    /** 1.0.8: a count or a dot on the entries' icons ([NavIconBadge]). */
    iconBadges: NavIconBadges = emptyMap(),
    /** 1.0.8 (Desktop Kit 2.8.0): the screen's main action above the entries ([ShellPrimaryAction]). */
    action: (@Composable () -> Unit)? = null,
    caption: CaptionBar? = null,
    onShown: (List<Destination>) -> Unit = {},
    onSearch: () -> Unit = {},
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val label = stringResource(R.string.nag_main_navigation)
    val entries = Destination.railEntries + Destination.railFooter
    // 1.6.0: the labels stay whole at every text size; "Çalma listeleri" goes on a second line
    val labelStyle = rememberNavLabelStyle(entries.map { stringResource(it.label) }, NagTheme.type.caption, dimens.railWidth - RAIL_LABEL_PADDING * 2, wraps = true)
    val belowChip = if (caption.showsAppChip()) caption?.height ?: 0.dp else 0.dp
    val heights = railItemHeights(Destination.railEntries, labelStyle)
    val footerHeight = railItemHeights(Destination.railFooter, labelStyle).sum()
    Row(modifier.fillMaxHeight()) {
        BoxWithConstraints(
            modifier = Modifier
                .width(dimens.railWidth)
                .fillMaxHeight()
                .background(colors.chrome)
                .semantics { paneTitle = label }
                .padding(top = belowChip)
                .padding(vertical = dimens.gapS),
        ) {
            // 1.6.0: a screen's action takes the mark's place where the room of both would cost an entry (the playlists on a
            // phone on its side)
            val markHeight = RAIL_MARK + dimens.gapS * 2
            val actionTakesMark = action != null && with(LocalDensity.current) {
                val room = constraints.maxHeight - footerHeight - markHeight.roundToPx()
                railFit(heights, room - (RAIL_ACTION + dimens.gapXs + dimens.gapS).roundToPx()) < railFit(heights, room)
            }
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (action != null && actionTakesMark) {
                    // as high as the mark's place: what it is higher by reaches into the rail's own space over it
                    Box(
                        Modifier.layout { measurable, constraints ->
                            val button = measurable.measure(constraints)
                            val lift = (button.height - markHeight.roundToPx()).coerceIn(0, dimens.gapS.roundToPx())
                            layout(button.width, button.height - lift) { button.place(0, -lift) }
                        },
                    ) { action() }
                } else {
                    BrandMark(Modifier.padding(vertical = dimens.gapS).size(RAIL_MARK).testTag("rail-mark"))
                    if (action != null) {
                        Box(Modifier.padding(top = dimens.gapXs, bottom = dimens.gapS)) { action() }
                    }
                }
                var shown by remember { mutableStateOf(Destination.railEntries) }
                BoxWithConstraints(Modifier.weight(1f)) {
                    val fitting = Destination.railEntries.take(railFit(heights, constraints.maxHeight))
                    SideEffect {
                        if (shown != fitting) shown = fitting
                        onShown(fitting)
                    }
                    Column(Modifier.selectableGroup(), horizontalAlignment = Alignment.CenterHorizontally) {
                        fitting.filter { it != Destination.Search }.forEach { destination ->
                            RailItem(destination, destination == selected, badgeOf(destination, iconBadges, entries), labelStyle) { onSelect(destination) }
                        }
                    }
                    if (Destination.Search in fitting) {
                        Box(Modifier.align(Alignment.BottomCenter).testTag("rail-search")) {
                            RailItem(Destination.Search, selected = false, badge = null, labelStyle, role = Role.Button, onClick = onSearch)
                        }
                    }
                }
                val lit = if (selected in Destination.rail && selected !in shown) Destination.More else selected
                Destination.railFooter.forEach { destination ->
                    RailItem(destination, destination == lit, badgeOf(destination, iconBadges, shown + Destination.railFooter), labelStyle) { onSelect(destination) }
                }
            }
        }
        VerticalRule(Modifier.fillMaxHeight())
    }
}

/** 1.6.0: how many of the rail's entries, [heights] high in order, are whole in [room]. */
internal fun railFit(heights: List<Int>, room: Int): Int {
    var used = 0
    return heights.takeWhile { height ->
        used += height
        used <= room
    }.size
}

/** 1.6.0: how high [RailItem] draws each of [entries], in pixels: the icon's pill over the name on its one or two lines. */
@Composable
private fun railItemHeights(entries: List<Destination>, labelStyle: TextStyle): List<Int> {
    val dimens = NagTheme.dimens
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val names = entries.map { stringResource(it.label) }
    // as the name's Text has it
    val style = LocalTextStyle.current.merge(labelStyle)
    return remember(names, style, dimens, density, measurer) {
        with(density) {
            val width = Constraints(maxWidth = (dimens.railWidth - RAIL_LABEL_PADDING * 2).roundToPx())
            names.map { name ->
                val words = measurer.measure(name, style, maxLines = 2, constraints = width, density = density).size.height
                (RAIL_ITEM_PADDING.roundToPx() * 2 + RAIL_PILL_HEIGHT.roundToPx() + RAIL_LABEL_GAP.roundToPx() + words).coerceAtLeast(railItemMinHeight(dimens).roundToPx())
            }
        }
    }
}

private fun railItemMinHeight(dimens: NagDimens): Dp = dimens.minTarget.coerceAtLeast(52.dp)

@Composable
private fun RailItem(destination: Destination, selected: Boolean, badge: NavIconBadge?, labelStyle: TextStyle, role: Role = Role.Tab, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val pill = RoundedCornerShape(dimens.radiusPill)
    Column(
        modifier = Modifier
            .width(dimens.railWidth)
            .heightIn(min = railItemMinHeight(dimens))
            // "Ara" is a button, not a tab that can be the chosen one
            .semantics { if (role == Role.Tab) this.selected = selected }
            .nagClickable(interaction, onClick, role = role)
            .padding(vertical = RAIL_ITEM_PADDING),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        NavIndicator(selected, state, pill, Modifier.width(48.dp).height(RAIL_PILL_HEIGHT)) {
            Icon(
                destination.icon,
                contentDescription = null,
                tint = animateStateColor(if (selected) colors.onSelection else colors.textSecondary, "navIcon"),
                modifier = Modifier.size(dimens.icon),
            )
            IconBadge(badge, dimens.icon, ring = colors.chrome)
        }
        Spacer(Modifier.height(RAIL_LABEL_GAP))
        val name = stringResource(destination.label)
        Text(
            text = name,
            style = labelStyle,
            color = animateStateColor(if (selected) colors.text else colors.textSecondary, "navLabel"),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = RAIL_LABEL_PADDING).badgeSemantics(name, badge),
        )
    }
}

// ---------------------------------------------------------------- large/extra-large: sidebar

/** The rail's mark, and a screen's action under it or in its place. */
private val RAIL_MARK = 28.dp
internal val RAIL_ACTION = 48.dp

/** Beside a label of the rail. */
private val RAIL_LABEL_PADDING = 4.dp

/** Over and under an entry of the rail, its icon's pill, and between that and the name. */
private val RAIL_ITEM_PADDING = 4.dp
private val RAIL_PILL_HEIGHT = 28.dp
private val RAIL_LABEL_GAP = 2.dp

/** Widths the sidebar can be dragged to (S-303). */
val SidebarWidthRange = 200f..360f

/**
 * The sidebar of large windows. Expanded, its end edge can be dragged between 200 and 360 dp
 * when [width] is given; collapsed, it shows icons only. Collapsing and expanding moves its edge
 * over [NagMotion.LONG] on the emphasized curve, the icons keep their place and the labels show
 * once there is room for them (Desktop Kit 0.2.0); a drag of the edge follows the pointer at once.
 */
@Composable
fun Sidebar(
    selected: Destination?,
    onSelect: (Destination) -> Unit,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    badges: NavBadges,
    modifier: Modifier = Modifier,
    width: PaneWidthState? = null,
    /** 1.0.8: a count or a dot on the icons while the sidebar is collapsed ([NavIconBadge]). */
    iconBadges: NavIconBadges = emptyMap(),
    /** 1.0.8 (Desktop Kit 2.8.0): the screen's main action at the top ([ShellPrimaryAction]), told whether the sidebar is collapsed. */
    action: (@Composable (collapsed: Boolean) -> Unit)? = null,
    /**
     * 1.1.2 (the design's tablet page): where no menu bar is over the window (a tablet by touch), the brand at the top
     * (told whether the sidebar is collapsed), "Ara" at the foot ([onSearch]) and [extra] under the entries (the albums
     * not opened for a year); the "new" counts on pills.
     */
    brand: (@Composable (collapsed: Boolean) -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    extra: (@Composable () -> Unit)? = null,
) {
    val dimens = NagTheme.dimens
    val motion = NagTheme.motion
    val expandedWidth = width?.widthDp?.coerceIn(SidebarWidthRange)?.dp ?: dimens.sidebarWidth
    val target = if (collapsed) dimens.sidebarCollapsedWidth else expandedWidth
    val shown = remember { Animatable(target, Dp.VectorConverter) }
    var lastCollapsed by remember { mutableStateOf(collapsed) }
    LaunchedEffect(target) {
        if (collapsed != lastCollapsed) {
            lastCollapsed = collapsed
            shown.animateTo(target, motion.emphasized())
        } else {
            // the edge dragged, or the density changed: no animation
            shown.snapTo(target)
        }
    }
    val span = (expandedWidth - dimens.sidebarCollapsedWidth).value
    val open = if (span <= 0f) 1f else ((shown.value - dimens.sidebarCollapsedWidth).value / span).coerceIn(0f, 1f)
    Box(modifier.fillMaxHeight()) {
        SidebarColumn(
            selected = selected,
            onSelect = onSelect,
            collapsed = collapsed,
            onToggleCollapsed = onToggleCollapsed,
            badges = badges,
            width = shown.value,
            open = open,
            iconBadges = iconBadges,
            action = action,
            brand = brand,
            onSearch = onSearch,
            extra = extra,
        )
        if (width != null && !collapsed) {
            // over the sidebar's padding and its edge, so the content does not move
            PaneDivider(
                widthDp = width.widthDp.coerceIn(SidebarWidthRange),
                range = SidebarWidthRange,
                onResize = { towardsEnd -> width.resize(towardsEnd, SidebarWidthRange) },
                onSet = { width.widthDp = it.coerceIn(SidebarWidthRange) },
                onResizeEnd = width::save,
                label = stringResource(R.string.nag_sidebar_divider),
                modifier = Modifier.align(Alignment.CenterEnd).width(6.dp),
                line = Alignment.CenterEnd,
            )
        }
    }
}

/** Labels stay hidden in the first half of the opening, so they never show squeezed. */
private fun labelAlpha(open: Float): Float = ((open - 0.5f) * 2f).coerceIn(0f, 1f)

@Composable
private fun SidebarColumn(
    selected: Destination?,
    onSelect: (Destination) -> Unit,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    badges: NavBadges,
    width: Dp,
    open: Float,
    iconBadges: NavIconBadges = emptyMap(),
    action: (@Composable (collapsed: Boolean) -> Unit)? = null,
    brand: (@Composable (collapsed: Boolean) -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    extra: (@Composable () -> Unit)? = null,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val label = stringResource(R.string.nag_sidebar)
    // the entries' inset from the sidebar's edges, narrower while collapsed; 1.1.2 (the design): 12 dp
    val inset = lerp(6.dp, 12.dp, open)
    // 1.1.2 (the design's tablet page): with the brand at its top the entries carry the "new" counts as pills
    val designed = brand != null
    Row(Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(width)
                .fillMaxHeight()
                .clipToBounds()
                .background(colors.chrome)
                .semantics { paneTitle = label },
        ) {
            if (brand != null) {
                Row(
                    Modifier.fillMaxWidth().height(72.dp).padding(start = inset + lerp(14.dp, 10.dp, open), end = inset),
                    verticalAlignment = Alignment.CenterVertically,
                ) { brand(collapsed || open < 0.5f) }
            }
            // 1.0.8: the screen's main action above the entries, the icon alone while collapsed
            if (action != null) {
                Box(Modifier.padding(start = inset, end = inset, top = dimens.gapS)) { action(collapsed) }
            }
            // 1.6.0: more entries than fit (large text, the taller transport bar by touch) fade out over the foot
            val entries = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .testTag("sidebar-entries")
                    .fadingFoot(entries, dimens.navItemHeight, colors.chrome, rule = colors.border.takeIf { designed })
                    .verticalScroll(entries)
                    .padding(horizontal = inset)
                    .padding(bottom = dimens.gapS, top = if (designed) 0.dp else dimens.gapS)
                    .selectableGroup(),
            ) {
                var first = true
                NavSection.entries.filter { it != NavSection.Footer }.forEach { section ->
                    val items = Destination.sidebar.filter { it.section == section }
                    if (items.isEmpty()) return@forEach
                    val title = section.title
                    if (!collapsed && title != null) {
                        // 1.1.2 (the design): 12 on 16 in capitals, 10 dp over the first, 18 over the others
                        SectionCaption(
                            stringResource(title),
                            Modifier.padding(start = 12.dp, top = if (first) 10.dp else 18.dp, bottom = 6.dp).alpha(labelAlpha(open)),
                        )
                    } else {
                        Spacer(Modifier.height(dimens.gapS))
                    }
                    first = false
                    items.forEach { destination ->
                        SidebarItem(
                            destination, destination == selected, collapsed, badges[destination].takeIf { !designed }, open, iconBadges[destination],
                            pill = designed,
                        ) { onSelect(destination) }
                    }
                }
                if (extra != null && !collapsed && open > 0.5f) {
                    Box(Modifier.padding(top = 22.dp).alpha(labelAlpha(open))) { extra() }
                }
            }
            if (!designed) HorizontalRule()
            // 1.1.2 (the design's tablet page): "Ara" at the foot where no menu bar has the search field
            if (onSearch != null) {
                Box(Modifier.padding(horizontal = if (collapsed) 6.dp else inset)) {
                    SidebarRow(
                        NagIcons.Search, stringResource(R.string.nag_nav_search), selected = false, collapsed = collapsed, open = open,
                        role = Role.Button, trailing = keyHint("Ctrl+K")?.let { keys -> { KeyCap(keys) } }, onClick = onSearch,
                        modifier = Modifier.testTag("sidebar-search"),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (collapsed) 6.dp else if (designed) inset else dimens.gapS)
                    .padding(top = if (designed) 0.dp else 6.dp, bottom = if (designed) 20.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!collapsed) {
                    Box(Modifier.weight(1f)) {
                        SidebarItem(Destination.Settings, selected == Destination.Settings, collapsed = false, badge = badges[Destination.Settings].takeIf { !designed }, open = open, pill = designed) {
                            onSelect(Destination.Settings)
                        }
                    }
                }
                NagIconButton(
                    icon = if (collapsed) NagIcons.ChevronRight else NagIcons.ChevronLeft,
                    contentDescription = stringResource(if (collapsed) R.string.nag_sidebar_expand else R.string.nag_sidebar_collapse),
                    onClick = onToggleCollapsed,
                    shortcut = ShortcutId.ToggleSidebar,
                )
            }
            if (collapsed) {
                Box(Modifier.padding(start = 6.dp, end = 6.dp, bottom = 6.dp)) {
                    SidebarItem(Destination.Settings, selected == Destination.Settings, collapsed = true, badge = badges[Destination.Settings].takeIf { !designed }, open = open, pill = designed) {
                        onSelect(Destination.Settings)
                    }
                }
            }
        }
        VerticalRule(Modifier.fillMaxHeight())
    }
}

/**
 * [open] runs from 0 (collapsed) to 1 (expanded) while the sidebar moves: a collapsed item's icon
 * keeps its place and goes smoothly to where an expanded item has it. 1.1.2 (the design's tablet page, [pill]): the
 * count of what is new on an ink pill after the name ("3"), TalkBack hearing its words.
 */
@Composable
private fun SidebarItem(
    destination: Destination,
    selected: Boolean,
    collapsed: Boolean,
    badge: String?,
    open: Float,
    iconBadge: NavIconBadge? = null,
    pill: Boolean = false,
    onClick: () -> Unit,
) {
    val label = stringResource(destination.label)
    // 1.0.8: the icon's mark only while the sidebar is collapsed: open, the entry's text badge says it; 1.1.2: or its pill
    val shownIconBadge = if (collapsed) iconBadge else null
    val pillBadge = if (pill && !collapsed) iconBadge?.takeIf { it.count > 0 } else null
    val pillWords = pillBadge?.let { badgeDescription(it) }
    SidebarRow(
        destination.icon, label, selected, collapsed, open,
        role = Role.Tab,
        badgeText = badge,
        iconBadge = shownIconBadge,
        trailing = pillBadge?.let { b -> { NavPill(if (b.count > 99) "99+" else b.count.toString()) } },
        said = pillWords?.let { "$label, $it" },
        onClick = onClick,
    )
}

/** 1.1.2 (the design): a count on the ink's pill, 22 dp high. */
@Composable
private fun NavPill(text: String) {
    val colors = NagTheme.colors
    Box(
        Modifier
            .heightIn(min = 22.dp)
            .defaultMinSize(minWidth = 22.dp)
            .background(colors.accent, RoundedCornerShape(11.dp))
            .padding(horizontal = 7.dp)
            .testTag("nav-badge"),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = NagTheme.type.caption.copy(fontSize = 12.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold), color = colors.onAccent, maxLines = 1)
    }
}

/**
 * A row of the sidebar (1.1.2, the design's): [icon] and [label] on a rounded row, the chosen one on the selection's
 * colour; [badgeText] or [trailing] after the name; [iconBadge] on the icon while collapsed, where a resting pointer or
 * the keyboard's focus brings the name.
 */
@Composable
private fun SidebarRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    collapsed: Boolean,
    open: Float,
    role: Role,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    iconBadge: NavIconBadge? = null,
    trailing: (@Composable () -> Unit)? = null,
    said: String? = null,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val touch = dimens.minTarget >= 48.dp
    val shape = RoundedCornerShape(dimens.radiusControl)
    // a collapsed item centres its icon; the same start padding keeps it still while the sidebar opens
    val collapsedStart = ((dimens.sidebarCollapsedWidth - 12.dp - dimens.icon) / 2).coerceAtLeast(0.dp)
    val showLabel = !collapsed && open > 0.5f
    val iconBadgeText = iconBadge?.let { badgeDescription(it) }
    // 1.1.2 (the design): the icon and the name in one colour, the chosen one's on the selection; 15 on 20 by touch
    val tint = animateStateColor(if (selected) colors.onSelection else colors.textSecondary, "sidebarIcon")
    val base = if (touch) NagTheme.type.body.copy(fontSize = NagTheme.type.size(15f), lineHeight = NagTheme.type.size(20f)) else NagTheme.type.body
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = dimens.navItemHeight.coerceAtLeast(dimens.minTarget))
            .focusRing(state, shape)
            .background(stateBackground(state, selected), shape)
            .semantics {
                this.selected = selected
                if (collapsed) contentDescription = if (iconBadgeText != null) "$label, $iconBadgeText" else label
                else if (said != null) contentDescription = said
            }
            .nagClickable(interaction, onClick, role = role)
            .padding(start = lerp(collapsedStart, 12.dp, open), end = if (showLabel) 12.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(dimens.icon))
            IconBadge(iconBadge, dimens.icon, ring = colors.chrome)
        }
        if (showLabel) {
            Spacer(Modifier.width(12.dp))
            Row(Modifier.weight(1f).alpha(labelAlpha(open)), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = base.copy(fontWeight = if (selected) SemiBoldPlus else FontWeight.Medium),
                    color = animateStateColor(if (selected) colors.onSelection else colors.textSecondary, "sidebarLabel"),
                    // 1.6.0: in large text on two lines before it is cut; on one while the sidebar moves, so that no row jumps
                    maxLines = if (open < 1f) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (badgeText != null) {
                    Text(badgeText, style = NagTheme.type.caption, color = colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                trailing?.invoke()
            }
        }
        if (collapsed) {
            // only the icon shows: a resting mouse brings the name (S-404); 1.0.8 (Desktop Kit 2.8.0): so does the
            // keyboard's focus, and the name stands beside the entry
            HoverTooltip(state.hovered && !state.pressed, label, badgeText, focused = state.focused && !state.pressed, placement = TooltipPlacement.End)
        }
    }
}

// ---------------------------------------------------------------- top bars

/**
 * Compact and medium top bar: [onBack]'s arrow (a page that is not a tab's first page, 1.0.1), the
 * page title and search ([onSearch] null: none, on the search page itself). One solid colour at
 * all times: nothing scrolling beneath it changes it (1.0.1). The arrow, the title and the search
 * button change with the page, fading through, so two titles never show at once. In a desktop
 * window's [caption] bar (S-306) it is the bar: the title moves the window, the buttons take their
 * clicks, the system's buttons keep their place. The bar is at least its height, so larger text
 * is not cut.
 *
 * [glass] (1.0.3, C of the user's glass decision; null in the product): Desktop Kit 2.3's phone top
 * bar, glass of that mode once content has [scrolled] beneath it, with a rule along its foot; the way
 * there and back fades the page colour's opacity alone, and the glass stays until the colour is back.
 */
@Composable
fun PageTopBar(
    title: String,
    onSearch: (() -> Unit)?,
    modifier: Modifier = Modifier,
    caption: CaptionBar? = null,
    onBack: (() -> Unit)? = null,
    glass: GlassMode? = null,
    scrolled: () -> Boolean = { false },
    /** 1.0.8 (Desktop Kit 2.8.0): the menu bar's menus where there is no menu bar (the rail), behind a "≡". */
    menus: List<MenuSpec> = emptyList(),
    /** 1.1.1: a phone's status bar over the bar, which its surface reaches under ([app.nagmedar.ui.shell.WindowRootInsets.top]). */
    statusBar: WindowInsets? = null,
    /** 1.6.0: Settings, on a phone's "Daha fazla", where their tile can lie under the mini player; null: no button. */
    onSettings: (() -> Unit)? = null,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val motion = NagTheme.motion
    val latestSettings by rememberUpdatedState(onSettings)
    val latestBack by rememberUpdatedState(onBack)
    val latestSearch by rememberUpdatedState(onSearch)
    Box(modifier.fillMaxWidth().then(if (glass == null) Modifier.background(colors.background) else Modifier.topBarGlass(glass, scrolled()))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (statusBar != null) Modifier.windowInsetsPadding(statusBar) else Modifier)
                .heightIn(min = maxOf(dimens.topBarHeight, caption?.height ?: 0.dp))
                .captionPadding(caption)
                .padding(start = dimens.gapXs, end = dimens.gapS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 1.0.8 (Desktop Kit 2.8.0): the back arrow slides in or out before the title, and the title moves along
            // with it; the title fades only when its words change. Until then the whole bar faded out and in when the
            // arrow alone came or went.
            val tier = LocalMotionTier.current
            val slide = NagMotion.fade(tier, NagMotion.open(IntSize.VisibilityThreshold))
            val inset by animateDpAsState(
                if (onBack != null) 0.dp else (dimens.pagePadding - dimens.gapXs).coerceAtLeast(0.dp),
                NagMotion.fade(tier, NagMotion.open(Dp.VisibilityThreshold)),
                label = "topBarTitleInset",
            )
            AnimatedVisibility(
                visible = onBack != null,
                enter = expandHorizontally(slide, expandFrom = Alignment.Start) + fadeIn(NagMotion.fade(tier, tween(NagMotion.CROSSFADE))),
                exit = shrinkHorizontally(slide, shrinkTowards = Alignment.Start) + fadeOut(NagMotion.fade(tier, tween(NagMotion.FADE_OUT))),
                label = "topBarBack",
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NagIconButton(
                        NagIcons.ChevronLeft,
                        stringResource(R.string.nag_nav_back),
                        { latestBack?.invoke() },
                        Modifier.captionTarget(caption).testTag("top-bar-back"),
                        size = BACK_TARGET,
                        tint = colors.text,
                    )
                    Spacer(Modifier.width(dimens.gapXs))
                }
            }
            // the old title is gone before the new one fades in: two titles never show at once
            AnimatedContent(
                targetState = title,
                transitionSpec = { motion.topBarChange() },
                contentAlignment = Alignment.CenterStart,
                label = "topBarTitle",
                modifier = Modifier.weight(1f).padding(start = inset),
            ) { shown ->
                Text(shown, style = NagTheme.type.headline, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().semantics { heading() })
            }
            // before the magnifier, which keeps its place from page to page
            AnimatedVisibility(
                visible = onSettings != null,
                enter = fadeIn(NagMotion.fade(tier, tween(NagMotion.CROSSFADE, delayMillis = NagMotion.FADE_OUT))),
                exit = fadeOut(NagMotion.fade(tier, tween(NagMotion.FADE_OUT))),
                label = "topBarSettings",
            ) {
                NagIconButton(NagIcons.Settings, stringResource(R.string.nag_nav_settings), { latestSettings?.invoke() }, Modifier.captionTarget(caption).testTag("top-bar-settings"))
            }
            AnimatedVisibility(
                visible = onSearch != null,
                enter = fadeIn(NagMotion.fade(tier, tween(NagMotion.CROSSFADE, delayMillis = NagMotion.FADE_OUT))),
                exit = fadeOut(NagMotion.fade(tier, tween(NagMotion.FADE_OUT))),
                label = "topBarSearch",
            ) {
                NagIconButton(NagIcons.Search, stringResource(R.string.nag_search), { latestSearch?.invoke() }, Modifier.captionTarget(caption))
            }
            if (menus.isNotEmpty()) TopBarMenus(menus, Modifier.captionTarget(caption))
        }
    }
}

/**
 * 1.0.8 (Desktop Kit 2.8.0, the design audit's finding 15): the menu bar's menus in a window too narrow for the bar (the
 * rail's top bar: a tablet, a DeX window): a "≡" button ("Menüler") lists their titles, and a title opens its menu there.
 */
@Composable
internal fun TopBarMenus(menus: List<MenuSpec>, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    var chosen by remember { mutableStateOf<MenuSpec?>(null) }
    var height by remember { mutableIntStateOf(0) }
    Box(modifier.onSizeChanged { height = it.height }) {
        NagIconButton(NagIcons.Menu, stringResource(R.string.nag_menus), { open = true }, Modifier.testTag("top-bar-menus"), selected = open || chosen != null)
        MenuPopup(
            visible = open,
            onDismiss = { open = false },
            entries = menus.map { menu ->
                MenuEntry.Item(menu.title, {
                    open = false
                    chosen = menu
                })
            },
            offset = IntOffset(0, height),
        )
        val menu = chosen
        MenuPopup(
            visible = menu != null,
            onDismiss = { chosen = null },
            entries = menu?.entries?.invoke().orEmpty(),
            offset = IntOffset(0, height),
        )
    }
}

/** Desktop Kit 2.3's top bar over content scrolled beneath it: glass of [mode], a rule along its foot, faded in and out. */
@Composable
private fun Modifier.topBarGlass(mode: GlassMode, scrolled: Boolean): Modifier {
    val colors = NagTheme.colors
    val motion = NagTheme.motion
    val background by animateColorAsState(
        if (scrolled) colors.background.copy(alpha = 0f) else colors.background,
        motion.color(),
        label = "topBarGlass",
    )
    val ruleAlpha by animateFloatAsState(if (scrolled) 1f else 0f, if (motion.reduced) tween(0) else tween(NagMotion.MEDIUM), label = "topBarRule")
    val rule = colors.border
    return this
        .glass(NagGlass.chrome(colors), mode = mode, enabled = scrolled || background.alpha < 0.999f, rest = colors.background)
        .background(background)
        .drawBehind {
            if (ruleAlpha > 0f) {
                val line = 1.dp.toPx()
                drawRect(rule.copy(alpha = rule.alpha * ruleAlpha), topLeft = Offset(0f, size.height - line), size = Size(size.width, line))
            }
        }
}

/** The back arrow's target: a thumb's, with a pointer too. */
private val BACK_TARGET = 48.dp

/**
 * Large and extra-large: brand, application menus and the search/command field (Ctrl+K). In a
 * desktop window's [caption] bar (S-306) it is the bar: the brand and the space between move the
 * window, the menus and the field take their clicks, the system's buttons keep their place. Where
 * the system shows its app chip at the bar's start (DeX, 1.0.3: Desktop Kit 2.3), the chip names
 * the app and the bar starts with the menus.
 */
@Composable
fun MenuBarChrome(
    menus: @Composable RowScope.() -> Unit,
    search: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    caption: CaptionBar? = null,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val chip = caption.showsAppChip()
    Column(modifier.fillMaxWidth().background(colors.chrome)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxOf(dimens.menuBarHeight, caption?.height ?: 0.dp))
                .captionPadding(caption)
                .padding(start = 14.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!chip) {
                BrandMark(Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.nagmedar_shell_title), style = NagTheme.type.bodyStrong, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(14.dp))
            }
            Row(Modifier.captionTarget(caption), verticalAlignment = Alignment.CenterVertically, content = menus)
            Spacer(Modifier.weight(1f))
            Box(Modifier.captionTarget(caption)) { search() }
        }
        HorizontalRule()
    }
}

/**
 * Field-looking button that opens search / the command palette. Outlined as a field is (Desktop Kit
 * 2.0): in the light theme its surface is as white as the menu bar around it.
 */
@Composable
fun SearchField(onClick: () -> Unit, shortcut: String?, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = modifier
            .heightIn(min = dimens.controlHeight.coerceAtLeast(dimens.minTarget))
            .focusRing(state, shape)
            // the focus ring takes the outline's place
            .then(if (state.focused) Modifier else Modifier.border(1.dp, colors.borderStrong, shape))
            .background(stateBackground(state, rest = colors.surface), shape)
            .nagClickable(interaction, onClick, onClickLabel = stringResource(R.string.nag_search))
            .padding(start = 10.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NagIcons.Search, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(dimens.icon))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.nag_search_hint), style = NagTheme.type.body, color = colors.textTertiary, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        // 1.0.1: the keys with a keyboard only
        keyHint(shortcut)?.let { KeyCap(it) }
    }
}

/**
 * Keyboard key cap, e.g. "Ctrl+K", in the monospace face. Outlined (Desktop Kit 2.0): the light
 * theme's raised surface is as white as the bars, and the outline shows the key there.
 */
@Composable
fun KeyCap(text: String, modifier: Modifier = Modifier) {
    val colors = NagTheme.colors
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier
            .background(colors.surfaceRaised, shape)
            .border(1.dp, colors.border, shape)
            .padding(horizontal = 6.dp, vertical = 1.dp),
    ) {
        Text(text, style = NagTheme.type.mono, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun ChromeFill(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(NagTheme.colors.chrome))
}
