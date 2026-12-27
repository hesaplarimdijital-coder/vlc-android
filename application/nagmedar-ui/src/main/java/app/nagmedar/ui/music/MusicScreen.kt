package app.nagmedar.ui.music

import app.nagmedar.ui.library.ScanStrip
import app.nagmedar.ui.shell.LocalWindowRootInsets
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.CompositionLocalProvider
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagmedar.audio.cue.CueUri
import app.nagmedar.ui.R
import app.nagmedar.ui.audio.kiloHertz
import app.nagmedar.ui.audio.locale
import app.nagmedar.ui.components.ClearSelectionOnBack
import app.nagmedar.ui.components.CollapsingTop
import app.nagmedar.ui.components.DenseTable
import app.nagmedar.ui.components.HorizontalRule
import app.nagmedar.ui.components.HorizontalSplitPane
import app.nagmedar.ui.components.InspectorCommands
import app.nagmedar.ui.components.InspectorState
import app.nagmedar.ui.components.InspectorToggleButton
import app.nagmedar.ui.components.LocalClickModifiers
import app.nagmedar.ui.components.ListAppear
import app.nagmedar.ui.components.rememberClickPlays
import app.nagmedar.ui.components.trackClick
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MoreButton
import app.nagmedar.ui.components.MultiSelection
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.NoResultsState
import app.nagmedar.ui.components.SelectionCommands
import app.nagmedar.ui.components.StateAction
import app.nagmedar.ui.components.StatePanel
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.TableSort
import app.nagmedar.ui.components.WorkstationLayout
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.listAppear
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.rememberCollapsingTopState
import app.nagmedar.ui.components.rememberInspectorState
import app.nagmedar.ui.components.rememberListAppear
import app.nagmedar.ui.components.rememberMultiSelection
import app.nagmedar.ui.components.rememberSplitState
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.components.toActionGroups
import app.nagmedar.ui.convert.ConvertDialog
import app.nagmedar.ui.convert.ConvertHost
import app.nagmedar.ui.covers.CoverMenuButton
import app.nagmedar.ui.covers.CoverTrack
import app.nagmedar.ui.covers.rememberCover
import app.nagmedar.ui.covers.rememberCoverMenu
import app.nagmedar.ui.device.FileReveal
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.input.fileDragSource
import app.nagmedar.ui.input.onMiddleClick
import app.nagmedar.ui.library.LibraryContent
import app.nagmedar.ui.library.LocalLibraryAccess
import app.nagmedar.ui.library.MediaFile
import app.nagmedar.ui.library.MediaRepository
import app.nagmedar.ui.library.MediaSharing
import app.nagmedar.ui.library.MusicRead
import app.nagmedar.ui.library.MusicSnapshot
import app.nagmedar.ui.library.RecentKept
import app.nagmedar.ui.library.ScanState
import app.nagmedar.ui.library.ShelfTitle
import app.nagmedar.ui.library.TrackCard
import app.nagmedar.ui.library.formatDuration
import app.nagmedar.ui.library.mediaMenu
import app.nagmedar.ui.library.rememberRead
import app.nagmedar.ui.library.rememberScanState
import app.nagmedar.ui.perf.StartupPerf
import app.nagmedar.ui.playback.PlayFrom
import app.nagmedar.ui.playback.PlaySource
import app.nagmedar.ui.playback.PlaybackActions
import app.nagmedar.ui.playback.rememberNowPlaying
import app.nagmedar.ui.screens.PageHeader
import app.nagmedar.ui.shell.DetailTransition
import app.nagmedar.ui.shell.HeightClass
import app.nagmedar.ui.shell.LocalHeightClass
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.shell.LocalShellOverlayHost
import app.nagmedar.ui.shell.MUSIC_GROUPS_PANE
import app.nagmedar.ui.shell.MovableDetails
import app.nagmedar.ui.shell.PlayerAside
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.clearOfSideSheet
import app.nagmedar.ui.shell.currentWidthClass
import app.nagmedar.ui.shell.plus
import app.nagmedar.ui.shell.rememberMovableDetails
import app.nagmedar.ui.stats.TrackStats
import app.nagmedar.ui.stats.TrackStatsIndex
import app.nagmedar.ui.tags.TagCenter
import app.nagmedar.ui.tags.TagEditRequest
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.LocalMotionTier
import app.nagmedar.ui.theme.MotionTier
import app.nagmedar.ui.theme.NagMotion
import app.nagmedar.ui.quality.LibraryChecks
import app.nagmedar.ui.theme.NagTheme
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withContext
import org.videolan.medialibrary.interfaces.Medialibrary
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.tools.NAGMEDAR_ARTIST_ORDER
import org.videolan.tools.NAGMEDAR_MUSIC_COLUMNS
import org.videolan.tools.NAGMEDAR_MUSIC_LAYOUT
import org.videolan.tools.NAGMEDAR_MUSIC_VIEW
import org.videolan.tools.Notices
import org.videolan.tools.Settings
import org.videolan.vlc.media.MediaUtils

/**
 * S-803: where the music library is: the way in (tracks, artists, albums, genres, composers,
 * years, folders), the group open in it, the depth and rate filter, and the table's sort and
 * columns (S-1001). The way in and the columns are kept in the settings through [keep]; Desktop
 * Kit 1.0: each way in has columns of its own, in the order the user put them, read with
 * [columnsOf] when it opens.
 */
@Stable
class MusicBrowserState(
    view: MusicView = MusicView.Tracks,
    columns: List<MusicColumn> = MusicColumn.defaultFor(view),
    group: String? = null,
    filter: TechFilter = TechFilter(),
    sort: MusicSort? = null,
    private val keep: (MusicView, List<MusicColumn>) -> Unit = { _, _ -> },
    private val columnsOf: ((MusicView) -> List<MusicColumn>)? = null,
    layout: MusicLayout = MusicLayout.Grid,
    quick: QuickFilter = QuickFilter.All,
    private val keepLayout: (MusicLayout) -> Unit = {},
    artistOrder: ArtistOrder = ArtistOrder.Album,
    private val keepArtistOrder: (ArtistOrder) -> Unit = {},
    /** 1.6.0: an album's columns changed where it is not the way in: on an artist's page ([album]). */
    private val keepColumns: (MusicView, List<MusicColumn>) -> Unit = { _, _ -> },
) {
    var view by mutableStateOf(view)
        private set

    /** 1.1.0 (Ebru): the groups as covers or as rows ([keepLayout] keeps it in the settings). */
    var layout by mutableStateOf(layout)
        private set

    /** 1.1.0 (Ebru): the quick filter over the groups; not kept. */
    var quick by mutableStateOf(quick)

    /** 1.1.1 (the design's order button): the groups' order; null for the way in's own ([GroupSort.default]). */
    var groupSort by mutableStateOf<GroupSort?>(null)

    fun changeLayout(next: MusicLayout) {
        if (next == layout) return
        layout = next
        keepLayout(next)
    }

    private var openGroup by mutableStateOf(group)

    /** The group open in [view]; null for none (the first one on a wide window). Another one, or none, closes [album]. */
    var group: String?
        get() = openGroup
        set(value) {
            if (value != openGroup) album = null
            openGroup = value
        }

    /**
     * 1.6.0 (artist → album → Back): the album open over the open artist's page, which stays under it; null for none. A
     * state of its own, an album's: its key ([group]), its table's order and an album's columns, not the artist's.
     */
    var album by mutableStateOf<MusicBrowserState?>(null)
        private set

    /** 1.6.0: what the artists' tracks are in order by; kept in the settings, for every artist. */
    var artistOrder by mutableStateOf(artistOrder)
        private set

    /** 1.6.0: an artist's albums, the oldest first ("Eskiden yeniye"); not kept. */
    var oldestFirst by mutableStateOf(false)

    /** 1.6.0: the group's page on screen, for what stands outside the browser: a phone's chips. */
    internal var opened by mutableStateOf<OpenedGroup?>(null)

    /** 1.6.0: how many the browser lists now, through whatever filters hold them; null until it does. */
    internal var listed by mutableStateOf<Int?>(null)

    /** 1.6.0: the lists asked to go to their top ([again]); [OnAgain] hears it. */
    internal val tops = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** 1.6.0: [order] for the artists' tracks, over a sort by a table's column. */
    fun changeArtistOrder(order: ArtistOrder) {
        sort = null
        if (order == artistOrder) return
        artistOrder = order
        keepArtistOrder(order)
    }

    /** 1.6.0: the album [key] over the page of [artist] (beside the groups the first artist's page is open unasked). */
    fun openAlbum(artist: String, key: String) {
        if (view != MusicView.Artists) return
        group = artist
        album = albumState(key, columnsOf?.invoke(MusicView.Albums) ?: MusicColumn.defaultFor(MusicView.Albums), null)
    }

    private fun albumState(key: String, columns: List<MusicColumn>, sort: MusicSort?) =
        MusicBrowserState(MusicView.Albums, columns, key, sort = sort, keep = keepColumns, columnsOf = columnsOf)

    /** 1.6.0: the artist's page alone again. */
    fun closeAlbum() {
        album = null
    }

    /** 1.6.0: a level back: from an artist's album to the artist, from a group's page to the groups. */
    fun back() {
        if (album != null) album = null else group = null
    }

    /** 1.6.0: the tab of [view] tapped again: the open group closes; with none open the list goes to its top. */
    fun again() {
        if (view.grouped && group != null) group = null else toTop()
    }

    /** 1.6.0: the lists on screen go to their top. */
    fun toTop() {
        tops.tryEmit(Unit)
    }

    var filter by mutableStateOf(filter)

    var sort by mutableStateOf(sort)

    var columns by mutableStateOf(columns)
        private set

    /** 1.6.0: of [columns] those the table on screen has no room for now ([MusicColumns.fitting]); the choice stays. */
    internal var noRoom by mutableStateOf(emptyList<MusicColumn>())

    /**
     * 1.6.0: the columns the open table is asked for: [columns], or, on an artist's page in another order than their albums'
     * while no columns were chosen, those with the album in place of the number on it. The chooser ticks these, and what is
     * chosen there starts from them.
     */
    val tableColumns: List<MusicColumn>
        get() = if (view == MusicView.Artists && columns == MusicColumn.ARTIST_DEFAULT && (sort != null || artistOrder != ArtistOrder.Album)) {
            MusicColumn.ARTIST_FLAT_DEFAULT
        } else {
            columns
        }

    /** 1.6.0: something holds the list: the filter, or a quick filter over a way in's groups. */
    val filtering: Boolean get() = filter.active || (view.grouped && quick != QuickFilter.All)

    /** 1.6.0: every filter let go of, the quick one too. */
    fun clearFilters() {
        filter = TechFilter()
        quick = QuickFilter.All
    }

    /** A group to scroll the list to once (a player's artist or album link); null for none. */
    var reveal by mutableStateOf<String?>(null)

    /**
     * A player's link: [view] with the group [key] open, the list scrolled to it, no filter hiding its tracks
     * ([clearFilter]) nor the group (1.1.0: [clearQuick], the quick filter). 1.6.0: [listed] false for an artist who is
     * not among the groups (on others' albums alone): nothing to scroll to.
     */
    fun show(view: MusicView, key: String, clearFilter: Boolean, clearQuick: Boolean = false, listed: Boolean = true) {
        open(view)
        if (clearFilter) filter = TechFilter()
        if (clearQuick) quick = QuickFilter.All
        group = key
        // the artist asked for from the album on their page: the page itself
        album = null
        reveal = key.takeIf { listed }
    }

    fun open(next: MusicView) {
        if (next == view) return
        view = next
        group = null
        sort = null
        groupSort = null
        columnsOf?.invoke(next)?.let { columns = it }
        keep(view, columns)
    }

    /** Shows or hides [column]; the title stays. */
    fun toggle(column: MusicColumn) {
        if (column == MusicColumn.Title) return
        columns = MusicColumns.toggle(tableColumns, column)
        if (sort?.column == column && column !in columns) sort = null
        keep(view, columns)
    }

    /** Desktop Kit 1.0: [column] moved [delta] places, towards the start when negative. */
    fun move(column: MusicColumn, delta: Int) {
        columns = MusicColumns.move(tableColumns, column, delta)
        keep(view, columns)
    }

    /** The table's own columns again (1.1.2: an album's own, the design's). */
    fun resetColumns() {
        columns = MusicColumn.defaultFor(view)
        if (sort?.column !in columns) sort = null
        keep(view, columns)
    }

    companion object {
        /** 1.6.0: how the saved state writes the open group without a name, whose key is "". */
        private const val NAMELESS = "\u0000"

        private fun text(sort: MusicSort?): String = sort?.let { "${it.column.name}:${it.ascending}" }.orEmpty()

        private fun sort(text: String?): MusicSort? = text?.takeIf { it.isNotEmpty() }?.let { s ->
            MusicColumn.entries.firstOrNull { it.name == s.substringBefore(':') }?.let { MusicSort(it, s.substringAfter(':') == "true") }
        }

        fun saver(
            keep: (MusicView, List<MusicColumn>) -> Unit,
            columnsOf: ((MusicView) -> List<MusicColumn>)? = null,
            keepLayout: (MusicLayout) -> Unit = {},
            keepArtistOrder: (ArtistOrder) -> Unit = {},
            keepColumns: (MusicView, List<MusicColumn>) -> Unit = { _, _ -> },
        ) = Saver<MusicBrowserState, List<String>>(
            save = {
                listOf(
                    it.view.name, MusicColumn.format(it.columns), it.group?.ifEmpty { NAMELESS }.orEmpty(),
                    it.filter.depths.joinToString(",") { d -> d.name }, it.filter.rates.joinToString(",") { r -> r.name },
                    text(it.sort),
                    it.layout.name, it.quick.name,
                    it.groupSort?.let { g -> "${g.order.name}:${g.ascending}" }.orEmpty(),
                    // 1.6.0: an artist's page: its tracks' order, its albums', the album open over it
                    it.artistOrder.name, it.oldestFirst.toString(),
                    it.album?.group.orEmpty(), it.album?.let { a -> MusicColumn.format(a.columns) }.orEmpty(), text(it.album?.sort),
                )
            },
            restore = { saved ->
                fun <E : Enum<E>> names(text: String, all: Array<E>): Set<E> = text.split(',').mapNotNull { n -> all.firstOrNull { it.name == n } }.toSet()
                MusicBrowserState(
                    view = MusicView.entries.firstOrNull { it.name == saved[0] } ?: MusicView.Tracks,
                    columns = MusicColumn.parse(saved[1]),
                    group = saved[2].ifEmpty { null }?.let { if (it == NAMELESS) "" else it },
                    filter = TechFilter(names(saved[3], Depth.entries.toTypedArray()), names(saved[4], RateBand.entries.toTypedArray())),
                    sort = sort(saved[5]),
                    keep = keep,
                    columnsOf = columnsOf,
                    layout = MusicLayout.entries.firstOrNull { it.name == saved.getOrNull(6) } ?: MusicLayout.Grid,
                    quick = QuickFilter.entries.firstOrNull { it.name == saved.getOrNull(7) } ?: QuickFilter.All,
                    keepLayout = keepLayout,
                    artistOrder = ArtistOrder.entries.firstOrNull { it.name == saved.getOrNull(9) } ?: ArtistOrder.Album,
                    keepArtistOrder = keepArtistOrder,
                    keepColumns = keepColumns,
                ).also { state ->
                    state.groupSort = saved.getOrNull(8)?.takeIf { it.isNotEmpty() }?.let { g ->
                        GroupOrder.entries.firstOrNull { it.name == g.substringBefore(':') }?.let { GroupSort(it, g.substringAfter(':') == "true") }
                    }
                    state.oldestFirst = saved.getOrNull(10) == "true"
                    saved.getOrNull(11)?.takeIf { it.isNotEmpty() && state.group != null }?.let { key ->
                        state.album = state.albumState(key, MusicColumn.parse(saved.getOrNull(12)), sort(saved.getOrNull(13)))
                    }
                }
            },
        )
    }
}

