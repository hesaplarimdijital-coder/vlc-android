package org.videolan.vlc.media

import app.nagmedar.playback.PauseRule
import app.nagmedar.playback.PausePress
import android.support.v4.media.session.PlaybackStateCompat
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.annotation.MainThread
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.MutableLiveData
import app.nagmedar.audio.FileTags
import app.nagmedar.audio.cue.CueSheet
import app.nagmedar.audio.cue.CueSheets
import app.nagmedar.audio.cue.CueUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ObsoleteCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.actor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.videolan.libvlc.FactoryManager
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.RendererItem
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.interfaces.IMediaFactory
import org.videolan.medialibrary.MLServiceLocator
import org.videolan.medialibrary.interfaces.Medialibrary
import org.videolan.medialibrary.interfaces.media.MediaWrapper
import org.videolan.resources.AppContextProvider
import org.videolan.resources.PLAYLIST_TYPE_AUDIO
import org.videolan.resources.PLAYLIST_TYPE_VIDEO
import org.videolan.resources.NetworkMediaHook
import org.videolan.resources.VLCInstance
import org.videolan.resources.VLCOptions
import org.videolan.resources.util.VLCCrashHandler
import org.videolan.tools.AUDIO_RESUME_PLAYBACK
import org.videolan.tools.AUDIO_SHUFFLING
import org.videolan.tools.AUDIO_STOP_AFTER
import org.videolan.tools.AppScope
import org.videolan.tools.HTTP_USER_AGENT
import org.videolan.tools.KEY_AUDIO_CONFIRM_RESUME
import org.videolan.tools.KEY_AUDIO_FORCE_SHUFFLE
import org.videolan.tools.KEY_AUDIO_LAST_PLAYLIST
import org.videolan.tools.KEY_CURRENT_AUDIO
import org.videolan.tools.KEY_CURRENT_AUDIO_RESUME_ARTIST
import org.videolan.tools.KEY_CURRENT_AUDIO_RESUME_THUMB
import org.videolan.tools.KEY_CURRENT_AUDIO_RESUME_TITLE
import org.videolan.tools.KEY_CURRENT_MEDIA
import org.videolan.tools.KEY_CURRENT_MEDIA_IS_AUDIO
import org.videolan.tools.KEY_CURRENT_MEDIA_RESUME
import org.videolan.tools.KEY_INCOGNITO
import org.videolan.tools.KEY_INCOGNITO_PLAYBACK_SPEED_AUDIO_GLOBAL_VALUE
import org.videolan.tools.KEY_MEDIA_LAST_PLAYLIST
import org.videolan.tools.KEY_MEDIA_LAST_PLAYLIST_RESUME
import org.videolan.tools.KEY_PLAYBACK_SPEED_AUDIO_GLOBAL
import org.videolan.tools.KEY_PLAYBACK_SPEED_AUDIO_GLOBAL_VALUE
import org.videolan.tools.KEY_SAVE_INDIVIDUAL_AUDIO_DELAY
import org.videolan.tools.MEDIA_SHUFFLING
import org.videolan.tools.NAGMEDAR_VOLUME
import org.videolan.tools.PLAYBACK_HISTORY
import org.videolan.tools.POSITION_IN_AUDIO_LIST
import org.videolan.tools.POSITION_IN_MEDIA
import org.videolan.tools.POSITION_IN_MEDIA_LIST
import org.videolan.tools.POSITION_IN_SONG
import org.videolan.tools.SLEEP_TIMER_DEFAULT_INTERVAL
import org.videolan.tools.SLEEP_TIMER_DEFAULT_RESET_INTERACTION
import org.videolan.tools.SLEEP_TIMER_DEFAULT_WAIT
import org.videolan.tools.Settings
import org.videolan.tools.VIDEO_PAUSED
import org.videolan.tools.VIDEO_RESUME_PLAYBACK
import org.videolan.tools.VIDEO_SPEED
import org.videolan.tools.isAppStarted
import org.videolan.tools.putSingle
import org.videolan.vlc.BuildConfig
import org.videolan.vlc.PlaybackService
import org.videolan.vlc.R
import org.videolan.vlc.gui.browser.BaseBrowserFragment
import org.videolan.vlc.util.FileUtils
import org.videolan.vlc.util.FontCache
import org.videolan.vlc.util.awaitMedialibraryStarted
import org.videolan.vlc.util.isSchemeFD
import org.videolan.vlc.util.isSchemeHttpOrHttps
import org.videolan.vlc.util.isSchemeStreaming
import org.videolan.vlc.util.updateWithMLMeta
import org.videolan.vlc.util.validateLocation
import android.net.Uri
import app.nagmedar.network.LocalNetwork
import app.nagmedar.playback.CastHandover
import app.nagmedar.playback.CastItem
import app.nagmedar.playback.EngineHost
import app.nagmedar.playback.EngineId
import app.nagmedar.playback.EngineMedia
import app.nagmedar.playback.EngineRouter
import app.nagmedar.playback.Handover
import app.nagmedar.playback.HandoverHost
import app.nagmedar.playback.PlaybackEngine
import app.nagmedar.playback.PreviousRule
import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale
import java.util.Stack
import kotlin.math.max

private const val TAG = "VLC/PlaylistManager"
private const val PLAYLIST_AUDIO_REPEAT_MODE_KEY = "audio_repeat_mode"
private const val PLAYLIST_VIDEO_REPEAT_MODE_KEY = "video_repeat_mode"

class PlaylistManager(val service: PlaybackService) : MediaWrapperList.EventListener, IMedia.EventListener, CoroutineScope {
    private var endReachedFor: String? = null
    override val coroutineContext = Dispatchers.Main.immediate + SupervisorJob()

    companion object {
        val showAudioPlayer = MutableLiveData<Boolean>().apply { value = false }
        val currentPlayedMedia = MutableLiveData<MediaWrapper?>().apply { value = null }
        val playingState = MutableLiveData<Boolean>().apply { value = false }

        /**
         * Nağmedar: whether the engine plays right now, either engine: true on Playing, false on
         * Paused and Stopped. [playingState] says only that the service has something to play (VLC
         * shows its audio player by it), so it stayed true while the music was paused.
         */
        val enginePlaying = MutableStateFlow(false)
        // The playback will periodically modify the media by saving its meta
        // When playing audio, it will have no impact on UI but will trigger the media modified ML callback
        // On slow devices, it will trigger an unwanted "refresh animation". This flag prevents it
        var skipMediaUpdateRefresh = false
        private val mediaList = MediaWrapperList()
        fun hasMedia() = mediaList.size() != 0
        val repeating = MutableStateFlow(PlaybackStateCompat.REPEAT_MODE_NONE)
        val shuffling = MutableStateFlow(false)

        /** Nağmedar 1.6.0: whether something follows what plays: the players' "next" is there to be pressed. */
        val nextAvailable = MutableStateFlow(true)
    }

    private val medialibrary by lazy(LazyThreadSafetyMode.NONE) { Medialibrary.getInstance() }
    val player by lazy(LazyThreadSafetyMode.NONE) { PlayerController(service.applicationContext) }

    /**
     * Engine selection (S-501, ADR-05): Nağmedar Ses Motoru for the local music library (S-901),
     * libVLC ([player]) for everything else.
     */
    val musicEngine by lazy(LazyThreadSafetyMode.NONE) {
        MusicEngineController(service.applicationContext, player.progress, player.speed).also { it.onHandOver = { onEngineHandOver() } }
    }
    val engines by lazy(LazyThreadSafetyMode.NONE) {
        EngineHost(EngineRouter(listOf(musicEngine, player))).also {
            // Nağmedar: both engines start at the volume the user set last
            settings.getInt(NAGMEDAR_VOLUME, 100).takeIf { volume -> volume != 100 }?.let(::restoreVolume)
        }
    }

    /** The engine playing the current item: the transport goes through it. */
    val engine: PlaybackEngine get() = engines.current

    /**
     * S-904: the engine handed over to the next item without a gap, so the indices follow as
     * next() and playIndex() would have moved them; the Playing event that follows loads the
     * new item's meta. Repeat one plays the same item again.
     */
    private fun onEngineHandOver() {
        clearABRepeat()
        // the item that follows plays at the listener's volume, whatever the last one was boosted to
        ResumeHook.volume?.restore()
        getCurrentMedia()?.addFlags(MediaWrapper.MEDIA_FROM_START)
        if (repeating.value != PlaybackStateCompat.REPEAT_MODE_ONE && isValidPosition(nextIndex)) {
            previous.push(currentIndex)
            currentIndex = nextIndex
        }
        newMedia = true
        launch {
            determinePrevAndNextIndices()
            service.onNewPlayback()
        }
    }

