package app.nagmedar.ui.music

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.R
import app.nagmedar.ui.components.ClearSelectionOnBack
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MenuPopup
import app.nagmedar.ui.components.MultiSelection
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.SelectionCommands
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.rememberClickPlays
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.library.formatDuration
import app.nagmedar.ui.shell.DetailTransition
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.currentWidthClass
import app.nagmedar.ui.shell.plus
import app.nagmedar.ui.stats.TrackStats
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.SemiBoldPlus
import app.nagmedar.ui.theme.rememberNagHaptics

// 1.6.0: an artist's page (the owner, 27 Dec: "sanatçıya tıkladığımda tek bir liste var, ben sanatçıların albümlerini de
// görmeliyim"; the design's Main, PhoneArtist and PhoneArtistScrolled): Oynat and Karıştır under the name, "Albümler" as
// covers, "Yer aldığı albümler" when there are any, "Parçalar" in one of three orders. An album opens over the page, Back
// returns to it. On a phone one list from the window's top; on a wide window the header stays and the rest scrolls, the
// tracks a table.

/** What the artist's pane shows: the [page], and the [album] open over it with its state, its tracks as shown; null for none. */
@Immutable
internal class ArtistArgs(val page: ArtistPage, val album: MusicGroup?, val albumState: MusicBrowserState?, val albumTracks: List<Track>)

/** The album's page keeps what it showed while it closes. */
private class AlbumHold(var state: MusicBrowserState?, var tracks: List<Track>)

/**
 * 1.6.0: the page of an artist ([args], its tracks [tracks] in the page's order) and, over it, the album open from it
 * ([albumPane]: its page, as the Albums view's): the page stays under the album where it was, and Back (the gesture, the
 * button, the way back) returns to it before it leaves the artist.
 */
@Composable
internal fun ArtistPane(
    args: ArtistArgs,
    tracks: List<Track>,
    state: MusicBrowserState,
    actions: MusicActions,
    showBack: Boolean,
    menu: () -> List<MenuEntry>,
    stats: Map<String, TrackStats>,
    selection: MultiSelection,
    chipsRoom: Dp,
    playing: String?,
    albumPane: @Composable (album: MusicGroup, state: MusicBrowserState, tracks: List<Track>) -> Unit,
) {
    val hold = remember { AlbumHold(null, emptyList()) }
    if (args.album != null) {
        hold.state = args.albumState
        hold.tracks = args.albumTracks
    }
    DetailTransition(
        detail = args.album,
        onBack = { state.back() },
        detailKey = { it.key },
        list = {
            val page = ArtistPageArgs(args.page, tracks, state, actions, stats, selection, playing, active = args.album == null)
            ArtistPageView(page, showBack, menu, chipsRoom)
        },
    ) { album -> hold.state?.let { albumPane(album, it, hold.tracks) } }
}

/** What the page's parts share. */
private class ArtistPageArgs(
    val page: ArtistPage,
    /** The tracks in the page's order. */
    val tracks: List<Track>,
    val state: MusicBrowserState,
    val actions: MusicActions,
    val stats: Map<String, TrackStats>,
    val selection: MultiSelection,
    val playing: String?,
    /** Nothing lies over the page: the keys and the tab's taps are its own. */
    val active: Boolean,
) {
    val artist: MusicGroup get() = page.artist

    /** The page's albums under "Albümler" and those under "Yer aldığı albümler", as shown now. */
    val albums: List<MusicGroup> = page.ownAlbums(state.oldestFirst)

    /** Whether the tracks are under their albums' headings: in that order, and no column of the table over it. */
    val grouped: Boolean get() = state.sort == null && state.artistOrder == ArtistOrder.Album

    /** The keys of the pages one is on, for the tracks' menus. */
    val here: Set<String> = setOf(page.artist.key)

    fun open(album: MusicGroup) = state.openAlbum(artist.key, album.key)

    fun play(album: MusicGroup) = actions.playingFrom(groupSource(MusicView.Albums, album)).play(album.tracks, 0)

    /** An album's menu; its artist in it only for another's. */
    fun menu(res: Resources, album: MusicGroup, own: Boolean): List<MenuEntry> =
        groupMenu(res, album, actions.playingFrom(groupSource(MusicView.Albums, album)), MusicView.Albums, artist = !own)

    /** By the uri of the first track of each album's, that album's heading. */
    fun headings(): Map<String, ArtistSection> = if (!grouped) emptyMap() else page.sections(state.oldestFirst).associateBy { it.tracks.first().uri }
}