/** The state of the app's music library: the way in and the columns from the settings. */
@Composable
fun rememberMusicBrowserState(): MusicBrowserState {
    val context = LocalContext.current
    val settings = remember(context) { Settings.getInstance(context) }
    val keep: (MusicView, List<MusicColumn>) -> Unit = remember(settings) {
        { view, columns ->
            settings.edit().putString(NAGMEDAR_MUSIC_VIEW, view.name.lowercase()).putString(columnsKey(view), MusicColumn.format(columns)).apply()
        }
    }
    // 1.6.0: an album's on an artist's page: the way in stays Sanatçılar
    val keepColumns: (MusicView, List<MusicColumn>) -> Unit = remember(settings) {
        { view, columns -> settings.edit().putString(columnsKey(view), MusicColumn.format(columns)).apply() }
    }
    // a way in whose columns were never chosen takes those kept before there was one set per way in
    // 1.1.2 (the design's tablet page): an album's own are No, Ad, Süre, Çalınma, Biçim
    val columnsOf: (MusicView) -> List<MusicColumn> = remember(settings) {
        { view ->
            // 1.6.0: an artist's page is new: it starts from its own columns, not from the one set there was before
            val before = if (view == MusicView.Artists) null else settings.getString(NAGMEDAR_MUSIC_COLUMNS, null)
            (settings.getString(columnsKey(view), null) ?: before)?.let { MusicColumn.parse(it) } ?: MusicColumn.defaultFor(view)
        }
    }
    val keepLayout: (MusicLayout) -> Unit = remember(settings) {
        { layout -> settings.edit().putString(NAGMEDAR_MUSIC_LAYOUT, layout.name.lowercase()).apply() }
    }
    // 1.6.0: an artist's tracks open in the order chosen last, whoever the artist was
    val keepArtistOrder: (ArtistOrder) -> Unit = remember(settings) {
        { order -> settings.edit().putString(NAGMEDAR_ARTIST_ORDER, order.name.lowercase(Locale.ROOT)).apply() }
    }
    return rememberSaveable(saver = MusicBrowserState.saver(keep, columnsOf, keepLayout, keepArtistOrder, keepColumns)) {
        // 1.1.1 (the design): the albums until another way in was chosen
        val view = MusicView.entries.firstOrNull { it.name.lowercase() == settings.getString(NAGMEDAR_MUSIC_VIEW, null) } ?: MusicView.Albums
        // 1.1.0 (Ebru): the covers unless the rows were chosen
        val layout = if (settings.getString(NAGMEDAR_MUSIC_LAYOUT, null) == MusicLayout.List.name.lowercase()) MusicLayout.List else MusicLayout.Grid
        val order = ArtistOrder.entries.firstOrNull { it.name.lowercase(Locale.ROOT) == settings.getString(NAGMEDAR_ARTIST_ORDER, null) } ?: ArtistOrder.Album
        MusicBrowserState(
            view = view, columns = columnsOf(view), keep = keep, columnsOf = columnsOf, layout = layout, keepLayout = keepLayout,
            artistOrder = order, keepArtistOrder = keepArtistOrder, keepColumns = keepColumns,
        )
    }
}

/**
 * Desktop Kit 1.0: where a way in's columns are kept ("nagmedar_music_columns_albums"). 1.6.0: an artist's page has a key
 * of its own: what was chosen for the one flat list there was before is not the page's.
 */
internal fun columnsKey(view: MusicView): String =
    NAGMEDAR_MUSIC_COLUMNS + "_" + if (view == MusicView.Artists) "artist_page" else view.name.lowercase(Locale.ROOT)

/** What the library asks of playback: the playback service in the app, a recorder in tests. */
interface MusicActions {
    fun play(tracks: List<Track>, index: Int)

    /** [tracks] played as [from]'s (an album, an artist, a playlist), which the phone's player names; null: as [play]. */
    fun play(tracks: List<Track>, index: Int, from: PlaySource?) = play(tracks, index)

    fun queue(tracks: List<Track>)

    /** S-806: right after what plays, the rest of the queue as it was. */
    fun playNext(tracks: List<Track>) = Unit

    /** A track's context menu; [select] starts selecting by touch. */
    fun menu(track: Track, play: () -> Unit, select: (() -> Unit)?): List<MenuEntry> = emptyList()

    /**
     * 1.6.0: the same on the page of [here] (the keys of the album or the artist shown): "Albüme git" and "Sanatçıya git"
     * without the way to where one is.
     */
    fun menu(track: Track, play: () -> Unit, select: (() -> Unit)?, here: Set<String>): List<MenuEntry> = menu(track, play, select)

    /**
     * A track dragged out with the mouse, with [others] when it is among those selected (S-406). 1.0.8: where [atOnce]
     * says so at the press (a selected row) a mouse drags without resting first.
     */
    fun rowModifier(track: Track, atOnce: () -> Boolean = { false }, others: () -> List<Track>): Modifier = Modifier

    /** S-804: [tracks] to a playlist, chosen or made in a window; null where there is none. */
    val addToPlaylist: ((List<Track>) -> Unit)? get() = null

    /** S-808: [tracks]' rating, 0 (none) to 5 stars. */
    fun rate(tracks: List<Track>, rating: Int) = Unit

    /** S-808: the rating window for [tracks]; null where ratings are not kept. */
    val askRating: ((List<Track>) -> Unit)? get() = null

    /** S-1010: [tracks] converted to another format, in a window; null where there is no converter. */
    val convert: ((List<Track>) -> Unit)? get() = null

    /** [tracks]' files to another app, with the system's share sheet; null where they cannot be. */
    val share: ((List<Track>) -> Unit)? get() = null

    /** [track]'s file in its folder ("Dosyada göster"); null where it cannot be. */
    val reveal: ((Track) -> Unit)? get() = null

    /** 1.2.0: [tracks]' tags in the editor (Metamatik's); null where there is none. */
    val editTags: ((List<Track>) -> Unit)? get() = null

    /** 1.3.0: [tracks]' files deleted from the device, after a question; null where they cannot be. */
    val delete: ((List<Track>) -> Unit)? get() = null

    /**
     * 1.6.0: [delete] for the [tracks] of a whole group ([group] of [view]): "Sil…" of an album deletes what is on the album
     * when the question is answered. A track that has left it since (its tags changed, the library read again) stays.
     */
    fun deleteOf(view: MusicView, group: MusicGroup, tracks: List<Track>) {
        delete?.invoke(tracks)
    }
}

/** These actions with their plays coming from [source] (a group of the music view, a playlist); themselves for none. */
internal fun MusicActions.playingFrom(source: PlaySource?): MusicActions = if (source == null) this else SourcedMusicActions(this, source)

/** [base] whose plays say they come from [source]; everything else is [base]'s. */
private class SourcedMusicActions(private val base: MusicActions, private val source: PlaySource) : MusicActions by base {
    override fun play(tracks: List<Track>, index: Int) = base.play(tracks, index, source)

    override fun play(tracks: List<Track>, index: Int, from: PlaySource?) = base.play(tracks, index, from ?: source)
}

/** What the phone's player names for a group's tracks: an album or an artist by its name; none for the other views or a group without one. */
internal fun groupSource(view: MusicView, group: MusicGroup?): PlaySource? {
    val name = group?.title ?: return null
    return when (view) {
        MusicView.Albums -> PlaySource(PlayFrom.Album, name)
        MusicView.Artists -> PlaySource(PlayFrom.Artist, name)
        else -> null
    }
}

// ------------------------------------------------------------------- the screen

/**
 * S-803: the music library, from the medialibrary (or the picked folders) and the engine's probe. Desktop Kit 1.0: on
 * tablet and DeX windows [inspector]'s tabs stand on the right of the table, shown and hidden from the header. 1.1.1
 * (the design's phone page): on a phone the page is the design's ([PhoneMusicPage]), [onSearch] its search chip.
 */
@Composable
fun MusicScreen(repository: MediaRepository, onAddFolder: () -> Unit, inspector: MusicInspectorContent? = null, onSearch: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scan = rememberScanState()
    val read = rememberMusicRead(repository)
    val media = read?.media
    // 1.0: the tracks played last (the playback history, newest first): the shelf on a phone, the Recent view on a wide
    // window. Read on its own, off the main thread, again whenever the history changes while the screen is open; never
    // part of the library, which a new history would otherwise make again
    val access = LocalLibraryAccess.current
    // 1.0.3: with the kept list on screen in the first frames, the history's read would come after the rows: the tracks
    // played last are kept too ([RecentKept]) and found in the kept list, so the shelf is there with it from the start
    val recent = rememberRead<List<MediaWrapper>>(
        repository.lastRead, "recent", access?.media, access?.folders, access?.scopes,
        kept = { RecentKept.cached()?.let { ids -> MusicSnapshot.cached(repository.musicScope())?.let { RecentKept.tracks(ids, it.media) } } },
    ) {
        // the first frame came before the kept files were read: the kept shelf as soon as they are
        if (value == null) repository.keptRecent()?.let { value = it }
        suspend fun load() {
            val fresh = repository.recentAudio()
            value = fresh
            repository.keepRecent(fresh)
        }
        load()
        repository.historyChanges().collect { load() }
    }
    val compact = currentWidthClass() == WidthClass.Compact
    // on a phone the shelf is the list's first item, scrolling away with it; it alone reads (and follows) the history.
    // 1.1.0 (Ebru): the band over it, in the inks of what plays (the bozkır's while nothing does); across the page's top on
    // a wide window
    val inks = rememberEbruInks(rememberNowPlaying().media)
    // 1.1.1 (the design's phone page): the recently played are a tab of the phone's too
    val recentKeys = recent.value.orEmpty().let { list -> remember(list) { list.mapNotNull { it.uri?.toString() } } }
    val tech by TrackTechIndex.tech.collectAsState()
    val probing by TrackTechIndex.remaining.collectAsState()
    val techKnown by TrackTechIndex.loaded.collectAsState()
    val locale = context.resources.locale()
    val library = remember(read, tech, locale) {
        // S-808: a CUE sheet's track has its file's technical side; made again only for new tracks or a new probe,
        // not in the first frame of a screen that comes back (1.0.3: compared by what the tracks show, their tags too)
        read?.let { r ->
            repository.lastRead.derived("music", listOf(r, tech, locale)) {
                MusicLibrary(r.media.map { item -> item.toTrack(item.uri?.toString()?.let { tech[CueUri.file(it)] }) }, locale)
            }
        }
    }
    val byUri = remember(read) { media.orEmpty().associateBy { it.uri?.toString().orEmpty() } }
    // S-808: the ratings and counts
    val stats by TrackStatsIndex.stats.collectAsState()
    LaunchedEffect(Unit) { TrackStatsIndex.follow(context) }
    // S-804: the tracks being put in a playlist, while its window is open; S-808: being rated
    var adding by remember { mutableStateOf<List<Track>?>(null) }
    var rating by remember { mutableStateOf<List<Track>?>(null) }
    // S-1010: the tracks being converted, while the converter's window is open
    var converting by remember { mutableStateOf<List<Track>?>(null) }
    val scope = rememberCoroutineScope()
    // 1.2.0: the tag editor as a page over a phone's window, in the panel's "Düzenle" on a tablet's and a DeX window
    val compactNow by rememberUpdatedState(compact)
    val latestLibrary = rememberUpdatedState(library)
    val actions = remember(context, byUri) {
        ServiceMusicActions(
            context, byUri,
            onAddToPlaylist = { tracks -> adding = tracks },
            onAskRating = { tracks -> rating = tracks },
            onConvert = { tracks -> converting = tracks },
            onEditTags = { tracks -> if (compactNow) TagEditRequest.openPage(context, tracks) else TagEditRequest.toInspector(tracks) },
            canDelete = true,
            library = { latestLibrary.value },
        )
    }
    val state = rememberMusicBrowserState()
    // 1.1.2 (the design's tablet page): the panel 376 dp wide until it is dragged
    val inspectorState = rememberInspectorState(defaultWidth = MUSIC_PANEL_WIDTH)
    if (compact) {
        PhoneMusicPage(library, scan, state, actions, inks, probing, stats, recentKeys, converting, onConverted = { converting = null }, onAddFolder, onSearch, techKnown)
        adding?.let { tracks -> AddToPlaylistHost(tracks, scope) { adding = null } }
        rating?.let { tracks ->
            RatingDialog(tracks, stats, onRate = { stars -> actions.rate(tracks, stars) }, onDismiss = { rating = null })
        }
        return
    }
    // 1.1.2 (the design's tablet page): the page as the design draws it on a tablet's and a DeX window
    WideMusicPage(
        library, scan, state, actions, inks, probing, stats, recentKeys, converting, onConverted = { converting = null },
        onAddFolder, onSearch, inspector, inspectorState, techKnown,
    )
    adding?.let { tracks -> AddToPlaylistHost(tracks, scope) { adding = null } }
    rating?.let { tracks ->
        RatingDialog(tracks, stats, onRate = { stars -> actions.rate(tracks, stars) }, onDismiss = { rating = null })
    }
}

