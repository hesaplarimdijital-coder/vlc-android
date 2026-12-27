package app.nagmedar.ui.podcast

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagmedar.data.PodcastFeedSummary
import app.nagmedar.ui.R
import app.nagmedar.ui.components.Around
import app.nagmedar.ui.components.HorizontalRule
import app.nagmedar.ui.components.IconMenuButton
import app.nagmedar.ui.components.LoadingState
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MoreButton
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.NoResultsState
import app.nagmedar.ui.components.PullToRefresh
import app.nagmedar.ui.components.StateAction
import app.nagmedar.ui.components.StatePanel
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.ToneBadge
import app.nagmedar.ui.components.UndoBarState
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.copyToClipboard
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.gridZoom
import app.nagmedar.ui.components.listAppear
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.rememberGridStops
import app.nagmedar.ui.components.rememberGridZoom
import app.nagmedar.ui.components.rememberListAppear
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.components.tabMovesFocus
import app.nagmedar.ui.components.toActionGroups
import app.nagmedar.ui.components.verticalScrollbar
import app.nagmedar.ui.covers.CoverTile
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.music.EbruPage
import app.nagmedar.ui.music.WIDE_MARGIN
import app.nagmedar.ui.music.designText
import app.nagmedar.ui.openLink
import app.nagmedar.ui.playback.PlayerLinks
import app.nagmedar.ui.shell.DetailTransition
import app.nagmedar.ui.shell.ListDetailPanes
import app.nagmedar.ui.shell.LocalDetailBeside
import app.nagmedar.ui.shell.LocalNavKind
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.shell.LocalWindowRootInsets
import app.nagmedar.ui.shell.NavKind
import app.nagmedar.ui.shell.OnReselect
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.currentWidthClass
import app.nagmedar.ui.shell.detailSharedCard
import app.nagmedar.ui.shell.detailSharedElement
import app.nagmedar.ui.shell.plus
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.SemiBoldPlus
import java.util.Locale
import org.videolan.tools.AppScope

/** The OPML file's media type, as the apps that write it name it. */
private const val OPML_MIME = "text/x-opml"

/** The name the export suggests; the person may change it in the system's picker. */
private const val OPML_FILE = "nagmedar-podcasts.opml"

/** The widest the lists get on a big window: rows that long are hard to follow with the eyes. */
private val ListWidth = 960.dp

/** The widest the search field gets beside the tabs, and the least it is given there: with less it goes under them. */
private val FieldWidth = 372.dp
private val FieldMinWidth = 260.dp

/**
 * S-1101, S-1102: Podcasts: the subscriptions as covers or as a list, the search of Podcast Index and iTunes, a
 * podcast's page with its episodes, "add by RSS address" and the OPML import and export in the menu. 1.6.0: beside the
 * subscriptions Keşfet, a country's popular shows ([DiscoverTab]); a result or a popular show opens on its page, and is
 * subscribed to there, or by its "+". Ctrl+Shift+P puts the keyboard in the search field.
 */
@Composable
fun PodcastsScreen(undo: UndoBarState?, onSearch: (() -> Unit)? = null) {
    val app = LocalContext.current.applicationContext
    PodcastsScreen(undo, onSearch, remember(app) { PodcastCenter.repository(app) })
}

/** The screen over [repository]: the app's one, or a test's own. */
@Composable
internal fun PodcastsScreen(undo: UndoBarState?, onSearch: (() -> Unit)?, repository: PodcastRepository) {
    val context = LocalContext.current
    val app = context.applicationContext
    val scope = rememberCoroutineScope()
    // 1.6.0: the tab the page was left on, for as long as the app keeps the page's state
    var lastTab by rememberSaveable { mutableStateOf<PodcastTab?>(null) }
    val controller = remember(context, scope, undo, repository) {
        PodcastController(
            repository, PodcastCenter.search(), scope, app, undo,
            background = AppScope, imports = PodcastCenter.imports, player = ServiceEpisodePlayer(context),
            services = EpisodeServices(
                downloads = PodcastCenter.downloads(app),
                extras = PodcastCenter.extras(app),
                control = ServiceEpisodeControl,
                progress = PodcastCenter.tracker.progress,
                settings = { PodcastCenter.settingsStore(app).read() },
                onSubscribed = { PodcastCenter.schedule(app) },
                // 1.0.8: a pull on the subscriptions runs the periodic job's round now (its news told in a notice), one
                // at a time in the app
                refreshAll = { PodcastCenter.refreshNow(app) },
                refreshing = PodcastCenter.refreshing,
                heard = { ListenedEpisodes(app).order() },
                orders = ShowOrderStore(app),
            ),
            discovery = PodcastCenter.discovery(app), chartCountry = PodcastCenter.chartCountry(app), firstTab = lastTab,
        )
    }
    LaunchedEffect(controller) { snapshotFlow { controller.shownTab }.collect { lastTab = it } }
    LaunchedEffect(controller) { controller.follow() }
    PagesAskedFor(controller)
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) controller.importFile(uri) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(OPML_MIME)) { uri -> if (uri != null) controller.export(uri) }
    val actions = remember(controller, importer, exporter) {
        controller.actions(
            onCopy = { text -> copyToClipboard(app, app.getString(R.string.nag_streams_address), text, R.string.nag_pod_copied) },
            onOpenLink = { url -> openLink(context, url) },
            onImport = { importer.launch(arrayOf("*/*")) },
            onExport = { exporter.launch(OPML_FILE) },
        )
    }
    val focus = remember { FocusRequester() }
    val pending by PodcastCenter.searchFocusPending.collectAsState()
    LaunchedEffect(pending) {
        if (pending) {
            PodcastCenter.searchFocused()
            runCatching { focus.requestFocus() }
        }
    }
    PodcastsContent(controller.model, actions, focus, controller::listening, onSearch)
}

