package app.nagmedar.ui.podcast

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.R
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * S-1101, S-1102: the Podcasts screen answers the person: Enter searches, an episode plays, and the "add by address"
 * window checks what is typed. 1.6.0: a result opens its show's page, subscribed to or not; Keşfet lists the popular
 * shows; the page's one row of buttons.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
class PodcastScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()
    private var model by mutableStateOf(PodcastSamples.model())

    /** The window shows the feed being read once the address is sent, as the controller's does. */
    private var readsOnSubmit = false

    private val actions = PodcastActions(
        onQueryChange = { calls += "query:$it" },
        onSearch = { calls += "search" },
        onClearSearch = { calls += "clear" },
        onSubscribe = { calls += "subscribe:${it.title}" },
        onOpen = { calls += "open:$it" },
        onOpenShow = { calls += "show:${it.title}" },
        onTab = { calls += "tab:$it" },
        onCountry = { calls += "country:$it" },
        onCategory = { calls += "category:$it" },
        onRetryChart = { calls += "chart" },
        onTogglePlay = { _: PodcastFeed, episode: PodcastEpisode -> calls += "toggle:${episode.title}" },
        onShowSettings = { calls += "settings:$it" },
        onCopy = { calls += "copy:$it" },
        onRefreshShow = { calls += "again:$it" },
        onUnsubscribe = { calls += "unsubscribe:$it" },
        onEpisodeFilter = {
            calls += "filter:$it"
            narrow { view -> view.copy(filter = it) }
        },
        onEpisodeOrder = {
            calls += "oldest:$it"
            narrow { view -> view.copy(oldestFirst = it) }
        },
        onEpisodeQuery = {
            calls += "find:$it"
            narrow { view -> view.copy(query = it) }
        },
        onOpenShelved = { feedId, id -> calls += "shelved:$feedId:$id" },
        onOpenEpisode = { calls += "open-episode:$it" },
        onSetPlayed = { id, played -> calls += "played:$id:$played" },
        onAdd = { calls += "add" },
        onAddSubmit = {
            calls += "submit:$it"
            if (readsOnSubmit) model = PodcastSamples.model(add = AddUi(it, working = true))
        },
        onAddDismiss = { calls += "dismiss" },
        onImport = { calls += "import" },
        onClosePage = { calls += "close" },
    )

    /** The open page listed otherwise, as the controller does it. */
    private fun narrow(change: (EpisodeView) -> EpisodeView) {
        val page = model.page!!
        val view = change(page.view)
        model = model.copy(page = page.copy(view = view, listing = EpisodeListing.of(page.episodes!!, view)))
    }

    private fun show(input: InputMode = InputMode.Pointer, onSearch: (() -> Unit)? = null) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Light, inputMode = input) { PodcastsContent(model, actions, onSearch = onSearch) }
        }
    }

    /** 1.6.0: one search field on a tablet's page, its own: none of the app's over the band. */
    @Test @Config(qualifiers = "tr-w1280dp-h900dp-mdpi")
    fun aTabletsPageHasOneSearchField() {
        show(InputMode.Touch, onSearch = { calls += "elsewhere" })
        compose.onNodeWithTag("podcast-search").assertExists()
        compose.onNodeWithTag("music-search").assertDoesNotExist()
    }

    private val results = PodcastSamples.hits

    private fun found() = PodcastSamples.model(
        query = "gece",
        search = SearchUi.Found("gece", results),
        subscribing = mapOf(
            FeedUrl.key(results[2].feedUrl) to SubscribeUi.Working,
            FeedUrl.key(results[3].feedUrl) to SubscribeUi.Failed(FeedFailure.Invalid(InvalidReason.NotFeed)),
        ),
    )

    @Test
    fun aResultOpensItsShowAndItsPlusSubscribes() {
        model = found()
        show()
        // "Gece Yayını" is a subscription already; the others offer "Abone ol", one is being added, one failed
        compose.onAllNodesWithTag("podcast-result").assertCountEquals(results.size)
        compose.onAllNodesWithTag("podcast-subscribed", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithTag("podcast-subscribe-working").assertCountEquals(1)
        compose.onAllNodesWithTag("podcast-subscribe").assertCountEquals(3)
        compose.onNodeWithContentDescription("Abone ol: Gece Kuşları").performClick()
        assertEquals(listOf("subscribe:Gece Kuşları"), calls)
        // 1.6.0 (the owner: "podcaste abone olmadan bölümleri göremiyorum"): the row itself subscribes to nothing
        calls.clear()
        repeat(2) { compose.onAllNodesWithTag("podcast-result")[it].performClick() }
        assertEquals(listOf("show:Gece Yayını", "show:Gece Kuşları"), calls)
    }

    @Test
    fun aRefusedFeedShowsItsReason() {
        model = found()
        show()
        compose.onNodeWithTag("podcast-result-warning", useUnmergedTree = true).assertExists()
        compose.onNode(hasTestTag("podcast-result-warning") and hasText(compose.activity.getString(app.nagmedar.ui.R.string.nag_pod_fail_not_feed)), useUnmergedTree = true).assertExists()
    }

    @Test
    fun enterSearches() {
        show()
        compose.onNodeWithTag("podcast-search").performTextInput("gece")
        compose.onNodeWithTag("podcast-search").performKeyInput { pressKey(Key.Enter) }
        assertEquals(listOf("query:gece", "search"), calls)
    }

    @Test
    fun theSubscriptionsAreCoversWithTheirNewEpisodes() {
        show()
        compose.onAllNodesWithTag("podcast-tile").assertCountEquals(PodcastSamples.summaries.size)
        // two subscriptions have new episodes
        compose.onAllNodesWithTag("podcast-new", useUnmergedTree = true).assertCountEquals(2)
        compose.onAllNodesWithTag("podcast-tile")[0].performClick()
        assertEquals(listOf("open:${PodcastSamples.summaries[0].feed.id}"), calls)
    }

    private fun text(id: Int): String = compose.activity.getString(id)

    @Test
    fun theMenuHasTheAddressTheFilesAndTheView() {
        show()
        compose.onNodeWithTag("podcast-more").performClick()
        compose.onNodeWithText(text(R.string.nag_pod_add)).performClick()
        assertEquals(listOf("add"), calls)
        compose.onNodeWithTag("podcast-more").performClick()
        compose.onNodeWithText(text(R.string.nag_pod_menu_import)).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_menu_export)).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_view_list)).performClick()
        compose.onAllNodesWithTag("podcast-row").assertCountEquals(PodcastSamples.summaries.size)
        // the view is the subscriptions': Keşfet has none to choose
        model = PodcastSamples.model(tab = PodcastTab.Discover)
        compose.onNodeWithTag("podcast-more").performClick()
        compose.onNodeWithText(text(R.string.nag_pod_view_grid)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.nag_pod_menu_import)).assertExists()
    }

    // ------------------------------------------------------------ 1.6.0: Keşfet

    @Test
    fun withNoSubscriptionThePopularShowsAreThere() {
        model = PodcastSamples.model(subscriptions = emptyList())
        show()
        compose.onNodeWithTag("podcast-chart").assertExists()
        compose.onNode(hasText(text(R.string.nag_pod_tab_discover)) and hasClickAction()).assertIsSelected()
        compose.onNode(hasText(text(R.string.nag_pod_tab_subscriptions)) and hasClickAction()).performClick()
        assertEquals(listOf("tab:Subscriptions"), calls)
        // chosen all the same, the subscriptions say there are none, and offer the way back
        model = PodcastSamples.model(subscriptions = emptyList(), tab = PodcastTab.Subscriptions)
        compose.onNodeWithText(text(R.string.nag_pod_empty_title)).assertExists()
        calls.clear()
        compose.onAllNodes(hasText(text(R.string.nag_pod_tab_discover)) and hasClickAction())[1].performClick()
        assertEquals(listOf("tab:Discover"), calls)
    }

    @Test
    fun thePopularShowsOpenAndSayWhichAreSubscribedTo() {
        model = PodcastSamples.model(tab = PodcastTab.Discover)
        show()
        compose.onAllNodesWithTag("podcast-chart-tile")[0].performClick()
        assertEquals(listOf("show:Gece Kuşları"), calls)
        compose.onNode(hasTestTag("podcast-chart-tile") and hasText("Gece Yayını") and hasText(text(R.string.nag_pod_subscribed))).assertExists()
        compose.onNode(hasTestTag("podcast-chart-tile") and hasText("Zihin Haritası") and hasText(text(R.string.nag_pod_subscribed))).assertDoesNotExist()
    }

    /** Asked for from a cover's menu, a subscription says on the cover how it goes, and why it could not be. */
    @Test
    fun aCoverSaysHowItsSubscriptionGoes() {
        fun chart(state: SubscribeUi?) = PodcastSamples.model(
            tab = PodcastTab.Discover,
            subscribing = if (state == null) emptyMap() else mapOf(FeedUrl.key(PodcastSamples.popular[0].hit.feedUrl) to state),
        )
        model = chart(null)
        show()
        val cover = compose.onAllNodesWithTag("podcast-chart-tile")[0]
        cover.performMouseInput { rightClick() }
        compose.onNodeWithText(text(R.string.nag_pod_subscribe)).performClick()
        assertEquals(listOf("subscribe:Gece Kuşları"), calls)
        model = chart(SubscribeUi.Working)
        compose.onNode(hasTestTag("podcast-chart-tile") and hasText("Gece Kuşları") and hasText(text(R.string.nag_pod_adding))).assertExists()
        model = chart(SubscribeUi.Failed(FeedFailure.Server(404)))
        compose.onNode(hasTestTag("podcast-chart-tile") and hasText("Gece Kuşları") and hasText(text(R.string.nag_pod_fail_gone))).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_adding)).assertDoesNotExist()
        // one there is by now a subscription of says that alone
        model = chart(null).copy(subscribing = mapOf(FeedUrl.key(PodcastSamples.gece.feedUrl) to SubscribeUi.Failed(FeedFailure.Offline())))
        compose.onNodeWithText(text(R.string.nag_pod_fail_offline)).assertDoesNotExist()
    }

    @Test
    fun theChipsAreTheCategoriesWithSomeShows() {
        model = PodcastSamples.model(tab = PodcastTab.Discover)
        show()
        // five shows and more: society, education, comedy; the one of the news is no list
        compose.onNodeWithText(text(R.string.nag_auto_genre_society)).assertExists()
        compose.onNodeWithText(text(R.string.nag_auto_genre_news)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.nag_auto_genre_comedy)).performClick()
        assertEquals(listOf("category:${ApplePodcasts.COMEDY}"), calls)
        model = PodcastSamples.model(tab = PodcastTab.Discover, discover = PodcastSamples.discover(category = ApplePodcasts.COMEDY))
        compose.onNodeWithText("Gece Kuşları").assertDoesNotExist()
        // counted among its own
        compose.onNode(hasTestTag("podcast-chart-tile") and hasText("Gece Yayını") and hasText("1")).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_popular_all)).performClick()
        assertEquals("category:null", calls.last())
    }

    /** 1.6.0: the list beside an open show has no room for all of it on one line: the chips have theirs, as on a phone. */
    @Test @Config(qualifiers = "tr-w924dp-h1480dp-mdpi")
    fun besideAShowTheChipsHaveALineOfTheirOwn() {
        fun top(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        model = PodcastSamples.model(tab = PodcastTab.Discover, page = PodcastSamples.preview())
        show(InputMode.Touch)
        assertTrue("under each other: ${top("podcast-categories")}, ${top("podcast-country")}", top("podcast-categories").bottom <= top("podcast-country").top)
        compose.onNodeWithText(text(R.string.nag_auto_genre_comedy)).assertIsDisplayed()
        model = PodcastSamples.model(tab = PodcastTab.Discover)
        compose.waitForIdle()
        assertTrue("on one", top("podcast-categories").bottom > top("podcast-country").top)
    }

    /** Where the name leaves the count no room, the count is on a line of its own, whole; where both fit they share one. */
    @Test
    fun theEpisodesAreCountedWholeHoweverLongTheName() {
        val shows = PodcastSamples.summaries
        val long = shows[0].let { it.copy(feed = it.feed.copy(author = "Bilim ve Teknoloji Yayıncıları Derneği"), episodeCount = 1480) }
        model = PodcastSamples.model(subscriptions = listOf(long, shows.first { it.feed.id == PodcastSamples.gece.id }))
        show()
        val tile = compose.onAllNodesWithTag("podcast-tile")[0].fetchSemanticsNode().boundsInRoot
        val author = compose.onNodeWithTag("podcast-author", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val count = compose.onNodeWithTag("podcast-count", useUnmergedTree = true).assertTextEquals("1480 bölüm").fetchSemanticsNode().boundsInRoot
        assertTrue("under the name: $author, $count", count.top >= author.bottom)
        assertTrue("with room to spare: $count in $tile", count.right < tile.right - 6)
        compose.onNodeWithText("Gece Ekibi · 42 bölüm", useUnmergedTree = true).assertExists()
    }

    /** The owner's phone, in English: a subscription's row with "new" at its end, the search's hint, the page's buttons. */
    @Test @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun nothingIsCutOnTheOwnersPhoneInEnglish() {
        show(InputMode.Touch)
        val whole = compose.onAllNodesWithText("Gece Ekibi · 42 episodes", useUnmergedTree = true).fetchSemanticsNodes().size
        val under = compose.onAllNodes(hasTestTag("podcast-count") and hasText("42 episodes"), useUnmergedTree = true).fetchSemanticsNodes().size
        assertEquals("on one line whole, or under the name", 1, whole + under)
        compose.onNodeWithText("Search podcasts", useUnmergedTree = true).assertExists()
        // with no room beside each other the main button is the first
        model = PodcastSamples.model(page = PodcastSamples.page)
        compose.waitForIdle()
        fun place(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        assertTrue(place("podcast-page-play").bottom <= place("podcast-page-subscribed").top)
    }

    /** "14. bölüm" stays together where the line ends. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun anEpisodesNumberIsNotPartedFromItsWord() {
        model = PodcastSamples.model(page = PodcastSamples.page).copy(episodeId = 10, episode = PodcastSamples.episodePage())
        show(InputMode.Touch)
        compose.onNode(hasTestTag("episode-meta") and hasText("14.\u00A0bölüm", substring = true), useUnmergedTree = true).assertExists()
    }

    /** The owner's phone with One UI's largest letters: the hint is the short one, whole; the field's name says it all. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi", fontScale = 1.5f)
    fun theSearchsHintIsNotCut() {
        show(InputMode.Touch)
        compose.onNodeWithText(text(R.string.nag_sc_podcast_search), useUnmergedTree = true).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_search_placeholder), useUnmergedTree = true).assertDoesNotExist()
        compose.onNode(hasTestTag("podcast-search") and hasContentDescription(text(R.string.nag_pod_search_placeholder))).assertExists()
    }

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun theSearchsHintIsWholeWhereItFits() {
        show(InputMode.Touch)
        compose.onNodeWithText(text(R.string.nag_pod_search_placeholder), useUnmergedTree = true).assertExists()
    }

    /** 1.6.0: on the owner's phone every setting's control ends its line; what "Kapanışı atla" does is behind its ⓘ. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun aShowsSettingsHaveTheirControlsAtTheEnd() {
        var feed by mutableStateOf(PodcastSamples.gece)
        compose.setContent { NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) { ShowSettingsSurface(feed, actions) } }
        fun place(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        fun auto() = compose.onNodeWithText(text(R.string.nag_pod_set_auto)).fetchSemanticsNode().boundsInRoot
        assertEquals("ends where the one above does", place("podcast-set-notify").right, place("podcast-set-auto").right, 1f)
        assertTrue("on its line", place("podcast-set-auto").top < auto().bottom && place("podcast-set-auto").left >= auto().right)
        compose.onNodeWithTag("podcast-set-auto-count").assertDoesNotExist()
        // on, how many is under it, at the end as well
        feed = feed.copy(autoDownload = true)
        compose.waitForIdle()
        assertEquals(place("podcast-set-notify").right, place("podcast-set-auto").right, 1f)
        assertTrue(place("podcast-set-auto-count").top >= place("podcast-set-auto").bottom)
        compose.onNodeWithText(text(R.string.nag_pod_set_outro_hint)).assertDoesNotExist()
        compose.onNodeWithContentDescription(compose.activity.getString(R.string.nag_explain, text(R.string.nag_pod_set_outro))).performClick()
        compose.onNodeWithText(text(R.string.nag_pod_set_outro_hint)).assertExists()
    }

    @Test
    fun theCountryIsShownAndChosenFromAList() {
        model = PodcastSamples.model(tab = PodcastTab.Discover)
        show()
        compose.onNodeWithContentDescription("Ülke: Türkiye").performClick()
        compose.onNodeWithText("Almanya").performClick()
        assertEquals(listOf("country:de"), calls)
    }

    @Test
    fun aListThatCouldNotBeReadSaysWhy() {
        model = PodcastSamples.model(tab = PodcastTab.Discover, discover = PodcastSamples.discover(chart = ChartUi.Failed(SearchFailure.Offline)))
        show()
        compose.onNodeWithText(text(R.string.nag_pod_discover_failed)).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_retry)).performClick()
        assertEquals(listOf("chart"), calls)
        // another country can be asked for meanwhile
        compose.onNodeWithTag("podcast-country").assertExists()
    }

    // ------------------------------------------------------------ a show's page

    @Test
    fun aPodcastPlaysItsEpisodes() {
        model = PodcastSamples.model(page = PodcastSamples.page)
        show()
        compose.onAllNodesWithTag("podcast-episode").assertCountEquals(PodcastSamples.episodes.size)
        // three are new, two listened to; 1.6.0: a new one has its dot and no "Yeni" beside it
        compose.onAllNodesWithTag("podcast-episode-new", useUnmergedTree = true).assertCountEquals(3)
        compose.onAllNodesWithContentDescription(text(R.string.nag_pod_played), useUnmergedTree = true).assertCountEquals(2)
        compose.onNodeWithText(text(R.string.nag_pod_new_badge)).assertDoesNotExist()
        compose.onNodeWithText("11 Eki · 1 sa 2 dk", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithTag("podcast-play")[0].performClick()
        compose.onAllNodesWithTag("podcast-episode")[1].performClick()
        // a tap on the row opens the episode's page; playing is the play button's
        assertEquals(listOf("toggle:Üçüncü gece: Neva Kâr", "open-episode:9"), calls)
    }

    @Test
    fun aHalfHeardEpisodeSaysWhatIsLeftAndHasNoDot() {
        model = PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, PodcastSamples.begun))
        show()
        // 74:03 long, left at 12:40
        compose.onNodeWithText("1 sa 2 dk kaldı", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithTag("podcast-heard", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithTag("podcast-episode-new", useUnmergedTree = true).assertCountEquals(2)
    }

    /** Heard to its end by a version before, which took its mark away again: a row as any other played one's. */
    @Test
    fun oneHeardToItsEndHasTheTick() {
        val first = PodcastSamples.episodes[0]
        val old = listOf(first.copy(positionMs = first.durationMs * 97 / 100)) + PodcastSamples.episodes.drop(1)
        model = PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, old))
        show()
        compose.onAllNodesWithContentDescription(text(R.string.nag_pod_played), useUnmergedTree = true).assertCountEquals(3)
        compose.onNodeWithText("11 Eki · 1 sa 2 dk", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("dk kaldı", substring = true, useUnmergedTree = true).assertDoesNotExist()
        compose.onAllNodesWithTag("podcast-episode")[0].performMouseInput { rightClick() }
        compose.onNodeWithText(text(R.string.nag_pod_mark_unplayed)).performClick()
        assertEquals(listOf("played:10:false"), calls)
    }

    @Test
    fun theRowThatPlaysPausesAndTheOneThatOpensWaits() {
        model = PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, PodcastSamples.begun, playing = PagePlaying(8, playing = true)))
        show()
        val pause = text(R.string.nag_pod_ep_pause)
        compose.onAllNodes(hasTestTag("podcast-play") and hasContentDescription(pause)).assertCountEquals(1)
        compose.onNode(hasTestTag("podcast-play") and hasContentDescription(pause)).performClick()
        assertEquals(listOf("toggle:Gece yarısı sohbeti: bir bestenin doğuşu"), calls)
        // paused, it goes on; the others start
        model = PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, PodcastSamples.begun, playing = PagePlaying(8, playing = false, positionMs = 90_000, lengthMs = 48 * 60_000L + 3_000)))
        compose.onNode(hasTestTag("podcast-play") and hasContentDescription("Devam et · 1:30")).assertExists()
        compose.onNodeWithText("47 dk kaldı", useUnmergedTree = true).assertExists()
        // pressed, the player opening it
        model = PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, PodcastSamples.begun, startingId = 10))
        compose.onAllNodesWithTag("podcast-play")[0].assertIsNotEnabled()
        compose.onAllNodesWithTag("podcast-play")[1].assertIsEnabled()
    }

    // ------------------------------------------------------------ 1.6.0: the episodes narrowed

    private fun rows() = compose.onAllNodesWithTag("podcast-episode")

    @Test
    fun theEpisodesAreFilteredAndTurnedRound() {
        model = PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, PodcastSamples.begun))
        show()
        compose.onNodeWithText(text(R.string.nag_pod_filter_unplayed)).performClick()
        rows().assertCountEquals(3)
        compose.onNodeWithText(text(R.string.nag_pod_filter_downloaded)).performClick()
        rows().assertCountEquals(1)
        compose.onNodeWithText(text(R.string.nag_pod_filter_all)).performClick()
        rows().assertCountEquals(5)
        compose.onNodeWithContentDescription("Sıralama: En yeni").performClick()
        compose.onNodeWithContentDescription("Sıralama: En eski").assertExists()
        rows()[0].performClick()
        assertEquals(listOf("filter:Unplayed", "filter:Downloaded", "filter:All", "oldest:true", "open-episode:6"), calls)
    }

    @Test
    fun aFilterWithNothingSaysSo() {
        model = PodcastSamples.model(page = PodcastSamples.page)
        show()
        compose.onNodeWithText(text(R.string.nag_pod_filter_downloaded)).performClick()
        compose.onNodeWithText(text(R.string.nag_pod_downloaded_none)).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_filter_all)).performClick()
        rows().assertCountEquals(5)
    }

    @Test
    fun theSearchTakesTheKeyboardAndEscapeClosesIt() {
        model = PodcastSamples.model(page = PodcastSamples.page)
        show()
        compose.onNodeWithTag("podcast-episode-search-open").performClick()
        val field = compose.onNodeWithTag("podcast-episode-search")
        field.assertIsFocused()
        // the show's top gives way to what is found
        compose.onNodeWithTag("podcast-page-play").assertDoesNotExist()
        field.performTextInput("gece itri")
        rows().assertCountEquals(1)
        field.performTextInput("x")
        compose.onNodeWithText("için bölüm bulunamadı", substring = true).assertExists()
        field.performKeyInput { pressKey(Key.Escape) }
        compose.onNodeWithTag("podcast-episode-search").assertDoesNotExist()
        rows().assertCountEquals(5)
        compose.onNodeWithTag("podcast-page-play").assertExists()
        assertEquals("find:null", calls.last())
    }

    @Test
    fun backClosesTheSearchThenThePage() {
        model = PodcastSamples.model(page = PodcastSamples.page)
        show()
        compose.onNodeWithTag("podcast-episode-search-open").performClick()
        compose.onNodeWithTag("podcast-episode-search").assertExists()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(listOf("find:", "find:null"), calls)
    }

    /** Forty episodes scrolled down: the tools stay over them, and a row the keyboard goes back up to is not behind them. */
    @Test
    fun theToolsStayOverTheEpisodes() {
        val many = List(40) { PodcastSamples.episodes[0].copy(id = 100L + it, guid = "uzun-$it", title = "Bölüm ${40 - it}") }
        model = PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, many))
        show()
        compose.onNodeWithTag("podcast-page").performScrollToNode(hasText("Bölüm 5"))
        compose.onNodeWithTag("podcast-page-play").assertDoesNotExist()
        compose.onNodeWithTag("podcast-episode-order").assertIsDisplayed()
        val tools = compose.onNodeWithTag("podcast-episode-tools").fetchSemanticsNode().boundsInRoot
        assertEquals("at the page's top", compose.onNodeWithTag("podcast-page").fetchSemanticsNode().boundsInRoot.top, tools.top, 1f)
        // turned round, the rows start again under the tools
        compose.onNodeWithTag("podcast-episode-order").performClick()
        compose.waitForIdle()
        val first = compose.onNode(hasTestTag("podcast-episode") and hasText("Bölüm 1")).fetchSemanticsNode().boundsInRoot
        assertEquals("the oldest, right under them", tools.bottom, first.top, 2f)
    }

    /** Another show chosen while the page stood far down one: its page starts at its top, also with its episodes there at once. */
    @Test
    fun anotherShowsPageStartsAtItsTop() {
        fun many(feed: PodcastFeed, name: String) = PodcastPage(
            PodcastSamples.summaries.first { it.feed.id == feed.id },
            List(40) { PodcastSamples.episodes[0].copy(id = feed.id * 100 + it, feedId = feed.id, guid = "$name-$it", title = "$name ${40 - it}") },
        )
        model = PodcastSamples.model(page = many(PodcastSamples.gece, "Gece"))
        show()
        compose.onNodeWithTag("podcast-page").performScrollToNode(hasText("Gece 5"))
        compose.onNodeWithTag("podcast-page-close").assertDoesNotExist()
        // the same show, moved to another address: where it was
        val moved = PodcastSamples.gece.copy(feedUrl = "https://yeni.example.org/gece.xml", aliasKeys = FeedUrl.key(PodcastSamples.gece.feedUrl))
        model = PodcastSamples.model(page = many(PodcastSamples.gece, "Gece").let { it.copy(summary = it.summary.copy(feed = moved)) })
        compose.onNodeWithTag("podcast-page-close").assertDoesNotExist()
        model = PodcastSamples.model(page = many(PodcastSamples.bilim, "Bilim"))
        compose.onNodeWithTag("podcast-page-close").assertIsDisplayed()
        compose.onNodeWithText("Bilim 40").assertIsDisplayed()
    }

    // ------------------------------------------------------------ 1.6.0: the shelves

    @Test
    fun whatWasHalfHeardGoesOnAtOneTap() {
        model = PodcastSamples.model(shelves = PodcastSamples.shelves)
        show()
        compose.onNodeWithText(text(R.string.nag_pod_shelf_continue)).assertExists()
        compose.onNodeWithText("23 dk kaldı", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithTag("podcast-continue")[0].performClick()
        assertEquals(listOf("toggle:İkinci gece: Itrî ve mirası"), calls)
        compose.onAllNodesWithTag("podcast-continue")[0].performMouseInput { rightClick() }
        compose.onNodeWithText(text(R.string.nag_pod_mark_played)).performClick()
        assertEquals("played:9:true", calls.last())
    }

    @Test
    fun theNewEpisodesAreFiveAndThenAll() {
        model = PodcastSamples.model(shelves = PodcastSamples.shelves)
        show()
        compose.onAllNodesWithTag("podcast-shelf-new").assertCountEquals(FRESH_WIDE)
        compose.onAllNodesWithTag("podcast-shelf-new")[1].performClick()
        assertEquals(listOf("shelved:6:61"), calls)
        compose.onNode(hasTestTag("podcast-shelf-new") and hasText("Makam Dersleri", substring = true)).assertExists()
        compose.onNodeWithTag("podcast-shelf-all").performClick()
        compose.onNodeWithTag("podcast-grid").performScrollToNode(hasText("Bir haritanın hikâyesi"))
        compose.onNodeWithTag("podcast-grid").performScrollToNode(hasTestTag("podcast-shelf-all"))
        compose.onNodeWithTag("podcast-shelf-all").assertTextEquals(text(R.string.nag_pod_less)).performClick()
        compose.onNodeWithText("Bir haritanın hikâyesi").assertDoesNotExist()
    }

    @Test
    fun anEmptyShelfIsNotThere() {
        model = PodcastSamples.model(shelves = PodcastSamples.shelves.copy(continuing = emptyList(), fresh = PodcastSamples.shelves.fresh.take(2)))
        show()
        compose.onNodeWithText(text(R.string.nag_pod_shelf_continue)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.nag_pod_shelf_new)).assertExists()
        // two are all there are
        compose.onNodeWithTag("podcast-shelf-all").assertDoesNotExist()
        model = PodcastSamples.model()
        compose.onNodeWithText(text(R.string.nag_pod_shelf_new)).assertDoesNotExist()
        compose.onAllNodesWithTag("podcast-tile")[0].assertIsDisplayed()
        // come over a list at its top, they are in sight
        model = PodcastSamples.model(shelves = PodcastSamples.shelves)
        compose.onNodeWithText(text(R.string.nag_pod_shelf_continue)).assertIsDisplayed()
    }

    @Test
    fun thePagesButtonPlaysTheNewestOrGoesOn() {
        model = PodcastSamples.model(page = PodcastSamples.page)
        show()
        compose.onNodeWithTag("podcast-page-play").assertTextEquals(text(R.string.nag_pod_play_latest)).performClick()
        assertEquals(listOf("toggle:Üçüncü gece: Neva Kâr"), calls)
        // the second was left 12 minutes 40 seconds in
        val left = PodcastSamples.episodes.map { if (it.id == 9L) it.copy(positionMs = 760_000) else it }
        model = PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, left))
        compose.onNodeWithTag("podcast-page-play").assertTextEquals("Devam et · 12:40").performClick()
        assertEquals("toggle:İkinci gece: Itrî ve mirası", calls.last())
        // and while it plays the button pauses it
        model = PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, left, playing = PagePlaying(8, playing = true)))
        compose.onNodeWithTag("podcast-page-play").assertTextEquals(text(R.string.nag_pod_ep_pause)).performClick()
        assertEquals("toggle:Gece yarısı sohbeti: bir bestenin doğuşu", calls.last())
    }

    @Test
    fun aboneOffersTheWayOutAndTheMenuTheRest() {
        model = PodcastSamples.model(page = PodcastSamples.page)
        show()
        compose.onNodeWithText(text(R.string.nag_pod_unsubscribe)).assertDoesNotExist()
        compose.onNodeWithTag("podcast-page-subscribed").performClick()
        compose.onNodeWithText(text(R.string.nag_pod_unsubscribe)).performClick()
        assertEquals(listOf("unsubscribe:${PodcastSamples.gece.id}"), calls)
        compose.onNodeWithTag("podcast-page-more").performClick()
        compose.onNodeWithText(text(R.string.nag_pod_web_page)).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_support)).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_show_settings)).performClick()
        compose.onNodeWithTag("podcast-page-more").performClick()
        compose.onNodeWithText(text(R.string.nag_pod_copy_address)).performClick()
        assertEquals(listOf("settings:${PodcastSamples.gece.id}", "copy:${PodcastSamples.gece.feedUrl}"), calls.drop(1))
    }

    @Test
    fun aShowNotSubscribedToHasItsEpisodesAndAboneOl() {
        model = PodcastSamples.model(page = PodcastSamples.preview())
        show()
        compose.onAllNodesWithTag("podcast-episode").assertCountEquals(PodcastSamples.previewEpisodes.size)
        compose.onAllNodesWithTag("podcast-play")[1].performClick()
        compose.onNodeWithTag("podcast-page-play").performClick()
        compose.onNodeWithTag("podcast-page-subscribe").assertTextEquals(text(R.string.nag_pod_subscribe)).performClick()
        assertEquals(listOf("toggle:117 · Son vapuru kaçıranlar", "toggle:118 · Fırıncının saati", "subscribe:Gece Kuşları"), calls)
        // what is kept of a subscription alone is not there: new, played, downloads, settings
        compose.onAllNodesWithTag("podcast-episode-new", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithContentDescription(text(R.string.nag_pod_played), useUnmergedTree = true).assertCountEquals(0)
        // nor what is played or on the device; the order and the search are
        compose.onNodeWithTag("podcast-episode-filters").assertDoesNotExist()
        compose.onNodeWithTag("podcast-episode-order").assertExists()
        compose.onNodeWithTag("podcast-episode-search-open").assertExists()
        compose.onNodeWithTag("podcast-page-more").performClick()
        compose.onNodeWithText(text(R.string.nag_pod_show_settings)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.nag_pod_web_page)).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_copy_address)).performClick()
        compose.onAllNodesWithTag("podcast-episode")[0].performMouseInput { rightClick() }
        compose.onNodeWithText(text(R.string.nag_pod_copy_episode_address)).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_download)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.nag_pod_mark_played)).assertDoesNotExist()
    }

    @Test
    fun aboneOlWaitsWhileItIsAddedAndSaysWhyNot() {
        model = PodcastSamples.model(page = PodcastSamples.preview(subscribing = SubscribeUi.Working))
        show()
        compose.onNodeWithTag("podcast-page-subscribe").assertTextEquals(text(R.string.nag_pod_adding)).assertIsNotEnabled()
        model = PodcastSamples.model(page = PodcastSamples.preview(subscribing = SubscribeUi.Failed(FeedFailure.Offline())))
        compose.onNodeWithTag("podcast-page-subscribe").assertIsEnabled()
        compose.onNodeWithTag("podcast-page-warning").assertTextEquals(text(R.string.nag_pod_fail_offline))
    }

    @Test
    fun aShowWhoseFeedCannotBeReadSaysWhyAndTriesAgain() {
        model = PodcastSamples.model(page = PodcastSamples.preview(episodes = null, failure = FeedFailure.Server(404)))
        show()
        compose.onNodeWithText(text(R.string.nag_pod_page_failed)).assertExists()
        compose.onNodeWithText(text(R.string.nag_pod_fail_gone)).assertExists()
        compose.onNodeWithTag("podcast-page-subscribe").assertDoesNotExist()
        compose.onNodeWithText(text(R.string.nag_pod_retry)).performClick()
        assertEquals(listOf("again:-1"), calls)
    }

    @Test
    fun aPreviewedEpisodesPageHasNoDownloadAndNoMark() {
        val row = PodcastSamples.previewEpisodes[0]
        val ui = PodcastSamples.episodePage().copy(feed = PodcastSamples.preview().summary.feed, episode = row)
        model = PodcastSamples.model(page = PodcastSamples.preview()).copy(episodeId = row.id, episode = ui)
        show()
        compose.onNodeWithTag("episode-play").assertExists()
        compose.onNodeWithTag("episode-share").assertExists()
        compose.onNodeWithTag("episode-download").assertDoesNotExist()
        compose.onNodeWithTag("episode-played").assertDoesNotExist()
        compose.onNodeWithTag("episode-more").performClick()
        compose.onNodeWithText(text(R.string.nag_pod_show_settings)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.nag_pod_copy_episode_address)).assertExists()
    }

    @Test
    fun theAddWindowChecksTheAddress() {
        model = PodcastSamples.model(add = AddUi())
        show()
        compose.onNodeWithTag("podcast-add-submit").assertIsNotEnabled()
        compose.onNodeWithTag("podcast-add-field").performTextInput("sadece sözcükler")
        compose.onNodeWithTag("podcast-add-warning").assertExists()
        compose.onNodeWithTag("podcast-add-submit").assertIsNotEnabled()
    }

    @Test
    fun theAddWindowSubmitsOnEnter() {
        model = PodcastSamples.model(add = AddUi())
        show()
        compose.onNodeWithTag("podcast-add-field").performTextInput("feed://example.org/rss")
        compose.onNodeWithTag("podcast-add-submit").assertIsEnabled()
        compose.onNodeWithTag("podcast-add-field").performKeyInput { pressKey(Key.Enter) }
        assertEquals(listOf("submit:feed://example.org/rss"), calls)
    }

    @Test
    fun enterReleasedWhileTheFeedIsReadIsNoCancel() {
        // 1.0.1: Enter's press sent the address and the field, disabled while the feed was read, gave the focus away;
        // Enter's release then clicked "Cancel", and closing the window cancelled the subscription
        readsOnSubmit = true
        model = PodcastSamples.model(add = AddUi())
        show()
        val field = compose.onNodeWithTag("podcast-add-field")
        field.performTextInput("feed://example.org/rss")
        field.performKeyInput { keyDown(Key.Enter) }
        compose.waitForIdle()
        field.performKeyInput {
            advanceEventTime(150)
            keyUp(Key.Enter)
        }
        compose.waitForIdle()
        assertEquals(listOf("submit:feed://example.org/rss"), calls)
        field.assertIsFocused()
    }

    @Test
    fun theAddWindowShowsWhyAFeedWasRefused() {
        model = PodcastSamples.model(add = AddUi("https://example.org/", failure = FeedFailure.Invalid(InvalidReason.NotFeed)))
        show()
        compose.onNodeWithTag("podcast-add-warning").assertExists()
        compose.onNodeWithTag("podcast-add-submit").assertIsEnabled()
    }
}
