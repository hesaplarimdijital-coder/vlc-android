package app.nagmedar.ui.podcast

import android.content.Context
import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.data.leftAtItsEnd
import app.nagmedar.ui.R
import app.nagmedar.ui.audio.locale
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MoreButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.NagPlayButton
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.components.toActionGroups
import app.nagmedar.ui.components.toneColors
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.library.MediaFile
import app.nagmedar.ui.library.fileMenuEntries
import app.nagmedar.ui.playback.PlayButton
import app.nagmedar.ui.playback.PlaybackRules
import app.nagmedar.ui.radio.record.RecordingText
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.currentWidthClass
import app.nagmedar.ui.theme.NagTheme
import java.text.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------- what a row says of its episode

/** 1.6.0: an episode's date in a row: "11 Eki", with its year when it is not [year], this one. */
internal class EpisodeDates(locale: Locale, private val year: Int) {
    private val whole = DateFormat.getDateInstance(DateFormat.MEDIUM, locale)
    private val short = (whole as? SimpleDateFormat)?.let { SimpleDateFormat(withoutYear(it.toPattern()), locale) } ?: whole
    private val calendar = Calendar.getInstance()

    /** Null for an episode whose feed gives no date. */
    fun of(at: Long): String? {
        if (at <= 0) return null
        calendar.timeInMillis = at
        return (if (calendar.get(Calendar.YEAR) == year) short else whole).format(Date(at))
    }

    companion object {
        /** "d MMM y" and "MMM d, y" without the year and what parts it from the rest. */
        fun withoutYear(pattern: String): String = pattern.replace(Regex("[^\\p{L}']*y+[^\\p{L}']*"), "")
    }
}

@Composable
internal fun rememberEpisodeDates(year: Int): EpisodeDates {
    val res = LocalContext.current.resources
    return remember(res.configuration, year) { EpisodeDates(res.locale(), year) }
}

/** 1.6.0: a row's second line: [text], and for an episode left in the middle how much of it was heard, 0 to 1. */
internal data class EpisodeLine(val text: String, val heard: Float? = null)

/**
 * 1.6.0: "11 Eki · 1 sa 2 dk", or of an episode left in the middle "23 dk kaldı" (the place it was left when its length is
 * not known). [now]: the player has it; its place is the player's while it is paused, and while it plays the one saved
 * every few seconds. Of a show not subscribed to no place is kept ([PodcastEpisode.previewed]).
 */
internal fun episodeLine(res: Resources, dates: EpisodeDates, episode: PodcastEpisode, now: PagePlaying? = null): EpisodeLine {
    if (!episode.previewed && !episode.played) {
        val place = PlaybackRules.shownPositionMs(episode.positionMs, false, now?.takeIf { !it.playing }?.listening(), durationMs = episode.durationMs)
        val length = now?.lengthMs?.takeIf { it > 0 } ?: episode.durationMs
        if (place >= PlaybackRules.RESUME_MIN_MS) {
            if (length <= 0) return EpisodeLine(playLabel(res, PlayButton.Resume(place)))
            if (length > place) return EpisodeLine(res.getString(R.string.nag_pod_ep_left, minutes(res, length - place + MINUTE_MS - 1)), place.toFloat() / length)
        }
    }
    return EpisodeLine(listOfNotNull(dates.of(episode.publishedAt), episode.durationMs.takeIf { it > 0 }?.let { minutes(res, it) }).joinToString(" · "))
}

private const val MINUTE_MS = 60_000L

/** "1 sa 2 dk", "54 dk"; never less than a minute. */
private fun minutes(res: Resources, ms: Long): String = RecordingText.length(res, (ms / MINUTE_MS).toInt().coerceAtLeast(1))

/** 1.6.0: whether [episode] is a new one of [feed]'s: added since the subscription, not played, not begun. */
internal fun isFresh(feed: PodcastFeed, episode: PodcastEpisode): Boolean =
    !episode.previewed && !episode.played && episode.addedAt > feed.subscribedAt && episode.positionMs < PlaybackRules.RESUME_MIN_MS

/** The second line drawn: what is before the words ([mark]), the words, and a thin line of how much was heard. */
@Composable
internal fun EpisodeLineView(line: EpisodeLine, modifier: Modifier = Modifier, mark: (@Composable () -> Unit)? = null) {
    if (line.text.isEmpty() && mark == null) return
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        mark?.invoke()
        Text(line.text, style = NagTheme.type.labelSmall, color = NagTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (line.heard != null) HeardLine(line.heard, Modifier.padding(start = 2.dp).weight(1f, fill = false).widthIn(max = 140.dp))
    }
}