/** The pages asked for from outside the Podcasts are opened, and the requests taken. */
@Composable
internal fun PagesAskedFor(controller: PodcastController) {
    val app = LocalContext.current.applicationContext
    // a notification of new episodes was tapped, or (1.6.0) the show's name in a player: the show's page
    val requested by PodcastCenter.openRequest.collectAsState()
    LaunchedEffect(requested) {
        requested?.let { feedId ->
            controller.open(feedId)
            controller.openOver(PlayerLinks.takeEpisode())
            PodcastNotifier(app).clearNews(feedId)
            PodcastCenter.opened()
        }
    }
    // 1.6.0: a player's show that is not subscribed to: its feed's address is all there is of it
    val address = PlayerLinks.showAddress
    LaunchedEffect(address) {
        if (address != null) {
            controller.openAddress(address)
            controller.openOver(PlayerLinks.takeEpisode())
            PlayerLinks.showAddressTaken(address)
        }
    }
}

/**
 * The screen below the shell: [model] drawn, [actions] called. In tests it is given a model and no repository.
 * S-205: a podcast's page is the details of the subscriptions; an episode's page is the details of that page. With room for
 * two panes (DeX, tablet) the episodes take the list's place while an episode is open and its page is beside them; in a
 * phone window the episode's page fills the screen and Back returns to the podcast. [listening] is the player's place in
 * the open episode, read by the episode's page alone.
 */
@Composable
fun PodcastsContent(
    model: PodcastScreenModel,
    actions: PodcastActions,
    focus: FocusRequester = remember { FocusRequester() },
    listening: () -> Listening? = { model.episode?.listening },
    /** 1.1.3: the app's search, from a phone's chip over the band (the shell's top bar had it). */
    onSearch: (() -> Unit)? = null,
) {
    val page = model.page
    // 1.1.3: a phone's page draws its own top under the status bar: a show's page over it keeps clear of the status bar
    val statusTop = if (LocalNavKind.current == NavKind.BottomBar) {
        with(LocalDensity.current) { (LocalWindowRootInsets.current?.top?.getTop(this) ?: 0).toDp() }
    } else {
        0.dp
    }
    var retained by remember { mutableStateOf(page) }
    LaunchedEffect(page) { if (page != null) retained = page }
    val episodeOpen = model.episodeId != null
    ListDetailPanes(
        detail = page?.summary?.feed?.id,
        onCloseDetail = if (episodeOpen) actions.onCloseEpisode else actions.onClosePage,
        list = {
            val shown = page ?: retained
            // 1.0.8: the panes' own choice, which needs the room of both as well as a wide window
            if (LocalDetailBeside.current && episodeOpen && shown != null) {
                PodcastPageView(shown, fullScreen = false, actions = actions, downloads = model.downloads, selected = model.episodeId, refreshing = model.refreshingOf(shown), year = model.year)
            } else {
                PodcastList(model, actions, focus, onSearch)
            }
        },
        detailPane = { _, fullScreen ->
            val shownPage = page ?: retained
            if (fullScreen) {
                // a phone's window: the episode's page comes over the show's on the shared axis and Back
                // (the predictive gesture) takes it away again (Desktop Kit 0.2.0)
                val held = remember { EpisodeHold() }
                model.episode?.let { held.ui = it }
                Box(Modifier.fillMaxSize().padding(top = statusTop)) {
                    DetailTransition(
                        detail = model.episodeId,
                        onBack = actions.onCloseEpisode,
                        list = { shownPage?.let { PodcastPageView(it, fullScreen = true, actions = actions, downloads = model.downloads, refreshing = model.refreshingOf(it), year = model.year) } },
                    ) { _ ->
                        // closing, the page that was open stays until it has gone
                        EpisodeDetailPane(if (model.episodeId == null) model.copy(episode = held.ui) else model, fullScreen = true, actions, listening)
                    }
                }
            } else if (episodeOpen) {
                EpisodeDetailPane(model, fullScreen = false, actions, listening)
            } else {
                shownPage?.let { PodcastPageView(it, fullScreen = false, actions = actions, downloads = model.downloads, refreshing = model.refreshingOf(it), year = model.year) }
            }
        },
        widthKey = if (episodeOpen) "podcast-episode" else "podcast-page",
        defaultDetailWidth = if (episodeOpen) 600.dp else 420.dp,
        minDetailWidth = 340.dp,
        minListWidth = 420.dp,
        // 1.0.3: a phone's show opens from its row's cover (and from its tile, which grows into the page's header)
        sharedElements = true,
    )
    // 1.6.0: Back first closes the search of the show's episodes, then the page (registered when the search opens: after
    // the panes' own)
    if (page?.view?.searching == true && !episodeOpen) BackHandler { actions.onEpisodeQuery(null) }
    model.add?.let { AddAddressDialog(it, actions.onAddSubmit, actions.onAddDismiss) }
    model.importing?.let { ImportDialog(it, actions.onImportDismiss) }
    model.showSettings?.let { ShowSettingsDialog(it, actions) }
}

