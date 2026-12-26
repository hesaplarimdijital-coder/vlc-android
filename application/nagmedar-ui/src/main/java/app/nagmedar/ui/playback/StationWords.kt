package app.nagmedar.ui.playback

import androidx.compose.runtime.Immutable
import app.nagmedar.playback.RadioMetadata

/** The two lines a bar names what plays by. */
@Immutable
internal data class BarWords(val title: String, val subtitle: String)

/**
 * 1.6.0: a station on the air as the bars name it, its name never lost: the song its stream says is on, with
 * "Sanatçı · İstasyon" under it (the station alone when the stream names no artist); without a song the station's name,
 * with [onAir] ("Canlı yayın") under it. Before, the second line was only "Şimdi çalıyor" and the song took the
 * station's place. The stream's words are read as the notification and the radio's own strip read them ([RadioMetadata]).
 */
internal fun stationWords(station: String?, nowPlaying: String?, onAir: String): BarWords {
    val display = RadioMetadata.display(station, nowPlaying)
    val line = listOf(display.artist, display.album).filter { it.isNotEmpty() }.joinToString(" · ")
    return BarWords(display.title, if (display.hasTrack && line.isNotEmpty()) line else onAir)
}
