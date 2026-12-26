package app.nagmedar.ui.podcast

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode as ComposeInputMode
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.data.PodcastFeed
import app.nagmedar.ui.R
import app.nagmedar.ui.audio.locale
import app.nagmedar.ui.components.IconMenuButton
import app.nagmedar.ui.components.ListAppear
import app.nagmedar.ui.components.LoadingState
import app.nagmedar.ui.components.MenuEntry
import app.nagmedar.ui.components.MenuPopup
import app.nagmedar.ui.components.MoreButton
import app.nagmedar.ui.components.NagButton
import app.nagmedar.ui.components.NagIconButton
import app.nagmedar.ui.components.NagIcons
import app.nagmedar.ui.components.NagPlayButton
import app.nagmedar.ui.components.PullToRefresh
import app.nagmedar.ui.components.StateAction
import app.nagmedar.ui.components.StatePanel
import app.nagmedar.ui.components.StateTone
import app.nagmedar.ui.components.ToneBadge
import app.nagmedar.ui.components.collectState
import app.nagmedar.ui.components.focusRing
import app.nagmedar.ui.components.listAppear
import app.nagmedar.ui.components.nagClickable
import app.nagmedar.ui.components.rememberListAppear
import app.nagmedar.ui.components.stateBackground
import app.nagmedar.ui.components.toActionGroups
import app.nagmedar.ui.components.toneColors
import app.nagmedar.ui.covers.CoverTile
import app.nagmedar.ui.input.ContextMenuArea
import app.nagmedar.ui.library.MediaFile
import app.nagmedar.ui.library.fileMenuEntries
import app.nagmedar.ui.library.formatDuration
import app.nagmedar.ui.playback.PlayButton
import app.nagmedar.ui.playback.PlaybackRules
import app.nagmedar.ui.shell.LocalShellBottomPadding
import app.nagmedar.ui.shell.WidthClass
import app.nagmedar.ui.shell.currentWidthClass
import app.nagmedar.ui.shell.detailSharedCard
import app.nagmedar.ui.shell.detailSharedElement
import app.nagmedar.ui.shell.plus
import app.nagmedar.ui.theme.InputMode
import app.nagmedar.ui.theme.NagTheme
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date

/**
 * S-1101: a podcast's page: its cover, who makes it, how many episodes are new, then the episodes, the newest first, each
 * with its date, its length and whether it was listened to. A click or Enter opens the episode's page
 * (S-205), its play button plays it; its menu plays, downloads (S-1103), marks it listened to or not and copies its address.
 * [downloads] are the downloads running now; [selected] is the episode whose page is open beside the list.
 *
 * 1.6.0: under the show's name one row of buttons: "Abone" (a tap offers "Abonelikten çık") and the episode to go on with
 * or the newest; its settings, its web page, where to support it and its RSS address are behind the page's "⋮". A show
 * not subscribed to ([PodcastPage.preview]) has the same page: "Abone ol" is its main button, its episodes play, and what
 * is kept of a subscription's (new, played, downloads, settings) is not there.
 */
@Composable
internal fun PodcastPageView(
    page: PodcastPage,
    fullScreen: Boolean,
    actions: PodcastActions,
    downloads: Map<Long, DownloadProgress> = emptyMap(),
    selected: Long? = null,
    /** 1.0.8: the show being read again (a pull on its page, or every subscription's). */
    refreshing: Boolean = false,
) {
    val res = LocalContext.current.resources
    val dimens = NagTheme.dimens
    val feed = page.summary.feed
    val dates = remember(res.configuration) { DateFormat.getDateInstance(DateFormat.MEDIUM, res.locale()) }
    // 1.0.3: on a phone a show's episodes arrive in turn (again once they are read after the skeleton)
    // (1.6.0: by its address: subscribed to on its page, it is the same show)
    val appear = rememberListAppear(FeedUrl.key(feed.feedUrl), page.episodes == null)
    // 1.0.8 (Desktop Kit 2.8.0): a finger pulling the page down reads the show again
    PullToRefresh(refreshing, { actions.onRefreshShow(feed.id) }, enabled = NagTheme.inputMode == InputMode.Touch && page.episodes != null) { PageList(page, fullScreen, actions, downloads, selected, appear, dates) }
}