/** The episode's page last shown on a phone, kept while it closes; plain, so keeping it never redraws anything. */
private class EpisodeHold {
    var ui: EpisodeDetailUi? = null
}

@Composable
private fun PodcastList(model: PodcastScreenModel, actions: PodcastActions, focus: FocusRequester, onSearch: (() -> Unit)?) {
    val res = LocalContext.current.resources
    val subscriptions = model.subscriptions
    val compact = currentWidthClass() == WidthClass.Compact
    var grid by rememberSaveable { mutableStateOf(!compact) }
    val tab = model.shownTab
    val searching = model.search !is SearchUi.Idle
    val touch = NagTheme.inputMode == InputMode.Touch
    // the page's side margin: a phone's, or the wide masthead's
    val margin = if (compact) NagTheme.dimens.pagePadding else WIDE_MARGIN
    val menu = {
        val toggle = if (!searching && tab == PodcastTab.Subscriptions && !subscriptions.isNullOrEmpty()) viewMenu(res, grid) { grid = !grid } else emptyList()
        overflowMenu(res, subscriptions.orEmpty().isNotEmpty(), actions) + toggle
    }
    val title = stringResource(R.string.nag_nav_podcasts)
    val kept = rememberSaveableStateHolder()
    // 1.1.3: the Music page's ebru top: the band in the inks of what plays and the masthead fold away as the lists scroll;
    // 1.6.0: the tabs and the search stay; what was asked of the page besides (RSS, OPML, the view) is behind one "⋮",
    // on a phone the band's
    EbruPage(
        title = title,
        subtitle = null,
        section = title,
        onSearch = onSearch,
        options = menu,
        // a show's page over the whole of a phone's
        covered = { model.page != null },
        pinned = {
            PageHead(
                // the results are Keşfet's: what they stand in place of
                tab = if (searching) PodcastTab.Discover else tab,
                count = subscriptions?.size,
                actions = actions,
                margin = margin,
                field = { SearchField(model.query, actions, focus) },
                more = if (compact) {
                    null
                } else {
                    { IconMenuButton(NagIcons.MoreVertical, stringResource(R.string.nag_pod_more), entries = menu, modifier = Modifier.testTag("podcast-more")) }
                },
            )
        },
    ) {
        when (val search = model.search) {
            SearchUi.Idle -> when (tab) {
                null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LoadingState(stringResource(R.string.nag_pod_loading), Modifier.padding(top = NagTheme.dimens.gapL))
                }
                // each tab where it was scrolled to when it is come back to
                PodcastTab.Discover -> kept.SaveableStateProvider(tab) { DiscoverTab(model, actions, margin) }
                // 1.0.8 (Desktop Kit 2.8.0): a finger pulling the subscriptions down reads every one again (1.1.3: once the
                // top over them shows whole)
                PodcastTab.Subscriptions -> kept.SaveableStateProvider(tab) {
                    PullToRefresh(model.refreshing, actions.onRefresh, enabled = touch && !subscriptions.isNullOrEmpty()) {
                        Subscriptions(model, grid, actions, margin)
                    }
                }
            }
            SearchUi.Searching -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LoadingState(stringResource(R.string.nag_pod_searching), Modifier.padding(top = NagTheme.dimens.gapL), posters = 0)
            }
            is SearchUi.Found -> Results(search, model, actions, margin)
            is SearchUi.Failed -> PanelRoom {
                StatePanel(
                    tone = if (search.reason == SearchFailure.Offline) StateTone.Neutral else StateTone.Warning,
                    icon = if (search.reason == SearchFailure.Offline) NagIcons.NetworkOff else NagIcons.Warning,
                    title = search.reason.title(res),
                    description = search.reason.description(res),
                    primary = StateAction(stringResource(R.string.nag_pod_retry), actions.onSearch),
                    secondary = StateAction(stringResource(R.string.nag_pod_clear_search), actions.onClearSearch),
                )
            }
        }
    }
}

