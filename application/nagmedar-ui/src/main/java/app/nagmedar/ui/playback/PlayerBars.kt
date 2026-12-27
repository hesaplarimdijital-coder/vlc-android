package app.nagmedar.ui.playback

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import app.nagmedar.ui.components.pressScale
import app.nagmedar.ui.library.formatDuration
import app.nagmedar.ui.shell.LocalOnBottomGlass
import app.nagmedar.ui.theme.SemiBoldPlus
import kotlin.math.min
import kotlin.math.sin
import android.content.Context
import android.support.v4.media.session.PlaybackStateCompat
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagmedar.ui.R
import app.nagmedar.ui.cast.CastButton
import app.nagmedar.ui.cast.CastDevice
import app.nagmedar.ui.cast.Casting
import app.nagmedar.ui.cast.rememberCastDevice
import app.nagmedar.ui.cast.rememberCastingEnabled
import app.nagmedar.ui.components.ArtistAlbumLine
import app.nagmedar.ui.components.ExpandablePlayer
import app.nagmedar.ui.components.ExpandablePlayerState
import app.nagmedar.ui.components.HorizontalRule
import app.nagmedar.ui.components.LocalNamesStill
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.NagSlider
import app.nagmedar.ui.components.NameTurns
import app.nagmedar.ui.components.PlayerCard
import app.nagmedar.ui.components.PlayerShared
import app.nagmedar.ui.components.PlayingName
import app.nagmedar.ui.components.SHEET_OUT
import app.nagmedar.ui.components.SliderMark
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.inPlayerSheetStrip
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.playerSharedElement
import app.nagmedar.ui.components.rememberNameTurns
import app.nagmedar.ui.covers.CoverCenter
import app.nagmedar.ui.covers.CoverTrack
import app.nagmedar.ui.input.ShortcutId
import app.nagmedar.ui.library.audioFormatLabel
import app.nagmedar.ui.library.mainAudio
import app.nagmedar.ui.library.rememberTechOf
import app.nagmedar.ui.music.MusicLinks
import app.nagmedar.ui.music.rememberArtworkColor
import app.nagmedar.ui.podcast.Chapter
import app.nagmedar.ui.podcast.ChapterSteps
import app.nagmedar.ui.shell.LocalFloatingPlayer
import app.nagmedar.ui.shell.NavKind
import app.nagmedar.ui.shell.floatingPlayerCard
import app.nagmedar.ui.shell.floatingPlayerCorner
import app.nagmedar.ui.sleep.Sleep
import app.nagmedar.ui.sleep.SleepMoonButton
import app.nagmedar.ui.sleep.SleepTimerButton
import app.nagmedar.ui.theme.ArtworkAccent
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagMotion
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.theme.animatedAccent
import java.text.NumberFormat
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.vlc.PlaybackService
import org.videolan.vlc.media.PlaylistManager
import org.videolan.vlc.util.ThumbnailsProvider

/**
 * Cover or video thumbnail of [media], loaded through the classic thumbnail cache. Without one, a
 * film or a note stands in, by [video]. With [crossfade] (the phone's player) another picture fades
 * in over the one before, never through the tile's background; the same picture does not move.
 */