@Composable
private fun PageList(
    page: PodcastPage,
    fullScreen: Boolean,
    actions: PodcastActions,
    downloads: Map<Long, DownloadProgress>,
    selected: Long?,
    appear: ListAppear,
    dates: DateFormat,
) {
    val dimens = NagTheme.dimens
    val feed = page.summary.feed
    LazyColumn(
        Modifier.fillMaxSize().background(NagTheme.colors.background).testTag("podcast-page"),
        contentPadding = PaddingValues(bottom = dimens.gapL) + LocalShellBottomPadding.current,
    ) {
        item(key = "top") { PageTop(page, fullScreen, actions) }
        val episodes = page.episodes
        val failure = page.preview?.failure
        if (failure != null) {
            item(key = "failed") { PageFailed(failure) { actions.onRefreshShow(feed.id) } }
        } else if (episodes == null) {
            item(key = "loading") { LoadingState(stringResource(R.string.nag_pod_episodes_loading), Modifier.padding(horizontal = dimens.pagePadding - dimens.gapL), posters = 0) }
        } else {
            itemsIndexed(episodes, key = { _, episode -> episode.id }) { index, episode ->
                EpisodeRow(page.preview != null, feed, episode, dates, actions, DownloadUi.of(episode, downloads[episode.id]), episode.id == selected, Modifier.listAppear(appear, index))
            }
        }
    }
}

/** 1.6.0: why the feed of a show not subscribed to could not be read, and again. */
@Composable
private fun PageFailed(failure: FeedFailure, onRetry: () -> Unit) {
    val offline = failure is FeedFailure.Offline
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        StatePanel(
            tone = if (offline) StateTone.Neutral else StateTone.Warning,
            icon = if (offline) NagIcons.NetworkOff else NagIcons.Warning,
            title = stringResource(R.string.nag_pod_page_failed),
            description = failure.describe(LocalContext.current.resources),
            primary = StateAction(stringResource(R.string.nag_pod_retry), onRetry),
            modifier = Modifier.testTag("podcast-page-failed"),
        )
    }
}

