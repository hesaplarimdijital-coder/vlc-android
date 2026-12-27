package app.nagmedar.ui.music

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.nagmedar.audio.Waveform
import app.nagmedar.audio.cue.CueUri
import app.nagmedar.ui.R
import app.nagmedar.ui.audio.AbTest
import app.nagmedar.ui.audio.AbTestState
import app.nagmedar.ui.audio.MusicEngineAccess
import app.nagmedar.ui.audio.SignalPathCard
import app.nagmedar.ui.audio.channelsText
import app.nagmedar.ui.audio.decibels
import app.nagmedar.ui.audio.locale
import app.nagmedar.ui.audio.latency.LatencyCenter
import app.nagmedar.ui.audio.rememberSignalPath
import app.nagmedar.ui.cast.Casting
import app.nagmedar.ui.cast.rememberCastingEnabled
import app.nagmedar.ui.rememberNagmedarPreferences
import app.nagmedar.ui.components.HorizontalRule
import app.nagmedar.ui.components.InspectorPane
import app.nagmedar.ui.components.InspectorState
import app.nagmedar.ui.components.InspectorStatus
import app.nagmedar.ui.components.InspectorTab
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.QueueCommand
import app.nagmedar.ui.components.UndoBarState
import app.nagmedar.ui.covers.CoverMenuButton
import app.nagmedar.ui.covers.CoverTrack
import app.nagmedar.ui.covers.rememberCover
import app.nagmedar.ui.covers.rememberCoverMenu
import app.nagmedar.ui.lyrics.PlayingLyrics
import app.nagmedar.ui.playback.QueuePanel
import app.nagmedar.ui.playback.rememberNowPlaying
import app.nagmedar.ui.playback.rememberPlayQueue
import app.nagmedar.ui.playback.softLevels
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.sleep.Sleep
import app.nagmedar.ui.sleep.SleepTimer
import app.nagmedar.ui.sleep.SleepTimerDialog
import app.nagmedar.ui.sleep.rememberSleepLeft
import app.nagmedar.ui.stats.TrackStats
import app.nagmedar.ui.stats.TrackStatsIndex
import app.nagmedar.ui.tags.TagEditorPane
import app.nagmedar.ui.tags.TagTarget
import app.nagmedar.ui.theme.NagTheme
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.log10

/** Desktop Kit 1.0: the music view's inspector tabs, by their stable ids. */
internal object InspectorTabs {
    const val TAGS = "tags"
    const val SIGNAL = "signal"
    const val LYRICS = "lyrics"
    const val QUEUE = "queue"

    /** 1.2.0: the tag editor (Metamatik's) on the selection, else on what plays. */
    const val EDIT = "edit"
}

/**
 * 1.6.0: opens a view of the music panel by its id ([InspectorTabs]) from inside the panel (the format opens "Sinyal
 * yolu"); null outside it.
 */
internal val LocalMusicPanelView = staticCompositionLocalOf<((String) -> Unit)?> { null }

/** 1.2.0: where "Düzenle" is among the music panel's views ([MusicInspectorPane]'s order): the last. */
internal const val MUSIC_EDIT_TAB = 4

/**
 * What the music view's inspector is about (Desktop Kit 1.0): the [track] selected in the table
 * (the last one clicked when [selected] are), or none, and then what plays. 1.2.0: the selected [tracks] themselves,
 * for the tag editor.
 */
@Immutable
data class InspectorSubject(val track: Track?, val selected: Int = if (track == null) 0 else 1, val tracks: List<Track> = listOfNotNull(track))

/**
 * 1.1.5 (the owner, 16 Nov: "Tam ekran oynatıcıyı da iptal edelim tablet ve dex modunda"): the player asked for on a
 * tablet's or a DeX window (the bar's cover, title and "Oynatıcıyı aç", the notification) is Müzik's panel of what
 * plays, not the big player over the window (1.0.2-1.1.4). The shell goes to Müzik; the page brings its
 * panel up on what plays (beside it, or as its sheet in a window too narrow), lets go of its selection and takes the request.
 */
object MusicPanelRequest {
    /** A request the page has not taken yet. */
    var pending by mutableStateOf(false)
        private set

    fun ask() {
        pending = true
    }

    internal fun taken() {
        pending = false
    }
}

/**
 * What the music view's inspector shows in each tab (Desktop Kit 1.0): the playback service's in
 * the app ([rememberMusicInspector]), samples in the tests.
 */
