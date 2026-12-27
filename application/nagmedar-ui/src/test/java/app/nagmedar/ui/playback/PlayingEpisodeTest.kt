package app.nagmedar.ui.playback

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.podcast.EpisodeAddresses
import app.nagmedar.ui.podcast.EpisodeMedia
import app.nagmedar.ui.podcast.PodcastCenter
import app.nagmedar.ui.podcast.PodcastSamples
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import org.videolan.medialibrary.MLServiceLocator
import org.videolan.medialibrary.interfaces.media.MediaWrapper

/**
 * 1.6.0: a podcast's episode is one for the players whether its show is subscribed to or not (then
 * [PodcastCenter.playing] is null and Room has no row), and its show's name leads to that show.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlayingEpisodeTest {

    @get:Rule
    val compose = createComposeRule()

    private val room = mutableMapOf<String, Long>()
    private lateinit var source: (Context, String) -> Long?

    @Before
    fun pretendRoom() {
        EpisodeAddresses.forget()
        source = EpisodeAddresses.source
        EpisodeAddresses.source = { _, location -> room[location] }
        PodcastCenter.setPlaying(null)
        PodcastCenter.opened()
    }

    @After
    fun giveRoomBack() {
        EpisodeAddresses.source = source
        EpisodeAddresses.forget()
        PodcastCenter.opened()
        PlayerLinks.showAddress?.let(PlayerLinks::showAddressTaken)
    }

    private fun media(address: String) = MLServiceLocator.getAbstractMediaWrapper(Uri.parse(address)).apply { type = MediaWrapper.TYPE_AUDIO }

    /** The kinds the players had for [media], frame by frame. */
    private fun kinds(media: MediaWrapper): List<PlayingKind> {
        val seen = ArrayList<PlayingKind>()
        compose.setContent { seen += rememberPlayingTransport(media).kind }
        compose.waitForIdle()
        return seen
    }

    private val episode = PodcastSamples.episodes[0]

    /** As the podcast pages hand it over before "Abone ol": ids Room never gives, nothing written. */
    private val previewed: PodcastFeed = PodcastSamples.gece.copy(id = -7)

    @Test
    fun anEpisodeOfAShowNotSubscribedToIsAnEpisodeFromItsFirstFrame() {
        val media = EpisodeMedia.of(previewed, episode.copy(id = -8, feedId = -7))
        assertNull(PodcastCenter.playing.value)
        assertTrue(isEpisode(media.location))
        assertEquals(setOf(PlayingKind.Episode), kinds(media).toSet())
    }

    @Test
    fun aDownloadedEpisodeLeftByAnEarlierRunIsAskedOfRoom() {
        room["file:///data/podcasts/42.mp3"] = 1_800_000L
        val seen = kinds(media("file:///data/podcasts/42.mp3"))
        // Room is asked on a thread of its own: its answer may come after the first idle
        val end = System.currentTimeMillis() + 5_000
        while (seen.last() != PlayingKind.Episode && System.currentTimeMillis() < end) {
            Thread.sleep(10)
            compose.waitForIdle()
        }
        assertEquals(PlayingKind.Episode, seen.last())
        assertTrue("known from now on, for where the bars lead too", isEpisode("file:///data/podcasts/42.mp3"))
    }

    @Test
    fun aFileIsATrack() {
        assertEquals(setOf(PlayingKind.Track), kinds(media("file:///music/neva.flac")).toSet())
        assertFalse(isEpisode("file:///music/neva.flac"))
        assertFalse(isEpisode(null))
    }

    @Test
    fun aStreamWithoutALengthAloneIsAStation() {
        assertEquals(setOf(PlayingKind.Station), kinds(media("https://radio.example.org/live")).toSet())
    }

    @Test
    fun theShowOfASubscriptionIsOpenedByItsRow() {
        val media = EpisodeMedia.of(PodcastSamples.gece, episode)
        PlayerLinks.openShowPage(media.location)
        assertEquals(PodcastSamples.gece.id, PodcastCenter.openRequest.value)
        assertNull(PlayerLinks.showAddress)
    }

    @Test
    fun aShowNotSubscribedToIsAskedForByItsFeedsAddress() {
        val media = EpisodeMedia.of(previewed, episode.copy(id = -8, feedId = -7))
        PlayerLinks.openShowPage(media.location)
        assertNull("no row of that number", PodcastCenter.openRequest.value)
        assertEquals(previewed.feedUrl, PlayerLinks.showAddress)
        PlayerLinks.showAddressTaken(previewed.feedUrl)
        assertNull(PlayerLinks.showAddress)
    }

    /** "Bölüm notları": the same way, with where the episode plays from; the show's name asks for no episode. */
    @Test
    fun theNotesAskForTheEpisodeToo() {
        val media = EpisodeMedia.of(PodcastSamples.gece, episode)
        PlayerLinks.openEpisode()
        assertTrue(PlayerLinks.show)
        PlayerLinks.showTaken()
        PlayerLinks.openShowPage(media.location)
        assertEquals(PodcastSamples.gece.id, PodcastCenter.openRequest.value)
        assertEquals(media.location, PlayerLinks.takeEpisode())
        assertNull("taken once", PlayerLinks.takeEpisode())
        PlayerLinks.openShow()
        PlayerLinks.showTaken()
        PlayerLinks.openShowPage(media.location)
        assertNull(PlayerLinks.takeEpisode())
    }
}
