package app.nagmedar.ui.podcast

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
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
 * The episode's "Döküm" tab with the transcripts the feeds give (1.0.2: the only ones): the feed's is shown timed, and a
 * tap plays the episode from that passage. 1.6.0: a tab with nothing in it is not there.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w360dp-h780dp-xhdpi")
class EpisodeTranscriptTabTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private val actions = PodcastActions(
        onPlayAt = { _: PodcastFeed, episode: PodcastEpisode, ms: Long -> calls += "play:${episode.id}:$ms" },
    )

    /** The episode's page on its "Döküm" tab, scrolled to [tag]. */
    private fun show(ui: EpisodeDetailUi, tag: String) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Light, inputMode = InputMode.Touch) { EpisodeDetailView(ui, fullScreen = true, actions) }
        }
        compose.onNode(hasText("Döküm") and hasClickAction()).performClick()
        compose.onNodeWithTag("episode-detail").performScrollToNode(hasTestTag(tag))
    }

    private var ui by mutableStateOf(PodcastSamples.episodePage())

    private fun show() = compose.setContent {
        NagmedarTheme(themeMode = ThemeMode.Light, inputMode = InputMode.Touch) { EpisodeDetailView(ui, fullScreen = true, actions) }
    }

    private fun tab(word: String) = compose.onNode(hasText(word) and hasClickAction())

    @Test
    fun aTabWithNothingInItIsNotThere() {
        show()
        tab("Notlar").assertExists()
        tab("Kısımlar (4)").assertExists()
        compose.onNodeWithText("Döküm").assertDoesNotExist()
        // the chapters looked at go: what is left is on show, alone under its name
        tab("Kısımlar (4)").performClick()
        ui = ui.copy(chapters = ExtraUi.None)
        compose.onNodeWithTag("episode-tabs").assertTextEquals("Notlar")
        compose.onNodeWithTag("episode-detail").performScrollToNode(hasTestTag("episode-note"))
        // and with nothing at all there are no tabs
        ui = ui.copy(notes = emptyList())
        compose.onNodeWithTag("episode-tabs").assertDoesNotExist()
        compose.onNodeWithTag("episode-play").assertExists()
    }

    @Test
    fun aTabWaitsWhereTheFeedPromisesSomething() {
        val reading = PodcastSamples.episodePage().copy(chapters = ExtraUi.Loading, transcript = ExtraUi.Loading, notes = emptyList())
        assertEquals(emptyList<DetailTab>(), detailTabs(reading))
        assertEquals(listOf(DetailTab.Notes), detailTabs(reading.copy(notesLoading = true)))
        val promised = reading.copy(episode = reading.episode.copy(chaptersUrl = "https://example.org/k.json", transcriptUrl = "https://example.org/d.vtt"))
        assertEquals(listOf(DetailTab.Chapters, DetailTab.Transcript), detailTabs(promised))
        // out of reach is not nothing: it says why, and tries again
        assertEquals(listOf(DetailTab.Transcript), detailTabs(reading.copy(chapters = ExtraUi.None, transcript = ExtraUi.Offline)))
    }

    @Test
    fun theFeedsTranscriptIsTimedAndATapPlaysFromThere() {
        show(PodcastSamples.episodePage().copy(transcript = ExtraUi.Ready(PodcastSamples.feedTranscript)), "episode-transcript-search")
        compose.onNodeWithTag("episode-detail").performScrollToNode(hasText("Konuğumuz Ayşe Demir; hoş geldiniz."))
        compose.onNodeWithText("Konuğumuz Ayşe Demir; hoş geldiniz.").performClick()
        assertEquals(listOf("play:10:9800"), calls)
    }
}