@Composable
private fun ArtistPageView(args: ArtistPageArgs, showBack: Boolean, menu: () -> List<MenuEntry>, chipsRoom: Dp) {
    val selection = args.selection
    val keys = remember(args.tracks) { args.tracks.map { it.uri } }
    if (args.active) {
        LaunchedEffect(keys) { selection.retain(keys) }
        SelectionCommands(selection, keys)
        ClearSelectionOnBack(selection, touchLayout = NagTheme.inputMode != InputMode.Pointer)
    }
    // the same list's state in every width: a window crossing one keeps the track it was at (the rows have one key)
    val listState = rememberLazyListState()
    val reduced = NagTheme.motion.reduced
    OnAgain(args.state.tops, enabled = args.active) { if (reduced) listState.scrollToItem(0) else listState.animateScrollToItem(0) }
    // "Tümünü göster" of each part, open as long as the artist is
    var allAlbums by rememberSaveable(args.artist.key) { mutableStateOf(false) }
    var allOthers by rememberSaveable(args.artist.key) { mutableStateOf(false) }
    if (currentWidthClass() == WidthClass.Compact) {
        PhoneArtistList(args, keys, listState, chipsRoom, allAlbums, { allAlbums = true }, allOthers) { allOthers = true }
    } else {
        WideArtistPage(args, showBack, menu, listState, allAlbums, { allAlbums = true }, allOthers) { allOthers = true }
    }
}

// ------------------------------------------------------------------- a phone's

@Composable
private fun PhoneArtistList(
    args: ArtistPageArgs,
    keys: List<Any>,
    listState: LazyListState,
    chipsRoom: Dp,
    allAlbums: Boolean,
    onAllAlbums: () -> Unit,
    allOthers: Boolean,
    onAllOthers: () -> Unit,
) {
    val page = args.page
    val albums = args.albums
    val plays = rememberClickPlays()
    val rows = remember(albums, allAlbums) { firstOf(albums, perRow = 2, rows = 3, all = allAlbums).chunked(2) }
    val others = remember(page.appearsOn, allOthers) { firstOf(page.appearsOn, perRow = 1, rows = 4, all = allOthers) }
    val headings = remember(page, args.grouped, args.state.oldestFirst) { args.headings() }
    val margin = Modifier.padding(horizontal = 16.dp)
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().testTag("music-artist"),
            state = listState,
            contentPadding = PaddingValues(bottom = 16.dp) + LocalShellBottomPadding.current,
        ) {
            item(key = LEADING_ITEM, contentType = LEADING_ITEM) { PhoneGroupPageHeader(args.artist, MusicView.Artists, args.tracks, args.actions, chipsRoom) }
            if (albums.isNotEmpty()) {
                item(key = ALBUMS_HEADING, contentType = HEADING) { AlbumsHeading(args, margin) }
                items(rows, key = { ROW_KEY + it.first().key }, contentType = { ROW_KEY }) { row ->
                    Row(margin.padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { album -> ArtistAlbumCard(args, album, wide = false, Modifier.weight(1f)) }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                showAll(ALBUMS_ALL, albums.size, rows.sumOf { it.size }, margin, onAllAlbums)
            }
            if (page.appearsOn.isNotEmpty()) {
                item(key = OTHERS_HEADING, contentType = HEADING) { PartHeading(stringResource(R.string.nag_music_appears_on), margin) }
                items(others, key = { OTHER_KEY + it.key }, contentType = { OTHER_KEY }) { album -> OtherAlbumRow(args, album, Modifier.padding(horizontal = 8.dp)) }
                showAll(OTHERS_ALL, page.appearsOn.size, others.size, margin, onAllOthers)
            }
            item(key = TRACKS_HEADING, contentType = HEADING) { TracksHeading(args, margin) }
            itemsIndexed(args.tracks, key = { _, track -> track.uri }, contentType = { _, _ -> TRACK }) { index, track ->
                val album = track.album?.takeIf { it.isNotBlank() }
                headings[track.uri]?.let { section -> SectionHeading(args, section, Modifier.padding(horizontal = 8.dp)) }
                PhoneTrackItem(
                    track, index, args.tracks, keys, args.actions, args.selection, plays, args.playing,
                    modifier = Modifier.padding(horizontal = 8.dp),
                    // under its album its number there; else its cover, its album and its length
                    number = if (args.grouped) numberOf(track) else null,
                    line = if (args.grouped) otherArtist(track, args.artist) else listOfNotNull(played(args, track), album, formatDuration(track.durationMs)).joinToString(" · "),
                    here = args.here,
                    longTitle = true,
                )
            }
        }
        PhoneSelectionBar(args.tracks, args.selection, args.actions, chipsRoom)
    }
}

