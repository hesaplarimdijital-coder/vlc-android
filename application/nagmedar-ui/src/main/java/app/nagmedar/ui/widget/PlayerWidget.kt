package app.nagmedar.ui.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.Display
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import app.nagmedar.ui.NagmedarActivity
import app.nagmedar.ui.R
import app.nagmedar.ui.notify.NotificationIds
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.resources.ACTION_REMOTE_BACKWARD
import org.videolan.resources.ACTION_REMOTE_FORWARD
import org.videolan.resources.ACTION_REMOTE_PLAYPAUSE
import org.videolan.resources.START_ACTIVITY
import org.videolan.tools.AppScope
import org.videolan.tools.NAGMEDAR_ACTION_NOW_PLAYING
import org.videolan.tools.Notices
import org.videolan.tools.Settings
import org.videolan.vlc.PlaybackService
import org.videolan.vlc.database.MediaDatabase
import org.videolan.vlc.gui.helpers.AudioUtil
import org.videolan.vlc.media.CoverHook
import org.videolan.vlc.media.PlaybackObserver
import org.videolan.vlc.util.getPendingIntent

/**
 * Classic UI: Nağmedar's one home screen widget, in place of VLC's three (white, black and the
 * mini player, with their settings window): what plays with its cover, previous, play or pause
 * and next; a tap elsewhere opens what plays in Nağmedar (or the app). One row at 4×1, the cover
 * beside the text and the buttons from about 4×2; light or dark with the launcher's theme.
 */
class PlayerWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        PlayerWidgets.refresh(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        PlayerWidgets.refresh(context)
    }
}

/** What the widget shows: the media's title and its artist (or what it is), whether it plays, its cover; [connecting]: a station before its sound (1.6.0). */
internal data class WidgetState(
    val title: String?,
    val subtitle: String?,
    val playing: Boolean,
    val hasMedia: Boolean,
    val coverPath: String?,
    val connecting: Boolean = false,
)

/** The word under the title where there is no artist; none while a station connects: it is neither playing nor paused. */
internal fun WidgetState.word(): Int? = when {
    !hasMedia -> R.string.nag_widget_idle
    playing -> R.string.nag_widget_playing
    connecting -> null
    else -> R.string.nag_widget_paused
}

/**
 * Draws the widgets placed from the playback service's state: [PlayerWidgetObserver] asks while
 * the service lives, the widget itself when it is placed, resized or the launcher restarts. The
 * cover is read off the main thread, once a media.
 */
internal object PlayerWidgets {
    private var last: WidgetState? = null
    private var cover: Bitmap? = null
    private var coverOf: String? = null
    private var job: Job? = null

    /** The widgets drawn again a moment later (the service's changes come in bursts). Any thread. */
    fun refresh(context: Context, delayMs: Long = 0L) {
        val app = context.applicationContext
        AppScope.launch {
            job?.cancel()
            job = launch {
                if (delayMs > 0) delay(delayMs)
                draw(app, stateOf(PlaybackService.instance))
            }
        }
    }

    /** The service went: the widgets keep what played last, paused, for its play button to start again. */
    fun stopped(context: Context) {
        val app = context.applicationContext
        AppScope.launch {
            job?.cancel()
            draw(app, (last ?: WidgetState(null, null, false, false, null)).copy(playing = false, connecting = false))
        }
    }

    private suspend fun stateOf(service: PlaybackService?): WidgetState {
        val media = service?.currentMediaWrapper ?: return last?.copy(playing = false, connecting = false) ?: WidgetState(null, null, false, false, null)
        val subtitle = service.artist?.takeIf { it.isNotBlank() } ?: service.album?.takeIf { it.isNotBlank() }
        val title = service.title ?: media.title
        val playing = service.isPlaying
        val connecting = media.type == MediaWrapper.TYPE_STREAM && !playing && !service.isPaused
        // the kept cover is looked for on the disk: off the main thread (the service's start asks from it)
        val coverPath = if (media.type == MediaWrapper.TYPE_VIDEO) null else withContext(Dispatchers.IO) { CoverHook.artwork(media) }
        return WidgetState(title, subtitle, playing, true, coverPath, connecting)
    }