    /**
     * S-904: what the music engine decodes ahead: the next item when it plays in the engine too
     * (the same item again on repeat one), nothing when the list ends, the next is libVLC's or
     * playback stops after this item.
     */
    private fun syncEngineNext() {
        nextAvailable.value = nextIndex != -1
        if (engine !== musicEngine) return
        val next = when {
            stopAfter == currentIndex -> null
            repeating.value == PlaybackStateCompat.REPEAT_MODE_ONE -> getCurrentMedia()
            isValidPosition(nextIndex) -> mediaList.getMedia(nextIndex)
            else -> null
        }
        musicEngine.setNext(next?.takeIf { musicEngine.canPlay(it.toEngineMedia()) }, getCurrentMedia())
    }
    private val settings by lazy(LazyThreadSafetyMode.NONE) { Settings.getInstance(service) }
    private val ctx by lazy(LazyThreadSafetyMode.NONE) { service.applicationContext }
    var currentIndex = -1
        set(value) {
            field = value
            currentPlayedMedia.postValue(mediaList.getMedia(value))
        }
    private var nextIndex = -1
    private var prevIndex = -1
    private var previous = Stack<Int>()
    var stopAfter = -1

    /**
     * Playback stops after the item at [position] (-1: it goes on). The music engine decodes the
     * next track ahead (S-904): when the item playing is the one, it is told at once that nothing
     * follows; Nağmedar's sleep timer (S-1007) and the classic "stop after" both come here.
     */
    fun setStopAfterPosition(position: Int) {
        val was = stopAfter
        stopAfter = position
        if (position == currentIndex || was == currentIndex) syncEngineNext()
    }

    var shuffling: Boolean = false
        set(value) {
            field = value
            AppScope.launch {
                PlaylistManager.shuffling.emit(value)
            }
        }
    var browserAudioActive = false
    private var preBrowserVolume = -1
    private var parsed = false
    var savedTime = 0L

    /** Nağmedar 1.6.0: an item is being opened and has not said a length yet: the engine's is still the last one's. */
    @Volatile
    var opening = false
        private set

    /** S-1302: the item handed over between the music engine and libVLC, to go on where it was. */
    private class CastResume(val index: Int, val uri: Uri, val positionMs: Long, val paused: Boolean)

    private var castResume: CastResume? = null

    /**
     * Nağmedar: a stream that dropped, while it waits to be opened again ([DropoutGuard.reopenPending]): playing or
     * paused as it was, paused by a pause meanwhile ([pause]), left by a stop.
     */
    val dropoutHold = DropoutHold { ResumeHook.dropout }

    /** S-1302: tracker modules passed over in a row while casting: a queue of nothing else stops. */
    private var castSkips = 0
    private var random = SecureRandom()
    private var newMedia = false
    @Volatile
    private var expanding = false
    @Volatile
    private var entryUrl : String? = null


    /** The stream or playlist that was expanded, and the addresses of the media it gave. */
    private class Expansion(val from: String, val children: Set<String>)

    @Volatile
    private var expansion: Expansion? = null

    /**
     * S-1106: the address of the stream or playlist the current media was expanded from (the radio
     * strip follows a station through its playlist, of one entry or many); null when the current
     * media is not one of the entries of the last expansion (another media has taken over).
     */
    val expandedFrom: String?
        get() = expansion?.takeIf { getCurrentMedia()?.uri?.toString() in it.children }?.from

    /** Nağmedar 1.6.0: the queue is the last expansion's entries and nothing else (a station whose playlist names several addresses). */
    fun holdsExpansionAlone(): Boolean = expansion?.let { from -> mediaList.copy.all { it.uri?.toString() in from.children } } == true
    val abRepeat by lazy(LazyThreadSafetyMode.NONE) { MutableLiveData<ABRepeat>().apply { value = ABRepeat() } }
    val abRepeatOn by lazy(LazyThreadSafetyMode.NONE) { MutableLiveData<Boolean>().apply { value = false } }
    val waitForConfirmationAudio by lazy(LazyThreadSafetyMode.NONE) { MutableLiveData<WaitConfirmation?>().apply { value = null } }
    private var lastPrevious = -1L

    private val mediaFactory = FactoryManager.getFactory(IMediaFactory.factoryId) as IMediaFactory
    lateinit var audioResumeStatus: ResumeStatus

    fun hasCurrentMedia() = isValidPosition(currentIndex)

    fun canRepeat() = mediaList.size() > 0

    fun hasPlaylist() = mediaList.size() > 1

    fun canShuffle() = mediaList.size() > 2

    fun isValidPosition(position: Int) = position in 0 until mediaList.size()
    private var shouldDisableCookieForwarding: Boolean = false

    init {
        AppScope.launch { repeating.emit(settings.getInt(PLAYLIST_AUDIO_REPEAT_MODE_KEY, PlaybackStateCompat.REPEAT_MODE_NONE)) }
        resetResumeStatus()
    }

    fun resetResumeStatus() {
        val audio = settings.getString(KEY_AUDIO_CONFIRM_RESUME, "0")
        audioResumeStatus = if (audio == "2") ResumeStatus.ASK else if (audio == "0") ResumeStatus.ALWAYS else ResumeStatus.NEVER
        waitForConfirmationAudio.postValue(null)
    }

    /**
     * Loads a selection of files (a non-user-supplied collection of media)
     * into the primary or "currently playing" playlist.
     *
     * @param mediaPathList A list of locations to load
     * @param position The position to start playing at
     */
    @MainThread
    fun loadLocations(mediaPathList: List<String>, position: Int) {
        if (BuildConfig.BETA) {
            Log.d(TAG, "loadLocations with values: ", Exception("Call stack"))
            mediaPathList.forEach {
                try {
                    Log.d(TAG, "Media location: $it")
                } catch (e: NullPointerException) {
                    Log.d(TAG, "Media crash", e)
                }
            }
        }
        launch {
            val mediaList = ArrayList<MediaWrapper>()
            withContext(Dispatchers.IO) {
                for (location in mediaPathList) {
                    var mediaWrapper = medialibrary.getMedia(location)
                    if (mediaWrapper === null) {
                        if (!location.validateLocation()) {
                            Log.w(TAG, "Invalid location $location")
                            service.showToast(if (location.toUri().scheme == "missing")service.resources.getString(R.string.missing_location) else service.resources.getString(R.string.invalid_location,  location), Toast.LENGTH_SHORT)
                            continue
                        }
                        Log.v(TAG, "Creating on-the-fly Media object for $location")
                        mediaWrapper = MLServiceLocator.getAbstractMediaWrapper(location.toUri())
                        if (BuildConfig.BETA) Log.d(TAG, "Adding $mediaWrapper to the queue")
                        mediaList.add(mediaWrapper)
                    } else {
                        if (BuildConfig.BETA) Log.d(TAG, "Adding $mediaWrapper to the queue")
                        mediaList.add(mediaWrapper)
                    }
                }
            }
            load(mediaList, position)
        }
    }

    @MainThread
    suspend fun load(list: List<MediaWrapper>, position: Int, mlUpdate: Boolean = false, avoidErasingStop:Boolean = false) {
        saveMediaList()
        savePosition()
        mediaList.removeEventListener(this@PlaylistManager)
        previous.clear()
        if (BuildConfig.BETA) {
            Log.d(TAG, "load with values: ", Exception("Call stack"))
            list.forEach {
                try {
                    Log.d(TAG, "Media location: ${it.uri}")
                } catch (e: NullPointerException) {
                    Log.d(TAG, "Media crash", e)
                }
            }
        }
        mediaList.replaceWith(list)
        if (!hasMedia()) {
            Log.w(TAG, "Warning: empty media list, nothing to play !")
            return
        }
        currentIndex = if (isValidPosition(position)) position else 0

        // Add handler after loading the list
        mediaList.addEventListener(this@PlaylistManager)
        val instance = Settings.getInstance(AppContextProvider.appContext)
        if (!avoidErasingStop) instance.putSingle(AUDIO_STOP_AFTER, -1)
        stopAfter = instance.getInt(AUDIO_STOP_AFTER, -1)
        if (stopAfter < position) stopAfter = -1
        clearABRepeat()
        engine.setRate(1.0f, false)
        playIndex(currentIndex)
        service.onPlaylistLoaded()
        if (mlUpdate) {
            service.awaitMedialibraryStarted()
            mediaList.replaceWith(withContext(Dispatchers.IO) { mediaList.copy.updateWithMLMeta() })
            getCurrentMedia()?.let { refreshTrackMeta(it) }
            if (BuildConfig.BETA) {
                Log.d(TAG, "load after ml update with values: ")
                mediaList.copy.forEach { Log.d(TAG, "Media location: ${it.uri}") }
            }
            service.onMediaListChanged()
            service.showNotification()
        }
        if (settings.getBoolean(KEY_AUDIO_FORCE_SHUFFLE, false) && getCurrentMedia()?.type == MediaWrapper.TYPE_AUDIO && !shuffling && canShuffle()) shuffle()
        if (settings.getLong(SLEEP_TIMER_DEFAULT_INTERVAL, -1L) != -1L) {
            service.waitForMediaEnd = settings.getBoolean(SLEEP_TIMER_DEFAULT_WAIT, false)
            service.resetOnInteraction = settings.getBoolean(SLEEP_TIMER_DEFAULT_RESET_INTERACTION, false)
            val sleepTime = Calendar.getInstance()
            sleepTime.timeInMillis += settings.getLong(SLEEP_TIMER_DEFAULT_INTERVAL, -1L)
            sleepTime.set(Calendar.SECOND, 0)
            service.setSleepTimer(sleepTime)
        }
    }

