package app.nagmedar.ui

import app.nagmedar.ui.shell.SidebarBrand
import app.nagmedar.ui.music.EbruInks
import app.nagmedar.ui.music.BandMark
import app.nagmedar.ui.music.largeText
import app.nagmedar.ui.music.twoLineRows
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import app.nagmedar.ui.components.ColumnWidth
import app.nagmedar.ui.components.DenseTable
import app.nagmedar.ui.components.MenuBarMenus
import app.nagmedar.ui.components.MenuBarState
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.TableColumn
import app.nagmedar.ui.components.TableSort
import app.nagmedar.ui.input.menuBarSpecs
import app.nagmedar.ui.library.currentLocale
import app.nagmedar.ui.playback.Artwork
import app.nagmedar.ui.playback.CompactTransportBar
import app.nagmedar.ui.playback.MiniPlayer
import app.nagmedar.ui.playback.PlayerBarActions
import app.nagmedar.ui.playback.PlayerBarInfo
import app.nagmedar.ui.playback.TransportBar
import app.nagmedar.ui.screens.MoreActionGroup
import app.nagmedar.ui.screens.MoreScreen
import app.nagmedar.ui.screens.PageHeader
import app.nagmedar.ui.shell.CaptionBar
import app.nagmedar.ui.shell.ChromeGlass
import app.nagmedar.ui.shell.Destination
import app.nagmedar.ui.shell.LocalFloatingPlayer
import app.nagmedar.ui.shell.LocalNavKind
import app.nagmedar.ui.shell.NagmedarShell
import app.nagmedar.ui.shell.NavIconBadges
import app.nagmedar.ui.shell.NavKind
import app.nagmedar.ui.shell.NavRules
import app.nagmedar.ui.shell.ShellNavigator
import app.nagmedar.ui.shell.UnderShellBars
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.clearOfSideSheet
import app.nagmedar.ui.theme.NagTheme

/** Sample rows for screenshots and layout tests (the medialibrary is native and not available in JVM tests). */
data class SampleTrack(val title: String, val artist: String, val duration: String)

val sampleTracks = listOf(
    SampleTrack("Sabaha Kadar", "Ada Karan", "4:18"),
    SampleTrack("Gece Yolcusu", "Cemre Kaya", "4:14"),
    SampleTrack("Neva Kâr", "Kadri Erdem", "8:18"),
    SampleTrack("Yağmur", "Cemre Kaya", "3:51"),
    SampleTrack("Liman Işıkları", "Deniz Aral", "5:02"),
    SampleTrack("Tuz ve Kül", "Ada Karan", "3:47"),
    SampleTrack("Uzak Sinyal", "Kuzey Ekibi", "6:20"),
    SampleTrack("Cam Şehir", "Deniz Aral", "4:39"),
)