/**
 * 1.1.2 (the design's tablet page, Tablet.dc.html): the Music page of a tablet's or a DeX window. The band across its
 * top, the design's tall one on a tablet's window (none on a window as short as a phone on its side), the search field
 * over it ([onSearch]; with a pointer the menu bar has its own); the masthead with how many the open tab has (1.6.0; the
 * whole library's counts and length until then), Oynat and Karıştır; the tabs, the toolbar and the covers or the rows
 * under it, [inspector]'s panel beside it all.
 * Until there is a list, the band and the masthead over the loading or empty state.
 */
@Composable
internal fun WideMusicPage(
    library: MusicLibrary?,
    scan: ScanState,
    state: MusicBrowserState,
    actions: MusicActions,
    inks: EbruInks,
    probing: Int,
    stats: Map<String, TrackStats>,
    recent: List<String>,
    converting: List<Track>?,
    onConverted: () -> Unit,
    onAddFolder: () -> Unit,
    onSearch: (() -> Unit)?,
    inspector: MusicInspectorContent?,
    inspectorState: InspectorState,
    /** 1.6.0: [MusicBrowser]'s. */
    techKnown: Boolean = true,
) {
    val short = LocalHeightClass.current == HeightClass.Compact
    val band = wideBandHeight(LocalConfiguration.current.screenHeightDp, short)
    val bandSearch = onSearch.takeIf { NagTheme.inputMode != InputMode.Pointer }
    val listed = library?.tracks?.isNotEmpty() == true
    val count = library?.takeIf { listed }?.let { viewCount(it, state.view, recent, state.listed.takeIf { state.filtering }) }
    val header: @Composable (play: (() -> Unit)?, shuffle: (() -> Unit)?, show: WideTop) -> Unit = { play, shuffle, show ->
        WideMusicTop(
            inks, band, bandSearch, count, play, shuffle, show,
            // the panel's button while it is hidden (its own menu hides it; Ctrl+I both); below the docking width it
            // comes up as a sheet (1.0.8). 1.1.3: in a window too short for the band (a phone on its side) the band's
            // search field's place before it
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (band == 0.dp && bandSearch != null) {
                        NagIconButton(NagIcons.Search, stringResource(R.string.nag_search), bandSearch, modifier = Modifier.testTag("music-search"))
                    }
                    if (inspector != null && inspectorState.hidden) InspectorToggleButton(inspectorState)
                }
            },
            below = {
                // a scan going on; S-1010: the converter's job under way, or what the last one came to
                if (scan.active && listed) ScanStrip(scan, Modifier.padding(horizontal = WIDE_MARGIN, vertical = 4.dp))
                ConvertHost(converting, onConverted = onConverted, modifier = Modifier.padding(horizontal = WIDE_MARGIN, vertical = NagTheme.dimens.gapXs))
            },
        )
    }
    if (library == null || !listed) {
        Column(Modifier.fillMaxSize().testTag("music-page")) {
            header(null, null, WideTop.Full)
            Box(Modifier.weight(1f)) { MusicContent(library, scan, onAddFolder) {} }
        }
    } else {
        MusicBrowser(
            library, state, actions, Modifier.fillMaxSize(), probing = probing, inspector = inspector, inspectorState = inspectorState,
            stats = stats, recent = recent, wideHeader = header,
            // 1.6.0: in a window too short for the band an open group's page has the search beside the tabs
            wideSearch = bandSearch.takeIf { band == 0.dp }, techKnown = techKnown,
        )
    }
}

/** How many of [groups] have a name (tracks without an album's name are no album). */
private fun named(groups: List<MusicGroup>): Int = groups.count { it.title != null }

/**
 * 1.6.0: how many the tab of [view] has: "5 albüm", "12 yıl"; [filtered]: how many of them a filter lets through; empty (the line keeps its place) while
 * a large library's groups are made, off the main thread the first time.
 */
@Composable
internal fun viewCount(library: MusicLibrary, view: MusicView, recent: List<String>, filtered: Int? = null): String {
    val counted by produceState<Pair<MusicView, Int>?>(null, library, view, recent) {
        value = view to withContext(Dispatchers.Default) {
            when (view) {
                MusicView.Tracks -> library.tracks.size
                MusicView.Recent -> library.recentGroups(recent).sumOf { it.tracks.size }
                else -> named(library.groups(view))
            }
        }
    }
    val n = filtered ?: library.madeGroups(view)?.takeIf { view.grouped }?.let(::named) ?: counted?.takeIf { it.first == view }?.second ?: return ""
    return pluralStringResource(
        when (view) {
            MusicView.Tracks, MusicView.Recent -> R.plurals.nag_tracks_count
            MusicView.Artists -> R.plurals.nag_music_artists_count
            MusicView.Albums -> R.plurals.nag_music_albums
            MusicView.Genres -> R.plurals.nag_music_genres_count
            MusicView.Composers -> R.plurals.nag_music_composers_count
            MusicView.Years -> R.plurals.nag_music_years_count
            MusicView.Folders -> R.plurals.nag_music_folders_count
        },
        n, n,
    )
}

/**
 * 1.1.1 (the design's phone page, Main.dc.html): the Music page of a phone. Its list starts at the window's top: the
 * header ([PhoneMusicHeader]: the band under the status bar, the masthead, the tabs, the toolbar) is its
 * first item; the chips stay over it ([PhoneMusicChips]: the brand, or the way back from a group's page; the search;
 * the options with the filter, the quick ones in it since 1.6.0, and the folders). Until there is a list, the band and the masthead
 * over the loading or empty state.
 */
@Composable
internal fun PhoneMusicPage(
    library: MusicLibrary?,
    scan: ScanState,
    state: MusicBrowserState,
    actions: MusicActions,
    inks: EbruInks,
    probing: Int,
    stats: Map<String, TrackStats>,
    recent: List<String>,
    converting: List<Track>?,
    onConverted: () -> Unit,
    onAddFolder: () -> Unit,
    onSearch: (() -> Unit)?,
    /** 1.6.0: [MusicBrowser]'s. */
    techKnown: Boolean = true,
) {
    val phoneTop = remember { PhoneTop() }
    val density = LocalDensity.current
    val statusTop = with(density) { (LocalWindowRootInsets.current?.top?.getTop(this) ?: 0).toDp() }
    val chipsRoom = statusTop + PHONE_CHIPS_ROOM
    val res = LocalContext.current.resources
    var filterOpen by remember { mutableStateOf(false) }
    val filtered = filteredWords(state)
    val clearFilters = remember(state) { { state.clearFilters() } }
    // the header reads what changes through these, so that the lists that hold it are not made again for them
    val latestInks = rememberUpdatedState(inks)
    val latestFiltered = rememberUpdatedState(filtered)
    val header: @Composable (shuffle: (() -> Unit)?) -> Unit = remember(state, statusTop, scan) {
        { shuffle ->
            PhoneMusicHeader(
                latestInks.value, statusTop, state, shuffle, latestFiltered.value, clearFilters,
            ) {
                // a scan going on, the converter's job: under the toolbar (its window is the page's, below)
                if (scan.active) ScanStrip(scan)
                ConvertHost(null, onConverted = {}, modifier = Modifier.padding(horizontal = NagTheme.dimens.pagePadding, vertical = NagTheme.dimens.gapXs))
            }
        }
    }
    val options: () -> List<MenuEntry> = {
        buildList {
            // 1.6.0 (D13): the quick filters are in its panel
            add(MenuEntry.Item(res.getString(R.string.nag_music_filter), { filterOpen = true }, icon = NagIcons.Filter, checked = state.filtering.takeIf { it }))
            add(MenuEntry.Item(res.getString(R.string.nag_state_add_folder), onAddFolder, icon = NagIcons.FolderAdd))
        }
    }
    // 1.6.0: a group's page is open: the way back and "⋮" are its own (an album's on an artist's page too)
    val open = state.view.grouped && state.group != null && library?.tracks?.isNotEmpty() == true
    val opened = state.opened.takeIf { open }
    Box(Modifier.fillMaxSize().onGloballyPositioned { phoneTop.pageTop = it.positionInWindow().y }.testTag("music-page")) {
        CompositionLocalProvider(LocalPhoneTop provides phoneTop, LocalPhoneBand provides remember(inks, statusTop) { PhoneBand(inks, statusTop) }) {
            if (library == null || library.tracks.isEmpty()) {
                Column(Modifier.fillMaxSize()) {
                    PhoneMusicTopOnly(inks, statusTop)
                    Box(Modifier.weight(1f)) { MusicContent(library, scan, onAddFolder) {} }
                }
            } else {
                MusicBrowser(
                    library, state, actions, Modifier.fillMaxSize(), probing = probing, stats = stats, recent = recent,
                    phoneHeader = header, chipsRoom = chipsRoom, techKnown = techKnown,
                )
            }
            PhoneMusicChips(
                statusTop = statusTop,
                inks = inks,
                onBack = if (open) state::back else null,
                backLabel = stringResource(if (open && state.album != null) R.string.nag_music_back_artist else R.string.nag_music_back),
                onSearch = onSearch,
                // 1.6.0: the group's own menu on its page (the library's filters until 1.5.0)
                options = opened?.menu ?: options,
                optionsLabel = stringResource(if (opened != null) R.string.nag_more_actions else R.string.nag_music_options),
                marked = filtered != null && opened == null,
                // 1.1.3: the way in shown, once the band has gone from under the chips; 1.6.0: a group's page by its name
                section = opened?.let { groupTitle(it.group, it.view) } ?: stringResource(viewLabel(state.view)),
                optionsAnchor = { if (filterOpen) FilterPanel(state, probing, onDismiss = { filterOpen = false }) },
            )
        }
    }
    // 1.6.0: asked for from any menu of the page: the header its status stands in is the list's first item, not composed
    // while the list is scrolled or a group's page covers it
    converting?.let { tracks -> ConvertDialog(tracks, onConverted) }
}

