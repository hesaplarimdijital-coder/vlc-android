package app.nagmedar.ui.music

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.Layout
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.support.v4.media.session.PlaybackStateCompat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.nagmedar.audio.Waveform
import app.nagmedar.ui.R
import app.nagmedar.ui.audio.rememberSignalPath
import app.nagmedar.ui.cast.CastButton
import app.nagmedar.ui.cast.CastDevice
import app.nagmedar.ui.cast.Casting
import app.nagmedar.ui.cast.CastingStrip
import app.nagmedar.ui.cast.rememberCastDevice
import app.nagmedar.ui.cast.rememberCastingEnabled
import app.nagmedar.ui.components.HoverTooltip
import app.nagmedar.ui.components.IconMenuButton
import app.nagmedar.ui.components.LocalPlayerSheet
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.PlayerShared
import app.nagmedar.ui.components.PlayingName
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.playerSharedElement
import app.nagmedar.ui.components.rememberNameTurns
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.covers.CoverTrack
import app.nagmedar.ui.covers.rememberCoverMenu
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.input.ShortcutId
import app.nagmedar.ui.lyrics.PlayingLyricLine
import app.nagmedar.ui.lyrics.PlayingLyrics
import app.nagmedar.ui.playback.Artwork
import app.nagmedar.ui.playback.ChapterStrip
import app.nagmedar.ui.playback.PlayFrom
import app.nagmedar.ui.playback.PlaySource
import app.nagmedar.ui.playback.PlaySources
import app.nagmedar.ui.playback.PlayerBarActions
import app.nagmedar.ui.playback.PlayerLinks
import app.nagmedar.ui.playback.PlayingKind
import app.nagmedar.ui.playback.ProgressTimeline
import app.nagmedar.ui.playback.ServicePlayerBarActions
import app.nagmedar.ui.playback.TimelineStyle
import app.nagmedar.ui.playback.TransportControls
import app.nagmedar.ui.playback.TransportSize
import app.nagmedar.ui.playback.playbackPositionMs
import app.nagmedar.ui.playback.playbackRate
import app.nagmedar.ui.playback.rememberChapterMarks
import app.nagmedar.ui.playback.rememberNowPlaying
import app.nagmedar.ui.tags.TagEditRequest
import app.nagmedar.ui.tags.TagTarget
import app.nagmedar.ui.playback.rememberPlayQueue
import app.nagmedar.ui.playback.rememberPlaybackProgress
import app.nagmedar.ui.playback.rememberPlayingChapters
import app.nagmedar.ui.playback.rememberPlayingLength
import app.nagmedar.ui.playback.rememberPlayingItem
import app.nagmedar.ui.playback.rememberPlayingTransport
import app.nagmedar.ui.rememberNagmedarPreferences
import app.nagmedar.ui.sleep.SleepTimerButton
import app.nagmedar.ui.sleep.SleepTimerDialog
import app.nagmedar.ui.stats.TrackStatsIndex
import app.nagmedar.ui.stats.statsKey
import app.nagmedar.ui.shell.LocalWindowRootInsets
import app.nagmedar.ui.theme.ArtworkAccent
import app.nagmedar.ui.theme.NagMotion
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.visual.PlayingVisualizer
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.tools.Notices
import org.videolan.vlc.media.PlaylistManager

/**
 * S-1002: the phone's music player, over the whole window, on a backdrop tinted from the top with the artwork's colour
 * ([tint]). On top, closing it, what it plays from ([from]: an album, an artist, a playlist, the queue) and its menu
 * (the lyrics, the visualiser, the sleep timer, the equaliser, the rating); the artwork large, settling back a little
 * while paused; the line of the lyrics being sung; the title with the artist and the album, and the button that puts
 * the track in a playlist; a slim timeline over a faint band of the waveform; the controls low, where one thumb reaches
 * them; under them the format, which opens the signal path (1.6.0), where it plays (casting), the lyrics and the queue.
 * 1.6.0: the names are whole: the title takes two lines where one does not hold it, the artist and the album stand under
 * each other, and what is still too long scrolls ([PlayingName]); what it plays from opens on a tap ([onOpenFrom]); a
 * podcast's episode has the same page with its own buttons ([NowPlayingInfo.transport]: its speed, back and forward by
 * seconds, the sleep timer) and without what is music's (the lyrics, the stars, the format). The artwork swiped left plays the next track and right the previous; a pull down, or Back, closes
 * the player: in the phone's expanding sheet ([LocalPlayerSheet]) the sheet's own drag and Back do, so that the
 * player goes down with the finger in one piece (1.0); 1.0.3: standing alone, the window it lies in pulls it as a sheet
 * ([WindowPlayer]). Held sideways, the artwork is on the left and the rest beside it. The artist and the album open their
 * tracks in the music view ([onOpenArtist], [onOpenAlbum]). The same artwork, words and controls as the lock screen's,
 * from the same media session.
 *
 * 1.0.2, the big player of a tablet and a desktop window (both sides at least [BIG_MIN]): wider than high, the artwork
 * as large as the height allows on the left and the words and the controls in a column of a reading width beside it,
 * the pair centred under the top row; upright, the phone's composition scaled up. Larger words and controls, for a
 * screen seen from further away.
 */