    @Volatile
    private var loadingLastPlaylist = false
    fun loadLastPlaylist(type: Int = PLAYLIST_TYPE_AUDIO) : Boolean {
        if (loadingLastPlaylist) return true
        loadingLastPlaylist = true
        val currentMediaKey = when (type) {
            PLAYLIST_TYPE_AUDIO -> KEY_CURRENT_AUDIO
            PLAYLIST_TYPE_VIDEO -> KEY_CURRENT_MEDIA
            else -> KEY_CURRENT_MEDIA_RESUME
        }
        val locationsKey = when (type) {
            PLAYLIST_TYPE_AUDIO -> KEY_AUDIO_LAST_PLAYLIST
            PLAYLIST_TYPE_VIDEO -> KEY_MEDIA_LAST_PLAYLIST
            else -> KEY_MEDIA_LAST_PLAYLIST_RESUME
        }
        val audio = type == PLAYLIST_TYPE_AUDIO
        val currentMedia = settings.getString(currentMediaKey, "")
        if (currentMedia.isNullOrEmpty()) {
            loadingLastPlaylist = false
            return false
        }
        val locations = settings.getString(locationsKey, null)
                ?.split(" ".toRegex())?.dropLastWhile { it.isEmpty() }?.toTypedArray()
        if (locations.isNullOrEmpty()) {
            loadingLastPlaylist = false
            return false
        }
        launch {
            val playList = withContext(Dispatchers.IO) {
                locations.asSequence().mapTo(ArrayList(locations.size)) {
                    val uri = it.toUri()
                    // S-808: a CUE sheet's track comes back with what its sheet says of it
                    (if (CueUri.isTrack(uri)) CueMedia.restore(ctx, uri, medialibrary.getMedia(CueUri.file(uri))?.length ?: 0L) else null)
                        ?: MLServiceLocator.getAbstractMediaWrapper(uri)
                }
            }
            // load playlist
            shuffling = settings.getBoolean(if (audio) AUDIO_SHUFFLING else MEDIA_SHUFFLING, false)
            val position = max(0, settings.getInt(if (audio) POSITION_IN_AUDIO_LIST else POSITION_IN_MEDIA_LIST, 0))
            savedTime = settings.getLong(if (audio) POSITION_IN_SONG else POSITION_IN_MEDIA, -1)
            if (!audio && position < playList.size && settings.getBoolean(VIDEO_PAUSED, false)) {
                playList[position].addFlags(MediaWrapper.MEDIA_PAUSED)
            }
            if (audio && position < playList.size) playList[position].addFlags(MediaWrapper.MEDIA_FORCE_AUDIO)
            load(playList, position, mlUpdate = true, avoidErasingStop = true)
            loadingLastPlaylist = false
            if (!audio) {
                val rate = settings.getFloat(VIDEO_SPEED, engine.getRate())
                if (rate != 1.0f) engine.setRate(rate, false)
            }
        }
        return true
    }

    fun play() {
        // Android 17: in the foreground before any sound or the focus (PlaybackService.keepForeground)
        if (hasMedia()) service.keepForeground()
        // Nağmedar: a stream that dropped and waits to be opened again opens playing, where it was (libVLC would start
        // it from where it was first opened)
        if (reopenPending() && dropoutHold.play()) {
            setDropoutState(PlaybackStateCompat.STATE_PLAYING)
            return
        }
        if (hasMedia()) engine.play()
    }

    fun pause() {
        // Nağmedar 1.6.0: whatever becomes of the current item's own pause below, no other engine sounds after it
        engines.pauseOthers()
        // Nağmedar: paused while it waits (by the listener, a call, headphones unplugged): it opens paused
        if (reopenPending() && dropoutHold.pause()) {
            setDropoutState(PlaybackStateCompat.STATE_PAUSED)
            return
        }
        // Nağmedar 1.6.0: a station that cannot be paused is stopped, and stays in the queue for play to open again
        if (engine.isPlaying() && PauseRule.of(engine.pausable, service.isOnAir) == PausePress.Stops) {
            val location = getCurrentMedia()?.location
            if (location != null && dropoutHold.park(location)) {
                engine.stop()
                setDropoutState(PlaybackStateCompat.STATE_PAUSED)
            } else {
                service.stop()
            }
            return
        }
        if (engine.pause()) {
            savePosition()
            launch {
                //needed to save the current media in audio mode when it's a video played as audio
                saveCurrentMedia()
                saveMediaList()
            }
            if (getCurrentMedia()?.isPodcast == true) saveMediaMeta()
        }
    }

    @MainThread
    fun next(force : Boolean = false) {
        mediaList.getMedia(currentIndex)?.let {
            if (it.type == MediaWrapper.TYPE_VIDEO || it.isPodcast) saveMediaMeta()
        }
        val size = mediaList.size()
        if (force || repeating.value != PlaybackStateCompat.REPEAT_MODE_ONE) {
            previous.push(currentIndex)
            currentIndex = nextIndex
            if (size == 0 || currentIndex < 0 || currentIndex >= size) {
                Log.w(TAG, "Warning: invalid next index, aborted !")
                stop()
                return
            }
        }
        launch { playIndex(currentIndex) }
    }

    fun restart() {
        val isPlaying = engine.isPlaying() && isAudioList()
        stop()
        if (isPlaying) PlaybackService.loadLastAudio(service)
    }

    fun stop(systemExit: Boolean = false) {
        // Nağmedar: the item stopped is said, and a stream waiting to be opened again after a dropout is left
        runCatching { getCurrentMedia()?.location }.getOrNull()?.let(ResumeHook::halted)
        dropoutHold.stopped()
        clearABRepeat()
        ResumeHook.volume?.restore()
        if (stopAfter != -1) Settings.getInstance(AppContextProvider.appContext).putSingle(AUDIO_STOP_AFTER, stopAfter)
        stopAfter = -1
        val job = getCurrentMedia()?.let {
            savePosition()
            launch(start = CoroutineStart.UNDISPATCHED) { saveMediaMeta().join() }
        }
        service.setSleepTimer(null)
        mediaList.removeEventListener(this)
        previous.clear()
        currentIndex = -1
        if (systemExit) {
            player.release()
            musicEngine.release()
        } else {
            // S-1009: the music engine stops too; restarting libVLC alone left it playing
            if (engine === musicEngine) musicEngine.stop()
            player.restart()
        }
        mediaList.clear()
        showAudioPlayer.value = false
        service.onPlaybackStopped(systemExit)
        if (systemExit) launch(start = CoroutineStart.UNDISPATCHED) {
            job?.join()
            cancel()
            player.cancel()
        }
        playingState.value = false
        enginePlaying.value = false
    }

    /**
     * Nağmedar: where the current item is now, ms. libVLC's progress moves in steps of a second
     * (its TimeChanged is taken only then), so its player is asked; the music engine's clock is
     * its own.
     */
    @MainThread
    fun currentTime(): Long {
        val engine = engine
        if (engine === player && !player.mediaplayer.isReleased) {
            val time = player.mediaplayer.time
            if (time >= 0L) return time
        }
        return engine.getCurrentTime()
    }

    /** Nağmedar: the volume the user set last (bars, keys, mute), on both engines once they are made. */
    private fun restoreVolume(volume: Int) {
        val level = volume.coerceIn(0, 200)
        player.setVolume(level)
        musicEngine.setVolume(level)
    }

    /**
     * Previous: the track restarts; within [PreviousRule.WINDOW_MS] of its start or of that
     * restart the one before plays (Nağmedar: one rule for both engines, by the engine's own
     * clock, whatever surface asked).
     */
    @MainThread
    fun previous(force: Boolean) {
        mediaList.getMedia(currentIndex)?.let { if (it.type == MediaWrapper.TYPE_VIDEO) saveMediaMeta() }
        val now = SystemClock.elapsedRealtime()
        val sinceRestart = if (lastPrevious != -1L) now - lastPrevious else null
        if (PreviousRule.goesBack(force, hasPrevious(), engine.seekable, currentTime(), sinceRestart)) {
            val size = mediaList.size()
            currentIndex = prevIndex
            if (previous.size > 0) previous.pop()
            if (size == 0 || prevIndex < 0 || currentIndex >= size) {
                Log.w(TAG, "Warning: invalid previous index, aborted !")
                engine.stop()
                return
            }
            launch { playIndex(currentIndex) }
            lastPrevious = -1L
        } else {
            if (engine === player) player.setPosition(0F) else engine.setTime(0L)
            lastPrevious = now
        }
    }

    @MainThread
    fun shuffle() {
        if (shuffling) previous.clear()
        shuffling = !shuffling
        savePosition()
        launch { determinePrevAndNextIndices() }
    }