/** What holds the list now: the quick filter and the format's filters, in words; null for nothing. */
@Composable
internal fun filteredWords(state: MusicBrowserState): String? {
    val locale = LocalContext.current.resources.locale()
    val parts = buildList {
        if (state.view.grouped) state.quick.label?.let { add(stringResource(it)) }
        state.filter.depths.forEach { add(depthLabel(it)) }
        state.filter.rates.forEach { add(rateLabel(it, locale)) }
        state.filter.checks.forEach { add(stringResource(it.label)) }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
}

/**
 * The Music page under its header: the loading state while no list is known yet (the first start,
 * before its first read), the empty state, or [browser] with the list. 1.0.3: a known list (this
 * window's, or the one kept from the last start) is shown whatever the medialibrary does; a scan
 * the user asked for adds its strip above it.
 */
@Composable
internal fun MusicContent(library: MusicLibrary?, scan: ScanState, onAddFolder: () -> Unit, browser: @Composable (MusicLibrary) -> Unit) {
    LibraryContent(
        loading = library == null,
        empty = library?.tracks?.isEmpty() == true,
        scan = scan,
        emptyTitle = stringResource(R.string.nag_state_no_music_title),
        emptyDescription = stringResource(R.string.nag_state_no_music_desc),
        onAddFolder = onAddFolder,
    ) {
        if (library != null) browser(library)
    }
}

/**
 * The medialibrary's music (or the picked folders'), the engine's probe started on what is new: the music screen's,
 * and the smart lists' (S-805). 1.0.3: what was shown last is on screen from the first frame (this window's, else the
 * list kept on the device from the last start: [MusicSnapshot]); the read behind it replaces it only when the music
 * changed, and is kept for the next start. Read again whenever the medialibrary reports a change (a scan or the
 * start's look found, changed or lost files) or a picked folder's listing changed, never every few seconds, and the
 * tracks' probe runs only when the list changed.
 */
@Composable
fun rememberMusicRead(repository: MediaRepository): MusicRead? {
    val context = LocalContext.current
    val access = LocalLibraryAccess.current
    val scope = remember(access?.media, access?.folders, access?.scopes) { repository.musicScope() }
    // the music of the section's folders (Settings › Library)
    val read by rememberRead<MusicRead>(repository.lastRead, "music", scope, kept = { MusicSnapshot.cached(scope) }) {
        if (value == null) repository.keptMusic(scope)?.let { value = it }
        var keptAt = 0L
        suspend fun load() {
            val fresh = repository.musicRead()
            if (fresh != value) value = fresh
            // kept for the next start; while a scan adds files, twice a minute at most
            val now = SystemClock.elapsedRealtime()
            if (!Medialibrary.getInstance().isWorking || now - keptAt >= MUSIC_KEEP_WHILE_WORKING_MS) {
                keptAt = now
                repository.keepMusic(scope, fresh)
            }
        }
        load()
        repository.musicChanges().collect {
            // a burst of reports while a scan parses is read once in a while, not for every file
            delay(if (Medialibrary.getInstance().isWorking) MUSIC_CHANGE_WORKING_MS else MUSIC_CHANGE_SETTLE_MS)
            load()
        }
    }
    LaunchedEffect(read) {
        // 1.0.3: when the list first stood on screen in this process, for the log (the walk's restart check reads it)
        read?.let { StartupPerf.musicListShown(it.media.size, it.kept) }
        // S-808: a CUE sheet's tracks share their file, probed once
        read?.media?.let { list -> runCatching { TrackTechIndex.update(context, list.mapNotNull { it.uri?.toString()?.let(CueUri::file) }.distinct()) } }
        // 1.4.0: the library's checks, in the background, once for each version of a file
        read?.media?.let { list -> runCatching { LibraryChecks.submit(context, list.mapNotNull { it.uri?.toString() }) } }
    }
    return read
}

/** 1.0.3: how long the Music waits after a change the medialibrary reported before it reads its list again. */
private const val MUSIC_CHANGE_SETTLE_MS = 1_000L

/** 1.0.3: the same while the medialibrary still works (a scan adds files one after another): the list follows it at this pace. */
private const val MUSIC_CHANGE_WORKING_MS = 4_000L

/** 1.0.3: how often the list is kept for the next start while a scan still adds files (its end keeps it at once). */
private const val MUSIC_KEEP_WHILE_WORKING_MS = 30_000L

/** S-1006: an album's cover in its header; a click (a right click, a long press) opens its menu. */
@Composable
internal fun AlbumCover(group: MusicGroup, modifier: Modifier = Modifier, side: Dp = 48.dp) {
    val first = group.tracks.firstOrNull()
    val track = remember(first) { first?.let(CoverTrack::of) }
    val px = with(LocalDensity.current) { side.roundToPx() }
    CoverMenuButton(rememberCover(track, px), side, stringResource(R.string.nag_cover_menu), rememberCoverMenu(track), modifier)
}

/** The medialibrary's item as the library shows it. */
fun MediaWrapper.toTrack(tech: TrackTech?): Track {
    val location = uri?.toString().orEmpty()
    val path = uri?.path.orEmpty()
    return Track(
        id = id,
        uri = location,
        title = title?.takeIf { it.isNotBlank() } ?: uri?.lastPathSegment.orEmpty(),
        artist = artistName,
        albumArtist = albumArtistName,
        album = albumName,
        genre = genre,
        year = releaseYearOf(releaseYear),
        trackNumber = trackNumber,
        discNumber = discNumber,
        durationMs = length,
        folder = path.substringBeforeLast('/', ""),
        addedAt = insertionDate,
        tech = tech,
    )
}

/**
 * [MusicActions] on the playback service, through the medialibrary's items; with [onAddToPlaylist]
 * the tracks' menu has "Listeye ekle…", with [onAskRating] "Puan ver…" (S-808).
 */
internal class ServiceMusicActions(
    private val context: Context,
    /** The medialibrary's item of a track's uri. */
    private val lookup: (String) -> MediaWrapper?,
    private val onAddToPlaylist: ((List<Track>) -> Unit)? = null,
    private val onAskRating: ((List<Track>) -> Unit)? = null,
    private val onConvert: ((List<Track>) -> Unit)? = null,
    /** 1.2.0: "Etiketleri düzenle…". */
    private val onEditTags: ((List<Track>) -> Unit)? = null,
    /** 1.3.0: "Sil…": the files deleted, after a question. */
    private val canDelete: Boolean = false,
    /** 1.6.0: the library as it is now, which says what is in a group when it is deleted ([deleteOf]). */
    private val library: () -> MusicLibrary? = { null },
) : MusicActions {

    constructor(
        context: Context,
        byUri: Map<String, MediaWrapper>,
        onAddToPlaylist: ((List<Track>) -> Unit)? = null,
        onAskRating: ((List<Track>) -> Unit)? = null,
        onConvert: ((List<Track>) -> Unit)? = null,
        onEditTags: ((List<Track>) -> Unit)? = null,
        canDelete: Boolean = false,
        library: () -> MusicLibrary? = { null },
    ) : this(context, { uri: String -> byUri[uri] }, onAddToPlaylist, onAskRating, onConvert, onEditTags, canDelete, library)

    override val addToPlaylist: ((List<Track>) -> Unit)? get() = onAddToPlaylist

    override val askRating: ((List<Track>) -> Unit)? get() = onAskRating

    override val convert: ((List<Track>) -> Unit)? get() = onConvert

    override val editTags: ((List<Track>) -> Unit)? get() = onEditTags

    override val delete: ((List<Track>) -> Unit)? get() = if (canDelete) ({ tracks -> TrackDeleteRequest.ask(tracks, media(tracks)) }) else null

    override fun deleteOf(view: MusicView, group: MusicGroup, tracks: List<Track>) {
        if (!canDelete) return
        val still = { library()?.still(view, group, seen = TagCenter::asWritten)?.mapTo(HashSet()) { it.uri } }
        val now = still()
        if (now != null && tracks.none { it.uri in now }) Notices.show(context, R.string.nag_delete_nothing) else TrackDeleteRequest.ask(tracks, media(tracks), still)
    }

    override val share: (List<Track>) -> Unit get() = { tracks -> MediaSharing.share(context, tracks.map { fileOf(it) }) }

    override val reveal: (Track) -> Unit get() = { track -> FileReveal.show(context, fileOf(track).uri) }

    /** A track's file: a CUE sheet's track is its whole file. */
    private fun fileOf(track: Track) = MediaFile(CueUri.file(Uri.parse(track.uri)), video = false, name = track.title)

    override fun rate(tracks: List<Track>, rating: Int) = tracks.forEach { TrackStatsIndex.rate(context, it.statsKey, rating) }

    private fun media(tracks: List<Track>) = tracks.mapNotNull { lookup(it.uri) }

    override fun play(tracks: List<Track>, index: Int) = play(tracks, index, null)

    override fun play(tracks: List<Track>, index: Int, from: PlaySource?) {
        val (list, at) = playable(tracks, index) { lookup(it.uri) }
        if (list.isNotEmpty()) PlaybackActions.playList(context, list, at, from)
    }

    override fun queue(tracks: List<Track>) = PlaybackActions.appendList(context, media(tracks))

    override fun playNext(tracks: List<Track>) = MediaUtils.insertNext(context, media(tracks).toTypedArray())

    override fun menu(track: Track, play: () -> Unit, select: (() -> Unit)?): List<MenuEntry> = menu(track, play, select, emptySet())

    override fun menu(track: Track, play: () -> Unit, select: (() -> Unit)?, here: Set<String>): List<MenuEntry> {
        val media = lookup(track.uri)?.let { mediaMenu(context, it, play, select = select) }.orEmpty()
        // 1.6.0: "Albüme git", "Sanatçıya git", between what is done with the track and what the file is
        val links = if (media.isEmpty()) emptyList() else listOfNotNull(
            MusicLinks.albumOf(track)?.takeIf { it.keys.first() !in here }
                ?.let { link -> MenuEntry.Item(context.getString(R.string.nag_music_go_album), { MusicLinks.open(link) }, icon = NagIcons.Albums) },
            MusicLinks.artistOf(track)?.takeIf { it.keys.first() !in here }
                ?.let { link -> MenuEntry.Item(context.getString(R.string.nag_music_go_artist), { MusicLinks.open(link) }, icon = NagIcons.Artists) },
        )
        val split = media.indexOf(MenuEntry.Separator)
        val entries = if (links.isEmpty() || split < 0) media + links else media.subList(0, split) + MenuEntry.Separator + links + media.subList(split, media.size)
        // after "Sıraya ekle": "Listeye ekle…", "Puan ver…", "Dönüştür…", 1.2.0: "Etiketleri düzenle…"
        val added = listOfNotNull(
            onAddToPlaylist?.let { add -> MenuEntry.Item(context.getString(R.string.nag_pl_add), { add(listOf(track)) }, icon = NagIcons.PlaylistAdd) },
            onAskRating?.let { ask -> MenuEntry.Item(context.getString(R.string.nag_rate), { ask(listOf(track)) }, icon = NagIcons.Star) },
            onConvert?.let { convert -> MenuEntry.Item(context.getString(R.string.nag_convert), { convert(listOf(track)) }, icon = NagIcons.Convert) },
            onEditTags?.let { edit -> MenuEntry.Item(context.getString(R.string.nag_tag_edit), { edit(listOf(track)) }, icon = NagIcons.Edit) },
        )
        // 1.3.0: "Sil…" last, apart: it takes the file away
        val deleting = if (canDelete && entries.isNotEmpty()) {
            listOf(MenuEntry.Separator, MenuEntry.Item(context.getString(R.string.nag_delete), { TrackDeleteRequest.ask(listOf(track), media(listOf(track))) }, icon = NagIcons.Delete, destructive = true))
        } else {
            emptyList()
        }
        if (added.isEmpty()) return entries + deleting
        val queueLabel = context.getString(R.string.nag_add_to_queue)
        val at = entries.indexOfFirst { it is MenuEntry.Item && it.label == queueLabel } + 1
        return (if (at > 0) entries.subList(0, at) + added + entries.subList(at, entries.size) else entries + added) + deleting
    }

    override fun rowModifier(track: Track, atOnce: () -> Boolean, others: () -> List<Track>): Modifier =
        Modifier.onMiddleClick {
            queue(listOf(track))
            Notices.show(context, context.resources.getQuantityString(R.plurals.nag_drop_queued, 1, 1))
        }.fileDragSource(
            label = {
                val many = others()
                if (many.size > 1) context.resources.getQuantityString(R.plurals.nag_drag_tracks, many.size, many.size) else track.title
            },
            // S-808: a CUE sheet's track is dragged as its file
            files = { others().map { Uri.parse(CueUri.file(it.uri)) } },
            atOnce = atOnce,
        )
}

/**
 * 1.6.0: those of [tracks] that are there ([found]) and where the [index]th is among them: a track gone before it does not
 * make another one play. Itself gone, the next one plays.
 */
internal fun <T : Any> playable(tracks: List<Track>, index: Int, found: (Track) -> T?): Pair<List<T>, Int> {
    val list = ArrayList<T>(tracks.size)
    var at = 0
    tracks.forEachIndexed { i, track ->
        if (i == index) at = list.size
        found(track)?.let { list += it }
    }
    return list to at.coerceIn(0, list.lastIndex.coerceAtLeast(0))
}

// ------------------------------------------------------------------ the browser

/**
 * The groups the browser shows. Made at once when nothing is on screen yet or the view or the
 * filter changed, so what was asked for shows; when only the library changed (the engine's probe
 * added to it, a scan found more) the new grouping is made off the main thread while the last one
 * stays, so the probe of a large library does not stall the window again and again.
 */
@Composable
private fun rememberGroups(library: MusicLibrary, view: MusicView, filter: TechFilter): List<MusicGroup> {
    val held = remember { HeldGroups() }
    library.madeGroups(view, filter)?.let { return held.keep(view, filter, it) }
    val last = held.groups
    if (last == null || held.view != view || held.filter != filter) return held.keep(view, filter, library.groups(view, filter))
    val made by produceState<List<MusicGroup>?>(null, library, view, filter) {
        value = withContext(Dispatchers.Default) { library.groups(view, filter) }
    }
    return made?.let { held.keep(view, filter, it) } ?: last
}

/**
 * A table's order: which group of which view under which filter (a group keeps its key when the filter takes tracks
 * out of it, and "" is both the Tracks view's one group and another view's group without a name), how, in which
 * language, with which statistics (compared as the same map).
 */
private class OrderKey(
    val view: MusicView,
    val filter: TechFilter,
    val group: String,
    val sort: MusicSort?,
    val locale: Locale,
    val stats: Map<String, TrackStats>,
    /** The Recent view's history (its one group's tracks change with it); empty for the other views. */
    val recent: List<String> = emptyList(),
) {
    override fun equals(other: Any?): Boolean =
        other is OrderKey && other.view == view && other.filter == filter && other.group == group && other.sort == sort &&
            other.locale == locale && other.stats === stats && other.recent == recent

    override fun hashCode(): Int =
        (((((view.hashCode() * 31 + filter.hashCode()) * 31 + group.hashCode()) * 31 + sort.hashCode()) * 31 + locale.hashCode()) * 31 +
            System.identityHashCode(stats)) * 31 + recent.hashCode()
}

/**
 * The group [key] of [view] as this library has it, [listed] the groups on screen, which may be an older library's while the
 * new ones are made ([rememberGroups]); null when it has none.
 */
private fun MusicLibrary.opened(view: MusicView, key: String, filter: TechFilter, listed: List<MusicGroup>): MusicGroup? =
    listed.firstOrNull { it.key == key }?.let { now(view, it, filter) } ?: groups(view, filter).firstOrNull { it.key == key }

/**
 * An order and the tracks it is of ([source], by identity). 1.6.0: until then the library kept an order by what was asked
 * alone, so the first asked of a new library, still with the last one's group, was kept as the new one's: an open album
 * went on showing, playing and (from its menu) deleting tracks that had left it.
 */
private class OrderOf(val asked: Any, val source: Any) {
    override fun equals(other: Any?): Boolean = other is OrderOf && other.source === source && other.asked == asked

    override fun hashCode(): Int = asked.hashCode() * 31 + System.identityHashCode(source)
}

/** The open group's tracks in the table's order ([rememberOrder]). */
@Composable
private fun rememberOrdered(
    library: MusicLibrary,
    view: MusicView,
    filter: TechFilter,
    open: MusicGroup?,
    sort: MusicSort?,
    locale: Locale,
    stats: Map<String, TrackStats>,
    recent: List<String> = emptyList(),
): List<Track> {
    if (open == null) return emptyList()
    // as the group has them
    if (sort == null) return open.tracks
    val asked = OrderKey(view, filter, open.key, sort, locale, stats, if (view == MusicView.Recent) recent else emptyList())
    return rememberOrder(library, asked, open.tracks, open.tracks, follow = view != MusicView.Tracks) { sortTracks(open.tracks, sort, locale, stats) }
}

/** 1.6.0: an artist's page's tracks in the page's order ([ArtistPage.tracks]), made as [rememberOrdered] makes a group's. */
@Composable
private fun rememberArtistOrdered(library: MusicLibrary, page: ArtistPage, state: MusicBrowserState, locale: Locale, stats: Map<String, TrackStats>): List<Track> {
    val sort = state.sort
    val order = state.artistOrder
    val oldest = state.oldestFirst
    val counted = if (sort?.column in STATS_COLUMNS || (sort == null && order == ArtistOrder.Plays)) stats else emptyMap()
    val asked = ArtistOrderKey(page.artist.key, state.filter, order, oldest, sort, locale, counted)
    return rememberOrder(library, asked, page, page.artist.tracks, follow = true) { page.tracks(order, oldest, sort, locale, counted) }
}

/**
 * [tracks] in the order [asked] names, which [compute] makes of [source]: at once when nothing is on screen yet, another
 * group or order was asked for, or they are few; many ([SORTED_AT_ONCE]) off the main thread when only the library changed.
 * Meanwhile, 1.6.0, the last order of exactly [tracks] ([follow]); the whole library's list stays as it was for that moment.
 */
@Composable
private fun rememberOrder(library: MusicLibrary, asked: Any, source: Any, tracks: List<Track>, follow: Boolean, compute: () -> List<Track>): List<Track> {
    val held = remember { HeldOrder() }
    val key = OrderOf(asked, source)
    library.madeOrder(key)?.let { return held.keep(asked, it) }
    val last = held.tracks.takeIf { held.asked == asked }
    if (last == null || tracks.size <= SORTED_AT_ONCE) return held.keep(asked, library.ordered(key, compute))
    val made by produceState<Pair<OrderOf, List<Track>>?>(null, library, key) {
        value = key to withContext(Dispatchers.Default) { library.ordered(key, compute) }
    }
    made?.takeIf { it.first == key }?.let { return held.keep(asked, it.second) }
    return if (follow) remember(last, tracks) { last.orderOf(tracks) } else last
}

/** How long a new library stands before the artists' pages are prepared: while the probe runs one follows another. */
private const val PREPARE_AFTER_MS = 250L

/** So many tracks are put in order at once: a few milliseconds with the reader's collator. */
private const val SORTED_AT_ONCE = 500

/** [tracks] in the order this older list had them, those new to it at the end. */
internal fun List<Track>.orderOf(tracks: List<Track>): List<Track> {
    val left = tracks.associateByTo(LinkedHashMap()) { it.uri }
    return mapNotNull { left.remove(it.uri) } + left.values
}

/** The order on screen and what was asked; plain, as [HeldGroups]. */
private class HeldOrder {
    var asked: Any? = null
    var tracks: List<Track>? = null

    fun keep(asked: Any, tracks: List<Track>): List<Track> {
        this.asked = asked
        this.tracks = tracks
        return tracks
    }
}

/** The grouping on screen and what it is of; plain, so keeping it never recomposes anything. */
private class HeldGroups {
    var view: MusicView? = null
    var filter: TechFilter? = null
    var groups: List<MusicGroup>? = null

    fun keep(view: MusicView, filter: TechFilter, groups: List<MusicGroup>): List<MusicGroup> {
        this.view = view
        this.filter = filter
        this.groups = groups
        return groups
    }
}

/**
 * S-803 and S-1001: the music library below its header. The toolbar on top (the ways in, Play,
 * Shuffle, the columns and the filter); then, by the window's width: a phone shows the groups, then the tracks of the
 * one opened (Back returns); a tablet and a desktop window the groups beside the track table.
 *
 * Desktop Kit 1.0 ("MusicBee"): on tablet and DeX windows (Expanded and wider) [inspector]'s tabs stand on the right
 * ([WorkstationLayout]), about the track selected in the table or, with none, what plays; [inspectorState] keeps the
 * pane's width and whether it is hidden (Ctrl+I). Beside it a tablet's window (narrower than Large) shows the groups,
 * then the tracks of the one opened, as a narrow window does.
 *
 * 1.0: the Recent view lists [recent] (the uris played last, newest first), which is not part of [library]; on a phone
 * [shelf] (the recently played) is the first item of the list while no group is open, and scrolls away with it.
 * 1.0.3: [shelfPresent] says whether it has tracks to show now (it may get them after the rows are on screen).
 *
 * 1.4.0: the filter's "Denetim" lets through what the library's checks found ([rememberCheckedLibrary]); a player's link
 * looks in the [whole] library.
 */
@Composable
fun MusicBrowser(
    whole: MusicLibrary,
    state: MusicBrowserState,
    actions: MusicActions,
    modifier: Modifier = Modifier,
    probing: Int = 0,
    inspector: MusicInspectorContent? = null,
    inspectorState: InspectorState = rememberInspectorState(defaultWidth = MUSIC_PANEL_WIDTH),
    /** S-808: the ratings and counts, by track uri. */
    stats: Map<String, TrackStats> = emptyMap(),
    recent: List<String> = emptyList(),
    shelf: (@Composable () -> Unit)? = null,
    shelfPresent: (() -> Boolean)? = null,
    /**
     * 1.1.1 (the design's phone page): a phone's header (the band, the masthead, the tabs, the toolbar), the first item of
     * every list and grid, scrolling away with it; the toolbar then is none of the browser's. [chipsRoom]: what the
     * page's chips cover at the lists' top.
     */
    phoneHeader: (@Composable (shuffle: (() -> Unit)?) -> Unit)? = null,
    chipsRoom: Dp = 0.dp,
    /**
     * 1.1.2 (the design's tablet page): a wide window's top (the band, the masthead with Oynat and Karıştır: the shown
     * tracks) over the tabs and the toolbar, beside the panel.
     */
    wideHeader: (@Composable (play: (() -> Unit)?, shuffle: (() -> Unit)?, show: WideTop) -> Unit)? = null,
    /** 1.6.0: the search, beside the tabs over an open group's page where the band has no field for it; null elsewhere. */
    wideSearch: (() -> Unit)? = null,
    /**
     * 1.6.0: false right after a cold start, until what the engine read of the files is loaded: a group a depth, a rate or a
     * composer makes is not known yet, not gone ([TrackTechIndex.loaded]).
     */
    techKnown: Boolean = true,
) {
    val dimens = NagTheme.dimens
    val width = currentWidthClass()
    val library = rememberCheckedLibrary(whole, state.filter.checks)
    val all = if (state.view == MusicView.Recent) {
        remember(library, recent, state.filter) { library.recentGroups(recent, state.filter) }
    } else {
        rememberOrderedGroups(library, state.view, state.filter, state.groupSort, rememberGroups(library, state.view, state.filter))
    }
    // 1.1.0 (Ebru): the quick filter over a way in's groups
    val quick = state.quick.takeIf { state.view.grouped } ?: QuickFilter.All
    val groups = remember(all, quick, stats) { all.quick(quick, stats, currentYear()) }
    val listed = remember(groups, state.view) { if (state.view.grouped) named(groups) else groups.sumOf { it.tracks.size } }
    SideEffect { state.listed = listed }
    // 1.1.0: the covers of the groups, where they are groups
    val grid = state.view.grouped && state.layout == MusicLayout.Grid
    val playingMedia = rememberNowPlaying().media
    val playingUri = playingMedia?.uri?.toString()
    // 1.1.5: what the panel beside the page shows as what plays: music, an episode (nothing: it says so); not a station
    val panelShowsPlaying = playingMedia == null || playingMedia.type == MediaWrapper.TYPE_AUDIO
    // the phone's only: over the groups, or over the whole library's tracks. 1.1.1: the design's header in its place, its
    // Karıştır the shown groups' tracks (the whole library's in the Tracks view)
    val phone = width == WidthClass.Compact && phoneHeader != null
    val shuffleFrom = rememberUpdatedState(groups)
    val shuffleAll: () -> Unit = remember(actions) { { actions.play(shuffleFrom.value.flatMap { it.tracks }.shuffled(), 0) } }
    val canShuffle = groups.any { it.tracks.isNotEmpty() }
    val latestShuffle = rememberUpdatedState(shuffleAll.takeIf { canShuffle })
    val header: (@Composable () -> Unit)? = phoneHeader?.let { h -> remember(h) { @Composable { h(latestShuffle.value) } } }
    val phoneShelf = if (width != WidthClass.Compact) null else header ?: shelf
    // 1.1.2 (the design's tablet page): a wide window's tabs and toolbar over the groups
    val wideTop = width != WidthClass.Compact
    val grouped = state.view.grouped
    // the recently played are the shelf on a phone, not a view (1.1.1: with the design's header, a tab of its own)
    LaunchedEffect(width, state.view, phone) {
        if (width == WidthClass.Compact && !phone && state.view == MusicView.Recent) state.open(MusicView.Tracks)
    }
    val workstation = inspector != null && width >= WidthClass.Expanded
    // a tablet's window with the inspector shown has the room of a narrow one for the groups and their tracks (Desktop Kit
    // 1.0); 1.6.0: with "Sıradaki" beside them too
    val sideSheet = LocalShellOverlayHost.current?.sideSheet != null
    val wide = width >= WidthClass.Expanded && !(((workstation && !inspectorState.collapsed) || sideSheet) && width < WidthClass.Large)
    // a wide window always shows a group; a narrow one shows the list until one is opened. 1.1.0: the open group is
    // looked for past the quick filter, which goes by the play counts: an unplayed album played stays open
    val beside = wide && grouped && !grid
    // 1.6.0: what is open is this library's own, in the very composition the library changed in: its header, its tracks, its
    // buttons and its menu ("Sil…" among them) have nothing that has left it. The groups under it may be the last library's
    // for the moment the new ones take
    val key = state.group.takeIf { grouped }
    val artists = state.view == MusicView.Artists
    val made = library.madeGroups(state.view, state.filter)
    // an artist on others' albums alone is not among the groups, and has a page all the same
    val askedPage = rememberArtistPage(library, key.takeIf { artists }, state.filter)
    val asked = when {
        key == null || artists -> askedPage?.artist
        else -> remember(library, all, made, state.view, key, state.filter) { library.opened(state.view, key, state.filter, all) }
    }
    // beside the groups the first one is open until another is
    val first = if (!beside || asked != null) null else {
        remember(library, groups, made, state.view, state.filter) { groups.firstNotNullOfOrNull { library.now(state.view, it, state.filter) } }
    }
    // what an artist's page is made from, ready before one is opened; a library the next one replaces at once is skipped
    LaunchedEffect(library, state.filter) {
        delay(PREPARE_AFTER_MS)
        withContext(Dispatchers.Default) { library.prepareArtists(state.filter) }
    }
    // an artist's page, and the album open over it
    val artistPage = askedPage ?: rememberArtistPage(library, first?.key.takeIf { artists }, state.filter)
    val open = if (!grouped) groups.firstOrNull() else asked ?: if (artists) artistPage?.artist else first
    // a group the library no longer has (its last track deleted, or filed elsewhere) closes, to where Back goes; beside the
    // groups one only a filter hides waits for it
    LaunchedEffect(library, state.view, key, asked == null, beside, techKnown) {
        if (key == null || asked != null) return@LaunchedEffect
        if (!techKnown && (state.filter.active || state.view == MusicView.Composers)) return@LaunchedEffect
        val view = state.view
        val waits = beside && state.filter.active && withContext(Dispatchers.Default) { whole.find(MusicLink(view, listOf(key))) != null }
        if (!waits && state.view == view && state.group == key) state.group = null
    }
    val albumState = state.album.takeIf { artistPage != null && open?.key == state.group }
    val albumKey = albumState?.group
    val openAlbum = when {
        albumKey == null -> null
        // the page's own has the tracks with a guest's name too ([ArtistPage]); one no longer on the page is still an album
        else -> artistPage?.let { page -> (page.albums + page.appearsOn).firstOrNull { it.key == albumKey } } ?: run {
            val albums = rememberGroups(library, MusicView.Albums, state.filter)
            remember(library, albums, library.madeGroups(MusicView.Albums, state.filter), albumKey, state.filter) {
                library.opened(MusicView.Albums, albumKey, state.filter, albums)
            }
        }
    }
    // one the library or the filter no longer has: not a level Back would close unseen
    LaunchedEffect(albumState, openAlbum == null) { if (albumState != null && openAlbum == null) state.closeAlbum() }
    // (a phone's group closes with its transition's Back, as the grid's does; 1.6.0: an album over an artist's page first,
    // with its own)
    if (!wide && !grid && grouped && state.group != null && width != WidthClass.Compact) BackHandler(enabled = openAlbum == null) { state.group = null }
    // the toolbar's Play and Shuffle take the open group's tracks as the table shows them
    val locale = LocalContext.current.resources.locale()
    val sort = effectiveSort(state)
    val sortStats = if (sort?.column in STATS_COLUMNS) stats else emptyMap()
    val pageTracks = if (artistPage != null) {
        rememberArtistOrdered(library, artistPage, state, locale, stats)
    } else {
        rememberOrdered(library, state.view, state.filter, open, sort, locale, sortStats, recent)
    }
    val albumSort = albumState?.let { effectiveSort(it) }
    val albumTracks = rememberOrdered(library, MusicView.Albums, state.filter, openAlbum, albumSort, locale, if (albumSort?.column in STATS_COLUMNS) stats else emptyMap())
    // the tracks of the page on screen: what the panel's subject and the selection are among
    val shown = if (openAlbum != null) albumTracks else pageTracks
    // a player's artist or album link: its group, wherever the library was
    val context = LocalContext.current
    val link = MusicLinks.pending
    val latestArtist = rememberUpdatedState(artistPage)
    LaunchedEffect(link, library) {
        val asked = link ?: return@LaunchedEffect
        val filter = state.filter
        val quickNow = state.quick
        val counts = stats
        // the groups are sorted with the reader's collator: off the main thread for a large library
        val found = withContext(Dispatchers.Default) {
            // 1.4.0: in the whole library; the checks' lists hide it as a filter does
            val all = whole.groups(asked.view)
            // 1.6.0: an artist on others' albums alone has a page too
            val artists = asked.view == MusicView.Artists
            val key = whole.find(asked) ?: return@withContext null
            val listed = all.any { it.key == key }
            val hidden = filter.active &&
                library.groups(asked.view, filter).none { it.key == key } && !(artists && library.artist(key, filter) != null)
            // 1.1.0: nor the quick filter, over the groups the tech filter leaves (all of them once it is cleared)
            val shown = if (hidden || !filter.active) all else library.groups(asked.view, filter)
            val unquick = listed && quickNow != QuickFilter.All && asked.view.grouped && shown.quick(quickNow, counts, currentYear()).none { it.key == key }
            LinkFound(key, hidden, unquick, listed)
        }
        MusicLinks.taken(asked)
        if (found == null) {
            Notices.show(context, R.string.nag_music_link_missing)
            return@LaunchedEffect
        }
        // 1.6.0: "Albüme git" on an artist's page opens the album over it, as its cover does: Back returns to the artist
        val page = latestArtist.value
        val album = page?.takeIf { asked.within && !found.hidden }?.album(found.key)
        if (page != null && album != null) {
            state.openAlbum(page.artist.key, album.key)
        } else {
            state.show(asked.view, found.key, clearFilter = found.hidden, clearQuick = found.unquick, listed = found.listed)
        }
    }
    // the open group's tracks play from it: an album's or an artist's, as the phone's player names it
    val openActions = remember(actions, state.view, open?.title) { actions.playingFrom(groupSource(state.view, open)) }
    // the table's selection, which the inspector follows (S-405, Desktop Kit 1.0)
    val selection = rememberMultiSelection()
    // 1.1.5: the player asked for on a tablet's or a DeX window: the panel up on what plays (no big player there)
    val panelAsked = MusicPanelRequest.pending
    LaunchedEffect(panelAsked, inspector != null) {
        if (!panelAsked || inspector == null) return@LaunchedEffect
        MusicPanelRequest.taken()
        selection.clear()
        inspectorState.selectedTab = 0
        if (inspectorState.collapsed) inspectorState.updateCollapsed(false)
        // once laid out: beside the page, or as its sheet in a window too narrow for it
        withFrameNanos { }
        if (!inspectorState.docked) inspectorState.sheetOpen = true
    }
    // 1.2.0: "Etiketleri düzenle…" from a menu: those tracks selected, the panel up on its "Düzenle". 1.6.0: the editor gets
    // the tracks asked for themselves until something else is selected or its view left: a cover's are not among the rows
    // under it, and it was the track that plays the editor opened on. The same for what is selected while "Düzenle" is shown.
    // What the page lets go of itself is not another selection: a track saved into another album leaves the page once the
    // library has read it, and the editor stays on its file (it went to the one that plays, under the user's hands)
    var editing by remember { mutableStateOf<AskedTracks?>(null) }
    val editShown = inspectorState.selectedTab == MUSIC_EDIT_TAB
    val rows = remember(shown) { shown.mapTo(HashSet<Any>()) { it.uri } }
    val edited = editing?.takeIf { asked -> editShown && (selection.keys == asked.chosen || selection.keys == asked.chosen.filterTo(HashSet()) { it in rows }) }
    LaunchedEffect(edited, editShown, selection.keys, rows) {
        val keys = selection.keys
        when {
            // from here on what is left of the selection: a track that comes back is not selected again
            edited != null -> if (keys != edited.chosen) editing = AskedTracks(edited.tracks, keys)
            editShown && keys.isNotEmpty() -> editing = shown.filter { it.uri in keys }.takeIf { it.isNotEmpty() }?.let { AskedTracks(it, keys) }
            else -> editing = null
        }
    }
    val tagsAsked = TagEditRequest.inspector
    LaunchedEffect(tagsAsked, inspector != null) {
        val tracks = tagsAsked ?: return@LaunchedEffect
        if (inspector == null) return@LaunchedEffect
        TagEditRequest.taken()
        val keys = tracks.map { it.uri }
        // selected where they are rows of the page; no selection of rows that are not there ("0 parça")
        if (rows.containsAll(keys)) selection.restore(LinkedHashSet<Any>(keys), keys.firstOrNull()) else selection.clear()
        editing = AskedTracks(tracks, selection.keys)
        inspectorState.selectedTab = MUSIC_EDIT_TAB
        if (inspectorState.collapsed) inspectorState.updateCollapsed(false)
        withFrameNanos { }
        if (!inspectorState.docked) inspectorState.sheetOpen = true
    }
    if (inspector != null) InspectorCommands(inspectorState::toggle)
    // 1.0.8 (Desktop Kit 2.8.0's list and detail): the groups are one list in every layout, so a window crossing a width
    // (resized on DeX, a tablet or a phone turned, the inspector shown) keeps their place, as does a group's tracks
    // covering them; each group's tracks move the same way, one pane per group ([MovableDetails])
    val currentGroups by rememberUpdatedState(groups)
    val currentActions by rememberUpdatedState(actions)
    val savedGroups = rememberSaveableStateHolder()
    val currentStats by rememberUpdatedState(stats)
    val currentPlaying by rememberUpdatedState(playingUri)
    // 1.1.1: the groups go under their letters while they are in order by a name (the design's A–Z)
    val order = state.groupSort ?: GroupSort.default(state.view)
    val named = order.order == GroupOrder.Name || order.order == GroupOrder.Artist
    val gridWords = remember(state.view, order) {
        val view = state.view
        GroupGridWords(
            title = { groupTitle(it, view) },
            // 1.1.1 (the design): an album's cover has its artist and year under its name, a row its tracks too
            line = { if (view == MusicView.Albums) listOfNotNull(it.artist, it.year?.toString()).joinToString(" · ") else groupLine(it, view) },
            letters = named && (view == MusicView.Albums || view == MusicView.Artists || view == MusicView.Genres || view == MusicView.Composers),
            // the albums are in order by their names (1.1.1; by their artists before), or by their artists when asked
            sortName = if (view == MusicView.Albums && order.order == GroupOrder.Artist) { group -> group.artist } else { group -> group.title },
            nameless = {
                stringResource(
                    when (view) {
                        MusicView.Genres -> R.string.nag_music_unknown_genre
                        MusicView.Composers -> R.string.nag_music_unknown_composer
                        else -> R.string.nag_unknown_artist
                    },
                )
            },
            count = { n ->
                pluralStringResource(
                    when (view) {
                        MusicView.Albums -> R.plurals.nag_music_albums
                        MusicView.Genres -> R.plurals.nag_music_genres_count
                        MusicView.Composers -> R.plurals.nag_music_composers_count
                        else -> R.plurals.nag_music_artists_count
                    },
                    n, n,
                )
            },
            // 1.6.0: an artist's picture is round, an album's cover square
            round = view == MusicView.Artists,
        )
    }
    val currentWords by rememberUpdatedState(gridWords)
    val groupList = remember(state) {
        movableContentOf { openKey: String?, listModifier: Modifier, rowPadding: Dp, leading: (@Composable () -> Unit)? ->
            savedGroups.SaveableStateProvider(GROUP_LIST) {
                GroupList(currentGroups, state, currentActions, openKey, listModifier, rowPadding, leading, currentStats, currentPlaying, currentWords, chipsRoom)
            }
        }
    }
    val groupGrid: @Composable (Modifier, (@Composable () -> Unit)?) -> Unit = { gridModifier, leading ->
        savedGroups.SaveableStateProvider(GROUP_GRID) {
            val resources = LocalContext.current.resources
            GroupGrid(
                groups, gridWords, stats, playingUri,
                onOpen = { state.group = it.key },
                menu = { group -> groupMenu(resources, group, actions.playingFrom(groupSource(state.view, group)), state.view) },
                modifier = gridModifier,
                leading = leading,
                reveal = state.reveal,
                onRevealed = { state.reveal = null },
                chipsRoom = chipsRoom,
                // 1.1.2 (the design's tablet page): a cover's play button
                onPlay = if (width == WidthClass.Compact) null else ({ group -> actions.playingFrom(groupSource(state.view, group)).play(group.tracks, 0) }),
                tops = state.tops,
            )
        }
    }
    // 1.6.0 (Y3): the menu of the group's page on screen: its "⋯" on a wide window, a phone's chips' "⋮"
    val pageView = if (openAlbum != null) MusicView.Albums else state.view
    val pageGroup = openAlbum ?: open.takeIf { grouped }
    val resources = LocalContext.current.resources
    val coverOf = pageGroup?.tracks?.firstOrNull()?.takeIf { pageView == MusicView.Albums }
    val coverMenu = rememberCoverMenu(remember(coverOf) { coverOf?.let(CoverTrack::of) })
    val latestMenu = rememberUpdatedState {
        pageGroup?.let { group -> pageMenu(resources, pageView, group, shown, actions.playingFrom(groupSource(pageView, group)), coverMenu()) }.orEmpty()
    }
    val menuOfPage: () -> List<MenuEntry> = remember { { latestMenu.value() } }
    val opened = remember(pageView, pageGroup) { pageGroup?.let { OpenedGroup(pageView, it, menuOfPage) } }
    SideEffect { state.opened = opened }
    val trackPanes = rememberMovableDetails<String, TrackPaneArgs>(open?.key) { args ->
        val artist = args.artist
        if (artist == null) {
            TrackPane(args.group, args.tracks, state, args.actions, args.showBack, menuOfPage, stats, selection, args.leading, args.leadingPresent, chipsRoom, playingUri)
        } else {
            // 1.6.0: an artist's page, an album's over it
            ArtistPane(artist, args.tracks, state, args.actions, args.showBack, menuOfPage, stats, selection, chipsRoom, playingUri) { album, stateOfAlbum, tracks ->
                val albumActions = remember(currentActions, album.title) { currentActions.playingFrom(groupSource(MusicView.Albums, album)) }
                TrackPane(
                    album, tracks, stateOfAlbum, albumActions, showBack = true, menuOfPage, stats, selection, chipsRoom = chipsRoom, playing = playingUri,
                    onBack = { state.back() }, backLabel = stringResource(R.string.nag_music_back_artist),
                )
            }
        }
    }
    /** What the open group's pane shows; null for one on its way out, which keeps what it showed. */
    fun paneArgs(group: MusicGroup, showBack: Boolean): TrackPaneArgs? = open?.takeIf { it.key == group.key }?.let {
        TrackPaneArgs(it, pageTracks, openActions, showBack, artist = artistPage?.let { page -> ArtistArgs(page, openAlbum, albumState, albumTracks) })
    }
    // the groups' width beside their tracks, dragged and kept
    // 1.1.2 (the design): the margin, the rows and their letters' wave
    val groupsSplit = rememberSplitState(if (wideTop) 328.dp else 260.dp, MUSIC_GROUPS_PANE)
    val instant = LocalMotionTier.current == MotionTier.Reduced || NagTheme.motion.reduced
    val panes: @Composable () -> Unit = {
        when {
            // nothing played yet (no filter hiding what was)
            state.view == MusicView.Recent && open?.tracks.isNullOrEmpty() && !state.filter.active -> UnderPhoneHeader(header.takeIf { phone }) {
                StatePanel(
                    tone = StateTone.Neutral,
                    icon = NagIcons.Play,
                    title = stringResource(R.string.nag_music_recent_none_title),
                )
            }
            // (an open group stays: the quick filter may have let it go as it played)
            (groups.isEmpty() && open == null) || (open != null && open.tracks.isEmpty()) -> UnderPhoneHeader(header.takeIf { phone }) {
                NoResultsState(
                    title = stringResource(R.string.nag_music_no_match),
                    // the files still being read may yet fit
                    detail = if (probing > 0 && state.filter.active) pluralStringResource(R.plurals.nag_music_probing, probing, probing) else null,
                    // 1.1.0: the quick filter is one of them
                    suggestions = listOf(StateAction(stringResource(R.string.nag_clear_filters)) { state.clearFilters() }),
                )
            }
            // 1.1.0 (Ebru): the covers, in every window; a group opens over them, as a phone's does, and Back returns
            // 1.6.0: Back is the album's page's own while one lies over an artist's
            grid -> DetailTransition(
                detail = open,
                onBack = { state.group = null },
                handleBack = openAlbum == null,
                detailKey = { it.key },
                list = { groupGrid(Modifier.fillMaxSize(), phoneShelf) },
            ) { group -> trackPanes.Show(group.key, paneArgs(group, showBack = true)) }
            // the groups and the open group's tracks side by side, the divider between them dragged and kept (1.0.8)
            wide && grouped -> HorizontalSplitPane(
                state = groupsSplit,
                // 1.1.2 (the design): the groups from the page's margin
                start = { groupList(open?.key, Modifier.fillMaxSize().padding(start = if (wideTop) WIDE_MARGIN else 0.dp), 0.dp, null) },
                end = {
                    // 1.0.8 (Desktop Kit 2.8.0): another group chosen, its tracks come once the last ones have gone
                    AnimatedContent(
                        targetState = open,
                        contentKey = { it?.key },
                        transitionSpec = {
                            if (instant) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(NagMotion.MEDIUM, delayMillis = NagMotion.SHORT)) togetherWith fadeOut(tween(NagMotion.SHORT))
                            }
                        },
                        label = "groupTracks",
                        modifier = Modifier.fillMaxSize(),
                    ) { group ->
                        if (group != null) {
                            // the one going keeps what it showed
                            trackPanes.Show(group.key, paneArgs(group, showBack = false))
                        }
                    }
                },
                minStart = 200.dp,
                minEnd = 360.dp,
                dividerLabel = stringResource(R.string.nag_list_divider),
            )
            // 1.0.3 (Desktop Kit 2.3.0): a phone opens a group's tracks in depth over the groups, which stay where they
            // were; Back is the predictive gesture
            width == WidthClass.Compact && grouped -> DetailTransition(
                detail = open,
                onBack = { state.group = null },
                handleBack = openAlbum == null,
                detailKey = { it.key },
                list = { groupList(null, Modifier.fillMaxSize(), dimens.pagePadding - 12.dp, phoneShelf) },
            ) { group -> trackPanes.Show(group.key, paneArgs(group, showBack = true)) }
            !grouped || open != null -> if (open != null) {
                trackPanes.Show(
                    open.key,
                    if (grouped) paneArgs(open, showBack = true) else TrackPaneArgs(
                        open, shown, openActions, showBack = false,
                        leading = phoneShelf, leadingPresent = shelfPresent.takeIf { phoneShelf != null },
                    ),
                )
            }
            else -> groupList(null, Modifier.fillMaxSize(), dimens.pagePadding - 12.dp, phoneShelf)
        }
    }
    // 1.1.2 (the design's tablet page): the masthead's Oynat and Karıştır: the shown groups' tracks in their order (the
    // table's, for the library's tracks)
    val playFrom = rememberUpdatedState(if (grouped) null else shown)
    val playShown: () -> Unit = remember(actions) { { actions.play(playFrom.value ?: shuffleFrom.value.flatMap { it.tracks }, 0) } }
    val shuffleShown: () -> Unit = remember(actions) { { actions.play((playFrom.value ?: shuffleFrom.value.flatMap { it.tracks }).shuffled(), 0) } }
    // 1.6.0 (Y7): with a group open on a wide window the band folds to its strip and the masthead goes; the tabs stay. Over
    // the groups the toolbar (their filters, their order, covers or rows) goes too, until Back; beside them they are in use.
    // There one is always open, so the top is folded from the start: folding at the first tap, the rows would jump under it
    val strip = wideTop && grouped && open != null
    val over = strip && !beside
    // 1.1.3: a wide window's band and masthead fold away as its covers, groups and tracks scroll, the tabs and the
    // toolbar staying at the top, so that the lists have the window's height; back at a list's top they come down again
    val top = rememberCollapsingTopState()
    val folded by remember(top) { derivedStateOf { top.fraction > 0.5f } }
    // 1.6.0: the page opens under the whole of its top, and the groups come back under theirs as they were left. Opened from a
    // list whose scroll had folded the top away, the page has its strip from the first frame, slid in: the band and the
    // masthead do not come back to fold again
    val wasFolded = remember(strip) { strip && Snapshot.withoutReadObservation { top.fraction > 0.5f } }
    val before = remember { TopBefore() }
    LaunchedEffect(strip) {
        val opened = strip && !before.over
        val closed = !strip && before.over
        before.over = strip
        if (opened) {
            before.folded = wasFolded
            if (wasFolded) {
                // once the strip is measured: from its own height, not the whole top's
                withFrameNanos { }
                top.animateExpand()
            } else {
                top.expand()
            }
        } else if (closed) {
            if (before.folded) top.fold() else top.expand()
        }
    }
    LaunchedEffect(state) { state.tops.collect { top.animateExpand() } }
    val showTop = when {
        strip -> if (wasFolded) WideTop.FoldedAtOnce else WideTop.Folded
        else -> WideTop.Full
    }
    // 1.6.0 (O4): the chosen tab tapped again; beside the groups the open one is a choice among them, not a page over them
    val tabAgain: () -> Unit = { if (!beside) state.again() else if (state.album != null) state.back() else state.toTop() }
    val panelButton: @Composable () -> Unit = { if (inspector != null && inspectorState.hidden) InspectorToggleButton(inspectorState) }
    // (the panes in the same place in every width: a window crossing one keeps their lists where they were)
    val main: @Composable () -> Unit = {
        CollapsingTop(
            top,
            // 1.6.0 (O18): "Sıradaki" beside the library leaves it its columns: the page is as wide as the panel leaves it
            modifier = Modifier.clearOfSideSheet(),
            header = { if (wideTop) wideHeader?.invoke(playShown.takeIf { canShuffle }, shuffleShown.takeIf { canShuffle }, showTop) },
            pinned = {
                if (wideTop) {
                    Column(Modifier.fillMaxWidth()) {
                        WideTabs(
                            state, onAgain = tabAgain,
                            trailing = if (!strip) null else ({
                                if (wideSearch != null) {
                                    NagIconButton(NagIcons.Search, stringResource(R.string.nag_search), wideSearch, modifier = Modifier.testTag("music-search"))
                                }
                                if (over) panelButton()
                            }),
                        )
                        AnimatedVisibility(
                            visible = !over,
                            enter = if (instant) EnterTransition.None else expandVertically(tween(NagMotion.LONG, easing = NagMotion.Emphasized)) + fadeIn(tween(NagMotion.LONG)),
                            exit = if (instant) ExitTransition.None else shrinkVertically(tween(NagMotion.LONG, easing = NagMotion.Emphasized)) + fadeOut(tween(NagMotion.SHORT)),
                        ) {
                            WideToolbar(
                                state, probing,
                                // the order of the covers; the table's columns where there is a table (its titles sort it)
                                orderShown = grid || (!grouped && state.view != MusicView.Recent),
                                // (an album open over an artist's page has its own button)
                                columnsShown = !grid && (if (beside) openAlbum == null else !grouped),
                                // the panel's button folds away with the masthead: here meanwhile
                                trailing = { if (folded || strip) panelButton() },
                            )
                        }
                        Spacer(Modifier.height(if (over) 8.dp else 16.dp))
                    }
                } else if (!phone) {
                    // 1.1.1: a phone's toolbar is in its header
                    MusicToolbar(state, openActions, shown, showColumns = false, probing = probing)
                }
            },
        ) {
            Box(Modifier.fillMaxSize()) { panes() }
        }
    }
    // "music": what the scroll benchmark (S-803) looks for
    Column(modifier.fillMaxSize().testTag("music")) {
        if (inspector == null) {
            main()
        } else {
            // the selected track (the last clicked of several), else what plays
            val chosen = selection.keys
            val last = selection.anchor?.takeIf { it in chosen } ?: chosen.firstOrNull()
            // 1.2.0: the selected tracks themselves, for the tag editor
            val chosenTracks = remember(chosen, shown) { if (chosen.isEmpty()) emptyList() else shown.filter { it.uri in chosen } }
            val subject = if (edited != null) InspectorSubject(edited.tracks.first(), edited.tracks.size, edited.tracks)
                else InspectorSubject(last?.let { k -> shown.firstOrNull { it.uri == k } }, chosen.size, chosenTracks)
            // 1.1.2 (the design's tablet page): the panel beside the page shows the transport of what plays: the shell's
            // floating player stands aside meanwhile. 1.1.5 (the owner, 16 Nov: "Tablet ve Dex modunda altta oynatıcı
            // çıkmasın"): whatever the panel shows (a track selected with Ctrl, its lyrics, the queue), the player is the
            // panel's on a tablet's and a DeX window, not a bar that comes and goes as the panel changes; a station, which
            // the panel does not show, keeps the bar
            PlayerAside(inspectorState.docked && !inspectorState.collapsed && panelShowsPlaying)
            WorkstationLayout(
                state = inspectorState,
                main = main,
                inspector = { MusicInspectorPane(inspectorState, inspector, subject) },
                // the table keeps the room for its title beside the fixed columns (and the groups beside it): the inspector gives way
                minMain = if (wide) 760.dp else 560.dp,
                sheetTitle = stringResource(R.string.nag_inspector),
            )
        }
    }
}

