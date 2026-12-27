/*****************************************************************************
 * PlaybackService.kt
 * Copyright © 2011-2018 VLC authors and VideoLAN
 *
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston MA 02110-1301, USA.
 */

package org.videolan.vlc

import android.annotation.TargetApi
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.SearchManager
import android.app.UiModeManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Typeface
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.text.Spannable
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.MainThread
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.car.app.connection.CarConnection
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.core.os.bundleOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ServiceLifecycleDispatcher
import androidx.lifecycle.lifecycleScope
import androidx.media.MediaBrowserServiceCompat
import androidx.media.session.MediaButtonReceiver
import androidx.media.utils.MediaConstants
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ObsoleteCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.channels.actor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.videolan.libvlc.FactoryManager
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.RendererItem
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.interfaces.IMediaFactory
import org.videolan.libvlc.util.AndroidUtil
import org.videolan.medialibrary.interfaces.Medialibrary
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.resources.ACTION_PLAY_FROM_SEARCH
import org.videolan.resources.ACTION_REMOTE_BACKWARD
import org.videolan.resources.ACTION_REMOTE_FORWARD
import org.videolan.resources.ACTION_REMOTE_GENERIC
import org.videolan.resources.ACTION_REMOTE_LAST_PLAYLIST
import org.videolan.resources.ACTION_REMOTE_PLAY
import org.videolan.resources.ACTION_REMOTE_PLAYPAUSE
import org.videolan.resources.ACTION_REMOTE_SEEK_BACKWARD
import org.videolan.resources.ACTION_REMOTE_SEEK_FORWARD
import org.videolan.resources.ACTION_REMOTE_STOP
import org.videolan.resources.AndroidDevices
import org.videolan.resources.AppContextProvider
import org.videolan.resources.CUSTOM_ACTION
import org.videolan.resources.CUSTOM_ACTION_EPISODE_BACK
import org.videolan.resources.CUSTOM_ACTION_EPISODE_FORWARD
import org.videolan.resources.CUSTOM_ACTION_FAST_FORWARD
import org.videolan.resources.CUSTOM_ACTION_REPEAT
import org.videolan.resources.CUSTOM_ACTION_REWIND
import org.videolan.resources.CUSTOM_ACTION_SHUFFLE
import org.videolan.resources.CUSTOM_ACTION_SPEED
import org.videolan.resources.EXTRA_CUSTOM_ACTION_ID
import org.videolan.resources.EXTRA_PLAY_ONLY
import org.videolan.resources.EXTRA_SEARCH_BUNDLE
import org.videolan.resources.EXTRA_SEEK_DELAY
import org.videolan.resources.PLAYBACK_SLOT_RESERVATION_SKIP_TO_NEXT
import org.videolan.resources.PLAYBACK_SLOT_RESERVATION_SKIP_TO_PREV
import org.videolan.resources.PLAYLIST_TYPE_AUDIO
import org.videolan.resources.QUICK_SEARCH_BOX_APP_PKG
import org.videolan.resources.NotificationIds
import org.videolan.resources.VLCInstance
import org.videolan.resources.VLCOptions
import org.videolan.resources.WEARABLE_RESERVE_SLOT_SKIP_TO_NEXT
import org.videolan.resources.WEARABLE_RESERVE_SLOT_SKIP_TO_PREV
import org.videolan.resources.WEARABLE_SHOW_CUSTOM_ACTION
import org.videolan.resources.util.VLCCrashHandler
import org.videolan.resources.util.getFromMl
import org.videolan.resources.util.launchForeground
import org.videolan.resources.util.registerReceiverCompat
import org.videolan.resources.util.startForegroundCompat
import org.videolan.tools.Notices
import org.videolan.tools.NAGMEDAR_ACTION_NOW_PLAYING
import org.videolan.tools.AUDIO_RESUME_PLAYBACK
import org.videolan.tools.NAGMEDAR_MEDIA3_SESSION
import org.videolan.tools.NAGMEDAR_VOLUME
import org.videolan.tools.putSingle
import app.nagmedar.playback.SessionButton
import app.nagmedar.playback.NextPress
import app.nagmedar.playback.NextRule
import app.nagmedar.playback.PlayingKind
import app.nagmedar.playback.SkipChain
import app.nagmedar.playback.SkipRule
import app.nagmedar.playback.SessionButtons
import app.nagmedar.session.Media3SessionHost
import app.nagmedar.session.SessionAction
import org.videolan.vlc.media.PlaybackObserver
import org.videolan.vlc.media.PlaybackSessionSource
import org.videolan.tools.BitmapCache
import org.videolan.tools.DrawableCache
import org.videolan.tools.ENABLE_ANDROID_AUTO_SEEK_BUTTONS
import org.videolan.tools.ENABLE_ANDROID_AUTO_SPEED_BUTTONS
import org.videolan.tools.KEY_ANDROID_AUTO_QUEUE_FORMAT_VAL
import org.videolan.tools.KEY_ANDROID_AUTO_QUEUE_INFO_POS_VAL
import org.videolan.tools.KEY_ANDROID_AUTO_SUBTITLE_SCALE_VAL
import org.videolan.tools.KEY_ANDROID_AUTO_TITLE_SCALE_VAL
import org.videolan.tools.KEY_AUDIO_TASK_REMOVED
import org.videolan.tools.KEY_ENABLE_HEADSET_DETECTION
import org.videolan.tools.KEY_ENABLE_PLAY_ON_HEADSET_INSERTION
import org.videolan.tools.KEY_METERED_CONNECTION
import org.videolan.tools.KEY_PLAYBACK_SPEED_AUDIO_GLOBAL
import org.videolan.tools.LOCKSCREEN_COVER
import org.videolan.tools.POSITION_IN_AUDIO_LIST
import org.videolan.tools.POSITION_IN_SONG
import org.videolan.tools.SHOW_SEEK_IN_COMPACT_NOTIFICATION
import org.videolan.tools.Settings
import org.videolan.tools.formatRateString
import org.videolan.tools.getContextWithLocale
import org.videolan.tools.getResourceUri
import org.videolan.tools.markBidi
import org.videolan.tools.readableSize
import org.videolan.vlc.gui.dialogs.adapters.VlcTrack
import org.videolan.vlc.gui.preferences.openNagmedarSettings
import org.videolan.vlc.gui.helpers.AudioUtil
import org.videolan.vlc.gui.helpers.NotificationHelper
import org.videolan.vlc.gui.helpers.getBitmapFromDrawable
import org.videolan.vlc.media.CoverHook
import org.videolan.vlc.media.CarHook
import org.videolan.vlc.media.EpisodeLookup
import org.videolan.vlc.media.MediaSessionBrowser
import org.videolan.vlc.media.MediaUtils
import org.videolan.vlc.media.streamDisplay
import org.videolan.vlc.media.NO_LENGTH_PROGRESS_MAX
import org.videolan.vlc.media.PlayerController
import org.videolan.vlc.media.PlaylistManager
import org.videolan.vlc.media.RadioHook
import org.videolan.vlc.media.ResumeHook
import org.videolan.vlc.util.AccessControl
import org.videolan.vlc.util.LifecycleAwareScheduler
import org.videolan.vlc.util.NetworkConnectionManager
import org.videolan.vlc.util.Permissions
import org.videolan.vlc.util.PlaybackAction
import org.videolan.vlc.util.RendererLiveData
import org.videolan.vlc.util.SchedulerCallback
import org.videolan.vlc.util.StreamWifiLock
import org.videolan.vlc.util.TextUtils
import org.videolan.vlc.util.ThumbnailsProvider
import org.videolan.vlc.util.Util
import org.videolan.vlc.util.VLCAudioFocusHelper
import org.videolan.vlc.util.firstNotNullAsSpannable
import org.videolan.vlc.util.isSchemeHttpOrHttps
import org.videolan.vlc.util.isSchemeStreaming
import videolan.org.commontools.LiveEvent
import java.util.ArrayDeque
import java.util.Calendar

private const val TAG = "VLC/PlaybackService"

class PlaybackService : MediaBrowserServiceCompat(), LifecycleOwner, CoroutineScope, SchedulerCallback {
    override val coroutineContext = Dispatchers.IO + SupervisorJob()
    lateinit var scheduler: LifecycleAwareScheduler

    private var position: Long = -1L
    private val dispatcher = ServiceLifecycleDispatcher(this)

    /** S-808: what follows the service while it lives (Nağmedar's play statistics). */
    private val observers by lazy(LazyThreadSafetyMode.NONE) { PlaybackObserver.create() }

    internal var enabledActions = PlaybackAction.createBaseActions()
    lateinit var playlistManager: PlaylistManager
        private set
    val mediaplayer: MediaPlayer
        get() = playlistManager.player.mediaplayer
    private lateinit var keyguardManager: KeyguardManager
    internal lateinit var settings: SharedPreferences
    private val binder = LocalBinder()
    internal lateinit var medialibrary: Medialibrary
    private lateinit var artworkMap: MutableMap<String, Uri>
    // Nağmedar: the queue's artwork looked for off the main thread (updateMediaQueue)
    private var mediaQueueUpdate: Job? = null

    private val callbacks = mutableListOf<Callback>()
    private val subtitleMessage = ArrayDeque<Pair<String,Long>>(1)
    private lateinit var cbActor: SendChannel<CbAction>
    var detectHeadset = true
    var headsetInserted = false
    private lateinit var wakeLock: PowerManager.WakeLock
    // Nağmedar: the Wi-Fi kept awake while a stream plays, or waits to be opened again after a dropout
    private val wifiLock by lazy(LazyThreadSafetyMode.NONE) { StreamWifiLock(applicationContext) }
    private val audioFocusHelper by lazy { VLCAudioFocusHelper(this) }
    private lateinit var browserCallback: MediaBrowserCallback
    var sleepTimerJob: Job? = null
    var waitForMediaEnd = false
    var resetOnInteraction = false
    var sleepTimerInterval = 0L
    private var mediaEndReached = false
    var playQueueFinished = false

    // Playback management
    internal lateinit var mediaSession: MediaSessionCompat

    /** Legacy session callback; the Media3 session (S-502) sends its commands here too. */
    internal val sessionCallback by lazy(LazyThreadSafetyMode.NONE) { MediaSessionCallback(this) }

    /** Media3 session when Settings > Lab > Media session is on; the legacy session then stays inactive. */
    private var media3: Media3SessionHost? = null
    private var media3Active = false

    @Volatile
    private var notificationShowing = false
    private var prevUpdateInCarMode = true
    private var lastTime = 0L
    private var lastLength = 0L
    private var lastChapter = 0
    private var lastChaptersCount = 0

    var lastErrorTime = 0L
    var nbErrors = 0

    private val mediaFactory = FactoryManager.getFactory(IMediaFactory.factoryId) as IMediaFactory
    private lateinit var carConnection: CarConnection

    /**
     * Binds a [MediaBrowserCompat] to the service to allow receiving the
     * [MediaSessionCompat.Callback] callbacks even if the service is killed
     */
    lateinit var mediaBrowserCompat:MediaBrowserCompat