    /**
     * Will set the repeating variable from the value that has been saved in settings
     */
    private fun setRepeatTypeFromSettings() {
        AppScope.launch {
            repeating.emit(if (getCurrentMedia()?.type == MediaWrapper.TYPE_VIDEO) {
                settings.getInt(PLAYLIST_VIDEO_REPEAT_MODE_KEY, PlaybackStateCompat.REPEAT_MODE_NONE)
            } else
                settings.getInt(PLAYLIST_AUDIO_REPEAT_MODE_KEY, PlaybackStateCompat.REPEAT_MODE_NONE)
            )
        }
    }

    @MainThread
    fun setRepeatType(repeatType: Int) {
        AppScope.launch { repeating.emit(repeatType) }
        if (getCurrentMedia()?.type == MediaWrapper.TYPE_VIDEO)
            settings.putSingle(PLAYLIST_VIDEO_REPEAT_MODE_KEY, repeating.value)
        else
            settings.putSingle(PLAYLIST_AUDIO_REPEAT_MODE_KEY, repeating.value)
        savePosition()
        launch { determinePrevAndNextIndices() }
    }

    fun setRenderer(item: RendererItem?) {
        val wasCasting = player.hasRenderer
        player.setRenderer(item)
        showAudioPlayer.value = PlayerController.playbackState != PlaybackStateCompat.STATE_STOPPED
        // S-1302: the music engine's track goes on in libVLC, which sends it; back to the engine afterwards
        if (CastHandover.change(castHost, wasCasting, item != null) == Handover.StaysHere) {
            service.showToast(ctx.getString(R.string.nagmedar_cast_tracker_here), Toast.LENGTH_LONG)
        }
    }

    /** S-1302: the playback as a handover between the music engine and libVLC sees it. */
    private val castHost = object : HandoverHost {
        override val engine: EngineId get() = engines.current.engineId
        override val index: Int get() = currentIndex.takeIf { isValidPosition(it) } ?: -1
        override val positionMs: Long get() = engines.current.getCurrentTime()
        override val playing: Boolean get() = engines.current.isPlaying()
        override val paused: Boolean get() = engines.current.isPaused()
        override val item: CastItem? get() = castItemOf(getCurrentMedia()?.uri)

        override fun engineTakes(): Boolean = getCurrentMedia()?.let { musicEngine.canPlay(it.toEngineMedia()) } == true

        override fun replay(replay: Handover.Replay) {
            val uri = getCurrentMedia()?.uri ?: return
            launch {
                // libVLC plays a CUE sheet's track at the file's times (S-808); the engine at the track's
                val from = if (replay.to == EngineId.NagmedarAudio && CueUri.isTrack(uri)) {
                    withContext(Dispatchers.IO) { CueSheets.track(ctx, uri) }?.let { it.from * 1000L / CueSheet.FRAMES_PER_SECOND } ?: 0L
                } else {
                    0L
                }
                // the queue moved on meanwhile: nothing to go on with
                if (currentIndex != replay.index || getCurrentMedia()?.uri != uri) return@launch
                castResume = CastResume(replay.index, uri, (replay.positionMs - from).coerceAtLeast(0L), replay.paused)
                playIndex(replay.index)
            }
        }
    }

    suspend fun playIndex(index: Int, flags: Int = 0, forceResume:Boolean = false, forceRestart:Boolean = false) {
        // Nağmedar (S-1104): a podcast show's volume boost never reaches the next media: the volume is given back before
        // anything is prepared (the engines carry it over), and the boost waits until the new media is playing
        ResumeHook.mediaChanging()
        opening = true
        try {
            startIndex(index, flags, forceResume, forceRestart)
        } finally {
            ResumeHook.mediaChanged()
        }
    }

    private suspend fun startIndex(index: Int, flags: Int, forceResume: Boolean, forceRestart: Boolean) {
        // The fonts are scanned when the first text renderer is created, which would otherwise
        // delay the playback by several seconds on the first run. See [FontCache]
        // Wait before reading any state, as the queue can change in the meantime
        FontCache.await(service) {
            service.showToast(service.getString(R.string.font_cache_building), Toast.LENGTH_LONG)
        }

        if (mediaList.size() == 0) {
            Log.w(TAG, "Warning: empty media list, nothing to play !")
            return
        }
        currentIndex = if (isValidPosition(index)) {
            index
        } else {
            Log.w(TAG, "Warning: index $index out of bounds")
            0
        }

        val mw = mediaList.getMedia(index) ?: return
        // S-1302: a handover between the music engine and libVLC goes on where it was
        val resume = castResume?.takeIf { it.index == index && it.uri == mw.uri }
        castResume = null
        // Android 17: in the foreground before either engine makes a sound or asks for the focus, unless it opens paused
        if (resume?.paused != true) service.keepForeground()
        // Nağmedar: another item (or the same one asked for again) in place of a stream waiting to be opened again
        if (resume == null) dropoutHold.left()
        // the position comes from the handover, not from what was kept
        if (resume != null) savedTime = 0L
        val mediaFromMl = medialibrary.getMedia(mw.uri)
        if (mediaFromMl != null)
            mw.time = mediaFromMl.time

        setRepeatTypeFromSettings()
        // Nağmedar 1.0 has no video player: a film or a video podcast plays as audio
        if (mw.type == MediaWrapper.TYPE_VIDEO) mw.addFlags(MediaWrapper.MEDIA_FORCE_AUDIO)
        parsed = false
        // a CUE sheet's track (S-808) keeps the sheet's title, not its file's name
        if (mw.uri.scheme == "content" && !CueUri.isTrack(mw.uri)) withContext(Dispatchers.IO) { MediaUtils.retrieveMediaTitle(mw) }

        var uri = withContext(Dispatchers.IO) { FileUtils.getUri(mw.uri) }
        if (uri == null) {
            skipMedia()
            return
        }
        val title = mw.getMetaLong(MediaWrapper.META_TITLE)
        if (title > 0) uri = "$uri#$title".toUri()

        // Nağmedar (S-1104): a podcast episode starts where its show's rule put it (the player set its time), never by VLC's resume setting or its dialog
        val ownResume = resume == null && withContext(Dispatchers.IO) { runCatching { ResumeHook.owner?.ownsResume(mw.location) }.getOrNull() } == true
        val start: Long
        if (resume != null) {
            start = resume.positionMs
        } else if (ownResume) {
            start = if (forceRestart) 0L else getStartTime(mw)
            if (forceRestart) savedTime = 0L
        } else {
            start = if (forceRestart
                || audioResumeStatus == ResumeStatus.NEVER) 0L else getStartTime(mw)
            // If we explicitly restart or NEVER resume is set, ensure any leftover savedTime is cleared
            if (start == 0L && (forceRestart || audioResumeStatus == ResumeStatus.NEVER)) savedTime = 0L
            if (!forceResume && audioResumeStatus == ResumeStatus.ASK && start > 0 && isAppStarted()) {
                val confirmation = WaitConfirmation(mw.title, index, flags)
                waitForConfirmationAudio.postValue(confirmation)
                return
            }
        }
        // Nağmedar (S-1302): a tracker module plays on this device alone: passed over while casting, and said
        val castItem = castItemOf(mw.uri)
        if (player.hasRenderer && castItem != null && CastHandover.skippedWhileCasting(castItem)) {
            service.showToast(ctx.getString(R.string.nagmedar_cast_tracker_skipped, mw.title), Toast.LENGTH_LONG)
            if (++castSkips < mediaList.size()) skipMedia() else stop()
            return
        }
        castSkips = 0
        // Nağmedar (S-901): the local music library plays through its own engine when it takes the item
        if (engines.prepareFor(mw.toEngineMedia()) === musicEngine && musicEngine.startPlayback(mw, mediaplayerEventListener, start)) {
            if (resume?.paused == true) musicEngine.pause()
            if (browserAudioActive) musicEngine.setVolume(0)
            newMedia = true
            determinePrevAndNextIndices()
            service.onNewPlayback()
            return
        }
        // the engine could not take it: libVLC does, as for everything else
        engines.prepareFor(EngineMedia(uri.toString(), isAudio = false, isLocal = false))
        // S-808: a CUE sheet's track is a part of its file: libVLC plays the file between the part's times
        val cuePart = if (CueUri.isTrack(mw.uri)) withContext(Dispatchers.IO) { CueSheets.track(ctx, mw.uri) } else null
        //todo restore position as well when we move to VLC 4.0
        val media = mediaFactory.getFromUri(VLCInstance.getInstance(service), if (cuePart != null) CueUri.file(uri) else uri)
        //fixme workaround to prevent the issue described in https://code.videolan.org/videolan/vlc-android/-/issues/2106
        if (shouldDisableCookieForwarding) {
            shouldDisableCookieForwarding = false
            media.addOption(":no-http-forward-cookies")
        }
        settings.getString(HTTP_USER_AGENT, null)?.let {
             media.addOption(":http-user-agent=$it")
        }
        //todo in VLC 4.0, this should be done by using libvlc_media_player_set_time instead of start-time
        if (cuePart != null) {
            val from = cuePart.from.toDouble() / CueSheet.FRAMES_PER_SECOND
            media.addOption(":start-time=${"%.3f".format(Locale.ROOT, from + start / 1000.0)}")
            cuePart.to?.let { media.addOption(":stop-time=${"%.3f".format(Locale.ROOT, it.toDouble() / CueSheet.FRAMES_PER_SECOND)}") }
        } else if (resume != null) {
            // S-1302: a handover goes on to the millisecond
            media.addOption(":start-time=${"%.3f".format(Locale.ROOT, start / 1000.0)}")
        } else {
            media.addOption(":start-time=${start/1000L}")
        }
        // Nağmedar (S-1302): a Chromecast gets the sound alone (a cover would be sent as a film, and a film plays as audio)
        media.addOption(":no-sout-chromecast-video")
        // S-1302: a track handed over while paused stays paused
        val resumePaused = if (resume?.paused == true) MediaWrapper.MEDIA_PAUSED else 0
        VLCOptions.setMediaOptions(media, ctx, flags or mw.flags or resumePaused, PlaybackService.hasRenderer())
        // Android 17: a server, a radio or a feed on the local network is reached only with the local network permission
        LocalNetwork.opening(ctx, uri.toString())
        // Nağmedar (S-1301): a saved network server's sign-in, as libVLC's options take it, never in the address
        NetworkMediaHook.options?.let { hook -> withContext(Dispatchers.IO) { runCatching { hook.optionsFor(uri) }.getOrDefault(emptyList()) } }
            ?.forEach { media.addOption(it) }
        media.setEventListener(this@PlaylistManager)
        // 1.6.0: another item took the music engine while this one was made ready: libVLC does not play under it
        if (engine !== player) return media.release()
        player.startPlayback(media, mediaplayerEventListener, start)
        player.setSlaves(media, mw)
        if (browserAudioActive) player.setVolume(0)
        newMedia = true
        determinePrevAndNextIndices()
        service.onNewPlayback()
    }

