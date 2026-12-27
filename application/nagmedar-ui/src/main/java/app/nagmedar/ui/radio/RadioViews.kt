package app.nagmedar.ui.radio

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import app.nagmedar.ui.R
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MoreButton
import app.nagmedar.ui.components.NagButton
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.PlayingName
import app.nagmedar.ui.components.rememberNameTurns
import app.nagmedar.ui.components.StateAction
import app.nagmedar.ui.components.StatePanel
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.TooltipArea
import app.nagmedar.ui.components.UndoBarState
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.fadingEdges
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.lazyKeys
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.components.toActionGroups
import app.nagmedar.ui.components.listAppear
import app.nagmedar.ui.components.rememberListAppear
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.input.ShortcutId
import app.nagmedar.ui.input.ShortcutRegistry
import app.nagmedar.ui.library.currentLocale
import app.nagmedar.ui.music.EbruPage
import app.nagmedar.ui.music.PlaylistTab
import app.nagmedar.ui.radio.record.RecordedTrack
import app.nagmedar.ui.radio.record.RecordingsController
import app.nagmedar.ui.radio.record.RecordingsTab
import app.nagmedar.ui.radio.record.toRecording
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.currentWidthClass
import app.nagmedar.ui.shell.plus
import app.nagmedar.ui.theme.NagTheme
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.flow.first
import org.videolan.tools.Notices

/** The widest the radio screen's content grows. */
internal val RadioContentWidth = 960.dp
private val ContentWidth = RadioContentWidth

/**
 * S-1105, S-1106: the radio screen: tabs for the favourites, the directory (Keşfet, [DiscoverTab]) and the recent,
 * under the strip (on wide windows) that shows the station on the air with the title its stream sends. Enter on a station plays it; its
 * menu (right click, the Menu key, the button at its end) plays, favourites, votes, copies the stream's address and
 * takes it out. [searchRequested] (the search shortcut) opens Keşfet and puts the keyboard in the box, and is answered
 * with [onSearchHandled]; what is taken out can be put back through [undo]. With [recordings] (S-1107, S-207) a
 * Recordings tab joins the lists, and each station's menu can record it.
 *
 * 1.6.0: it opens on the favourites when there is one, else on Keşfet; the imported stations and the import are in the
 * page's menu; the station on the air is marked in the lists, and a tap on it pauses it ([onTogglePlay]). On a phone the
 * chip at the top searches the radios (Keşfet's box); [onSearch], the app's search, is a button in a short, wider window.
 */
