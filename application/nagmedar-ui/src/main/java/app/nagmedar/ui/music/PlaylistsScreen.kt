package app.nagmedar.ui.music

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagmedar.audio.cue.CueUri
import app.nagmedar.ui.R
import app.nagmedar.ui.audio.locale
import app.nagmedar.ui.components.ActionMenuButton
import app.nagmedar.ui.components.DenseTable
import app.nagmedar.ui.components.HorizontalRule
import app.nagmedar.ui.components.HorizontalSplitPane
import app.nagmedar.ui.components.ClearSelectionOnBack
import app.nagmedar.ui.components.LocalClickModifiers
import app.nagmedar.ui.components.rememberClickPlays
import app.nagmedar.ui.components.trackClick
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MultiSelection
import app.nagmedar.ui.components.NagButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.SelectionBar
import app.nagmedar.ui.components.SelectionCommands
import app.nagmedar.ui.components.StateAction
import app.nagmedar.ui.components.StatePanel
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.UndoBarState
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.moreActionsLabel
import app.nagmedar.ui.components.rememberMultiSelection
import app.nagmedar.ui.components.rememberReorderState
import app.nagmedar.ui.components.rememberSplitState
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.components.rememberListAppear
import app.nagmedar.ui.input.ShortcutId
import app.nagmedar.ui.input.ShortcutRegistry
import app.nagmedar.ui.library.MediaRepository
import app.nagmedar.ui.playback.PlayFrom
import app.nagmedar.ui.playback.PlaySource
import app.nagmedar.ui.playback.PlayerLinks
import app.nagmedar.ui.screens.PageHeader
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.shell.PLAYLISTS_PANE
import app.nagmedar.ui.shell.ShellPrimaryAction
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.currentWidthClass
import app.nagmedar.ui.shell.plus
import app.nagmedar.ui.shell.DetailTransition
import app.nagmedar.ui.stats.TrackStats
import app.nagmedar.ui.tags.TagEditRequest
import app.nagmedar.ui.stats.TrackStatsIndex
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import kotlinx.coroutines.launch
import org.videolan.tools.Notices

/** The order of the formats in the export menus: UTF-8's M3U first, the old M3U last. */
private val EXPORT_FORMATS = listOf(PlaylistFormat.M3U8, PlaylistFormat.XSPF, PlaylistFormat.PLS, PlaylistFormat.M3U)

/**
 * S-804: the playlists of the medialibrary, a card each (S-1601): the open one's lines in the dense table,
 * dragged by their handles or moved with Alt+↑/↓, taken out with Delete (the undo bar brings them
 * back); a playlist made here, renamed, deleted, read from an M3U, M3U8, PLS or XSPF file or
 * written to one through the system's picker.
 */