    private fun skipMedia() {
        if (currentIndex != nextIndex) next()
        else stop()
    }

    fun onServiceDestroyed() {
        player.release()
        musicEngine.release()
    }

    fun setBrowserAudio(enable: Boolean) {
        if (browserAudioActive == enable) return
        browserAudioActive = enable
        if (enable) {
            preBrowserVolume = engine.getVolume()
            engine.setVolume(0)
        } else {
            engine.setVolume(if (preBrowserVolume >= 0) preBrowserVolume else 100)
            preBrowserVolume = -1
        }
    }

    fun hasPrevious() = prevIndex != -1

    fun hasNext() = nextIndex != -1

    /** Nağmedar 1.6.0: what follows is what plays, again (a queue of one that repeats). */
    fun nextIsCurrent() = nextIndex != -1 && nextIndex == currentIndex

    @MainThread
    override fun onItemAdded(index: Int, mrl: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, "CustomMediaListItemAdded")
        if (currentIndex >= index && !expanding) ++currentIndex
        addUpdateActor.trySend(Unit)
    }

    @OptIn(ObsoleteCoroutinesApi::class)
    private val addUpdateActor = actor<Unit>(capacity = Channel.CONFLATED) {
        for (update in channel) {
            determinePrevAndNextIndices()
            executeUpdate()
            saveMediaList()
        }
    }

    @MainThread
    override fun onItemRemoved(index: Int, mrl: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, "CustomMediaListItemDeleted")
        val currentRemoved = currentIndex == index
        if (currentIndex >= index && !expanding) --currentIndex
        launch {
            determinePrevAndNextIndices()
            if (currentRemoved && !expanding) {
                when {
                    nextIndex != -1 -> next()
                    currentIndex != -1 -> playIndex(currentIndex, 0)
                    else -> stop()
                }
            }
            executeUpdate()
            saveMediaList()
        }
    }

    private fun executeUpdate() {
        service.executeUpdate(true)
    }

    fun saveMediaMeta(end:Boolean = false) = launch(start = CoroutineStart.UNDISPATCHED) outerLaunch@ {
        if (endReachedFor != null && endReachedFor == getCurrentMedia()?.uri.toString() && !end) return@outerLaunch
        val titleIdx = player.getTitleIdx()
        val currentMedia = getCurrentMedia() ?: return@outerLaunch
        if (currentMedia.uri.scheme.isSchemeFD()) return@outerLaunch
        if (Settings.getInstance(AppContextProvider.appContext).getBoolean(KEY_INCOGNITO, false)) return@outerLaunch
        //Save progress
        val time = if (engine === player) player.mediaplayer.time else engine.getCurrentTime()
        val length = engine.getLength()
        launch(Dispatchers.IO) innerLaunch@ {
            val media = if (entryUrl != null) medialibrary.getMedia(entryUrl) else medialibrary.findMedia(currentMedia) ?: return@innerLaunch
            if (showAudioPlayer.value != true) BaseBrowserFragment.needRefresh.postValue(true)
            if (media.id == 0L) return@innerLaunch
            if (titleIdx > 0) media.setLongMeta(MediaWrapper.META_TITLE, titleIdx.toLong())
            //checks if the [MediaPlayer] has not been reset in the meantime to prevent saving 0
            if (time != 0L || engine.isPlaying())
                if (media.type == MediaWrapper.TYPE_VIDEO || media.isPodcast) {
                    if (length == 0L) {
                        media.time = -1L
                        media.position = player.lastPosition
                        medialibrary.setLastPosition(media.id, if (end) 1F else media.position)
                    } else {
                        //todo verify that this info is persisted in DB
                        if (media.length <= 0 && length > 0) media.length = length
                        try {
                            when (medialibrary.setLastTime(media.id, if (end) length else time)) {
                                Medialibrary.ML_SET_TIME_ERROR -> {
                                }
                                Medialibrary.ML_SET_TIME_END, Medialibrary.ML_SET_TIME_BEGIN -> media.time = 0
                                Medialibrary.ML_SET_TIME_AS_IS -> {
                                    media.time = time
                                    // the Medialibrary sometimes doesn't have the media's length,
                                    // and won't know that the file has ended. This forces the ML
                                    // to mark the file as finished and reset it's time
                                    if (time == length) {
                                        medialibrary.setLastTime(media.id, 0)
                                        media.seen = 1L
                                        media.playCount += 1
                                        media.time = 0
                                    }
                                }
                            }
                        } catch (e: NullPointerException) {
                            VLCCrashHandler.saveLog(e, "NullPointerException in PlaylistManager saveMediaMeta")
                        }
                    }
                }
            if (media.type != MediaWrapper.TYPE_VIDEO && !media.isPodcast) skipMediaUpdateRefresh = true

        }
    }

    fun setAudioDelay(delay: Long) {
        if (!player.setAudioDelay(delay)) return
        val media = getCurrentMedia() ?: return
        if (media.id != 0L && settings.getBoolean(KEY_SAVE_INDIVIDUAL_AUDIO_DELAY, true)) {
            launch(Dispatchers.IO) { media.setLongMeta(MediaWrapper.META_AUDIODELAY, player.getAudioDelay()) }
        }
    }

    private fun loadMediaMeta(media: MediaWrapper) {
        restoreSpeed(media)
    }

    /**
     * Restore the playback speed of the current media.
     *
     * @param media
     */
    fun restoreSpeed(media: MediaWrapper) {
        val incognitoMode = settings.getBoolean(KEY_INCOGNITO, false)
        val playbackSpeedModeAll = settings.getBoolean(KEY_PLAYBACK_SPEED_AUDIO_GLOBAL, false)
        val playbackRate = when {
            incognitoMode && playbackSpeedModeAll -> settings.getFloat(KEY_INCOGNITO_PLAYBACK_SPEED_AUDIO_GLOBAL_VALUE, 1.0f)
            //restore all
            playbackSpeedModeAll -> settings.getFloat(KEY_PLAYBACK_SPEED_AUDIO_GLOBAL_VALUE, 1.0f)
            incognitoMode -> 1F
            //restore one
            else -> try {
                media.getMetaString(MediaWrapper.META_SPEED).toFloat()
            } catch (e: Exception) {
                1F
            }
        }
        engine.setRate(playbackRate, false)
    }

    /**
     * 1.0.3: counts the calls of [saveCurrentMedia] that saved something (under its lock): the kept cover's path, looked
     * for on a worker thread, is written only while nothing was saved after it.
     */
    private var resumeThumbTurn = 0

    @Synchronized
    fun saveCurrentMedia(forceVideo:Boolean = false) {
        if (settings.getBoolean(KEY_INCOGNITO, false)) return
        val media = getCurrentMedia() ?: return
        val turn = ++resumeThumbTurn
        val isAudio = isAudioList() || forceVideo
        settings.putSingle(KEY_CURRENT_MEDIA_IS_AUDIO, isAudio)

        if (media.uri.scheme.isSchemeFD()) {
            if (isAudio) {
                settings.putSingle(KEY_CURRENT_AUDIO_RESUME_TITLE, "")
                settings.putSingle(KEY_CURRENT_AUDIO_RESUME_ARTIST, "")
                settings.putSingle(KEY_CURRENT_AUDIO_RESUME_THUMB, "")
            }
            return
        }
        val saveAudioPlayQueue = settings.getBoolean(AUDIO_RESUME_PLAYBACK, true)
        val saveVideoPlayQueue = settings.getBoolean(VIDEO_RESUME_PLAYBACK, true)
        if (!isAudio && saveVideoPlayQueue) {
            settings.putSingle(KEY_CURRENT_MEDIA_RESUME, media.location)
            // a list with a film in it plays as audio too
            settings.putSingle(KEY_CURRENT_AUDIO_RESUME_TITLE, media.title ?: "")
            settings.putSingle(KEY_CURRENT_AUDIO_RESUME_ARTIST, media.artistName ?: "")
            settings.putSingle(KEY_CURRENT_AUDIO_RESUME_THUMB, media.artworkURL ?: "")
            settings.putSingle(KEY_CURRENT_MEDIA, media.location)
        }
        if (isAudio && saveAudioPlayQueue) {
            settings.putSingle(KEY_CURRENT_MEDIA_RESUME, media.location)
            settings.putSingle(KEY_CURRENT_AUDIO, media.location)
            settings.putSingle(KEY_CURRENT_AUDIO_RESUME_TITLE, media.title ?: "")
            settings.putSingle(KEY_CURRENT_AUDIO_RESUME_ARTIST, media.artistName ?: "")
            // S-1009: the widget shows Nağmedar's album cover when the service is gone too. 1.0.3: whether a cover is
            // kept is a look at files, and a pause is saved on the main thread: a track without a cover, paused more
            // than a minute after it was last asked about, read the disk there. A worker thread looks and writes the
            // path, unless something was saved after this call (outliving the service, which may go right after)
            val art = media.artworkURL ?: ""
            AppScope.launch(Dispatchers.IO) {
                val thumb = CoverHook.file(media)?.path ?: art
                synchronized(this@PlaylistManager) {
                    if (resumeThumbTurn == turn) settings.putSingle(KEY_CURRENT_AUDIO_RESUME_THUMB, thumb)
                }
            }
        }
    }

    suspend fun saveMediaList(forceVideo:Boolean = false) {
        if (settings.getBoolean(KEY_INCOGNITO, false)) return
        val currentMedia = getCurrentMedia() ?: return
        if (currentMedia.uri.scheme.isSchemeFD()) return
        val locations = StringBuilder()
        val isAudio = isAudioList() || forceVideo
        withContext(Dispatchers.Default) {
            val list = mediaList.copy.takeIf { it.isNotEmpty() } ?: return@withContext
            for (mw in list) locations.append(" ").append(mw.uri.toString())
            //We save a concatenated String because putStringSet is APIv11.
            if (isAudio) {
                if (settings.getBoolean(AUDIO_RESUME_PLAYBACK, true)) {
                    settings.putSingle(KEY_MEDIA_LAST_PLAYLIST_RESUME, locations.toString().trim())
                    settings.putSingle(KEY_AUDIO_LAST_PLAYLIST, locations.toString().trim())
                }
            } else {
                if (settings.getBoolean(VIDEO_RESUME_PLAYBACK, true)) {
                    settings.putSingle(KEY_MEDIA_LAST_PLAYLIST_RESUME, locations.toString().trim())
                    settings.putSingle(KEY_MEDIA_LAST_PLAYLIST, locations.toString().trim())
                }
            }
        }
    }

    override fun onItemMoved(indexBefore: Int, indexAfter: Int, mrl: String) {
        if (BuildConfig.DEBUG) Log.i(TAG, "CustomMediaListItemMoved")
        when (currentIndex) {
            indexBefore -> {
                currentIndex = indexAfter
                if (indexAfter > indexBefore)
                    --currentIndex
            }
            in indexAfter until indexBefore -> ++currentIndex
            in (indexBefore + 1) until indexAfter -> --currentIndex
        }

        // If we are in random mode, we completely reset the stored previous track
        // as their indices changed.
        previous.clear()
        addUpdateActor.trySend(Unit)
    }

    private suspend fun determinePrevAndNextIndices(expand: Boolean = false) {
        val media = getCurrentMedia()
        if (expand && media !== null) {
            expanding = true
            nextIndex = expand(media.type == MediaWrapper.TYPE_STREAM, media.hasFlag(MediaWrapper.MEDIA_NO_PARSE))
            expanding = false
        } else {
            nextIndex = -1
        }
        prevIndex = -1

        if (nextIndex == -1) {
            // No subitems; play the next item.
            val size = mediaList.size()
            shuffling = shuffling and (size > 2)

            if (shuffling) {
                if (!previous.isEmpty()) {
                    prevIndex = previous.peek()
                    while (!isValidPosition(prevIndex)) {
                        previous.removeAt(previous.size - 1)
                        if (previous.isEmpty()) {
                            prevIndex = -1
                            break
                        }
                        prevIndex = previous.peek()
                    }
                }
                // If we've played all songs already in shuffle, then either
                // reshuffle or stop (depending on RepeatType).
                if (previous.size + 1 == size) {
                    if (repeating.value == PlaybackStateCompat.REPEAT_MODE_NONE) {
                        nextIndex = -1
                        syncEngineNext()
                        return
                    } else {
                        previous.clear()
                    }
                }
                // Find a new index not in previous.
                do {
                    nextIndex = random.nextInt(size)
                } while (nextIndex == currentIndex || previous.contains(nextIndex))
            } else {
                // normal playback
                if (currentIndex > 0) prevIndex = currentIndex - 1
                nextIndex = when {
                    currentIndex + 1 < size -> currentIndex + 1
                    repeating.value == PlaybackStateCompat.REPEAT_MODE_NONE -> -1
                    else -> 0
                }
            }
        }
        syncEngineNext()
    }

    fun previousTotalTime(): Long {
        val index = currentIndex
        val copy = mediaList.copy
        return when {
            copy.size == 0 || index < 0 -> {
                0
            }
            shuffling -> {
                copy.asSequence()
                        .filterIndexed { prevIndex, _ -> previous.contains(prevIndex) }
                        .map { it.length }
                        .sum()
            }
            else -> {
                copy.asSequence()
                        .take(index)
                        .map { it.length }
                        .sum()
            }
        }
    }

    /**
     * Expand the current media.
     * @return the index of the media was expanded, and -1 if no media was expanded
     */
    @MainThread
    private suspend fun expand(updateHistory: Boolean, skipNextParsing:Boolean = false): Int {
        entryUrl = null
        expansion = null
        if (BuildConfig.BETA) Log.d(TAG, "expand with values: ", Exception("Call stack"))
        val index = currentIndex
        val expandedMedia = getCurrentMedia()
        val stream = expandedMedia?.type == MediaWrapper.TYPE_STREAM
        val ml = player.expand()
        var ret = -1

        if (ml != null && ml.count > 0) {
            val mrl = if (updateHistory) expandedMedia?.location else null
            val children = HashSet<String>()
            mediaList.removeEventListener(this)
            mediaList.remove(index)
            for (i in 0 until ml.count) {
                val child = ml.getMediaAt(i)
                //fixme workaround to prevent the issue described in https://code.videolan.org/videolan/vlc-android/-/issues/2106
                if (isSchemeHttpOrHttps(child.uri.scheme) && child.uri.authority?.endsWith(".youtube.com") == true) {
                    shouldDisableCookieForwarding = true
                }
                if (!skipNextParsing)
                    withContext(Dispatchers.IO) { child.parse() }
                children.add(child.uri.toString())
                if (BuildConfig.BETA)  Log.d(TAG, "inserting: ${child.uri}")
                mediaList.insert(index + i, MLServiceLocator.getAbstractMediaWrapper(child).apply {
                    if (skipNextParsing)
                        addFlags(MediaWrapper.MEDIA_NO_PARSE)
                })
                child.release()
            }
            mediaList.addEventListener(this)
            if (stream && expandedMedia != null) expansion = Expansion(expandedMedia.location, children)
            addUpdateActor.trySend(Unit)
            service.onMediaListChanged()
            if (mrl !== null && ml.count == 1) {
                getCurrentMedia()?.apply {
                    AppScope.launch(Dispatchers.IO) {
                        if (stream) {
                            type = MediaWrapper.TYPE_STREAM
                            entryUrl = mrl
                            medialibrary.getMedia(mrl)?.run { if (id > 0) medialibrary.removeExternalMedia(id) }
                        } else if (!uri.scheme.isSchemeFD()) {
                            medialibrary.addToHistory(mrl, title)
                        }
                    }
                }
            }
            ret = index
        }
        ml?.release()
        return ret
    }

    fun getCurrentMedia() = mediaList.getMedia(currentIndex)

    fun getPrevMedia() = if (isValidPosition(prevIndex)) mediaList.getMedia(prevIndex) else null

    fun getNextMedia() = if (isValidPosition(nextIndex)) mediaList.getMedia(nextIndex) else null

    fun getMedia(position: Int) = mediaList.getMedia(position)

    private fun getStartTime(mw: MediaWrapper) : Long {
        val start = when {
            mw.hasFlag(MediaWrapper.MEDIA_FROM_START) -> {
                mw.removeFlags(MediaWrapper.MEDIA_FROM_START)
                0L
            }
            mw.time <= 0L -> when {
                savedTime > 0L -> savedTime
                else -> 0L
            }
            else -> mw.time
        }
        savedTime = 0L
        return start
    }

    @Synchronized
    private fun savePosition(reset: Boolean = false, video: Boolean = false) {
        if (settings.getBoolean(KEY_INCOGNITO, false)) return
        if (!hasMedia()) return
        settings.edit {
            val audio = !video && isAudioList()
            putBoolean(if (audio) AUDIO_SHUFFLING else MEDIA_SHUFFLING, shuffling)
            putInt(if (audio) POSITION_IN_AUDIO_LIST else POSITION_IN_MEDIA_LIST, if (reset) 0 else currentIndex)
            putLong(if (audio) POSITION_IN_SONG else POSITION_IN_MEDIA, if (reset) 0L else engine.getCurrentTime())
            if (!audio) {
                putFloat(VIDEO_SPEED, engine.getRate())
            }
            //we reached the end. The next proposed media should be the first of the list
            if (reset) {
                val media = getMediaList()[0]
                if(audio && settings.getBoolean(AUDIO_RESUME_PLAYBACK, true)) putString(KEY_CURRENT_AUDIO, media.location)
            }
        }
    }

    /**
     * Append to the current existing playlist
     */
    @MainThread
    suspend fun append(list: List<MediaWrapper>, index: Int = 0) {
        if (BuildConfig.BETA) Log.d(TAG, "append with values: ", Exception("Call stack"))
        if (!hasCurrentMedia()) {
            launch { load(list, index, mlUpdate = true) }
            return
        }
        val newList = withContext(Dispatchers.IO) { list.updateWithMLMeta() }
        mediaList.removeEventListener(this)
        for (media in newList) mediaList.add(media)
        if (BuildConfig.BETA) newList.forEach {
            try {
                Log.d(TAG, "Media location: ${it.uri}")
            } catch (e: NullPointerException) {
                Log.d(TAG, "Media crash", e)
            }
        }
        mediaList.addEventListener(this)
        addUpdateActor.trySend(Unit)
        if (settings.getBoolean(KEY_AUDIO_FORCE_SHUFFLE, false) && getCurrentMedia()?.type == MediaWrapper.TYPE_AUDIO  && !shuffling && canShuffle()) shuffle()
    }

    /**
     * Insert into the current existing playlist
     */

    @MainThread
    fun insertNext(list: List<MediaWrapper>) {
        if (BuildConfig.BETA) Log.d(TAG, "insertNext with values: ", Exception("Call stack"))
        if (BuildConfig.BETA) list.forEach { Log.d(TAG, "Media location: ${it.uri}") }
        if (!hasCurrentMedia()) {
            launch { load(list, 0) }
            return
        }
        val startIndex = currentIndex + 1
        for ((index, mw) in list.withIndex()) mediaList.insert(startIndex + index, mw)
    }

    /**
     * Move an item inside the playlist.
     */
    @MainThread
    fun moveItem(positionStart: Int, positionEnd: Int) = mediaList.move(positionStart, positionEnd)

    @MainThread
    fun insertItem(position: Int, mw: MediaWrapper) {
        if (BuildConfig.BETA) Log.d(TAG, "insertItem with values: ", Exception("Call stack"))
        if (BuildConfig.BETA) Log.d(TAG, "Media location: ${mw.uri}")
        mediaList.insert(position, mw)
    }


    @MainThread
    fun remove(position: Int) = mediaList.remove(position)

    @MainThread
    fun removeLocation(location: String) = mediaList.remove(location)

    fun getMediaListSize()= mediaList.size()

    fun getMediaList(): List<MediaWrapper> = mediaList.copy

    fun setABRepeatValue(media: MediaWrapper?, time: Long) {
        val value = abRepeat.value ?: ABRepeat()
        when {
            value.start == -1L -> {
                value.start = time
            }
            value.start > time && time > -1 -> {
                value.stop = value.start
                value.start = time
            }
            else -> {
                value.stop = time
            }
        }
        if (settings.getBoolean(PLAYBACK_HISTORY, true)) {
            media?.setLongMeta(MediaWrapper.META_AB_REPEAT_START, value.start)
            media?.setLongMeta(MediaWrapper.META_AB_REPEAT_STOP, value.stop)
        }
        abRepeat.value = value
    }

    fun resetABRepeatValues(media: MediaWrapper?) {
        abRepeat.value = ABRepeat()
        media?.setLongMeta(MediaWrapper.META_AB_REPEAT_START, 0L)
        media?.setLongMeta(MediaWrapper.META_AB_REPEAT_STOP, 0L)
    }

    fun toggleABRepeat() {
        abRepeatOn.value = !abRepeatOn.value!!
        if (abRepeatOn.value == false) {
            abRepeat.value = ABRepeat()
        }
    }

    fun clearABRepeat() {
        abRepeat.value = abRepeat.value?.apply {
            start = -1L
            stop = -1L
        }
        abRepeatOn.value = false
    }

    override fun onEvent(event: IMedia.Event) {
        var update = true
        when (event.type) {
            IMedia.Event.MetaChanged -> {
                /* Update Meta if file is already parsed */
                if (parsed && player.updateCurrentMeta(event.metaId, getCurrentMedia())) service.onMediaListChanged()
                if (BuildConfig.DEBUG) Log.i(TAG, "Media.Event.MetaChanged: " + event.metaId)
            }
            IMedia.Event.ParsedChanged -> {
                if (BuildConfig.DEBUG) Log.i(TAG, "Media.Event.ParsedChanged")
                player.updateCurrentMeta(-1, getCurrentMedia())
                parsed = true
            }
            else -> update = false
        }
        if (update) {
            service.onMediaEvent(event)
            if (parsed) {
                service.notifyTrackChanged()
                service.showNotification()
            }
        }
    }

    private val mediaplayerEventListener = object : MediaPlayerEventListener {
        private var lastTimeMetaSaved = 0L

        override suspend fun onEvent(event: MediaPlayer.Event) {
            if (event.type == MediaPlayer.Event.Playing || event.type == MediaPlayer.Event.LengthChanged) opening = false
            // Nağmedar: the play and pause buttons of every surface follow the engine, either one
            when (event.type) {
                MediaPlayer.Event.Playing -> enginePlaying.value = true
                MediaPlayer.Event.Paused, MediaPlayer.Event.Stopped -> enginePlaying.value = engine.isPlaying()
            }
            // Nağmedar: a stream that dropped before its end is opened again where it was, not taken as ended
            if ((event.type == MediaPlayer.Event.EndReached || event.type == MediaPlayer.Event.EncounteredError) &&
                droppedStream(error = event.type == MediaPlayer.Event.EncounteredError)) return
            when (event.type) {
                MediaPlayer.Event.Playing -> {
                    val mw = withContext(Dispatchers.IO) {
                        getCurrentMedia()?.let {
                            medialibrary.findMedia(it).apply {
                                if (type == -1) type = it.type
                            }
                        }
                    } ?: return
                    if (newMedia) {
                        loadMediaMeta(mw)
                        mw.length = engine.getLength()
                        saveMediaList()
                        savePosition()
                        saveCurrentMedia()
                        newMedia = false
                        showAudioPlayer.value = true
                        savePlaycount(mw)
                        if (mw.title == mw.fileName || (mw.type == MediaWrapper.TYPE_STREAM && (mw.title != player.mediaplayer.media?.getMeta(IMedia.Meta.Title, true) || mw.artistName != player.mediaplayer.media?.getMeta(IMedia.Meta.Artist, true)))) {
                            // used for initial metadata update. We avoid the metadata load when the initial MediaPlayer.Event.ESSelected is sent to avoid race conditions
                            refreshTrackMeta(mw)
                        }
                    }
                    playingState.value = true
                }
                MediaPlayer.Event.EndReached -> {
                    clearABRepeat()
                    getCurrentMedia()?.addFlags(MediaWrapper.MEDIA_FROM_START)
                    if (currentIndex != nextIndex) {
                        endReachedFor = getCurrentMedia()?.uri.toString()
                        saveMediaMeta(true)
                        if (nextIndex == -1) savePosition(reset = true)
                    }
                    if (stopAfter == currentIndex) {
                        if (BuildConfig.DEBUG) Log.d("AUDIO_STOP_AFTER", "reset")
                        stopAfter = -1
                        stop()
                    } else {
                        determinePrevAndNextIndices(true)
                        next()
                    }
                }
                MediaPlayer.Event.EncounteredError -> {
                    val location = try {
                        getCurrentMedia()?.location
                    } catch (e: NullPointerException) {
                        null
                    }
                    Log.w(TAG, "Invalid location $location")

                    service.showToast(if (location != null && location.toUri().scheme == "missing") service.getString(R.string.missing_location) else service.getString(R.string.invalid_location, location
                            ?: ""), Toast.LENGTH_SHORT, true)
                    if (location != null) PlaybackService.lastError.postValue(location)
                    if (currentIndex != nextIndex) next() else stop()
                }
                MediaPlayer.Event.TimeChanged -> {
                    abRepeat.value?.let {
                        if (it.stop != -1L && engine.getCurrentTime() > it.stop) service.setTime(it.start, false)
                        if (engine.getCurrentTime() < it.start) service.setTime(it.start, false)
                    }
                    if (engine.getCurrentTime() % 10 == 0L) savePosition()
                    val now = System.currentTimeMillis()
                    if (now - lastTimeMetaSaved > 5000L){
                        lastTimeMetaSaved = now
                        saveMediaMeta()
                    }
                }
                MediaPlayer.Event.SeekableChanged -> {
                    if (event.seekable)
                        getCurrentMedia()?.let { media ->
                            restoreSpeed(media)
                        }
                }
                MediaPlayer.Event.ESSelected -> {
                    getCurrentMedia()?.let { media ->
                        if (engine.isPlaying()) {
                            if (media.type == MediaWrapper.TYPE_STREAM && (media.title != player.mediaplayer.media?.getMeta(IMedia.Meta.Title, true) || media.artistName != player.mediaplayer.media?.getMeta(IMedia.Meta.Artist, true))) {
                                refreshTrackMeta(media)
                            }
                        }
                    }
                }
            }
            service.onMediaPlayerEvent(event)
        }
    }

    /**
     * Nağmedar: libVLC ended or failed on the current item: said ([ResumeHook.halted]); true when the guard of
     * streams that drop ([ResumeHook.dropout]) takes it over, to open the item again where it was.
     */
    private fun droppedStream(error: Boolean): Boolean {
        val location = runCatching { getCurrentMedia()?.location }.getOrNull() ?: return false
        ResumeHook.halted(location)
        if (engine !== player) return false
        // after an error libVLC's state and place are reset (stopped, at 0): what they were before it. Paused when it
        // dropped (by the listener, by the audio focus), it opens paused: it never plays by itself
        val before = if (error) player.beforeError else PlayerPlace(player.isPaused(), player.getCurrentTime(), player.getLength())
        val taken = dropoutHold.dropped(location, before, error)
        if (taken && dropoutHold.pending) {
            if (error) player.updateProgress(before.timeMs, before.lengthMs)
            // one state while it waits, as it was: every "is it playing?" (a call, headphones, the sleep timer) sees it
            setDropoutState(if (dropoutHold.paused) PlaybackStateCompat.STATE_PAUSED else PlaybackStateCompat.STATE_PLAYING)
        }
        return taken
    }

    /**
     * Nağmedar: libVLC's statistics of the current item (`--stats`: bytes read, audio buffers played), which tell a
     * stalled stream from one whose time stands still while it sounds ([DropoutGuard]); null when libVLC does not have it.
     */
    @MainThread
    fun currentStats(): IMedia.Stats? {
        if (engine !== player || player.mediaplayer.isReleased) return null
        val media = player.mediaplayer.media ?: return null
        return try {
            media.stats
        } finally {
            // the player's media comes retained
            media.release()
        }
    }

    /**
     * Nağmedar: libVLC plays the current item's stream with nothing coming (a stall, [DropoutGuard]): it is stopped on
     * it, the queue as it is, for the guard to open it again ([reopenCurrent]); libVLC says its stop as an end, which
     * the guard takes over. False, and nothing done, when libVLC does not have the item.
     */
    @MainThread
    fun dropStalled(): Boolean {
        if (engine !== player || getCurrentMedia() == null || player.mediaplayer.isReleased || !player.mediaplayer.hasMedia()) return false
        player.mediaplayer.stop()
        return true
    }

    /**
     * Nağmedar: the current item opened again at [positionMs], the queue as it is, to the millisecond as a handover
     * (S-1302) is: a stream that dropped goes on where it was ([DropoutGuard]). Its place is [positionMs] from now on,
     * not the dropped stream's. False with nothing to open; true, and nothing done, when libVLC plays it again already
     * (the listener pressed play meanwhile).
     */
    @MainThread
    fun reopenCurrent(positionMs: Long): Boolean {
        val media = getCurrentMedia() ?: return false
        if (engine !== player) return false
        if (!player.mediaplayer.isReleased && player.mediaplayer.isPlaying) return true
        val at = positionMs.coerceAtLeast(0L)
        player.updateProgress(newTime = at)
        castResume = CastResume(currentIndex, media.uri, at, paused = dropoutHold.opening())
        launch { playIndex(currentIndex) }
        return true
    }

    /** Nağmedar: whether libVLC's stream dropped and waits to be opened again ([DropoutHold]): nothing plays. */
    private fun reopenPending(): Boolean =
        engine === player && dropoutHold.pending && !player.mediaplayer.isReleased && !player.mediaplayer.isPlaying

    /**
     * Nağmedar: the guard changed what waits ([DropoutGuard]): an opening given up while paused stays paused, the
     * service out of the foreground and the Wi-Fi asleep.
     */
    @MainThread
    fun dropoutChanged() {
        if (reopenPending()) setDropoutState(if (dropoutHold.paused) PlaybackStateCompat.STATE_PAUSED else PlaybackStateCompat.STATE_PLAYING)
        else service.updateWifiLock()
    }

    /** Nağmedar: the buttons, the notification and the session say [state] while the stream waits to be opened again. */
    private fun setDropoutState(state: Int) {
        PlayerController.playbackState = state
        enginePlaying.value = state == PlaybackStateCompat.STATE_PLAYING
        service.executeUpdate(true)
        service.showNotification()
        service.updateWifiLock()
    }

    /**
     * Refresh the track meta as the title and then updates the player
     * Useful for web radios changing the metadata during playback
     * @param mw: The [MediaWrapper] to be updated
     */
    private fun refreshTrackMeta(mw: MediaWrapper) {
        if (engine !== player) {
            // S-1009: libVLC's media is another item's while the music engine plays: the file's own tags
            if (mw.title == mw.fileName) readEngineTrackTags(mw)
            return
        }
        mw.updateMeta(player.mediaplayer)
        service.onMediaListChanged()
        service.showNotification()
    }

    /** S-1009: the title and artist of a music engine's track the medialibrary has no tags of, from the file's own. */
    private fun readEngineTrackTags(mw: MediaWrapper) {
        val uri = mw.uri ?: return
        launch {
            val (title, artist) = withContext(Dispatchers.IO) {
                FileTags.tag(ctx, uri, "TITLE")?.trim() to FileTags.tag(ctx, uri, "ARTIST")?.trim()
            }
            if (title.isNullOrEmpty() && artist.isNullOrEmpty()) return@launch
            if (!title.isNullOrEmpty()) mw.title = title
            if (!artist.isNullOrEmpty()) mw.setArtist(artist)
            service.onMediaListChanged()
            service.showNotification()
        }
    }

    private suspend fun savePlaycount(mw: MediaWrapper) {
        if (Settings.getInstance(AppContextProvider.appContext).getBoolean(KEY_INCOGNITO, false)) return
        var currentMedia = mw
        // S-808: a CUE sheet's track is not a file of its own: the medialibrary is not given it
        if (settings.getBoolean(PLAYBACK_HISTORY, true) && !mw.uri.scheme.isSchemeFD() && !CueUri.isTrack(mw.uri)) withContext(Dispatchers.IO) {
            var id = mw.id
            if (id == 0L) {
                var internalMedia = medialibrary.findMedia(mw)
                if (internalMedia != null && internalMedia.id != 0L) {
                    id = internalMedia.id
                } else {
                    internalMedia = if (mw.type == MediaWrapper.TYPE_STREAM || isSchemeStreaming(mw.uri.scheme)) {
                        medialibrary.addStream(entryUrl ?: mw.uri.toString(), mw.title)
                    } else {
                        medialibrary.addMedia(mw.uri.toString(), mw.length)
                    }
                    if (internalMedia != null) {
                        currentMedia = internalMedia
                        id = internalMedia.id
                        getCurrentMedia()?.let { currentMedia -> if (internalMedia.title != currentMedia.title) internalMedia.rename(currentMedia.title) }
                    }
                }
            }
            /*
             * Because progress isn't saved for non podcast audio (ie. saveMediaMeta), it is
             * necessary to mark the media as played to add them to history and increment their
             * playcount.
             */
            if (id != 0L && currentMedia.type != MediaWrapper.TYPE_VIDEO && !currentMedia.isPodcast) {
                currentMedia.markAsPlayed()
            }
        }
    }

    internal fun isAudioList() = mediaList.isAudioList
}

class ABRepeat(var start: Long = -1L, var stop: Long = -1L)
class WaitConfirmation(val title: String, val index: Int, val flags: Int, var used: Boolean = false)
enum class ResumeStatus {
    ALWAYS, ASK, NEVER
}
