package app.nagmedar.ui.playback

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.nagmedar.ui.podcast.EpisodeAddresses
import app.nagmedar.ui.podcast.PodcastCenter
import app.nagmedar.ui.podcast.PodcastSettings
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.tools.Settings
import org.videolan.vlc.PlaybackService
import org.videolan.vlc.media.PlaylistManager

/** 1.6.0: what plays, as far as the players' buttons go. */
enum class PlayingKind {
    /** Music, and any file: shuffle, previous, next, repeat. */
    Track,

    /** A podcast's episode: its speed, back and forward by seconds, the sleep timer. */
    Episode,

    /** A stream on the air: play and stop alone; there is nothing before it or after it. */
    Station;

    companion object {
        /** [episode]: the audio of a podcast's episode, streamed or not; [live]: a stream without a length ([PlayingLength.live]). */
        fun of(episode: Boolean, live: Boolean): PlayingKind = when {
            episode -> Episode
            live -> Station
            else -> Track
        }
    }
}

/**
 * 1.6.0 (the owner's findings Y1 and Y9): which buttons the players have for what plays, decided once
 * ([rememberPlayingTransport]) for all of them: the phone's card and full player, the bars, the side panel and its strip.
 */
@Immutable
data class PlayingTransport(
    val kind: PlayingKind = PlayingKind.Track,
    /** Whether a track follows: without one "next" is there but cannot be pressed, and a swipe to it springs back. */
    val canNext: Boolean = true,
    /** The seconds an episode's buttons go, as Settings › Podcasts has them. */
    val backSeconds: Int = 15,
    val forwardSeconds: Int = 30,
    /** The speed an episode plays at. */
    val speed: Float = 1f,
) {
    /** The queue's own steps: an episode and a station have none. */
    val previous: Boolean get() = kind == PlayingKind.Track
    val next: Boolean get() = kind == PlayingKind.Track && canNext
}

/** [PlayingTransport] of [media], which the playback service plays. */
@Composable
fun rememberPlayingTransport(media: MediaWrapper?): PlayingTransport {
    val canNext by PlaylistManager.nextAvailable.collectAsState()
    val episode = rememberIsEpisode(media)
    val live = media != null && PlayingLength.live(media.length, media.uri?.scheme, episode)
    val kind = PlayingKind.of(episode, live)
    if (kind != PlayingKind.Episode) return PlayingTransport(kind, canNext)
    val seconds = rememberSkipSeconds()
    return PlayingTransport(kind, canNext, seconds.first, seconds.second, rememberPlayingSpeed())
}

/**
 * Whether what plays at [location] is a podcast's episode: the one place that says so, for every player and for where a
 * player leads ([PlaybackActions.nowPlayingDestination]). By its address ([EpisodeAddresses]), which knows every episode
 * the app starts, of a show subscribed to or not; [app.nagmedar.ui.podcast.PodcastCenter.playing] would not do: it is a
 * few seconds late, and null for a show that is not subscribed to.
 */
internal fun isEpisode(location: String?): Boolean = EpisodeAddresses.lengthOf(location) != null

/** [isEpisode], and what the player was left with by an earlier run (a downloaded file too) asked of Room, which then tells [EpisodeAddresses]. */
@Composable
private fun rememberIsEpisode(media: MediaWrapper?): Boolean {
    val location = media?.location
    val found = remember(location) { mutableStateOf(false) }
    val app = LocalContext.current.applicationContext
    val known = isEpisode(location)
    LaunchedEffect(location, known) {
        if (location != null && !known) found.value = EpisodeAddresses.ask(app, location) != null
    }
    return known || found.value
}

/** The seconds back and forward of Settings › Podcasts, as they are changed there. */
@Composable
private fun rememberSkipSeconds(): Pair<Int, Int> {
    val app = LocalContext.current.applicationContext
    fun PodcastSettings.seconds() = skipBackSeconds to skipForwardSeconds
    val store = remember(app) { PodcastCenter.settingsStore(app) }
    val seconds by produceState(remember(store) { store.read().seconds() }, store) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> value = store.read().seconds() }
        val prefs = Settings.getInstance(app)
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return seconds
}

/** The speed the service plays at, followed: the show's own is set a moment after its episode starts. */
@Composable
private fun rememberPlayingSpeed(): Float {
    val service by PlaybackService.serviceFlow.collectAsState()
    val speed by produceState(playbackRate(), service) {
        value = playbackRate()
        val from = service ?: return@produceState
        val callback = object : PlaybackService.Callback {
            override fun update() {
                value = playbackRate()
            }

            override fun onMediaEvent(event: IMedia.Event) = Unit

            override fun onMediaPlayerEvent(event: MediaPlayer.Event) {
                if (event.type == MediaPlayer.Event.Playing) value = playbackRate()
            }
        }
        from.addCallback(callback)
        awaitDispose { from.removeCallback(callback) }
    }
    return speed
}
