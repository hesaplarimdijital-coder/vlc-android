package app.nagmedar.ui.podcast

import android.content.Context
import android.net.Uri
import app.nagmedar.data.NagmedarDatabase
import app.nagmedar.data.PodcastDao
import app.nagmedar.data.PodcastEpisode
import app.nagmedar.playback.PlaybackEngine
import app.nagmedar.ui.playback.PlaybackRules
import app.nagmedar.ui.auto.CarIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.videolan.tools.AppScope
import org.videolan.vlc.PlaybackService
import org.videolan.vlc.media.PlaybackObserver
import org.videolan.vlc.media.ResumeHook
import org.videolan.vlc.media.VolumeRestorer
import org.videolan.vlc.media.ResumeOwner

/**
 * S-1104: what the playback service plays, followed for as long as it lives, whatever started it: when it is a podcast
 * episode (by its address, the enclosure's or the downloaded file's), the show's speed is set, the intro skipped, the
 * place kept every few seconds and when it pauses or stops, the episode marked played at its end, and the next one started
 * when the show's outro begins, and the show's volume boost applied for as long as its episode plays. The rules are
 * [EpisodeTracker]'s; this looks, asks Room, and does what it says. A stream that drops before its end is opened again
 * where it was, a live stream (radio) connected to again, and one that stalls taken as dropped ([DropoutRecovery]).
 * A look a second while it plays, every few seconds while it does not.
 */
class PodcastPlaybackObserver : PlaybackObserver {
    private var job: Job? = null
    private var dao: PodcastDao? = null
    private val tracker = EpisodeTracker()
    private var recovery: DropoutRecovery? = null
    private val booster = VolumeBooster<PlaybackEngine>({ it.getVolume() }, { engine, volume -> engine.setVolume(volume) })

    override fun attach(service: PlaybackService) {
        val app = service.applicationContext
        val dao = NagmedarDatabase.get(app).podcasts().also { this.dao = it }
        // an episode follows its show's resume rule, not VLC's "resume playback" setting and its dialog; 1.6.0: one of a
        // show not subscribed to as well, which starts where it was asked to (its beginning, a chapter)
        ResumeHook.owner = ResumeOwner { location -> EpisodeAddresses.lengthOf(location) != null || episodeAt(dao, location) != null }
        // the playlist gives the volume back before any other media starts: nothing but the episode plays boosted; the
        // bars and the volume keys show and set the listener's own volume, the boost goes on over it
        ResumeHook.volume = object : VolumeRestorer {
            override fun restore() {
                runCatching { booster.end() }
            }

            override fun listenerVolume(engine: Int): Int = booster.listenerVolume(engine)

            override fun engineVolume(volume: Int): Int = booster.listenerSets(volume)
        }
        // 1.6.0: a skip forward stops short of the outro, which ends the episode
        ResumeHook.outroStart = EpisodeOutro::startOf
        // a stream that drops before its end is no end: opened again where it was
        val recovery = DropoutRecovery(ServiceDropoutHost(service)) { tracker.reopened(System.currentTimeMillis()) }.also { this.recovery = it }
        ResumeHook.dropout = recovery
        job?.cancel()
        job = AppScope.launch {
            var asked: String? = null
            var context: EpisodeContext? = null
            var playing = false
            var looks = 0
            while (isActive) {
                delay(if (playing) SAMPLE_MS else IDLE_MS)
                playing = runCatching { service.isPlaying }.getOrDefault(false)
                val location = runCatching { service.currentMediaLocation }.getOrNull()
                // 1.6.0: an episode played without a subscription (its address told by [EpisodeMedia], no row in Room) is
                // looked for again now and then: subscribed to while it plays, its place is kept from there on
                val unowned = context == null && location == asked && EpisodeAddresses.lengthOf(location) != null && ++looks % REFRESH_LOOKS == 0
                if (location != asked || unowned) {
                    asked = location
                    context = location?.let { withContext(Dispatchers.IO) { contextOf(dao, it) } }
                    // it plays already, at the speed the listener gave it: that one stays
                    if (unowned) context = context?.copy(speed = service.rate)
                    if (!unowned || context != null) publish(app, context)
                    context?.let { heard(app, service, it) }
                } else if (context != null && location != null && ++looks % REFRESH_LOOKS == 0) {
                    // the show's settings may have changed meanwhile (its boost, its skips): they apply to this episode too
                    val before = context.episodeId
                    context = withContext(Dispatchers.IO) { contextOf(dao, location) }
                    // 1.6.0: unsubscribed from and brought back meanwhile, it has another row
                    context?.takeIf { it.episodeId != before }?.let {
                        publish(app, it)
                        heard(app, service, it)
                    }
                }
                EpisodeOutro.plays(location.takeIf { context != null }, context?.outroSeconds ?: 0)
                val time = service.getTime()
                val length = service.length
                recovery.look(location, context, time, length, playing)
                val commands = tracker.sample(location, context, time, length, playing, service.rate, System.currentTimeMillis())
                apply(service, dao, commands)
                // while another media is being started the volume is the listener's; the boost waits for the episode
                if (!ResumeHook.switching) {
                    runCatching { booster.update(service.playlistManager.engine, context?.episodeId, context?.volumeBoost ?: VolumeBoost.OFF) }
                }
            }
        }
    }