@Composable
fun PlaylistsScreen(repository: MediaRepository, undo: UndoBarState?, onBrowseMusic: () -> Unit) {
    val context = LocalContext.current
    val res = context.resources
    val store = remember(context) { MediaLibraryPlaylists(context.applicationContext) }
    DisposableEffect(store) {
        val stop = store.listen()
        onDispose { stop() }
    }
    val scope = rememberCoroutineScope()
    val state = remember(store, scope) { PlaylistsState(store, scope) }
    val changes by store.changes.collectAsState()
    LaunchedEffect(changes) { state.reload() }
    // S-805: the smart lists, and the library, the ratings and the plays they read
    val smartStore = remember(context) { DatabaseSmartLists(context.applicationContext) }
    val smart = remember(smartStore, scope) { SmartListsState(smartStore, scope) }
    LaunchedEffect(smart) { smart.follow() }
    val read = rememberMusicRead(repository)
    val media = read?.media
    val tech by TrackTechIndex.tech.collectAsState()
    val library = remember(read, tech) { media?.map { item -> item.toTrack(item.uri?.toString()?.let { tech[CueUri.file(it)] }) } }
    val byUri = remember(read) { media.orEmpty().associateBy { it.uri?.toString().orEmpty() } }
    val stats by TrackStatsIndex.stats.collectAsState()
    LaunchedEffect(Unit) { TrackStatsIndex.follow(context) }
    // S-808: "Puan ver…" from a line's menu
    var rating by remember { mutableStateOf<List<Track>?>(null) }
    val actions = remember(context, store, byUri) {
        ServiceMusicActions(
            context,
            lookup = { uri -> store.media[uri] ?: byUri[uri] },
            onAskRating = { tracks -> rating = tracks },
            // 1.2.0: the tag editor as a page over the window
            onEditTags = { tracks -> TagEditRequest.openPage(context, tracks) },
        )
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val imported = store.import(uri, state.playlists.orEmpty().map { it.name })
            if (imported == null) {
                Notices.show(context, res.getString(R.string.nag_pl_import_failed), long = true, error = true)
                return@launch
            }
            state.reload(prefer = imported.id)
            val text = listOfNotNull(
                res.getQuantityString(R.plurals.nag_pl_imported, imported.found, imported.found, imported.name),
                if (imported.missing > 0) res.getQuantityString(R.plurals.nag_pl_import_missing, imported.missing, imported.missing) else null,
            ).joinToString("; ")
            // taken back, the new playlist goes
            undo?.show(text, res.getString(R.string.nag_sc_undo), ShortcutRegistry.chordLabel(ShortcutId.Undo, res)) { state.delete(imported.id) { } }
                ?: Notices.show(context, text, long = true)
        }
    }
    // which playlist (or, S-805, which smart list) the file being made is for, kept through the picker
    var exportingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var exportingSmart by rememberSaveable { mutableStateOf(false) }
    val exporters = EXPORT_FORMATS.associateWith { format ->
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(format.mimeType)) { uri ->
            val id = exportingId
            val ofSmart = exportingSmart
            exportingId = null
            exportingSmart = false
            if (uri == null || id == null) return@rememberLauncherForActivityResult
            scope.launch {
                val (name, saved) = if (ofSmart) {
                    // the smart list as it is now
                    val list = smart.lists?.firstOrNull { it.id == id } ?: return@launch
                    val tracks = library?.let { list.select(it, stats, System.currentTimeMillis(), res.locale()) }.orEmpty()
                    list.name to store.exportTracks(tracks, list.name, uri, format)
                } else {
                    val playlist = state.playlists?.firstOrNull { it.id == id } ?: return@launch
                    playlist.name to store.export(playlist.id, playlist.name, uri, format)
                }
                val text = if (saved) res.getString(R.string.nag_pl_exported, name, format.name) else res.getString(R.string.nag_pl_export_failed)
                Notices.show(context, text, long = true)
            }
        }
    }
    PlaylistsBrowser(
        state = state,
        actions = actions,
        undo = undo,
        onImport = { importer.launch(arrayOf("*/*")) },
        onExport = { playlist, format ->
            exportingId = playlist.id
            exportingSmart = false
            exporters.getValue(format).launch("${playlist.name}.${format.extension}")
        },
        onBrowseMusic = onBrowseMusic,
        smart = smart,
        library = library,
        stats = stats,
        onExportSmart = { list, format ->
            exportingId = list.id
            exportingSmart = true
            exporters.getValue(format).launch("${list.name}.${format.extension}")
        },
    )
    rating?.let { tracks -> RatingDialog(tracks, stats, onRate = { stars -> actions.rate(tracks, stars) }, onDismiss = { rating = null }) }
}

/** A name being asked for: a new playlist's, or one renamed (a playlist's or a smart list's). */
private sealed interface Naming {
    data object New : Naming

    data class Rename(val playlist: PlaylistSummary) : Naming

    data class RenameSmart(val list: SmartList) : Naming
}

/** S-805: a smart list being made, or changed. */
private sealed interface SmartEditing {
    data object New : SmartEditing

    data class Edit(val list: SmartList) : SmartEditing
}

/** The width of the overview beside an open list, in a window wide enough for both. */
private val LIST_PANE_WIDTH = 340.dp

/**
 * The playlists below their header; [state] in the app is the medialibrary's, in tests a list's.
 * S-1601: every list is a card of the overview, searched and put in order; in a wide window the
 * overview is a narrow list with the open list beside it, in a narrow one the overview fills the
 * window and a list opens over it (Back returns).
 */