private fun overflowMenu(res: android.content.res.Resources, hasSubscriptions: Boolean, actions: PodcastActions): List<MenuEntry> = listOf(
    MenuEntry.Item(res.getString(R.string.nag_pod_add), actions.onAdd, icon = NagIcons.Plus),
    MenuEntry.Item(res.getString(R.string.nag_pod_menu_import), actions.onImport, icon = NagIcons.Folder),
    MenuEntry.Item(res.getString(R.string.nag_pod_menu_export), actions.onExport, icon = NagIcons.Downloads, enabled = hasSubscriptions),
)

/** The subscriptions' view as a line of the menu (1.0.1: a phone's; 1.6.0: every window's). */
private fun viewMenu(res: android.content.res.Resources, grid: Boolean, onToggle: () -> Unit): List<MenuEntry> = listOf(
    MenuEntry.Separator,
    MenuEntry.Item(
        res.getString(if (grid) R.string.nag_pod_view_list else R.string.nag_pod_view_grid),
        onToggle,
        icon = if (grid) NagIcons.ListView else NagIcons.Grid,
    ),
)

// ---------------------------------------------------------------- the tabs and the search

/**
 * 1.6.0: "Abonelikler · Keşfet" over a rule, the search field at their end with [more] ("⋮") after it; where there is no
 * room for a field of [FieldMinWidth] beside the tabs (a phone, a list beside an open show) it is under them. The field
 * is one and the same in both places: a window resized, a page opened beside the list leave the keyboard in it.
 */
@Composable
private fun PageHead(
    tab: PodcastTab?,
    count: Int?,
    actions: PodcastActions,
    margin: Dp,
    field: @Composable () -> Unit,
    more: (@Composable () -> Unit)?,
) {
    val gap = NagTheme.dimens.gapM
    Layout(
        contents = listOf({ HorizontalRule() }, { PageTabs(tab, count, actions) }, field, more ?: {}),
        modifier = Modifier.fillMaxWidth().padding(bottom = NagTheme.dimens.gapS),
    ) { (rules, tabs, fields, menus), constraints ->
        val loose = Constraints()
        val side = margin.roundToPx()
        val space = gap.roundToPx()
        val width = constraints.maxWidth - 2 * side
        val menu = menus.firstOrNull()?.measure(loose)
        val menuRoom = menu?.let { it.width + space / 2 } ?: 0
        // a tab's words start at the margin, its press reaches past it
        val inset = TabInset.roundToPx()
        val tabRoom = (width - menuRoom + inset).coerceAtLeast(0)
        val tabsWidth = tabs.first().maxIntrinsicWidth(Constraints.Infinity).coerceAtMost(tabRoom)
        val strip = tabs.first().measure(Constraints(minWidth = tabsWidth, maxWidth = tabsWidth))
        val beside = width - menuRoom - (tabsWidth - inset) - space
        val inLine = beside >= FieldMinWidth.roundToPx()
        val fieldWidth = if (inLine) minOf(beside, FieldWidth.roundToPx()) else width
        val entry = fields.first().measure(Constraints.fixedWidth(fieldWidth.coerceAtLeast(0)))
        val rule = rules.first().measure(Constraints.fixedWidth(width.coerceAtLeast(0)))
        val line = maxOf(strip.height, menu?.height ?: 0, if (inLine) entry.height + space else 0) + rule.height
        val height = if (inLine) line else line + space + entry.height
        layout(constraints.maxWidth, height) {
            // the chosen tab's mark lies on the rule, over it
            rule.placeRelative(side, line - rule.height)
            strip.placeRelative(side - inset, line - strip.height)
            menu?.placeRelative(side + width - menu.width + MenuInset.roundToPx(), (line - rule.height - menu.height) / 2)
            if (inLine) {
                entry.placeRelative(side + width - menuRoom - fieldWidth, (line - rule.height - entry.height) / 2)
            } else {
                entry.placeRelative(side, line + space)
            }
        }
    }
}

