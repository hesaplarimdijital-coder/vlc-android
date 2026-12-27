package app.nagmedar.ui.podcast

import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode as ComposeInputMode
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.R
import app.nagmedar.ui.components.Around
import app.nagmedar.ui.components.ChipRow
import app.nagmedar.ui.components.FilterChip
import app.nagmedar.ui.components.LoadingState
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MenuPopup
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.StateAction
import app.nagmedar.ui.components.StatePanel
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.gridZoom
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.rememberGridStops
import app.nagmedar.ui.components.rememberGridZoom
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.components.toneColors
import app.nagmedar.ui.components.verticalScrollbar
import app.nagmedar.ui.covers.CoverTile
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.library.currentLocale
import app.nagmedar.ui.radio.RadioLabels
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.shell.OnReselect
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.currentWidthClass
import app.nagmedar.ui.shell.detailSharedElement
import app.nagmedar.ui.shell.plus
import app.nagmedar.ui.theme.NagTheme
import java.text.NumberFormat
import java.util.Locale

/** Of a category with fewer popular shows than this there is no chip: a tap for one or two rows. */
internal const val CHIP_SHOWS = 5

/**
 * 1.6.0: Keşfet, the popular shows of a country, as Apple Podcasts lists them: a chip for each category with some of
 * them, the country, then the shows in their order: rows on a phone, covers in a wide window. A show opens on its page,
 * its episodes there to be played before "Abone ol"; its "+" subscribes at once.
 */
@Composable
internal fun DiscoverTab(model: PodcastScreenModel, actions: PodcastActions, margin: Dp) {
    val res = LocalContext.current.resources
    val locale = currentLocale()
    val discover = model.discover
    val compact = currentWidthClass() == WidthClass.Compact
    val chart = discover.chart
    val shows = (chart as? ChartUi.Ready)?.shows.orEmpty()
    val categories = remember(shows, locale) { ApplePodcasts.categories(shows, locale) { it.label(res) }.filter { it.shows.size >= CHIP_SHOWS } }
    val listed = categories.firstOrNull { it.genre.id == discover.category }?.shows ?: shows
    val head: @Composable () -> Unit = { DiscoverHead(discover, categories, actions, margin, compact) }
    when (chart) {
        ChartUi.Loading -> Column(Modifier.fillMaxSize()) {
            head()
            LoadingState(stringResource(R.string.nag_pod_discover_loading), Modifier.padding(horizontal = margin - NagTheme.dimens.gapL), posters = 0)
        }
        is ChartUi.Failed -> Column(Modifier.fillMaxSize()) {
            head()
            PanelRoom(Modifier.weight(1f)) {
                val offline = chart.reason == SearchFailure.Offline
                StatePanel(
                    tone = if (offline) StateTone.Neutral else StateTone.Warning,
                    icon = if (offline) NagIcons.NetworkOff else NagIcons.Warning,
                    title = stringResource(R.string.nag_pod_discover_failed),
                    description = chart.reason.chartDescription(res),
                    primary = StateAction(stringResource(R.string.nag_pod_retry), actions.onRetryChart),
                    modifier = Modifier.testTag("podcast-discover-failed"),
                )
            }
        }
        is ChartUi.Ready -> if (compact) ChartRows(listed, model, actions, margin, head) else ChartGrid(listed, model, actions, margin, head)
    }
}