@Composable
fun PlaylistsBrowser(
    state: PlaylistsState,
    actions: MusicActions,
    modifier: Modifier = Modifier,
    undo: UndoBarState? = null,
    onImport: () -> Unit = {},
    onExport: (PlaylistSummary, PlaylistFormat) -> Unit = { _, _ -> },
    onBrowseMusic: () -> Unit = {},
    /** S-805: the smart lists; null where there are none. */
    smart: SmartListsState? = null,
    /** S-805: the music library the smart lists take their tracks from; null while it is read. */
    library: List<Track>? = null,
    stats: Map<String, TrackStats> = emptyMap(),
    /** The smart lists' clock ("in the last 30 days"). */
    now: () -> Long = System::currentTimeMillis,
    onExportSmart: (SmartList, PlaylistFormat) -> Unit = { _, _ -> },
) {
    val res = LocalContext.current.resources
    val locale = res.locale()
    val width = currentWidthClass()
    val twoPane = width >= WidthClass.Expanded
    var naming by remember { mutableStateOf<Naming?>(null) }
    var editing by remember { mutableStateOf<SmartEditing?>(null) }
    var openSmart by rememberSaveable { mutableStateOf<Long?>(null) }
    // a narrow window: whether the open list covers the overview
    var detail by rememberSaveable { mutableStateOf(false) }
    // the open list's name being changed where it stands
    var renaming by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(PlaylistSort.Name) }
    val playlists = state.playlists
    val smartLists = smart?.lists.orEmpty()
    // read again as the library, the ratings and the plays change
    val clock = remember(library, stats) { now() }
    val smartTracks = remember(smartLists, library, stats, clock, locale) {
        smartLists.associate { list -> list.id to library?.let { list.select(it, stats, clock, locale) } }
    }
    // a smart list open, or the first one when no playlist is
    val shownSmart = smartLists.firstOrNull { it.id == openSmart } ?: smartLists.firstOrNull().takeIf { state.open == null }
    val open = state.open
    val openKey = shownSmart?.let { "s:${it.id}" } ?: open?.let { "p:${it.id}" }
    LaunchedEffect(openKey) { renaming = false }
    // 1.6.0: a player's "Çalma listesinden çalınıyor" tapped: that list, by its name; the overview when it is gone
    val asked = PlayerLinks.playlist
    val smartRead = smart == null || smart.lists != null
    LaunchedEffect(asked, playlists == null, smartRead) {
        if (asked == null || playlists == null || !smartRead) return@LaunchedEffect
        PlayerLinks.playlistTaken(asked)
        val playlist = playlists.firstOrNull { it.name == asked }
        val smartList = smartLists.firstOrNull { it.name == asked }
        when {
            playlist != null -> {
                openSmart = null
                state.openList(playlist.id)
                detail = true
            }
            smartList != null -> {
                openSmart = smartList.id
                detail = true
            }
            else -> detail = false
        }
    }
    val cards = remember(playlists, state.glances, smartLists, smartTracks, stats) {
        PlaylistCards.build(playlists.orEmpty(), state.glances, smartLists, smartTracks, stats)
    }
    val shownCards = remember(cards, query, sort, locale) { PlaylistCards.sorted(PlaylistCards.matching(cards, query), sort, locale) }
    val showDetail = !twoPane && detail && (shownSmart != null || open != null)
    // 1.0.3: a phone's list opens in depth over the overview, which stays where it was; Back is its transition's
    val phone = width == WidthClass.Compact
    // 1.0.8 (Desktop Kit 2.8.0, the user's choice): "Yeni liste" is the screen's main action: a floating button on a phone,
    // at the top of the rail and of the sidebar; not over an opened list on a phone
    if (!showDetail) ShellPrimaryAction(stringResource(R.string.nag_pl_new), NagIcons.Plus) { naming = Naming.New }
    BackHandler(enabled = showDetail && !phone) { detail = false }
    val undoLabel = stringResource(R.string.nag_sc_undo)
    val undoKeys = ShortcutRegistry.chordLabel(ShortcutId.Undo, res)
    val deleteSmart = { list: SmartList ->
        openSmart = null
        detail = false
        smart?.delete(list) { restore -> undo?.show(res.getString(R.string.nag_pl_deleted, list.name), undoLabel, undoKeys, restore) }
        Unit
    }
    val delete = { playlist: PlaylistSummary ->
        detail = false
        state.delete(playlist.id) { restore -> undo?.show(res.getString(R.string.nag_pl_deleted, playlist.name), undoLabel, undoKeys, restore) }
    }
    // a copy is made, open, and taken back by the undo bar
    val duplicate = { playlist: PlaylistSummary ->
        val name = PlaylistsState.uniqueName(res.getString(R.string.nag_pl_copy_name, playlist.name), playlists.orEmpty().map { it.name })
        openSmart = null
        state.duplicate(playlist.id, name) { id ->
            if (id != null) {
                detail = true
                undo?.show(res.getString(R.string.nag_pl_duplicated, name), undoLabel, undoKeys) { state.delete(id) { } }
            }
        }
    }
    val duplicateSmart = { list: SmartList ->
        val name = PlaylistsState.uniqueName(res.getString(R.string.nag_pl_copy_name, list.name), smartLists.map { it.name })
        smart?.save(list.copy(id = 0, name = name)) { id ->
            openSmart = id
            detail = true
            undo?.show(res.getString(R.string.nag_pl_duplicated, name), undoLabel, undoKeys) { smart?.delete(list.copy(id = id, name = name)) { } }
        }
        Unit
    }
    // what a list's menu adds for the tracks it holds: after what plays, or at the end of the queue
    val queueEntries = { tracks: List<Track> ->
        listOf(
            MenuEntry.Item(res.getString(R.string.nag_play_next), { actions.playNext(tracks) }, enabled = tracks.isNotEmpty()),
            MenuEntry.Item(res.getString(R.string.nag_add_to_queue), { actions.queue(tracks) }, enabled = tracks.isNotEmpty()),
        )
    }
    val playlistMenuOf = { playlist: PlaylistSummary, rename: () -> Unit, extra: List<MenuEntry> ->
        playlistMenu(res, playlist, rename, { duplicate(playlist) }, onExport, { delete(it) }, extra)
    }
    val smartMenuOf = { list: SmartList, rename: () -> Unit, extra: List<MenuEntry> ->
        smartListMenu(res, list, { editing = SmartEditing.Edit(list) }, rename, { duplicateSmart(list) }, onExportSmart, { deleteSmart(it) }, extra)
    }
    val cardMenu = { card: PlaylistCardData ->
        if (card.smart) {
            smartLists.firstOrNull { it.id == card.id }?.let { list -> smartMenuOf(list, { naming = Naming.RenameSmart(list) }, emptyList()) }.orEmpty()
        } else {
            playlists.orEmpty().firstOrNull { it.id == card.id }?.let { playlist -> playlistMenuOf(playlist, { naming = Naming.Rename(playlist) }, emptyList()) }.orEmpty()
        }
    }
    val openCard = { card: PlaylistCardData ->
        if (card.smart) {
            openSmart = card.id
        } else {
            openSmart = null
            state.openList(card.id)
        }
        detail = true
    }
    val overview: @Composable (OverviewLayout, Modifier) -> Unit = { layout, overviewModifier ->
        PlaylistOverview(
            cards = shownCards,
            total = cards.size,
            layout = layout,
            openKey = if (layout == OverviewLayout.Rows) openKey else null,
            query = query,
            onQuery = { query = it },
            sort = sort,
            onSort = { sort = it },
            onOpen = openCard,
            menu = cardMenu,
            modifier = overviewModifier,
        )
    }
    val openList: @Composable ((() -> Unit)?) -> Unit = { onBack ->
        when {
            shownSmart != null -> SmartPane(
                shownSmart,
                smartTracks[shownSmart.id],
                stats,
                // a list's tracks play from it, as the phone's player names it
                actions.playingFrom(PlaySource(PlayFrom.Playlist, shownSmart.name)),
                onEdit = { editing = SmartEditing.Edit(shownSmart) },
                menu = { smartMenuOf(shownSmart, { renaming = true }, queueEntries(smartTracks[shownSmart.id].orEmpty())) },
                onBack = onBack,
                onRename = { name -> smart?.save(shownSmart.copy(name = name)) },
                renaming = renaming,
                onRenaming = { renaming = it },
            )
            open != null -> PlaylistPane(
                open,
                state,
                actions.playingFrom(PlaySource(PlayFrom.Playlist, open.name)),
                undo,
                menu = { playlistMenuOf(open, { renaming = true }, queueEntries(state.lines.map { it.track })) },
                onBrowseMusic = onBrowseMusic,
                onBack = onBack,
                renaming = renaming,
                onRenaming = { renaming = it },
            )
        }
    }
    // 1.6.0: the empty screen has "İçe aktar…" under its title: the header does not say it again
    val none = playlists?.isEmpty() == true && smartLists.isEmpty()
    val header: @Composable () -> Unit = {
        PageHeader(
            title = stringResource(R.string.nag_nav_playlists),
            // 1.6.0: of all the lists shown under it, the smart ones too ("0 liste" over three of them)
            subtitle = playlists?.let { (it.size + smartLists.size).let { n -> pluralStringResource(R.plurals.nag_pl_count, n, n) } },
        ) {
            if (width == WidthClass.Compact && none && smart == null) {
                // nothing is left for the menu
            } else if (width == WidthClass.Compact) {
                // the rest is in the menu; 1.0.8: "Yeni liste" is the screen's main action (ShellPrimaryAction)
                ActionMenuButton(
                    NagIcons.MoreHorizontal,
                    stringResource(R.string.nag_more_actions),
                    {
                        listOfNotNull(
                            if (none) null else MenuEntry.Item(res.getString(R.string.nag_sc_import), onImport, icon = NagIcons.Folder),
                            if (smart != null) MenuEntry.Item(res.getString(R.string.nag_smart_new), { editing = SmartEditing.New }, icon = NagIcons.SmartList) else null,
                        )
                    },
                    sheetTitle = stringResource(R.string.nag_nav_playlists),
                )
            } else {
                if (!none) NagButton(stringResource(R.string.nag_sc_import), onImport, icon = NagIcons.Folder)
                if (smart != null) {
                    Spacer(Modifier.width(NagTheme.dimens.gapS))
                    NagButton(stringResource(R.string.nag_smart_new), { editing = SmartEditing.New }, icon = NagIcons.SmartList, modifier = Modifier.testTag("smart-new"))
                }
            }
        }
    }
    val empty: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            StatePanel(
                tone = StateTone.Neutral,
                icon = NagIcons.PlaylistAdd,
                title = stringResource(R.string.nag_pl_empty_title),
                primary = StateAction(stringResource(R.string.nag_pl_new)) { naming = Naming.New },
                secondary = StateAction(stringResource(R.string.nag_sc_import), onImport),
            )
        }
    }
    if (phone) {
        DetailTransition(
            detail = openKey.takeIf { showDetail },
            onBack = { detail = false },
            modifier = modifier,
            list = {
                Column(Modifier.fillMaxSize()) {
                    header()
                    when {
                        playlists == null -> Unit
                        none -> empty()
                        else -> overview(OverviewLayout.Grid, Modifier)
                    }
                }
            },
            // 1.6.0: the way back is the title bar's arrow alone (this page is no tab's first), which closes the list first
        ) { openList(null) }
    } else {
        Column(modifier.fillMaxSize()) {
            if (!showDetail) header()
            when {
                playlists == null -> Unit
                none -> empty()
                // 1.0.8 (Desktop Kit 2.8.0's list and detail): the divider between the lists and the open one is dragged and kept
                twoPane -> HorizontalSplitPane(
                    state = rememberSplitState(LIST_PANE_WIDTH, PLAYLISTS_PANE),
                    start = { overview(OverviewLayout.Rows, Modifier.fillMaxSize()) },
                    end = { openList(null) },
                    minStart = 260.dp,
                    minEnd = 360.dp,
                    dividerLabel = stringResource(R.string.nag_list_divider),
                )
                showDetail -> openList { detail = false }
                else -> overview(OverviewLayout.Grid, Modifier)
            }
        }
    }
    when (val asking = editing) {
        null -> Unit
        SmartEditing.New -> SmartListDialog(null, library, stats, clock, onSave = { list -> smart?.save(list) { id -> openSmart = id; detail = true } }, onDismiss = { editing = null })
        is SmartEditing.Edit -> SmartListDialog(asking.list, library, stats, clock, onSave = { list -> smart?.save(list) }, onDismiss = { editing = null })
    }
    when (val asking = naming) {
        null -> Unit
        Naming.New -> PlaylistNameDialog(
            title = stringResource(R.string.nag_pl_new),
            initial = PlaylistsState.uniqueName(stringResource(R.string.nag_pl_new), playlists.orEmpty().map { it.name }),
            confirm = stringResource(R.string.nag_pl_create),
            onConfirm = { name ->
                openSmart = null
                state.create(name) { detail = true }
            },
            onDismiss = { naming = null },
        )
        is Naming.Rename -> PlaylistNameDialog(
            title = stringResource(R.string.nag_pl_rename_title),
            initial = asking.playlist.name,
            confirm = stringResource(R.string.nag_bm_save),
            onConfirm = { name -> state.rename(asking.playlist.id, name) },
            onDismiss = { naming = null },
        )
        is Naming.RenameSmart -> PlaylistNameDialog(
            title = stringResource(R.string.nag_pl_rename_title),
            initial = asking.list.name,
            confirm = stringResource(R.string.nag_bm_save),
            onConfirm = { name -> smart?.save(asking.list.copy(name = name)) },
            onDismiss = { naming = null },
        )
    }
}