/** How much of an episode was heard, as a thin line; the words beside it say it to a screen reader. */
@Composable
internal fun HeardLine(heard: Float, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Box(modifier.fillMaxWidth().height(3.dp).clip(shape).background(NagTheme.colors.hover).testTag("podcast-heard")) {
        Box(Modifier.fillMaxWidth(heard.coerceIn(0f, 1f)).fillMaxHeight().background(NagTheme.colors.accent, shape))
    }
}

/** 1.6.0: an episode's play button in a list, the player's and [starting] taken into account: what it says, what it shows, whether it waits. */
internal class RowPlay(val word: String, val icon: ImageVector, val loaded: Boolean, val waiting: Boolean)

internal fun rowPlay(res: Resources, episode: PodcastEpisode, playing: PagePlaying?, startingId: Long?): RowPlay {
    val now = playing?.takeIf { it.episodeId == episode.id }
    val button = PlaybackRules.playButton(episode.positionMs, episode.played, now?.listening(), startingId == episode.id, episode.durationMs)
    val pauses = button == PlayButton.Pause || button == PlayButton.Starting
    return RowPlay(playLabel(res, button), if (pauses) NagIcons.Pause else NagIcons.Play, loaded = now != null || button == PlayButton.Starting, waiting = button == PlayButton.Starting)
}

/** The play button of a row: the filled one is the episode's the player has, and pauses it or goes on with it. */
@Composable
internal fun RowPlayButton(play: RowPlay, onPress: () -> Unit) {
    NagPlayButton(play.word, onPress, enabled = !play.waiting, icon = play.icon, filled = play.loaded, modifier = Modifier.testTag("podcast-play"))
}

/** What is done with an episode from a list: play it, open it, its show ([onShow], where the list is not the show's), download it, mark it, copy its address. */
internal fun episodeMenu(context: Context, feed: PodcastFeed, episode: PodcastEpisode, play: RowPlay, download: DownloadUi, actions: PodcastActions, onOpen: () -> Unit, onShow: (() -> Unit)? = null): List<MenuEntry> {
    val res = context.resources
    val kept = !episode.previewed
    return listOfNotNull(
        MenuEntry.Item(play.word, { actions.onTogglePlay(feed, episode) }, icon = play.icon),
        MenuEntry.Item(res.getString(R.string.nag_pod_open_episode), onOpen, icon = NagIcons.Info),
        onShow?.let { MenuEntry.Item(res.getString(R.string.nag_pod_open_show), it, icon = NagIcons.Podcasts) },
        if (kept) downloadEntry(res, episode, download, actions) else null,
        if (kept) {
            MenuEntry.Item(
                res.getString(if (episode.played) R.string.nag_pod_mark_unplayed else R.string.nag_pod_mark_played),
                { actions.onSetPlayed(episode.id, !episode.played) },
                icon = NagIcons.Check,
            )
        } else {
            null
        },
        MenuEntry.Item(res.getString(R.string.nag_pod_copy_episode_address), { actions.onCopy(episode.audioUrl) }),
    ) + downloadedFileEntries(context, episode, download)
}

// ---------------------------------------------------------------- a show's episode

/**
 * A show's episode on its page. 1.6.0: its title; under it its date and length, or how much is left of one left in the
 * middle; a dot before a new one's alone, a tick before a played one's. The one the player has is in the accent colour
 * and its button, the only filled one, pauses it.
 */
@Composable
internal fun EpisodeRow(
    page: PodcastPage,
    episode: PodcastEpisode,
    dates: EpisodeDates,
    actions: PodcastActions,
    download: DownloadUi,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val res = context.resources
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val feed = page.summary.feed
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    val compact = currentWidthClass() == WidthClass.Compact
    // 1.6.0: one heard to its end whose mark a version before took away is shown as the played one it is; nothing is written
    val shown = if (episode.leftAtItsEnd) episode.copy(played = true) else episode
    val play = rowPlay(res, shown, page.playing, page.startingId)
    val open = { actions.onOpenEpisode(episode.id) }
    val menu = { episodeMenu(context, feed, shown, play, download, actions, open) }
    ContextMenuArea(
        entries = menu,
        accessibilityLabel = res.getString(R.string.nag_pod_actions),
        modifier = modifier.fillMaxWidth().padding(horizontal = dimens.pagePadding - ROW_PAD),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .focusRing(state, shape)
                .background(stateBackground(state, selected), shape)
                .nagClickable(interaction, open, onClickLabel = res.getString(R.string.nag_pod_open_episode))
                .padding(start = ROW_PAD, end = if (compact) 0.dp else ROW_PAD - PLAY_ROOM, top = 6.dp, bottom = 6.dp)
                .testTag("podcast-episode"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    episode.title,
                    style = NagTheme.type.bodyStrong,
                    color = when {
                        play.loaded -> colors.accentText
                        shown.played -> colors.textSecondary
                        else -> colors.text
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                EpisodeLineView(
                    episodeLine(res, dates, shown, page.playing?.takeIf { it.episodeId == episode.id }),
                    mark = when {
                        // whether it was played is known of a subscription's episodes alone
                        episode.previewed -> null
                        shown.played -> ({ PlayedMark() })
                        isFresh(feed, shown) -> ({ FreshMark() })
                        else -> null
                    },
                )
            }
            DownloadMark(download)
            RowPlayButton(play) { actions.onTogglePlay(feed, episode) }
            // a phone's episode ends with "⋯": the same menu as the long press, as a sheet (Desktop Kit 1.0)
            if (compact) {
                MoreButton(groups = { menu().toActionGroups() }, title = episode.title)
            }
        }
    }
}

