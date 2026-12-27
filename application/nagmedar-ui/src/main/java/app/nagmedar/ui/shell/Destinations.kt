package app.nagmedar.ui.shell

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import app.nagmedar.ui.R
import app.nagmedar.ui.components.NagIcons
import org.videolan.tools.NAGMEDAR_DESTINATION_ALL_SETTINGS

enum class NavSection(@StringRes val title: Int?) {
    Library(R.string.nag_section_library),
    Sources(R.string.nag_section_sources),
    Tools(R.string.nag_section_tools),
    Footer(null),
}

/** Top-level destinations of the navigation graph, in sidebar order. 1.6.0: each has one name, [label], in every chrome and as its page's title. */
enum class Destination(
    val route: String,
    @StringRes val label: Int,
    val section: NavSection,
) {
    Music("music", R.string.nag_nav_music, NavSection.Library),
    Podcasts("podcasts", R.string.nag_nav_podcasts, NavSection.Library),
    Radio("radio", R.string.nag_nav_radio, NavSection.Library),
    Playlists("playlists", R.string.nag_nav_playlists, NavSection.Library),
    Device("device", R.string.nag_nav_device, NavSection.Sources),
    Network("network", R.string.nag_nav_network, NavSection.Sources),
    Streams("streams", R.string.nag_nav_streams, NavSection.Sources),
    Downloads("downloads", R.string.nag_nav_downloads, NavSection.Tools),

    /** 1.5.0: Walkman Sync's copy of new music onto a Walkman's card. */
    Walkman("walkman", R.string.nag_nav_walkman, NavSection.Tools),
    Settings("settings", R.string.nag_nav_settings, NavSection.Footer),
    More("more", R.string.nag_nav_more, NavSection.Footer),

    /** S-311: the search page, opened from the search button and the palette, never listed in the navigation. */
    Search("search", R.string.nag_nav_search, NavSection.Footer),

    /** S-209: about and licences, opened from Settings, never listed in the navigation. */
    About("about", R.string.nag_settings_about, NavSection.Footer),

    /** S-906: the music engine's equaliser, opened from Settings › Music and Audio › Equaliser…, never listed. */
    Equalizer("equalizer", R.string.nag_eq_title, NavSection.Footer),

    /** S-1504: the user guide, opened from Settings, the Help menu (F1) and the palette, never listed in the navigation. */
    Guide("guide", R.string.nag_guide_title, NavSection.Footer),

    /** S-1504: every keyboard shortcut as it is now (Ctrl+/), never listed in the navigation. */
    ShortcutCard("shortcut-card", R.string.nag_shortcut_card_title, NavSection.Footer),

    /** VLC's preference pages drawn by Nağmedar, opened from Settings, never listed in the navigation. */
    AllSettings(NAGMEDAR_DESTINATION_ALL_SETTINGS, R.string.nag_prefs_title, NavSection.Footer);

    val icon: ImageVector
        get() = when (this) {
            Music -> NagIcons.Music
            Podcasts -> NagIcons.Podcasts
            Radio -> NagIcons.Radio
            Playlists -> NagIcons.PlaylistAdd
            Device -> NagIcons.Device
            Network -> NagIcons.Network
            Streams -> NagIcons.Streams
            Downloads -> NagIcons.Downloads
            Walkman -> NagIcons.Headphones
            Settings -> NagIcons.Settings
            More -> NagIcons.Menu
            Search -> NagIcons.Search
            About -> NagIcons.Info
            Equalizer -> NagIcons.Equalizer
            Guide -> NagIcons.Info
            ShortcutCard -> NagIcons.Keyboard
            AllSettings -> NagIcons.Settings
        }

    /**
     * 1.6.0: the section the "Daha fazla" page lists it under: the sidebar's, but for the downloads, which are the
     * library's there (the design's tiles), and Settings, which had no section and stands with the tools.
     */
    val moreSection: NavSection
        get() = when (this) {
            Downloads -> NavSection.Library
            Settings -> NavSection.Tools
            // 1.6.0: only where the rail has no room for it
            Search -> NavSection.Tools
            else -> section
        }

    companion object {
        /** The phone's bar (1.0): Müzik · Podcastler · Radyo · ⋯, the rest in "Daha fazla". */
        val bottomBar = listOf(Music, Podcasts, Radio, More)
        /** 1.6.0: with the playlists, as the sidebar: the rail has room for the whole library. */
        val rail = listOf(Music, Podcasts, Radio, Playlists)
        val railFooter = listOf(More, Settings)
        /** 1.6.0: what the rail shows over its footer as far as the window has room, the first ones first: its tabs, then "Ara". */
        val railEntries = rail + Search
        /** Pages opened from others, never listed in the navigation. */
        val unlisted = setOf(Search, About, Equalizer, Guide, ShortcutCard, AllSettings)

        val sidebar = entries.filter { it != More && it !in unlisted }

        /** Destinations reachable through "More" when [shown] are already in the navigation chrome. */
        fun overflow(shown: Collection<Destination>) = entries.filter { it != More && it !in unlisted && it !in shown }

        /** The page of [route]; Music, the start page, for none (or a page of an earlier version). */
        fun fromRoute(route: String?): Destination = entries.firstOrNull { it.route == route } ?: Music
    }
}