/** S-805: a smart list's menu: its card's and its pane's; [extra] (the queue's entries) follow the copy. */
private fun smartListMenu(
    res: Resources,
    list: SmartList,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: (SmartList, PlaylistFormat) -> Unit,
    onDelete: (SmartList) -> Unit,
    extra: List<MenuEntry>,
): List<MenuEntry> = buildList {
    add(MenuEntry.Item(res.getString(R.string.nag_smart_edit), onEdit, icon = NagIcons.SmartList))
    add(MenuEntry.Item(res.getString(R.string.nag_pl_rename), onRename))
    add(MenuEntry.Item(res.getString(R.string.nag_pl_duplicate), onDuplicate))
    if (extra.isNotEmpty()) {
        add(MenuEntry.Separator)
        addAll(extra)
    }
    add(MenuEntry.Separator)
    EXPORT_FORMATS.forEach { format -> add(MenuEntry.Item(res.getString(R.string.nag_pl_export_as, format.name), { onExport(list, format) })) }
    add(MenuEntry.Separator)
    add(MenuEntry.Item(res.getString(R.string.nag_smart_delete), { onDelete(list) }, icon = NagIcons.Delete, destructive = true))
}

/** A playlist's menu: its card's and its pane's; [extra] (the queue's entries) follow the copy. */
private fun playlistMenu(
    res: Resources,
    playlist: PlaylistSummary,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: (PlaylistSummary, PlaylistFormat) -> Unit,
    onDelete: (PlaylistSummary) -> Unit,
    extra: List<MenuEntry>,
): List<MenuEntry> = buildList {
    add(MenuEntry.Item(res.getString(R.string.nag_pl_rename), onRename))
    add(MenuEntry.Item(res.getString(R.string.nag_pl_duplicate), onDuplicate))
    if (extra.isNotEmpty()) {
        add(MenuEntry.Separator)
        addAll(extra)
    }
    add(MenuEntry.Separator)
    EXPORT_FORMATS.forEach { format -> add(MenuEntry.Item(res.getString(R.string.nag_pl_export_as, format.name), { onExport(playlist, format) })) }
    add(MenuEntry.Separator)
    add(MenuEntry.Item(res.getString(R.string.nag_pl_delete), { onDelete(playlist) }, icon = NagIcons.Delete, destructive = true))
}