@Composable
internal fun depthLabel(depth: Depth): String = when (depth) {
    Depth.Bits16 -> stringResource(R.string.nag_sp_bits, 16)
    Depth.Bits24 -> stringResource(R.string.nag_sp_bits, 24)
    Depth.Bits32 -> stringResource(R.string.nag_sp_bits, 32)
    Depth.Lossy -> stringResource(R.string.nag_music_lossy)
    Depth.Dsd -> stringResource(R.string.nag_settings_dsd)
}

@Composable
internal fun rateLabel(band: RateBand, locale: java.util.Locale): String =
    if (band == RateBand.R192) stringResource(R.string.nag_music_rate_and_up, kiloHertz(192_000, locale)) else kiloHertz(band.maxHz, locale)

internal fun viewLabel(view: MusicView): Int = when (view) {
    MusicView.Tracks -> R.string.nag_music_view_tracks
    MusicView.Artists -> R.string.nag_music_view_artists
    MusicView.Albums -> R.string.nag_music_view_albums
    MusicView.Genres -> R.string.nag_music_view_genres
    MusicView.Composers -> R.string.nag_music_view_composers
    MusicView.Years -> R.string.nag_music_view_years
    MusicView.Folders -> R.string.nag_music_view_folders
    MusicView.Recent -> R.string.nag_music_view_recent
}