/** A tab's room before its words, and an icon button's around its icon: what stands on the margin is what is seen. */
private val TabInset = 12.dp
private val MenuInset = 8.dp

@Composable
private fun PageTabs(chosen: PodcastTab?, count: Int?, actions: PodcastActions) {
    Row(Modifier.horizontalScroll(rememberScrollState()).selectableGroup().testTag("podcast-tabs")) {
        PodcastTab.entries.forEach { tab ->
            val name = stringResource(if (tab == PodcastTab.Subscriptions) R.string.nag_pod_tab_subscriptions else R.string.nag_pod_tab_discover)
            PageTab(name, count.takeIf { tab == PodcastTab.Subscriptions && it != 0 }, tab == chosen, { actions.onTab(tab) }, Modifier.testTag("podcast-tab-" + tab.name.lowercase(Locale.ROOT)))
        }
    }
}

/** A tab as the Music page's are: its words, how many there are of them ([count]), and under the chosen one's words the ink's line, on the rule. */
@Composable
private fun PageTab(name: String, count: Int?, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = NagTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    Box(
        modifier
            .heightIn(min = 48.dp)
            .focusRing(state, shape)
            .background(stateBackground(state), shape)
            .semantics { this.selected = selected }
            .nagClickable(interaction, onClick, role = Role.Tab)
            .padding(horizontal = TabInset)
            .drawBehind {
                if (!selected) return@drawBehind
                // its top corners round, as the Music page's
                val line = 3.dp.toPx()
                val corner = CornerRadius(line)
                drawPath(Path().apply { addRoundRect(RoundRect(0f, size.height - line, size.width, size.height, topLeftCornerRadius = corner, topRightCornerRadius = corner)) }, colors.accent)
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(name, style = designText(16f, 21f, if (selected) SemiBoldPlus else FontWeight.Medium), color = if (selected) colors.text else colors.textSecondary, maxLines = 1)
            if (count != null) Text("$count", style = NagTheme.type.labelSmall, color = colors.textTertiary, maxLines = 1)
        }
    }
}

/**
 * A state in the middle of the room under the page's top ([StatePanel], [NoResultsState]). 1.6.0: it scrolls, and the top
 * folds away over it: on a small phone its buttons lay under the player, with no way to them.
 */
@Composable
internal fun PanelRoom(modifier: Modifier = Modifier, panel: @Composable () -> Unit) {
    val bars = LocalShellBottomPadding.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        val room = (maxHeight - bars.calculateBottomPadding()).coerceAtLeast(0.dp)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = bars) {
            item { Box(Modifier.fillMaxWidth().heightIn(min = room), contentAlignment = Alignment.Center) { panel() } }
        }
    }
}

@Composable
private fun SearchField(query: String, actions: PodcastActions, focus: FocusRequester) {
    PodcastField(
        query = query,
        placeholder = stringResource(R.string.nag_pod_search_placeholder),
        shortPlaceholder = stringResource(R.string.nag_sc_podcast_search),
        onChange = actions.onQueryChange,
        onEnter = actions.onSearch,
        // Escape empties the field; with it empty the key belongs to the shell
        onEscape = {
            if (query.isEmpty()) {
                false
            } else {
                actions.onClearSearch()
                true
            }
        },
        focus = focus,
        tag = "podcast-search",
        closeLabel = stringResource(R.string.nag_search_clear),
        onClose = actions.onClearSearch.takeIf { query.isNotEmpty() },
    )
}