    override fun detach() {
        job?.cancel()
        job = null
        ResumeHook.owner = null
        ResumeHook.volume = null
        ResumeHook.dropout = null
        ResumeHook.outroStart = null
        EpisodeOutro.plays(null, 0)
        recovery?.end()
        recovery = null
        runCatching { booster.end() }
        // the place of what was playing is kept as the service goes
        val saves = tracker.end().filterIsInstance<TrackerCommand.SavePosition>()
        val dao = dao
        if (dao != null && saves.isNotEmpty()) {
            AppScope.launch(Dispatchers.IO) { saves.forEach(dao::save) }
        }
        PodcastCenter.setPlaying(null)
    }

    /** 1.0.3: Android Auto's "Devam eden bölümler" lists the episodes in the order they were last listened to. */
    private suspend fun heard(app: Context, service: PlaybackService, episode: EpisodeContext) {
        if (withContext(Dispatchers.IO) { ListenedEpisodes(app).heard(episode.episodeId) }) service.notifyChildrenChanged(CarIds.CONTINUE)
    }

    private suspend fun publish(app: Context, context: EpisodeContext?) {
        PodcastCenter.setPlaying(context?.let { PlayingEpisode(it.episodeId, it.feedId) })
        if (context == null) return
        val episode = withContext(Dispatchers.IO) { NagmedarDatabase.get(app).podcasts().episode(context.episodeId) } ?: return
        val chapters = (PodcastCenter.extras(app).chapters(episode) as? ExtraLoad.Ready)?.value.orEmpty()
        // only if it is still the one that plays
        if (chapters.isNotEmpty() && PodcastCenter.playing.value?.episodeId == context.episodeId) {
            PodcastCenter.setPlaying(PlayingEpisode(context.episodeId, context.feedId, chapters))
        }
    }

    private suspend fun apply(service: PlaybackService, dao: PodcastDao, commands: List<TrackerCommand>) {
        for (command in commands) {
            when (command) {
                is TrackerCommand.SetRate -> service.setRate(command.rate, false)
                is TrackerCommand.SeekTo -> service.seek(command.ms)
                is TrackerCommand.SavePosition -> withContext(Dispatchers.IO) { dao.save(command) }
                is TrackerCommand.SaveSpeed -> withContext(Dispatchers.IO) { dao.setSpeed(command.feedId, command.speed) }
                TrackerCommand.Finish -> if (service.hasNext()) service.next() else service.stop()
            }
        }
    }

    companion object {
        private const val SAMPLE_MS = 1_000L
        private const val IDLE_MS = 4_000L

        /** How many looks between re-reading the playing show's settings. */
        const val REFRESH_LOOKS = 5

        /** The episode [location] is the audio of, with what its show asks of its playback; null for any other media. */
        private fun contextOf(dao: PodcastDao, location: String): EpisodeContext? {
            val episode = episodeAt(dao, location) ?: return null
            val feed = dao.feed(episode.feedId) ?: return null
            return EpisodeContext(
                episodeId = episode.id,
                feedId = feed.id,
                speed = feed.speed,
                introSeconds = feed.skipIntroSeconds,
                outroSeconds = feed.skipOutroSeconds,
                volumeBoost = VolumeBoost.clamp(feed.volumeBoost),
                positionMs = episode.positionMs,
                played = episode.played,
                durationMs = episode.durationMs,
            )
        }

        /**
         * The episode at [location]: the enclosure's address matches as it is; a downloaded file plays from a `file:`
         * address of the path Room keeps. Also the resume question's (an episode is never asked). Off the main thread.
         */
        internal fun episodeAt(dao: PodcastDao, location: String): PodcastEpisode? {
            dao.episodeAt(location)?.let { return it }
            if (location.startsWith("file:")) Uri.parse(location).path?.let { path -> dao.episodeAt(path)?.let { return it } }
            return null
        }
    }
}

/** 1.6.0: the outro its show skips of the episode that plays, as the observer last looked it up. */
internal object EpisodeOutro {
    private class Playing(val location: String, val seconds: Int)

    @Volatile
    private var playing: Playing? = null

    fun plays(location: String?, outroSeconds: Int) {
        playing = location?.let { Playing(it, outroSeconds) }
    }

    /** Where the outro of the episode at [location] begins, [lengthMs] long; null: it has none, or it is another media. */
    fun startOf(location: String, lengthMs: Long): Long? =
        playing?.takeIf { it.location == location }?.let { PlaybackRules.outroStartMs(lengthMs, it.seconds) }
}