@Composable
internal fun PlaylistTab(name: String, count: Int?, selected: Boolean, icon: ImageVector? = null, padding: Dp = 12.dp, onClick: () -> Unit) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(topStart = dimens.radiusControl, topEnd = dimens.radiusControl)
    Column(
        Modifier
            .width(IntrinsicSize.Max)
            .heightIn(min = dimens.minTarget.coerceAtLeast(36.dp))
            .focusRing(state, shape)
            .background(stateBackground(state), shape)
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
            .nagClickable(interaction, onClick, role = Role.Tab),
        verticalArrangement = Arrangement.Bottom,
    ) {
        Row(Modifier.padding(horizontal = padding, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (selected) colors.accent else colors.textTertiary, modifier = Modifier.size(NagTheme.dimens.icon))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                name,
                style = if (selected) NagTheme.type.bodyStrong else NagTheme.type.body,
                color = if (selected) colors.text else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (count != null) {
                Spacer(Modifier.width(6.dp))
                Text("$count", style = NagTheme.type.labelSmall, color = colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(if (selected) colors.accent else Color.Transparent))
    }
}

/** The open playlist: its head (cover, name, play and shuffle, its menu), the selection's commands, its lines. */
@Composable
private fun PlaylistPane(
    open: PlaylistSummary,
    state: PlaylistsState,
    actions: MusicActions,
    undo: UndoBarState?,
    menu: () -> List<MenuEntry>,
    onBrowseMusic: () -> Unit,
    onBack: (() -> Unit)?,
    renaming: Boolean,
    onRenaming: (Boolean) -> Unit,
) {
    val res = LocalContext.current.resources
    val dimens = NagTheme.dimens
    val compact = currentWidthClass() == WidthClass.Compact
    val pointer = NagTheme.inputMode == InputMode.Pointer
    val lines = state.lines
    val tracks = remember(lines) { lines.map { it.track } }
    val keys = remember(lines) { lines.map { it.key } }
    val selection = rememberMultiSelection()
    LaunchedEffect(open.id) { selection.clear() }
    LaunchedEffect(keys) { selection.retain(keys) }
    SelectionCommands(selection, keys)
    // 1.0.3 (Desktop Kit 2.2): Back clears a selection being made: any by touch or in "Seç", several with a mouse
    ClearSelectionOnBack(selection, touchLayout = !pointer)
    val undoLabel = stringResource(R.string.nag_sc_undo)
    val remove = { taken: Set<Any> ->
        val playlist = state.openId
        val gone = state.remove(taken)
        if (playlist != null && gone.isNotEmpty()) {
            selection.clear()
            undo?.show(
                res.getQuantityString(R.plurals.nag_pl_removed, gone.size, gone.size, open.name),
                undoLabel,
                ShortcutRegistry.chordLabel(ShortcutId.Undo, res),
            ) { state.restore(gone, playlist) }
        }
    }
    Column(Modifier.fillMaxSize()) {
        val covers = remember(tracks) { PlaylistCards.coversOf(tracks) }
        ListDetailHeader(
            name = open.name,
            onRename = { name -> state.rename(open.id, name) },
            editing = renaming,
            onEditing = onRenaming,
            covers = covers,
            seed = "p:${open.id}",
            smart = false,
            lines = listOf(playlistMeta(tracks.size, tracks.sumOf { it.durationMs.coerceAtLeast(0) })),
            onBack = onBack,
            actions = {
                NagButton(stringResource(R.string.nag_play), { actions.play(tracks, 0) }, icon = NagIcons.Play, primary = true, enabled = tracks.isNotEmpty())
                NagButton(stringResource(R.string.nag_shuffle), { actions.play(tracks.shuffled(), 0) }, icon = NagIcons.Shuffle.takeIf { !compact || !largeText() }, enabled = tracks.size > 1)
                ActionMenuButton(NagIcons.MoreHorizontal, moreActionsLabel(open.name), menu, sheetTitle = open.name)
            },
        )
        if (selection.count > 1 || selection.selecting) {
            val chosen = lines.filter { it.key in selection }
            SelectionBar(
                text = pluralStringResource(R.plurals.nag_selected_tracks, chosen.size, chosen.size),
                onClear = selection::clear,
                clearLabel = stringResource(R.string.nag_selection_clear),
                modifier = Modifier.padding(horizontal = dimens.pagePadding, vertical = dimens.gapXs),
            ) {
                NagButton(stringResource(R.string.nag_selection_play), { actions.play(chosen.map { it.track }, 0) }, primary = true)
                if (!compact) NagButton(stringResource(R.string.nag_play_next), { actions.playNext(chosen.map { it.track }) })
                actions.share?.let { share -> NagButton(stringResource(R.string.nag_media_share), { share(chosen.map { it.track }) }) }
                NagButton(stringResource(R.string.nag_pl_remove), { remove(chosen.map { it.key }.toSet()) })
            }
        }
        HorizontalRule()
        if (lines.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                StatePanel(
                    tone = StateTone.Neutral,
                    icon = NagIcons.Music,
                    title = stringResource(R.string.nag_pl_list_empty_title),
                    description = stringResource(R.string.nag_pl_list_empty_desc),
                    primary = StateAction(stringResource(R.string.nag_pl_browse_music), onBrowseMusic),
                )
            }
        } else {
            // 1.6.0: the columns there is room for beside the names, a line's handle and a phone's "⋯" (Müzik's O14)
            FittedColumns(if (compact) PHONE_COLUMNS else WIDE_COLUMNS, rowRoom = dimens.minTarget.coerceAtLeast(28.dp) * if (compact) 2 else 1) { shown ->
                PlaylistTable(state, actions, selection, compact, pointer, remove, shown)
            }
        }
    }
}