@Composable
fun Artwork(
    media: MediaWrapper?,
    size: Dp,
    modifier: Modifier = Modifier,
    corner: Dp = BAR_ARTWORK_CORNER,
    video: Boolean = media?.type == MediaWrapper.TYPE_VIDEO,
    crossfade: Boolean = false,
) {
    val colors = NagTheme.colors
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    // S-1006: a track's album cover (its tags', its folder's, Cover Art Archive's, or one chosen); else the medialibrary's
    val changes by CoverCenter.changes.collectAsState()
    // shown a moment ago: there at once (a screen that comes back has its pictures in its first frame), and read again behind it
    val shown = media?.let { item ->
        (if (item.type == MediaWrapper.TYPE_AUDIO) CoverTrack.of(item)?.let { CoverCenter.shown(it, px) } else null) ?: ShownArtwork.get(item, px)
    }
    val bitmap by produceState(shown, media?.id, media?.artworkMrl, px, changes) {
        value = media?.let { item ->
            val track = if (item.type == MediaWrapper.TYPE_AUDIO) CoverTrack.of(item) else null
            track?.let { runCatching { CoverCenter.image(context, it, px) }.getOrNull() }
                ?: ThumbnailsProvider.obtainBitmap(item, px)?.asImageBitmap()?.also { ShownArtwork.put(item, px, it) }
        }
    }
    // with crossfade: the picture drawn, and the one before under it while the new one fades in
    val motion = NagTheme.motion
    var drawn by remember { mutableStateOf(bitmap) }
    var under by remember { mutableStateOf<ImageBitmap?>(null) }
    val coming = remember { Animatable(1f) }
    if (crossfade) {
        LaunchedEffect(bitmap) {
            val before = drawn
            if (before == null || bitmap == null || before === bitmap || motion.reduced) {
                drawn = bitmap
                return@LaunchedEffect
            }
            under = before
            drawn = bitmap
            coming.snapTo(0f)
            try {
                coming.animateTo(1f, motion.standard(NagMotion.MEDIUM))
            } finally {
                under = null
            }
        }
    }
    val picture = if (crossfade) drawn else bitmap
    val shape = RoundedCornerShape(corner)
    val placeholder = picture == null
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(colors.surfaceRaised)
            // without artwork the tile needs an edge: on the light theme it is as light as the bar
            .then(if (placeholder) Modifier.border(1.dp, colors.border, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val image = picture
        if (image != null) {
            val before = under.takeIf { crossfade }
            if (before != null) Image(before, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Image(
                image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = if (before != null) Modifier.fillMaxSize().graphicsLayer { alpha = coming.value } else Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                if (video) NagIcons.Movies else NagIcons.Music,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(size / 2.5f),
            )
        }
    }
}

/** The bars' artwork's corners ([Artwork]'s own): the phone's flies into the full player with them (1.0.3). */
internal val BAR_ARTWORK_CORNER = 6.dp

/** The medialibrary's thumbnails last shown, by media and size, while there is room (a few megabytes). */
private object ShownArtwork {
    private val cache = object : LruCache<String, ImageBitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    private fun key(media: MediaWrapper, px: Int) = "${media.id}|${media.uri}|${media.artworkMrl}|$px"

    fun get(media: MediaWrapper, px: Int): ImageBitmap? = cache.get(key(media, px))

    fun put(media: MediaWrapper, px: Int, image: ImageBitmap) {
        cache.put(key(media, px), image)
    }

    private const val MAX_BYTES = 12 * 1024 * 1024
}

/** What the player bars show (S-304): from the playback service, or made up in tests and previews. */
@Immutable
data class PlayerBarInfo(
    val title: String,
    /** The artist, or "Şimdi çalıyor"; 1.6.0: of a station on the air [stationWords]'s second line. */
    val subtitle: String,
    val isVideo: Boolean,
    val playing: Boolean,
    val lengthMs: Long,
    /** "FLAC 24/96", "4K DV"; null until the file has been probed. */
    val format: String? = null,
    val shuffling: Boolean = false,
    val repeating: Boolean = false,
    /** 0–100 as the system's media volume goes; the service boosts up to 200. */
    val volume: Int = 100,
    /** S-1302: VLC's casting setting is on: the bars have the cast button. */
    val canCast: Boolean = false,
    /** S-1302: the device a renderer plays it on; null while it plays here. */
    val casting: CastDevice? = null,
    /** S-1104: the chapters of the podcast episode that plays; empty for any other media. */
    val chapters: List<Chapter> = emptyList(),
    /** The album of the library's music (null for anything else); with [linked] it opens its tracks. */
    val album: String? = null,
    /** The artist ([subtitle]) and the album are links to their tracks in the music view (music of the library). */
    val linked: Boolean = false,
    /** Repeat one: the repeat button has its "1". */
    val repeatOne: Boolean = false,
    /** The playing speed: the timelines move at it between the service's readings. */
    val rate: Float = 1f,
    /** 1.6.0: what plays and the buttons the bars have for it: music's, a podcast's, a station's. */
    val transport: PlayingTransport = PlayingTransport(),
) {
    /**
     * 1.0.2: a stream without a length (a station on the air): the bars show it live instead of a seek bar. 1.0.4: never
     * a podcast episode, streamed or not ([PlayingLength.live]).
     */
    val live: Boolean get() = transport.live
}

/** What the bars ask of playback: the playback service in the app, a recorder in tests. */
interface PlayerBarActions {
    fun openPlayer()

    fun togglePlayPause()

    fun previous()

    fun next()

    fun seekTo(fraction: Float)

    fun stop()

    fun shuffle()

    fun cycleRepeat()

    fun setVolume(volume: Int)

    /** "Sıradaki" opens or closes (S-310). */
    fun openQueue() = Unit

    /** S-1302: the device picker. */
    fun cast() = Unit

    /** S-1104: to the next chapter of the playing episode, or for [forward] false to the start of this one (the one before). */
    fun stepChapter(forward: Boolean) = Unit

    /** S-1104: to [ms] of the playing media (a chapter chosen from the list). */
    fun seekToMs(ms: Long) = Unit

    /** The artist's tracks of what plays, in the music view. */
    fun openArtist() = Unit

    /** The album's tracks of what plays, in the music view. */
    fun openAlbum() = Unit

    /** 1.6.0: [seconds] on in the podcast episode that plays, back when negative. */
    fun skip(seconds: Int) = Unit

    /** 1.6.0: the speed the podcast episode plays at. */
    fun setSpeed(speed: Float) = Unit

    /** 1.6.0: the page of the show whose episode plays. */
    fun openShow() = Unit
}

/**
 * [PlayerBarActions] on the existing playback service (ADR-05: one service, one session). With
 * [onOpenAudio], what is not a video opens in the new interface (S-1002: the phone player, the music
 * view; the radio, podcasts and streams pages).
 */
class ServicePlayerBarActions(
    private val context: Context,
    private val onQueue: () -> Unit = {},
    private val onOpenAudio: (() -> Unit)? = null,
) : PlayerBarActions {
    override fun openPlayer() {
        // music, radio, podcasts and streams open in this interface
        val open = onOpenAudio
        if (open != null) open() else PlaybackActions.openPlayer(context)
    }

    override fun openQueue() = onQueue()

    override fun togglePlayPause() = PlaybackActions.togglePlayPause()

    override fun previous() = PlaybackActions.previous()

    override fun next() = PlaybackActions.next()

    override fun seekTo(fraction: Float) = PlaybackActions.seekTo(fraction)

    override fun stop() {
        PlaybackService.instance?.stop()
    }

    override fun shuffle() {
        PlaybackService.instance?.shuffle()
    }

    override fun cycleRepeat() {
        val service = PlaybackService.instance ?: return
        service.repeatType = when (service.repeatType) {
            PlaybackStateCompat.REPEAT_MODE_NONE -> PlaybackStateCompat.REPEAT_MODE_ALL
            PlaybackStateCompat.REPEAT_MODE_ALL -> PlaybackStateCompat.REPEAT_MODE_ONE
            else -> PlaybackStateCompat.REPEAT_MODE_NONE
        }
    }

    /** The user's volume: kept for the next start (never the sleep timer's fade nor the alarm's rise, which go round it). */
    override fun setVolume(volume: Int) = PlaybackActions.setVolume(volume.coerceIn(0, 200))

    override fun cast() = Casting.openPicker()

    override fun stepChapter(forward: Boolean) {
        ChapterSteps.step(forward)
    }

    override fun seekToMs(ms: Long) = PlaybackActions.seekToMs(ms)

    override fun openArtist() {
        MusicLinks.artistOf(PlaybackService.instance?.currentMediaWrapper)?.let(MusicLinks::open)
    }

    override fun openAlbum() {
        MusicLinks.albumOf(PlaybackService.instance?.currentMediaWrapper)?.let(MusicLinks::open)
    }

    override fun skip(seconds: Int) = PlaybackActions.skip(seconds)

    override fun setSpeed(speed: Float) = PlaybackActions.setSpeed(speed)

    override fun openShow() = PlayerLinks.openShow()
}

/**
 * The bar of the shell (S-304), for every screen: the transport bar with a sidebar, the mini player
 * with a rail, and on a phone the transport bar laid out for it (1.0.2, [CompactTransportBar]).
 * On a phone, given [phonePlayer] and its [fullPlayer], the bar grows into the full player when
 * dragged up or tapped (Desktop Kit 1.0's ExpandablePlayer) while music plays, and a sideways swipe
 * on it skips to the previous or next track (1.6.0: while there is one: with nothing after the last track the card
 * springs back; a podcast's episode has no tracks beside it and does not skip); a station's opens its page as before
 * ([onOpenAudio]) and does not skip.
 */
@Composable
fun PlayerBar(
    navKind: NavKind,
    nowPlaying: NowPlaying,
    modifier: Modifier = Modifier,
    /** Whether "Sıradaki" is open, and its button (S-310). */
    queueOpen: Boolean = false,
    onQueue: () -> Unit = {},
    /** Music opened from the bar (S-1002); null: the classic audio player. */
    onOpenAudio: (() -> Unit)? = null,
    phonePlayer: ExpandablePlayerState? = null,
    fullPlayer: (@Composable () -> Unit)? = null,
) {
    // Nağmedar 1.0 plays everything as audio: the bars show whatever plays
    val media = nowPlaying.media ?: return
    val info = rememberPlayerBarInfo(media, nowPlaying.playing)
    val progress by rememberPlaybackProgress(nowPlaying)
    val context = LocalContext.current
    val currentOnQueue by rememberUpdatedState(onQueue)
    val currentOnOpenAudio by rememberUpdatedState(onOpenAudio)
    val actions = remember(context) {
        ServicePlayerBarActions(context, { currentOnQueue() }, { currentOnOpenAudio?.invoke() ?: PlaybackActions.openPlayer(context) })
    }
    val artwork: @Composable (Dp) -> Unit = { size -> Artwork(media, size, video = info.isVideo) }
    // Desktop Kit 1.0: in the shell's floating bar (tablet, DeX) the bars draw no surface of their own
    val transparent = LocalFloatingPlayer.current
    // 1.6.0: under the phone's open full player the card's names keep still
    val covered = remember(phonePlayer) { derivedStateOf { phonePlayer != null && phonePlayer.progress > SHEET_OUT } }
    // Desktop Kit 1.0: while music plays the bar takes its artwork's accent, cross-fading from one track to the next
    val music = media.type == MediaWrapper.TYPE_AUDIO
    val stream = media.type == MediaWrapper.TYPE_STREAM
    ArtworkAccent(rememberArtworkColor(media.takeIf { music })) {
        when {
            navKind == NavKind.Sidebar -> TransportBar(info, { progress }, actions, artwork, modifier, queueOpen, transparent = transparent)
            navKind == NavKind.BottomBar && phonePlayer != null && fullPlayer != null -> ExpandablePlayer(
                state = phonePlayer,
                mini = { CompositionLocalProvider(LocalNamesStill provides { covered.value }) { CompactTransportBar(info, { progress }, actions, artwork) } },
                full = fullPlayer,
                modifier = modifier,
                expandable = music,
                // 1.6.0: streams in a queue have its steps too
                onPrevious = if ((music || stream) && info.transport.previous) actions::previous else null,
                onNext = if ((music || stream) && info.transport.next) actions::next else null,
                // 1.0.3: the full player grows out of the bar's card
                card = compactPlayerCard(),
            )
            navKind == NavKind.BottomBar -> CompactTransportBar(info, { progress }, actions, artwork, modifier)
            else -> MiniPlayer(info, { progress }, actions, artwork, modifier, queueOpen = queueOpen, transparent = transparent)
        }
    }
}

@Composable
internal fun rememberPlayerBarInfo(media: MediaWrapper, playing: Boolean): PlayerBarInfo {
    val shuffling by PlaylistManager.shuffling.collectAsState()
    val repeating by PlaylistManager.repeating.collectAsState()
    val tech = rememberTechOf(media.uri?.toString())
    val video = media.type == MediaWrapper.TYPE_VIDEO
    // 1.6.0: the words and the length as the service reports them: a station's songs come and go under the bar
    val item = rememberPlayingItem(media)
    val artist = item?.artist
    val links = remember(media, artist, item?.album) { MusicLinks.artistOf(media) to MusicLinks.albumOf(media) }
    // 1.0.4: the podcast episode it is the audio of (its feed's length), null for anything else
    val episode = rememberEpisodeLength(media)
    // 1.0.4: a station on the air, never a podcast episode streamed from its enclosure ([PlayingLength])
    val transport = rememberPlayingTransport(media)
    val live = transport.live
    // 1.6.0: an episode's show is no artist of the library: its name leads to the show's page instead
    val podcast = transport.kind == PlayingKind.Episode
    // 1.6.0: a station keeps its name whatever its stream says is on: the one the owner's list has for it
    val station = rememberStationName(item, live)
    val words = if (live) {
        stationWords(station ?: item?.title, item?.nowPlaying, stringResource(R.string.nag_radio_live))
    } else {
        BarWords(item?.nowPlaying ?: item?.title ?: "", if (artist.isNullOrBlank()) stringResource(R.string.nag_now_playing) else artist)
    }
    return PlayerBarInfo(
        title = words.title,
        subtitle = words.subtitle,
        isVideo = video,
        playing = playing,
        lengthMs = rememberPlayingLength(media, playing, episode),
        format = tech?.mainAudio()?.let(::audioFormatLabel),
        shuffling = shuffling,
        repeating = repeating != PlaybackStateCompat.REPEAT_MODE_NONE,
        // the listener's own volume: a podcast show's boost (S-1104) plays over it and is never kept as theirs
        volume = rememberUserVolume() ?: 100,
        canCast = rememberCastingEnabled(),
        casting = rememberCastDevice(),
        chapters = rememberPlayingChapters(),
        album = if (links.second != null && !podcast) item?.album else null,
        linked = links.first != null && !artist.isNullOrBlank() && !podcast,
        repeatOne = repeating == PlaybackStateCompat.REPEAT_MODE_ONE,
        rate = playbackRate(),
        transport = transport,
    )
}

/**
 * 1.0.3: what plays' length: the library's, or for a file it has none for (one played from its folder, which the
 * library has not read) the player's, read at the progress's pace until it reads the same twice ([playing] starting
 * reads it again). 0 while neither knows it (a stream on the air is not asked): a timeline then shows the time played
 * alone. Before, such a file's times stayed at "0:00" while its seek bar moved.
 *
 * 1.0.4: a podcast episode streamed from its enclosure is asked of the player too (it is no station), and until the
 * player answers the length its feed gives stands in ([PlayingLength], [rememberEpisodeLength]). The player's answer
 * is one media's: the next starts without it.
 */
@Composable
internal fun rememberPlayingLength(media: MediaWrapper?, playing: Boolean, episode: Long? = rememberEpisodeLength(media)): Long {
    // 1.6.0: followed: a stream that is no station (a track of a network folder) tells its length once it is open
    val own = rememberPlayingItem(media)?.lengthMs ?: 0L
    val asks = media != null && PlayingLength.asksPlayer(own, media.uri?.scheme, episode != null)
    val answered by produceState(PlayerLength(null, 0L), media, own, playing, asks) {
        if (media == null || !asks) return@produceState
        var last = 0L
        repeat(LENGTH_READINGS) {
            val service = PlaybackService.instance
            // the player's own media, not the one it is leaving
            val length = if (service != null && service.currentMediaWrapper?.uri == media.uri) service.length else 0L
            if (length > 0L) value = PlayerLength(media.location, length)
            // read the same twice: the player has settled on it
            if (length > 0L && length == last) return@produceState
            last = length
            delay(PROGRESS_READING_MS)
        }
    }
    // the answer for another media (the one played before this) is not this one's
    val player = if (media != null && answered.location == media.location) answered.lengthMs else 0L
    return PlayingLength.shown(own, player, episode)
}

/** What the player said of the length of the media at [location]. */
private class PlayerLength(val location: String?, val lengthMs: Long)

/** How many times [rememberPlayingLength] asks the player (some ten seconds) before it leaves the length unknown. */
private const val LENGTH_READINGS = 20

/** An address played from the network (a station, a stream), not a file of this device. */
internal fun isStream(scheme: String?): Boolean = PlayingKind.isStream(scheme)

/**
 * Medium and expanded windows: what is playing, beside the rail of every screen (S-304). A tap on
 * the artwork or the words opens the full player. With a pointer, hovering it (or tabbing into it)
 * brings out the previous and stop buttons and a seek bar in place of the second line. 1.6.0: a podcast's episode has
 * its back and forward by seconds always, its speed and the sleep timer where the bar is wide; a station play alone.
 * [transparent]: it lies in the shell's floating bar of a tablet (Desktop Kit 1.0), its progress
 * along the bottom. (1.0.2: a phone has [CompactTransportBar].)
 */
@Composable
fun MiniPlayer(
    info: PlayerBarInfo,
    progress: () -> Float,
    actions: PlayerBarActions,
    artwork: @Composable (Dp) -> Unit,
    modifier: Modifier = Modifier,
    queueOpen: Boolean = false,
    transparent: Boolean = false,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val density = LocalDensity.current
    val pointer = NagTheme.inputMode == InputMode.Pointer
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    var focusInside by remember { mutableStateOf(false) }
    val extras = pointer && (hovered || focusInside)
    val open = remember { MutableInteractionSource() }
    val openState = open.collectState()
    var titleHeight by remember { mutableIntStateOf(0) }
    val artSize = dimens.miniPlayerHeight - 20.dp
    val marks = rememberChapterMarks(info.chapters, info.lengthMs)
    val turns = rememberNameTurns()
    val transport = info.transport
    val podcast = transport.kind == PlayingKind.Episode
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val roomy = maxWidth >= MINI_PODCAST_WIDTH
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (transparent) Modifier else Modifier.background(colors.chrome))
                .hoverable(hover)
                .onFocusChanged { focusInside = it.hasFocus }
                .testTag("mini-player"),
        ) {
            if (!transparent) {
                HorizontalRule()
                ProgressHairline(progress, info.lengthMs, info.playing, rate = info.rate)
            }
            Row(
                Modifier.fillMaxWidth().height(dimens.miniPlayerHeight).padding(horizontal = dimens.gapM),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    Row(
                        Modifier
                            .fillMaxSize()
                            .padding(vertical = 4.dp)
                            .focusRing(openState, RoundedCornerShape(dimens.radiusControl))
                            .background(if (openState.hovered) colors.hover else Color.Transparent, RoundedCornerShape(dimens.radiusControl))
                            .nagClickable(open, actions::openPlayer, onClickLabel = stringResource(R.string.nag_open_player)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        artwork(artSize)
                        Spacer(Modifier.width(dimens.gapM))
                        Column(Modifier.weight(1f)) {
                            PlayingName(info.title, NagTheme.type.bodyStrong, colors.text, info.playing, Modifier.onSizeChanged { titleHeight = it.height },
                                hovered = openState.hovered, turns = turns)
                            if (extras) {
                                Spacer(Modifier.height(SeekRowHeight))
                            } else if (info.casting != null) {
                                // S-1302: where it plays
                                CastingLine(info.casting)
                            } else {
                                // 1.6.0: without the format, which took the names' room
                                SubtitleLine(info, progress, withFormat = false, hovered = openState.hovered, turns = turns)
                            }
                        }
                    }
                    if (extras) {
                        // where the second line was, beside the click target rather than in it
                        SeekRow(
                            info,
                            progress,
                            actions::seekTo,
                            marks = marks,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = artSize + dimens.gapM, top = with(density) { titleHeight.toDp() })
                                .fillMaxWidth(),
                        )
                    }
                }
                val button = dimens.minTarget.coerceAtLeast(dimens.controlHeight)
                if (extras && transport.previous) TransportButton(NagIcons.Previous, stringResource(R.string.nag_previous), actions::previous, button, dimens.icon, strong = true, shortcut = ShortcutId.Previous)
                if (podcast && roomy) SpeedButton(transport.speed, actions::setSpeed, button)
                if (podcast) SkipButton(forward = false, transport.backSeconds, { actions.skip(-transport.backSeconds) }, button)
                // S-1104: the chapters of a podcast episode
                if (extras && info.chapters.isNotEmpty()) ChapterButtons(actions::stepChapter)
                TransportButton(
                    if (info.playing) NagIcons.Pause else NagIcons.Play,
                    stringResource(if (info.playing) R.string.nag_pause else R.string.nag_play),
                    actions::togglePlayPause,
                    button,
                    dimens.icon,
                    strong = true,
                    shortcut = ShortcutId.PlayPause,
                )
                if (podcast) SkipButton(forward = true, transport.forwardSeconds, { actions.skip(transport.forwardSeconds) }, button)
                if (podcast && roomy) SleepMoonButton(button, dimens.icon)
                if (transport.kind == PlayingKind.Track) {
                    TransportButton(NagIcons.Next, stringResource(R.string.nag_next), actions::next, button, dimens.icon, strong = true, shortcut = ShortcutId.Next, enabled = transport.canNext)
                }
                // S-1302: lit while casting; with a pointer over the bar, to cast
                if (info.casting != null || (extras && info.canCast)) CastButton(info.casting, actions::cast)
                NagIconButton(NagIcons.Queue, stringResource(R.string.nag_queue_title), actions::openQueue, selected = queueOpen, shortcut = ShortcutId.PlayQueue)
                if (extras) NagIconButton(NagIcons.Close, stringResource(R.string.nag_stop), actions::stop, shortcut = ShortcutId.Stop)
            }
            // a station on the air has no progress to draw
            if (transparent && !info.live) ProgressHairline(progress, info.lengthMs, info.playing, rate = info.rate)
        }
    }
}

