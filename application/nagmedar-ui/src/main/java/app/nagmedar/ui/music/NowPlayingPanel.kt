package app.nagmedar.ui.music

import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagmedar.audio.SignalPath
import app.nagmedar.audio.Waveform
import app.nagmedar.ui.R
import app.nagmedar.ui.audio.rememberSignalPath
import app.nagmedar.ui.cast.CastButton
import app.nagmedar.ui.cast.CastDevice
import app.nagmedar.ui.cast.Casting
import app.nagmedar.ui.cast.CastingStrip
import app.nagmedar.ui.cast.rememberCastDevice
import app.nagmedar.ui.cast.rememberCastingEnabled
import app.nagmedar.ui.components.ArtistAlbumLine
import app.nagmedar.ui.components.HoverTooltip
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.NameTurns
import app.nagmedar.ui.components.PlayingName
import app.nagmedar.ui.components.RatingStars
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.rememberNameTurns
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.covers.CoverTrack
import app.nagmedar.ui.covers.rememberCoverMenu
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.library.formatDuration
import app.nagmedar.ui.lyrics.PlayingLyrics
import app.nagmedar.ui.playback.Artwork
import app.nagmedar.ui.playback.ChapterStrip
import app.nagmedar.ui.playback.PlaybackActions
import app.nagmedar.ui.playback.PlayerLinks
import app.nagmedar.ui.playback.PlayingKind
import app.nagmedar.ui.playback.PlayingTransport
import app.nagmedar.ui.playback.ProgressTimeline
import app.nagmedar.ui.playback.QueueEntry
import app.nagmedar.ui.playback.ServicePlayerBarActions
import app.nagmedar.ui.playback.playbackPositionMs
import app.nagmedar.ui.playback.playbackRate
import app.nagmedar.ui.playback.rememberPlayingLength
import app.nagmedar.ui.playback.rememberPlayingItem
import app.nagmedar.ui.playback.rememberPlayingTransport
import app.nagmedar.ui.playback.rememberUserVolume
import app.nagmedar.ui.playback.rememberChapterMarks
import app.nagmedar.ui.playback.rememberNowPlaying
import app.nagmedar.ui.playback.rememberPlayQueue
import app.nagmedar.ui.playback.rememberPlaybackProgress
import app.nagmedar.ui.playback.rememberPlayingChapters
import app.nagmedar.ui.podcast.Chapter
import app.nagmedar.ui.podcast.ChapterSteps
import app.nagmedar.ui.rememberNagmedarPreferences
import app.nagmedar.ui.stats.TrackStatsIndex
import app.nagmedar.ui.stats.statsKey
import app.nagmedar.ui.theme.NagTheme
import app.nagmedar.ui.visual.PlayingVisualizer
import kotlin.math.min
import android.support.v4.media.session.PlaybackStateCompat
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.vlc.PlaybackService
import org.videolan.vlc.media.PlaylistManager

/** What the now playing panel shows (S-1001): from the playback service, or made up in tests. */
@Immutable
data class NowPlayingInfo(
    val title: String,
    val artist: String?,
    val album: String?,
    /** "FLAC 24/96"; null until known. 1.6.0: the file's alone, how it reaches the output is "Sinyal yolu"'s. */
    val format: String?,
    val lengthMs: Long,
    val playing: Boolean,
    /** S-808: its stars (0 none); null for what is not rated (a stream). */
    val rating: Int? = null,
    /** S-1104: the chapters of the podcast episode that plays; empty for any other media. */
    val chapters: List<Chapter> = emptyList(),
    /** The playing speed: the timeline moves at it between the service's readings. */
    val rate: Float = 1f,
    /** 1.6.0: it reaches the output untouched: a small word beside the format. */
    val bitPerfect: Boolean = false,
    /** 1.6.0: the buttons it has: music's, a podcast's. */
    val transport: PlayingTransport = PlayingTransport(),
)

/**
 * S-1001: the right pane of the desktop music view: the artwork, what plays, how it plays, its
 * progress over its waveform (a click or a drag seeks), and what comes next (a click plays it).
 * The artist and the album are links to their tracks in the music view ([onOpenArtist],
 * [onOpenAlbum]). [info] null: nothing plays.
 */