/** A group's name, or what stands for it when the tag is missing. */
@Composable
internal fun groupTitle(group: MusicGroup, view: MusicView): String = group.title ?: stringResource(
    when (view) {
        MusicView.Artists -> R.string.nag_unknown_artist
        MusicView.Albums -> R.string.nag_music_unknown_album
        MusicView.Genres -> R.string.nag_music_unknown_genre
        MusicView.Composers -> R.string.nag_music_unknown_composer
        MusicView.Years -> R.string.nag_music_unknown_year
        MusicView.Folders, MusicView.Tracks, MusicView.Recent -> R.string.nag_music_unknown_folder
    },
)

/** "Ada Karan · 1977 · 9 parça" (1.6.0: without its tracks, [brief], where the row is narrow), "4 albüm · 38 parça", "12 parça · 52:10". */
@Composable
internal fun groupLine(group: MusicGroup, view: MusicView, brief: Boolean = false): String {
    val tracks = pluralStringResource(R.plurals.nag_tracks_count, group.tracks.size, group.tracks.size)
    val parts = when (view) {
        MusicView.Albums -> listOfNotNull(group.artist, group.year?.toString(), tracks.takeIf { !brief })
        // 1.6.0: an artist whose tracks have no album's name has none
        MusicView.Artists -> listOfNotNull(group.namedAlbums.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.nag_music_albums, it, it) }, tracks)
        MusicView.Folders -> listOfNotNull(group.title?.let { path -> path.substringBeforeLast('/', "").ifEmpty { null } }, tracks)
        else -> listOf(tracks, formatDuration(group.durationMs))
    }
    return parts.joinToString(" · ")
}