@Composable
private fun PageTop(page: PodcastPage, fullScreen: Boolean, actions: PodcastActions) {
    val res = LocalContext.current.resources
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val type = NagTheme.type
    val feed = page.summary.feed
    val cover = rememberPodcastCover(feed.imageUrl, with(LocalDensity.current) { PAGE_COVER.roundToPx() })
    var expanded by rememberSaveable(FeedUrl.key(feed.feedUrl)) { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = dimens.pagePadding, vertical = dimens.gapS), verticalArrangement = Arrangement.spacedBy(dimens.gapM)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            NagIconButton(
                if (fullScreen) NagIcons.ChevronLeft else NagIcons.Close,
                stringResource(if (fullScreen) R.string.nag_pod_back else R.string.nag_pod_close),
                actions.onClosePage,
                modifier = Modifier.testTag("podcast-page-close"),
            )
            IconMenuButton(
                NagIcons.MoreVertical,
                stringResource(R.string.nag_pod_more),
                entries = { pageMenu(res, page, actions) },
                modifier = Modifier.testTag("podcast-page-more"),
            )
        }
        // 1.0.3: on a phone the show's tile grows into this header, its cover flies to this one
        Row(
            Modifier.detailSharedCard(podcastCardKey(feed.feedUrl)),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverTile(cover, PAGE_COVER, Modifier.detailSharedElement(podcastCoverKey(feed.feedUrl)), corner = dimens.radiusControl, placeholder = NagIcons.Podcasts)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    feed.title,
                    style = type.display.copy(fontSize = type.size(if (NagTheme.inputMode == InputMode.Pointer) 26f else 28f), lineHeight = type.size(32f)),
                    color = colors.text,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                feed.author?.let { Text(it, style = type.body, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                // nothing is said of how many while nobody has told (an address just pasted)
                if (page.summary.episodeCount > 0 || page.episodes != null) {
                    Text(
                        res.getQuantityString(R.plurals.nag_pod_episodes, page.summary.episodeCount, page.summary.episodeCount),
                        style = type.labelSmall,
                        color = colors.textSecondary,
                    )
                }
                if (page.summary.newCount > 0) {
                    ToneBadge(pluralStringResource(R.plurals.nag_pod_new, page.summary.newCount, page.summary.newCount), StateTone.Info, Modifier.padding(top = 4.dp))
                }
            }
        }
        // nothing to subscribe to or play while the feed cannot be read
        if (page.preview?.failure == null) PageActions(page, actions)
        feed.description?.let { description ->
            val interaction = remember { MutableInteractionSource() }
            val state = interaction.collectState()
            val shape = RoundedCornerShape(dimens.radiusSmall)
            Text(
                description,
                style = NagTheme.type.body,
                color = colors.textSecondary,
                maxLines = if (expanded) Int.MAX_VALUE else DESCRIPTION_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .focusRing(state, shape)
                    .nagClickable(
                        interaction,
                        { expanded = !expanded },
                        role = Role.Button,
                        onClickLabel = res.getString(if (expanded) R.string.nag_pod_less else R.string.nag_pod_more_text),
                    )
                    .testTag("podcast-description"),
            )
        }
    }
}