@Composable
fun NowPlayingPanel(
    info: NowPlayingInfo?,
    progress: () -> Float,
    waveform: Waveform?,
    upNext: List<QueueEntry>,
    onSeek: (Float) -> Unit,
    onPlayUpNext: (Int) -> Unit,
    modifier: Modifier = Modifier,
    artwork: @Composable (Dp) -> Unit = {},
    /** S-808: [NowPlayingInfo.rating]; 1.6.0: a tap on the stars opens the rating's window. */
    onRate: (() -> Unit)? = null,
    /** 1.6.0: the format opens "Sinyal yolu". */
    onSignalPath: (() -> Unit)? = null,
    /** S-1004: the track's lyrics, in place of the artwork and the queue while [lyricsShown]; the header's button turns them on and off. */
    lyrics: (@Composable (Modifier) -> Unit)? = null,
    lyricsShown: Boolean = false,
    onLyricsShown: ((Boolean) -> Unit)? = null,
    /** S-1302: VLC's casting setting is on: the header has the cast button, which [onCast] answers. */
    canCast: Boolean = false,
    /** S-1302: the device a renderer plays the track on; null while it plays here. */
    casting: CastDevice? = null,
    onCast: () -> Unit = {},
    onStopCasting: () -> Unit = {},
    /** S-611: the visualiser, above the waveform while [visualizerShown]; the header's button turns it on and off. */
    visualizer: (@Composable (Modifier) -> Unit)? = null,
    visualizerShown: Boolean = false,
    onVisualizerShown: ((Boolean) -> Unit)? = null,
    /** S-1104: the chapter strip's buttons: to the next chapter (true) or the previous (false), and to a chosen chapter's start. */
    onStepChapter: (Boolean) -> Unit = {},
    onSeekToMs: (Long) -> Unit = {},
    onOpenArtist: (() -> Unit)? = null,
    onOpenAlbum: (() -> Unit)? = null,
    /** Desktop Kit 1.0: more under what plays, in the same scroll (the inspector's tags of the track). */
    below: (@Composable () -> Unit)? = null,
    /**
     * 1.1.2 (the design's tablet page): the panel as the design draws it ([DesignedPlaying]) under the pane's own header:
     * the record, the bars, [transport], the next tracks ([upNext] numbered from [upNextFrom]), the record's label in
     * [inks]; the visualiser, the format and the stars under them, then [below].
     */
    transport: PanelTransport? = null,
    upNextFrom: Int = 0,
    inks: EbruInks = EbruInks.Default,
    /** 1.6.0: the whole queue, from the heading of the next tracks. */
    onQueue: (() -> Unit)? = null,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val links = Links(onOpenArtist, onOpenAlbum)
    if (transport != null) {
        Column(modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
            if (info != null && casting != null) CastingStrip(casting, onStopCasting)
            if (info == null) {
                Text(stringResource(R.string.nag_music_nothing_playing), style = NagTheme.type.body, color = colors.textSecondary, modifier = Modifier.padding(top = 16.dp))
                return@Column
            }
            DesignedPlaying(
                info, progress, waveform, upNext, upNextFrom, transport, onSeek, onPlayUpNext, artwork, inks, links,
                onQueue = onQueue,
                below = {
                    Column(Modifier.padding(top = 26.dp), verticalArrangement = Arrangement.spacedBy(dimens.gapS)) {
                        // S-611: what plays, drawn, while it is on (the panel's menu)
                        if (visualizerShown) visualizer?.invoke(Modifier.fillMaxWidth().height(VISUALIZER_HEIGHT))
                        FormatAndStars(info, onSignalPath, onRate)
                        ChapterStrip(info.chapters, info.lengthMs, progress, onStepChapter, onSeekToMs, playing = info.playing)
                        below?.invoke()
                    }
                },
            )
        }
        return
    }
    Column(modifier.fillMaxSize().padding(dimens.gapL), verticalArrangement = Arrangement.spacedBy(dimens.gapS)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.nag_now_playing), style = NagTheme.type.labelSmall, color = colors.textTertiary, modifier = Modifier.weight(1f))
            if (info != null && visualizer != null && onVisualizerShown != null && !(lyrics != null && lyricsShown)) {
                NagIconButton(
                    NagIcons.Visualizer,
                    stringResource(R.string.nag_vis_title),
                    { onVisualizerShown(!visualizerShown) },
                    selected = visualizerShown,
                    size = 24.dp,
                    iconSize = 16.dp,
                    modifier = Modifier.testTag("now-playing-visualizer"),
                )
            }
            if (info != null && lyrics != null && onLyricsShown != null) {
                NagIconButton(
                    NagIcons.Lyrics,
                    stringResource(R.string.nag_lyrics_title),
                    { onLyricsShown(!lyricsShown) },
                    selected = lyricsShown,
                    size = 24.dp,
                    iconSize = 16.dp,
                    modifier = Modifier.testTag("now-playing-lyrics"),
                )
            }
            // S-1302
            if (info != null && (canCast || casting != null)) CastButton(casting, onCast, size = 24.dp, iconSize = 16.dp)
        }
        if (info != null && casting != null) CastingStrip(casting, onStopCasting)
        when {
            info == null -> Text(stringResource(R.string.nag_music_nothing_playing), style = NagTheme.type.body, color = colors.textSecondary)
            lyrics != null && lyricsShown -> {
                PlayingLine(info, artwork, links)
                lyrics(Modifier.weight(1f).fillMaxWidth())
                ProgressTimeline(
                    progress, info.lengthMs, onSeek,
                    playing = info.playing, rate = info.rate, waveform = waveform,
                    marks = rememberChapterMarks(info.chapters, info.lengthMs), label = stringResource(R.string.nag_music_waveform),
                    elapsed = ::playbackPositionMs,
                )
                ChapterStrip(info.chapters, info.lengthMs, progress, onStepChapter, onSeekToMs, playing = info.playing)
            }
            else -> Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(dimens.gapS)) {
                Playing(info, progress, waveform, upNext, onSeek, onPlayUpNext, artwork, onRate, onSignalPath, visualizer.takeIf { visualizerShown }, onStepChapter, onSeekToMs, links)
                below?.invoke()
            }
        }
    }
}