/** The groups of a view; [leading] (a phone's header) over them, scrolling with them; each row inset by [rowPadding]. */
@Composable
private fun GroupList(
    groups: List<MusicGroup>,
    state: MusicBrowserState,
    actions: MusicActions,
    openKey: String?,
    modifier: Modifier,
    rowPadding: Dp = 0.dp,
    leading: (@Composable () -> Unit)? = null,
    stats: Map<String, TrackStats> = emptyMap(),
    playing: String? = null,
    words: GroupGridWords? = null,
    chipsRoom: Dp = 0.dp,
) {
    val listState = rememberLazyListState()
    val res = LocalContext.current.resources
    val reduced = NagTheme.motion.reduced
    val compact = currentWidthClass() == WidthClass.Compact
    // 1.1.1 (the design's phone page): a phone's rows under their letters, the wave down their end; the same list's state,
    // so the groups keep their place as the window crosses the width
    if (compact && words != null) {
        PhoneGroupList(groups, state, actions, listState, modifier, leading, stats, playing, words, chipsRoom)
        return
    }
    // 1.1.2 (the design's tablet page): a wide window's rows beside the open group's tracks
    if (words != null && leading == null) {
        WideGroupList(groups, state, actions, listState, openKey, modifier, stats, playing, words)
        return
    }
    // 1.0.8 (Desktop Kit 2.8.0): Müzik's entry tapped again: the groups go to their top
    OnAgain(state.tops) { if (reduced) listState.scrollToItem(0) else listState.animateScrollToItem(0) }
    // 1.0.3: on a phone the first groups arrive in turn, again for another way in, not when a group's tracks close
    val appear = rememberListAppear(state.view)
    LaunchedEffect(state.reveal, groups) {
        val key = state.reveal ?: return@LaunchedEffect
        val index = groups.indexOfFirst { it.key == key }
        if (index >= 0) {
            val item = index + if (leading != null) 1 else 0
            if (reduced) listState.scrollToItem(item) else listState.animateScrollToItem(item)
            state.reveal = null
        }
    }
    LazyColumn(modifier, state = listState, contentPadding = PaddingValues(vertical = 4.dp) + LocalShellBottomPadding.current) {
        if (leading != null) item(key = LEADING_ITEM, contentType = LEADING_ITEM) { leading() }
        itemsIndexed(groups, key = { _, group -> group.key }) { index, group ->
            // the group shown beside, the first one on a wide window until another is opened
            // the menu plays the group's tracks, as the table's rows do one track
            val menu = { groupMenu(res, group, actions.playingFrom(groupSource(state.view, group)), state.view) }
            ContextMenuArea(
                entries = menu,
                modifier = Modifier.listAppear(appear, index).padding(horizontal = rowPadding),
                accessibilityLabel = stringResource(R.string.nag_more_actions),
            ) {
                // a phone's album, artist or folder ends with "⋯": the same menu (Desktop Kit 1.0)
                GroupRow(group, state.view, selected = group.key == openKey, menu = menu.takeIf { compact }, stats = stats, playing = playing) { state.group = group.key }
            }
        }
    }
}

/** What a group's [TrackPane] shows; 1.0.8: one movable pane per group ([MovableDetails]). */
private class TrackPaneArgs(
    val group: MusicGroup,
    val tracks: List<Track>,
    val actions: MusicActions,
    val showBack: Boolean,
    val leading: (@Composable () -> Unit)? = null,
    val leadingPresent: (() -> Boolean)? = null,
    /** 1.6.0: an artist's page in place of the table alone, with the album open over it. */
    val artist: ArtistArgs? = null,
)

/** The groups' saved state while they are out of sight (a narrow window's open group covering them). */
private const val GROUP_LIST = "groups"

/** 1.1.0: the grid's, as [GROUP_LIST]. */
private const val GROUP_GRID = "group-grid"


/** 1.1.0: an album row's listening trace, under its line. */
private val TRACE_WIDTH = 120.dp

/** 1.6.0: what a player's or a menu's link found: the group's key, what hides it, whether it is among the view's groups. */
private class LinkFound(val key: String, val hidden: Boolean, val unquick: Boolean, val listed: Boolean)

/** 1.6.0: the tracks "Etiketleri düzenle…" was asked for, and what was selected then ([MusicBrowser]). */
private class AskedTracks(val tracks: List<Track>, val chosen: Set<Any>)

/** 1.6.0: how the page's top stood when a group's page opened over the groups ([MusicBrowser]); plain. */
private class TopBefore {
    var over = false
    var folded = false
}

/** The key of a group list's first item that is not a group (the phone's shelf); no group's key holds a NUL. */
internal const val LEADING_ITEM = "\u0000leading"

/**
 * An album's, an artist's or a folder's menu (right click, long press): play, queue, convert; its
 * tracks' files shared together, the first one shown in its folder. 1.6.0: an album's artist too ([artist] false: on the
 * artist's own page); "Sil…" of what is in the group when it is answered ([MusicActions.deleteOf]).
 */
internal fun groupMenu(res: android.content.res.Resources, group: MusicGroup, actions: MusicActions, view: MusicView, artist: Boolean = true): List<MenuEntry> =
    tracksMenu(res, group.tracks, actions, more = if (artist) artistEntry(res, view, group) else emptyList(), delete = actions.deleting(view, group))

/** 1.6.0: "Sil…" of [group]'s tracks; null where tracks cannot be deleted. */
internal fun MusicActions.deleting(view: MusicView, group: MusicGroup): ((List<Track>) -> Unit)? =
    if (delete == null) null else ({ tracks -> deleteOf(view, group, tracks) })

/**
 * [tracks]' menu: a group's, or (Desktop Kit 1.0) the table's selection's, opened on one of the selected rows, with
 * their rating too ([rate]); the selection bar's actions as a menu. 1.6.0: without "Oynat" where the page has the button
 * ([play] false); [more] after what is done with the tracks.
 */
internal fun tracksMenu(
    res: android.content.res.Resources,
    tracks: List<Track>,
    actions: MusicActions,
    rate: Boolean = false,
    play: Boolean = true,
    more: List<MenuEntry> = emptyList(),
    delete: ((List<Track>) -> Unit)? = actions.delete,
): List<MenuEntry> {
    val share = actions.share
    val reveal = actions.reveal
    val first = tracks.firstOrNull()
    return listOfNotNull(
        if (play) MenuEntry.Item(res.getString(R.string.nag_play), { actions.play(tracks, 0) }, icon = NagIcons.Play) else null,
        MenuEntry.Item(res.getString(R.string.nag_play_next), { actions.playNext(tracks) }, icon = NagIcons.Next),
        MenuEntry.Item(res.getString(R.string.nag_add_to_queue), { actions.queue(tracks) }, icon = NagIcons.PlaylistAdd),
        actions.addToPlaylist?.let { add -> MenuEntry.Item(res.getString(R.string.nag_pl_add), { add(tracks) }, icon = NagIcons.PlaylistAdd) },
        if (rate) actions.askRating?.let { ask -> MenuEntry.Item(res.getString(R.string.nag_rate), { ask(tracks) }, icon = NagIcons.Star) } else null,
        actions.convert?.let { convert -> MenuEntry.Item(res.getString(R.string.nag_convert), { convert(tracks) }, icon = NagIcons.Convert) },
        if (first != null) actions.editTags?.let { edit -> MenuEntry.Item(res.getString(R.string.nag_tag_edit), { edit(tracks) }, icon = NagIcons.Edit) } else null,
        *more.toTypedArray(),
        if (first != null && (share != null || reveal != null)) MenuEntry.Separator else null,
        if (first != null) share?.let { MenuEntry.Item(res.getString(R.string.nag_media_share), { it(tracks) }, icon = NagIcons.Share) } else null,
        if (first != null) reveal?.let { MenuEntry.Item(res.getString(R.string.nag_media_reveal), { it(first) }, icon = NagIcons.Folder) } else null,
        // 1.3.0: last, apart: it takes the files away
        if (first != null && delete != null) MenuEntry.Separator else null,
        if (first != null && delete != null) MenuEntry.Item(res.getString(R.string.nag_delete), { delete(tracks) }, icon = NagIcons.Delete, destructive = true) else null,
    )
}

/**
 * A group's row. 1.1.0 (Ebru): an album's and an artist's start with the cover (52 dp by touch, 36 with a pointer); an
 * album's line is followed by its [ListeningTrace].
 */