private val SeekRowHeight = 24.dp

/** 1.6.0: a rail's bar this wide holds all five of a podcast's buttons beside the name (a tablet upright; not a split window). */
private val MINI_PODCAST_WIDTH = 680.dp

/**
 * 1.6.0: the transport bar's seek row takes a finger's height by touch (its track stays in the middle of it); 24 dp
 * took a finger that missed it to the buttons above.
 */
@Composable
private fun transportSeekHeight(): Dp = SeekRowHeight.coerceAtLeast(NagTheme.dimens.minTarget)

/** "1:42 ━━━●──── −2:36": seeking from a bar, the times either side in even figures; [height] the row's. */
@Composable
private fun SeekRow(
    info: PlayerBarInfo,
    progress: () -> Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    marks: List<SliderMark> = emptyList(),
    height: Dp = SeekRowHeight,
) {
    ProgressTimeline(
        progress,
        info.lengthMs,
        onSeek,
        modifier.height(height),
        playing = info.playing,
        rate = info.rate,
        marks = marks,
        style = TimelineStyle.Bar,
        // 1.0.3: a file of an unknown length shows the time played alone
        elapsed = ::playbackPositionMs,
    )
}

/**
 * The second line of a bar: the artist and the album (a video's with the format), or for a podcast episode with
 * chapters the show and the chapter playing (S-1104). Reads the progress itself, so that only this line changes as the
 * episode goes on. With [actions] (the transport bar's line), the library's music has its artist and album as links to
 * their tracks. 1.6.0: it scrolls where it does not fit, after the title ([turns]); with [actions] a podcast's show has
 * its name as a link to its page.
 */