/** A row's own room before its words, for its hover and focus; the words stand on the page's margin. */
internal val ROW_PAD = 8.dp

/** A play button's own room around its circle: the circle is what stands on the margin at a row's end. */
internal val PLAY_ROOM = 3.dp

@Composable
private fun FreshMark() {
    val fresh = stringResource(R.string.nag_pod_new_badge)
    Box(Modifier.size(8.dp).background(NagTheme.colors.accent, CircleShape).semantics { contentDescription = fresh }.testTag("podcast-episode-new"))
}

@Composable
private fun PlayedMark() {
    Icon(NagIcons.Check, contentDescription = stringResource(R.string.nag_pod_played), tint = NagTheme.colors.textTertiary, modifier = Modifier.size(14.dp))
}

/** The menu line of an episode's download: download, stop it, or delete the file, by where it stands. */
private fun downloadEntry(res: android.content.res.Resources, episode: PodcastEpisode, download: DownloadUi, actions: PodcastActions): MenuEntry.Item = when (download) {
    DownloadUi.None, DownloadUi.Failed -> MenuEntry.Item(res.getString(R.string.nag_pod_download), { actions.onDownload(episode.id) }, icon = NagIcons.Downloads)
    DownloadUi.Queued, is DownloadUi.Running -> MenuEntry.Item(res.getString(R.string.nag_pod_download_stop), { actions.onCancelDownload(episode.id) }, icon = NagIcons.Close)
    is DownloadUi.Done -> MenuEntry.Item(res.getString(R.string.nag_pod_download_delete), { actions.onDeleteDownload(episode.id) }, icon = NagIcons.Delete, destructive = true)
}

/** A downloaded episode's file: shared ("Paylaş…") or shown in its folder ("Dosyada göster"); nothing before it is down. */
private fun downloadedFileEntries(context: Context, episode: PodcastEpisode, download: DownloadUi): List<MenuEntry> {
    val location = episode.downloadPath?.takeIf { download is DownloadUi.Done } ?: return emptyList()
    val file = MediaFile(DownloadFiles.uriOf(location), video = DownloadFiles.mimeOf(episode).startsWith("video/"), name = episode.title)
    val entries = fileMenuEntries(context, file)
    return if (entries.isEmpty()) entries else listOf(MenuEntry.Separator) + entries
}

/** What a row says of its episode's download: nothing before it, a few words while it waits or runs, a mark once it is on the device or failed. */
@Composable
private fun DownloadMark(download: DownloadUi) {
    val colors = NagTheme.colors
    when (download) {
        DownloadUi.None -> Unit
        DownloadUi.Queued -> Text(stringResource(R.string.nag_pod_download_queued_short), style = NagTheme.type.labelSmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("podcast-download-mark"))
        is DownloadUi.Running -> {
            val percent = download.progress?.fraction?.let { NumberFormat.getPercentInstance(LocalContext.current.resources.locale()).format(it.toDouble()) }
            Text(percent ?: stringResource(R.string.nag_pod_download_starting), style = NagTheme.type.labelSmall, color = colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("podcast-download-mark"))
        }
        is DownloadUi.Done -> Icon(
            NagIcons.Downloads,
            contentDescription = stringResource(R.string.nag_pod_download_done_short),
            tint = toneColors(StateTone.Success).icon,
            modifier = Modifier.size(16.dp).testTag("podcast-download-mark"),
        )
        DownloadUi.Failed -> Icon(
            NagIcons.Warning,
            contentDescription = stringResource(R.string.nag_pod_download_failed_short),
            tint = toneColors(StateTone.Warning).icon,
            modifier = Modifier.size(16.dp).testTag("podcast-download-mark"),
        )
    }
}

