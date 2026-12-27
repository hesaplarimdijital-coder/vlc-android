package app.nagmedar.ui.shell

import org.junit.Assert.assertEquals
import org.junit.Test

class WidthClassTest {

    @Test
    fun thresholds() {
        assertEquals(WidthClass.Compact, WidthClass.fromWidth(411f))
        assertEquals(WidthClass.Compact, WidthClass.fromWidth(599.9f))
        assertEquals(WidthClass.Medium, WidthClass.fromWidth(600f))
        assertEquals(WidthClass.Expanded, WidthClass.fromWidth(840f))
        assertEquals(WidthClass.Large, WidthClass.fromWidth(1200f))
        assertEquals(WidthClass.ExtraLarge, WidthClass.fromWidth(1600f))
        assertEquals(WidthClass.ExtraLarge, WidthClass.fromWidth(2960f))
    }

    @Test
    fun navigationChrome() {
        assertEquals(NavKind.BottomBar, NavKind.forWidth(WidthClass.Compact))
        assertEquals(NavKind.Rail, NavKind.forWidth(WidthClass.Medium))
        assertEquals(NavKind.Rail, NavKind.forWidth(WidthClass.Expanded))
        assertEquals(NavKind.Sidebar, NavKind.forWidth(WidthClass.Large))
        assertEquals(NavKind.Sidebar, NavKind.forWidth(WidthClass.ExtraLarge))
    }

    @Test
    fun thePhonesBarIsMusicPodcastsRadioAndMore() {
        assertEquals(listOf(Destination.Music, Destination.Podcasts, Destination.Radio, Destination.More), Destination.bottomBar)
        // Music is the start page, and the page of a route no more there (0.5's "home", "movies")
        assertEquals(Destination.Music, Destination.fromRoute(null))
        assertEquals(Destination.Music, Destination.fromRoute("home"))
        assertEquals(Destination.Music, Destination.fromRoute("movies"))
    }

    /** 1.6.0: a page is asked for by its route (a shortcut, a window saved by 1.5.0): the routes stay what they were. */
    @Test
    fun theRoutesOf150StillOpenTheirPages() {
        val routes = listOf(
            "music", "podcasts", "radio", "playlists", "device", "network", "streams", "downloads", "walkman", "settings", "more",
            "search", "about", "equalizer", "guide", "shortcut-card",
        )
        routes.forEach { assertEquals(it, Destination.fromRoute(it).route) }
    }

    /** 1.6.0: the rail has the sidebar's library; "Daha fazla" groups the rest as the sidebar does, Settings with the tools. */
    @Test
    fun theRailHasTheWholeLibraryAndMoreTheRest() {
        assertEquals(Destination.sidebar.filter { it.section == NavSection.Library }, Destination.rail)
        val more = Destination.overflow(Destination.bottomBar).groupBy { it.moreSection }
        assertEquals(listOf(Destination.Playlists), more[NavSection.Library])
        assertEquals(listOf(Destination.Device, Destination.Network, Destination.Streams), more[NavSection.Sources])
        assertEquals(listOf(Destination.Downloads, Destination.Walkman, Destination.Settings), more[NavSection.Tools])
    }

    /** 1.6.0 (O10): one arrangement on every device: a page stands under the sidebar's caption on "Daha fazla" too. */
    @Test
    fun moreListsAPageWhereTheSidebarDoes() {
        Destination.sidebar.filter { it.section != NavSection.Footer }.forEach { assertEquals(it.name, it.section, it.moreSection) }
    }

    @Test
    fun everyDestinationIsReachableFromEveryChrome() {
        val chromes = mapOf(
            NavKind.BottomBar to Destination.bottomBar,
            NavKind.Rail to Destination.rail + Destination.railFooter,
            NavKind.Sidebar to Destination.sidebar,
        )
        for ((kind, shown) in chromes) {
            val reachable = shown.toSet() + if (Destination.More in shown) Destination.overflow(shown).toSet() else emptySet()
            // the search page opens from the search button and the palette, about from Settings and the palette
            val missing = Destination.entries.filter { it != Destination.More && it !in Destination.unlisted && it !in reachable }
            assertEquals("$kind misses $missing", emptyList<Destination>(), missing)
        }
    }
}
