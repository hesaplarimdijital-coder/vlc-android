package app.nagmedar.ui.playback

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.nagmedar.ui.radio.RadioCenter
import app.nagmedar.ui.radio.RadioLibrary
import app.nagmedar.ui.radio.RadioSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.vlc.PlaybackService

/**
 * 1.6.0: what the service says now of the item that plays. A [MediaWrapper] is changed in place by the stream's metadata
 * (a station's next song) and by the player (a length found), which no composition sees; and the queue may hold another
 * object for the same address than the one the players were given (the medialibrary's). The players read this instead.
 */
@Immutable
internal data class PlayingItem(
    val title: String?,
    /** What the stream says is on (ICY). */
    val nowPlaying: String?,
    val artist: String?,
    val album: String?,
    /** The media's own length, else the one the player found; 0: neither knows it. */
    val lengthMs: Long,
    /** The address it plays from, and the playlist that address is an entry of. */
    val address: String?,
    val from: String?,
    /** The station the Radio pages started ([PlaybackService.isRadioPlaying]). */
    val radio: Boolean,
    /** Whether the queue holds other items ([PlaybackService.queueHasOthers]). */
    val others: Boolean,
) {
    companion object {
        /** [media] as [service] has it now; as it is itself while the service plays none or another. */
        fun of(service: PlaybackService?, media: MediaWrapper): PlayingItem {
            val playing = service?.currentMediaWrapper?.takeIf { it == media }
            val now = playing ?: media
            val own = now.length.coerceAtLeast(0L)
            return PlayingItem(
                title = now.title,
                nowPlaying = now.nowPlaying,
                artist = now.artistName,
                album = now.albumName,
                // while it opens the player's length is still the one of what played before
                lengthMs = if (own > 0L || playing == null || service.playlistManager.opening) own else service.length.coerceAtLeast(0L),
                address = now.uri?.toString(),
                from = if (playing != null) service.playlistManager.expandedFrom else null,
                radio = playing != null && service.isRadioPlaying,
                others = playing != null && service.queueHasOthers,
            )
        }
    }
}

/** [PlayingItem] of [media], followed as the service reports: the title, the song, the length, the queue around it. */
@Composable
internal fun rememberPlayingItem(media: MediaWrapper?): PlayingItem? {
    val service by PlaybackService.serviceFlow.collectAsState()
    // the station is said to be the Radio's a moment after it was handed to the service
    val station by RadioSession.playing.collectAsState()
    val item = remember(service, media, station) { mutableStateOf(media?.let { PlayingItem.of(service, it) }) }
    LaunchedEffect(item) {
        val from = service ?: return@LaunchedEffect
        if (media == null) return@LaunchedEffect
        // the service is a moment ahead when the track changes: what it says of the next is not this one's
        from.reports().collect { if (from.currentMediaWrapper == media) item.value = PlayingItem.of(from, media) }
    }
    return item.value
}

/** Each time the service says that something about what plays changed; once at first. */
private fun PlaybackService.reports(): Flow<Unit> = callbackFlow {
    val callback = object : PlaybackService.Callback {
        override fun update() {
            trySend(Unit)
        }

        override fun onMediaEvent(event: IMedia.Event) {
            trySend(Unit)
        }

        override fun onMediaPlayerEvent(event: MediaPlayer.Event) {
            // not the time's, several a second
            when (event.type) {
                MediaPlayer.Event.Playing, MediaPlayer.Event.Paused, MediaPlayer.Event.Stopped, MediaPlayer.Event.LengthChanged -> trySend(Unit)
            }
        }
    }
    addCallback(callback)
    trySend(Unit)
    awaitClose { removeCallback(callback) }
}.conflate()

/**
 * 1.6.0: the name of the station that plays as the owner's list has it (imported, a favourite, one played before), else as
 * the Radio pages started it; null for one of neither. The stream's own title, which libVLC puts in the media's place,
 * is not asked. Only a station ([live]) is looked for.
 */
@Composable
internal fun rememberStationName(item: PlayingItem?, live: Boolean): String? {
    val app = LocalContext.current.applicationContext
    val station by RadioSession.playing.collectAsState()
    val address = item?.takeIf { live }?.let { it.from ?: it.address }
    val saved by produceState<Pair<String, String?>?>(null, address) {
        if (address != null) StationNames.source(app, address).collect { value = address to it }
    }
    if (address == null) return null
    // the answer for the station before this one is not this one's
    return saved?.takeIf { it.first == address }?.second ?: station?.takeIf { sameAddress(it.url, address) }?.station?.name
}

/** The names of the stations the app keeps, by the address each plays from. */
internal object StationNames {
    /** The name kept for the station at an address, as the list changes; null while none is. Replaced in tests. */
    @Volatile
    var source: (Context, String) -> Flow<String?> = { app, address ->
        // the names are an extra: with a database that cannot be read the station has its own
        flow { emitAll(kept(RadioCenter.library(app), address)) }.flowOn(Dispatchers.IO).catch { emit(null) }
    }

    /** The owner's own (imported) name first, then a favourite's, then that of one played. */
    fun kept(library: RadioLibrary, address: String): Flow<String?> =
        combine(library.imported(), library.favourites(), library.recent()) { imported, favourites, recent ->
            (imported.asSequence() + favourites + recent).firstOrNull { sameAddress(it.streamUrl, address) }?.name?.takeIf { it.isNotBlank() }
        }.distinctUntilChanged()
}

/** An address as it was kept, and as a media reports it. */
private fun sameAddress(kept: String, playing: String): Boolean = kept == playing || Uri.parse(kept).toString() == playing
