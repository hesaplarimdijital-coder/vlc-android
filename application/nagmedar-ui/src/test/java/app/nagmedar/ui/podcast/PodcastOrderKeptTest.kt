package app.nagmedar.ui.podcast

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.data.NagmedarDatabase
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagmedarTheme
import app.nagmedar.ui.theme.ThemeMode
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 1.6.0 (the independent review): the order a show's episodes are listed in is remembered, by the screen the app opens
 * ([PodcastsScreen], with what it gives its controller), not only by a store of its own: it was forgotten with the page.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w1280dp-h800dp-mdpi-keysexposed-qwerty")
class PodcastOrderKeptTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: NagmedarDatabase
    private var open by mutableStateOf(true)

    private val offline = object : FeedSource {
        override suspend fun fetch(url: String, etag: String?, lastModified: String?): FeedFetch = throw FeedFailure.Offline()
    }

    @Before
    fun subscribe() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), NagmedarDatabase::class.java).allowMainThreadQueries().build()
        val episodes = listOf("1", "2", "3").map { PodcastEpisode(feedId = 0, guid = it, title = "Bölüm $it", audioUrl = "https://example.org/$it.mp3", publishedAt = it.toLong()) }
        db.podcasts().subscribeWith(PodcastFeed(feedUrl = "https://example.org/feed", title = "Gece Yayını", subscribedAt = 1_000), episodes)
    }

    @After
    fun close() {
        // the page goes, and what follows Room with it, before the database does
        open = false
        compose.waitForIdle()
        db.close()
    }

    private fun until(what: String, condition: () -> Boolean) = try {
        compose.waitUntil(10_000) { condition() }
    } catch (e: androidx.compose.ui.test.ComposeTimeoutException) {
        throw AssertionError("timed out: $what", e)
    }

    private fun ordered(name: String) = compose.onAllNodesWithContentDescription("Sıralama: $name").fetchSemanticsNodes().isNotEmpty()

    private fun first(title: String) = compose.onAllNodesWithTag("podcast-episode").fetchSemanticsNodes().isNotEmpty() &&
        hasText(title, substring = true).matches(compose.onAllNodesWithTag("podcast-episode").onFirst().fetchSemanticsNode())

    private fun openTheShow() {
        until("the show") { compose.onAllNodes(hasTestTag("podcast-tile")).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithTag("podcast-tile").onFirst().performClick()
    }

    @Test
    fun theOrderChosenIsThereWhenThePageIsOpenedAgain() {
        val repository = PodcastRepository(db.podcasts(), offline)
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Light, inputMode = InputMode.Pointer) { if (open) PodcastsScreen(null, null, repository) }
        }
        openTheShow()
        until("the newest first") { ordered("En yeni") && first("Bölüm 3") }
        compose.onNodeWithContentDescription("Sıralama: En yeni").performClick()
        until("the oldest first") { ordered("En eski") && first("Bölüm 1") }
        // another page of the app, and the Podcasts again
        compose.runOnIdle { open = false }
        compose.waitForIdle()
        compose.runOnIdle { open = true }
        openTheShow()
        until("remembered") { ordered("En eski") && first("Bölüm 1") }
    }
}