@Composable
fun PhonePlayer(
    info: NowPlayingInfo,
    progress: () -> Float,
    waveform: Waveform?,
    actions: PlayerBarActions,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    shuffling: Boolean = false,
    repeating: Boolean = false,
    artwork: @Composable (Dp) -> Unit = {},
    /** S-808: "Puan ver…" in the menu, which rates what plays; null for what is not rated (a stream). */
    onRate: (() -> Unit)? = null,
    /** S-1004: the track's lyrics, in place of the artwork while [lyricsShown]; the menu turns them on and off. */
    lyrics: (@Composable (Modifier) -> Unit)? = null,
    lyricsShown: Boolean = false,
    onLyricsShown: ((Boolean) -> Unit)? = null,
    /** S-1302: VLC's casting setting is on: the bottom row has the cast button. */
    canCast: Boolean = false,
    /** S-1302: the device a renderer plays the track on; null while it plays here. */
    casting: CastDevice? = null,
    onStopCasting: () -> Unit = {},
    /** S-611: the visualiser, in place of the artwork while [visualizerShown] (the lyrics come first); the menu turns it on and off. */
    visualizer: (@Composable (Modifier) -> Unit)? = null,
    visualizerShown: Boolean = false,
    onVisualizerShown: ((Boolean) -> Unit)? = null,
    repeatOne: Boolean = false,
    onOpenArtist: (() -> Unit)? = null,
    /** 1.6.0: the playing episode's page ("Bölüm notları"). */
    onNotes: (() -> Unit)? = null,
    onOpenAlbum: (() -> Unit)? = null,
    /** The artwork's colour ([rememberArtworkColor]); null: the plain background. */
    tint: Color? = null,
    /** Where what plays comes from; null: "Şimdi çalıyor". */
    from: PlaySource? = null,
    /** 1.6.0: opens [from]: the album, the artist, the playlist, the show. */
    onOpenFrom: (() -> Unit)? = null,
    /** S-1004: the line of the synced lyrics being sung, under the artwork (a tap opens the lyrics); null for none. */
    lyricLine: (@Composable (Modifier) -> Unit)? = null,
    /** S-804: the round button beside the title, which puts what plays in a playlist. */
    onAddToPlaylist: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    /** 1.6.0: the format opens the signal path. */
    onSignalPath: (() -> Unit)? = null,
    /** The equaliser's page, from the menu. */
    onEqualizer: (() -> Unit)? = null,
    /** The player has the whole window: its backdrop goes on under the system's bars. */
    edgeToEdge: Boolean = false,
    /** 1.0.2: a desktop window's caption bar is this high above the player: its backdrop goes on under it. */
    captionAbove: Dp = 0.dp,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val res = LocalContext.current.resources
    // in the phone's sheet, Back is the sheet's (1.0); standing alone, the player's own (a window's goes first)
    val hosted = LocalPlayerSheet.current != null
    if (!hosted) BackHandler(onBack = onClose)
    // S-1007: the sleep timer's window, from the menu
    var sleepOpen by rememberSaveable { mutableStateOf(false) }
    val top = remember(colors, tint) { tint?.let { backdropTop(colors, it) } }
    // what the window's root keeps clear (1.0.3: the system's buttons are the shell's, the player reaches behind them)
    val insets = LocalWindowRootInsets.current?.padding ?: WindowInsets.safeDrawing
    // 1.2.0: what plays, when it is a file whose tags can be edited
    val playingMedia = rememberNowPlaying().media
    val podcast = info.transport.kind == PlayingKind.Episode
    val editTarget = remember(playingMedia, podcast) {
        playingMedia?.takeIf { !podcast }?.takeIf { it.type == MediaWrapper.TYPE_AUDIO }?.let { media -> media.uri?.toString()?.let { TagTarget.of(it, media.title, media.artistName) } }
    }
    val menu: () -> List<MenuEntry> = {
        listOfNotNull(
            // S-611: the lyrics come first; turned on, the visualiser takes their place
            if (visualizer != null && onVisualizerShown != null) {
                MenuEntry.Item(
                    res.getString(R.string.nag_vis_title),
                    {
                        onVisualizerShown(!visualizerShown || lyricsShown)
                        if (lyricsShown) onLyricsShown?.invoke(false)
                    },
                    icon = NagIcons.Visualizer,
                    checked = visualizerShown && !lyricsShown,
                )
            } else {
                null
            },
            // 1.6.0: a podcast has it among its buttons
            if (podcast) null else MenuEntry.Item(res.getString(R.string.nag_sc_sleep_timer), { sleepOpen = true }, icon = NagIcons.Sleep),
            onEqualizer?.let { MenuEntry.Item(res.getString(R.string.nag_sc_equalizer), it, icon = NagIcons.Equalizer) },
            // S-808
            onRate?.let { MenuEntry.Item(res.getString(R.string.nag_rate), it, icon = NagIcons.Star) },
            // 1.2.0: the tag editor on what plays, a page over the window
            editTarget?.let { target -> MenuEntry.Item(res.getString(R.string.nag_tag_edit), { TagEditRequest.openPage(listOf(target)) }, icon = NagIcons.Edit) },
            // 1.6.0: from the bottom row, where the lyrics are now
            onShare?.let { MenuEntry.Item(res.getString(R.string.nag_player_share), it, icon = NagIcons.Share) },
        )
    }
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .drawBehind {
                // with the whole window, under the system's bars too: the backdrop has no seam; a desktop window's
                // caption bar over it has it too
                val above = (if (edgeToEdge) insets.getTop(this).toFloat() else 0f) + captionAbove.toPx()
                val below = if (edgeToEdge) insets.getBottom(this).toFloat() else 0f
                val left = if (edgeToEdge) insets.getLeft(this, layoutDirection).toFloat() else 0f
                val right = if (edgeToEdge) insets.getRight(this, layoutDirection).toFloat() else 0f
                val origin = Offset(-left, -above)
                val area = Size(size.width + left + right, size.height + above + below)
                if (top == null) {
                    drawRect(colors.background, origin, area)
                } else {
                    drawRect(Brush.verticalGradient(0f to top, FADE to colors.background, startY = -above, endY = size.height + below), origin, area)
                }
            }
            // over the window: nothing under it takes a touch
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("phone-player"),
    ) {
        val sideways = maxWidth > maxHeight && maxHeight < SIDEWAYS_MAX_HEIGHT && maxWidth >= SIDEWAYS_MIN_WIDTH
        // 1.0.2: a tablet's and a desktop's window, wider than high or upright
        val big = minOf(maxWidth, maxHeight) >= BIG_MIN
        val wide = big && maxWidth > maxHeight
        val narrow = maxWidth < NARROW_WIDTH
        val gutter = when {
            big -> BIG_GUTTER
            narrow -> dimens.gapL
            else -> dimens.gapXl
        }
        val transport = when {
            big -> TransportSize.Large
            narrow || sideways -> TransportSize.Narrow
            else -> TransportSize.Phone
        }
        val parts = PlayerParts(
            info = info,
            actions = actions,
            onClose = onClose,
            artwork = artwork,
            stage = when {
                lyrics != null && lyricsShown -> lyrics
                visualizer != null && visualizerShown -> visualizer
                else -> null
            },
            lyricLine = lyricLine.takeIf { !(lyrics != null && lyricsShown) },
            links = Links(onOpenArtist, onOpenAlbum),
            onAddToPlaylist = onAddToPlaylist,
            big = big,
            artworkMax = when {
                wide -> WIDE_ARTWORK_MAX
                big -> BIG_ARTWORK_MAX
                else -> ARTWORK_MAX
            },
        )
        val topRow: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth().padding(vertical = dimens.gapXs), verticalAlignment = Alignment.CenterVertically) {
                NagIconButton(NagIcons.ChevronDown, stringResource(R.string.nag_player_close), onClose, modifier = Modifier.testTag("phone-player-close"))
                Overline(from, info.playing, onOpenFrom, Modifier.weight(1f).padding(horizontal = dimens.gapXs))
                IconMenuButton(NagIcons.MoreVertical, stringResource(R.string.nag_more_actions), menu, modifier = Modifier.testTag("phone-player-more"))
            }
            // S-1302
            if (casting != null) CastingStrip(casting, onStopCasting, Modifier.padding(bottom = dimens.gapS))
        }
        val controls: @Composable ColumnScope.() -> Unit = {
            ProgressTimeline(
                progress, info.lengthMs, actions::seekTo,
                playing = info.playing, rate = info.rate, waveform = waveform,
                marks = rememberChapterMarks(info.chapters, info.lengthMs), style = TimelineStyle.Phone,
                label = stringResource(R.string.nag_music_waveform),
                // 1.0.3: a file of an unknown length shows the time played alone
                elapsed = ::playbackPositionMs,
            )
            // S-1104: the chapters of a podcast episode
            ChapterStrip(info.chapters, info.lengthMs, progress, actions::stepChapter, actions::seekToMs, playing = info.playing)
            // the controls, low: the thumb's
            TransportControls(
                playing = info.playing,
                shuffling = shuffling,
                repeating = repeating,
                actions = actions,
                modifier = Modifier.fillMaxWidth().padding(vertical = dimens.gapS),
                size = transport,
                repeatOne = repeatOne,
                horizontalArrangement = Arrangement.SpaceBetween,
                transport = info.transport,
            )
            BottomRow(
                info, actions, canCast || casting != null, casting, onSignalPath,
                lyricsShown = lyricsShown,
                onLyrics = onLyricsShown?.takeIf { lyrics != null }?.let { show -> { show(!lyricsShown) } },
                onNotes = onNotes,
            )
        }
        if (wide) {
            // 1.0.2: the top row across the window; under it the artwork as large as the height allows and the words
            // and the controls beside it at a reading width, the pair in the middle
            Column(Modifier.fillMaxSize().padding(horizontal = gutter)) {
                topRow()
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(bottom = dimens.gapXl), contentAlignment = Alignment.Center) {
                    val column = (maxWidth * WIDE_CONTROLS_SHARE).coerceIn(WIDE_CONTROLS_MIN, WIDE_CONTROLS_MAX)
                    val gap = (maxWidth * WIDE_GAP_SHARE).coerceIn(dimens.gapXl, WIDE_GAP_MAX)
                    val side = minOf(maxHeight, maxWidth - column - gap, WIDE_ARTWORK_MAX).coerceAtLeast(0.dp)
                    val high = maxHeight
                    Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                        Stage(parts, Modifier.size(side))
                        // a window too low for all of it scrolls
                        Column(Modifier.width(column).heightIn(max = high).verticalScroll(rememberScrollState()).testTag("player-controls")) {
                            parts.lyricLine?.invoke(Modifier.fillMaxWidth())
                            TitleRow(parts)
                            Spacer(Modifier.height(dimens.gapL))
                            controls()
                        }
                    }
                }
            }
        } else if (sideways) {
            // held sideways: the artwork on the left, as high as the window, the rest beside it, keeping its width (at
            // most a reading width: the pair in the middle of a wide and low desktop window)
            val high = maxHeight - dimens.gapS * 2
            val side = minOf(high, maxWidth - gutter * 2 - dimens.gapXl - SIDEWAYS_CONTROLS_WIDTH).coerceAtLeast(0.dp)
            Row(
                Modifier.fillMaxSize().padding(horizontal = gutter, vertical = dimens.gapS),
                horizontalArrangement = Arrangement.spacedBy(dimens.gapXl, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Stage(parts, Modifier.size(side))
                // spread over the height; a window too low for it scrolls
                Column(
                    Modifier.weight(1f, fill = false).widthIn(max = WIDE_CONTROLS_MAX).fillMaxHeight().verticalScroll(rememberScrollState()).heightIn(min = high),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    topRow()
                    Column {
                        parts.lyricLine?.invoke(Modifier.fillMaxWidth())
                        TitleRow(parts)
                    }
                    Column(content = controls)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(horizontal = gutter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                topRow()
                Stage(parts, Modifier.fillMaxWidth().weight(1f).padding(vertical = dimens.gapS))
                Column(Modifier.widthIn(max = if (big) BIG_ARTWORK_MAX else CONTENT_MAX_WIDTH).fillMaxWidth().padding(bottom = if (big) dimens.gapXl else dimens.gapS)) {
                    parts.lyricLine?.invoke(Modifier.fillMaxWidth())
                    TitleRow(parts)
                    controls()
                }
            }
        }
    }
    if (sleepOpen) SleepTimerDialog { sleepOpen = false }
}

/** What the player's parts share, whichever way the phone is held. */
private class PlayerParts(
    val info: NowPlayingInfo,
    val actions: PlayerBarActions,
    val onClose: () -> Unit,
    val artwork: @Composable (Dp) -> Unit,
    /** The lyrics or the visualiser in the artwork's place; null: the artwork. */
    val stage: (@Composable (Modifier) -> Unit)?,
    val lyricLine: (@Composable (Modifier) -> Unit)?,
    val links: Links,
    val onAddToPlaylist: (() -> Unit)?,
    /** A tablet's or a desktop's big player (1.0.2): larger words. */
    val big: Boolean,
    /** The artwork grows no larger than this. */
    val artworkMax: Dp,
)

/**
 * "Albümden çalınıyor" over the album's name; "Şimdi çalıyor" alone when the queue does not say where from. 1.6.0: it
 * opens what it names ([onOpen]).
 */
@Composable
private fun Overline(from: PlaySource?, playing: Boolean, onOpen: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = NagTheme.colors
    val label = when (from?.from) {
        PlayFrom.Album -> R.string.nag_player_from_album
        PlayFrom.Artist -> R.string.nag_player_from_artist
        PlayFrom.Playlist -> R.string.nag_player_from_playlist
        PlayFrom.Queue -> R.string.nag_player_from_queue
        PlayFrom.Podcast -> R.string.nag_player_from_podcast
        null -> R.string.nag_now_playing
    }
    val name = from?.name?.takeIf { it.isNotBlank() }
    val opens = when (from?.from) {
        PlayFrom.Album -> R.string.nag_music_open_album
        PlayFrom.Artist -> R.string.nag_music_open_artist
        PlayFrom.Playlist -> R.string.nag_player_open_list
        PlayFrom.Podcast -> R.string.nag_player_open_show
        PlayFrom.Queue, null -> null
    }
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(NagTheme.dimens.radiusControl)
    val link = if (onOpen == null || name == null || opens == null) {
        Modifier.semantics(mergeDescendants = true) {}
    } else {
        Modifier
            .heightIn(min = NagTheme.dimens.minTarget)
            .focusRing(state, shape)
            .background(stateBackground(state), shape)
            .nagClickable(interaction, onOpen, onClickLabel = stringResource(opens))
    }
    Column(modifier.then(link).testTag("phone-player-from"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (name == null) {
            Text(stringResource(label), style = NagTheme.type.bodyStrong, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        } else {
            Text(stringResource(label), style = NagTheme.type.labelSmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            PlayingName(name, NagTheme.type.bodyStrong, colors.text, playing, hovered = state.hovered)
        }
    }
}

/**
 * The artwork, as large as the room allows (it comes forward while playing, settles back paused): swiped sideways it
 * changes the track; a drag down is the sheet's or the window's around the player, which closes it. Or the lyrics or
 * the visualiser in its place, which take their own touches. 1.0.3: on a phone the artwork flies from the mini
 * player's as the player opens ([playerSharedElement]). 1.6.0: it changes the track only while there is one to change to:
 * with nothing after the last, and under a podcast's episode, it gives a little and springs back.
 */
@Composable
private fun Stage(parts: PlayerParts, modifier: Modifier) {
    val stage = parts.stage
    if (stage != null) {
        stage(modifier)
        return
    }
    val dimens = NagTheme.dimens
    val motion = NagTheme.motion
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val swipe = remember { Animatable(0f) }
    // a swipe that changed the track: the artwork as it was when let go stays there and fades over the next one, which
    // is in its place at once, so the page never shows its background between them (the picture is kept while swiping)
    val picture = rememberGraphicsLayer()
    var handing by remember { mutableStateOf(false) }
    val leaving = remember { Animatable(1f) }
    var handover by remember { mutableStateOf<Job?>(null) }
    val latestActions by rememberUpdatedState(parts.actions)
    val steps by rememberUpdatedState(parts.info.transport)
    val latestClose by rememberUpdatedState(parts.onClose)
    val next = stringResource(R.string.nag_next)
    val previous = stringResource(R.string.nag_previous)
    val close = stringResource(R.string.nag_player_close)
    val settle = motion.spatial(NagMotion.PIXEL)
    BoxWithConstraints(
        modifier
            .semantics {
                customActions = listOfNotNull(
                    if (steps.next) CustomAccessibilityAction(next) { latestActions.next(); true } else null,
                    if (steps.previous) CustomAccessibilityAction(previous) { latestActions.previous(); true } else null,
                    CustomAccessibilityAction(close) { latestClose(); true },
                )
            }
            // only the sideways swipe is the artwork's: a drag down moves the sheet or the window around the player
            .pointerInput(Unit) {
                val sideways = with(density) { SWIPE.toPx() }
                var dx = 0f
                val start: (Offset) -> Unit = {
                    dx = 0f
                    // a swipe again before the last one's picture has gone: it goes now
                    if (handover?.isActive == true) {
                        handover?.cancel()
                        scope.launch { swipe.snapTo(0f) }
                    }
                }
                val end: () -> Unit = {
                    val change: (() -> Unit)? = when {
                        dx <= -sideways && steps.next -> latestActions::next
                        dx >= sideways && steps.previous -> latestActions::previous
                        else -> null
                    }
                    if (change != null) {
                        handover = scope.launch {
                            handing = true
                            leaving.snapTo(1f)
                            change()
                            try {
                                leaving.animateTo(0f, motion.exit(NagMotion.MEDIUM))
                            } finally {
                                handing = false
                            }
                            swipe.snapTo(0f)
                        }
                    } else {
                        // back to rest on the spatial spring
                        scope.launch { swipe.animateTo(0f, settle) }
                    }
                }
                val cancel: () -> Unit = { scope.launch { swipe.animateTo(0f, settle) } }
                detectHorizontalDragGestures(onDragStart = start, onDragEnd = end, onDragCancel = cancel) { change, amount ->
                    change.consume()
                    dx += amount
                    val goes = if (dx < 0f) steps.next else steps.previous
                    val moved = if (goes) dx else dx * RESISTED
                    scope.launch { swipe.snapTo(moved) }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val side = minOf(maxWidth, maxHeight, parts.artworkMax)
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        // playing, the artwork comes forward; paused, it settles back a little
        val scale by animateFloatAsState(if (parts.info.playing) 1f else PAUSED_SCALE, motion.emphasized(), label = "artwork")
        val lift by animateDpAsState(if (parts.info.playing) dimens.gapXl else dimens.gapXs, motion.emphasized(), label = "lift")
        Box(
            Modifier
                // 1.0.3: on a phone it flies from the mini player's artwork as the player opens, and back
                .playerSharedElement(PlayerShared.Artwork, RoundedCornerShape(dimens.radiusCard))
                .offset { IntOffset(if (handing) 0 else swipe.value.roundToInt(), 0) }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    // swiped aside, it fades as it goes
                    alpha = if (handing) 1f else 1f - (abs(swipe.value) / widthPx).coerceIn(0f, SWIPE_FADE)
                    rotationZ = if (handing) 0f else swipe.value / widthPx * 4f
                }
                .shadow(lift, RoundedCornerShape(dimens.radiusCard), clip = false)
                .drawWithContent {
                    if (!handing && swipe.value != 0f) {
                        picture.record { this@drawWithContent.drawContent() }
                        drawLayer(picture)
                    } else {
                        drawContent()
                    }
                }
                .testTag("phone-artwork"),
        ) { parts.artwork(side) }
        if (handing) {
            Box(
                Modifier
                    .size(side)
                    .offset { IntOffset(swipe.value.roundToInt(), 0) }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - (abs(swipe.value) / widthPx).coerceIn(0f, SWIPE_FADE)) * leaving.value
                        rotationZ = swipe.value / widthPx * 4f
                    }
                    .drawBehind { drawLayer(picture) },
            )
        }
    }
}

/**
 * The title with the artist and the album under it (links to their tracks), and the round "Listeye ekle…". 1.6.0: the
 * title on two lines where one does not hold it; still too long, it scrolls, and the line under it after it. The button stands level with
 * the title's first line, however many lines there are, and the words keep clear of it.
 */
@Composable
private fun TitleRow(parts: PlayerParts) {
    val colors = NagTheme.colors
    val title = if (parts.big) NagTheme.type.display.copy(fontSize = NagTheme.type.size(BIG_TITLE_SP), lineHeight = NagTheme.type.size(BIG_TITLE_SP * 1.25f)) else NagTheme.type.headline
    val add = parts.onAddToPlaylist
    val target = NagTheme.dimens.minTarget.coerceAtLeast(NagTheme.dimens.controlHeight)
    // how much lower the button's middle is than the first line's (large letters: higher)
    val lower = if (add == null) 0.dp else (target - with(LocalDensity.current) { title.lineHeight.toDp() }) / 2
    // what the title keeps free for the button; 1.6.0: the lines under it reach the margin where the button does not reach them
    val clear = if (add != null) target + NagTheme.dimens.gapS else 0.dp
    Box(Modifier.fillMaxWidth()) {
        // another track's words cross-fade in, as its artwork does
        Crossfade(
            Triple(parts.info.title, parts.info.artist, parts.info.album),
            Modifier.fillMaxWidth().padding(top = lower.coerceAtLeast(0.dp)),
            animationSpec = NagTheme.motion.standard(NagMotion.MEDIUM),
            label = "title",
        ) { (name, artist, album) ->
            val turns = rememberNameTurns()
            var titleHeight by remember { mutableIntStateOf(0) }
            Column {
                PlayingName(
                    name,
                    style = title,
                    color = colors.text,
                    playing = parts.info.playing,
                    // 1.0.3: on a phone it flies from the mini player's title as the player opens
                    modifier = Modifier.padding(end = clear).onSizeChanged { titleHeight = it.height }.playerSharedElement(PlayerShared.Title).testTag("phone-title"),
                    lines = 2,
                    turns = turns,
                )
                val words = if (parts.big) {
                    NagTheme.type.body.copy(fontSize = NagTheme.type.size(BIG_ARTIST_SP), lineHeight = NagTheme.type.size(BIG_ARTIST_SP * 1.35f))
                } else {
                    NagTheme.type.body
                }
                // a link's words stand in the middle of a finger's target, so much lower than the title's end
                val linked = (if (artist != null) parts.links.artist else parts.links.album) != null
                val under = with(LocalDensity.current) {
                    val air = if (linked) ((NagTheme.dimens.minTarget - words.lineHeight.toDp()) / 2).coerceAtLeast(0.dp) else 0.dp
                    lower.coerceAtLeast(0.dp) + titleHeight.toDp() + air >= target
                }
                PlayingArtistAlbum(parts.info.copy(title = name, artist = artist, album = album), parts.links, words, turns, Modifier.padding(end = if (under) 0.dp else clear))
            }
        }
        if (add != null) {
            RoundIconButton(
                NagIcons.PlaylistAdd, stringResource(R.string.nag_pl_add), add,
                Modifier.align(Alignment.TopEnd).padding(top = (-lower).coerceAtLeast(0.dp)).testTag("phone-add-to-playlist"),
            )
        }
    }
}

/** An icon in a ring, in a finger's target: the title's "Listeye ekle…". */
@Composable
private fun RoundIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    Box(
        modifier
            .size(dimens.minTarget.coerceAtLeast(dimens.controlHeight))
            .nagClickable(interaction, onClick, onClickLabel = contentDescription),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(dimens.iconLarge + dimens.gapM)
                .focusRing(state, CircleShape)
                .background(stateBackground(state), CircleShape)
                .border(RING, colors.textSecondary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = contentDescription, tint = colors.text, modifier = Modifier.size(dimens.icon))
        }
        HoverTooltip(state.hovered && !state.pressed, contentDescription, null, focused = state.focused && !state.pressed)
    }
}

/**
 * The format on the left (1.6.0: the file's alone; a tap opens the signal path, which has the output); on the right the
 * sleep timer's time while it runs (S-1007), the cast button (S-1302), the lyrics (S-1004; 1.6.0: from the menu, in
 * sharing's place) and the queue. A podcast's episode has neither the format nor the lyrics, but its notes in their
 * place ([onNotes]), and its timer above.
 */
@Composable
private fun BottomRow(
    info: NowPlayingInfo,
    actions: PlayerBarActions,
    cast: Boolean,
    casting: CastDevice?,
    onSignalPath: (() -> Unit)?,
    lyricsShown: Boolean,
    onLyrics: (() -> Unit)?,
    onNotes: (() -> Unit)?,
) {
    val dimens = NagTheme.dimens
    val podcast = info.transport.kind == PlayingKind.Episode
    // 1.6.0: where the buttons leave no room for the whole format they stand in a row of their own under it
    val buttons: @Composable () -> Unit = { Row(verticalAlignment = Alignment.CenterVertically) {
        if (!podcast) SleepTimerButton(onlyWhileRunning = true)
        if (cast) CastButton(casting, actions::cast)
        if (onLyrics != null && !podcast) {
            NagIconButton(
                NagIcons.Lyrics, stringResource(R.string.nag_lyrics_title), onLyrics,
                modifier = Modifier.semantics { selected = lyricsShown }.testTag("phone-lyrics"),
                selected = lyricsShown,
            )
        }
        if (onNotes != null && podcast) {
            NagIconButton(NagIcons.Lyrics, stringResource(R.string.nag_player_notes), onNotes, modifier = Modifier.testTag("phone-notes"))
        }
        NagIconButton(NagIcons.Queue, stringResource(R.string.nag_queue_title), actions::openQueue, shortcut = ShortcutId.PlayQueue)
    } }
    Layout(
        contents = listOf({ if (info.format != null && !podcast) FormatMark(info.format, info.bitPerfect, onSignalPath, Modifier.testTag("phone-format")) }, buttons),
        modifier = Modifier.fillMaxWidth(),
    ) { (marks, rows), constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val end = rows.first().measure(loose)
        val mark = marks.firstOrNull()
        val beside = width - end.width - dimens.gapS.roundToPx()
        val wraps = mark != null && mark.minIntrinsicWidth(Constraints.Infinity) > beside
        val start = mark?.measure(loose.copy(maxWidth = if (wraps) width else beside))
        val first = if (wraps) start!!.height else maxOf(start?.height ?: 0, end.height)
        layout(width, if (wraps) first + end.height else first) {
            start?.placeRelative(0, (first - start.height) / 2)
            end.placeRelative(width - end.width, if (wraps) first else (first - end.height) / 2)
        }
    }
}

/** How small the artwork settles while paused. */
private const val PAUSED_SCALE = 0.88f

/** How far the artwork fades as it is swiped aside. */
private const val SWIPE_FADE = 0.6f

/** How much of the finger's way the artwork follows towards a side with no track. */
private const val RESISTED = 1f / 3f

/** A sideways swipe this long changes the track. */
private val SWIPE = 80.dp

/** The artwork and the rows under it grow no larger than this (a phone, a small tablet held upright). */
private val ARTWORK_MAX = 560.dp
private val CONTENT_MAX_WIDTH = 560.dp

/** 1.0.2: a window at least this wide and high has the big player (a tablet's, a desktop's), its gutters this wide. */
private val BIG_MIN = 600.dp
private val BIG_GUTTER = 48.dp

/** The big player's title and its artist and album, in sp (and the window's step): read from a few steps away. */
private const val BIG_TITLE_SP = 32f
private const val BIG_ARTIST_SP = 20f

/** The big player upright: the artwork and the rows under it grow no larger than this. */
private val BIG_ARTWORK_MAX = 680.dp

/** The big player wider than high: the artwork's largest side; the column beside it, its share of the width between these; the gap between them. */
private val WIDE_ARTWORK_MAX = 760.dp
private const val WIDE_CONTROLS_SHARE = 0.38f
private val WIDE_CONTROLS_MIN = 360.dp
private val WIDE_CONTROLS_MAX = 520.dp
private const val WIDE_GAP_SHARE = 0.05f
private val WIDE_GAP_MAX = 96.dp

/** Narrower than this, the gutters and the controls are smaller. */
private val NARROW_WIDTH = 360.dp

/** Wider than high, lower than this and at least this wide: a phone held sideways; the controls keep this much width beside the artwork. */
private val SIDEWAYS_MAX_HEIGHT = 600.dp
private val SIDEWAYS_MIN_WIDTH = 560.dp
private val SIDEWAYS_CONTROLS_WIDTH = 320.dp

/** How far down the artwork's colour fades into the background. */
private const val FADE = 0.75f

/** The ring of the round button. */
private val RING = 1.5.dp

/**
 * The phone player on the playback service; [onQueue] opens "Sıradaki" over it, [onFullScreenLyrics] the lyrics over
 * the whole window (S-1004; the line under the artwork too), [onFullScreenVisualizer] the visualiser (S-611),
 * [onEqualizer] the equaliser's page; [fullWindow]: the player has the whole window (a phone's). Nothing without music.
 * 1.0.2: also the big player of a tablet and a desktop window ([WindowPlayer], which pulls it down as a sheet), with a
 * desktop window's caption bar above it ([captionAbove]).
 */
@Composable
fun PhonePlayerHost(
    onClose: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier,
    onFullScreenLyrics: (() -> Unit)? = null,
    onFullScreenVisualizer: (() -> Unit)? = null,
    onEqualizer: (() -> Unit)? = null,
    fullWindow: Boolean = false,
    captionAbove: Dp = 0.dp,
) {
    val context = LocalContext.current
    val prefs = rememberNagmedarPreferences()
    val nowPlaying = rememberNowPlaying()
    val media = nowPlaying.media?.takeIf { it.type == MediaWrapper.TYPE_AUDIO }
    if (media == null) {
        // the music stopped, or a video took over: nothing to show
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val progress by rememberPlaybackProgress(nowPlaying)
    // the phone's player, composed while it waits: the waveform is measured for a track once the player is out
    val sheet = LocalPlayerSheet.current
    val waveform = rememberWaveform(media.uri?.toString()) { sheet?.shown != false }
    val path = rememberSignalPath()
    val shuffling by PlaylistManager.shuffling.collectAsState()
    val repeating by PlaylistManager.repeating.collectAsState()
    // S-808: its stars
    val stats by TrackStatsIndex.stats.collectAsState()
    LaunchedEffect(Unit) { TrackStatsIndex.follow(context) }
    // 1.6.0: what plays decides the buttons; an episode is no music of the library: no stars, no lyrics, no playlist
    val what = rememberPlayingTransport(media)
    val item = rememberPlayingItem(media)
    val podcast = what.kind == PlayingKind.Episode
    val key = if (podcast) null else statsKey(media)
    val latestQueue by rememberUpdatedState(onQueue)
    // S-1004: the lyrics in place of the artwork, until turned off
    var lyricsShown by rememberSaveable { mutableStateOf(false) }
    // S-804, S-808: the playlists' and the rating's windows
    var adding by remember { mutableStateOf(false) }
    var rating by remember { mutableStateOf(false) }
    // 1.6.0: the signal path's, from the format
    var signalPath by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val track = remember(media) { media.toTrack(null) }
    val coverMenu = rememberCoverMenu(remember(media) { CoverTrack.of(media) })
    val coverLabel = stringResource(R.string.nag_cover_menu)
    val actions = remember(context) { ServicePlayerBarActions(context, { latestQueue() }) }
    val artistLink = remember(media) { MusicLinks.artistOf(media) }
    val albumLink = remember(media) { MusicLinks.albumOf(media) }
    // where it plays from: the album, artist or playlist the queue was started from, while it plays one of theirs
    val queue = rememberPlayQueue()
    val started = PlaySources.started
    val from = remember(started, media, queue.entries, podcast) {
        if (podcast) {
            PlaySource(PlayFrom.Podcast, media.artistName.orEmpty())
        } else {
            PlaySources.playingFrom(started, PlaySources.locationOf(media), queue.entries.mapNotNull { entry -> entry.media?.let(PlaySources::locationOf) })
        }
    }
    // 1.6.0 (D4): the album's and the artist's as their names under the title, a playlist by its name
    val openFrom: (() -> Unit)? = when (from?.from) {
        PlayFrom.Album -> albumLink?.let { link -> { MusicLinks.open(link) } }
        PlayFrom.Artist -> ({ MusicLinks.open(sourceArtist(from.name, artistLink)) })
        PlayFrom.Playlist -> ({ PlayerLinks.openPlaylist(from.name) })
        PlayFrom.Podcast -> PlayerLinks::openShow
        PlayFrom.Queue, null -> null
    }
    val tint = rememberArtworkColor(media)
    // Desktop Kit 1.0: the player takes the artwork's accent too; in the phone's sheet it has it from the mini player's
    // (PlayerBar), standing alone (a tablet's overlay) from its own
    AccentUnless(sheet != null, tint) {
        PhonePlayer(
            info = NowPlayingInfo(
                title = item?.nowPlaying ?: item?.title ?: "",
                artist = item?.artist,
                album = if (podcast) null else item?.album,
                format = path?.let { formatLine(it) },
                // 1.0.3: the player's length for a file the library has none for
                lengthMs = rememberPlayingLength(media, nowPlaying.playing),
                playing = nowPlaying.playing,
                rating = key?.let { stats[it]?.rating ?: 0 },
                chapters = rememberPlayingChapters(),
                rate = playbackRate(),
                bitPerfect = path?.bitPerfect == true,
                transport = what,
            ),
            progress = { progress },
            waveform = waveform,
            actions = actions,
            onClose = onClose,
            modifier = modifier,
            shuffling = shuffling,
            repeating = repeating != PlaybackStateCompat.REPEAT_MODE_NONE,
            repeatOne = repeating == PlaybackStateCompat.REPEAT_MODE_ONE,
            // S-1006: the album's cover changed from its menu (a long press)
            artwork = { size ->
                ContextMenuArea(coverMenu, accessibilityLabel = coverLabel) { Artwork(media, size, corner = NagTheme.dimens.radiusCard, video = false, crossfade = true) }
            },
            onRate = key?.let { { rating = true } },
            lyrics = if (podcast) null else ({ lyricsModifier -> PlayingLyrics(lyricsModifier, onFullScreen = onFullScreenLyrics) }),
            lyricsShown = lyricsShown,
            onLyricsShown = { lyricsShown = it },
            canCast = rememberCastingEnabled(),
            casting = rememberCastDevice(),
            onStopCasting = Casting::stop,
            // S-611: on and off here as in Settings › Visualiser
            visualizer = { visualizerModifier -> PlayingVisualizer(visualizerModifier, onFullScreen = onFullScreenVisualizer) },
            visualizerShown = prefs.visualizer.music,
            onVisualizerShown = { prefs.updateVisualizer(prefs.visualizer.copy(music = it)) },
            // the music view opens the artist's or the album's tracks; the player closes for it
            onOpenArtist = if (podcast) PlayerLinks::openShow else artistLink?.let { link -> { MusicLinks.open(link) } },
            onNotes = PlayerLinks::openEpisode,
            onOpenAlbum = albumLink?.takeIf { !podcast }?.let { link -> { MusicLinks.open(link) } },
            tint = tint,
            from = from,
            onOpenFrom = openFrom,
            // the line sung opens the lyrics over the window, or in the artwork's place
            lyricLine = if (podcast) null else ({ lineModifier -> PlayingLyricLine(onClick = { onFullScreenLyrics?.invoke() ?: run { lyricsShown = true } }, modifier = lineModifier) }),
            onAddToPlaylist = if (podcast) null else ({ adding = true }),
            onShare = { share(context, scope, media) },
            onEqualizer = onEqualizer,
            onSignalPath = { signalPath = true },
            edgeToEdge = fullWindow,
            captionAbove = captionAbove,
        )
    }
    if (adding) AddToPlaylistHost(listOf(track), scope) { adding = false }
    if (signalPath && path != null) SignalPathDialog(path) { signalPath = false }
    if (rating && key != null) RatingDialog(listOf(track), stats, onRate = { stars -> TrackStatsIndex.rate(context, key, stars) }, onDismiss = { rating = false })
}

/** [content] with the artwork's accent of [seed] ([ArtworkAccent]), unless [given]: the caller's already is. */
@Composable
private fun AccentUnless(given: Boolean, seed: Color?, content: @Composable () -> Unit) {
    if (given) content() else ArtworkAccent(seed, content)
}

/**
 * 1.6.0: the artist [name] what plays was started from: its own group first (the track's artist may be another than who
 * its album is filed under), then the track's ([link]).
 */
internal fun sourceArtist(name: String, link: MusicLink?): MusicLink =
    MusicLink(MusicView.Artists, (listOf(MusicLibrary.artistKey(name)) + link?.keys.orEmpty()).distinct())

/** What plays shared with the system's sheet: the file itself where there is one, its address otherwise. */
private fun share(context: Context, scope: CoroutineScope, media: MediaWrapper) {
    val uri = media.uri ?: return
    val title = media.nowPlaying ?: media.title ?: media.fileName.orEmpty()
    scope.launch {
        // a file outside the provider's folders cannot be shared as a file
        val send = withContext(Dispatchers.IO) { runCatching { shareIntent(context, uri) }.getOrNull() }
        if (send == null) {
            Notices.show(context, R.string.nag_player_share_missing)
            return@launch
        }
        runCatching { context.startActivity(Intent.createChooser(send, context.getString(R.string.nag_player_share_title, title))) }
    }
}

private fun shareIntent(context: Context, uri: Uri): Intent? = when (uri.scheme) {
    "content" -> Intent(Intent.ACTION_SEND).setType(AUDIO_TYPE).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    "file", null -> uri.path?.let(::File)?.takeIf { it.isFile }?.let { file ->
        val shared = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
        Intent(Intent.ACTION_SEND).setType(AUDIO_TYPE).putExtra(Intent.EXTRA_STREAM, shared).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    else -> Intent(Intent.ACTION_SEND).setType(TEXT_TYPE).putExtra(Intent.EXTRA_TEXT, uri.toString())
}

private const val AUDIO_TYPE = "audio/*"
private const val TEXT_TYPE = "text/plain"