@Composable
private fun EpisodeRow(
    preview: Boolean,
    feed: PodcastFeed,
    episode: PodcastEpisode,
    dates: DateFormat,
    actions: PodcastActions,
    download: DownloadUi,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val res = context.resources
    val colors = NagTheme.colors
    val dimens = NagTheme.dimens
    val interaction = remember { MutableInteractionSource() }
    val state = interaction.collectState()
    val shape = RoundedCornerShape(dimens.radiusControl)
    val played = episode.played
    val fresh = !preview && !played && episode.addedAt > feed.subscribedAt
    // the episode page's rule: "Devam et · 0:43" where it was left, else "Oynat" (a row starts it, never pauses it)
    val playWord = playLabel(res, PlaybackRules.playButton(episode.positionMs, played, now = null, durationMs = episode.durationMs))
    val meta = listOfNotNull(
        episode.publishedAt.takeIf { it > 0 }?.let { dates.format(Date(it)) },
        episode.durationMs.takeIf { it > 0 }?.let { formatDuration(it) },
    ).joinToString(" · ")
    val menu = {
        listOfNotNull(
            MenuEntry.Item(playWord, { actions.onPlay(feed, episode) }, icon = NagIcons.Play),
            MenuEntry.Item(res.getString(R.string.nag_pod_open_episode), { actions.onOpenEpisode(episode.id) }, icon = NagIcons.Info),
            if (preview) null else downloadEntry(res, episode, download, actions),
            if (preview) {
                null
            } else {
                MenuEntry.Item(
                    res.getString(if (played) R.string.nag_pod_mark_unplayed else R.string.nag_pod_mark_played),
                    { actions.onSetPlayed(episode.id, !played) },
                    icon = NagIcons.Check,
                )
            },
            MenuEntry.Item(res.getString(R.string.nag_pod_copy_episode_address), { actions.onCopy(episode.audioUrl) }),
        ) + downloadedFileEntries(context, episode, download)
    }
    ContextMenuArea(
        entries = menu,
        accessibilityLabel = res.getString(R.string.nag_pod_actions),
        modifier = modifier.fillMaxWidth().padding(horizontal = dimens.gapS),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .focusRing(state, shape)
                .background(stateBackground(state, selected), shape)
                .nagClickable(interaction, { actions.onOpenEpisode(episode.id) }, onClickLabel = res.getString(R.string.nag_pod_open_episode))
                .padding(start = 8.dp, top = 6.dp, bottom = 6.dp)
                .testTag("podcast-episode"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1.6.0: whether it was played is known of a subscription's episodes alone
            if (!preview) Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                if (played) {
                    Icon(NagIcons.Check, contentDescription = stringResource(R.string.nag_pod_played), tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                } else {
                    val unplayed = stringResource(R.string.nag_pod_unplayed)
                    Box(Modifier.size(8.dp).background(colors.accent, CircleShape).semantics { contentDescription = unplayed })
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    episode.title,
                    style = if (played) NagTheme.type.body else NagTheme.type.bodyStrong,
                    color = if (played) colors.textSecondary else colors.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (meta.isNotEmpty()) Text(meta, style = NagTheme.type.labelSmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (fresh) ToneBadge(stringResource(R.string.nag_pod_new_badge), StateTone.Info, Modifier.testTag("podcast-episode-new"))
            DownloadMark(download)
            NagPlayButton(playWord, { actions.onPlay(feed, episode) }, modifier = Modifier.testTag("podcast-play"))
            // a phone's episode ends with "⋯": the same menu as the long press, as a sheet (Desktop Kit 1.0)
            if (currentWidthClass() == WidthClass.Compact) {
                MoreButton(groups = { menu().toActionGroups() }, title = episode.title)
            }
        }
    }
}

/** The page's "⋮": what is seldom asked of a show, in the order it is asked for; without a subscription there are no settings. */
private fun pageMenu(res: android.content.res.Resources, page: PodcastPage, actions: PodcastActions): List<MenuEntry> {
    val feed = page.summary.feed
    return listOfNotNull(
        if (page.preview != null) null else MenuEntry.Item(res.getString(R.string.nag_pod_show_settings), { actions.onShowSettings(feed.id) }, icon = NagIcons.Settings),
        feed.link?.let { link -> MenuEntry.Item(res.getString(R.string.nag_pod_web_page), { actions.onOpenLink(link) }, icon = NagIcons.Network) },
        feed.fundingUrl?.let { url -> MenuEntry.Item(res.getString(R.string.nag_pod_support), { actions.onOpenLink(url) }, icon = NagIcons.Star) },
        MenuEntry.Item(res.getString(R.string.nag_pod_copy_address), { actions.onCopy(feed.feedUrl) }),
    )
}

/**
 * 1.6.0: the page's one row of buttons. Subscribed to: "✓ Abone" and, filled, the episode to go on with ("Devam et ·
 * 12:40"), the one that plays ("Duraklat") or the newest ("Son bölümü oynat"). Before that: "Abone ol", filled and as
 * wide as the page, and the newest episode's play button.
 */
@Composable
private fun PageActions(page: PodcastPage, actions: PodcastActions) {
    val res = LocalContext.current.resources
    val feed = page.summary.feed
    val preview = page.preview
    val head = page.head
    val now = page.playing?.takeIf { it.episodeId == head?.id }?.listening()
    val button = head?.let { PlaybackRules.playButton(it.positionMs, it.played, now, page.starting, it.durationMs) }
    val word = if (button == null || button == PlayButton.Play) stringResource(R.string.nag_pod_play_latest) else playLabel(res, button)
    val icon = when (button) {
        PlayButton.Pause, PlayButton.Starting -> NagIcons.Pause
        is PlayButton.Resume -> NagIcons.Resume
        else -> NagIcons.Play
    }
    val press = { if (head != null) actions.onTogglePlay(feed, head) }
    val waiting = button == PlayButton.Starting
    if (preview != null) {
        Row(Modifier.fillMaxWidth().widthIn(max = ActionsWidth), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val working = preview.subscribing == SubscribeUi.Working
            NagButton(
                stringResource(if (working) R.string.nag_pod_adding else R.string.nag_pod_subscribe),
                { actions.onSubscribe(preview.hit) },
                icon = NagIcons.Plus.takeUnless { working },
                primary = true,
                enabled = !working,
                modifier = Modifier.weight(1f).testTag("podcast-page-subscribe"),
            )
            NagIconButton(
                icon,
                word,
                press,
                enabled = head != null && !waiting,
                tint = NagTheme.colors.text,
                modifier = Modifier.border(1.dp, NagTheme.colors.borderStrong, CircleShape).testTag("podcast-page-play"),
            )
        }
    } else {
        Beside(
            first = { SubscribedButton(feed, actions) },
            main = { if (head != null) NagButton(word, press, icon = icon, primary = true, enabled = !waiting, modifier = Modifier.testTag("podcast-page-play")) },
        )
    }
    (preview?.subscribing as? SubscribeUi.Failed)?.let {
        Text(it.failure.describe(res), style = NagTheme.type.labelSmall, color = toneColors(StateTone.Warning).content, modifier = Modifier.testTag("podcast-page-warning"))
    }
}

/** [first] and, in the room it leaves, [main]; where [main]'s words would be cut there (large letters on a phone), it is on a line of its own above [first]. */
@Composable
private fun Beside(first: @Composable () -> Unit, main: @Composable () -> Unit) {
    Layout(contents = listOf(first, main), modifier = Modifier.fillMaxWidth().widthIn(max = ActionsWidth)) { (firsts, mains), constraints ->
        val gap = 10.dp.roundToPx()
        val one = firsts.first().measure(Constraints(maxWidth = constraints.maxWidth))
        val room = constraints.maxWidth - one.width - gap
        val under = mains.firstOrNull()?.let { it.maxIntrinsicWidth(Constraints.Infinity) > room } == true
        val two = mains.firstOrNull()?.measure(Constraints.fixedWidth(if (under) constraints.maxWidth else room.coerceAtLeast(0)))
        val height = if (two == null) one.height else if (under) one.height + gap + two.height else maxOf(one.height, two.height)
        layout(constraints.maxWidth, height) {
            if (under) {
                two?.placeRelative(0, 0)
                one.placeRelative(0, height - one.height)
            } else {
                one.placeRelative(0, (height - one.height) / 2)
                two?.placeRelative(one.width + gap, (height - two.height) / 2)
            }
        }
    }
}

/** "✓ Abone": that the show is subscribed to, and under a tap the way out of it. */
@Composable
private fun SubscribedButton(feed: PodcastFeed, actions: PodcastActions) {
    val res = LocalContext.current.resources
    val inputModes = LocalInputModeManager.current
    var open by remember { mutableStateOf(false) }
    var byKeys by remember { mutableStateOf(false) }
    var height by remember { mutableIntStateOf(0) }
    Box(Modifier.onSizeChanged { height = it.height }) {
        NagButton(
            stringResource(R.string.nag_pod_subscribed),
            {
                byKeys = inputModes.inputMode == ComposeInputMode.Keyboard
                open = true
            },
            icon = NagIcons.Check,
            modifier = Modifier.testTag("podcast-page-subscribed"),
        )
        MenuPopup(
            visible = open,
            onDismiss = { open = false },
            entries = if (open) {
                listOf(MenuEntry.Item(res.getString(R.string.nag_pod_unsubscribe), { actions.onUnsubscribe(feed.id) }, icon = NagIcons.Delete, destructive = true))
            } else {
                emptyList()
            },
            offset = IntOffset(0, height + 4),
            minWidth = 180.dp,
            focusFirst = byKeys,
        )
    }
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

/** The page's cover, in dp. */
private val PAGE_COVER = 96.dp

/** The widest the page's buttons get: across a tablet's whole window they would be bars. */
private val ActionsWidth = 480.dp

/** A description is cut after this many lines until it is asked for in full. */
private const val DESCRIPTION_LINES = 2