/** A search field of the podcasts' pages: [placeholder] is its name too; [onClose] is the button at its end, while there is one. */
@Composable
internal fun PodcastField(
    query: String,
    placeholder: String,
    onChange: (String) -> Unit,
    onEscape: () -> Boolean,
    focus: FocusRequester,
    tag: String,
    closeLabel: String,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** Shown in place of [placeholder] where that one would be cut (large letters on a phone). */
    shortPlaceholder: String = placeholder,
    /** Enter's; none, and it only puts the keyboard away. */
    onEnter: (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val shape = RoundedCornerShape(dimens.radiusControl)
    val enter = onEnter ?: { keyboard?.hide() }
    Row(
        modifier
            .heightIn(min = dimens.minTarget.coerceAtLeast(44.dp))
            .background(colors.surface, shape)
            .border(1.dp, colors.controlBorder, shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NagIcons.Search, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(dimens.icon))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = NagTheme.type.body.copy(color = colors.text),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { enter() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .tabMovesFocus(focusManager)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.Enter, Key.NumPadEnter -> {
                                enter()
                                true
                            }
                            Key.Escape -> onEscape()
                            else -> false
                        }
                    }
                    .semantics { contentDescription = placeholder }
                    .testTag(tag),
                // the whole height of the frame takes the finger, not the line of text alone
                decorationBox = { field ->
                    BoxWithConstraints(Modifier.heightIn(min = dimens.minTarget.coerceAtLeast(44.dp)), contentAlignment = Alignment.CenterStart) {
                        val style = NagTheme.type.body.copy(fontSize = NagTheme.type.label.fontSize)
                        val whole = rememberFits(placeholder, style, constraints.maxWidth)
                        if (query.isEmpty()) Text(if (whole) placeholder else shortPlaceholder, style = style, color = colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        field()
                    }
                },
            )
        }
        if (onClose != null) NagIconButton(NagIcons.Close, closeLabel, onClose)
    }
}

@Composable
private fun Results(search: SearchUi.Found, model: PodcastScreenModel, actions: PodcastActions, margin: Dp) {
    if (search.hits.isEmpty()) {
        PanelRoom {
            NoResultsState(
                title = stringResource(R.string.nag_pod_no_results, search.term),
                detail = stringResource(R.string.nag_pod_no_results_detail),
                suggestions = listOf(
                    StateAction(stringResource(R.string.nag_pod_clear_search), actions.onClearSearch),
                    StateAction(stringResource(R.string.nag_pod_add), actions.onAdd),
                ),
            )
        }
        return
    }
    // a row's own room before its cover is within the margin
    val side = margin - 8.dp
    LazyColumn(
        Modifier.fillMaxSize().testTag("podcast-results"),
        contentPadding = PaddingValues(horizontal = side, vertical = NagTheme.dimens.gapS) + LocalShellBottomPadding.current,
        verticalArrangement = Arrangement.spacedBy(NagTheme.dimens.gapXs),
    ) {
        item(key = "header") {
            Text(
                if (search.searching) stringResource(R.string.nag_pod_searching) else pluralStringResource(R.plurals.nag_pod_results, search.hits.size, search.hits.size, search.term),
                style = NagTheme.type.label,
                color = NagTheme.colors.textSecondary,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = NagTheme.dimens.gapXs),
            )
        }
        items(search.hits, key = { FeedUrl.key(it.feedUrl) }) { hit -> ShowRow(hit, model, actions, Modifier.widthIn(max = ListWidth)) }
    }
}

// ---------------------------------------------------------------- subscriptions

@Composable
private fun Subscriptions(model: PodcastScreenModel, grid: Boolean, actions: PodcastActions, margin: Dp) {
    val res = LocalContext.current.resources
    val subscriptions = model.subscriptions
    val shelves = model.shelves
    when {
        // 1.6.0: with what stands over them: the covers do not move down a moment after they came
        subscriptions == null || (shelves == null && subscriptions.isNotEmpty()) -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LoadingState(res.getString(R.string.nag_pod_loading), Modifier.padding(top = NagTheme.dimens.gapL))
        }
        subscriptions.isEmpty() -> PanelRoom {
            StatePanel(
                tone = StateTone.Neutral,
                icon = NagIcons.Podcasts,
                title = stringResource(R.string.nag_pod_empty_title),
                primary = StateAction(stringResource(R.string.nag_pod_tab_discover)) { actions.onTab(PodcastTab.Discover) },
                secondary = StateAction(stringResource(R.string.nag_pod_menu_import), actions.onImport),
            )
        }
        else -> {
            val few = if (currentWidthClass() == WidthClass.Compact) FRESH_PHONE else FRESH_WIDE
            var all by rememberSaveable { mutableStateOf(false) }
            val over = shelfPieces(shelves ?: PodcastShelves(), model.downloads, actions, model.year, margin, if (grid) TILE_PAD else ROW_PAD, few, all) { all = it }
            if (grid) SubscriptionGrid(subscriptions, over, actions, margin) else SubscriptionList(subscriptions, over, actions, margin)
        }
    }
}

private fun subscriptionMenu(res: android.content.res.Resources, summary: PodcastFeedSummary, actions: PodcastActions): List<MenuEntry> = listOf(
    MenuEntry.Item(res.getString(R.string.nag_pod_open), { actions.onOpen(summary.feed.id) }, icon = NagIcons.Podcasts),
    MenuEntry.Item(res.getString(R.string.nag_pod_copy_address), { actions.onCopy(summary.feed.feedUrl) }),
    MenuEntry.Separator,
    MenuEntry.Item(res.getString(R.string.nag_pod_unsubscribe), { actions.onUnsubscribe(summary.feed.id) }, icon = NagIcons.Delete, destructive = true),
)