/** How often [track] was played ("34 çalınma"), first in its line where the tracks are in order by it; null in another order, or for none. */
@Composable
private fun played(args: ArtistPageArgs, track: Track): String? {
    if ((args.state.sort?.column ?: if (args.state.artistOrder == ArtistOrder.Plays) MusicColumn.Plays else null) != MusicColumn.Plays) return null
    val plays = args.stats[track.statsKey]?.plays?.takeIf { it > 0 } ?: return null
    return pluralStringResource(R.plurals.nag_music_plays, plays, plays)
}

/** The artist of [track] where the page's own is not the one. */
private fun otherArtist(track: Track, artist: MusicGroup): String? =
    track.artist?.takeIf { it.isNotBlank() && MusicLibrary.artistKey(it) != artist.key }

/** The row under the first of a long part's: "Tümünü göster (12)"; none when [shown] is all of [total]. */
private fun LazyListScope.showAll(key: String, total: Int, shown: Int, modifier: Modifier, onClick: () -> Unit) {
    if (shown < total) item(key = key, contentType = key) { ShowAllButton(total, modifier, onClick) }
}

/**
 * The first [rows] rows of [items], [perRow] in each, so that a long discography leaves the tracks within reach; all of
 * them when [all], or when "Tümünü göster" would only stand for a row more.
 */
internal fun <T> firstOf(items: List<T>, perRow: Int, rows: Int, all: Boolean): List<T> =
    if (all || items.size <= perRow * (rows + 1)) items else items.take(perRow * rows)

// ------------------------------------------------------------------- a wide window's

@Composable
private fun WideArtistPage(
    args: ArtistPageArgs,
    showBack: Boolean,
    menu: () -> List<MenuEntry>,
    listState: LazyListState,
    allAlbums: Boolean,
    onAllAlbums: () -> Unit,
    allOthers: Boolean,
    onAllOthers: () -> Unit,
) {
    val state = args.state
    val tracks = args.tracks
    val page = args.page
    val ready = tracks.isNotEmpty()
    val headings = remember(page, args.grouped, state.oldestFirst) { args.headings() }
    Column(Modifier.fillMaxSize().padding(start = if (showBack) WIDE_MARGIN - 8.dp else 16.dp, end = WIDE_MARGIN)) {
        WideGroupHeader(
            args.artist, MusicView.Artists, args.stats, args.playing,
            onPlay = if (ready) ({ args.actions.play(tracks, 0) }) else null,
            onShuffle = if (ready) ({ args.actions.play(tracks.shuffled(), 0) }) else null,
            menu = menu,
            onBack = if (showBack) ({ state.back() }) else null,
        )
        if (args.selection.count > 1 || args.selection.selecting) {
            TrackSelectionBar(tracks, args.selection, args.actions, Modifier.padding(vertical = NagTheme.dimens.gapXs))
        }
        TrackTable(
            // in another order the album stands in each row, unless other columns were chosen
            tracks, state, args.actions, args.stats, args.selection, listState, args.playing, state.tableColumns,
            sort = state.sort ?: when (state.artistOrder) {
                ArtistOrder.Album -> null
                ArtistOrder.Plays -> MusicSort(MusicColumn.Plays, false)
                ArtistOrder.Name -> MusicSort(MusicColumn.Title, true)
            },
            here = args.here,
            modifier = Modifier.testTag("music-artist"),
            leading = {
                Column(Modifier.fillMaxWidth().padding(start = 8.dp)) {
                    if (args.albums.isNotEmpty()) {
                        AlbumsHeading(args, Modifier)
                        WideAlbumGrid(args, allAlbums, onAllAlbums)
                    }
                    if (page.appearsOn.isNotEmpty()) {
                        PartHeading(stringResource(R.string.nag_music_appears_on), Modifier)
                        WideOthers(args, allOthers, onAllOthers)
                    }
                    // beside the artists the toolbar has them
                    TracksHeading(args, Modifier) { if (showBack) ColumnsIconButton(state) }
                }
            },
            rowHeading = if (headings.isEmpty()) null else ({ track, _ -> headings[track.uri]?.let { section -> { SectionHeading(args, section, Modifier) } } }),
        )
    }
}