/** The categories' chips, "Popüler" and the country: two lines on a phone, one in a wide window. */
@Composable
private fun DiscoverHead(discover: DiscoverUi, categories: List<ChartCategory>, actions: PodcastActions, margin: Dp, compact: Boolean) {
    val title: @Composable () -> Unit = {
        Text(stringResource(R.string.nag_pod_popular), style = NagTheme.type.title, color = NagTheme.colors.text, maxLines = 1, modifier = Modifier.semantics { heading() })
    }
    if (compact) {
        Column(Modifier.padding(top = NagTheme.dimens.gapXs)) {
            CategoryChips(categories, discover.category, actions, PaddingValues(horizontal = margin))
            Row(Modifier.fillMaxWidth().padding(start = margin, end = margin - 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { title() }
                CountryButton(discover, actions)
            }
        }
    } else {
        Row(
            Modifier.fillMaxWidth().padding(start = margin, end = margin - 8.dp, top = NagTheme.dimens.gapS, bottom = NagTheme.dimens.gapXs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NagTheme.dimens.gapL),
        ) {
            title()
            Box(Modifier.weight(1f)) { CategoryChips(categories, discover.category, actions, PaddingValues(0.dp)) }
            CountryButton(discover, actions)
        }
    }
}

@Composable
private fun CategoryChips(categories: List<ChartCategory>, chosen: Int?, actions: PodcastActions, padding: PaddingValues) {
    if (categories.isEmpty()) return
    ChipRow(Modifier.fillMaxWidth().testTag("podcast-categories"), contentPadding = padding, wrap = false) {
        FilterChip(stringResource(R.string.nag_pod_popular_all), chosen == null, { actions.onCategory(null) }, single = true)
        categories.forEach { category ->
            FilterChip(category.name, chosen == category.genre.id, { actions.onCategory(category.genre.id) }, single = true)
        }
    }
}

/** "Türkiye ▾": whose popular shows these are; a tap lists the countries, the device's first. */
@Composable
private fun CountryButton(discover: DiscoverUi, actions: PodcastActions) {
    if (discover.country.isBlank()) return
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val locale = currentLocale()
    fun name(code: String) = RadioLabels.country(code.uppercase(Locale.ROOT), null, locale)
    val chosen = name(discover.country)
    val label = stringResource(R.string.nag_pod_country, chosen)
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(50)
    val inputModes = LocalInputModeManager.current
    var open by remember { mutableStateOf(false) }
    var byKeys by remember { mutableStateOf(false) }
    var height by remember { mutableIntStateOf(0) }
    Box(Modifier.onSizeChanged { height = it.height }) {
        Row(
            Modifier
                .heightIn(min = dimens.minTarget.coerceAtLeast(dimens.controlHeight))
                .focusRing(state, shape)
                .background(stateBackground(state, open), shape)
                .nagClickable(
                    interaction,
                    {
                        byKeys = inputModes.inputMode == ComposeInputMode.Keyboard
                        open = true
                    },
                    role = Role.DropdownList,
                )
                .semantics { contentDescription = label }
                .padding(horizontal = 8.dp)
                .testTag("podcast-country"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(chosen, style = NagTheme.type.label, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
            Icon(NagIcons.ChevronDown, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
        }
        MenuPopup(
            visible = open,
            onDismiss = { open = false },
            entries = if (open) {
                ApplePodcasts.countries(discover.home, locale, ::name).map { (code, country) ->
                    MenuEntry.Item(country, { actions.onCountry(code) }, checked = code == discover.country)
                }
            } else {
                emptyList()
            },
            offset = IntOffset(0, height + 4),
            minWidth = 180.dp,
            focusFirst = byKeys,
        )
    }
}

@Composable
private fun ChartRows(shows: List<ChartShow>, model: PodcastScreenModel, actions: PodcastActions, margin: Dp, head: @Composable () -> Unit) {
    val list = rememberLazyListState()
    val reduced = NagTheme.motion.reduced
    OnReselect { if (reduced) list.scrollToItem(0) else list.animateScrollToItem(0) }
    LazyColumn(
        Modifier.fillMaxSize().testTag("podcast-chart").verticalScrollbar(list),
        state = list,
        contentPadding = PaddingValues(bottom = NagTheme.dimens.gapS) + LocalShellBottomPadding.current,
    ) {
        item(key = "head") { head() }
        itemsIndexed(shows, key = { _, show -> FeedUrl.key(show.hit.feedUrl) }) { index, show ->
            ShowRow(show.hit, model, actions, Modifier.padding(start = margin - 8.dp, end = margin - 8.dp), rank = index + 1, ranks = shows.size)
        }
    }
}

@Composable
private fun ChartGrid(shows: List<ChartShow>, model: PodcastScreenModel, actions: PodcastActions, margin: Dp, head: @Composable () -> Unit) {
    val dimens = NagTheme.dimens
    val grid = rememberLazyGridState()
    val reduced = NagTheme.motion.reduced
    OnReselect { if (reduced) grid.scrollToItem(0) else grid.animateScrollToItem(0) }
    val stops = rememberGridStops(grid, shows.map { FeedUrl.key(it.hit.feedUrl) })
    // the covers as large as the subscriptions'
    val zoom = rememberGridZoom(150.dp, key = "podcasts")
    Column(Modifier.fillMaxSize()) {
        head()
        stops.Around(Modifier.weight(1f).fillMaxWidth()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(zoom.cellWidth),
                state = grid,
                modifier = Modifier.fillMaxSize().testTag("podcast-chart").then(stops.grid).verticalScrollbar(grid).gridZoom(zoom),
                contentPadding = PaddingValues(horizontal = margin - TILE_PAD, vertical = dimens.gapXs) + LocalShellBottomPadding.current,
                horizontalArrangement = Arrangement.spacedBy(dimens.gapS),
                verticalArrangement = Arrangement.spacedBy(dimens.gapS),
            ) {
                gridItemsIndexed(shows, key = { _, show -> FeedUrl.key(show.hit.feedUrl) }) { index, show ->
                    ChartTile(show.hit, index + 1, model, actions, stops.cell(FeedUrl.key(show.hit.feedUrl)))
                }
            }
        }
    }
}

/**
 * A popular show as a cover, its place and name under it; one subscribed to says so on it, the one whose page is open is
 * ringed. Subscribed to from its menu, it says how that goes, and why it could not be, as a row does.
 */
@Composable
private fun ChartTile(hit: PodcastHit, rank: Int, model: PodcastScreenModel, actions: PodcastActions, modifier: Modifier = Modifier) {
    val res = LocalContext.current.resources
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    val key = FeedUrl.key(hit.feedUrl)
    val subscribed = key in model.subscribedKeys
    val adding = if (subscribed) null else model.subscribing[key]
    ContextMenuArea(entries = { showMenu(res, hit, subscribed, actions) }, accessibilityLabel = res.getString(R.string.nag_pod_actions), modifier = modifier) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .focusRing(state, shape)
                .background(stateBackground(state), shape)
                .nagClickable(interaction, { actions.onOpenShow(hit) }, onClickLabel = res.getString(R.string.nag_pod_open))
                .padding(TILE_PAD)
                .testTag("podcast-chart-tile"),
        ) {
            val side = maxWidth
            val cover = rememberPodcastCover(hit.imageUrl, with(LocalDensity.current) { side.roundToPx().coerceAtMost(COVER_MAX_PX) })
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(if (key in model.openKeys) Modifier.border(2.dp, colors.accent, shape).padding(4.dp) else Modifier) {
                    CoverTile(cover, if (key in model.openKeys) side - 8.dp else side, corner = dimens.radiusControl, placeholder = NagIcons.Podcasts)
                    if (subscribed) SubscribedBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Rank(rank, 26f)
                    Column(Modifier.weight(1f)) {
                        Text(hit.title, style = NagTheme.type.bodyStrong, color = colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val under = if (adding == SubscribeUi.Working) res.getString(R.string.nag_pod_adding) else hit.author
                        if (under != null) Text(under, style = NagTheme.type.labelSmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (adding is SubscribeUi.Failed) Refused(adding.failure)
                    }
                }
            }
        }
    }
}

/** "✓ Abone" over a cover, on the page's colour so that it reads on any of them. */
@Composable
private fun SubscribedBadge(modifier: Modifier) {
    val colors = NagTheme.colors
    Row(
        modifier
            .background(colors.background.copy(alpha = 0.86f), RoundedCornerShape(50))
            .padding(start = 7.dp, end = 9.dp, top = 3.dp, bottom = 3.dp)
            .testTag("podcast-subscribed"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(NagIcons.Check, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(12.dp))
        Text(stringResource(R.string.nag_pod_subscribed), style = NagTheme.type.caption, color = colors.text, maxLines = 1)
    }
}

/** A show's place among those listed, in Bodoni's italic, [size] sp. */
@Composable
private fun Rank(rank: Int, size: Float, modifier: Modifier = Modifier) {
    val type = NagTheme.type
    val locale = currentLocale()
    Text(
        remember(rank, locale) { NumberFormat.getIntegerInstance(locale).format(rank) },
        style = type.display.copy(fontSize = type.size(size), lineHeight = type.size(size)),
        color = NagTheme.colors.accentText,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}

private fun showMenu(res: Resources, hit: PodcastHit, subscribed: Boolean, actions: PodcastActions): List<MenuEntry> = listOfNotNull(
    MenuEntry.Item(res.getString(R.string.nag_pod_open), { actions.onOpenShow(hit) }, icon = NagIcons.Podcasts),
    if (subscribed) null else MenuEntry.Item(res.getString(R.string.nag_pod_subscribe), { actions.onSubscribe(hit) }, icon = NagIcons.Plus),
    MenuEntry.Item(res.getString(R.string.nag_pod_copy_address), { actions.onCopy(hit.feedUrl) }),
)

/**
 * 1.6.0: a directory's show as a row, a search result or (with its [rank] among [ranks]) a popular one: a tap opens its
 * page, subscribed to or not; the "+" at its end subscribes without leaving the list.
 */
@Composable
internal fun ShowRow(hit: PodcastHit, model: PodcastScreenModel, actions: PodcastActions, modifier: Modifier = Modifier, rank: Int? = null, ranks: Int = 0) {
    val res = LocalContext.current.resources
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val focusState = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    val key = FeedUrl.key(hit.feedUrl)
    val subscribed = key in model.subscribedKeys
    val state = model.subscribing[key]
    val side = if (rank == null) COVER_ROW else COVER_RANKED
    val cover = rememberPodcastCover(hit.imageUrl, with(LocalDensity.current) { side.roundToPx() })
    ContextMenuArea(
        entries = { showMenu(res, hit, subscribed, actions) },
        accessibilityLabel = res.getString(R.string.nag_pod_actions),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .focusRing(focusState, shape)
                .background(stateBackground(focusState, key in model.openKeys), shape)
                .nagClickable(interaction, { actions.onOpenShow(hit) }, onClickLabel = res.getString(R.string.nag_pod_open))
                .padding(start = 8.dp, top = 6.dp, bottom = 6.dp)
                .testTag("podcast-result"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // the covers in one line under each other: every place as wide as the longest listed
            if (rank != null) Rank(rank, 24f, Modifier.widthIn(min = with(LocalDensity.current) { NagTheme.type.size(if (ranks > 99) 40f else if (ranks > 9) 28f else 20f).toDp() }))
            // on a phone the cover flies to the show's page header
            CoverTile(cover, side, Modifier.detailSharedElement(podcastCoverKey(hit.feedUrl)), corner = dimens.radiusControl, placeholder = NagIcons.Podcasts)
            Column(Modifier.weight(1f)) {
                Text(hit.title, style = NagTheme.type.bodyStrong, color = colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val meta = listOfNotNull(
                    hit.author,
                    hit.episodeCount?.takeIf { rank == null }?.let { res.getQuantityString(R.plurals.nag_pod_episodes, it, it) },
                ).joinToString(" · ")
                if (meta.isNotEmpty()) Text(meta, style = NagTheme.type.labelSmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!subscribed && state is SubscribeUi.Failed) Refused(state.failure)
            }
            SubscribeMark(hit, subscribed, state, actions)
        }
    }
}

/** Why a show could not be subscribed to, under its name. */
@Composable
private fun Refused(failure: FeedFailure) {
    val tone = toneColors(StateTone.Warning)
    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(NagIcons.Warning, contentDescription = null, tint = tone.icon, modifier = Modifier.size(14.dp).padding(top = 1.dp))
        Text(failure.describe(LocalContext.current.resources), style = NagTheme.type.labelSmall, color = tone.content, modifier = Modifier.testTag("podcast-result-warning"))
    }
}

/** A row's end: "+" ("Abone ol"), faded while it is being added, then the tick of a show subscribed to. */
@Composable
private fun SubscribeMark(hit: PodcastHit, subscribed: Boolean, state: SubscribeUi?, actions: PodcastActions) {
    val dimens = NagTheme.dimens
    val target = dimens.minTarget.coerceAtLeast(dimens.controlHeight)
    when {
        subscribed -> Box(Modifier.size(target).testTag("podcast-subscribed"), contentAlignment = Alignment.Center) {
            Icon(NagIcons.Check, contentDescription = stringResource(R.string.nag_pod_subscribed), tint = NagTheme.colors.accentText, modifier = Modifier.size(dimens.icon))
        }
        state == SubscribeUi.Working -> NagIconButton(NagIcons.Plus, stringResource(R.string.nag_pod_adding), {}, enabled = false, modifier = Modifier.testTag("podcast-subscribe-working"))
        else -> NagIconButton(NagIcons.Plus, stringResource(R.string.nag_pod_subscribe_to, hit.title), { actions.onSubscribe(hit) }, modifier = Modifier.testTag("podcast-subscribe"))
    }
}

/** A cover beside its place in a row, in dp. */
private val COVER_RANKED: Dp = 48.dp

/** A cover's room around it in a grid: for its hover and focus. */
internal val TILE_PAD: Dp = 6.dp