@Composable
private fun SubtitleLine(
    info: PlayerBarInfo,
    progress: () -> Float,
    withFormat: Boolean,
    hovered: Boolean,
    turns: NameTurns,
    actions: PlayerBarActions? = null,
    phone: Boolean = false,
) {
    val chapter = if (info.chapters.isEmpty()) null else chapterNameAt(info.chapters, info.lengthMs, progress())
    val type = NagTheme.type
    val podcast = info.transport.kind == PlayingKind.Episode
    if (actions != null && (podcast || (info.linked && chapter == null))) {
        ArtistAlbumLine(
            info.subtitle,
            if (podcast) chapter else info.album,
            type.labelSmall,
            NagTheme.colors.textTertiary,
            info.playing,
            Modifier.testTag("bar-subtitle"),
            onArtist = if (podcast) actions::openShow else actions::openArtist,
            onAlbum = if (podcast) null else actions::openAlbum,
            artistLabel = stringResource(if (podcast) R.string.nag_player_open_show else R.string.nag_music_open_artist),
            albumLabel = stringResource(R.string.nag_music_open_album),
            item = info.title,
            turns = turns,
        )
        return
    }
    PlayingName(
        listOfNotNull(info.subtitle, chapter ?: info.album, info.format.takeIf { withFormat }).joinToString(" · "),
        style = if (phone) type.body.copy(fontSize = type.size(13f), lineHeight = type.size(18f)) else type.labelSmall,
        color = if (phone) NagTheme.colors.textSecondary else NagTheme.colors.textTertiary,
        playing = info.playing,
        modifier = Modifier.testTag("bar-subtitle"),
        item = info.title,
        hovered = hovered,
        turns = turns,
    )
}