@Composable
private fun SubscriptionGrid(subscriptions: List<PodcastFeedSummary>, over: List<ShelfPiece>, actions: PodcastActions, margin: Dp) {
    val dimens = NagTheme.dimens
    val appear = rememberListAppear()
    // 1.0.8 (Desktop Kit 2.8.0): one stop of the Tab key, a scrollbar for the mouse, and covers as large as the user makes
    // them (Ctrl with the wheel, a pinch, Ctrl with + and −)
    val grid = rememberLazyGridState()
    val reduced = NagTheme.motion.reduced
    // 1.0.8: the Podcastler entry tapped again: to the top
    OnReselect { if (reduced) grid.scrollToItem(0) else grid.animateScrollToItem(0) }
    val stops = rememberGridStops(grid, subscriptions.map { it.feed.id })
    StayAtStart(over.firstOrNull()?.key, { grid.firstVisibleItemIndex == 0 && grid.firstVisibleItemScrollOffset == 0 }) { grid.requestScrollToItem(0) }
    val zoom = rememberGridZoom(150.dp, key = "podcasts")
    stops.Around(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(zoom.cellWidth),
            state = grid,
            modifier = Modifier.fillMaxSize().testTag("podcast-grid").then(stops.grid).verticalScrollbar(grid).gridZoom(zoom),
            contentPadding = PaddingValues(horizontal = margin - TILE_PAD, vertical = dimens.gapS) + LocalShellBottomPadding.current,
            horizontalArrangement = Arrangement.spacedBy(dimens.gapM),
            verticalArrangement = Arrangement.spacedBy(dimens.gapM),
        ) {
            over.forEach { piece ->
                item(key = piece.key, span = { GridItemSpan(maxLineSpan) }, contentType = "shelf") {
                    Box(stops.lead(piece.key)) { piece.content() }
                }
            }
            gridItemsIndexed(subscriptions, key = { _, summary -> summary.feed.id }) { index, summary ->
                SubscriptionTile(summary, actions, Modifier.listAppear(appear, index).then(stops.cell(summary.feed.id)))
            }
        }
    }
}