/** The artist's albums as covers, as many across as the Albums view's. */
@Composable
private fun WideAlbumGrid(args: ArtistPageArgs, all: Boolean, onAll: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val across = ((maxWidth + COVER_GAP) / (COVER_LEAST + COVER_GAP)).toInt().coerceAtLeast(2)
        val shown = firstOf(args.albums, across, rows = 2, all = all)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            shown.chunked(across).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(COVER_GAP)) {
                    row.forEach { album -> ArtistAlbumCard(args, album, wide = true, Modifier.weight(1f)) }
                    repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (shown.size < args.albums.size) ShowAllButton(args.albums.size, Modifier, onAll)
        }
    }
}

/** The others' albums, two across where there is room. */
@Composable
private fun WideOthers(args: ArtistPageArgs, all: Boolean, onAll: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val across = if (maxWidth >= 560.dp) 2 else 1
        val shown = firstOf(args.page.appearsOn, across, rows = 3, all = all)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shown.chunked(across).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { album -> OtherAlbumRow(args, album, Modifier.weight(1f), card = true) }
                    if (row.size < across) Spacer(Modifier.weight(1f))
                }
            }
            if (shown.size < args.page.appearsOn.size) ShowAllButton(args.page.appearsOn.size, Modifier, onAll)
        }
    }
}

/** The covers' least width across a wide page, and between them (the Albums view's). */
private val COVER_LEAST = 128.dp
private val COVER_GAP = 16.dp

// ------------------------------------------------------------------- the parts

/** A part's name over it, [trailing] at its end. */
@Composable
private fun PartHeading(text: String, modifier: Modifier, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text, style = designText(17f, 23f, SemiBoldPlus), color = NagTheme.colors.text, modifier = Modifier.weight(1f).semantics { heading() })
        trailing()
    }
}

/** "Albümler" and which way they are in order, a tap the other way; no way to turn where there is one album. */
@Composable
private fun AlbumsHeading(args: ArtistPageArgs, modifier: Modifier) {
    val state = args.state
    val haptics = rememberNagHaptics()
    PartHeading(stringResource(R.string.nag_music_view_albums), modifier) {
        if (args.albums.count { it.year != null } > 1) {
            QuietButton(stringResource(if (state.oldestFirst) R.string.nag_sort_dir_old else R.string.nag_sort_dir_new), "artist-albums-order", icon = NagIcons.Sort) {
                haptics.tick()
                state.oldestFirst = !state.oldestFirst
            }
        }
    }
}

/** "Parçalar" and their order: "Albüme göre", "En çok çalınan", "Ada göre"; a table's column where one sorts them. */
@Composable
private fun TracksHeading(args: ArtistPageArgs, modifier: Modifier, tools: @Composable () -> Unit = {}) {
    PartHeading(stringResource(R.string.nag_music_view_tracks), modifier.padding(top = 4.dp)) {
        tools()
        OrderButton(args.state)
    }
}