@Composable
fun RadioPage(
    controller: RadioController,
    modifier: Modifier = Modifier,
    searchRequested: Boolean = false,
    onSearchHandled: () -> Unit = {},
    onCopyAddress: (Station) -> Unit = {},
    onImport: () -> Unit = {},
    onTogglePlay: () -> Unit = {},
    undo: UndoBarState? = null,
    now: () -> Long = System::currentTimeMillis,
    recordings: RecordingsController? = null,
    recordingActions: RecordingActions = RecordingActions(),
    recordingsRequested: Boolean = false,
    onRecordingsHandled: () -> Unit = {},
    recordingsLive: Boolean = true,
    onSearch: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val res = context.resources
    val compact = currentWidthClass() == WidthClass.Compact
    val tab = controller.tab
    val focus = remember { FocusRequester() }
    // the phone's search chip, answered as the shortcut is
    var searchAsked by remember { mutableStateOf(false) }
    LaunchedEffect(searchRequested || searchAsked, tab, controller.opened) {
        if (!searchRequested && !searchAsked) return@LaunchedEffect
        if (tab != RadioTab.Discover || !controller.opened) {
            controller.select(RadioTab.Discover)
        } else {
            focus.requestFocus()
            searchAsked = false
            if (searchRequested) onSearchHandled()
        }
    }
    // S-207: the recordings asked for (Alt+Shift+R)
    LaunchedEffect(recordingsRequested) {
        if (!recordingsRequested) return@LaunchedEffect
        if (recordings != null) controller.select(RadioTab.Recordings)
        onRecordingsHandled()
    }
    val notice = controller.notice
    LaunchedEffect(notice) {
        if (notice == null) return@LaunchedEffect
        val text = noticeText(res, notice)
        if (notice is RadioNotice.Removed && undo != null) {
            undo.show(text, res.getString(R.string.nag_sc_undo), ShortcutRegistry.chordLabel(ShortcutId.Undo, res)) { controller.undo(notice) }
        } else {
            Notices.show(context, text)
        }
        controller.noticed()
    }
    val rows = StationRows(
        compact = compact,
        now = now,
        onCopyAddress = onCopyAddress,
        onRecord = recordings?.let { rec -> { station -> rec.record(station.toRecording()) } },
        onTogglePlay = onTogglePlay,
    )
    // 1.6.0: what was a tab of its own (the imported stations) and its button
    val options: () -> List<MenuEntry> = {
        buildList {
            if (!controller.imported.isNullOrEmpty()) {
                add(MenuEntry.Item(res.getString(R.string.nag_radio_tab_imported), { controller.select(RadioTab.Imported) }, icon = NagIcons.Radio))
            }
            add(MenuEntry.Item(res.getString(R.string.nag_radio_import), onImport, icon = NagIcons.FolderAdd))
        }
    }
    BackHandler(enabled = tab == RadioTab.Imported) { controller.closeImported() }
    // 1.1.3: the Music page's ebru top: the band in the inks of what plays, the masthead, the station on the air under it,
    // folding away as the lists scroll; the tabs stay (a phone's chips name the one shown once the band has gone)
    EbruPage(
        title = stringResource(R.string.nag_nav_radio),
        subtitle = null,
        section = stringResource(tabName(tab)),
        modifier = modifier,
        // a phone's chip searches what the page is about; on Keşfet its box is there
        onSearch = if (compact) ({ searchAsked = true }).takeIf { tab != RadioTab.Discover } else onSearch,
        searchLabel = stringResource(R.string.nag_radio_search_stations),
        options = options,
        // as far as the rows go: the page's "⋮" over their "⋯"
        column = Modifier.padding(end = NagTheme.dimens.pagePadding - 8.dp).widthIn(max = NagTheme.dimens.pagePadding - 8.dp + ContentWidth),
        actions = {
            MoreButton(
                groups = { options().toActionGroups() },
                contentDescription = stringResource(R.string.nag_music_options),
                icon = NagIcons.MoreVertical,
                modifier = Modifier.testTag("radio-options"),
            )
        },
        // 1.6.0: not on a phone, where the mini player says the same a hand's width below, and the list's row too
        header = { if (!compact) controller.now?.let { NowStrip(it, onTogglePlay) } },
        pinned = {
            RadioTabs(
                tab.takeIf { controller.opened },
                // on a phone the four tabs' names fill the strip: only the recordings going on are counted there
                buildMap {
                    if (!compact) {
                        put(RadioTab.Favourites, controller.favourites?.size)
                        put(RadioTab.Recent, controller.recent?.size)
                    }
                    put(RadioTab.Recordings, recordings?.live?.size?.takeIf { it > 0 })
                },
                controller::select,
                compact = compact,
                tabs = RadioTab.entries.filter { it.inStrip && (it != RadioTab.Recordings || recordings != null) },
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            if (compact) controller.now?.let { SongSaid(it) }
            if (controller.opened) when (tab) {
                RadioTab.Discover -> DiscoverTab(controller, focus, rows)
                RadioTab.Favourites -> SavedTab(tab, controller.favourites, controller, rows, onImport)
                RadioTab.Recent -> SavedTab(tab, controller.recent, controller, rows, onImport)
                RadioTab.Imported -> SavedTab(tab, controller.imported, controller, rows, onImport)
                RadioTab.Recordings -> if (recordings != null) {
                    RecordingsTab(
                        recordings,
                        stations = (controller.favourites.orEmpty() + controller.recent.orEmpty() + controller.imported.orEmpty()).distinctBy { it.key },
                        undo = undo,
                        autoRefresh = recordingsLive,
                        onShare = recordingActions.onShare,
                        onChooseFolder = recordingActions.onChooseFolder,
                        onUseDefaultFolder = recordingActions.onUseDefaultFolder,
                        onAllowExact = recordingActions.onAllowExact,
                        onSearchStations = { controller.select(RadioTab.Discover) },
                    )
                }
            }
        }
    }
}

/** What a notice says. */
fun noticeText(res: Resources, notice: RadioNotice): String = when (notice) {
    is RadioNotice.Voted -> res.getString(R.string.nag_radio_voted, notice.station)
    is RadioNotice.AlreadyVoted -> res.getString(R.string.nag_radio_already_voted, notice.station)
    is RadioNotice.VoteRefused -> res.getString(R.string.nag_radio_vote_refused)
    RadioNotice.VoteOffline -> res.getString(R.string.nag_radio_vote_offline)
    is RadioNotice.Removed -> res.getString(R.string.nag_radio_removed, notice.station.name)
    is RadioNotice.Imported -> listOfNotNull(
        notice.count.takeIf { it > 0 || notice.present == 0 }?.let { res.getQuantityString(R.plurals.nag_radio_imported, it, it) },
        notice.present.takeIf { it > 0 }?.let { res.getQuantityString(R.plurals.nag_radio_import_present, it, it) },
        notice.skipped.takeIf { it > 0 }?.let { res.getQuantityString(R.plurals.nag_radio_import_skipped, it, it) },
    ).joinToString("; ")
    RadioNotice.Failed -> res.getString(R.string.nag_radio_failed)
    is RadioNotice.ImportFailed -> res.getString(
        when (notice.problem) {
            ImportProblem.NotAPlaylist -> R.string.nag_radio_import_unsupported
            ImportProblem.Empty -> R.string.nag_radio_import_empty
            ImportProblem.TooLarge -> R.string.nag_radio_import_large
            ImportProblem.Unreadable -> R.string.nag_radio_import_failed
        },
    )
}

/** The tabs' names. */
private fun tabName(tab: RadioTab): Int = when (tab) {
    RadioTab.Favourites -> R.string.nag_radio_tab_favourites
    RadioTab.Recent -> R.string.nag_radio_tab_recent
    RadioTab.Discover -> R.string.nag_radio_tab_discover
    RadioTab.Imported -> R.string.nag_radio_tab_imported
    RadioTab.Recordings -> R.string.nag_radio_tab_recordings
}

/**
 * The lists' tabs, scrolled sideways when they do not fit: the end that goes on fades out, and the
 * chosen tab is scrolled into sight. A count shows where the list has stations. 1.6.0: four, which fit
 * a phone ([compact]: closer together); no tab is chosen ([selected] null) on the imported stations.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RadioTabs(selected: RadioTab?, counts: Map<RadioTab, Int?>, onSelect: (RadioTab) -> Unit, compact: Boolean, tabs: List<RadioTab>) {
    val inner = if (compact) 8.dp else 12.dp
    val scroll = rememberScrollState()
    Row(
        Modifier
            .fillMaxWidth()
            .fadingEdges(scroll, TABS_FADE, NagTheme.colors.background)
            .horizontalScroll(scroll)
            .padding(horizontal = NagTheme.dimens.pagePadding - 8.dp, vertical = 2.dp)
            .testTag("radio-tabs"),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            key(tab) {
                val sight = remember { BringIntoViewRequester() }
                var size by remember { mutableStateOf(IntSize.Zero) }
                if (tab == selected) {
                    val margin = with(LocalDensity.current) { TABS_FADE.toPx() }
                    LaunchedEffect(Unit) {
                        // once the strip is laid out and wider than the window; clear of the fade beside it
                        snapshotFlow { scroll.maxValue }.first { it > 0 }
                        sight.bringIntoView(Rect(-margin, 0f, size.width + margin, size.height.toFloat()))
                    }
                }
                Box(Modifier.bringIntoViewRequester(sight).onSizeChanged { size = it }.testTag("radio-tab-${tab.name.lowercase()}")) {
                    PlaylistTab(stringResource(tabName(tab)), counts[tab]?.takeIf { it > 0 }, selected = tab == selected, padding = inner, onClick = { onSelect(tab) })
                }
            }
        }
    }
}

/** How far the tabs fade where the strip goes on: far enough to show it (1.6.0), as Music's on a phone. */
private val TABS_FADE = 40.dp

/** The station on the air: its logo, the title its stream sends (the station's name when it sends none), who sings it, and play or pause. */
@Composable
private fun NowStrip(now: RadioNow, onToggle: () -> Unit) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val shape = RoundedCornerShape(dimens.radiusControl)
    val display = now.display
    // 1.6.0: the names scroll where they do not fit, as in the player
    val turns = rememberNameTurns()
    val line = if (display.hasTrack) listOf(display.artist, display.album).filter { it.isNotEmpty() }.joinToString(" · ") else stringResource(R.string.nag_radio_live)
    Box(Modifier.fillMaxWidth().padding(horizontal = dimens.pagePadding, vertical = dimens.gapXs)) {
        Row(
            Modifier
                // 1.6.0: its end on the search box's and the rows' words' (the rows run 8 dp past the page's margins)
                .widthIn(max = ContentWidth - 16.dp)
                .fillMaxWidth()
                .background(colors.surface, shape)
                .border(1.dp, colors.border, shape)
                .padding(8.dp)
                .testTag("radio-now"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StationLogo(now.station, 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                // a new title is said to a screen reader when it changes
                PlayingName(
                    display.title,
                    style = NagTheme.type.bodyStrong,
                    color = colors.text,
                    playing = now.playing,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("radio-now-title"),
                    turns = turns,
                )
                if (line.isNotEmpty()) {
                    PlayingName(line, NagTheme.type.labelSmall, colors.textSecondary, now.playing, Modifier.testTag("radio-now-line"), item = display.title, turns = turns)
                }
            }
            NagIconButton(
                if (now.playing) NagIcons.Pause else NagIcons.Play,
                stringResource(if (now.playing) R.string.nag_pause else R.string.nag_play),
                onToggle,
                modifier = Modifier.testTag("radio-now-toggle"),
            )
        }
    }
}

/**
 * 1.6.0: a phone has no [NowStrip]; what it said to a screen reader (a station's new song, as it changes) is said by this,
 * which shows nothing: the mini player has the words for the eye.
 */
@Composable
private fun SongSaid(now: RadioNow) {
    val words = listOf(now.display.title, now.display.artist).filter { it.isNotEmpty() }.joinToString(", ")
    // a node without a size is no node to a screen reader
    Box(
        Modifier.size(1.dp).testTag("radio-now-said").semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = words
        },
    )
}