@Composable
private fun SubscriptionTile(summary: PodcastFeedSummary, actions: PodcastActions, modifier: Modifier = Modifier) {
    val res = LocalContext.current.resources
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    ContextMenuArea(
        entries = { subscriptionMenu(res, summary, actions) },
        accessibilityLabel = res.getString(R.string.nag_pod_actions),
        modifier = modifier,
    ) {
        BoxWithConstraints(
            Modifier
                // 1.0.3: on a phone the tile grows into the show's page header
                .detailSharedCard(podcastCardKey(summary.feed.feedUrl), shape)
                .fillMaxWidth()
                .focusRing(state, shape)
                .background(stateBackground(state), shape)
                .nagClickable(interaction, { actions.onOpen(summary.feed.id) }, onClickLabel = res.getString(R.string.nag_pod_open))
                .padding(TILE_PAD)
                .testTag("podcast-tile"),
        ) {
            val side = maxWidth
            val cover = rememberPodcastCover(summary.feed.imageUrl, with(LocalDensity.current) { side.roundToPx().coerceAtMost(COVER_MAX_PX) })
            Column {
                Box {
                    CoverTile(cover, side, Modifier.detailSharedElement(podcastCoverKey(summary.feed.feedUrl)), corner = dimens.radiusControl, placeholder = NagIcons.Podcasts)
                    if (summary.newCount > 0) {
                        ToneBadge(
                            pluralStringResource(R.plurals.nag_pod_new, summary.newCount, summary.newCount),
                            StateTone.Info,
                            Modifier.align(Alignment.TopEnd).padding(6.dp).testTag("podcast-new"),
                        )
                    }
                }
                Spacer(Modifier.size(6.dp))
                Text(summary.feed.title, style = NagTheme.type.bodyStrong, color = colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                AuthorAndCount(summary.feed.author, res.getQuantityString(R.plurals.nag_pod_episodes, summary.episodeCount, summary.episodeCount))
            }
        }
    }
}

/** 1.6.0: "Ayşe Demir · 148 bölüm"; where both have no room on one line, one under the other: the count is never cut. */
@Composable
internal fun AuthorAndCount(author: String?, count: String?) {
    if (author == null && count == null) return
    val style = NagTheme.type.labelSmall
    val color = NagTheme.colors.textSecondary
    BoxWithConstraints {
        val line = listOfNotNull(author, count).joinToString(" · ")
        if (author == null || count == null || rememberFits(line, style, constraints.maxWidth)) {
            Text(line, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            Column {
                Text(author, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("podcast-author"))
                Text(count, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("podcast-count"))
            }
        }
    }
}

/** Whether [text] is whole on one line [width] px wide. */
@Composable
private fun rememberFits(text: String, style: TextStyle, width: Int): Boolean {
    val measurer = rememberTextMeasurer()
    return remember(measurer, text, style, width) { measurer.measure(text, style, maxLines = 1, softWrap = false).size.width <= width }
}

@Composable
private fun SubscriptionList(subscriptions: List<PodcastFeedSummary>, over: List<ShelfPiece>, actions: PodcastActions, margin: Dp) {
    val dimens = NagTheme.dimens
    val appear = rememberListAppear()
    // 1.0.8 (Desktop Kit 2.8.0): the Podcastler entry tapped again: to the top; a scrollbar for the mouse
    val list = rememberLazyListState()
    val reduced = NagTheme.motion.reduced
    OnReselect { if (reduced) list.scrollToItem(0) else list.animateScrollToItem(0) }
    list.StayAtStart(over.firstOrNull()?.key)
    LazyColumn(
        Modifier.fillMaxSize().testTag("podcast-list").verticalScrollbar(list),
        state = list,
        contentPadding = PaddingValues(horizontal = margin - 8.dp, vertical = dimens.gapS) + LocalShellBottomPadding.current,
        verticalArrangement = Arrangement.spacedBy(dimens.gapXs),
    ) {
        over.forEach { piece -> item(key = piece.key, contentType = "shelf") { piece.content() } }
        itemsIndexed(subscriptions, key = { _, summary -> summary.feed.id }) { index, summary ->
            SubscriptionRow(summary, actions, Modifier.listAppear(appear, index).widthIn(max = ListWidth))
        }
    }
}

@Composable
private fun SubscriptionRow(summary: PodcastFeedSummary, actions: PodcastActions, modifier: Modifier = Modifier) {
    val res = LocalContext.current.resources
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    val cover = rememberPodcastCover(summary.feed.imageUrl, with(LocalDensity.current) { COVER_ROW.roundToPx() })
    ContextMenuArea(
        entries = { subscriptionMenu(res, summary, actions) },
        accessibilityLabel = res.getString(R.string.nag_pod_actions),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = dimens.minTarget)
                .focusRing(state, shape)
                .background(stateBackground(state), shape)
                .nagClickable(interaction, { actions.onOpen(summary.feed.id) }, onClickLabel = res.getString(R.string.nag_pod_open))
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("podcast-row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1.0.3: on a phone the cover flies to the show's page header
            CoverTile(cover, COVER_ROW, Modifier.detailSharedElement(podcastCoverKey(summary.feed.feedUrl)), placeholder = NagIcons.Podcasts)
            Column(Modifier.weight(1f)) {
                Text(summary.feed.title, style = NagTheme.type.bodyStrong, color = colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                AuthorAndCount(summary.feed.author, res.getQuantityString(R.plurals.nag_pod_episodes, summary.episodeCount, summary.episodeCount))
            }
            if (summary.newCount > 0) {
                ToneBadge(pluralStringResource(R.plurals.nag_pod_new, summary.newCount, summary.newCount), StateTone.Info, Modifier.testTag("podcast-new"))
            }
            // 1.0.8 (Desktop Kit 2.8.0, the audit's finding 7): by touch the show's actions in sight, not only behind a long press
            if (NagTheme.inputMode == InputMode.Touch) {
                MoreButton(groups = { subscriptionMenu(res, summary, actions).toActionGroups() }, title = summary.feed.title)
            } else {
                Icon(NagIcons.ChevronRight, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(dimens.icon))
            }
        }
    }
}

/** The cover in a row, in dp. */
internal val COVER_ROW: Dp = 56.dp

/** 1.0.3: what a show's cover is called on both sides of its page's transition (its row or tile, the page's header); 1.6.0: by its address, as a directory's show has no id. */
internal fun podcastCoverKey(feedUrl: String): String = "podcast-cover-" + FeedUrl.key(feedUrl)

/** 1.0.3: what a show's tile and its page's header are called in the transition: the tile grows into the header. */
internal fun podcastCardKey(feedUrl: String): String = "podcast-card-" + FeedUrl.key(feedUrl)

/** Covers are decoded no larger than this, however wide the tile. */
internal const val COVER_MAX_PX = 480
