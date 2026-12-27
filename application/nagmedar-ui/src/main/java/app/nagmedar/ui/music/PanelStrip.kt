package app.nagmedar.ui.music

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import app.nagmedar.ui.R
import app.nagmedar.ui.components.PlayingName
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.rememberNameTurns
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.playback.Artwork
import app.nagmedar.ui.playback.PlayingKind
import app.nagmedar.ui.playback.ProgressHairline
import app.nagmedar.ui.playback.playbackRate
import app.nagmedar.ui.playback.rememberNowPlaying
import app.nagmedar.ui.playback.rememberPlaybackProgress
import app.nagmedar.ui.playback.rememberPlayingLength
import app.nagmedar.ui.playback.rememberPlayingItem
import app.nagmedar.ui.playback.rememberPlayingTransport
import app.nagmedar.ui.theme.NagTheme
import org.videolan.medialibrary.interfaces.media.MediaWrapper

/**
 * 1.6.0 (Y10): what plays, pinned at the foot of the side panel while the panel shows something else (the lyrics, the
 * queue, the signal path, a track's tags): on a tablet's and a DeX window Müzik has no player bar, so without it nothing
 * there played or paused. The cover and the name, which scrolls ([PlayingName]) and leads back to "Şimdi çalıyor"
 * ([onOpen]); previous, play and next, or a podcast's seconds back and forward; the time played as a line over it all.
 * A panel dragged narrow has it without the cover: the name keeps room.
 */
@Composable
internal fun PanelStrip(info: NowPlayingInfo, progress: () -> Float, actions: PanelTransport, onOpen: () -> Unit, artwork: @Composable (Dp) -> Unit, modifier: Modifier = Modifier) {
    val colors = NagTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(NagTheme.dimens.radiusControl)
    Column(modifier.fillMaxWidth().background(colors.surfaceRaised).testTag("panel-strip")) {
        ProgressHairline(progress, info.lengthMs, info.playing, rate = info.rate)
        BoxWithConstraints {
            val cover = maxWidth >= STRIP_COVER_WIDTH
            Row(
                Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(start = 8.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .focusRing(state, shape)
                        .background(stateBackground(state), shape)
                        .nagClickable(interaction, onOpen, onClickLabel = stringResource(R.string.nag_now_playing))
                        .padding(4.dp)
                        .heightIn(min = 44.dp)
                        .testTag("panel-strip-open"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (cover) Box { artwork(STRIP_COVER) }
                    Column(Modifier.weight(1f)) {
                        val turns = rememberNameTurns()
                        PlayingName(info.title, designText(15f, 20f, WideTitleWeight), colors.text, info.playing, hovered = state.hovered, turns = turns)
                        val second = listOfNotNull(info.artist?.takeIf { it.isNotBlank() }, info.album?.takeIf { it.isNotBlank() }).joinToString(" · ")
                        if (second.isNotEmpty()) {
                            PlayingName(second, designText(13f, 18f), colors.textSecondary, info.playing, item = info.title, hovered = state.hovered, turns = turns)
                        }
                    }
                }
                PanelSteps(info.transport, actions) { PlayButton(info.playing, actions.onTogglePlay, 48.dp) }
            }
        }
    }
}

private val STRIP_COVER = 44.dp

/** Narrower than this the strip leaves the cover out. */
private val STRIP_COVER_WIDTH = 320.dp

/** [PanelStrip] on the playback service; nothing while no music (or a podcast) plays. */
@Composable
internal fun MusicPanelStrip(onOpen: () -> Unit) {
    val nowPlaying = rememberNowPlaying()
    val media = nowPlaying.media?.takeIf { it.type == MediaWrapper.TYPE_AUDIO } ?: return
    val progress by rememberPlaybackProgress(nowPlaying)
    val what = rememberPlayingTransport(media)
    val item = rememberPlayingItem(media)
    PanelStrip(
        info = NowPlayingInfo(
            title = item?.nowPlaying ?: item?.title ?: "",
            artist = item?.artist,
            album = if (what.kind == PlayingKind.Episode) null else item?.album,
            format = null,
            lengthMs = rememberPlayingLength(media, nowPlaying.playing),
            playing = nowPlaying.playing,
            rate = playbackRate(),
            transport = what,
        ),
        progress = { progress },
        actions = rememberPanelTransport(),
        onOpen = onOpen,
        artwork = { size -> Artwork(media, size, corner = 8.dp, video = false) },
    )
}