@Composable
private fun GroupRow(
    group: MusicGroup,
    view: MusicView,
    selected: Boolean,
    menu: (() -> List<MenuEntry>)? = null,
    stats: Map<String, TrackStats> = emptyMap(),
    playing: String? = null,
    onOpen: () -> Unit,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    // a folder by its last name; its path in the second line
    val title = if (view == MusicView.Folders) group.title?.substringAfterLast('/') ?: groupTitle(group, view) else groupTitle(group, view)
    val covered = view == MusicView.Albums || view == MusicView.Artists
    val touch = dimens.minTarget >= 48.dp
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = dimens.minTarget.coerceAtLeast(48.dp))
                .focusRing(state, shape)
                .background(stateBackground(state, selected), shape)
                .semantics { this.selected = selected }
                .nagClickable(interaction, onOpen)
                .padding(horizontal = if (covered) 6.dp else 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (covered) {
                GroupCover(group, Modifier.size(if (touch) 52.dp else 36.dp), corner = if (touch) 6.dp else 4.dp, read = 64.dp)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    title,
                    style = NagTheme.type.bodyStrong,
                    color = if (selected) colors.onSelection else if (group.title == null) colors.textSecondary else colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    groupLine(group, view),
                    style = NagTheme.type.labelSmall,
                    color = if (selected) colors.onSelection else colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (view == MusicView.Albums) ListeningTrace(group.tracks, stats, playing, Modifier.padding(top = 4.dp).width(TRACE_WIDTH))
                }
        }
        if (menu != null) MoreButton(groups = { menu().toActionGroups() }, title = title)
    }
}

/**
 * A group's tracks, [shown] in the order the table has: its header with the way back ([onBack]), Oynat and Karıştır and
 * its own [menu] (1.6.0), then the table. [selection] is the browser's, which the inspector follows.
 */
@Composable
private fun TrackPane(
    group: MusicGroup,
    shown: List<Track>,
    state: MusicBrowserState,
    actions: MusicActions,
    showBack: Boolean,
    menu: () -> List<MenuEntry>,
    stats: Map<String, TrackStats>,
    selection: MultiSelection,
    /** A phone's shelf over the rows, scrolling away with them. */
    leading: (@Composable () -> Unit)? = null,
    /** 1.0.3: whether [leading] has something to show now ([DenseTable]'s). */
    leadingPresent: (() -> Boolean)? = null,
    /** 1.1.1: what a phone's chips cover at the list's top. */
    chipsRoom: Dp = 0.dp,
    playing: String? = null,
    /** 1.6.0: over an artist's page the way back is to the artist. */
    onBack: () -> Unit = { state.back() },
    backLabel: String = stringResource(R.string.nag_music_back),
) {
    val compact = currentWidthClass() == WidthClass.Compact
    val grouped = state.view.grouped
    val keys = remember(shown) { shown.map { it.uri } }
    LaunchedEffect(keys) { selection.retain(keys) }
    SelectionCommands(selection, keys)
    // 1.0.3 (Desktop Kit 2.3.0): on a phone the first rows arrive in turn when what the pane shows changes under it
    // (another way in); 1.0.8: each group has a pane of its own, which appears with its rows (another group chosen
    // beside the groups comes with the panes' fade, as the kit's list and detail does)
    val appear = rememberListAppear(state.view, group.key)
    // 1.0.3 (Desktop Kit 2.2): Back clears a selection being made: any by touch or in "Seç", several with a mouse
    ClearSelectionOnBack(selection, touchLayout = NagTheme.inputMode != InputMode.Pointer)
    // 1.0.8 (Desktop Kit 2.8.0): Müzik's entry tapped again: the tracks go to their top
    val tableState = rememberLazyListState()
    // 1.1.1 (the design's phone page): a phone's rows (a group's own page, or the library's tracks under the header); the
    // same list's state as the table's, so the rows keep their place as the window crosses the width
    if (compact) {
        PhoneTrackList(group, shown, state, actions, selection, tableState, leading, chipsRoom, playing, page = grouped, appear = appear)
        return
    }
    // 1.1.2 (the design's tablet page): beside the groups the pane runs from 16 dp after their divider to the page's
    // margin; over the covers, between the margins
    Column(Modifier.fillMaxSize().padding(start = if (showBack) WIDE_MARGIN - 8.dp else 16.dp, end = WIDE_MARGIN)) {
        // a group's name, line and trace, the way back over the covers, its Oynat, Karıştır and menu; S-1006: an album's
        // cover changed from its cover and its menu
        if (grouped) {
            val ready = shown.isNotEmpty()
            WideGroupHeader(
                group, state.view, stats, playing,
                onPlay = if (ready) ({ actions.play(shown, 0) }) else null,
                onShuffle = if (ready) ({ actions.play(shown.shuffled(), 0) }) else null,
                menu = menu,
                onBack = onBack.takeIf { showBack },
                backLabel = backLabel,
                onArtist = MusicLinks.artistOf(group)?.let { link -> { MusicLinks.open(link) } },
                // beside the groups the toolbar has them
                tools = { if (showBack) ColumnsIconButton(state) },
            )
        }
        if (selection.count > 1 || selection.selecting) {
            TrackSelectionBar(shown, selection, actions, Modifier.padding(horizontal = NagTheme.dimens.pagePadding, vertical = NagTheme.dimens.gapXs))
        }
        // 1.1.2 (the design): the column titles' rule under the header, none over it
        if (!grouped) HorizontalRule()
        val reducedMotion = NagTheme.motion.reduced
        OnAgain(state.tops) { if (reducedMotion) tableState.scrollToItem(0) else tableState.animateScrollToItem(0) }
        TrackTable(
            shown, state, actions, stats, selection, tableState, playing, state.columns, effectiveSort(state),
            here = if (state.view == MusicView.Albums) remember(group.key, group.tracks) { MusicLibrary.albumKeys(group) } else emptySet(),
            appear = appear,
        )
    }
}

/**
 * The table of tracks on a wide window ([rows] in their order, [columns], [sort]: the title marked as sorting them): the
 * open group's, the library's; 1.6.0: an artist's too, whose page's other parts scroll away over it ([leading]) and whose
 * albums' headings stand over their first tracks ([rowHeading]). [here]: the keys of the page it is on.
 */
@Composable
internal fun TrackTable(
    rows: List<Track>,
    state: MusicBrowserState,
    actions: MusicActions,
    stats: Map<String, TrackStats>,
    selection: MultiSelection,
    tableState: LazyListState,
    playing: String?,
    columns: List<MusicColumn>,
    sort: MusicSort?,
    here: Set<String>,
    modifier: Modifier = Modifier,
    appear: ListAppear? = null,
    leading: (@Composable () -> Unit)? = null,
    rowHeading: ((Track, Int) -> (@Composable () -> Unit)?)? = null,
) {
    // 1.6.0 (O14): the columns the window has room for beside the names; the others' choice stays, and the chooser says so
    FittedColumns(columns, modifier, keep = sort?.column) { shown ->
        SideEffect { state.noRoom = columns - shown.toSet() }
        FittedTrackTable(rows, state, actions, stats, selection, tableState, playing, shown, sort, here, appear, leading, rowHeading)
    }
}

/** [TrackTable] with the columns it has room for ([fit]). */
@Composable
private fun FittedTrackTable(
    rows: List<Track>,
    state: MusicBrowserState,
    actions: MusicActions,
    stats: Map<String, TrackStats>,
    selection: MultiSelection,
    tableState: LazyListState,
    playing: String?,
    fit: List<MusicColumn>,
    sort: MusicSort?,
    here: Set<String>,
    appear: ListAppear?,
    leading: (@Composable () -> Unit)?,
    rowHeading: ((Track, Int) -> (@Composable () -> Unit)?)?,
) {
    val pointer = NagTheme.inputMode == InputMode.Pointer
    // 1.6.0 (Y13): with large text the artist stands under the name
    val twoLines = twoLineRows()
    val columns = if (twoLines) besideName(fit) else fit
    val tableColumns = rememberMusicColumns(
        fit, stats, twoLines = twoLines, onRate = if (actions.askRating != null) ({ track, stars -> actions.rate(listOf(track), stars) }) else null,
        // 1.1.2 (the design's tablet page): an album's tracks as the design draws them
        designed = true, playing = playing?.takeIf { uri -> rows.any { it.uri == uri } },
    )
    val labels = MusicColumn.entries.associateWith { stringResource(it.label) }
    val words = rememberColumnMenuWords()
    val res = LocalContext.current.resources
    val modifiers = LocalClickModifiers.current
    val plays = rememberClickPlays()
    val keys = remember(rows) { rows.map { it.uri } }
    val columnsLabel = stringResource(R.string.nag_music_columns)
    // 1.6.0: under an artist's albums another order starts the tracks at theirs, not the page at its top; one asked for
    // from the page over them leaves the page where it is
    if (leading != null) {
        val seen = remember { arrayOf<Any?>(sort) }
        SideEffect {
            if (seen[0] != sort) {
                seen[0] = sort
                if (tableState.firstVisibleItemIndex > 0) tableState.requestScrollToItem(1)
            }
        }
    }
    DenseTable(
        columns = tableColumns,
        rows = rows,
        key = { it.uri },
        state = tableState,
        selectedKeys = selection.keys,
        sort = sort?.let { s -> columns.indexOf(s.column).takeIf { it >= 0 }?.let { TableSort(it, s.ascending) } },
        onSortChange = { s -> state.sort = MusicSort(columns[s.column], s.ascending) },
        // 1.1.5: a click plays as a tap does (Ctrl and Shift select; 1.0.3-1.1.4: a mouse's click selected), and the
        // panel beside the table shows it; Enter plays the focused row, a double click's next click starts nothing
        onRowClick = { track, index ->
            selection.trackClick(track.uri, keys, modifiers, touchLayout = !pointer, plays) { actions.play(rows, index) }
        },
        onRowDoubleClick = if (pointer && !selection.selecting) ({ track, index -> if (plays.fresh(track.uri)) actions.play(rows, index) }) else null,
        rowMenu = { track, index ->
            // on one of several selected rows, the menu is the selection's (Desktop Kit 1.0)
            if (track.uri in selection && selection.count > 1) {
                tracksMenu(res, rows.filter { it.uri in selection }, actions, rate = true)
            } else {
                actions.menu(track, play = { actions.play(rows, index) }, select = if (pointer) null else ({ selection.startSelecting(track.uri) }), here = here)
            }
        },
        rowMenuLabel = stringResource(R.string.nag_more_actions),
        // 1.0.8 (Desktop Kit 2.8.0): a mouse drags a selected row at once; from another row it draws a selection frame
        rowModifier = { track ->
            actions.rowModifier(track, atOnce = { track.uri in selection }) {
                if (track.uri in selection && selection.count > 1) rows.filter { it.uri in selection } else listOf(track)
            }
        },
        selection = selection,
        // a title's menu: the columns shown, the one clicked moved (Desktop Kit 1.0)
        headerMenu = { index -> columnMenu(state, labels, words, columns.getOrNull(index)) },
        headerMenuLabel = columnsLabel,
        // the last rows rest clear of the floating player (Desktop Kit 1.0)
        contentPadding = PaddingValues(bottom = 8.dp) + LocalShellBottomPadding.current,
        // tablet and DeX: the rows pass under a glass header; Shift+↑ and Shift+↓ grow the selection
        glassHeader = leading == null,
        onExtendSelection = { track, delta -> selection.extend(track.uri, keys, delta) },
        leading = leading,
        rowAppear = appear,
        // 1.1.2 (the design): the track that plays in bold
        rowEmphasis = playing?.let { uri -> { track: Track -> track.uri == uri } },
        order = if (leading == null) sort else null,
        rowHeading = rowHeading,
    )
}

/** The table's sort: the whole library by artist when nothing else is asked; a group plays in album order. */
internal fun effectiveSort(state: MusicBrowserState): MusicSort? =
    state.sort ?: if (state.view == MusicView.Tracks) MusicSort(MusicColumn.Artist, true) else null

/** S-808: the columns whose order the statistics decide; sorted by one, the order follows the ratings and counts. */
private val STATS_COLUMNS = setOf(MusicColumn.Rating, MusicColumn.Plays, MusicColumn.Skips, MusicColumn.LastPlayed)

/** What the column chooser's moves and reset say (Desktop Kit 1.0); 1.6.0: a column chosen but not shown for want of room. */
internal class ColumnMenuWords(val moveLeft: String, val moveRight: String, val reset: String, val noRoom: String)

@Composable
internal fun rememberColumnMenuWords(): ColumnMenuWords {
    val left = stringResource(R.string.nag_columns_move_left)
    val right = stringResource(R.string.nag_columns_move_right)
    val reset = stringResource(R.string.nag_columns_reset)
    val noRoom = stringResource(R.string.nag_music_column_no_room)
    return remember(left, right, reset, noRoom) { ColumnMenuWords(left, right, reset, noRoom) }
}

/**
 * The columns to show, each with its check; the title always. With [words] (Desktop Kit 1.0) the
 * [clicked] title's column moves left or right, and "Sütunları sıfırla" brings the table's own back.
 */
internal fun columnMenu(
    state: MusicBrowserState,
    labels: Map<MusicColumn, String>,
    words: ColumnMenuWords? = null,
    clicked: MusicColumn? = null,
): List<MenuEntry> {
    val shown = state.tableColumns
    val toggles = MusicColumn.entries.filter { it != MusicColumn.Title }.map { column ->
        val label = labels.getValue(column)
        // 1.6.0: chosen, and not in the table now: the chooser says why
        val cramped = words != null && column in state.noRoom && column in shown
        MenuEntry.Item(if (cramped && words != null) words.noRoom.format(label) else label, { state.toggle(column) }, checked = column in shown)
    }
    if (words == null) return toggles
    // 1.6.0: past the next column in sight, not past one there is no room for
    val seen = shown - state.noRoom.toSet()
    val at = clicked?.let { seen.indexOf(it) } ?: -1
    fun step(to: Int): Int = shown.indexOf(seen[to]) - shown.indexOf(clicked)
    val moves = if (clicked == null || at < 0) emptyList() else listOf(
        MenuEntry.Separator,
        MenuEntry.Item(words.moveLeft, { state.move(clicked, step(at - 1)) }, icon = NagIcons.ChevronLeft, enabled = at > 0),
        MenuEntry.Item(words.moveRight, { state.move(clicked, step(at + 1)) }, icon = NagIcons.ChevronRight, enabled = at < seen.lastIndex),
    )
    return toggles + moves + listOf(MenuEntry.Separator, MenuEntry.Item(words.reset, state::resetColumns, enabled = state.columns != MusicColumn.defaultFor(state.view)))
}