    private suspend fun draw(context: Context, state: WidgetState) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = runCatching { manager.getAppWidgetIds(ComponentName(context, PlayerWidget::class.java)) }.getOrNull()
        last = state
        if (ids == null || ids.isEmpty()) return
        val path = state.coverPath
        val side = WidgetCovers.sidePx(context.resources.displayMetrics.density)
        val key = path?.let { "$it@$side" }
        if (key != coverOf) {
            // kept only once read: a draw cancelled meanwhile reads it again
            cover = path?.let { withContext(Dispatchers.IO) { runCatching { readCover(it, side) }.getOrNull() } }
            coverOf = key
        }
        // Android 17: an update whose pictures weigh more than the screen allows is refused (the app's targeting 37) or
        // logged; the cover is one picture shared by both layouts, counted once
        val shown = cover?.takeIf { it.allocationByteCount <= WidgetCovers.screenBudget(context) }
        ids.forEach { id ->
            val sent = runCatching { manager.updateAppWidget(id, remoteViews(context, manager, id, state, shown)) }
            // refused all the same: the text and the buttons, with the placeholder, rather than a widget left behind
            if (sent.isFailure && shown != null) runCatching { manager.updateAppWidget(id, remoteViews(context, manager, id, state, null)) }
        }
    }

    /** The widget [id]'s views: both layouts by size (Android 12 and later), else the one its height asks for. */
    private fun remoteViews(context: Context, manager: AppWidgetManager, id: Int, state: WidgetState, cover: Bitmap?): RemoteViews {
        val bar = views(context, R.layout.nagmedar_widget_bar, state, cover)
        val tall = views(context, R.layout.nagmedar_widget_cover, state, cover)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RemoteViews(mapOf(SizeF(180f, 40f) to bar, SizeF(180f, TALL_DP.toFloat()) to tall))
        } else {
            // before Android 12 the size is the launcher's word: the cover from about two rows
            val height = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            if (height >= TALL_DP) tall else bar
        }
    }

    /** The cover at [path] (a file or a web address) as the widget draws it: its centred square at most [side] px. */
    private fun readCover(path: String, side: Int): Bitmap? {
        val source = AudioUtil.readCoverBitmap(Uri.decode(path), side) ?: return null
        return WidgetCovers.fitted(source, side)
    }

    private fun views(context: Context, @LayoutRes layout: Int, state: WidgetState, cover: Bitmap?): RemoteViews {
        val views = RemoteViews(context.packageName, layout)
        views.setTextViewText(R.id.nag_widget_title, state.title ?: context.getString(R.string.app_name))
        views.setTextViewText(R.id.nag_widget_subtitle, state.subtitle ?: state.word()?.let(context::getString).orEmpty())
        if (cover != null) views.setImageViewBitmap(R.id.nag_widget_cover, cover) else views.setImageViewResource(R.id.nag_widget_cover, R.drawable.nagmedar_widget_no_cover)
        views.setImageViewResource(R.id.nag_widget_play, if (state.playing) R.drawable.nagmedar_pip_pause else R.drawable.nagmedar_pip_play)
        views.setContentDescription(R.id.nag_widget_play, context.getString(if (state.playing) R.string.nag_pause else R.string.nag_play))
        // the service plays, pauses, or starts the last list again when nothing is loaded
        views.setOnClickPendingIntent(R.id.nag_widget_play, context.getPendingIntent(Intent(ACTION_REMOTE_PLAYPAUSE, null, context, PlaybackService::class.java)))
        views.setOnClickPendingIntent(R.id.nag_widget_previous, context.getPendingIntent(Intent(ACTION_REMOTE_BACKWARD, null, context, PlaybackService::class.java)))
        views.setOnClickPendingIntent(R.id.nag_widget_next, context.getPendingIntent(Intent(ACTION_REMOTE_FORWARD, null, context, PlaybackService::class.java)))
        val open = if (state.hasMedia) {
            Intent(NAGMEDAR_ACTION_NOW_PLAYING).setClassName(context, START_ACTIVITY)
        } else {
            Intent(context, NagmedarActivity::class.java)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        views.setOnClickPendingIntent(R.id.nag_widget_root, PendingIntent.getActivity(context, OPEN_REQUEST, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        return views
    }

    /** From this height (dp) the widget shows its cover beside the text. */
    private const val TALL_DP = 100
    private const val OPEN_REQUEST = NotificationIds.WIDGET_TAP
}

/** How a cover of a picture is cut for the widget: the centred square of [side] px at ([left], [top]), drawn [target] px wide. */
internal data class CoverFit(val left: Int, val top: Int, val side: Int, val target: Int)

/**
 * Android 17: the pictures a widget update carries. The system refuses an update (for an app
 * targeting 37; it logs it before) whose bitmaps, every layout's together, weigh more than 1.5
 * screens of 4-byte pixels; the cover is drawn at its place's size (the 4×2 layout's 96 dp, the
 * row's 40 dp scaled down from it), its centred square as the layouts' centerCrop shows it, at 2
 * bytes a pixel when it has no transparency.
 */
internal object WidgetCovers {
    /** The cover's largest place in the widget (the 4×2 layout's), in dp. */
    const val COVER_DP = 96

    /** What the system allows when the screen's size cannot be read (its own fallback). */
    const val FALLBACK_BYTES = 15_000_000L

    /** Bytes the bitmaps of one update may weigh on a screen of [width]×[height] pixels: 6 × its pixels. */
    fun budget(width: Int, height: Int): Long = if (width > 0 && height > 0) 6L * width * height else FALLBACK_BYTES

    /** The cover's side in pixels at [density]. */
    fun sidePx(density: Float): Int = (COVER_DP * density.coerceAtLeast(1f)).roundToInt()

    /** The centred square of a [width]×[height] picture, drawn at most [sidePx] wide; null for an empty one. */
    fun fit(width: Int, height: Int, sidePx: Int): CoverFit? {
        if (width <= 0 || height <= 0 || sidePx <= 0) return null
        val side = minOf(width, height)
        return CoverFit((width - side) / 2, (height - side) / 2, side, minOf(side, sidePx))
    }

    /** Bytes of a square cover [target] pixels wide: 2 a pixel when [opaque] (RGB_565), else 4. */
    fun bytes(target: Int, opaque: Boolean): Long = target.toLong() * target * if (opaque) 2 else 4

    /**
     * The budget of the device's own screen, the smaller of its display mode's pixels and the app's metrics (a phone
     * scaled down from its panel's resolution counts the scaled screen).
     */
    fun screenBudget(context: Context): Long {
        val mode = runCatching { context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)?.mode }.getOrNull()
        val metrics = context.resources.displayMetrics
        return minOf(mode?.let { budget(it.physicalWidth, it.physicalHeight) } ?: FALLBACK_BYTES, budget(metrics.widthPixels, metrics.heightPixels))
    }

    /** [source] cut to its [fit] and drawn on a new bitmap: RGB_565 without transparency. */
    fun fitted(source: Bitmap, sidePx: Int): Bitmap? {
        val fit = fit(source.width, source.height, sidePx) ?: return null
        // a hardware bitmap is not drawn on a software canvas
        val readable = if (source.config == Bitmap.Config.HARDWARE) source.copy(Bitmap.Config.ARGB_8888, false) ?: return null else source
        val opaque = !readable.hasAlpha()
        val out = Bitmap.createBitmap(fit.target, fit.target, if (opaque) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
        val from = Rect(fit.left, fit.top, fit.left + fit.side, fit.top + fit.side)
        Canvas(out).drawBitmap(readable, from, Rect(0, 0, fit.target, fit.target), Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }
}

/**
 * VLC's widgets went with this version: the launcher took the ones placed away. Once, if VLC's
 * mini player had been placed (VLC's widget table keeps a row for each one it configured), the
 * window says so with a button that asks the launcher to place Nağmedar's (where it can).
 */
object PlayerWidgetMigration {
    private const val KEY_TOLD = "nagmedar_widget_migration_told"

    suspend fun noticeIfNeeded(context: Context) {
        val app = context.applicationContext
        val settings = Settings.getInstance(app)
        if (settings.getBoolean(KEY_TOLD, false)) return
        val placed = withContext(Dispatchers.IO) { runCatching { MediaDatabase.getInstance(app).widgetDao().getAll().isNotEmpty() }.getOrDefault(false) }
        settings.edit().putBoolean(KEY_TOLD, true).apply()
        if (!placed) return
        val manager = AppWidgetManager.getInstance(app)
        val pin = if (manager?.isRequestPinAppWidgetSupported == true) {
            { runCatching { manager.requestPinAppWidget(ComponentName(app, PlayerWidget::class.java), null, null) }; Unit }
        } else {
            null
        }
        Notices.show(app, app.getString(R.string.nag_widget_replaced), long = true, actionLabel = pin?.let { app.getString(R.string.nag_widget_add) }, action = pin)
    }
}

/** Follows the playback service for the widgets while it lives (found by name, as the other observers). */
class PlayerWidgetObserver : PlaybackObserver {
    private var service: PlaybackService? = null

    private val callback = object : PlaybackService.Callback {
        override fun update() {
            service?.let { PlayerWidgets.refresh(it, REFRESH_MS) }
        }

        override fun onMediaEvent(event: IMedia.Event) {
            if (event.type == IMedia.Event.MetaChanged) update()
        }

        override fun onMediaPlayerEvent(event: MediaPlayer.Event) {
            when (event.type) {
                MediaPlayer.Event.Playing, MediaPlayer.Event.Paused, MediaPlayer.Event.Stopped, MediaPlayer.Event.MediaChanged -> update()
            }
        }
    }

    override fun attach(service: PlaybackService) {
        this.service = service
        service.addCallback(callback)
        PlayerWidgets.refresh(service)
    }

    override fun detach() {
        val service = service ?: return
        service.removeCallback(callback)
        this.service = null
        PlayerWidgets.stopped(service)
    }

    private companion object {
        const val REFRESH_MS = 250L
    }
}