    private val receiver = object : BroadcastReceiver() {
        private var wasPlaying = false
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            val state = intent.getIntExtra("state", 0)

            // skip all headsets events if there is a call
            if ((context.getSystemService(AUDIO_SERVICE) as AudioManager).mode == AudioManager.MODE_IN_CALL) return

            /*
             * Launch the activity if needed
             */
            if (action.startsWith(ACTION_REMOTE_GENERIC) && !isPlaying && !playlistManager.hasCurrentMedia()) {
                packageManager.getLaunchIntentForPackage(packageName)?.let { context.startActivity(it) }
            }

            /*
             * Remote / headset control events
             */
            when (action) {
                CUSTOM_ACTION -> intent.getStringExtra(EXTRA_CUSTOM_ACTION_ID)?.let { actionId ->
                    mediaSession.controller.transportControls.sendCustomAction(actionId, null)
                    executeUpdate()
                    showNotification()
                }
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> if (detectHeadset) {
                    if (BuildConfig.DEBUG) Log.i(TAG, "Becoming noisy")
                    headsetInserted = false
                    wasPlaying = isPlaying
                    if (wasPlaying && playlistManager.hasCurrentMedia())
                        pause()
                }
                Intent.ACTION_HEADSET_PLUG -> if (detectHeadset && state != 0) {
                    if (BuildConfig.DEBUG) Log.i(TAG, "Headset Inserted.")
                    headsetInserted = true
                    if (wasPlaying && playlistManager.hasCurrentMedia() && settings.getBoolean(KEY_ENABLE_PLAY_ON_HEADSET_INSERTION, false))
                        play()
                }
            }/*
             * headset plug events
             */
        }
    }

    private val mediaPlayerListener = MediaPlayer.EventListener { event ->
        when (event.type) {
            MediaPlayer.Event.Playing -> {
                if (BuildConfig.DEBUG) Log.i(TAG, "MediaPlayer.Event.Playing")
                executeUpdate(true)
                lastTime = getTime()
                audioFocusHelper.changeAudioFocus(true)
                if (!wakeLock.isHeld) wakeLock.acquire()
                updateWifiLock()
                showNotification()
                nbErrors = 0
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    NetworkConnectionManager.isMetered.value?.let {
                        checkMetered(it)
                    }
                }
            }
            MediaPlayer.Event.Paused -> {
                if (BuildConfig.DEBUG) Log.i(TAG, "MediaPlayer.Event.Paused")
                executeUpdate(true)
                showNotification()
                if (wakeLock.isHeld) wakeLock.release()
                updateWifiLock()
            }
            MediaPlayer.Event.EncounteredError -> {
                executeUpdate()
                updateWifiLock()
            }
            MediaPlayer.Event.Stopped -> updateWifiLock()
            MediaPlayer.Event.LengthChanged -> {
                lastChaptersCount = getChapters(-1)?.size ?: 0
                if (lastLength == 0L) {
                    executeUpdate(true)
                }
            }
            MediaPlayer.Event.PositionChanged -> {
                if (length == 0L) position = (NO_LENGTH_PROGRESS_MAX.toLong() * event.positionChanged).toLong()
                if (getTime() < 1000L && getTime() < lastTime) publishState()
                lastTime = getTime()
                val curChapter = chapterIdx
                if (lastChapter != curChapter) {
                    executeUpdate()
                    showNotification()
                }
                lastChapter = curChapter
            }
            MediaPlayer.Event.MediaChanged -> if (BuildConfig.DEBUG) Log.d(TAG, "onEvent: MediaChanged")
            MediaPlayer.Event.EndReached -> {
                mediaEndReached = true
                playQueueFinished = !playlistManager.hasNext() || playlistManager.stopAfter == currentMediaPosition
                updateWifiLock()
            }
        }
        cbActor.trySend(CbMediaPlayerEvent(event))
    }

    val sessionPendingIntent: PendingIntent
        get() {
            // the Nağmedar window, on the page of what plays
            val notificationIntent = Intent(this, StartActivity::class.java).setAction(NAGMEDAR_ACTION_NOW_PLAYING)
            return PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

    @Volatile
    private var isForeground = false

    private var currentWidgetCover: String? = null

    val isPodcastMode: Boolean
        @MainThread
        get() = playlistManager.getMediaListSize() == 1 && isPodcastPlaying

    val isPodcastPlaying: Boolean
        @MainThread
        get() = playlistManager.getCurrentMedia()?.isPodcast == true

    /** 1.0: asks once per media whether it is one of Nağmedar's podcast episodes; set up in [onCreate]. */
    private lateinit var episodes: EpisodeLookup

    /**
     * 1.0: a podcast episode plays (one of Nağmedar's shows, or the medialibrary's): the session, Android Auto, the
     * notification and the lock screen offer its 15 s back and 30 s forward instead of the music's buttons.
     */
    val isEpisodePlaying: Boolean
        @MainThread
        get() = isPodcastPlaying || (::episodes.isInitialized && episodes.isEpisode(currentMediaLocation))

    /** Nağmedar 1.6.0: whether what plays is the station the Radio pages started ([RadioHook]), or an entry of its playlist. */
    val isRadioPlaying: Boolean
        @MainThread
        get() {
            val station = RadioHook.station ?: return false
            return playlistManager.getCurrentMedia()?.uri?.toString() == station || playlistManager.expandedFrom == station
        }

    /** Nağmedar 1.6.0: whether the queue holds other items beside what plays; the entries of the station's own playlist are none. */
    val queueHasOthers: Boolean
        @MainThread
        get() = playlistManager.hasPlaylist() && !(isRadioPlaying && playlistManager.holdsExpansionAlone())

    /** Nağmedar 1.6.0: whether what plays is on the air: a station, or a live stream in a queue. */
    val isOnAir: Boolean
        @MainThread
        get() {
            val media = playlistManager.getCurrentMedia() ?: return false
            if (::episodes.isInitialized && episodes.isEpisode(media.location)) return false
            return isRadioPlaying || PlayingKind.live(media.length.takeIf { it > 0L } ?: length, media.uri?.scheme)
        }

    /**
     * Nağmedar 1.6.0: what plays, by the rule the app's players have their buttons from ([PlayingKind]): what [skipToNext]
     * goes by. An episode is one of Nağmedar's shows' alone here: [isEpisodePlaying] takes any long recording for one.
     */
    val playingKind: PlayingKind
        @MainThread
        get() {
            val media = playlistManager.getCurrentMedia() ?: return PlayingKind.Track
            return PlayingKind.of(
                episode = ::episodes.isInitialized && episodes.isEpisode(media.location),
                live = PlayingKind.live(media.length.takeIf { it > 0L } ?: length, media.uri?.scheme),
                radio = isRadioPlaying,
                others = queueHasOthers,
            )
        }

    val speed: Float
        @MainThread
        get() = playlistManager.player.speed.value ?: 1.0F

    val isPlaying: Boolean
        @MainThread
        get() = playlistManager.engine.isPlaying()

    val isSeekable: Boolean
        @MainThread
        get() = playlistManager.engine.seekable

    val isPausable: Boolean
        @MainThread
        get() = playlistManager.engine.pausable

    val isPaused: Boolean
        @MainThread
        get() = playlistManager.engine.isPaused()

    val isShuffling: Boolean
        @MainThread
        get() = playlistManager.shuffling

    var shuffleType: Int
        @MainThread
        get() = if (playlistManager.shuffling) PlaybackStateCompat.SHUFFLE_MODE_ALL else PlaybackStateCompat.SHUFFLE_MODE_NONE
        @MainThread
        set(shuffleType) {
            when {
                shuffleType == PlaybackStateCompat.SHUFFLE_MODE_ALL && !isShuffling -> shuffle()
                shuffleType == PlaybackStateCompat.SHUFFLE_MODE_NONE && isShuffling -> shuffle()
                shuffleType == PlaybackStateCompat.SHUFFLE_MODE_GROUP && !isShuffling -> shuffle()
                shuffleType == PlaybackStateCompat.SHUFFLE_MODE_GROUP && isShuffling -> publishState()
            }
        }

    var repeatType: Int
        @MainThread
        get() = PlaylistManager.repeating.value
        @MainThread
        set(repeatType) {
            playlistManager.setRepeatType(if (repeatType == PlaybackStateCompat.REPEAT_MODE_GROUP) PlaybackStateCompat.REPEAT_MODE_ALL else repeatType)
            publishState()
        }

    val album: String?
        @MainThread
        get() {
            val media = playlistManager.getCurrentMedia()
            return if (media != null) MediaUtils.getMediaAlbum(this@PlaybackService, media) else null
        }

    val albumPrev: String?
        @MainThread
        get() {
            val prev = playlistManager.getPrevMedia()
            return if (prev != null) MediaUtils.getMediaAlbum(this@PlaybackService, prev) else null
        }

    val albumNext: String?
        @MainThread
        get() {
            val next = playlistManager.getNextMedia()
            return if (next != null) MediaUtils.getMediaAlbum(this@PlaybackService, next) else null
        }

    val artist: String?
        @MainThread
        get() {
            val media = playlistManager.getCurrentMedia()
            return if (media != null) MediaUtils.getMediaArtist(this@PlaybackService, media) else null
        }

    val artistPrev: String?
        @MainThread
        get() {
            val prev = playlistManager.getPrevMedia()
            return if (prev != null) MediaUtils.getMediaArtist(this@PlaybackService, prev) else null
        }

    val artistNext: String?
        @MainThread
        get() {
            val next = playlistManager.getNextMedia()
            return if (next != null) MediaUtils.getMediaArtist(this@PlaybackService, next) else null
        }

    val title: String?
        @MainThread
        get() {
            val media = playlistManager.getCurrentMedia()
            return if (media != null) if (media.nowPlaying != null) media.nowPlaying else media.title else null
        }

    val titlePrev: String?
        @MainThread
        get() {
            val prev = playlistManager.getPrevMedia()
            return prev?.title
        }

    val titleNext: String?
        @MainThread
        get() {
            val next = playlistManager.getNextMedia()
            return next?.title
        }

    val coverArt: String?
        @MainThread
        get() {
            val media = playlistManager.getCurrentMedia()
            return media?.artworkMrl
        }

    val prevCoverArt: String?
        @MainThread
        get() {
            val prev = playlistManager.getPrevMedia()
            return prev?.artworkMrl
        }

    val nextCoverArt: String?
        @MainThread
        get() {
            val next = playlistManager.getNextMedia()
            return next?.artworkMrl
        }

    fun getCurrentChapter(): String? {
        return getChapters(-1)?.let { chapters ->
            val curChapter = chapterIdx
            if (curChapter >= 0 && chapters.isNotEmpty()) {
                TextUtils.formatChapterTitle(this, curChapter + 1, chapters[curChapter].name)
            } else null
        }
    }

    suspend fun trackInfo(): String? {
        val mediaWrapper = playlistManager.getCurrentMedia() ?: return null
        val media = withContext(Dispatchers.IO) {
            val libVlc = VLCInstance.getInstance(this@PlaybackService)
            mediaFactory.getFromUri(libVlc, mediaWrapper.uri).apply { parse() }
        }
        val tracks = media.getAudioTracks()
        media.release()
        return if (tracks.size == 1) tracks.first().formatTrackInfoString(this) else null
    }

    suspend fun prevTrackInfo(): String? {
        val mediaWrapper = playlistManager.getPrevMedia() ?: return null
        val media = withContext(Dispatchers.IO) {
            val libVlc = VLCInstance.getInstance(this@PlaybackService)
            mediaFactory.getFromUri(libVlc, mediaWrapper.uri).apply { parse() }
        }
        val tracks = media.getAudioTracks()
        media.release()
        return if (tracks.size == 1) tracks.first().formatTrackInfoString(this) else null
    }

    suspend fun nextTrackInfo(): String? {
        val mediaWrapper = playlistManager.getNextMedia() ?: return null
        val media = withContext(Dispatchers.IO) {
            val libVlc = VLCInstance.getInstance(this@PlaybackService)
            mediaFactory.getFromUri(libVlc, mediaWrapper.uri).apply { parse() }
        }
        val tracks = media.getAudioTracks()
        media.release()
        return if (tracks.size == 1) tracks.first().formatTrackInfoString(this) else null
    }

    fun IMedia.AudioTrack.formatTrackInfoString(context: Context): String {
        val trackInfo = mutableListOf<String>()
        if (bitrate > 0)
            trackInfo.add(context.getString(R.string.track_bitrate_info, bitrate.toLong().readableSize()))
        trackInfo.add(context.getString(R.string.track_codec_info, codec))
        trackInfo.add(context.getString(R.string.track_samplerate_info, rate))
        return TextUtils.separatedString(trackInfo.toTypedArray()).replace("\n", "")
    }



    val length: Long
        @MainThread
        get() = playlistManager.engine.getLength()

    val mediaListSize: Int
        get() = playlistManager.getMediaListSize()

    val media: List<MediaWrapper>
        @MainThread
        get() = playlistManager.getMediaList()

    val previousTotalTime
        @MainThread
        get() = playlistManager.previousTotalTime()

    val mediaLocations: List<String>
        @MainThread
        get() {
            return mutableListOf<String>().apply { for (mw in playlistManager.getMediaList()) add(mw.location) }
        }

    val currentMediaLocation: String?
        @MainThread
        get() = playlistManager.getCurrentMedia()?.location

    val currentMediaPosition: Int
        @MainThread
        get() = playlistManager.currentIndex

    val currentMediaWrapper: MediaWrapper?
        @MainThread
        get() = this@PlaybackService.playlistManager.getCurrentMedia()

    val rate: Float
        @MainThread
        get() = playlistManager.engine.getRate()

    val titles: Array<out MediaPlayer.Title>?
        @MainThread
        get() = playlistManager.player.getTitles()

    var chapterIdx: Int
        @MainThread
        get() = playlistManager.player.getChapterIdx()
        @MainThread
        set(chapter) {
            playlistManager.player.setChapterIdx(chapter)
            getChapters(-1)?.let {
                publishState(it[chapter].timeOffset)
            }
        }

    var titleIdx: Int
        @MainThread
        get() = playlistManager.player.getTitleIdx()
        @MainThread
        set(title) = playlistManager.player.setTitleIdx(title)

    val volume: Int
        @MainThread
        get() = playlistManager.engine.getVolume()

    val audioTracks: Array<out VlcTrack>?
        @MainThread
        get() = playlistManager.player.getAudioTracks()

    val audioTrack: String
        @MainThread
        get() = playlistManager.player.getAudioTrack()

    val audioDelay: Long
        @MainThread
        get() = playlistManager.player.getAudioDelay()

    interface Callback {
        fun update()
        fun onMediaEvent(event: IMedia.Event)
        fun onMediaPlayerEvent(event: MediaPlayer.Event)
    }

    private inner class LocalBinder : Binder() {
        internal val service: PlaybackService
            get() = this@PlaybackService
    }

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(newBase?.getContextWithLocale(AppContextProvider.locale))
    }

    override fun getApplicationContext(): Context {
        return super.getApplicationContext().getContextWithLocale(AppContextProvider.locale)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate() {
        scheduler = LifecycleAwareScheduler(this)
        dispatcher.onServicePreSuperOnCreate()
        setupScope()
        forceForeground()
        super.onCreate()
        NotificationHelper.createNotificationChannels(applicationContext)
        settings = Settings.getInstance(this)
        playlistManager = PlaylistManager(this)
        Util.checkCpuCompatibility(this)

        medialibrary = Medialibrary.getInstance()
        artworkMap = HashMap<String, Uri>()

        episodes = EpisodeLookup(lifecycleScope) {
            publishState()
            if (notificationShowing) showNotification()
        }
        browserCallback = MediaBrowserCallback(this)
        browserCallback.registerCallback {
            // 1.0: Android Auto's lists read the music again
            if (it.updateType == UpdateType.SHUFFLE) return@registerCallback
            CarHook.catalog?.libraryChanged(history = it.updateType == UpdateType.HISTORY)?.forEach(::notifyChildrenChanged)
        }

        detectHeadset = settings.getBoolean(KEY_ENABLE_HEADSET_DETECTION, true)

        // Make sure the audio player will acquire a wake-lock while playing. If we don't do
        // that, the CPU might go to sleep while the song is playing, causing playback to stop.
        val pm = applicationContext.getSystemService<PowerManager>()!!
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG)

        if (!this::mediaSession.isInitialized) initMediaSession()

        val filter = IntentFilter().apply {
            priority = Integer.MAX_VALUE
            addAction(Intent.ACTION_HEADSET_PLUG)
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            addAction(CUSTOM_ACTION)
        }
        registerReceiverCompat(receiver, filter, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            carConnection = CarConnection(this)
            carConnection.type.observeForever {
                if (it != null) executeUpdate(true)
            }
        }

        keyguardManager = getSystemService()!!
        renderer.observe(this, Observer { setRenderer(it) })
        restartPlayer.observe(this, Observer { restartPlaylistManager() })
        headSetDetection.observe(this, Observer { detectHeadset(it) })
        equalizer.observe(this, Observer { setEqualizer(it) })
        serviceFlow.value = this
        // S-808: Nağmedar's play statistics follow the service, whoever started it
        observers.forEach { it.attach(this) }
        mediaBrowserCompat = MediaBrowserInstance.getInstance(this)
        PlaylistManager.playingState.value = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            NetworkConnectionManager.isMetered.observe(this) {
                checkMetered(it)
            }
        }
    }

    private fun checkMetered(metered: Boolean) {
        if (!metered) return
        val meteredAction = (settings.getString(KEY_METERED_CONNECTION, "0") ?: "0").toInt()
        if (meteredAction != 0 && isSchemeStreaming(currentMediaLocation)) {
            if (meteredAction == 1) {
                stop()
                // Nağmedar: said in the window in front (a toast when none is up), not in VLC's snackbar
                Notices.show(this, getString(R.string.metered_connection_stopped), long = true, actionLabel = getString(R.string.preferences)) {
                    openNagmedarSettings(KEY_METERED_CONNECTION)
                }
            } else {
                Notices.show(this, getString(R.string.metered_connection_warning), long = true, actionLabel = getString(R.string.preferences)) {
                    openNagmedarSettings(KEY_METERED_CONNECTION)
                }
            }
        }
    }

    @OptIn(ObsoleteCoroutinesApi::class)
    private fun setupScope() {
        cbActor = lifecycleScope.actor(capacity = Channel.UNLIMITED) {
            for (update in channel) when (update) {
                CbUpdate -> for (callback in callbacks) callback.update()
                is CbMediaEvent -> for (callback in callbacks) callback.onMediaEvent(update.event)
                is CbMediaPlayerEvent -> for (callback in callbacks) callback.onMediaPlayerEvent(update.event)
                is CbRemove -> callbacks.remove(update.cb)
                is CbAdd -> callbacks.add(update.cb)
                ShowNotification -> showNotificationInternal()
                is HideNotification -> hideNotificationInternal(update.remove)
                UpdateMeta -> updateMetadataInternal()
                UpdateState -> executeUpdate(true)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        forceForeground(intent?.extras?.getBoolean("foreground", false) == true)
        dispatcher.onServicePreSuperOnStart()
        setupScope()
        when (intent?.action) {
            Intent.ACTION_MEDIA_BUTTON -> {
                if (AndroidDevices.hasTsp || AndroidDevices.hasPlayServices) MediaButtonReceiver.handleIntent(mediaSession, intent)
            }
            ACTION_REMOTE_PLAYPAUSE,
            ACTION_REMOTE_PLAY,
            ACTION_REMOTE_LAST_PLAYLIST -> {
                if (playlistManager.hasCurrentMedia()) {
                    if (intent.getBooleanExtra(EXTRA_PLAY_ONLY, false)) {
                        if (!isPlaying)
                            play()
                    } else if (isPlaying) pause()
                    else play()
                } else loadLastAudioPlaylist()
            }
            ACTION_REMOTE_BACKWARD -> previous(false)
            ACTION_REMOTE_FORWARD -> widgetNext()
            ACTION_REMOTE_STOP -> stop()
            ACTION_REMOTE_SEEK_FORWARD -> skip(intent.getLongExtra(EXTRA_SEEK_DELAY, 0L) * 1000L)
            ACTION_REMOTE_SEEK_BACKWARD -> skip(-intent.getLongExtra(EXTRA_SEEK_DELAY, 0L) * 1000L)
            ACTION_PLAY_FROM_SEARCH -> {
                if (!this::mediaSession.isInitialized) initMediaSession()
                intent.getBundleExtra(EXTRA_SEARCH_BUNDLE)?.let {
                    mediaSession.controller.transportControls
                            .playFromSearch(it.getString(SearchManager.QUERY), it)
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent) {
        if (settings.getBoolean(KEY_AUDIO_TASK_REMOVED, false)) stop()
    }

    override fun onDestroy() {
        serviceFlow.value = null
        observers.forEach { it.detach() }
        dispatcher.onServicePreSuperOnDestroy()
        PlaylistManager.playingState.value = false
        PlaylistManager.enginePlaying.value = false
        super.onDestroy()
        browserCallback.removeCallbacks()
        if (!settings.getBoolean(AUDIO_RESUME_PLAYBACK, true)) (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(NotificationIds.PLAYBACK.id)
        media3?.release()
        media3 = null
        if (this::mediaSession.isInitialized) mediaSession.release()
        //Call it once mediaSession is null, to not publish playback state
        stop(systemExit = true)

        unregisterReceiver(receiver)
        playlistManager.onServiceDestroyed()
    }

    override fun onBind(intent: Intent): IBinder? {
        dispatcher.onServicePreSuperOnBind()
        return if (SERVICE_INTERFACE == intent.action) super.onBind(intent) else binder
    }

    @TargetApi(Build.VERSION_CODES.O)
    private fun forceForeground(launchedInForeground: Boolean = false) {
        if (!AndroidUtil.isOOrLater || isForeground) return
        val stopped = PlayerController.playbackState == PlaybackStateCompat.STATE_STOPPED || PlayerController.playbackState == PlaybackStateCompat.STATE_NONE
        if (stopped && !launchedInForeground) {
            if (BuildConfig.DEBUG) Log.i("PlaybackService", "Service not in foreground and player is stopped. Skipping the notification")
            return
        }
        if (startForegroundCompat(NotificationIds.PLAYBACK, foregroundNotification(stopped), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)) {
            isForeground = true
        }
        if (stopped) lifecycleScope.launch { hideNotification(true) }
    }

    /** The notification the service is put in the foreground with: what plays, or "Loading" before anything is shown. */
    private fun foregroundNotification(stopped: Boolean): Notification {
        if (this::notification.isInitialized && !stopped) return notification
        val ctx = applicationContext
        val pi = if (::playlistManager.isInitialized) sessionPendingIntent else null
        return NotificationHelper.createPlaybackNotification(ctx,
                ctx.resources.getString(R.string.loading), "", "", null, false, true,
                true, ::playlistManager.isInitialized && isEpisodePlaying, false, enabledActions, null, pi)
    }

    /**
     * Android 17: sound, the audio focus and the volume are the app's only while one of its windows is shown or a
     * foreground service of it runs; for an app that targets 17, one started while the user was using it (a tap in the
     * app, on its notification or widget, a media button, Android Auto). The service goes in the foreground before the
     * engine plays or asks for the focus, not ~100 ms after the first Playing event (showNotification): a play from a
     * headset, the lock screen or the car while paused in the background is neither silenced at its start nor refused
     * the focus. Started first, as [launchForeground] does: Android Auto's browser may only be bound to it. Main thread.
     */
    @MainThread
    fun keepForeground() {
        if (isForeground) return
        try {
            ContextCompat.startForegroundService(this, Intent(this, PlaybackService::class.java).putExtra("foreground", true))
        } catch (e: Exception) {
            // not allowed from the background now: the Playing event's notification tries again, as before
            Log.w(TAG, "the service could not be started in the foreground before playing", e)
            return
        }
        if (startForegroundCompat(NotificationIds.PLAYBACK, foregroundNotification(stopped = !hasMedia()), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)) {
            isForeground = true
        }
    }

    private fun sendStartSessionIdIntent() {
        val sessionId = VLCOptions.audiotrackSessionId
        if (sessionId == 0) return

        val intent = Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
        intent.putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
        intent.putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
        intent.putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        sendBroadcast(intent)
    }

    private fun sendStopSessionIdIntent() {
        val sessionId = VLCOptions.audiotrackSessionId
        if (sessionId == 0) return

        val intent = Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
        intent.putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
        intent.putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
        sendBroadcast(intent)
    }

    fun setTime(time: Long, fast: Boolean = false) {
        skips.clear()
        playlistManager.engine.setTime(time, fast)
        publishState(time)
    }

    fun getTime() = playlistManager.engine.getCurrentTime()

    /** Nağmedar: where the current item is, to the millisecond on both engines (libVLC's [getTime] moves by seconds). */
    @MainThread
    fun preciseTime() = playlistManager.currentTime()

    fun onMediaPlayerEvent(event: MediaPlayer.Event) = mediaPlayerListener.onEvent(event)

    /**
     * S-1009: an album cover is new (found, chosen, taken away): the notification, the lock screen,
     * the media session and the widgets show it.
     */
    @MainThread
    fun onCoverChanged() {
        BitmapCache.clear()
        ArtworkProvider.clear()
        if (hasMedia()) updateMediaQueue()
        executeUpdate()
        if (notificationShowing) showNotification()
    }

    fun onPlaybackStopped(systemExit: Boolean) {
        if (!systemExit) hideNotification(isForeground)
        if (wakeLock.isHeld) wakeLock.release()
        wifiLock.hold(false)
        audioFocusHelper.changeAudioFocus(false)
        // We must publish state before resetting mCurrentIndex
        publishState()
        executeUpdate()
    }

    /**
     * Nağmedar: the Wi-Fi lock held while a network stream plays or waits to be opened again, never for local media; it
     * works only with the screen on ([StreamWifiLock]), the reconnect logic is what covers the screen off.
     */
    internal fun updateWifiLock() {
        wifiLock.hold((isPlaying || ResumeHook.dropout?.recovering == true) && isSchemeStreaming(currentMediaLocation))
    }

    fun onMediaEvent(event: IMedia.Event) = cbActor.trySend(CbMediaEvent(event))

    fun executeUpdate(pubState: Boolean = false) {
        cbActor.trySend(CbUpdate)
        updateMetadata()
        broadcastMetadata()
        if (pubState)
            publishState()
    }

    fun showNotification(): Boolean {
        notificationShowing = true
        return cbActor.trySend(ShowNotification).isSuccess
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    private fun showNotificationInternal() {
        if (!AndroidDevices.isAndroidTv && Settings.showTvUi) return
        val mw = playlistManager.getCurrentMedia()
        if (mw != null) {
            val coverOnLockscreen = settings.getBoolean(LOCKSCREEN_COVER, true)
            val seekInCompactView = settings.getBoolean(SHOW_SEEK_IN_COMPACT_NOTIFICATION, false)
            val playing = isPlaying
            // Nağmedar: a stream waiting to be opened again after a dropout keeps the service in the foreground
            val recovering = ResumeHook.dropout?.recovering == true
            val sessionToken = media3?.compatToken ?: mediaSession.sessionToken
            val ctx = this@PlaybackService
            val metaData = mediaSession.controller.metadata
            // Nağmedar (S-1302): where it plays while casting
            val castingTo = renderer.value?.displayName?.let { getString(R.string.nagmedar_casting_to, it) }
            // 1.0: an episode's buttons are its 15 s back and 30 s forward
            val episode = isEpisodePlaying
            lifecycleScope.launch(Dispatchers.Default) {
                delay(100)
                if (!notificationShowing) return@launch
                try {
                    val title = if (metaData == null) mw.title else metaData.getString(MediaMetadataCompat.METADATA_KEY_TITLE)
                    val artist = if (metaData == null) mw.artistName else metaData.getString(MediaMetadataCompat.METADATA_KEY_ALBUM_ARTIST)
                    val album = if (metaData == null) mw.albumName else metaData.getString(MediaMetadataCompat.METADATA_KEY_ALBUM)
                    var cover = if (coverOnLockscreen && metaData != null)
                        metaData.getBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART) else null
                    if (coverOnLockscreen && cover == null)
                        cover = AudioUtil.readCoverBitmap(Uri.decode(CoverHook.artwork(mw)), 256)
                    if (cover == null || cover.isRecycled)
                        cover = ctx.getBitmapFromDrawable(ArtworkProvider.noCover(mw.type))

                    notification = NotificationHelper.createPlaybackNotification(ctx,
                            title, artist, album, cover, playing, isPausable,
                            isSeekable, episode, seekInCompactView, enabledActions,
                            sessionToken, sessionPendingIntent,
                            castingTo = castingTo)
                    if (!VlcMigrationHelper.isLolliPopOrLater || playing || recovering || audioFocusHelper.lossTransient) {
                        if (!isForeground) {
                            ctx.launchForeground(Intent(ctx, PlaybackService::class.java)) {
                                if (startForegroundCompat(NotificationIds.PLAYBACK, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)) {
                                    isForeground = true
                                }
                            }
                        } else
                            NotificationManagerCompat.from(ctx).notify(NotificationIds.PLAYBACK.id, notification)
                    } else {
                        if (isForeground) {
                            ServiceCompat.stopForeground(ctx, ServiceCompat.STOP_FOREGROUND_DETACH)
                            isForeground = false
                        }
                        NotificationManagerCompat.from(ctx).notify(NotificationIds.PLAYBACK.id, notification)
                    }
                } catch (e: IllegalArgumentException) {
                    // On somme crappy firmwares, shit can happen
                    Log.e(TAG, "Failed to display notification", e)
                } catch (e: IllegalStateException) {
                    Log.e(TAG, "Failed to display notification", e)
                } catch (e: RuntimeException) {
                    Log.e(TAG, "Failed to display notification", e)
                } catch (e: ArrayIndexOutOfBoundsException) {
                    // Happens on Android 7.0 (Xperia L1 (G3312))
                    Log.e(TAG, "Failed to display notification", e)
                }
            }
        }
    }

    private lateinit var notification: Notification

    private fun hideNotification(remove: Boolean): Boolean {
        notificationShowing = false
        return if (::cbActor.isInitialized) cbActor.trySend(HideNotification(remove)).isSuccess else false
    }

    private fun hideNotificationInternal(remove: Boolean) {
        if (isForeground) {
            ServiceCompat.stopForeground(this@PlaybackService, if (remove) ServiceCompat.STOP_FOREGROUND_REMOVE else ServiceCompat.STOP_FOREGROUND_DETACH)
            isForeground = false
        }
        NotificationManagerCompat.from(this@PlaybackService).cancel(NotificationIds.PLAYBACK.id)
    }

    fun onNewPlayback() {
        // Nağmedar 1.6.0: started (over), the last skip's target is not its place, though its address may be the same
        skips.clear()
        mediaSession.setSessionActivity(sessionPendingIntent)
    }

    fun onPlaylistLoaded() {
        notifyTrackChanged()
        updateMediaQueue()
    }

    @MainThread
    fun pause() = playlistManager.pause()

    @MainThread
    fun play() = playlistManager.play()

    @MainThread
    @JvmOverloads
    fun stop(systemExit: Boolean = false) {
        playlistManager.stop(systemExit)
    }

    private fun initMediaSession() {
        val mbrIntent = MediaButtonReceiver.buildMediaButtonPendingIntent(this, PlaybackStateCompat.ACTION_PLAY_PAUSE)
        val mbrName = ComponentName(this, MediaButtonReceiver::class.java)
        val playbackState = PlaybackStateCompat.Builder()
                .setActions(enabledActions.getCapabilities())
                .setState(PlaybackStateCompat.STATE_NONE, 0, 0f)
                .build()
        mediaSession = MediaSessionCompat(this, "VLC", mbrName, mbrIntent).apply {
            setFlags(MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS)
            setCallback(sessionCallback)
            setPlaybackState(playbackState)
        }
        if (settings.getBoolean(NAGMEDAR_MEDIA3_SESSION, false)) {
            val host = Media3SessionHost(this, PlaybackSessionSource(this), sessionPendingIntent)
            media3 = host
            sessionToken = host.compatToken
            return
        }
        try {
            mediaSession.isActive = true
        } catch (e: NullPointerException) {
            // Some versions of KitKat do not support AudioManager.registerMediaButtonIntent
            // with a PendingIntent. They will throw a NullPointerException, in which case
            // they should be able to activate a MediaSessionCompat with only transport
            // controls.
            mediaSession.isActive = false
            mediaSession.setFlags(MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS)
            mediaSession.isActive = true
        }

        sessionToken = mediaSession.sessionToken
    }

    private fun updateMetadata() {
        cbActor.trySend(UpdateMeta)
    }

    private suspend fun updateMetadataInternal() {
        val media = playlistManager.getCurrentMedia() ?: return
        if (!this::mediaSession.isInitialized) initMediaSession()
        val ctx = this@PlaybackService
        val length = length
        lastLength = length
        val chapterTitle = if (lastChaptersCount > 0) getCurrentChapter() else null
        val displayMsg = getSubtitleMessage()
        displayMsg?.let { scheduler.scheduleAction(UPDATE_META, 5_000L) }
        val bob = withContext(Dispatchers.Default) {
            val carMode = isCarMode()
            // S-1106: a radio stream's "Artist - Title" is split, with the station under it as the album
            val stream = media.streamDisplay()
            val title = stream?.title ?: media.nowPlaying ?: media.title
            val coverOnLockscreen = settings.getBoolean(LOCKSCREEN_COVER, true)
            val bob = MediaMetadataCompat.Builder().apply {
                putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, MediaSessionBrowser.generateMediaId(media))
                putString(MediaMetadataCompat.METADATA_KEY_GENRE, MediaUtils.getMediaGenre(ctx, media))
                putLong(MediaMetadataCompat.METADATA_KEY_TRACK_NUMBER, media.trackNumber.toLong())
                putString(MediaMetadataCompat.METADATA_KEY_ARTIST, stream?.artist ?: MediaUtils.getMediaArtist(ctx, media))
                putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ARTIST, stream?.artist ?: MediaUtils.getMediaReferenceArtist(ctx, media))
                putString(MediaMetadataCompat.METADATA_KEY_ALBUM, stream?.album ?: MediaUtils.getMediaAlbum(ctx, media))
                putLong(MediaMetadataCompat.METADATA_KEY_DURATION, if (length != 0L) length else -1L)
            }
            if (carMode) {
                val speedStr = buildString {
                    append(speed.formatRateString())
                    if (settings.getBoolean(KEY_PLAYBACK_SPEED_AUDIO_GLOBAL, false))
                        append(" (${getString(R.string.playback_speed_all_tracks)})")
                    else
                        append(" (${getString(R.string.playback_speed_this_track)})")
                }
                var carTitle = title
                var carSubtitle = MediaUtils.getDisplaySubtitle(ctx, media)
                val shortQueue = settings.getInt(KEY_ANDROID_AUTO_QUEUE_FORMAT_VAL, 1) == 0
                val queueInfo = MediaUtils.getQueuePosition(currentMediaPosition, mediaListSize, shortQueue)

                /* Add the queue position information to the underlying string */
                when (settings.getInt(KEY_ANDROID_AUTO_QUEUE_INFO_POS_VAL, 3)) {
                    1 -> carTitle = TextUtils.separatedString(queueInfo, carTitle.markBidi())
                    2 -> carTitle = TextUtils.separatedString(carTitle.markBidi(), queueInfo)
                    3 -> carSubtitle = TextUtils.separatedString(queueInfo, carSubtitle)
                }
                if (speed != 1F) carSubtitle = TextUtils.separatedString(speedStr, carSubtitle)
                /**
                 * This section allows for variability in the title and subtitle contents.
                 */
                // Set Display Title
                val displayTitle = arrayOf(chapterTitle, carTitle).firstNotNullAsSpannable()?.also {
                    val titleScaleFactor = settings.getInt(KEY_ANDROID_AUTO_TITLE_SCALE_VAL, 100) / 100f
                    it.setSpan(RelativeSizeSpan(titleScaleFactor), 0, it.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                // Set Display Subtitle Font Size
                val displaySubtitle = arrayOf(displayMsg, carSubtitle).firstNotNullAsSpannable()?.also {
                    val subTitleScaleFactor = settings.getInt(KEY_ANDROID_AUTO_SUBTITLE_SCALE_VAL, 100) / 100f
                    it.setSpan(RelativeSizeSpan(subTitleScaleFactor), 0, it.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    // Add italics for subtitle messages
                    if (displayMsg != null) { it.setSpan(StyleSpan(Typeface.ITALIC), 0, it.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE) }
                }
                // Add the data to the Bundle
                bob.putText(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, displayTitle)
                bob.putText(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, displaySubtitle)
                bob.putText(MediaMetadataCompat.METADATA_KEY_DISPLAY_DESCRIPTION, MediaUtils.getMediaAlbum(ctx, media))
            }
            if (Permissions.canReadStorage(ctx) && coverOnLockscreen) {
                // S-1009: Nağmedar's album cover first, else the medialibrary's art
                val ownCover = CoverHook.file(media)
                val albumArtUri = when {
                    ownCover == null && isSchemeHttpOrHttps(media.artworkMrl) -> {
                        //ArtworkProvider will cache remote images
                        ArtworkProvider.buildUri(ctx, Uri.Builder()
                                .appendPath(ArtworkProvider.REMOTE)
                                .appendQueryParameter(ArtworkProvider.PATH, media.artworkMrl)
                                .build())
                    }
                    else -> {
                        //The media id may be 0 on resume
                        val mw = getFromMl { findMedia(media) }
                        val mediaId = MediaSessionBrowser.generateMediaId(mw)
                        artworkMap[mediaId] ?: ArtworkProvider.buildMediaUri(ctx, mw)
                    }
                }
                bob.putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ART_URI, albumArtUri.toString())
                if (!carMode) {
                    val cover = AudioUtil.readCoverBitmap(ownCover?.path ?: Uri.decode(media.artworkMrl), 512)
                    val config = cover?.config
                    if (config != null)
                    //In case of format not supported
                        bob.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, cover.copy(config, false))
                    else
                        bob.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, ctx.getBitmapFromDrawable(ArtworkProvider.noCover(media.type), 512, 512))
                }
            }
            return@withContext bob.build()
        }
        if (this@PlaybackService::mediaSession.isInitialized) mediaSession.setMetadata(bob)
        media3?.invalidate()
    }

    private fun publishState(position: Long? = null) {
        if (!this::mediaSession.isInitialized) return
        if (AndroidDevices.isAndroidTv) scheduler.cancelAction(END_MEDIASESSION)
        val pscb = PlaybackStateCompat.Builder()
        var actions = PlaybackAction.createActivePlaybackActions()
        val hasMedia = playlistManager.hasCurrentMedia()
        var time = position ?: getTime()
        var state = PlayerController.playbackState
        when (state) {
            PlaybackStateCompat.STATE_PLAYING -> actions.addAll(PlaybackAction.ACTION_PAUSE, PlaybackAction.ACTION_STOP)
            PlaybackStateCompat.STATE_PAUSED -> actions.addAll(PlaybackAction.ACTION_PLAY, PlaybackAction.ACTION_STOP)
            else -> {
                actions.add(PlaybackAction.ACTION_PLAY)
                val media = if (AndroidDevices.isAndroidTv && !AndroidUtil.isOOrLater && hasMedia) playlistManager.getCurrentMedia() else null
                if (media != null) { // Hack to show a now paying card on Android TV
                    val length = media.length
                    time = media.time
                    val progress = if (length <= 0L) 0f else time / length.toFloat()
                    if (progress < 0.95f) {
                        state = PlaybackStateCompat.STATE_PAUSED
                        scheduler.scheduleAction(END_MEDIASESSION, 900_000L)
                    }
                }
            }
        }
        pscb.setState(state, time, if (isPaused) 0f else playlistManager.engine.getRate())
        pscb.setActiveQueueItemId(playlistManager.currentIndex.toLong())
        val repeatType = PlaylistManager.repeating.value
        // 1.0: an episode has its 15 s back and 30 s forward instead of the music's buttons (SessionButtons)
        val episode = isEpisodePlaying
        if (repeatType != PlaybackStateCompat.REPEAT_MODE_NONE || hasNext())
            actions.add(PlaybackAction.ACTION_SKIP_TO_NEXT)
        if (repeatType != PlaybackStateCompat.REPEAT_MODE_NONE || hasPrevious() || (isSeekable && !episode))
            actions.add(PlaybackAction.ACTION_SKIP_TO_PREVIOUS)

        val buttons = SessionButtons.of(
            episode = episode,
            carMode = isCarMode(),
            systemControls = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            seekButtons = settings.getBoolean(ENABLE_ANDROID_AUTO_SEEK_BUTTONS, false),
            speedButtons = settings.getBoolean(ENABLE_ANDROID_AUTO_SPEED_BUTTONS, false),
        )
        if (SessionButton.Repeat in buttons && playlistManager.canRepeat())
            actions.add(PlaybackAction.ACTION_SET_REPEAT_MODE)
        if (SessionButton.Shuffle in buttons && playlistManager.canShuffle())
            actions.add(PlaybackAction.ACTION_SET_SHUFFLE_MODE)
        buttons.forEach { addCustomButton(pscb, it, repeatType) }
        pscb.setActions(actions.getCapabilities())
        mediaSession.setRepeatMode(repeatType)
        mediaSession.setShuffleMode(if (isShuffling) PlaybackStateCompat.SHUFFLE_MODE_ALL else PlaybackStateCompat.SHUFFLE_MODE_NONE)
        mediaSession.setExtras(Bundle().apply {
            putBoolean(WEARABLE_RESERVE_SLOT_SKIP_TO_NEXT, !episode)
            putBoolean(WEARABLE_RESERVE_SLOT_SKIP_TO_PREV, !episode)
            putBoolean(PLAYBACK_SLOT_RESERVATION_SKIP_TO_NEXT, !episode)
            putBoolean(PLAYBACK_SLOT_RESERVATION_SKIP_TO_PREV, !episode)
        })
        // 1.0: the tree's id of what plays (the track of the list Auto played, the episode, the station): Auto marks its row
        currentMediaWrapper?.let { mw -> CarHook.catalog?.playingId(mw.location) ?: mw.takeIf { it.id != 0L }?.let { MediaSessionBrowser.generateMediaId(it) } }?.let { id ->
            pscb.setExtras(Bundle().apply {
                putString(MediaConstants.PLAYBACK_STATE_EXTRAS_KEY_MEDIA_ID, id)
            })
        }
        val mediaIsActive = state != PlaybackStateCompat.STATE_STOPPED
        val media3 = media3
        val update = (if (media3 != null) media3Active else mediaSession.isActive) != mediaIsActive
        updateMediaQueueSlidingWindow()
        val playbackState = pscb.build()
        mediaSession.setPlaybackState(playbackState)
        enabledActions = actions
        if (media3 == null) {
            mediaSession.isActive = mediaIsActive
        } else {
            // the legacy session only keeps the state for the notification; Media3 publishes it
            media3Active = mediaIsActive
            media3.setActions(playbackState.customActions.map { SessionAction(it.action, it.name.toString(), it.icon) })
            media3.invalidate()
        }
        mediaSession.setQueueTitle(getString(R.string.music_now_playing))
        if (update) {
            if (mediaIsActive) sendStartSessionIdIntent()
            else sendStopSessionIdIntent()
        }
    }

    /** [button] as the session's custom action: its id, its label and its Nağmedar icon. */
    private fun addCustomButton(pscb: PlaybackStateCompat.Builder, button: SessionButton, repeatType: Int) {
        when (button) {
            SessionButton.Shuffle -> pscb.addCustomAction(CUSTOM_ACTION_SHUFFLE, getString(R.string.shuffle_title),
                    if (isShuffling) R.drawable.ic_auto_shuffle_enabled else R.drawable.ic_auto_shuffle_disabled)
            SessionButton.Repeat -> pscb.addCustomAction(CUSTOM_ACTION_REPEAT, getString(R.string.repeat_title), when (repeatType) {
                PlaybackStateCompat.REPEAT_MODE_ALL -> R.drawable.ic_auto_repeat_pressed
                PlaybackStateCompat.REPEAT_MODE_ONE -> R.drawable.ic_auto_repeat_one_pressed
                else -> R.drawable.ic_auto_repeat_normal
            })
            SessionButton.Rewind -> addWearableAction(pscb, CUSTOM_ACTION_REWIND, getString(R.string.playback_rewind),
                    DrawableCache.getDrawableFromMemCache(applicationContext, "ic_auto_rewind_${Settings.audioJumpDelay}", R.drawable.ic_auto_rewind))
            SessionButton.Forward -> addWearableAction(pscb, CUSTOM_ACTION_FAST_FORWARD, getString(R.string.playback_forward),
                    DrawableCache.getDrawableFromMemCache(applicationContext, "ic_auto_forward_${Settings.audioJumpDelay}", R.drawable.ic_auto_forward))
            // Nağmedar's speed gauge, as on the notification
            SessionButton.Speed -> pscb.addCustomAction(CUSTOM_ACTION_SPEED, getString(R.string.playback_speed), NotificationHelper.speedIcon(speed))
            SessionButton.EpisodeBack -> addWearableAction(pscb, CUSTOM_ACTION_EPISODE_BACK, getString(R.string.nagmedar_episode_back), R.drawable.nagmedar_episode_back_15)
            SessionButton.EpisodeForward -> addWearableAction(pscb, CUSTOM_ACTION_EPISODE_FORWARD, getString(R.string.nagmedar_episode_forward), R.drawable.nagmedar_episode_forward_30)
        }
    }

    private fun addWearableAction(pscb: PlaybackStateCompat.Builder, action: String, label: String, icon: Int) {
        pscb.addCustomAction(PlaybackStateCompat.CustomAction.Builder(action, label, icon)
                .setExtras(Bundle().apply { putBoolean(WEARABLE_SHOW_CUSTOM_ACTION, true) })
                .build())
    }

    fun notifyTrackChanged() {
        subtitleMessage.clear()
        updateMetadata()
        broadcastMetadata()
    }

    fun onMediaListChanged() {
        executeUpdate()
        updateMediaQueue()
    }

    @MainThread
    fun next(force: Boolean = true) {
        // Nağmedar 1.6.0: asked for from outside the queue's own end, "next" with nothing after it never stops what plays
        if (hasNext()) playlistManager.next(force)
    }

    /**
     * Nağmedar 1.6.0: "next" pressed, on any surface (the bars, the keys, a headset, the notification, Android Auto, the
     * widget, remote access): [NextRule] says what comes of it. It never stops what plays.
     */
    @MainThread
    fun skipToNext() {
        pressNext()
    }

    private fun pressNext(): NextPress {
        if (!playlistManager.hasCurrentMedia()) return NextPress.Stays
        val press = NextRule.of(playingKind, hasNext(), playlistManager.nextIsCurrent(), isSeekable, getTime(), length)
        when (press) {
            NextPress.Goes -> next()
            NextPress.Forward -> skip(SessionButtons.EPISODE_FORWARD_S * 1_000L)
            NextPress.Stays -> Unit
        }
        return press
    }

    /**
     * Nağmedar 1.6.0: the widget's "next". The press put the service in the foreground ([onStartCommand]); what stays
     * paused leaves it again with its notification, as a pause does. An item that starts keeps it: it is "paused" until its
     * Playing event, whose notification follows, and Android 17 gives a service out of the foreground neither sound nor focus.
     */
    @MainThread
    private fun widgetNext() {
        if (pressNext() != NextPress.Goes && isPaused) showNotification()
    }

    private val skips = SkipChain()

    /**
     * Nağmedar 1.6.0: what plays goes [byMs] on, back when negative ([SkipRule]): never to its end, not before its length
     * is known; quick presses add up ([SkipChain]). False when the press did nothing.
     */
    @MainThread
    fun skip(byMs: Long): Boolean {
        val location = currentMediaLocation ?: return false
        if (!isSeekable) return false
        val now = SystemClock.elapsedRealtime()
        val time = getTime()
        val target = SkipRule.target(skips.from(location, time, now, if (isPlaying) rate else 0f), byMs, length, ResumeHook.outroStart?.invoke(location, length) ?: length) ?: return false
        seek(target, fromUser = true)
        skips.went(location, time, target, now)
        // libVLC's progress moves with its next event only, after the seek
        playlistManager.player.updateProgress(target)
        return true
    }

    @MainThread
    fun previous(force: Boolean) {
        skips.clear()
        playlistManager.previous(force)
    }

    @MainThread
    fun shuffle() {
        playlistManager.shuffle()
        publishState()
        browserCallback.onShuffleChanged()
    }

    private fun broadcastMetadata() {
        val media = playlistManager.getCurrentMedia()
        // 1.0.6: asked here, on the main thread, as the notification asks. Asked in the coroutine below, the first
        // update of a service that had played nothing made the engines on a worker thread (they are made by
        // whoever asks first) and the app died there: "Cannot invoke setValue on a background thread". Seen on
        // Android Automotive, where the car's connection is known the moment the service is created.
        val playing = isPlaying
        if (lifecycleScope.isActive) lifecycleScope.launch(Dispatchers.Default) {
            sendBroadcast(Intent("com.android.music.metachanged")
                    .putExtra("track", media?.nowPlaying ?: media?.title)
                    .putExtra("artist", if (media != null) MediaUtils.getMediaArtist(this@PlaybackService, media) else null)
                    .putExtra("album", if (media != null) MediaUtils.getMediaAlbum(this@PlaybackService, media) else null)
                    .putExtra("duration", media?.length ?: 0)
                    .putExtra("playing", playing)
                    .putExtra("package", this@PlaybackService.packageName)
                    .apply {
                        if (lastChaptersCount > 0) getCurrentChapter()?.let { putExtra("chapter", it) }
                    })
        }
    }

    private fun loadLastAudioPlaylist() {
        if (!AndroidDevices.isAndroidTv) loadLastPlaylist(PLAYLIST_TYPE_AUDIO)
    }

    fun loadLastPlaylist(type: Int) {
        forceForeground(true)
        if (!playlistManager.loadLastPlaylist(type)) {
            Notices.show(this, R.string.resume_playback_error, long = true)
            stopService(Intent(applicationContext, PlaybackService::class.java))
        }
    }

    fun showToast(text: String, duration: Int, isError: Boolean = false) {
        scheduler.cancelAction(SHOW_TOAST)
        scheduler.startAction(SHOW_TOAST, bundleOf("text" to text, "duration" to duration, "isError" to isError))
    }

    @MainThread
    fun canShuffle() = playlistManager.canShuffle()

    @MainThread
    fun hasMedia() = PlaylistManager.hasMedia()

    @MainThread
    fun hasPlaylist() = playlistManager.hasPlaylist()

    @MainThread
    fun addCallback(cb: Callback) = cbActor.trySend(CbAdd(cb))

    @MainThread
    fun removeCallback(cb: Callback) = cbActor.trySend(CbRemove(cb))

    private fun restartPlaylistManager() = playlistManager.restart()

    fun restartMediaPlayer() = playlistManager.player.restart()

    fun saveMediaMeta() = playlistManager.saveMediaMeta()

    /**
     * Loads a selection of files (a non-user-supplied collection of media)
     * into the primary or "currently playing" playlist.
     *
     * @param mediaPathList A list of locations to load
     * @param position The position to start playing at
     */
    @MainThread
    private fun loadLocations(mediaPathList: List<String>, position: Int) = playlistManager.loadLocations(mediaPathList, position)

    @MainThread
    fun loadUri(uri: Uri?) = loadLocation(uri!!.toString())

    @MainThread
    fun loadLocation(mediaPath: String) = loadLocations(listOf(mediaPath), 0)

    @MainThread
    fun load(mediaList: Array<MediaWrapper>?, position: Int) {
        mediaList?.let { load(it.toList(), position) }
    }

    @MainThread
    fun load(mediaList: List<MediaWrapper>, position: Int) = lifecycleScope.launch { playlistManager.load(mediaList, position) }

    private fun updateMediaQueue() {
        // Nağmedar: a newer queue's artwork replaces the one still looked for
        mediaQueueUpdate?.cancel()
        mediaQueueUpdate = lifecycleScope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (!this@PlaybackService::mediaSession.isInitialized) initMediaSession()
            val ctx = this@PlaybackService
            val mediaList = playlistManager.getMediaList()
            // Nağmedar: the artworks' files (the covers kept, the art's paths) are looked at off the main thread
            artworkMap = withContext(Dispatchers.IO) {
                HashMap<String, Uri>().also {
                    val artworkToUriCache = HashMap<String, Uri>()
                    for (media in mediaList) {
                        try {
                            // S-1009: Nağmedar's album cover, kept in the app's own folder, else the medialibrary's art
                            val ownCover = CoverHook.file(media)
                            val artworkMrl = ownCover?.path ?: media.artworkMrl
                            if (!artworkMrl.isNullOrEmpty() && (ownCover != null || isPathValid(artworkMrl))) {
                                val artworkUri = artworkToUriCache.getOrPut(artworkMrl) { ArtworkProvider.buildMediaUri(ctx, media) }
                                val key = MediaSessionBrowser.generateMediaId(media)
                                it[key] = artworkUri
                            }
                        } catch (e: java.lang.NullPointerException) {
                            Log.e("PlaybackService", "Caught NullPointerException", e)
                            VLCCrashHandler.saveLog(e, "NullPointerException in PlaybackService updateMediaQueue")
                        }
                    }
                    artworkToUriCache.clear()
                }
            }
            updateMediaQueueSlidingWindow(true)
        }
    }

    /**
     * Set the mediaSession queue to a sliding window of fifteen tracks max, with the current song
     * centered in the queue (when possible). Fifteen tracks are used instead of seventeen to
     * prevent the "Search By Name" bar from appearing on the top of the window.
     * If Android Auto is exited, set the entire queue on the next update so that Bluetooth
     * headunits that report the track number show the correct value in the playlist.
     */
    private fun updateMediaQueueSlidingWindow(mediaListChanged: Boolean = false) = lifecycleScope.launch(start = CoroutineStart.UNDISPATCHED) {
        if (isCarMode()) {
            val mediaList = playlistManager.getMediaList()
            val halfWindowSize = 7
            val windowSize = 2 * halfWindowSize + 1
            val songNum = currentMediaPosition + 1
            var fromIndex = 0
            var toIndex = (mediaList.size).coerceAtMost(windowSize)
            if (songNum > halfWindowSize) {
                toIndex = (songNum + halfWindowSize).coerceAtMost(mediaList.size)
                fromIndex = (toIndex - windowSize).coerceAtLeast(0)
            }
            //The on-screen queue icon will disappear if an empty queue is passed.
            if (mediaList.isNotEmpty()) buildQueue(mediaList, fromIndex, toIndex)
            prevUpdateInCarMode = true
        } else if (mediaListChanged || prevUpdateInCarMode) {
            buildQueue(playlistManager.getMediaList())
            prevUpdateInCarMode = false
        }
    }

    private fun buildQueue(mediaList: List<MediaWrapper>, fromIndex: Int = 0, toIndex: Int = mediaList.size) = lifecycleScope.launch(start = CoroutineStart.UNDISPATCHED) {
        if (!this@PlaybackService.lifecycle.currentState.isAtLeast(Lifecycle.State.CREATED)) return@launch
        val ctx = this@PlaybackService
        val queue = withContext(Dispatchers.Default) {
            ArrayList<MediaSessionCompat.QueueItem>(toIndex - fromIndex).also {
                for ((position, media) in mediaList.subList(fromIndex, toIndex).withIndex()) {
                    val stream = media.streamDisplay()
                    val title: String? = stream?.title ?: media.nowPlaying ?: media.title
                    val mediaId = MediaSessionBrowser.generateMediaId(media)
                    val iconUri = when {
                        isSchemeHttpOrHttps(media.artworkMrl) -> {
                            //ArtworkProvider will cache remote images
                            ArtworkProvider.buildUri(ctx, Uri.Builder()
                                    .appendPath(ArtworkProvider.REMOTE)
                                    .appendQueryParameter(ArtworkProvider.PATH, media.artworkMrl)
                                    .build())
                        }
                        ThumbnailsProvider.isMediaVideo(media) -> ArtworkProvider.buildMediaUri(ctx, media)
                        else -> artworkMap[mediaId] ?: ctx.resources.getResourceUri(R.drawable.ic_auto_nothumb)
                    }
                    val mediaDesc = MediaDescriptionCompat.Builder()
                            .setTitle(title)
                            .setSubtitle(stream?.artist ?: MediaUtils.getMediaArtist(ctx, media))
                            .setDescription(stream?.album ?: MediaUtils.getMediaAlbum(ctx, media))
                            .setIconUri(iconUri)
                            .setMediaUri(media.uri)
                            .setMediaId(mediaId)
                            .build()
                    it.add(MediaSessionCompat.QueueItem(mediaDesc, (fromIndex + position).toLong()))
                }
            }
        }
        mediaSession.setQueue(queue)
    }

    fun displayPlaybackError(@StringRes resId: Int) = displayPlaybackError(getString(resId))

    /** 1.0: the session's error state with [message] (Android Auto shows it: a voice request with no result, an empty list's line). */
    fun displayPlaybackError(message: String) {
        if (!this@PlaybackService::mediaSession.isInitialized) initMediaSession()
        if (isPlaying) {
            stop()
        }
        val playbackState = PlaybackStateCompat.Builder()
                .setState(PlaybackStateCompat.STATE_ERROR, 0, 0f)
                .setErrorMessage(PlaybackStateCompat.ERROR_CODE_NOT_SUPPORTED, message)
                .build()
        mediaSession.setPlaybackState(playbackState)
    }

    /**
     * 1.0.3: a message for Android Auto that stops nothing (what "Abone ol" came to): with a media loaded, the session's
     * state as it is, the message as a non-fatal error (the next state it publishes is without it); with none, the
     * session's error state ([displayPlaybackError]).
     */
    fun displayCarMessage(message: String) {
        if (!this@PlaybackService::mediaSession.isInitialized) initMediaSession()
        val current = mediaSession.controller?.playbackState
        if (!hasMedia() || current == null) {
            displayPlaybackError(message)
            return
        }
        mediaSession.setPlaybackState(PlaybackStateCompat.Builder(current).setErrorMessage(PlaybackStateCompat.ERROR_CODE_APP_ERROR, message).build())
    }

    fun displaySubtitleMessage(vararg messages: String?) {
        var endTime = System.currentTimeMillis()
        subtitleMessage.clear()
        messages.forEach { msg ->
            endTime += 5000L
            msg?.let { subtitleMessage.addLast(Pair(it, endTime)) }
        }
        executeUpdate()
    }

    private fun getSubtitleMessage(): String? {
        return subtitleMessage.peek()?.let {
            when {
                System.currentTimeMillis() > it.second -> {
                    subtitleMessage.poll()
                    subtitleMessage.peek()?.first
                }
                else -> it.first
            }
        }
    }

    @MainThread
    fun load(media: MediaWrapper) = load(listOf(media), 0)

    /**
     * Play a media from the media list (playlist)
     *
     * @param index The index of the media
     * @param flags LibVLC.MEDIA_* flags
     */
    @JvmOverloads
    fun playIndex(index: Int, flags: Int = 0) {
        lifecycleScope.launch(start = CoroutineStart.UNDISPATCHED) { playlistManager.playIndex(index, flags) }
    }

    fun playIndexOrLoadLastPlaylist(index: Int) {
        if (hasMedia()) playIndex(index)
        else {
            settings.edit {
                putLong(POSITION_IN_SONG, 0L)
                putInt(POSITION_IN_AUDIO_LIST, index)
            }
            loadLastPlaylist(PLAYLIST_TYPE_AUDIO)
        }
    }

    /**
     * Append to the current existing playlist
     */

    @MainThread
    fun append(mediaList: Array<MediaWrapper>, index: Int = 0) = append(mediaList.toList(), index)

    @MainThread
    fun append(mediaList: List<MediaWrapper>, index: Int = 0) = lifecycleScope.launch(start = CoroutineStart.UNDISPATCHED) {
        playlistManager.append(mediaList, index)
        onMediaListChanged()
    }

    @MainThread
    fun append(media: MediaWrapper) = append(listOf(media))

    /**
     * Insert into the current existing playlist
     */

    @MainThread
    fun insertNext(mediaList: Array<MediaWrapper>) = insertNext(mediaList.toList())

    @MainThread
    private fun insertNext(mediaList: List<MediaWrapper>) {
        playlistManager.insertNext(mediaList)
        onMediaListChanged()
    }

    @MainThread
    fun insertNext(media: MediaWrapper) = insertNext(listOf(media))

    /**
     * Move an item inside the playlist.
     */
    @MainThread
    fun moveItem(positionStart: Int, positionEnd: Int) = playlistManager.moveItem(positionStart, positionEnd)

    @MainThread
    fun insertItem(position: Int, mw: MediaWrapper) = playlistManager.insertItem(position, mw)

    @MainThread
    fun remove(position: Int) = playlistManager.remove(position)

    @MainThread
    fun removeLocation(location: String) = playlistManager.removeLocation(location)

    @MainThread
    operator fun hasNext() = playlistManager.hasNext()

    @MainThread
    fun hasPrevious() = playlistManager.hasPrevious()

    @MainThread
    fun detectHeadset(enable: Boolean) {
        detectHeadset = enable
    }

    @MainThread
    fun setRate(rate: Float, save: Boolean) {
        playlistManager.engine.setRate(rate, save)
        lifecycleScope.launch(Dispatchers.Main) {
            executeUpdate(true)
        }
    }

    @MainThread
    fun increaseRate() {
        if (rate < 4) setRate(rate + 0.2F, true)
    }

    @MainThread
    fun decreaseRate() {
        if (rate > 0.4) setRate(rate - 0.2F, true)
    }

    @MainThread
    fun resetRate() {
        setRate(1F, true)
    }

    @MainThread
    fun getChapters(title: Int) = playlistManager.player.getChapters(title)

    @MainThread
    fun setVolume(volume: Int) = playlistManager.engine.setVolume(volume)

    private var volumeSave: Job? = null

    /**
     * Nağmedar: the volume the user has set, which the bars and the volume keys show and change: the
     * engine's, without a podcast show's boost (S-1104) that may raise it now.
     */
    val userVolume: Int
        @MainThread
        get() = volume.let { engine -> ResumeHook.volume?.listenerVolume(engine) ?: engine }

    /**
     * Nağmedar: the engines at the user's [volume], raised by a show's boost (S-1104) while one holds
     * them; not kept. What lowered the volume for a while (the ducking) puts it back with this.
     */
    @MainThread
    fun applyUserVolume(volume: Int) {
        val level = volume.coerceIn(0, 200)
        setVolume(ResumeHook.volume?.engineVolume(level) ?: level)
    }

    /**
     * Nağmedar: the volume the user sets (the bars' slider, the volume keys, mute), kept for the
     * next start a moment after the last change; the fades and ramps use [setVolume]. It is the
     * user's own: during a boosted podcast episode the engines play above it and the next media at it.
     */
    @MainThread
    fun setUserVolume(volume: Int) {
        val level = volume.coerceIn(0, 200)
        applyUserVolume(level)
        userVolumeSet.value = level
        volumeSave?.cancel()
        volumeSave = lifecycleScope.launch {
            delay(400L)
            settings.putSingle(NAGMEDAR_VOLUME, level)
        }
    }

    @MainThread
    @JvmOverloads
    fun seek(time: Long, length: Double = this.length.toDouble(), fromUser: Boolean = false, fast: Boolean = false) {
        if (length > 0.0) this.setTime(time, fast) else {
            setPosition((time.toFloat() / NO_LENGTH_PROGRESS_MAX.toFloat()))
            publishState(time)
        }
        // Required to update timeline when paused
        if (fromUser && isPaused) showNotification()
    }

    @MainThread
    private fun setPosition(pos: Float) = playlistManager.player.setPosition(pos)

    @MainThread
    fun setAudioTrack(index: String) = playlistManager.player.setAudioTrack(index)

    @MainThread
    fun setAudioDigitalOutputEnabled(enabled: Boolean) = playlistManager.player.setAudioDigitalOutputEnabled(enabled)

    @MainThread
    fun setAudioDelay(delay: Long) = playlistManager.setAudioDelay(delay)

    @MainThread
    fun hasRenderer() = playlistManager.player.hasRenderer

    @MainThread
    fun setRenderer(item: RendererItem?) {
        val wasOnRenderer = hasRenderer()
        playlistManager.setRenderer(item)
        if (!wasOnRenderer && item != null) audioFocusHelper.changeAudioFocus(false)
        else if (wasOnRenderer && item == null && isPlaying) audioFocusHelper.changeAudioFocus(true)
        // Nağmedar (S-1302): the renderers are looked for while casting, so a picker lists them at once
        RendererDelegate.want(RendererDelegate.CASTING, item != null)
        // the notification says where it plays
        if (wasOnRenderer != (item != null) && hasMedia() && (isPlaying || notificationShowing)) showNotification()
    }

    @MainThread
    fun setEqualizer(equalizer: MediaPlayer.Equalizer?) = playlistManager.player.setEqualizer(equalizer)

    override fun onTaskTriggered(id: String, data:Bundle) {
        when (id) {
            SHOW_TOAST -> {
                var text = data.getString("text")
                val duration = data.getInt("duration")
                val isError = data.getBoolean("isError")
                if (isError) {
                    when {
                        nbErrors > 2 && System.currentTimeMillis() - lastErrorTime < 500 -> return
                        nbErrors >= 2 -> text = getString(R.string.playback_multiple_errors)
                    }
                    nbErrors++
                    lastErrorTime = System.currentTimeMillis()
                }
                // Nağmedar: in the window in front (a toast when none is up)
                text?.let { Notices.show(applicationContext, it, long = duration == Toast.LENGTH_LONG, error = isError) }
            }
            UPDATE_META -> updateMetadata()
            END_MEDIASESSION -> if (::mediaSession.isInitialized) mediaSession.isActive = false
        }
    }

    override val lifecycle: Lifecycle
        get() = dispatcher.lifecycle

    /*
     * Browsing
     */

    /**
     * 1.0: Android Auto's root, also without the permission to read the media: the podcasts and the radio need none, and the
     * music comes from the folders picked with the system's picker then. Its tabs are the catalog's ([MediaSessionBrowser]).
     */
    override fun onGetRoot(clientPackageName: String, clientUid: Int, rootHints: Bundle?): BrowserRoot? {
        AccessControl.logCaller(clientUid, clientPackageName)
        return when {
            rootHints?.containsKey(BrowserRoot.EXTRA_SUGGESTED) == true -> BrowserRoot(MediaSessionBrowser.ID_SUGGESTED, null)
            else -> {
                val rootId = when (clientPackageName) {
                    QUICK_SEARCH_BOX_APP_PKG -> MediaSessionBrowser.ID_SUGGESTED
                    else -> MediaSessionBrowser.ID_ROOT
                }
                val extras = MediaSessionBrowser.getContentStyle().apply {
                    putBoolean(BrowserRoot.EXTRA_SUGGESTED, true)
                    putBoolean(MediaConstants.BROWSER_SERVICE_EXTRAS_KEY_SEARCH_SUPPORTED, true)
                    // 1.0.3: the custom browse actions ("Abone ol"), to an Auto that says it shows them
                    if ((rootHints?.getInt(MediaConstants.BROWSER_ROOT_HINTS_KEY_CUSTOM_BROWSER_ACTION_LIMIT, 0) ?: 0) > 0) {
                        val actions = MediaSessionBrowser.browseActions(this@PlaybackService)
                        if (actions.isNotEmpty()) putParcelableArrayList(MediaConstants.BROWSER_SERVICE_EXTRAS_KEY_CUSTOM_BROWSER_ACTION_ROOT_LIST, actions)
                    }
                }
                BrowserRoot(rootId, extras)
            }
        }
    }

    /** The catalog's entries, read off the main thread (the medialibrary waited for where the music needs it). */
    override fun onLoadChildren(parentId: String, result: Result<List<MediaBrowserCompat.MediaItem>>) {
        result.detach()
        lifecycleScope.launch(Dispatchers.IO) {
            val children = try {
                MediaSessionBrowser.browse(this@PlaybackService, parentId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load children for $parentId", e)
                emptyList()
            }
            result.sendResult(children)
        }
    }

    /** 1.0.3: one entry read again (Auto asks for it after a browse action changed it), off the main thread. */
    override fun onLoadItem(itemId: String?, result: Result<MediaBrowserCompat.MediaItem>) {
        if (itemId == null) {
            result.sendResult(null)
            return
        }
        result.detach()
        lifecycleScope.launch(Dispatchers.IO) {
            val item = try {
                MediaSessionBrowser.item(this@PlaybackService, itemId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load item $itemId", e)
                null
            }
            result.sendResult(item)
        }
    }

    /**
     * 1.0.3: Android Auto's custom browse action ("Abone ol" on a show): the catalog does it off the main thread and Auto
     * shows what it came to (that it worked, or why not) and reads the entry again. An action that is none of the
     * catalog's is the browser's own.
     */
    override fun onCustomAction(action: String, extras: Bundle?, result: Result<Bundle>) {
        val mediaId = extras?.getString(MediaConstants.EXTRAS_KEY_CUSTOM_BROWSER_ACTION_MEDIA_ITEM_ID)
        if (mediaId == null || CarHook.catalog?.browseActions(this)?.none { it.id == action } != false) {
            super.onCustomAction(action, extras, result)
            return
        }
        result.detach()
        lifecycleScope.launch(Dispatchers.IO) {
            val done = try {
                MediaSessionBrowser.act(this@PlaybackService, action, mediaId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to do $action on $mediaId", e)
                null
            }
            if (done != null) result.sendResult(done) else result.sendError(null)
        }
    }

    override fun onSearch(query: String, extras: Bundle?, result: Result<List<MediaBrowserCompat.MediaItem>>) {
        result.detach()
        lifecycleScope.launch(Dispatchers.IO) {
            val found = try {
                MediaSessionBrowser.search(this@PlaybackService, query)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to search for $query", e)
                emptyList()
            }
            result.sendResult(found)
        }
    }

    /**
     * Start the loop that checks for the sleep timer consumption
     */
    private fun startSleepTimerJob() {
        stopSleepTimerJob()
        sleepTimerJob = launch {
            while (isActive) {
                playerSleepTime.value?.let {
                    val timerExpired = System.currentTimeMillis() > it.timeInMillis
                    val shouldStop = if (waitForMediaEnd) timerExpired && mediaEndReached else timerExpired
                    if (shouldStop) {
                        withContext(Dispatchers.Main) { if (isPlaying) stop() else setSleepTimer(null) }
                    }
                }
                if (mediaEndReached) mediaEndReached = false
                delay(1000)
            }
        }
    }

    private fun stopSleepTimerJob() {
        if (BuildConfig.DEBUG) Log.d("SleepTimer", "stopSleepTimerJob")
        sleepTimerJob?.cancel()
        sleepTimerJob = null
    }

    /**
     * Change the sleep timer time
     * @param time a [Calendar] object for the new sleep timer time. Set to null to cancel the sleep timer
     */
    fun setSleepTimer(time: Calendar?) {
        if (time != null && time.timeInMillis < System.currentTimeMillis()) return
        playerSleepTime.value = time
        if (time == null) stopSleepTimerJob() else startSleepTimerJob()
    }

    companion object {
        val serviceFlow = MutableStateFlow<PlaybackService?>(null)
        val instance: PlaybackService?
            get() = serviceFlow.value

        /** Nağmedar 1.6.0: the volume the user set last in this process ([setUserVolume]), for the sliders to follow; null before. */
        val userVolumeSet = MutableStateFlow<Int?>(null)

        val renderer = RendererLiveData()
        val restartPlayer = LiveEvent<Boolean>()
        val headSetDetection = LiveEvent<Boolean>()
        val equalizer = LiveEvent<MediaPlayer.Equalizer?>()
        val waitConfirmation = LiveEvent<String?>()
        val lastError = LiveEvent<String?>()

        private const val SHOW_TOAST = "show_toast"
        private const val END_MEDIASESSION = "end_mediasession"
        private const val UPDATE_META = "update_meta"

        val playerSleepTime by lazy(LazyThreadSafetyMode.NONE) { MutableLiveData<Calendar?>().apply { value = null } }

        fun start(context: Context) {
            if (instance != null) return
            val serviceIntent = Intent(context, PlaybackService::class.java)
            context.launchForeground(serviceIntent)
        }

        fun loadLastAudio(context: Context, playOnly: Boolean = false) {
            val i = Intent(ACTION_REMOTE_LAST_PLAYLIST, null, context, PlaybackService::class.java).apply {
                if (playOnly) putExtra(EXTRA_PLAY_ONLY, true)
            }
            context.launchForeground(i)
        }

        fun hasRenderer() = renderer.value != null

        fun updateState() {
            instance?.let {
                it.cbActor.trySend(UpdateState)
            }
        }
    }

    fun getTime(realTime: Long): Int {
        playlistManager.abRepeat.value?.let {
            if (it.start != -1L && it.stop != -1L) return when {
                playlistManager.abRepeatOn.value!! -> {
                    val start = it.start
                    val end = it.stop
                    when {
                        start != -1L && realTime < start -> {
                            start.toInt()
                        }
                        end != -1L && realTime > it.stop -> {
                            end.toInt()
                        }
                        else -> realTime.toInt()
                    }
                }
                else -> realTime.toInt()
            }
        }

        return if (length == 0L) position.toInt() else realTime.toInt()
    }

    fun isCarMode(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            carConnection.type.value?.let { it > CarConnection.CONNECTION_TYPE_NOT_CONNECTED } == true
        } else {
            (getSystemService(UI_MODE_SERVICE) as UiModeManager).currentModeType == Configuration.UI_MODE_TYPE_CAR
        }
    }
}

// Actor actions sealed classes
private sealed class CbAction

private object CbUpdate : CbAction()
private class CbMediaEvent(val event: IMedia.Event) : CbAction()
private class CbMediaPlayerEvent(val event: MediaPlayer.Event) : CbAction()
private class CbAdd(val cb: PlaybackService.Callback) : CbAction()
private class CbRemove(val cb: PlaybackService.Callback) : CbAction()
private object ShowNotification : CbAction()
private class HideNotification(val remove: Boolean) : CbAction()
private object UpdateMeta : CbAction()
private object UpdateState : CbAction()

fun PlaybackService.manageAbRepeatStep(abRepeatReset: View, abRepeatStop: View, abRepeatContainer: View, abRepeatAddMarker: TextView) {
    when {
        playlistManager.abRepeatOn.value != true -> {
            abRepeatReset.visibility = View.GONE
            abRepeatStop.visibility = View.GONE
            abRepeatContainer.visibility = View.GONE
        }
        playlistManager.abRepeat.value?.start != -1L && playlistManager.abRepeat.value?.stop != -1L -> {
            abRepeatReset.visibility = View.VISIBLE
            abRepeatStop.visibility = View.VISIBLE
            abRepeatContainer.visibility = View.GONE
        }
        playlistManager.abRepeat.value?.start == -1L && playlistManager.abRepeat.value?.stop == -1L -> {
            abRepeatContainer.visibility = View.VISIBLE
            abRepeatAddMarker.text = getString(R.string.abrepeat_add_first_marker)
            abRepeatReset.visibility = View.GONE
            abRepeatStop.visibility = View.GONE
        }
        playlistManager.abRepeat.value?.start == -1L || playlistManager.abRepeat.value?.stop == -1L -> {
            abRepeatAddMarker.text = getString(R.string.abrepeat_add_second_marker)
            abRepeatContainer.visibility = View.VISIBLE
            abRepeatReset.visibility = View.GONE
            abRepeatStop.visibility = View.GONE
        }
    }
}