/**
 * Large windows: the transport bar of the mockups across the bottom of every screen (S-304). The
 * artwork and words open the full player (1.0.2: the big player over the window); in the middle the
 * transport and the seek bar, which shows the time under the pointer; at the end the format, the
 * volume and the player. [transparent]: it lies in the shell's floating bar (Desktop Kit 1.0),
 * without a surface or a rule.
 */
@Composable
fun TransportBar(
    info: PlayerBarInfo,
    progress: () -> Float,
    actions: PlayerBarActions,
    artwork: @Composable (Dp) -> Unit,
    modifier: Modifier = Modifier,
    queueOpen: Boolean = false,
    transparent: Boolean = false,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    Column(modifier.fillMaxWidth().then(if (transparent) Modifier else Modifier.background(colors.chrome)).testTag("transport-bar")) {
        if (!transparent) HorizontalRule()
        // by touch the artist's and album's links take a finger's height (S-1407): the bar grows a little for them
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = dimens.gapL),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NowPlayingWords(info, progress, actions, artwork, 48.dp, Modifier.weight(1f), withFormat = false, links = true)
            Spacer(Modifier.width(dimens.gapL))
            // 1.6.0: by touch the seek row leaves half its height free under its track: as much air over the buttons
            val air = if (NagTheme.inputMode == InputMode.Touch) 12.dp else 0.dp
            Column(Modifier.widthIn(min = 360.dp, max = 640.dp).weight(1.4f).padding(top = air), horizontalAlignment = Alignment.CenterHorizontally) {
                TransportControls(info.playing, info.shuffling, info.repeating, actions, repeatOne = info.repeatOne, horizontalArrangement = Arrangement.spacedBy(8.dp), transport = info.transport)
                BarTimeline(info, progress, actions, Modifier.fillMaxWidth(), height = transportSeekHeight())
            }
            Spacer(Modifier.width(dimens.gapL))
            BarEnd(info, actions, queueOpen, Modifier.weight(1f))
        }
    }
}