/** The real shell with sample screens and a sample transport bar. */
@Composable
fun TestShell(
    widthClass: WidthClass,
    startDestination: Destination = Destination.Music,
    sidebarCollapsed: Boolean = false,
    menuBar: MenuBarState? = null,
    /** "Sıradaki" open (S-310): its button lit, the panel in [overlay]. */
    queueOpen: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
    /** A desktop window's caption bar (S-306). */
    caption: CaptionBar? = null,
    /** What the bars show (S-1302: casting). */
    playerInfo: PlayerBarInfo = samplePlayerInfo,
    /** Desktop Kit 1.0: the player bar floats over a tablet's and a desktop window's content, as in the app. */
    floatingPlayer: Boolean = false,
    /** Another player in the bars' place (Desktop Kit 1.0: the phone's expandable player); null: the sample bars. */
    player: (@Composable (NavKind) -> Unit)? = null,
    /** The "Daha fazla" page's own groups after the pages (the app's "Oynatma"). */
    moreActions: List<MoreActionGroup> = emptyList(),
    /** Glass menus and sheets, as Desktop Kit 1.0 drew them; the app's are solid (1.0.1). */
    glass: Boolean = false,
    /** 1.0.3: the phone's bottom chrome on the shell's one glass, as the app draws it ([ChromeGlass.Product], the user's B). */
    chromeGlass: ChromeGlass = ChromeGlass.Product,
    /** 1.0.8: a count or a dot on the navigation's icons. */
    iconBadges: NavIconBadges = emptyMap(),
    /** 1.1.1: the pages that draw their own top on a phone, as the app's Müzik (none for the sample pages). */
    ownTop: (Destination) -> Boolean = { false },
    onSearch: () -> Unit = {},
    screen: @Composable (Destination, ShellNavigator) -> Unit = { destination, navigator -> SampleScreen(destination, navigator, moreActions) },
) {
    val res = LocalContext.current.resources
    val navController = rememberNavController()
    val navigator = remember(navController) { ShellNavigator(navController) }
    // the start page reached as a person reaches it (1.0.1): a page through the tab it is opened from, so the
    // right tab is lit and the back arrow shows
    LaunchedEffect(startDestination) {
        if (startDestination != Destination.Music) wayTo(startDestination, navigator.navKind).forEach(navigator::navigate)
    }
    NagmedarShell(
        widthClass = widthClass,
        sidebarCollapsed = sidebarCollapsed,
        onSidebarCollapsedChange = {},
        // sample counts; the podcasts' "new" is the sample's own word (S-1501: the screens in English too)
        badges = mapOf(
            Destination.Music to "4 812",
            Destination.Podcasts to if (currentLocale().language == "tr") "4 yeni" else "4 new",
        ),
        onSearch = onSearch,
        menus = {
            // the app's menus, from the shortcut table (S-302)
            val res = LocalContext.current.resources
            val specs = remember(res) { menuBarSpecs(res, {}, { true }) }
            if (menuBar != null) MenuBarMenus(specs, menuBar) else MenuBarMenus(specs)
        },
        // 1.0.8: the same menus behind the rail top bar's "≡" (with a pointer), as the app has them
        menuSpecs = { menuBarSpecs(res, {}, { true }) },
        iconBadges = iconBadges,
        player = player ?: { kind -> SamplePlayerBar(kind, info = playerInfo, queueOpen = queueOpen) },
        navController = navController,
        navigator = navigator,
        overlay = overlay,
        caption = caption,
        // a page with its own top (1.1.1: Müzik; 1.1.3: Radyo, Podcastler) as the app lays it out: under the bars, from the
        // window's top on a phone
        screen = { destination, shellNavigator ->
            if (ownTop(destination)) {
                UnderShellBars(ownTop = LocalNavKind.current == NavKind.BottomBar) { screen(destination, shellNavigator) }
            } else {
                screen(destination, shellNavigator)
            }
        },
        floatingPlayer = floatingPlayer,
        glass = glass,
        chromeGlass = chromeGlass,
        ownTop = ownTop,
        // 1.1.2 (the design's tablet page): the sidebar's brand by touch as the app's, in the bozkır's inks
        sidebarBrand = { collapsed -> SidebarBrand(collapsed) { BandMark(EbruInks.Default, Modifier.size(22.dp), ring = 2.dp) } },
    )
}

/** 1.1.3: the app's pages with the ebru top, which have no top bar on a phone (NagmedarApp's OwnTop). */
val AppOwnTop: (Destination) -> Boolean = { it == Destination.Music || it == Destination.Radio || it == Destination.Podcasts }

/**
 * The pages a person goes through to [destination] in a window of [kind]: a tab at once; Settings' pages
 * through Settings (itself through "⋯" on a phone); the other pages "⋯" lists through "⋯"; the search page
 * and the equaliser on a desktop from where the window is.
 */
fun wayTo(destination: Destination, kind: NavKind): List<Destination> {
    val more = if (NavRules.isTab(Destination.More, kind)) listOf(Destination.More) else emptyList()
    return when {
        NavRules.isTab(destination, kind) || destination == Destination.Search -> listOf(destination)
        destination in NavRules.fullPages -> (if (NavRules.isTab(Destination.Settings, kind)) emptyList() else more) +
            listOf(Destination.Settings, destination).distinct()
        else -> more + destination
    }
}

