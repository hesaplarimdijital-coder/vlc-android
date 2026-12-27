package app.nagmedar.ui.music

import app.nagmedar.ui.sleep.Sleep
import org.junit.Assert.assertFalse
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.nagmedar.ui.NoPlayerActions
import app.nagmedar.ui.playback.PlayFrom
import app.nagmedar.ui.playback.PlaySource
import app.nagmedar.ui.playback.PlayerBarActions
import app.nagmedar.ui.playback.PlayingKind
import app.nagmedar.ui.playback.PlayingTransport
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
 * 1.6.0: the phone's full player: the lyrics in the bottom row, sharing in the menu (D3); what it plays from opens it
 * (D4); a podcast's buttons and words (Y9); a swipe on the artwork that has nowhere to go changes nothing (Y1).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "tr-w384dp-h832dp-mdpi")
class PhonePlayerTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions = object : PlayerBarActions by NoPlayerActions {
        override fun previous() {
            calls += "previous"
        }

        override fun next() {
            calls += "next"
        }

        override fun skip(seconds: Int) {
            calls += "skip $seconds"
        }

        override fun openQueue() {
            calls += "queue"
        }
    }
    private val track = NowPlayingInfo("Neva Kâr", "Kadri Erdem", "Itrî'nin İzinde", "FLAC 24/96", 498_000, playing = true, rating = 4)
    private val episode = NowPlayingInfo(
        "117 · Son vapuru kaçıranlar", "Gece Kuşları", null, "MP3 128", 3_720_000, playing = true,
        transport = PlayingTransport(PlayingKind.Episode),
    )

    private fun player(info: NowPlayingInfo, from: PlaySource?) {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                PhonePlayer(
                    info, { 0.4f }, null, actions, {},
                    artwork = { size -> Box(Modifier.size(size)) },
                    lyrics = {}, lyricsShown = false, onLyricsShown = { calls += "lyrics $it" },
                    from = from, onOpenFrom = { calls += "from" },
                    onOpenArtist = { calls += "artist" },
                    onNotes = { calls += "notes" },
                    onShare = { calls += "share" },
                    onSignalPath = {},
                )
            }
        }
        compose.waitForIdle()
    }

    /** The review of 1.6.0's pictures: "+" is level with the title's first line, and the words end before it. */
    @Test
    fun theAddButtonIsLevelWithTheTitlesFirstLine() {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                PhonePlayer(track.copy(title = "Sabaha Kadar (Canlı, Kadıköy Sahnesi 2019)", album = "Tuz ve Kül (10. Yıl Özel Baskısı, Yeniden Düzenlenmiş)"), { 0.4f }, null, actions, {}, onAddToPlaylist = {})
            }
        }
        compose.waitForIdle()
        val title = compose.onNodeWithTag("phone-title", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val add = compose.onNodeWithTag("phone-add-to-playlist").getUnclippedBoundsInRoot()
        val words = compose.onNodeWithTag("now-playing-artist-album", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val firstLine = title.top + title.height / 4
        assertEquals("two lines of title", firstLine.value, (add.top + add.height / 2).value, 2f)
        assertTrue("$title, $add", title.right <= add.left - 7.dp)
        // V3: the lines under both reach the margin
        assertTrue("$words under $add", words.top >= add.bottom && words.right >= add.right - 1.dp)
    }

    /** V1: the owner's phone, everything the bottom row can hold: the format is whole, the buttons a finger's. */
    @Test @Config(qualifiers = "tr-w360dp-h780dp-xxhdpi")
    fun theFormatIsNeverCut() {
        compose.setContent {
            NagmedarTheme(themeMode = ThemeMode.Dark, inputMode = InputMode.Touch) {
                PhonePlayer(
                    track.copy(bitPerfect = true), { 0.4f }, null, actions, {}, artwork = { size -> Box(Modifier.size(size)) },
                    lyrics = {}, onLyricsShown = {}, canCast = true, onSignalPath = {}, onAddToPlaylist = {},
                )
            }
        }
        fun whole() {
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText("FLAC 24/96", useUnmergedTree = true).assertIsDisplayed()
                .fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
            // (hasVisualOverflow also counts a line a fraction of a pixel higher than its box)
            val text = layouts.single()
            val said = "${text.size}, width overflow ${text.didOverflowWidth}, height ${text.didOverflowHeight}"
            assertFalse("ends in … ($said)", text.isLineEllipsized(0))
            assertEquals("every letter of it ($said)", "FLAC 24/96".length, text.getLineEnd(0, visibleEnd = true))
            assertTrue("inside its box ($said)", text.getLineRight(0) <= text.size.width + 1f)
            for (button in listOf("phone-lyrics", "phone-format")) assertTrue(button, compose.onNodeWithTag(button).getUnclippedBoundsInRoot().height >= 47.5.dp)
        }
        compose.waitForIdle()
        whole()
        // "Bit-perfect" is the first to go: the signal path's window has it
        compose.onNodeWithTag("format-bit-perfect", useUnmergedTree = true).assertIsNotDisplayed()
        val format = compose.onNodeWithTag("phone-format").getUnclippedBoundsInRoot()
        assertEquals("one row", format.top.value, compose.onNodeWithTag("phone-lyrics").getUnclippedBoundsInRoot().top.value, 1f)
        try {
            Sleep.timer.start(30, atTrackEnd = false, fade = false)
            compose.waitForIdle()
            whole()
            val row = compose.onNodeWithTag("phone-format").getUnclippedBoundsInRoot()
            val lyrics = compose.onNodeWithTag("phone-lyrics").getUnclippedBoundsInRoot()
            assertTrue("the buttons under it: $row, $lyrics", lyrics.top >= row.bottom - 1.dp && lyrics.bottom <= 780.dp)
            // with a row of its own there is room for it again
            compose.onNodeWithTag("format-bit-perfect", useUnmergedTree = true).assertIsDisplayed()
        } finally {
            Sleep.timer.cancel()
        }
    }

    private val album = PlaySource(PlayFrom.Album, "Itrî'nin İzinde")

    @Test
    fun theLyricsAreAButtonAndSharingIsInTheMenu() {
        player(track, album)
        compose.onNodeWithTag("phone-lyrics").assertIsNotSelected().performClick()
        compose.onNodeWithContentDescription("Sıradaki").performClick()
        assertEquals(listOf("lyrics true", "queue"), calls)
        compose.onNodeWithContentDescription("Paylaş…").assertDoesNotExist()
        compose.onNodeWithTag("phone-player-more").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Sözler").assertDoesNotExist()
        compose.onNodeWithText("Uyku zamanlayıcısı…").assertExists()
        compose.onNodeWithText("Paylaş…").performClick()
        assertEquals("share", calls.last())
    }

    @Test
    fun whatItPlaysFromOpensIt() {
        player(track, album)
        val source = compose.onNodeWithTag("phone-player-from")
        source.assertHasClickAction()
        assertTrue("a finger's target", source.getUnclippedBoundsInRoot().height >= 47.5.dp)
        source.performClick()
        assertEquals(listOf("from"), calls)
    }

    @Test
    fun theQueueNamesNothingToOpen() {
        player(track, PlaySource(PlayFrom.Queue, ""))
        assertEquals(null, compose.onNodeWithTag("phone-player-from").fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick))
    }

    @Test
    fun aPodcastHasItsOwnButtonsAndItsShow() {
        player(episode, PlaySource(PlayFrom.Podcast, "Gece Kuşları"))
        compose.onNodeWithText("Podcastten çalınıyor", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("phone-player-from").performClick()
        for (music in listOf("Karıştır", "Önceki parça", "Sonraki parça", "Tekrarla", "Sözler")) compose.onNodeWithContentDescription(music).assertDoesNotExist()
        compose.onNodeWithTag("phone-format").assertDoesNotExist()
        compose.onNodeWithTag("player-speed").assertExists()
        compose.onNodeWithTag("player-sleep").assertExists()
        compose.onNodeWithContentDescription("15 saniye geri").performClick()
        compose.onNodeWithContentDescription("30 saniye ileri").performClick()
        // the show's name under the title
        compose.onNodeWithTag("link").performClick()
        // the notes where music has its lyrics
        compose.onNodeWithContentDescription("Bölüm notları").performClick()
        assertEquals(listOf("from", "skip -15", "skip 30", "artist", "notes"), calls)
        // the timer is among the buttons, not in the menu again
        compose.onNodeWithTag("phone-player-more").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Uyku zamanlayıcısı…").assertDoesNotExist()
    }

    private fun swipeTheArtwork(left: Boolean) {
        compose.onNodeWithTag("phone-artwork").performTouchInput { if (left) swipeLeft() else swipeRight() }
        compose.waitForIdle()
    }

    @Test
    fun aSwipeOnTheArtworkChangesTheTrack() {
        player(track, album)
        swipeTheArtwork(left = true)
        swipeTheArtwork(left = false)
        assertEquals(listOf("next", "previous"), calls)
    }

    @Test
    fun afterTheLastTrackASwipeSpringsBack() {
        player(track.copy(transport = PlayingTransport(canNext = false)), album)
        val at = compose.onNodeWithTag("phone-artwork").getUnclippedBoundsInRoot()
        swipeTheArtwork(left = true)
        assertEquals(emptyList<String>(), calls)
        assertEquals("back in its place", at.left.value, compose.onNodeWithTag("phone-artwork").getUnclippedBoundsInRoot().left.value, 0.5f)
        swipeTheArtwork(left = false)
        assertEquals(listOf("previous"), calls)
    }

    @Test
    fun aPodcastsArtworkSwipesNowhere() {
        player(episode, null)
        swipeTheArtwork(left = true)
        swipeTheArtwork(left = false)
        assertEquals(emptyList<String>(), calls)
    }

    /** The artist a list was started from is opened by its own group, before the one its album is filed under. */
    @Test
    fun theSourcesArtistIsAskedForFirst() {
        val link = MusicLink(MusicView.Artists, listOf(MusicLibrary.artistKey("Çeşitli Sanatçılar"), MusicLibrary.artistKey("Deniz Su")))
        assertEquals(listOf("deniz su", "çeşitli sanatçılar"), sourceArtist("Deniz Su", link).keys)
        assertEquals(listOf("deniz su"), sourceArtist("Deniz Su", null).keys)
    }
}