/** What an open playlist's lines show. */
private val PHONE_COLUMNS = listOf(MusicColumn.Title, MusicColumn.Artist, MusicColumn.Duration)
private val WIDE_COLUMNS = listOf(MusicColumn.Title, MusicColumn.Artist, MusicColumn.Album, MusicColumn.Format, MusicColumn.Duration)

/** The open playlist's lines: by its handle a line is dragged, by keys and its menu moved and taken out. */
@Composable
private fun PlaylistTable(
    state: PlaylistsState,
    actions: MusicActions,
    selection: MultiSelection,
    compact: Boolean,
    pointer: Boolean,
    remove: (Set<Any>) -> Unit,
    shown: List<MusicColumn>,
) {
    val res = LocalContext.current.resources
    val modifiers = LocalClickModifiers.current
    val plays = rememberClickPlays()
    val lines = state.lines
    val tracks = remember(lines) { lines.map { it.track } }
    val keys = remember(lines) { lines.map { it.key } }
    // 1.0.3: on a phone an opened list's first lines arrive in turn
    val appear = rememberListAppear(state.openId)
    // 1.6.0 (Y13): on a phone, or with large text, the artist under the name
    val musicColumns = rememberMusicColumns(shown, twoLines = twoLineRows(), lengthUnder = MusicColumn.Duration !in shown)
    val columns = remember(musicColumns) { musicColumns.map { column -> column.over<PlaylistLine>(sortable = false) { line -> line.track } } }
    val list = rememberLazyListState()
    val reorder = rememberReorderState(list) { from, to -> state.move(from, to) }
    val up = stringResource(R.string.nag_queue_move_up)
    val down = stringResource(R.string.nag_queue_move_down)
    val takeOut = stringResource(R.string.nag_pl_remove)
    // a line's index, for its keys and menu
    val indices = remember(lines) { lines.withIndex().associate { it.value.key to it.index } }
    // Delete takes the selection out when the line is in it, else the line
    fun taken(line: PlaylistLine): Set<Any> = if (line.key in selection && selection.count > 1) selection.keys else setOf(line.key)
    DenseTable(
        columns = columns,
        rows = lines,
        key = { it.key },
        state = list,
        rowAppear = appear,
        reorder = reorder,
        handleLabel = { line -> res.getString(R.string.nag_queue_handle, line.track.title) },
        selectedKeys = selection.keys,
        selection = selection,
        // 1.0.8 (Desktop Kit 2.8.0): Shift+↑ and Shift+↓ grow the selection, as in the library's table
        onExtendSelection = if (compact) null else ({ line, delta -> selection.extend(line.key, keys, delta) }),
        // 1.1.5: a click plays as a tap does (Ctrl and Shift select; 1.0.3-1.1.4: a mouse's click selected); Enter plays
        // the focused row, a double click's next click starts nothing
        onRowClick = { line, index ->
            selection.trackClick(line.key, keys, modifiers, touchLayout = !pointer, plays) { actions.play(tracks, index) }
        },
        onRowDoubleClick = if (pointer && !selection.selecting) ({ line, index -> if (plays.fresh(line.key)) actions.play(tracks, index) }) else null,
        rowMenu = { line, index ->
            actions.menu(line.track, play = { actions.play(tracks, index) }, select = if (pointer) null else ({ selection.startSelecting(line.key) })) +
                listOf(
                    MenuEntry.Separator,
                    MenuEntry.Item(up, { state.move(index, index - 1) }, shortcut = "Alt+↑", enabled = index > 0),
                    MenuEntry.Item(down, { state.move(index, index + 1) }, shortcut = "Alt+↓", enabled = index < lines.lastIndex),
                    MenuEntry.Item(takeOut, { remove(taken(line)) }, shortcut = "Del", icon = NagIcons.Delete, destructive = true),
                )
        },
        rowMenuLabel = stringResource(R.string.nag_more_actions),
        rowMenuAsSheet = true,
        rowModifier = { line ->
            val index = indices[line.key] ?: 0
            Modifier
                .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when {
                        event.key == Key.Delete || event.key == Key.Backspace -> remove(taken(line))
                        event.isAltPressed && !event.isCtrlPressed && event.key == Key.DirectionUp -> state.move(index, index - 1)
                        event.isAltPressed && !event.isCtrlPressed && event.key == Key.DirectionDown -> state.move(index, index + 1)
                        else -> return@onKeyEvent false
                    }
                    true
                }
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(up) { state.move(index, index - 1); true },
                        CustomAccessibilityAction(down) { state.move(index, index + 1); true },
                        CustomAccessibilityAction(takeOut) { remove(setOf(line.key)); true },
                    )
                }
                // 1.0.8 (Desktop Kit 2.8.0): a mouse drags a selected line at once; from another line it draws a selection frame
                .then(actions.rowModifier(line.track, atOnce = { line.key in selection }) { listOf(line.track) })
        },
        // the last rows rest clear of the phone's bars (Desktop Kit 1.0)
        contentPadding = PaddingValues(bottom = 8.dp) + LocalShellBottomPadding.current,
        // a phone's lines end with "⋯": the same menu as the long press, as a sheet
        rowMoreButton = currentWidthClass() == WidthClass.Compact,
        rowMoreTitle = { it.track.title },
    )
}