@Composable
private fun OrderButton(state: MusicBrowserState) {
    val colors = NagTheme.colors
    var open by remember { mutableStateOf(false) }
    var anchor by remember { mutableIntStateOf(0) }
    val interaction = remember { MutableInteractionSource() }
    val st = interaction.collectState()
    val shape = RoundedCornerShape(18.dp)
    val sort = state.sort
    val order = when (sort) {
        null -> state.artistOrder
        MusicSort(MusicColumn.Plays, false) -> ArtistOrder.Plays
        MusicSort(MusicColumn.Title, true) -> ArtistOrder.Name
        else -> null
    }
    val label = stringResource(order?.label ?: sort!!.column.label)
    val said = stringResource(R.string.nag_sort_by, label)
    val names = ArtistOrder.entries.associateWith { stringResource(it.label) }
    Box(Modifier.onSizeChanged { anchor = it.height }) {
        // the pill the design has, in a finger's target
        Box(
            Modifier
                .heightIn(min = NagTheme.dimens.minTarget)
                .nagClickable(interaction, { open = true }, onClickLabel = said)
                .semantics { contentDescription = said }
                .testTag("artist-order"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier
                    .height(36.dp)
                    .focusRing(st, shape)
                    .clip(shape)
                    .background(stateBackground(st, open))
                    .border(1.dp, colors.borderStrong, shape)
                    .padding(start = 14.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val tint = if (open) colors.onSelection else colors.text
                Text(label, style = designText(14f, 20f, FontWeight.SemiBold), color = tint, maxLines = 1)
                Icon(NagIcons.ChevronDown, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
        }
        MenuPopup(
            visible = open,
            onDismiss = { open = false },
            entries = if (open) names.map { (o, name) -> MenuEntry.Item(name, { state.changeArtistOrder(o) }, checked = o == order) } else emptyList(),
            offset = IntOffset(0, anchor),
        )
    }
}

/** A button of words alone, [icon] before them. */
@Composable
private fun QuietButton(text: String, tag: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    val colors = NagTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .heightIn(min = NagTheme.dimens.minTarget.coerceAtLeast(36.dp))
            .focusRing(state, shape)
            .clip(shape)
            .background(stateBackground(state))
            .nagClickable(interaction, onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        Text(text, style = designText(14f, 20f, FontWeight.Medium), color = colors.textSecondary, maxLines = 1)
    }
}

@Composable
private fun ShowAllButton(total: Int, modifier: Modifier, onClick: () -> Unit) =
    QuietButton(stringResource(R.string.nag_music_albums_all, total), "artist-show-all", modifier, onClick = onClick)

/** One of the artist's albums: its cover, its name, "2019 · 11 parça" (the artist's name stands over the page). */
@Composable
private fun ArtistAlbumCard(args: ArtistPageArgs, album: MusicGroup, wide: Boolean, modifier: Modifier) {
    val res = LocalContext.current.resources
    val tracks = pluralStringResource(R.plurals.nag_tracks_count, album.tracks.size, album.tracks.size)
    ContextMenuArea(entries = { args.menu(res, album, own = true) }, modifier = modifier, accessibilityLabel = stringResource(R.string.nag_more_actions)) {
        GroupCard(
            album, groupTitle(album, MusicView.Albums), listOfNotNull(album.year?.toString(), tracks).joinToString(" · "), args.stats, args.playing,
            wide = wide,
            onPlay = if (wide) ({ args.play(album) }) else null,
            trace = false,
        ) { args.open(album) }
    }
}

/** Another artist's album the artist is on: its cover, its name, "Kuzey Ekibi · 2021"; on a wide window a [card]. */
@Composable
private fun OtherAlbumRow(args: ArtistPageArgs, album: MusicGroup, modifier: Modifier, card: Boolean = false) {
    val colors = NagTheme.colors
    val res = LocalContext.current.resources
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(12.dp)
    val title = groupTitle(album, MusicView.Albums)
    ContextMenuArea(
        entries = { args.menu(res, album, own = false) }, modifier = modifier,
        accessibilityLabel = stringResource(R.string.nag_more_actions), asSheet = !card, sheetTitle = title,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .focusRing(state, shape)
                .clip(shape)
                .then(if (card) Modifier.background(colors.surface) else Modifier)
                .background(stateBackground(state))
                .nagClickable(interaction, { args.open(album) }, onClickLabel = stringResource(R.string.nag_music_open_album))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GroupCover(album, Modifier.size(48.dp), read = 72.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = designText(15f, 20f, FontWeight.SemiBold), color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val line = listOfNotNull(album.artist, album.year?.toString()).joinToString(" · ")
                ArtistFirstLine(line, album.artist, designText(13f, 17f), colors.textSecondary)
            }
        }
    }
}

/** An album over its tracks: its small cover, its name, its year; a tap opens it. The tracks without one: "Bilinmeyen albüm". */
@Composable
private fun SectionHeading(args: ArtistPageArgs, section: ArtistSection, modifier: Modifier) {
    val colors = NagTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(10.dp)
    val album = section.album
    Row(
        modifier
            .padding(top = 4.dp)
            .heightIn(min = NagTheme.dimens.minTarget.coerceAtLeast(40.dp))
            .focusRing(state, shape)
            .clip(shape)
            .background(stateBackground(state))
            .then(if (album == null) Modifier else Modifier.nagClickable(interaction, { args.open(album) }, onClickLabel = stringResource(R.string.nag_music_open_album)))
            .semantics(mergeDescendants = true) { heading() }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (album != null) GroupCover(album, Modifier.size(28.dp), corner = 4.dp, read = 48.dp)
        Text(
            album?.title ?: stringResource(R.string.nag_music_unknown_album),
            style = designText(15f, 20f, FontWeight.SemiBold),
            color = if (album == null) colors.textSecondary else colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        album?.year?.let { Text(it.toString(), style = designText(13f, 18f), color = colors.textTertiary, maxLines = 1) }
    }
}

// the list's keys that are no track's (no uri holds a NUL)
private const val HEADING = "\u0000heading"
private const val ALBUMS_HEADING = "\u0000albums"
private const val ALBUMS_ALL = "\u0000albums-all"
private const val OTHERS_HEADING = "\u0000others"
private const val OTHERS_ALL = "\u0000others-all"
private const val TRACKS_HEADING = "\u0000tracks"
private const val ROW_KEY = "\u0000row-"
private const val OTHER_KEY = "\u0000other-"
private const val TRACK = "track"