/**
 * The transport bar's end: a podcast's chapters, the format, the volume, the sleep timer's rest, casting, the queue and
 * the player. 1.6.0: where it has no room for them all (a podcast with chapters by touch pushed the last two out of the
 * bar) the format goes first, then the volume, which the keys and a tablet's own buttons have too.
 */
@Composable
private fun BarEnd(info: PlayerBarInfo, actions: PlayerBarActions, queueOpen: Boolean, modifier: Modifier) {
    val dimens = NagTheme.dimens
    val button = dimens.minTarget.coerceAtLeast(dimens.controlHeight)
    val podcast = info.transport.kind == PlayingKind.Episode
    val sleeping by Sleep.timer.state.collectAsState()
    val letter = with(LocalDensity.current) { NagTheme.type.mono.fontSize.toDp() * MONO_LETTER }
    BoxWithConstraints(modifier, contentAlignment = Alignment.CenterEnd) {
        val cast = info.canCast || info.casting != null
        val sleep = !podcast && sleeping != null
        val buttons = 2 + (if (cast) 1 else 0) + (if (sleep) 1 else 0) + (if (info.chapters.isNotEmpty()) 2 else 0)
        val room = maxWidth - button * buttons - dimens.gapS - (if (sleep) letter * SLEEP_LETTERS else 0.dp)
        // S-1302: a renderer's volume is the device's own
        val volume = info.casting == null && room >= button + VOLUME_WIDTH
        val left = if (volume) room - button - VOLUME_WIDTH else room
        val format = info.format?.takeIf { left >= letter * it.length + 18.dp }
        Row(horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            // S-1104: the chapters of a podcast episode
            if (info.chapters.isNotEmpty()) ChapterButtons(actions::stepChapter)
            format?.let { FormatChip(it) }
            Spacer(Modifier.width(dimens.gapS))
            if (volume) VolumeControl(info.volume, actions::setVolume)
            // S-1007: while the sleep timer runs, what is left (1.6.0: a podcast has the timer among its buttons)
            if (!podcast) SleepTimerButton(onlyWhileRunning = true)
            if (cast) CastButton(info.casting, actions::cast)
            NagIconButton(NagIcons.Queue, stringResource(R.string.nag_queue_title), actions::openQueue, selected = queueOpen, shortcut = ShortcutId.PlayQueue)
            NagIconButton(NagIcons.OpenWindow, stringResource(R.string.nag_open_player), actions::openPlayer, modifier = Modifier.testTag("transport-open-player"))
        }
    }
}

/** The volume's slider in the bar; the mono face's letters are this much of their size wide; "1:29:41" and its space. */
private val VOLUME_WIDTH = 96.dp
private const val VOLUME_SETTLED_MS = 500L
private const val MONO_LETTER = 0.6f
private const val SLEEP_LETTERS = 8

/**
 * 1.0.2: the phone's bar, the full player growing out of it. 1.1.1 (the design's mini player, Main.dc.html and the
 * components' "Küçük oynatıcı"): a raised card with a shadow, 84 dp, floating 8 dp from the window's sides over the
 * page: the artwork and the words that open the player, play in the ink's circle and next; under them the track's
 * waveform as its progress, in the ink as far as it has played (TalkBack: the times). A station on the air shows that
 * it is live instead ([LiveLine]); while casting the second line names the device. 1.6.0: the waveform only shows; a
 * finger on it is the card's, which opens the player and changes the track (on its 22 dp the seeking and the card's
 * swipe took each other's place). Seeking is the full player's. A podcast's episode has its seconds on in next's place, a
 * station nothing.
 */
@Composable
fun CompactTransportBar(
    info: PlayerBarInfo,
    progress: () -> Float,
    actions: PlayerBarActions,
    artwork: @Composable (Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NagTheme.colors
    // 1.0.3: the copy of the bar in the phone player's sheet lies on the sheet, which is its card and grows into the page;
    // it is told apart from the bar itself (composed with the full player, it is in the tree while the bar rests)
    val inSheet = inPlayerSheetStrip
    val shape = RoundedCornerShape(PHONE_CARD_CORNER)
    val card = if (inSheet) Modifier.clip(shape) else Modifier.phonePlayerCard(shape)
    Box(modifier.fillMaxWidth().padding(horizontal = COMPACT_MARGIN, vertical = COMPACT_MARGIN_Y)) {
        Column(Modifier.fillMaxWidth().then(card).testTag(if (inSheet) "mini-player-sheet" else "mini-player")) {
            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp, end = 8.dp, top = 6.dp).heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // a video's line says what it is ("Şimdi çalıyor · 4K DV"); music's the artist and the album (the design's)
                NowPlayingWords(info, progress, actions, artwork, COMPACT_ARTWORK, Modifier.weight(1f), withFormat = info.isVideo, links = false, phone = true)
                Spacer(Modifier.width(6.dp))
                PlayCircle(info.playing, actions::togglePlayPause)
                val transport = info.transport
                when (transport.kind) {
                    PlayingKind.Track -> NagIconButton(NagIcons.Next, stringResource(R.string.nag_next), actions::next, enabled = transport.canNext, size = 48.dp, iconSize = 22.dp, tint = colors.text, shortcut = ShortcutId.Next)
                    PlayingKind.Episode -> SkipButton(forward = true, transport.forwardSeconds, { actions.skip(transport.forwardSeconds) }, 48.dp)
                    PlayingKind.Station -> Spacer(Modifier.width(6.dp))
                }
            }
            // its own node: the times, apart from the card that opens the player
            BarWave(info, progress, Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("mini-player-seek"))
        }
    }
}