/** A list the user keeps (favourites, recent, imported): its stations, or what to do while it is empty. */
@Composable
private fun SavedTab(
    tab: RadioTab,
    stations: List<Station>?,
    controller: RadioController,
    rows: StationRows,
    onImport: () -> Unit,
) {
    if (stations == null) return
    Column(Modifier.fillMaxSize()) {
        if (tab == RadioTab.Imported) ImportedBar(controller::closeImported, onImport.takeIf { stations.isNotEmpty() })
        if (stations.isEmpty()) {
            ListState { EmptyList(tab, controller::select, onImport) }
        } else {
            StationList(stations, tab, controller, rows, modifier = Modifier.weight(1f))
        }
    }
}

/**
 * Over the imported stations: the way back to the tabs, what the list is, and [onImport]'s button (null: the empty list
 * has it). 1.6.0: they are no tab of the strip; the kinds of file the button takes are its tooltip.
 */
@Composable
private fun ImportedBar(onBack: () -> Unit, onImport: (() -> Unit)?) {
    Row(
        Modifier
            .padding(start = NagTheme.dimens.pagePadding - 8.dp, end = NagTheme.dimens.pagePadding, top = NagTheme.dimens.gapXs, bottom = NagTheme.dimens.gapXs)
            .widthIn(max = ContentWidth - 8.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NagIconButton(NagIcons.ChevronLeft, stringResource(R.string.nag_nav_back), onBack, modifier = Modifier.testTag("radio-imported-back"))
        Spacer(Modifier.width(4.dp))
        Text(
            stringResource(R.string.nag_radio_tab_imported),
            style = NagTheme.type.bodyStrong,
            color = NagTheme.colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (onImport != null) {
            TooltipArea(stringResource(R.string.nag_radio_import_hint)) {
                NagButton(stringResource(R.string.nag_radio_import), onImport, icon = NagIcons.FolderAdd, modifier = Modifier.testTag("radio-import"))
            }
        }
    }
}

/**
 * 1.6.0: what stands in a list's place, in the middle of what the phone's bars leave free of it: its buttons are never
 * under the mini player. Scrolled where that is too low for it (a small phone, large text).
 */
@Composable
internal fun ListState(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(LocalShellBottomPadding.current),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        content = content,
    )
}

/** A list with nothing in it yet: what it is for, and the one thing to do. */
@Composable
private fun EmptyList(tab: RadioTab, onSelect: (RadioTab) -> Unit, onImport: () -> Unit) {
    val text = when (tab) {
        RadioTab.Favourites -> EmptyText(NagIcons.Star, R.string.nag_radio_fav_empty_title, R.string.nag_radio_fav_empty_desc, R.string.nag_radio_search_stations)
        RadioTab.Recent -> EmptyText(NagIcons.Radio, R.string.nag_radio_recent_empty_title, null, R.string.nag_radio_search_stations)
        else -> EmptyText(NagIcons.FolderAdd, R.string.nag_radio_imported_empty_title, R.string.nag_radio_imported_empty_desc, R.string.nag_radio_import)
    }
    StatePanel(
        tone = StateTone.Neutral,
        icon = text.icon,
        title = stringResource(text.title),
        description = text.description?.let { stringResource(it) },
        primary = StateAction(stringResource(text.action)) { if (tab == RadioTab.Imported) onImport() else onSelect(RadioTab.Discover) },
        modifier = Modifier.testTag("radio-empty-${tab.name.lowercase()}"),
    )
}

private class EmptyText(val icon: ImageVector, val title: Int, val description: Int?, val action: Int)

/** What the lists' rows need of the page around them. */
internal class StationRows(
    val compact: Boolean,
    val now: () -> Long,
    val onCopyAddress: (Station) -> Unit,
    val onRecord: ((Station) -> Unit)?,
    val onTogglePlay: () -> Unit,
)

@Composable
internal fun StationList(
    stations: List<Station>,
    tab: RadioTab,
    controller: RadioController,
    rows: StationRows,
    modifier: Modifier = Modifier,
    list: LazyListState = rememberLazyListState(),
    showVotes: Boolean = false,
    footer: (@Composable () -> Unit)? = null,
) {
    val res = LocalContext.current.resources
    val locale = currentLocale()
    val dimens = NagTheme.dimens
    val moreActions = stringResource(R.string.nag_more_actions)
    // 1.0.3: on a phone a list's first stations arrive in turn (another tab's list arrives anew)
    val appear = rememberListAppear(tab)
    LazyColumn(
        modifier.fillMaxSize().testTag("radio-list"),
        state = list,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = dimens.pagePadding - 8.dp, vertical = dimens.gapXs) + LocalShellBottomPadding.current,
    ) {
        // 1.0.1: one key each, though a list holds a station twice (two imported rows of one address, a directory's
        // page repeating one): a key used twice would end the app
        val keys = lazyKeys(stations.map { it.key })
        itemsIndexed(stations, key = { index, _ -> keys[index] }) { index, station ->
            // 1.6.0: the station on the air is not started again but paused and resumed
            val onAir = controller.now?.takeIf { it.station.key == station.key }
            val actions = StationActions(
                onPlay = { if (onAir != null) rows.onTogglePlay() else controller.play(station) },
                onFavourite = { controller.toggleFavourite(station) },
                onVote = { controller.vote(station) },
                onCopy = { rows.onCopyAddress(station) },
                onRemove = { controller.remove(station) },
                onRecord = rows.onRecord?.let { record -> { record(station) } },
            )
            val menu = { stationMenu(res, station, rows.now(), tab, actions, playing = onAir?.playing == true) }
            Box(Modifier.listAppear(appear, index).widthIn(max = ContentWidth)) {
                StationRow(station, rows.compact, locale, menu, moreActions, actions, onAir?.playing, onAir?.paused == true, showVotes)
            }
        }
        if (footer != null) {
            item(key = "radio-footer") {
                Box(Modifier.widthIn(max = ContentWidth).fillMaxWidth().padding(vertical = dimens.gapM), contentAlignment = Alignment.Center) { footer() }
            }
        }
    }
}