/** The artist's and the album's links of a player: each null where it does not open anything. */
@Immutable
internal data class Links(val artist: (() -> Unit)?, val album: (() -> Unit)?)

/**
 * "Artist · Album" under a player's title, each a link to its tracks in the music view. 1.6.0: under each other where
 * one line does not hold them; what is still too long scrolls after the title ([turns]).
 */
@Composable
internal fun PlayingArtistAlbum(info: NowPlayingInfo, links: Links, style: TextStyle, turns: NameTurns, modifier: Modifier = Modifier) {
    ArtistAlbumLine(
        info.artist,
        info.album,
        style,
        NagTheme.colors.textSecondary,
        info.playing,
        modifier.testTag("now-playing-artist-album"),
        onArtist = links.artist,
        onAlbum = links.album,
        artistLabel = stringResource(if (info.transport.kind == PlayingKind.Episode) R.string.nag_player_open_show else R.string.nag_music_open_artist),
        albumLabel = stringResource(R.string.nag_music_open_album),
        stacked = true,
        item = info.title,
        turns = turns,
    )
}

/** 1.6.0: the format and the stars under what plays, side by side where the panel has the room. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormatAndStars(info: NowPlayingInfo, onSignalPath: (() -> Unit)?, onRate: (() -> Unit)?) {
    if (info.format == null && info.rating == null) return
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        if (info.format != null) FormatMark(info.format, info.bitPerfect, onSignalPath, Modifier.testTag("now-playing-format")) else Spacer(Modifier)
        info.rating?.let { stars -> StarsButton(stars, onRate, Modifier.testTag("now-playing-rating")) }
    }
}

/**
 * 1.6.0: "FLAC 24/96" in its frame, with a small "Bit-perfect" while the file reaches the output untouched; a tap opens
 * the signal path ([onOpen]), which says the rest (the output, its rate).
 */
@Composable
internal fun FormatMark(format: String, bitPerfect: Boolean, onOpen: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusSmall)
    val label = stringResource(R.string.nag_sp_title)
    Box(
        modifier
            .heightIn(min = dimens.minTarget)
            .then(if (onOpen != null) Modifier.nagClickable(interaction, onOpen, onClickLabel = label) else Modifier),
        contentAlignment = Alignment.CenterStart,
    ) {
        Layout(
            measurePolicy = FormatFirst,
            content = {
                Text(
                    format,
                    style = NagTheme.type.mono,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .focusRing(state, shape)
                        .background(if (onOpen != null) stateBackground(state) else Color.Transparent, shape)
                        .border(1.dp, colors.borderStrong, shape)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
                if (bitPerfect) {
                    Text(
                        stringResource(R.string.nag_sp_bit_perfect), style = NagTheme.type.labelSmall, color = colors.success, maxLines = 1, softWrap = false,
                        modifier = Modifier.padding(start = dimens.gapS).testTag("format-bit-perfect"),
                    )
                }
            },
        )
        if (onOpen != null) HoverTooltip(state.hovered && !state.pressed, label, focused = state.focused && !state.pressed)
    }
}