/** 1.1.1: the phone's card: the raised surface, a soft shadow under it (no edge: the design's). */
@Composable
private fun Modifier.phonePlayerCard(shape: Shape): Modifier {
    val colors = NagTheme.colors
    return this
        .shadow(if (colors.isDark) 18.dp else 12.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .clip(shape)
        .then(if (LocalOnBottomGlass.current) Modifier else Modifier.background(colors.surfaceRaised))
}

/** The play button of the phone's card: the ink's circle, the glyph in its own colour on it. */
@Composable
private fun PlayCircle(playing: Boolean, onClick: () -> Unit) {
    val colors = NagTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val label = stringResource(if (playing) R.string.nag_pause else R.string.nag_play)
    val accent = animatedAccent(colors.accent, "playCircle")
    Box(
        Modifier
            .size(48.dp)
            .pressScale(state.pressed, 0.92f)
            .shadow(6.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .focusRing(state, CircleShape)
            .drawBehind { drawCircle(accent.value) }
            .nagClickable(interaction, onClick, onClickLabel = label)
            .testTag("mini-player-play"),
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (playing) NagIcons.Pause else NagIcons.Play, contentDescription = label, tint = colors.onAccent, modifier = Modifier.size(22.dp))
    }
}

/**
 * The phone's card's progress (1.1.1, the design's): sixty bars of the track's shape (its title's, the same each time it
 * plays), in the ink as far as it has played, the rest faint. TalkBack hears the time played and the length; 1.6.0: it
 * takes no touch. A station on the air shows that it is live ([LiveLine]).
 */
@Composable
private fun BarWave(info: PlayerBarInfo, progress: () -> Float, modifier: Modifier) {
    if (info.live) {
        LiveLine(modifier.padding(bottom = 6.dp), WAVE_ROW - 6.dp)
        return
    }
    val colors = NagTheme.colors
    val accent = animatedAccent(colors.accent, "barWave")
    val off = colors.text.copy(alpha = 0.14f)
    val bars = remember(info.title) { waveShape(info.title) }
    val length = info.lengthMs
    // the times for TalkBack (and the walk's reading of the bar), once a second
    val seconds by remember(length) {
        derivedStateOf { if (length > 0) (progress() * length / 1000f).toLong() else playbackPositionMs() / 1000 }
    }
    val said = if (length > 0) "${formatDuration(seconds * 1000)} / ${formatDuration(length)}" else formatDuration(seconds * 1000)
    Box(
        modifier
            .height(WAVE_ROW)
            .semantics(mergeDescendants = true) {
                contentDescription = said
                progressBarRangeInfo = ProgressBarRangeInfo(if (length > 0) (seconds * 1000f / length).coerceIn(0f, 1f) else 0f, 0f..1f)
            }
            .drawBehind {
                val played = progress()
                val gap = 2.dp.toPx()
                val n = bars.size
                val w = ((size.width - gap * (n - 1)) / n).coerceAtLeast(1f)
                // the bars' middle 6 dp under the words' row (their tallest 12 dp), 8 dp over the card's foot
                val mid = 8.dp.toPx()
                val radius = CornerRadius(1.dp.toPx())
                for (i in 0 until n) {
                    val h = (2f + bars[i] * 10f).dp.toPx()
                    val x = i * (w + gap)
                    val on = n > 1 && i.toFloat() / (n - 1) <= played
                    drawRoundRect(if (on) accent.value else off, Offset(x, mid - h / 2f), Size(w, h), radius)
                }
            },
    )
}

/** The sixty bars' heights (0.14 … 1) of the track named [title]: a soft envelope over three waves, as the design's. */
internal fun waveShape(title: String, count: Int = 60): FloatArray {
    val seed = (title.hashCode() and 0xffff) / 6553.6f
    return FloatArray(count) { i ->
        val x = i / (count - 1f)
        val v = 0.52f + 0.26f * sin(i * 0.83f + seed) + 0.16f * sin(i * 2.17f + seed * 2.3f) + 0.07f * sin(i * 4.9f + seed * 0.7f)
        val envelope = min(1f, x * 5f + 0.3f) * min(1f, (1f - x) * 4f + 0.3f)
        (v * envelope).coerceIn(0.14f, 1f)
    }
}

/**
 * 1.0.3: the phone's bar's card as the player's sheet starts from it ([ExpandablePlayer]): its margins in the strip and
 * its corners. 1.1.1: no edge drawn round it (the design's card has a shadow instead).
 */
@Composable
internal fun compactPlayerCard(): PlayerCard = PlayerCard(COMPACT_MARGIN, COMPACT_MARGIN_Y, PHONE_CARD_CORNER, rule = false)

/** The phone's bar: its margin to the window's sides and above and below the card, the artwork's side. */
private val COMPACT_MARGIN = 8.dp
private val COMPACT_MARGIN_Y = 4.dp
private val COMPACT_ARTWORK = 48.dp

/** 1.1.1 (the design): the phone's card's corners. */
internal val PHONE_CARD_CORNER = 20.dp

/** The waveform's row under the words: the ink's bars, 12 dp at the tallest, 2 dp under its top; the card's foot under them. */
private val WAVE_ROW = 22.dp

/**
 * The artwork with the title and the second line (the artist, or the device cast to), which open the player: the
 * transport bar's start and the phone's bar's. With [links] the library's artist and album open their tracks; with
 * [withFormat] the second line ends with the format.
 */
@Composable
private fun NowPlayingWords(
    info: PlayerBarInfo,
    progress: () -> Float,
    actions: PlayerBarActions,
    artwork: @Composable (Dp) -> Unit,
    artSize: Dp,
    modifier: Modifier,
    withFormat: Boolean,
    links: Boolean,
    /** 1.1.1: the phone's card's words, the design's sizes (15 on 20, the line 13 on 18 in the second text colour). */
    phone: Boolean = false,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val open = remember { MutableInteractionSource() }
    val openState = open.collectState()
    val turns = rememberNameTurns()
    Row(
        modifier = modifier
            .focusRing(openState, RoundedCornerShape(dimens.radiusControl))
            .background(if (openState.hovered) colors.hover else Color.Transparent, RoundedCornerShape(dimens.radiusControl))
            .nagClickable(open, actions::openPlayer, onClickLabel = stringResource(R.string.nag_open_player))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1.0.3: on a phone the artwork and the title fly into the full player as it opens, and back
        Box(Modifier.playerSharedElement(PlayerShared.Artwork, RoundedCornerShape(BAR_ARTWORK_CORNER))) { artwork(artSize) }
        Spacer(Modifier.width(if (phone) 10.dp else dimens.gapM))
        Column(Modifier.weight(1f)) {
            val type = NagTheme.type
            PlayingName(
                info.title,
                style = if (phone) type.bodyStrong.copy(fontWeight = SemiBoldPlus, fontSize = type.size(15f), lineHeight = type.size(20f)) else type.bodyStrong,
                color = colors.text,
                playing = info.playing,
                modifier = Modifier.playerSharedElement(PlayerShared.Title),
                hovered = openState.hovered,
                turns = turns,
            )
            if (info.casting != null) {
                CastingLine(info.casting)
            } else if (!info.live || info.subtitle != stringResource(R.string.nag_radio_live)) {
                // (a station that names no song: "Canlı yayın" is in the live line of both bars, once)
                SubtitleLine(info, progress, withFormat = withFormat, hovered = openState.hovered, turns = turns, actions = actions.takeIf { links }, phone = phone)
            }
        }
    }
}

/**
 * The bars' seek bar with the times either side ([SeekRow]), [height] high; for a stream on the air, that it is live
 * ([LiveLine]).
 */
@Composable
private fun BarTimeline(info: PlayerBarInfo, progress: () -> Float, actions: PlayerBarActions, modifier: Modifier, height: Dp = SeekRowHeight) {
    if (info.live) {
        LiveLine(modifier, height, centred = true)
    } else {
        SeekRow(info, progress, actions::seekTo, modifier, marks = rememberChapterMarks(info.chapters, info.lengthMs), height = height)
    }
}

/**
 * 1.0.2: a station on the air has nothing to seek: "● Canlı yayın" in the seek bar's place, as high as it ([height]) so
 * that the bar does not change its height. 1.6.0: without a track beside it, which looked like a seek bar stuck at its start.
 */
@Composable
private fun LiveLine(modifier: Modifier, height: Dp, centred: Boolean = false) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val accent = animatedAccent(colors.accent, "liveAccent")
    Row(modifier.height(height), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = if (centred) Arrangement.Center else Arrangement.Start) {
        Box(Modifier.size(8.dp).testTag("bar-live").drawBehind { drawCircle(accent.value) })
        Spacer(Modifier.width(dimens.gapS))
        Text(stringResource(R.string.nag_radio_live), style = NagTheme.type.caption, color = colors.accentText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("bar-live-words"))
    }
}

