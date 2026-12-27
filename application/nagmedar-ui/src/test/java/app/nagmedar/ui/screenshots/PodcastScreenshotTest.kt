package app.nagmedar.ui.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.AppOwnTop
import app.nagmedar.ui.TestShell
import app.nagmedar.ui.podcast.AddAddressSurface
import app.nagmedar.ui.podcast.AddUi
import app.nagmedar.ui.podcast.ApplePodcasts
import app.nagmedar.ui.podcast.ChartUi
import app.nagmedar.ui.podcast.DownloadUi
import app.nagmedar.ui.podcast.EpisodeDetailUi
import app.nagmedar.ui.podcast.EpisodeFilter
import app.nagmedar.ui.podcast.EpisodeListing
import app.nagmedar.ui.podcast.EpisodeView
import app.nagmedar.ui.podcast.ExtraUi
import app.nagmedar.ui.podcast.FeedFailure
import app.nagmedar.ui.podcast.FeedUrl
import app.nagmedar.ui.podcast.ImportFailure
import app.nagmedar.ui.podcast.ImportSummary
import app.nagmedar.ui.podcast.ImportSurface
import app.nagmedar.ui.podcast.ImportUi
import app.nagmedar.ui.podcast.InvalidReason
import app.nagmedar.ui.podcast.Listening
import app.nagmedar.ui.podcast.PagePlaying
import app.nagmedar.ui.podcast.PodcastActions
import app.nagmedar.ui.podcast.PodcastPage
import app.nagmedar.ui.podcast.PodcastSamples
import app.nagmedar.ui.podcast.PodcastScreenModel
import app.nagmedar.ui.podcast.PodcastTab
import app.nagmedar.ui.podcast.PodcastsContent
import app.nagmedar.ui.podcast.SearchFailure
import app.nagmedar.ui.podcast.SearchUi
import app.nagmedar.ui.podcast.ShowSettingsSurface
import app.nagmedar.ui.podcast.SubscribeUi
import app.nagmedar.ui.shell.Destination
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * S-1101, S-1102, for approval: the subscriptions as covers (DeX, tablet) and as a list (phone), the
 * search results with every state of their "+", 1.6.0: Keşfet's popular shows (rows on a phone, covers in a wide
 * window), a show's page before and after "Abone ol",
 * the podcast page with its episodes, the empty, offline and no-result screens, "RSS adresiyle ekle"
 * with the reason a feed was refused, and the OPML import's summary; an episode's transcript tab with the feed's
 * transcript, and an episode with notes alone; 1.6.0: what was half heard and what is new over the subscriptions, a
 * show's episodes filtered, turned round and searched.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PodcastScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String, theme: ThemeMode, input: InputMode, content: @Composable () -> Unit) = capture(name, theme, input, {}, content)

    /** [content] drawn, [before] done on it (a tab chosen, a scroll), then the picture taken. */
    private fun capture(name: String, theme: ThemeMode, input: InputMode, before: () -> Unit, content: @Composable () -> Unit) {
        compose.runOnUiThread { compose.activity.actionBar?.hide() }
        compose.setContent {
            NagmedarTheme(themeMode = theme, inputMode = input) {
                Box(Modifier.fillMaxSize().background(NagTheme.colors.background)) { content() }
            }
        }
        compose.waitForIdle()
        before()
        compose.waitForIdle()
        val window = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888)
        compose.runOnIdle { window.draw(Canvas(bitmap)) }
        ShellScreenshotTest.save(name, bitmap)
    }

    private fun shell(width: WidthClass, model: PodcastScreenModel): @Composable () -> Unit = {
        TestShell(width, startDestination = Destination.Podcasts, ownTop = AppOwnTop) { _, _ -> PodcastsContent(model, PodcastActions()) }
    }

    private val results = PodcastSamples.hits
    private fun key(index: Int) = FeedUrl.key(results[index].feedUrl)

    private fun found() = SearchUi.Found("gece", results)

    private val states = mapOf(
        key(2) to SubscribeUi.Working,
        key(3) to SubscribeUi.Failed(FeedFailure.Invalid(InvalidReason.NotFeed)),
    )

    @Test @Config(qualifiers = "tr-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun gridDex() = capture("podcasts-grid-dex-dark", ThemeMode.Dark, InputMode.Pointer, shell(WidthClass.Large, PodcastSamples.model()))

    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun gridTablet() = capture("podcasts-grid-tablet-light", ThemeMode.Light, InputMode.Touch, shell(WidthClass.Expanded, PodcastSamples.model()))

    @Test @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun listPhoneEnglish() = capture("podcasts-list-phone-light-en", ThemeMode.Light, InputMode.Touch, shell(WidthClass.Compact, PodcastSamples.model()))

    @Test @Config(qualifiers = "tr-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun resultsDex() = capture(
        "podcasts-results-dex-light", ThemeMode.Light, InputMode.Pointer,
        shell(
            WidthClass.Large,
            PodcastSamples.model(
                subscriptions = PodcastSamples.summaries,
                query = "gece",
                search = found(),
                subscribing = states,
            ),
        ),
    )

    @Test @Config(qualifiers = "tr-w411dp-h891dp-xhdpi")
    fun resultsPhone() = capture(
        "podcasts-results-phone-dark", ThemeMode.Dark, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(query = "gece", search = found(), subscribing = states)),
    )

    @Test @Config(qualifiers = "en-w1000dp-h800dp-mdpi")
    fun resultsTabletEnglish() = capture(
        "podcasts-results-tablet-dark-en", ThemeMode.Dark, InputMode.Touch,
        shell(WidthClass.Expanded, PodcastSamples.model(query = "gece", search = found(), subscribing = states)),
    )

    @Test @Config(qualifiers = "tr-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun pageDex() = capture(
        "podcasts-page-dex-dark", ThemeMode.Dark, InputMode.Pointer,
        shell(WidthClass.Large, PodcastSamples.model(page = PodcastSamples.page)),
    )

    @Test @Config(qualifiers = "tr-w411dp-h891dp-xhdpi")
    fun pagePhone() = capture(
        "podcasts-page-phone-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(page = PodcastSamples.page)),
    )

    /** S-205 on a phone as narrow as the user's: play and download in one row, the timeline and its skips under them, the tabs. */
    @Test @Config(qualifiers = "tr-w350dp-h760dp-xxhdpi")
    fun episodePhone() = capture(
        "podcasts-episode-phone-light", ThemeMode.Light, InputMode.Touch,
        shell(
            WidthClass.Compact,
            PodcastSamples.model(page = PodcastSamples.page).copy(
                episodeId = 10,
                episode = PodcastSamples.episodePage(listening = Listening(positionMs = 6 * 60_000L, lengthMs = 62 * 60_000L + 3_000, playing = true)),
            ),
        ),
    )

    @Test @Config(qualifiers = "en-w411dp-h891dp-xhdpi")
    fun episodePhoneDarkEnglish() = capture(
        "podcasts-episode-phone-dark-en", ThemeMode.Dark, InputMode.Touch,
        shell(
            WidthClass.Compact,
            PodcastSamples.model(page = PodcastSamples.page).copy(
                episodeId = 10,
                episode = PodcastSamples.episodePage(download = DownloadUi.Done(58_000_000), positionMs = 23 * 60_000L),
            ),
        ),
    )

    /** The episode's "Döküm" tab ([tab], the tab's word in the language of the run), scrolled to [tag]. */
    private fun transcriptTab(tab: String, tag: String): () -> Unit = {
        compose.onNode(hasText(tab) and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("episode-detail").performScrollToNode(hasTestTag(tag))
    }

    private fun episodeModel(ui: EpisodeDetailUi) = PodcastSamples.model(page = PodcastSamples.page).copy(episodeId = 10, episode = ui)

    /** 1.6.0: an episode with notes alone, on a phone: no tabs, the notes under their name. */
    @Test @Config(qualifiers = "tr-w411dp-h891dp-xhdpi")
    fun episodeNotesAlonePhone() = capture(
        "podcasts-episode-notes-alone-phone-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Compact, episodeModel(PodcastSamples.episodePage().copy(chapters = ExtraUi.None))),
    )

    /** The feed's transcript, followed while the episode plays (English, phone). */
    @Test @Config(qualifiers = "en-w411dp-h891dp-xhdpi")
    fun transcriptPhoneEnglish() = capture(
        "podcasts-transcript-phone-dark-en", ThemeMode.Dark, InputMode.Touch, transcriptTab("Transcript", "episode-transcript-search"),
        shell(
            WidthClass.Compact,
            episodeModel(
                PodcastSamples.episodePage(listening = Listening(positionMs = 17_000, lengthMs = 62 * 60_000L + 3_000, playing = true))
                    .copy(transcript = ExtraUi.Ready(PodcastSamples.feedTranscript)),
            ),
        ),
    )

    /** The feed's transcript beside the episodes. */
    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun transcriptTablet() = capture(
        "podcasts-transcript-tablet-light", ThemeMode.Light, InputMode.Touch, transcriptTab("Döküm", "episode-transcript-search"),
        shell(
            WidthClass.Expanded,
            episodeModel(PodcastSamples.episodePage(download = DownloadUi.Done(58_000_000)).copy(transcript = ExtraUi.Ready(PodcastSamples.feedTranscript))),
        ),
    )

    /** Nothing subscribed to, and Abonelikler chosen all the same. */
    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun emptyTablet() = capture(
        "podcasts-empty-tablet-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Expanded, PodcastSamples.model(subscriptions = emptyList(), tab = PodcastTab.Subscriptions)),
    )

    // ------------------------------------------------------------ 1.6.0: "Devam et" and "Yeni bölümler"

    private val withShelves = PodcastSamples.model(shelves = PodcastSamples.shelves)

    /** The owner's phone. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun shelvesPhone() = capture("podcasts-shelves-phone-dark", ThemeMode.Dark, InputMode.Touch, shell(WidthClass.Compact, withShelves))

    /** Scrolled past the shelves, to the subscriptions under their heading; English. */
    @Test @Config(qualifiers = "en-w411dp-h891dp-xhdpi")
    fun shelvesPhoneScrolledEnglish() = capture(
        "podcasts-shelves-scrolled-phone-light-en", ThemeMode.Light, InputMode.Touch,
        {
            compose.onNodeWithTag("podcast-list").performTouchInput { swipeUp(startY = centerY, endY = centerY - 500f, durationMillis = 400) }
        },
        shell(WidthClass.Compact, withShelves),
    )

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi", fontScale = 1.5f)
    fun shelvesLargeTextPhone() = capture("podcasts-shelves-phone-large-text-light", ThemeMode.Light, InputMode.Touch, shell(WidthClass.Compact, withShelves))

    /** The owner's tablet, the first card's episode playing. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun shelvesTablet() = capture(
        "podcasts-shelves-tablet-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Large, withShelves.copy(shelves = PodcastSamples.shelves.copy(playing = PagePlaying(9, playing = true)))),
    )

    /** DeX, a show open beside them: the cards are pushed along by the mouse, the second new episode plays. */
    @Test @Config(qualifiers = "tr-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun shelvesDex() = capture(
        "podcasts-shelves-dex-dark", ThemeMode.Dark, InputMode.Pointer,
        shell(WidthClass.Large, withShelves.copy(page = PodcastSamples.page, shelves = PodcastSamples.shelves.copy(playing = PagePlaying(61, playing = true)))),
    )

    // ------------------------------------------------------------ 1.6.0: a show's episodes narrowed

    private fun page(view: EpisodeView = EpisodeView(), playing: PagePlaying? = null) = PodcastPage(PodcastSamples.page.summary, PodcastSamples.begun, playing = playing, view = view)

    /** One episode playing, one left in the middle, one new, two played. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun pagePlayingPhone() = capture(
        "podcasts-page-playing-phone-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(page = page(playing = PagePlaying(8, playing = true)))),
    )

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun pageSearchPhone() = capture(
        "podcasts-page-search-phone-dark", ThemeMode.Dark, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(page = page(EpisodeView(query = "gece")))),
    )

    @Test @Config(qualifiers = "en-w360dp-h780dp-xxhdpi")
    fun pageNoneDownloadedPhoneEnglish() = capture(
        "podcasts-page-none-downloaded-phone-light-en", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(page = PodcastSamples.page.copy(view = EpisodeView(EpisodeFilter.Downloaded), listing = EpisodeListing(EpisodeView(EpisodeFilter.Downloaded), emptyList())))),
    )

    /** The page long and scrolled: the tools stay over the episodes. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun pageScrolledPhone() {
        val many = List(40) { PodcastSamples.begun[it % 3].let { row -> row.copy(id = 100L + it, guid = "uzun-$it") } }
        capture(
            "podcasts-page-scrolled-phone-dark", ThemeMode.Dark, InputMode.Touch,
            { compose.onNodeWithTag("podcast-page").performScrollToIndex(9) },
            shell(WidthClass.Compact, PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, many, view = EpisodeView(EpisodeFilter.Unplayed, oldestFirst = true)))),
        )
    }

    /** The tablet, an episode open beside the show's: the tools in one line. */
    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun pageBesideAnEpisodeTablet() = capture(
        "podcasts-page-wide-tablet-dark", ThemeMode.Dark, InputMode.Touch,
        shell(WidthClass.Large, PodcastSamples.model(page = page(playing = PagePlaying(8, playing = true))).copy(episodeId = 10, episode = PodcastSamples.episodePage())),
    )

    /** "Podcast ayarları" without the lines that said the labels again. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun showSettingsPhone() = capture("podcasts-show-settings-phone-dark", ThemeMode.Dark, InputMode.Touch) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ShowSettingsSurface(PodcastSamples.gece, PodcastActions()) }
    }

    /** With the automatic download on, how many under its switch; and what "Kapanışı atla" does, opened. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun showSettingsAutoPhone() = capture(
        "podcasts-show-settings-auto-phone-light", ThemeMode.Light, InputMode.Touch,
        before = { compose.onNodeWithTag("explain").performClick() },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ShowSettingsSurface(PodcastSamples.gece.copy(autoDownload = true), PodcastActions()) }
    }

    // ------------------------------------------------------------ 1.6.0: Keşfet

    private val subscribedTo = PodcastSamples.summaries

    /** The owner's phone, nothing subscribed to: the page opens here. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun discoverPhone() = capture(
        "podcasts-discover-phone-dark", ThemeMode.Dark, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(subscriptions = emptyList())),
    )

    /** One category, in English, on a wider phone: one row subscribed to, one being added. */
    @Test @Config(qualifiers = "en-w411dp-h891dp-xhdpi")
    fun discoverCategoryPhoneEnglish() = capture(
        "podcasts-discover-category-phone-light-en", ThemeMode.Light, InputMode.Touch,
        shell(
            WidthClass.Compact,
            PodcastSamples.model(
                tab = PodcastTab.Discover, discover = PodcastSamples.discover(category = ApplePodcasts.COMEDY, country = "gb"),
                subscribing = mapOf(FeedUrl.key("https://sahne.example.org/rss") to SubscribeUi.Working),
            ),
        ),
    )

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun discoverOfflinePhone() = capture(
        "podcasts-discover-offline-phone-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(tab = PodcastTab.Discover, discover = PodcastSamples.discover(chart = ChartUi.Failed(SearchFailure.Offline)))),
    )

    /** One UI's largest letters: the tabs, the chips and the rows keep their words. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi", fontScale = 1.5f)
    fun discoverLargeTextPhone() = capture(
        "podcasts-discover-phone-large-text-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(tab = PodcastTab.Discover)),
    )

    @Test @Config(qualifiers = "tr-w1480dp-h924dp-mdpi")
    fun discoverTabletBesideAShow() = capture(
        "podcasts-discover-tablet-dark", ThemeMode.Dark, InputMode.Touch,
        shell(WidthClass.Large, PodcastSamples.model(subscriptions = subscribedTo, tab = PodcastTab.Discover, page = PodcastSamples.preview())),
    )

    /** The tablet upright, a show open beside the list: no room for the search field beside the tabs, so it is under them. */
    @Test @Config(qualifiers = "tr-w924dp-h1480dp-mdpi")
    fun discoverTabletUprightBesideAShow() = capture(
        "podcasts-discover-tablet-upright-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Expanded, PodcastSamples.model(tab = PodcastTab.Discover, page = PodcastSamples.preview())),
    )

    @Test @Config(qualifiers = "tr-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun discoverDex() = capture(
        "podcasts-discover-dex-light", ThemeMode.Light, InputMode.Pointer,
        shell(WidthClass.Large, PodcastSamples.model(tab = PodcastTab.Discover)),
    )

    /** Subscribed to from their covers' menus: one is being added, one could not be. */
    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun discoverRefusedTablet() = capture(
        "podcasts-discover-refused-tablet-light", ThemeMode.Light, InputMode.Touch,
        shell(
            WidthClass.Expanded,
            PodcastSamples.model(
                tab = PodcastTab.Discover,
                subscribing = mapOf(
                    FeedUrl.key(PodcastSamples.popular[1].hit.feedUrl) to SubscribeUi.Working,
                    FeedUrl.key(PodcastSamples.popular[2].hit.feedUrl) to SubscribeUi.Failed(FeedFailure.Invalid(InvalidReason.NotXml)),
                ),
            ),
        ),
    )

    @Test @Config(qualifiers = "tr-w1000dp-h800dp-mdpi")
    fun discoverLoadingTablet() = capture(
        "podcasts-discover-loading-tablet-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Expanded, PodcastSamples.model(tab = PodcastTab.Discover, discover = PodcastSamples.discover(chart = ChartUi.Loading))),
    )

    // ------------------------------------------------------------ 1.6.0: a show's page before "Abone ol"

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun previewPhone() = capture(
        "podcasts-preview-phone-dark", ThemeMode.Dark, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(tab = PodcastTab.Discover, page = PodcastSamples.preview())),
    )

    /** Its feed on its way: what the directory said of it, and "Abone ol". */
    @Test @Config(qualifiers = "en-w411dp-h891dp-xhdpi")
    fun previewLoadingPhoneEnglish() = capture(
        "podcasts-preview-loading-phone-light-en", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(tab = PodcastTab.Discover, page = PodcastSamples.preview(episodes = null))),
    )

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun previewFailedPhone() = capture(
        "podcasts-preview-failed-phone-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(tab = PodcastTab.Discover, page = PodcastSamples.preview(episodes = null, failure = FeedFailure.Server(404)))),
    )

    /** A subscription's page with an episode left in the middle: "Devam et · 12:40". */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun pageResumePhone() = capture(
        "podcasts-page-resume-phone-dark", ThemeMode.Dark, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, PodcastSamples.episodes.map { if (it.id == 9L) it.copy(positionMs = 760_000) else it }))),
    )

    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi", fontScale = 1.5f)
    fun pageResumeLargeTextPhone() = capture(
        "podcasts-page-resume-phone-large-text-light", ThemeMode.Light, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(page = PodcastPage(PodcastSamples.page.summary, PodcastSamples.episodes.map { if (it.id == 9L) it.copy(positionMs = 760_000) else it }))),
    )

    /** An episode of a show not subscribed to: it plays and is shared; no download, no played mark. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun previewEpisodePhone() = capture(
        "podcasts-preview-episode-phone-light", ThemeMode.Light, InputMode.Touch,
        shell(
            WidthClass.Compact,
            PodcastSamples.model(page = PodcastSamples.preview()).copy(
                episodeId = PodcastSamples.previewEpisodes[0].id,
                episode = PodcastSamples.episodePage().copy(feed = PodcastSamples.preview().summary.feed, episode = PodcastSamples.previewEpisodes[0]),
            ),
        ),
    )

    @Test @Config(qualifiers = "tr-w411dp-h891dp-xhdpi")
    fun offlinePhone() = capture(
        "podcasts-offline-phone-dark", ThemeMode.Dark, InputMode.Touch,
        shell(WidthClass.Compact, PodcastSamples.model(query = "gece", search = SearchUi.Failed("gece", SearchFailure.Offline))),
    )

    @Test @Config(qualifiers = "en-w1440dp-h900dp-mdpi-keysexposed-qwerty")
    fun noResultsDexEnglish() = capture(
        "podcasts-no-results-dex-light-en", ThemeMode.Light, InputMode.Pointer,
        shell(WidthClass.Large, PodcastSamples.model(query = "zzzz", search = SearchUi.Found("zzzz", emptyList()))),
    )

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun addRefused() = capture("podcasts-add-dex-dark", ThemeMode.Dark, InputMode.Pointer) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AddAddressSurface(AddUi("https://example.org/", failure = FeedFailure.Invalid(InvalidReason.NotFeed)), onSubmit = {}, onDismiss = {})
        }
    }

    @Test @Config(qualifiers = "en-w411dp-h891dp-xhdpi")
    fun addReadingPhoneEnglish() = capture("podcasts-add-phone-light-en", ThemeMode.Light, InputMode.Touch) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AddAddressSurface(AddUi("feed://gece.example.org/rss", working = true), onSubmit = {}, onDismiss = {})
        }
    }

    private val summary = ImportSummary(
        added = 12,
        already = 3,
        failed = listOf(
            ImportFailure("Bozuk Yayın", "https://bozuk.example.org/rss", FeedFailure.Invalid(InvalidReason.NotFeed)),
            ImportFailure("Kapanmış Yayın", "https://kapali.example.org/rss", FeedFailure.Server(404)),
        ),
    )

    @Test @Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
    fun importDone() = capture("podcasts-import-done-dex-dark", ThemeMode.Dark, InputMode.Pointer) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ImportSurface(ImportUi.Done(summary), onDismiss = {}) }
    }

    @Test @Config(qualifiers = "tr-w411dp-h891dp-xhdpi")
    fun importRunningPhone() = capture("podcasts-import-running-phone-light", ThemeMode.Light, InputMode.Touch) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ImportSurface(ImportUi.Running(37, 120), onDismiss = {}) }
    }

    @Test @Config(qualifiers = "en-w411dp-h891dp-xhdpi")
    fun importUnusablePhoneEnglish() = capture("podcasts-import-unusable-phone-dark-en", ThemeMode.Dark, InputMode.Touch) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ImportSurface(ImportUi.Unusable(app.nagmedar.ui.podcast.OpmlProblem.NotOpml), onDismiss = {})
        }
    }
}
