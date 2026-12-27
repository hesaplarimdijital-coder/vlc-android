package app.nagmedar.ui

import androidx.compose.runtime.snapshots.Snapshot
import app.nagmedar.ui.audio.AbTest
import app.nagmedar.ui.cast.Casting
import app.nagmedar.ui.device.DeviceRequests
import app.nagmedar.ui.input.PhysicalKeys
import app.nagmedar.ui.input.ShortcutRegistry
import app.nagmedar.ui.library.MediaInfoRequests
import app.nagmedar.ui.lyrics.editor.LyricsEditorRequest
import app.nagmedar.ui.music.MusicLinks
import app.nagmedar.ui.network.NetworkDialogs
import app.nagmedar.ui.playback.PlaySources
import app.nagmedar.ui.playback.PlayerLinks
import app.nagmedar.ui.playback.ResumePrompts
import app.nagmedar.ui.remoteaccess.RemoteAccessPages
import app.nagmedar.ui.shell.ShellRequests

/**
 * The process-wide holders of Compose state: objects that live as long as the app and that any
 * window, service or worker may read. Each is made once, in the global snapshot, before any
 * window composes, so that no window's snapshot owns it.
 *
 * Why: Compose state made inside a composition belongs to that composition's snapshot until
 * the snapshot is applied, and another window or thread reading it meanwhile crashes
 * ("Reading a state that was created after the snapshot was taken"). Making it in the global
 * snapshot from inside a composition is no better: the composition's own snapshot, taken
 * earlier, cannot see it and crashes on its first write; and an object another thread makes in
 * the global snapshot while a composition runs is as invisible to that composition (the
 * emulator walk met it: NetworkDialogs made by the background init during the first window's
 * composition). So the objects are touched here, from Application.onCreate on the main thread,
 * before any window and before the background init, where the global snapshot is the current one.
 */
object ProcessState {

    /** Makes every holder listed, in the global snapshot. Idempotent; main thread. Returns how many it touched. */
    fun warmUp(): Int = Snapshot.global {
        val holders: List<Any> = listOf(
            ShortcutRegistry,
            PhysicalKeys,
            Casting,
            LyricsEditorRequest,
            AbTest,
            ResumePrompts,
            MediaInfoRequests,
            MusicLinks,
            // what the queue was started from: written by the music view, read by the phone's player
            PlaySources,
            // 1.6.0: a show or a playlist asked for by a player, opened by the shell
            PlayerLinks,
            // a media's "Dosyada göster", set from a menu's coroutine, read by the shell and the browser
            DeviceRequests,
            RemoteAccessPages,
            ShellRequests,
            // its prompt queue (a SnapshotStateList): the background init installs the object on an IO
            // thread while the first window may already be composing — made here first, both see it
            NetworkDialogs,
        )
        holders.size
    }
}