/** S-207: what the Recordings tab needs of the app around it: sharing a file, the folder, the alarm permission. */
class RecordingActions(
    val onShare: (RecordedTrack) -> Unit = {},
    val onChooseFolder: () -> Unit = {},
    val onUseDefaultFolder: () -> Unit = {},
    val onAllowExact: () -> Unit = {},
)

/** What a station's menu and buttons do. */
class StationActions(
    val onPlay: () -> Unit,
    val onFavourite: () -> Unit,
    val onVote: () -> Unit,
    val onCopy: () -> Unit,
    val onRemove: () -> Unit,
    /** S-1107: records the station (null: the screen has no recordings). */
    val onRecord: (() -> Unit)? = null,
)

/**
 * A station's menu: play, favourite, vote (once a day, directory stations only), copy the stream's
 * address, and, in the lists the user keeps, take it out (in favourites that is un-starring). 1.6.0: the station that
 * is [playing] is paused.
 */
fun stationMenu(res: Resources, station: Station, now: Long, tab: RadioTab, actions: StationActions, playing: Boolean = false): List<MenuEntry> = buildList {
    add(MenuEntry.Item(res.getString(if (playing) R.string.nag_pause else R.string.nag_play), actions.onPlay, shortcut = "Enter", icon = if (playing) NagIcons.Pause else NagIcons.Play))
    add(
        MenuEntry.Item(
            res.getString(if (station.favourite) R.string.nag_radio_unfavourite else R.string.nag_radio_favourite),
            actions.onFavourite,
            icon = if (station.favourite) NagIcons.StarFilled else NagIcons.Star,
        ),
    )
    if (station.uuid != null) {
        val may = VoteRule.canVote(station.lastVotedAt, now)
        add(MenuEntry.Item(res.getString(if (may) R.string.nag_radio_vote else R.string.nag_radio_voted_today), actions.onVote, enabled = may))
    }
    actions.onRecord?.let { record -> add(MenuEntry.Item(res.getString(R.string.nag_radio_rec_record), record, shortcut = ShortcutRegistry.chordLabel(ShortcutId.RadioRecord, res), icon = NagIcons.Record)) }
    add(MenuEntry.Separator)
    add(MenuEntry.Item(res.getString(R.string.nag_radio_copy_address), actions.onCopy, icon = NagIcons.Streams))
    val remove = when (tab) {
        RadioTab.Recent -> R.string.nag_radio_remove_recent
        RadioTab.Imported -> R.string.nag_radio_remove_imported
        else -> null
    }
    if (remove != null) add(MenuEntry.Item(res.getString(remove), actions.onRemove, icon = NagIcons.Delete, destructive = true))
}