/** A sample page of [destination]; "Daha fazla" is the real page, its rows opening pages through [navigator]. */
@Composable
fun SampleScreen(destination: Destination, navigator: ShellNavigator? = null, moreActions: List<MoreActionGroup> = emptyList()) {
    when (destination) {
        Destination.More -> MoreScreen(
            destinations = NavRules.overflow(LocalNavKind.current, navigator?.railShown ?: Destination.railEntries),
            onSelect = { navigator?.open(it) },
            actions = moreActions,
        )
        // 1.6.0: clear of "Sıradaki" beside it, as the app's
        Destination.Music -> Column(Modifier.fillMaxSize().clearOfSideSheet()) {
            PageHeader(title = stringResource(R.string.nag_nav_music), subtitle = pluralStringResource(R.plurals.nag_tracks_count, 4812, 4812)) {
                NagIconButton(NagIcons.Grid, stringResource(R.string.nag_view_grid), {})
                NagIconButton(NagIcons.ListView, stringResource(R.string.nag_view_list), {}, selected = true)
            }
            // 1.6.0: as the library's: the artist under the name on a phone and with large text
            val twoLines = twoLineRows()
            DenseTable(
                columns = listOfNotNull(
                    TableColumn<SampleTrack>(
                        stringResource(R.string.nag_column_title), ColumnWidth.Weight(1f),
                        under = if (twoLines) ({ it.artist }) else null, lines = if (largeText()) 2 else 1,
                    ) { it.title },
                    if (twoLines) null else TableColumn<SampleTrack>(stringResource(R.string.nag_column_artist), ColumnWidth.Fixed(140.dp)) { it.artist },
                    TableColumn<SampleTrack>(stringResource(R.string.nag_column_duration), ColumnWidth.Fixed(90.dp), alignEnd = true, mono = true) { it.duration },
                ),
                rows = sampleTracks,
                key = { it.title },
                selectedKey = "Sabaha Kadar",
                sort = TableSort(0, true),
                onSortChange = {},
                onRowClick = { _, _ -> },
            )
        }
        else -> Column(Modifier.fillMaxSize()) { PageHeader(title = stringResource(destination.label)) }
    }
}

/** What the sample bars play. */
val samplePlayerInfo = PlayerBarInfo(
    title = "Sabaha Kadar",
    subtitle = "Ada Karan · Gece Mavisi",
    isVideo = false,
    playing = true,
    lengthMs = 258_000,
    format = "FLAC 24/96",
    volume = 70,
)

/** Player actions that do nothing: the shell's screenshots only show the bars. */
object NoPlayerActions : PlayerBarActions {
    override fun openPlayer() = Unit

    override fun togglePlayPause() = Unit

    override fun previous() = Unit

    override fun next() = Unit

    override fun seekTo(fraction: Float) = Unit

    override fun stop() = Unit

    override fun shuffle() = Unit

    override fun cycleRepeat() = Unit

    override fun setVolume(volume: Int) = Unit
}

/** The real player bars (S-304) with [samplePlayerInfo], 42 % played; on a phone the tablet's bar laid out for it (1.0.2). */
@Composable
fun SamplePlayerBar(kind: NavKind, info: PlayerBarInfo = samplePlayerInfo, actions: PlayerBarActions = NoPlayerActions, queueOpen: Boolean = false) {
    val artwork: @Composable (Dp) -> Unit = { size -> Artwork(media = null, size = size, video = info.isVideo) }
    // in the shell's floating bar, as the app's bars are
    val transparent = LocalFloatingPlayer.current
    when (kind) {
        NavKind.Sidebar -> TransportBar(info, { 0.42f }, actions, artwork, queueOpen = queueOpen, transparent = transparent)
        NavKind.BottomBar -> CompactTransportBar(info, { 0.42f }, actions, artwork)
        NavKind.Rail -> MiniPlayer(info, { 0.42f }, actions, artwork, queueOpen = queueOpen, transparent = transparent)
    }
}