/**
 * 1.6.0: the format, and "Bit-perfect" after it only where both are whole: the format is never cut for it (on a 360 dp
 * phone it read "FLAC 24/…"). The least width it asks for is the format's own.
 */
private object FormatFirst : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val format = measurables[0].measure(loose)
        val extra = measurables.getOrNull(1)?.takeIf { format.width + it.maxIntrinsicWidth(Constraints.Infinity) <= constraints.maxWidth }?.measure(loose)
        val height = maxOf(format.height, extra?.height ?: 0)
        return layout((format.width + (extra?.width ?: 0)).coerceIn(constraints.minWidth, constraints.maxWidth), height.coerceAtLeast(constraints.minHeight)) {
            format.placeRelative(0, (height - format.height) / 2)
            extra?.placeRelative(format.width, (height - extra.height) / 2)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables[0].maxIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.sumOf { it.maxIntrinsicWidth(height) }
}

/**
 * 1.6.0: a track's stars as one button (they were 22 dp targets, five in a row): a tap, Enter or Space opens the
 * rating's window ([onOpen]), whose stars are a finger's.
 */
@Composable
internal fun StarsButton(stars: Int, onOpen: (() -> Unit)?, modifier: Modifier = Modifier) {
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    val label = stringResource(R.string.nag_rate)
    val said = if (stars <= 0) stringResource(R.string.nag_rating_none) else stringResource(R.string.nag_rating_value, stars)
    Box(
        modifier
            .heightIn(min = dimens.minTarget)
            .focusRing(state, shape)
            .background(if (onOpen != null) stateBackground(state) else Color.Transparent, shape)
            .then(if (onOpen != null) Modifier.nagClickable(interaction, onOpen, onClickLabel = label) else Modifier)
            .semantics { contentDescription = said },
        contentAlignment = Alignment.Center,
    ) {
        RatingStars(stars, onRate = null, Modifier.clearAndSetSemantics {}, starSize = 16.dp, target = 22.dp)
        if (onOpen != null) HoverTooltip(state.hovered && !state.pressed, label, focused = state.focused && !state.pressed)
    }
}

/** S-1004: what plays, in a line above its lyrics: a small artwork, the title, the artist and album. */
@Composable
private fun PlayingLine(info: NowPlayingInfo, artwork: @Composable (Dp) -> Unit, links: Links) {
    val turns = rememberNameTurns()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NagTheme.dimens.gapS)) {
        artwork(48.dp)
        Column(Modifier.weight(1f)) {
            PlayingName(info.title, NagTheme.type.bodyStrong, NagTheme.colors.text, info.playing, turns = turns)
            PlayingArtistAlbum(info, links, NagTheme.type.labelSmall, turns)
        }
    }
}

@Composable
private fun Playing(
    info: NowPlayingInfo,
    progress: () -> Float,
    waveform: Waveform?,
    upNext: List<QueueEntry>,
    onSeek: (Float) -> Unit,
    onPlayUpNext: (Int) -> Unit,
    artwork: @Composable (Dp) -> Unit,
    onRate: (() -> Unit)?,
    onSignalPath: (() -> Unit)?,
    visualizer: (@Composable (Modifier) -> Unit)?,
    onStepChapter: (Boolean) -> Unit,
    onSeekToMs: (Long) -> Unit,
    links: Links,
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    Column(verticalArrangement = Arrangement.spacedBy(dimens.gapS)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val side = min(maxWidth.value, 288f).dp
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { artwork(side) }
        }
        Spacer(Modifier.height(dimens.gapXs))
        Column {
            val turns = rememberNameTurns()
            PlayingName(info.title, NagTheme.type.title, colors.text, info.playing, lines = 2, turns = turns)
            PlayingArtistAlbum(info, links, NagTheme.type.body, turns)
        }
        FormatAndStars(info, onSignalPath, onRate)
        Spacer(Modifier.height(dimens.gapS))
        // S-611: what plays, drawn
        visualizer?.invoke(Modifier.fillMaxWidth().height(VISUALIZER_HEIGHT))
        ProgressTimeline(
            progress, info.lengthMs, onSeek,
            playing = info.playing, rate = info.rate, waveform = waveform,
            marks = rememberChapterMarks(info.chapters, info.lengthMs), label = stringResource(R.string.nag_music_waveform),
            // 1.0.3: a file of an unknown length shows the time played alone
            elapsed = ::playbackPositionMs,
        )
        ChapterStrip(info.chapters, info.lengthMs, progress, onStepChapter, onSeekToMs, playing = info.playing)
        if (upNext.isNotEmpty()) {
            Spacer(Modifier.height(dimens.gapS))
            Text(stringResource(R.string.nag_queue_title), style = NagTheme.type.labelSmall, color = colors.textTertiary)
            upNext.take(UP_NEXT).forEachIndexed { i, entry -> UpNextRow(entry) { onPlayUpNext(i) } }
        }
    }
}