/**
 * A station: its logo, its name (on two lines when it is long), its country and genre; on a wide window its codec and
 * bitrate, and its votes where the list is ordered by them ([showVotes]). 1.6.0: the one on the air ([playing]: true,
 * or false while it is [paused] or still connects, which says neither; null for the others) lies on the selection's
 * colour, its logo's tile a pause or play sign: the row does what the tile shows.
 */
@Composable
private fun StationRow(
    station: Station,
    compact: Boolean,
    locale: Locale,
    menu: () -> List<MenuEntry>,
    moreActions: String,
    actions: StationActions,
    playing: Boolean?,
    paused: Boolean,
    showVotes: Boolean,
) {
    val onAir = playing != null
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    val numbers = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val play = stringResource(if (playing == true) R.string.nag_pause else R.string.nag_play)
    val favourite = stringResource(if (station.favourite) R.string.nag_radio_unfavourite else R.string.nag_radio_favourite)
    ContextMenuArea(entries = menu, accessibilityLabel = moreActions, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().then(if (onAir) Modifier.background(colors.selection, shape) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = dimens.minTarget.coerceAtLeast(60.dp))
                    .focusRing(state, shape)
                    .background(stateBackground(state), shape)
                    .nagClickable(interaction, actions.onPlay, onClickLabel = play)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("station-${station.key}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onAir) OnAirTile(playing == true) else StationLogo(station, 44.dp)
                Spacer(Modifier.width(12.dp))
                val votes = if (showVotes && station.votes > 0) pluralStringResource(R.plurals.nag_radio_votes, station.votes, numbers.format(station.votes)) else null
                val said = if (onAir) colors.onSelection else colors.textSecondary
                Column(Modifier.weight(1f)) {
                    Text(station.name, style = NagTheme.type.bodyStrong, color = if (onAir) colors.onSelection else colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val state = when {
                        playing == true -> stringResource(R.string.nag_widget_playing)
                        paused -> stringResource(R.string.nag_widget_paused)
                        else -> null
                    }
                    val line = listOfNotNull(state, RadioLabels.line(station, locale).ifEmpty { null }, votes.takeIf { compact }).joinToString(" · ")
                    if (line.isNotEmpty()) Text(line, style = NagTheme.type.labelSmall, color = said, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!compact) {
                    Spacer(Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        val tech = stationTech(station, LocalContext.current.resources)
                        if (tech.isNotEmpty()) Text(tech, style = NagTheme.type.mono, color = said, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (votes != null) Text(votes, style = NagTheme.type.labelSmall, color = said, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            NagIconButton(
                if (station.favourite) NagIcons.StarFilled else NagIcons.Star,
                favourite,
                actions.onFavourite,
                tint = if (station.favourite) colors.accent else if (onAir) colors.onSelection else colors.textSecondary,
                modifier = Modifier.testTag("favourite-${station.key}"),
            )
            // "⋯": a sheet on a phone, the menu on a wider window (Desktop Kit 1.0)
            MoreButton(groups = { menu().toActionGroups() }, title = station.name)
        }
    }
}

/** 1.6.0: in place of the logo of the station on the air: what a tap on its row does. */
@Composable
private fun OnAirTile(playing: Boolean) {
    val colors = NagTheme.colors
    Box(Modifier.size(44.dp).background(colors.accent, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
        Icon(if (playing) NagIcons.Pause else NagIcons.Play, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
    }
}

/** "MP3 · 128 kbps": the codec and the bitrate, whichever the directory knows. */
fun stationTech(station: Station, res: Resources): String = listOfNotNull(
    station.codec,
    station.bitrate.takeIf { it > 0 }?.let { res.getString(R.string.nag_sp_kbps, it) },
).joinToString(" · ")