@Immutable
class MusicInspectorContent(
    /** "Etiketler ve spektrum": the subject's tags and technical line, its waveform; what plays with its visualiser. */
    val tags: @Composable (InspectorSubject) -> Unit,
    /** "Sinyal yolu": the playing track's signal path. */
    val signal: @Composable (InspectorSubject) -> Unit,
    /** "Sözler": the playing track's lyrics. */
    val lyrics: @Composable (InspectorSubject) -> Unit,
    /** "Sıra": the play queue. */
    val queue: @Composable () -> Unit,
    /** 1.1.2 (the design's tablet page): more in the panel's "⋯" after its views (the visualiser, casting). */
    val menu: @Composable () -> List<MenuEntry> = { emptyList() },
    /**
     * 1.6.0 (Y10): what plays, pinned under every view but "Şimdi çalıyor", which it leads back to (its argument); null
     * when the panel has none (the tests' samples). It shows nothing while no music plays.
     */
    val strip: (@Composable (onOpen: () -> Unit) -> Unit)? = null,
    /** 1.2.0 "Düzenle": the tag editor on the selected tracks, else on what plays; 1.3.0: its "Vazgeç" leaves it ([onClose]). */
    val edit: @Composable (subject: InspectorSubject, onClose: () -> Unit) -> Unit = { _, _ -> },
)

/**
 * The inspector of the music view: its four views over [content], about [subject]. 1.1.2 (the design's tablet page):
 * the panel of what plays ("Şimdi çalıyor"; a selected track's tags under "Seçili parça"), the others behind its "⋯"
 * with [MusicInspectorContent.menu]'s and the panel's hiding. 1.6.0: "Sözler" and "Sıra" have their own buttons beside
 * it, and Ctrl+L turns the panel to "Sıra" and back; under every view but "Şimdi çalıyor" (a selected track's tags too)
 * what plays stays in a strip with its buttons ([MusicInspectorContent.strip]); the sleep timer is in the "⋯", what is
 * left of it under the header's name while it runs.
 */
@Composable
internal fun MusicInspectorPane(state: InspectorState, content: MusicInspectorContent, subject: InspectorSubject, timer: SleepTimer = Sleep.timer) {
    val playing = rememberPlayingUri()
    val tabs = listOf(
        InspectorTab(InspectorTabs.TAGS, stringResource(if (subject.notPlaying(playing)) R.string.nag_inspector_selected else R.string.nag_now_playing)),
        InspectorTab(InspectorTabs.SIGNAL, stringResource(R.string.nag_sp_title)),
        InspectorTab(InspectorTabs.LYRICS, stringResource(R.string.nag_lyrics_title), NagIcons.Lyrics),
        InspectorTab(InspectorTabs.QUEUE, stringResource(R.string.nag_inspector_queue), NagIcons.Queue),
        InspectorTab(InspectorTabs.EDIT, stringResource(R.string.nag_tag_tab)),
    )
    // the last lines rest clear of a floating player bar
    val bottom = LocalShellBottomPadding.current
    // 1.3.0: the view "Düzenle" was opened from, where its "Vazgeç" goes back to
    var beforeEdit by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.selectedTab) { if (state.selectedTab != MUSIC_EDIT_TAB) beforeEdit = state.selectedTab }
    val ids = tabs.map { it.id }
    val openView = remember(state, ids) { { id: String -> state.selectedTab = ids.indexOf(id).coerceAtLeast(0) } }
    val queueTab = ids.indexOf(InspectorTabs.QUEUE)
    QueueCommand { state.selectedTab = if (state.selectedTab == queueTab) 0 else queueTab }
    // O7: the sleep timer, from the menu and from what is left of it in the header
    var sleepOpen by rememberSaveable { mutableStateOf(false) }
    val sleepLabel = stringResource(R.string.nag_sc_sleep_timer)
    val sleepTitle = stringResource(R.string.nag_sleep_title)
    val menu: @Composable () -> List<MenuEntry> = { content.menu() + MenuEntry.Item(sleepLabel, { sleepOpen = true }, icon = NagIcons.Sleep) }
    val left = rememberSleepLeft(timer)
    val running by timer.state.collectAsState()
    val status = when {
        left != null -> InspectorStatus(NagIcons.Sleep, left, sleepTitle) { sleepOpen = true }
        running != null -> InspectorStatus(NagIcons.Sleep, stringResource(R.string.nag_sleep_track_end), sleepTitle) { sleepOpen = true }
        else -> null
    }
    if (sleepOpen) SleepTimerDialog(timer) { sleepOpen = false }
    // back on what plays: a selected track is let go of by the page, which has the selection
    val openPlaying = {
        state.selectedTab = 0
        if (subject.notPlaying(playing)) MusicPanelRequest.ask()
    }
    InspectorPane(tabs, state.selectedTab, { state.selectedTab = it }, onCollapse = state::toggle, menu = menu, status = status) { tab ->
        val strip = content.strip.takeIf { playing != null && (tab.id != InspectorTabs.TAGS || subject.notPlaying(playing)) }
        CompositionLocalProvider(LocalMusicPanelView provides openView) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth().then(if (strip == null) Modifier.padding(bottom) else Modifier)) {
                    when (tab.id) {
                        InspectorTabs.TAGS -> content.tags(subject)
                        InspectorTabs.SIGNAL -> content.signal(subject)
                        InspectorTabs.LYRICS -> content.lyrics(subject)
                        InspectorTabs.EDIT -> content.edit(subject) { state.selectedTab = beforeEdit.takeIf { it != MUSIC_EDIT_TAB } ?: 0 }
                        else -> content.queue()
                    }
                }
                // its ground goes on under the system's buttons
                if (strip != null) Box(Modifier.background(NagTheme.colors.surfaceRaised).padding(bottom)) { strip(openPlaying) }
            }
        }
    }
}