/** The visualiser's height in the panel: the bars, and the kind's choice under them. */
private val VISUALIZER_HEIGHT = 168.dp

/** How many of the next tracks the panel lists. */
private const val UP_NEXT = 6

@Composable
private fun UpNextRow(entry: QueueEntry, onPlay: () -> Unit) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = dimens.minTarget.coerceAtLeast(40.dp))
            .focusRing(state, shape)
            .background(stateBackground(state), shape)
            .nagClickable(interaction, onPlay)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(entry.title, style = NagTheme.type.body, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (entry.subtitle.isNotBlank()) {
                Text(entry.subtitle, style = NagTheme.type.labelSmall, color = colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(formatDuration(entry.lengthMs), style = NagTheme.type.mono, color = colors.textTertiary)
    }
}

// --------------------------------------------------------------- the app's panel

/**
 * The panel on the playback service: what plays, its progress over its waveform, the queue after it; or its lyrics
 * (S-1004), which [onFullScreenLyrics] opens over the window; its visualiser (S-611), which
 * [onFullScreenVisualizer] does. In the music view's inspector (Desktop Kit 1.0) the queue and the lyrics have tabs
 * of their own ([withQueue], [withLyrics] false) and [below] adds the track's tags.
 */
@Composable
fun MusicNowPlaying(
    onFullScreenLyrics: (() -> Unit)? = null,
    onFullScreenVisualizer: (() -> Unit)? = null,
    withQueue: Boolean = true,
    withLyrics: Boolean = true,
    below: (@Composable () -> Unit)? = null,
    /** 1.1.2: the panel as the design draws it, with its transport and the next four tracks ([DesignedPlaying]). */
    designed: Boolean = false,
    /** 1.6.0: the format opens "Sinyal yolu" (the inspector's view of it), the next tracks' heading "Sıra". */
    onSignalPath: (() -> Unit)? = null,
    onQueue: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val prefs = rememberNagmedarPreferences()
    val nowPlaying = rememberNowPlaying()
    val media = nowPlaying.media?.takeIf { it.type == MediaWrapper.TYPE_AUDIO }
    // S-808: its stars
    val stats by TrackStatsIndex.stats.collectAsState()
    LaunchedEffect(Unit) { TrackStatsIndex.follow(context) }
    val progress by rememberPlaybackProgress(nowPlaying)
    val waveform = rememberWaveform(media?.uri?.toString())
    val queue = rememberPlayQueue()
    val path = rememberSignalPath()
    val upNext = if ((withQueue || designed) && queue.current >= 0) queue.entries.drop(queue.current + 1) else emptyList()
    // 1.1.2: the design's transport, on the playback service
    val transport = if (designed) rememberPanelTransport() else null
    // 1.6.0: what plays decides its buttons; an episode has no stars, and its show's name leads to the show
    val what = rememberPlayingTransport(media)
    val podcast = what.kind == PlayingKind.Episode
    val key = media?.takeIf { !podcast }?.let(::statsKey)
    val inks = rememberEbruInks(media)
    // S-1004: the lyrics in place of the artwork and the queue, until turned off
    var lyricsShown by rememberSaveable { mutableStateOf(false) }
    val coverMenu = rememberCoverMenu(remember(media) { media?.let(CoverTrack::of) })
    val coverLabel = stringResource(R.string.nag_cover_menu)
    val chapters = rememberPlayingChapters()
    // 1.0.3: the player's length for a file the library has none for
    val length = rememberPlayingLength(media, nowPlaying.playing)
    // 1.6.0: its words as the service reports them, while it plays
    val info = rememberPlayingItem(media)?.let {
        NowPlayingInfo(
            title = it.nowPlaying ?: it.title ?: "",
            artist = it.artist,
            album = if (podcast) null else it.album,
            format = path?.let { p -> formatLine(p) },
            lengthMs = length,
            playing = nowPlaying.playing,
            rating = key?.let { k -> stats[k]?.rating ?: 0 },
            chapters = chapters,
            rate = playbackRate(),
            bitPerfect = path?.bitPerfect == true,
            transport = what,
        )
    }
    // 1.6.0: the rating's window, opened by the stars
    var rating by remember { mutableStateOf(false) }
    val artistLink = remember(media) { MusicLinks.artistOf(media) }
    val albumLink = remember(media) { MusicLinks.albumOf(media) }
    NowPlayingPanel(
        info = info,
        progress = { progress },
        waveform = waveform,
        upNext = upNext,
        onSeek = PlaybackActions::seekTo,
        onPlayUpNext = { i -> queue.play(queue.current + 1 + i) },
        // S-1006: the album's cover changed from its menu (a right click, a long press)
        artwork = { size ->
            ContextMenuArea(coverMenu, accessibilityLabel = coverLabel) { Artwork(media, size, corner = 8.dp, video = false) }
        },
        onRate = key?.let { { rating = true } },
        onSignalPath = onSignalPath,
        lyrics = if (withLyrics) ({ lyricsModifier -> PlayingLyrics(lyricsModifier, onFullScreen = onFullScreenLyrics) }) else null,
        lyricsShown = lyricsShown,
        onLyricsShown = { lyricsShown = it },
        canCast = rememberCastingEnabled(),
        casting = rememberCastDevice(),
        onCast = { Casting.openPicker() },
        onStopCasting = Casting::stop,
        // S-611: on and off here as in Settings › Visualiser
        visualizer = { visualizerModifier -> PlayingVisualizer(visualizerModifier, onFullScreen = onFullScreenVisualizer) },
        visualizerShown = prefs.visualizer.music,
        onVisualizerShown = { prefs.updateVisualizer(prefs.visualizer.copy(music = it)) },
        onStepChapter = { forward -> ChapterSteps.step(forward) },
        onSeekToMs = PlaybackActions::seekToMs,
        // the music view beside the pane opens the artist's or the album's tracks; the pane stays
        onOpenArtist = if (podcast) PlayerLinks::openShow else artistLink?.let { link -> { MusicLinks.open(link) } },
        onOpenAlbum = albumLink?.takeIf { !podcast }?.let { link -> { MusicLinks.open(link) } },
        below = below,
        transport = transport,
        upNextFrom = queue.current + 1,
        inks = inks,
        onQueue = onQueue,
    )
    if (rating && media != null && key != null) {
        val track = remember(media) { media.toTrack(null) }
        RatingDialog(listOf(track), stats, onRate = { stars -> TrackStatsIndex.rate(context, key, stars) }, onDismiss = { rating = false })
    }
}

/** The panel's buttons on the playback service: its transport's, and (1.6.0) its strip's. */
@Composable
internal fun rememberPanelTransport(): PanelTransport {
    val shuffling by PlaylistManager.shuffling.collectAsState()
    val repeating by PlaylistManager.repeating.collectAsState()
    val context = LocalContext.current
    val bar = remember(context) { ServicePlayerBarActions(context) }
    return PanelTransport(
        shuffling = shuffling,
        repeating = repeating != PlaybackStateCompat.REPEAT_MODE_NONE,
        repeatOne = repeating == PlaybackStateCompat.REPEAT_MODE_ONE,
        onTogglePlay = bar::togglePlayPause,
        onPrevious = bar::previous,
        onNext = bar::next,
        onShuffle = bar::shuffle,
        onRepeat = bar::cycleRepeat,
        onSkip = bar::skip,
        onSpeed = bar::setSpeed,
        // a renderer's volume is the device's own (S-1302), as in the bar
        volume = if (rememberCastDevice() == null) rememberUserVolume() else null,
        onVolume = bar::setVolume,
    )
}

/** "FLAC 24/96": the source as the engine reads it. 1.6.0: without the output, which "Sinyal yolu" shows. */
internal fun formatLine(path: SignalPath): String? {
    val source = path.source ?: return null
    return formatLabel(TrackTech(source.codec, source.container, source.rate, source.bits, source.channels, source.isFloat, source.dsdRate, source.bitrate))
}