/** S-1302: "Casting to Salon TV", in place of the artist while a renderer plays. */
@Composable
private fun CastingLine(device: CastDevice) {
    Text(
        stringResource(R.string.nag_cast_casting_to, device.name),
        style = NagTheme.type.labelSmall,
        color = NagTheme.colors.accentText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** "FLAC 24/96" in the bar's end, as the mockup shows the format. */
@Composable
private fun FormatChip(text: String) {
    val colors = NagTheme.colors
    Text(
        text,
        style = NagTheme.type.mono,
        color = colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .border(1.dp, colors.borderStrong, RoundedCornerShape(NagTheme.dimens.radiusSmall))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** 1.6.0: the user's volume, followed as the keys, mute and the other slider set it; null without a service. */
@Composable
internal fun rememberUserVolume(): Int? {
    val service by PlaybackService.serviceFlow.collectAsState()
    val set by PlaybackService.userVolumeSet.collectAsState()
    // the value set, not libVLC's, which takes it a moment later
    return service?.let { set ?: it.userVolume }
}

/** The speaker mutes and brings the sound back; the slider ([slider]: its size) sets the volume. 1.6.0: the side panel's too. */
@Composable
internal fun VolumeControl(volume: Int, onVolume: (Int) -> Unit, slider: Modifier = Modifier.width(VOLUME_WIDTH)) {
    var level by remember(volume) { mutableIntStateOf(volume) }
    var beforeMute by remember { mutableIntStateOf(volume.takeIf { it > 0 } ?: 100) }
    // 1.6.0: set with the keys, and muted with one: the speaker brings that volume back; not one a drag to 0 only passed
    LaunchedEffect(volume) {
        if (volume <= 0) return@LaunchedEffect
        delay(VOLUME_SETTLED_MS)
        beforeMute = volume
    }
    val label = stringResource(R.string.nag_volume)
    // TalkBack reads the volume as the system's sliders do: "40 %" in the window's language
    val locale = LocalConfiguration.current.locales[0]
    val percent = remember(locale) { NumberFormat.getPercentInstance(locale) }
    val muted = level == 0
    NagIconButton(
        NagIcons.Volume,
        stringResource(if (muted) R.string.nag_unmute else R.string.nag_mute),
        {
            if (muted) {
                level = beforeMute
            } else {
                beforeMute = level
                level = 0
            }
            onVolume(level)
        },
        selected = muted,
        shortcut = ShortcutId.Mute,
    )
    NagSlider(
        value = level.coerceIn(0, 100) / 100f,
        onValueChange = { fraction ->
            level = (fraction * 100).roundToInt()
            onVolume(level)
        },
        modifier = slider,
        label = label,
        valueText = { fraction -> percent.format(fraction.toDouble()) },
    )
}
