package app.nagmedar.ui.podcast

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.rightClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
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
        onPlay = { _: PodcastFeed, episode: PodcastEpisode -> calls += "play:${episode.title}" },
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

    private fun show() {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Light, inputMode = InputMode.Pointer) { PodcastsContent(model, actions) }
        }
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
        // three are new, two listened to
        compose.onAllNodesWithTag("podcast-episode-new", useUnmergedTree = true).assertCountEquals(3)
        compose.onAllNodesWithTag("podcast-play")[0].performClick()
        compose.onAllNodesWithTag("podcast-episode")[1].performClick()
        // a tap on the row opens the episode's page; playing is the play button's
        assertEquals(listOf("play:Üçüncü gece: Neva Kâr", "open-episode:9"), calls)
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
        assertEquals(listOf("play:117 · Son vapuru kaçıranlar", "toggle:118 · Fırıncının saati", "subscribe:Gece Kuşları"), calls)
        // what is kept of a subscription alone is not there: new, played, downloads, settings
        compose.onAllNodesWithTag("podcast-episode-new", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithContentDescription(text(R.string.nag_pod_unplayed), useUnmergedTree = true).assertCountEquals(0)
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