/** A tab's line on whose it is: how many tracks are selected, or a word that the selection is not what plays. */
@Composable
fun InspectorNote(text: String, modifier: Modifier = Modifier) {
    Text(text, style = NagTheme.type.labelSmall, color = NagTheme.colors.textTertiary, modifier = modifier.testTag("inspector-note"))
}

/**
 * The tags tab for a track selected in the table that is not what plays: whose it is ([selected]
 * of them selected), its cover, title, artist and album, its stars ([onRate] opens the rating's window), its
 * technical line and [waveform], then every tag the library and the engine's probe know.
 */
@Composable
fun TrackInspector(
    track: Track,
    selected: Int,
    waveform: Waveform?,
    rating: Int,
    onRate: (() -> Unit)?,
    modifier: Modifier = Modifier,
    stats: Map<String, TrackStats> = emptyMap(),
    /** 1.0.3: its ReplayGain tags, once the probe has read them. */
    replayGain: ReplayGainTags? = null,
    cover: @Composable (Dp) -> Unit = {},
) {
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(dimens.gapL).testTag("track-inspector"),
        verticalArrangement = Arrangement.spacedBy(dimens.gapS),
    ) {
        // 1.6.0: of one track the panel's heading says it already
        if (selected > 1) InspectorNote(pluralStringResource(R.plurals.nag_inspector_selected_of, selected, selected))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.gapM)) {
            cover(72.dp)
            Column(Modifier.weight(1f)) {
                Text(track.title, style = NagTheme.type.title, color = colors.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val line = listOfNotNull(track.artist?.takeIf { it.isNotBlank() }, track.album?.takeIf { it.isNotBlank() }).joinToString(" · ")
                if (line.isNotEmpty()) Text(line, style = NagTheme.type.body, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        track.tech?.let { tech ->
            val parts = listOfNotNull(formatLabel(tech), tech.channels.takeIf { it > 0 }?.let { channelsText(it) })
            Text(parts.joinToString(" · "), style = NagTheme.type.mono, color = colors.textTertiary, maxLines = 2)
        }
        StarsButton(rating, onRate)
        if (waveform != null) {
            WaveformStrip(waveform, Modifier.fillMaxWidth().height(40.dp).padding(vertical = 4.dp), stringResource(R.string.nag_music_waveform))
        }
        HorizontalRule()
        TrackTags(track, stats, replayGain = replayGain)
    }
}

/** The tags the table can show, in the order the tags tab lists them; the stars stand above them. */
private val TAG_COLUMNS = listOf(
    MusicColumn.Title, MusicColumn.Artist, MusicColumn.AlbumArtist, MusicColumn.Album, MusicColumn.Number, MusicColumn.Year,
    MusicColumn.Genre, MusicColumn.Composer, MusicColumn.Duration, MusicColumn.Format, MusicColumn.Depth, MusicColumn.Rate,
    MusicColumn.Bitrate, MusicColumn.Quality, MusicColumn.Plays, MusicColumn.Skips, MusicColumn.LastPlayed, MusicColumn.Added,
)

/**
 * [track]'s tags as the table words them, one under the other, the empty ones left out; its channels;
 * 1.0.3: its [replayGain] tags (the track's and the album's gain and peak, "—" for one the file does
 * not have) once the probe has read them; its folder.
 */
@Composable
fun TrackTags(track: Track, stats: Map<String, TrackStats> = emptyMap(), modifier: Modifier = Modifier, replayGain: ReplayGainTags? = null) {
    val columns = rememberMusicColumns(TAG_COLUMNS, stats)
    Column(modifier.fillMaxWidth().testTag("track-tags"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        columns.forEach { column -> TagRow(column.title, column.value(track), mono = column.mono) }
        track.tech?.channels?.takeIf { it > 0 }?.let { TagRow(stringResource(R.string.nag_inspector_channels), channelsText(it)) }
        replayGain?.let { tags -> ReplayGainRows(tags) }
        TagRow(stringResource(R.string.nag_inspector_folder), track.folder)
    }
}

/** 1.0.3: the four ReplayGain tags, in the mono face as the format is, "—" for one the file has not. */
@Composable
private fun ReplayGainRows(tags: ReplayGainTags) {
    val locale = LocalContext.current.resources.locale()
    val none = stringResource(R.string.nag_inspector_none)
    val rows = remember(tags, locale, none) { replayGainLines(tags, locale, none) }
    TagRow(stringResource(R.string.nag_inspector_track_gain), rows.trackGain, mono = true)
    TagRow(stringResource(R.string.nag_inspector_track_peak), rows.trackPeak, mono = true)
    TagRow(stringResource(R.string.nag_inspector_album_gain), rows.albumGain, mono = true)
    TagRow(stringResource(R.string.nag_inspector_album_peak), rows.albumPeak, mono = true)
}

/** 1.0.3: how the inspector words a file's ReplayGain tags. */
@Immutable
internal data class ReplayGainLines(val trackGain: String, val trackPeak: String, val albumGain: String, val albumPeak: String)

/**
 * 1.0.3: [tags] as the inspector shows them: a gain in dB with its sign ("−6,6 dB"), a peak as the
 * file has it with what it is at full scale ("0,988 · −0,1 dBFS"), [none] for a tag the file lacks.
 */
internal fun replayGainLines(tags: ReplayGainTags, locale: Locale, none: String): ReplayGainLines {
    fun gain(db: Double?) = db?.takeIf { it.isFinite() }?.let { decibels(it, locale) } ?: none
    fun peak(value: Double?): String {
        val peak = value?.takeIf { it.isFinite() && it >= 0 } ?: return none
        val linear = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 3
            maximumFractionDigits = 3
        }.format(peak)
        // a silent file's peak is 0: no level to say in dB
        if (peak <= 0.0) return linear
        return linear + " · " + decibels(20 * log10(peak), locale) + "FS"
    }
    return ReplayGainLines(gain(tags.trackGainDb), peak(tags.trackPeak), gain(tags.albumGainDb), peak(tags.albumPeak))
}

@Composable
private fun TagRow(label: String, value: String, mono: Boolean = false) {
    if (value.isBlank()) return
    val colors = NagTheme.colors
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = NagTheme.type.labelSmall, color = colors.textTertiary, maxLines = 2, modifier = Modifier.width(104.dp).padding(top = 2.dp, end = 8.dp))
        Text(value, style = if (mono) NagTheme.type.mono else NagTheme.type.body, color = colors.text, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}

/** A track's waveform at rest, as the timeline draws it soft: its loudness bar by bar. */
@Composable
fun WaveformStrip(waveform: Waveform, modifier: Modifier = Modifier, label: String = "") {
    val tint = NagTheme.colors.textTertiary.copy(alpha = 0.55f)
    val density = LocalDensity.current
    val bar = with(density) { 2.dp.toPx() }
    val gap = with(density) { 1.dp.toPx() }
    Canvas(modifier.semantics { if (label.isNotEmpty()) contentDescription = label }) {
        val count = (size.width / (bar + gap)).toInt().coerceAtLeast(1)
        val levels = softLevels(waveform, count)
        val middle = size.height / 2f
        levels.forEachIndexed { i, level ->
            val half = (level * middle).coerceAtLeast(bar / 2f)
            drawRoundRect(tint, Offset(i * (bar + gap), middle - half), Size(bar, 2 * half), CornerRadius(bar / 2f))
        }
    }
}

// ------------------------------------------------------------------ the app's tabs

/**
 * The inspector's tabs on the playback service and the library (Desktop Kit 1.0): the full-screen
 * lyrics and visualiser are [onFullScreenLyrics] and [onFullScreenVisualizer]; [undo] brings back
 * what the queue tab took out.
 */
@Composable
fun rememberMusicInspector(onFullScreenLyrics: () -> Unit, onFullScreenVisualizer: () -> Unit, undo: UndoBarState?): MusicInspectorContent {
    val lyrics by rememberUpdatedState(onFullScreenLyrics)
    val visualizer by rememberUpdatedState(onFullScreenVisualizer)
    return remember(undo) {
        MusicInspectorContent(
            tags = { subject -> TagsTab(subject) { visualizer() } },
            signal = { subject -> SignalTab(subject) },
            lyrics = { subject -> LyricsTab(subject) { lyrics() } },
            queue = { QueueTab(undo) },
            menu = { panelMenu { visualizer() } },
            edit = { subject, onClose -> EditTab(subject, onClose) },
            strip = { onOpen -> MusicPanelStrip(onOpen) },
        )
    }
}

/**
 * 1.1.2: the panel's "⋯" after its views: the visualiser in the panel (S-611, on and off as in Settings › Visualiser) and
 * over the window, the device picker while VLC's casting setting is on (S-1302).
 */
@Composable
private fun panelMenu(onFullScreenVisualizer: () -> Unit): List<MenuEntry> {
    val prefs = rememberNagmedarPreferences()
    val shown = prefs.visualizer.music
    val canCast = rememberCastingEnabled()
    val visualizer = stringResource(R.string.nag_vis_title)
    val fullScreen = stringResource(R.string.nag_sc_visualizer)
    val cast = stringResource(R.string.nag_sc_cast)
    return listOfNotNull(
        MenuEntry.Item(visualizer, { prefs.updateVisualizer(prefs.visualizer.copy(music = !shown)) }, icon = NagIcons.Visualizer, checked = shown),
        MenuEntry.Item(fullScreen, onFullScreenVisualizer, icon = NagIcons.Fullscreen),
        if (canCast) MenuEntry.Item(cast, { Casting.openPicker() }, icon = NagIcons.Cast) else null,
    )
}

/** The uri of the music that plays; null when nothing does (or a stream, a video). */
@Composable
private fun rememberPlayingUri(): String? = rememberNowPlaying().media?.takeIf { it.type == MediaWrapper.TYPE_AUDIO }?.uri?.toString()

/** Whether the subject is a selected track other than what plays. */
private fun InspectorSubject.notPlaying(playing: String?): Boolean = track != null && track.uri != playing

/**
 * The tags tab: with nothing selected, or the selection being what plays, the now playing pane
 * (artwork, title, links, format, stars, visualiser, waveform timeline, chapters) and its tags under it; else the
 * selected track's.
 */
@Composable
private fun TagsTab(subject: InspectorSubject, onFullScreenVisualizer: () -> Unit) {
    val context = LocalContext.current
    val playing = rememberPlayingUri()
    val stats by TrackStatsIndex.stats.collectAsState()
    LaunchedEffect(Unit) { TrackStatsIndex.follow(context) }
    val track = subject.track
    if (track == null || !subject.notPlaying(playing)) {
        // 1.1.2 (the design's tablet page): what plays as the design's panel, its tags under it
        val openView = LocalMusicPanelView.current
        MusicNowPlaying(
            onFullScreenVisualizer = onFullScreenVisualizer,
            withQueue = false,
            withLyrics = false,
            below = { PlayingTags(stats) },
            designed = true,
            onSignalPath = openView?.let { open -> { open(InspectorTabs.SIGNAL) } },
            onQueue = openView?.let { open -> { open(InspectorTabs.QUEUE) } },
        )
        return
    }
    // 1.0.3: the file's ReplayGain tags, read now if the probe has not come to it yet
    val gains by TrackTechIndex.gains.collectAsState()
    val file = remember(track.uri) { CueUri.file(track.uri) }
    LaunchedEffect(file) { TrackTechIndex.readGains(context, file) }
    val coverTrack = remember(track) { CoverTrack.of(track) }
    val side = 72.dp
    val px = with(LocalDensity.current) { side.roundToPx() }
    val coverLabel = stringResource(R.string.nag_cover_menu)
    val image = rememberCover(coverTrack, px)
    val coverMenu = rememberCoverMenu(coverTrack)
    // 1.6.0: the rating's window, opened by the stars
    var rate by remember(track) { mutableStateOf(false) }
    if (rate) RatingDialog(listOf(track), stats, onRate = { stars -> TrackStatsIndex.rate(context, track.statsKey, stars) }, onDismiss = { rate = false })
    TrackInspector(
        track = track,
        selected = subject.selected,
        waveform = rememberWaveform(track.uri),
        rating = stats[track.statsKey]?.rating ?: 0,
        onRate = { rate = true },
        stats = stats,
        replayGain = gains[file],
        cover = { CoverMenuButton(image, side, coverLabel, coverMenu) },
    )
}

/** What plays, as the library knows it: its tags under the now playing pane. */
@Composable
private fun PlayingTags(stats: Map<String, TrackStats>) {
    val context = LocalContext.current
    val media = rememberNowPlaying().media?.takeIf { it.type == MediaWrapper.TYPE_AUDIO } ?: return
    val tech by TrackTechIndex.tech.collectAsState()
    val gains by TrackTechIndex.gains.collectAsState()
    val file = remember(media) { media.uri?.toString()?.let(CueUri::file) }
    LaunchedEffect(file) { if (file != null) TrackTechIndex.readGains(context, file) }
    val track = remember(media, tech) { media.toTrack(file?.let { tech[it] }) }
    Spacer(Modifier.height(NagTheme.dimens.gapS))
    HorizontalRule()
    Spacer(Modifier.height(NagTheme.dimens.gapS))
    TrackTags(track, stats, replayGain = file?.let { gains[it] })
}

/** The signal path of what plays; a word when the selection is another track. */
@Composable
private fun SignalTab(subject: InspectorSubject) {
    val dimens = NagTheme.dimens
    val playing = rememberPlayingUri()
    val path = rememberSignalPath()
    // S-613: the output's latency profile, on the path's last stage, as the equaliser's side has it
    val applied by LatencyCenter.applied.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(dimens.gapL), verticalArrangement = Arrangement.spacedBy(dimens.gapS)) {
        if (subject.notPlaying(playing)) InspectorNote(stringResource(R.string.nag_inspector_not_playing))
        SignalPathCard(
            path,
            MusicEngineAccess.controller?.outputDevice,
            blind = AbTest.state.phase == AbTestState.Phase.Blind,
            outputLatencyMs = applied?.delayMs ?: 0,
        )
    }
}

/** The lyrics of what plays (word by word where the file times them); a word when the selection is another track. */
@Composable
private fun LyricsTab(subject: InspectorSubject, onFullScreen: () -> Unit) {
    val dimens = NagTheme.dimens
    val playing = rememberPlayingUri()
    Column(Modifier.fillMaxSize().padding(dimens.gapL), verticalArrangement = Arrangement.spacedBy(dimens.gapS)) {
        if (subject.notPlaying(playing)) InspectorNote(stringResource(R.string.nag_inspector_not_playing))
        PlayingLyrics(Modifier.weight(1f).fillMaxWidth(), onFullScreen = onFullScreen)
    }
}

/**
 * 1.2.0 "Düzenle": the tag editor (Metamatik's) on the selected tracks, else on what plays; a CUE sheet's tracks are
 * left out (their tags are their sheet's).
 */
@Composable
private fun EditTab(subject: InspectorSubject, onClose: () -> Unit) {
    val playing = rememberNowPlaying().media?.takeIf { it.type == MediaWrapper.TYPE_AUDIO }
    val tracks = subject.tracks
    val wanted = remember(tracks, playing) {
        if (tracks.isNotEmpty()) {
            tracks.mapNotNull(TagTarget::of)
        } else {
            listOfNotNull(playing?.uri?.toString()?.let { TagTarget.of(it, playing.title, playing.artistName) })
        }
    }
    TagEditorPane(
        wanted,
        Modifier.fillMaxSize(),
        empty = if (tracks.isNotEmpty()) stringResource(R.string.nag_tag_cue) else null,
        onCancel = onClose,
    )
}

/** The play queue, as "Sıradaki" has it, without its close button. */
@Composable
private fun QueueTab(undo: UndoBarState?) {
    val queue = rememberPlayQueue()
    QueuePanel(queue.entries, queue.current, queue, onClose = null, modifier = Modifier.fillMaxSize(), undo = undo, background = NagTheme.colors.surface)
}
