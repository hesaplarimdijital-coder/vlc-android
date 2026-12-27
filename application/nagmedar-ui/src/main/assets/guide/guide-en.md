# Nağmedar user guide

<!--
  The English text of the guide (S-1504). Format: "## Title {short-name}" starts a section; "### " is a
  small heading, "- " a bullet, "1. " a step, "> " a tip, **bold**. {key:ShortcutName} writes that
  shortcut's keys as the table has them now (the name of the ShortcutId); if the user changes a key the
  guide changes with it. Spelling and terms: application/nagmedar-ui/TERIMLER.md. The Turkish text is
  guide-tr.md; the two files keep their sections in the same order under the same short names.
-->

## First run and the library {first-run}

Nağmedar is an audio player: music, podcasts and radio. It builds its library from the music on this device and on connected drives. No file is uploaded, and your files are not touched unless you ask.

### The first time you open it
1. **Media access:** grant the “Media files” permission, or use “Choose folder” to show only the folders you choose.
2. **Sources:** media on this device, an external drive, the folders you chose, network shares, podcasts and radio. Tick the ones you want. The music's folders are chosen in Settings › Library; with none, Music shows all of the library.
3. **Audio output:** press “Play test sound”, then choose “I heard it” or “I didn't”.
4. **Notifications:** allow them for the playback controls on the lock screen and for scan and download progress.

Every step can be skipped with “Skip”. To see the steps again, go to Settings › Start-up › “Show the first-run steps again”.

### In the library
- The app opens on **Music**: tracks, artists, albums, genres, composers, years and folders.
- The tracks you played last are in Music's **Recently played** tab, the newest first.
- The library is scanned once: on later starts the Music list is there at once, and added or deleted files are picked up in the background. If a track is missing, use Settings › Library › “Rescan the library”.
- The search box and {key:CommandPalette} search the library, the screens and the commands in one place. By touch the Search page finds artists, albums, tracks, the podcasts you follow and your favourite stations; the commands are behind the “Commands” chip. The page opens from the magnifier on Music on a phone, and from “Search” in the sidebar or the rail on a tablet.

### The music's folders
Music can show only the folders you choose, subfolders included. With none chosen, it shows all the music of the library. Where: Settings › Library, or “Add folder” on Music's empty page.
1. Press the “Add folder” button.
2. Choose a folder with “Choose a folder…” in the system's folder chooser, or tap one of the suggested folders (one of an SD card's top folders, or the whole of a drive).
3. To leave a subfolder out, add it too and choose “Leave out” in its menu; “Remove” takes a folder off the list.

> The folders belong to this device; they are not part of a backup.

> On a phone the bottom bar holds Music, Podcasts, Radio and ⋯; ⋯ (More) lists the other screens: playlists, up next, the equaliser, the sleep timer, this device, network, streams, downloads, Copy to Walkman. Settings are there too, and open from the gear in the header as well.

> In Settings a row that has an explanation shows an ⓘ beside its name: a tap opens the explanation in place, another closes it.

## Network sources {network}

Browse the media on SMB, FTP, SFTP, NFS, UPnP/DLNA and WebDAV servers like local files. Where: Sources › Network (on a phone, More › Network).

1. Servers that announce themselves (SMB, UPnP/DLNA, mDNS) appear by themselves under “On this network”.
2. For a server that does not, use “Add server…”: protocol, server, port, folder, display name, user name and password. If you paste an address, the form fills itself in.
3. Browse the folders like a table: Enter or a double click opens one, {key:FolderUp} goes up a folder, {key:Refresh} reads it again; there is a right-click menu too.
4. Play a file or add it to the queue. A folder can be played with its subfolders, and on the protocols VLC scans, “Add to the library” has it scanned into the library.

> If you keep a password with “Remember on this device (encrypted)”, it is encrypted with an Android Keystore key. If you do not, library scans cannot sign in after the app restarts.

> For an HTTPS or WebDAV server with a self-signed certificate, libVLC asks whether to accept the certificate: “View certificate”, then “Accept for 24 hours” or “Accept permanently”; if in doubt, “Cancel”.

> **Local network access (Android 17):** Android 17 asks before an app reaches the devices on your Wi-Fi or Ethernet network (the system's “Nearby devices” permission). Nağmedar asks once: when you open Sources › Network, choose Cast…, turn remote access on, or play a radio or stream address on the local network. If you refuse, the page says why and shows “Allow”; once Android no longer asks, “Open settings” takes you to the permission's page. Internet radio and podcasts work without it.

## Latency profiles {sync}

A Bluetooth headset, an AV receiver and a USB DAC each play the sound with a different delay. In Settings › Latency profiles, record a device's delay by hand or by measuring it with the microphone (five short test tones are played); when the device becomes the output, its profile is applied by itself and a short notice is shown. The profile takes the place of the single Bluetooth delay of VLC's classic player; the two are not added. Playback paused for a measurement goes on when it ends, even if you closed the settings.

> Measure in a quiet room. If the repeats differ by more than 20 ms, the measurement is inconsistent and says so.

## The music engine and sound quality {music-engine}

Local music files are played by Nağmedar's own **music engine**: an FFmpeg-decoding, 64-bit floating-point engine. Where: Settings › Music. If you turn the engine off, music plays with libVLC.

### Bit-perfect and USB DAC
- Settings › Music › Output: Automatic, AAudio, bit-perfect or USB DAC. Automatic uses bit-perfect if the device accepts it (Android 14 and later; USB DAC or HDMI) and AAudio if not.
- With bit-perfect, samples go through unmixed and unresampled. With USB DAC chosen, the DAC is driven directly and the DAC's own volume control is the app's volume; if the cable is pulled, the output falls back to another one.
- The **signal path** shows every stage from file to output and, if the output is not bit-perfect, gives the first reason. Open it from its section on the Equaliser page, from Music's inspector, or by touching the format (“FLAC 24/96”) in the phone's player.

### Gapless, crossfade, ReplayGain
- The tracks of an album follow each other with no gap or click: the next track is decoded ahead and taken over sample-accurately.
- Crossfade (2, 4, 8 s; “Equal power” or “Linear”) is in Settings › Music; it is off by itself between consecutive tracks of an album.
- ReplayGain brings tracks to the same loudness: track or album gain, preamp, clipping prevention. “Scan the library” measures albums and writes the ReplayGain tags into the files when you start it; as with lyrics, a copy of each file is kept while it is written. A CUE sheet's tracks are skipped: they all share one file.

### Equaliser and tests
- {key:Equalizer} (Audio › Equaliser…): a 20-band graphic equaliser, a 10-band parametric equaliser, an AutoEq headphone profile and a limiter. The page opens on the presets and the graphic equaliser; the parametric equaliser, the headphone profile, the limiter, the signal path and the A/B test start closed, and a touch on their heading opens them. “Bypass the chain” turns all of it off with one key and makes the output bit-perfect.
- The **A/B test** (on the Equaliser page; {key:AbSwitch} switches the side) compares the sound with the chain (A) and without it (B) at the same level; in the blind test X is A or B at random each round and the answers are revealed at the end.
- Speed (pitch kept), pitch, balance and mono are set separately; DSD (DSF, DFF) and tracker modules (MOD, XM, IT…) play too.

> Speed, pitch, balance, mono, crossfade and the DSP chain change the samples; while they are set, the output is not bit-perfect.

## The music library and lists {music-library}

On the Music page, filter, sort and make lists. On a tablet and in DeX Music's player is in the inspector on the right; while the inspector is hidden, and on the other pages, it is the bar at the bottom. On a phone, touching the mini player opens the full-screen player (swipe the cover left for the next track; swiping it right works like Previous).

- **Tabs:** Albums, Artists, Tracks, Recently played, Genres, Composers, Years, Folders. Touching the chosen tab again closes the open album or artist or, with nothing open, takes the list to its top. Albums, artists and the other groups show as covers or as a list.
- **An artist's page:** their albums, **Appears on** (albums filed under someone else with a track that names them) and all their tracks: by album, most played or by name. Touch an album to open it; Back returns to the artist.
- **An open album or artist** has its own Play, Shuffle and menu; the menu adds to the queue and to a playlist and has tags, cover, convert, share and delete. “Delete…” deletes the files from the device: it asks first, and it cannot be undone. “Go to the album” and “Go to the artist” in a track's menu open their pages.
- **Toolbar:** in a wide window Filter, the order and Columns; Play and Shuffle are beside the title. A phone has Shuffle and the order's button, which says what the list is sorted by (“Name”, “Artist”…). You choose the table's columns with “Columns” or from the right-click menu of its header; a column title's menu moves that column left or right, and “Reset columns” brings back the first ones. Where room is short the track's name stays and the least important columns hide; the menu marks them “no room”. Each view (Albums, Genres…) remembers its own columns.
- **Inspector** ({key:ToggleInspector}): shows what plays, with its cover, waveform and buttons, or the tags of another track selected in the table. Lyrics and Queue have their own buttons beside ⋯ ({key:PlayQueue} opens Queue too); the signal path, the tag editor (Edit), the visualiser and the sleep timer are in ⋯. While one of these is open, what plays stays in a strip under it with its buttons, and touching the strip goes back to it. Drag the inspector's edge to widen it; its width and whether it is hidden are remembered.
- **Selection:** Ctrl+click adds or removes a track, Shift+click and Shift+↑/↓ select a range, {key:SelectAll} selects everything, Esc lets go. A right click on one of the selected rows opens a menu for all of them.
- **Filters:** “Filter” (in ⋮ on a phone) opens the quick filters (Partly played, Never played, Added this year), the bit depth (16, 24, 32 bit, DSD, lossy), the sample rate and the lists of Checks in a panel. While a filter is on, the button says so in a wide window and a line over the list on a phone; “Clear the filters” turns them all off.
- **Up next** ({key:PlayQueue}): “Play next” in a track's menu puts it right after the one playing, “Add to queue” at the end. Drag by the handle to reorder, or use Alt+↑/↓.
- **Playlists:** every list, smart lists too, shows as a card: cover, name, track count, length and last play. Search the lists; sort them by name, last play or creation. Pressing the open list's name changes it in place (Enter keeps it, Esc leaves it); its menu has rename, duplicate, Play next, Add to queue, export and delete.
- **Import and export:** M3U, M3U8, PLS and XSPF are imported and exported; files of lists made on another computer are found from their names.
- **Smart list:** make a list that fills itself by rules (artist, genre, rating, play count, date added…) with Playlists › Smart list; change it with “Edit rules…”.
- **CUE sheet:** a single-file album with a CUE sheet (.cue) of the same name beside it shows in the library with its tracks and plays sample-accurately; there is nothing to do.
- **Rating:** give 1–5 stars in the table, in the inspector or with “Rate…”. A track counts as played when half of it or four minutes has been heard, and as skipped if you move on before.

### While it plays
- Behind the progress bar (the now playing pane, the phone's player, the bar at the bottom) the track's waveform shows faintly, with the elapsed and remaining time. While you drag the thumb a time bubble shows, and letting go seeks there; with the bar focused, ← and → seek 5 s, Home and End go to the start and the end.
- The playback buttons: shuffle ({key:Shuffle}), previous, play or pause in a filled circle, next and repeat ({key:Repeat}). Shuffle or repeat, when on, shows in the accent colour with a dot under it; the repeat button turns in turn into “Repeat all” and “Repeat this one”, and the second has a “1” on it.
- The Previous button and {key:Previous} first take the track back to its start; pressed within its first 3 seconds, or within 3 seconds of that restart, they go to the previous track. The notification, the lock screen, the widget and Bluetooth follow the same rule.
- The Next button never ends playback: with no track after this one it is off. Seeking forward does not run to the end either.
- While a podcast episode plays there are speed, back and forward by seconds and the sleep timer instead of shuffle, previous, next and repeat; the show's name opens its page and, on a phone, “Episode notes” the episode's. “Next” on a headset or in the notification goes 30 s forward when nothing follows the episode. While a station plays there are only play and pause.
- A name that does not fit scrolls: it rests two seconds, passes three times, then waits at its start; pointing at it scrolls it again. With Android's “Remove animations” on it does not scroll.
- The artist and album names are links: they open that artist's or album's page in Music. In the phone's player the name under “Playing from album” opens where the track is played from, too.
- The volume (the slider in the bar and, with a mouse, in the inspector, {key:VolumeUp}, {key:VolumeDown}, {key:Mute}) is kept: it stays the same for the next track and when you open the app again; the first time it is 100%.

## Converter, sleep timer and alarm {convert-sleep}

Write music files in another format as new files; let a sleep timer stop the music by itself, or wake to music or a radio station with the alarm.

### Converting music
1. Select tracks, or open the menu of an album, an artist or a folder.
2. Press “Convert…” and choose the format: Opus (128, 160, 192 kbps), MP3 (V0, 320 kbps) or AAC (256 kbps, M4A).
3. Choose the destination folder once with the system's file chooser. The new files are written as “Artist/Album/03 Title” or into one folder; the original files are not touched.
4. A multichannel source (5.1, 7.1) keeps its channel layout in Opus and AAC; to get two channels, choose “Mix down to stereo” under “Channels”. MP3 is always stereo. The tags, the cover and synced lyrics go along to the new file.

Progress and Cancel show in the notification and in the strip above the library. The job waits when the battery is low or the device is hot. Converting a lossy track again lowers its quality a little more.

### Sleep timer and alarm
- {key:SleepTimer}: from 15 min to 2 hours or until the end of the track; the volume fades over the last 30 s, “+15 min” extends it.
- Settings › Alarm: a time, days, and the last played music, a playlist or an internet radio stream; the volume rises from silence over the time you choose. It is set as a system alarm and survives a restart.
- **The alarm's page (Android 17):** on Android 17 an app in the background cannot make a sound by itself; the alarm's music is started by its page. With the screen locked the page opens over the lock screen by itself and the music starts: “Stop the music” or “Keep playing”. While you use the phone the alarm comes as a sounding notification (“The alarm is ringing. Tap to start the music.”). Nağmedar's notifications and full-screen notifications must be allowed for this; Settings › Alarm says in its own row which one is missing.

## Lyrics, the lyrics editor and scrobbling {lyrics}

Follow a track's lyrics, write your own synced lyrics and send what you listen to to Last.fm or ListenBrainz.

### Lyrics
{key:Lyrics} opens the playing track's lyrics over the whole window (the now playing pane and the phone's player have a “Lyrics” button too). Lyrics come in turn from the file's own tags, from the .lrc file beside it and, last, from LRCLIB; synced lyrics come before plain ones. The line being sung is highlighted, and clicking a line jumps the track there.

If the lyrics are late or early, {key:LyricsEarlier} and {key:LyricsLater} shift them in 0.1 s steps; the delay is kept per track.

### The lyrics editor
Open it with “Edit” in the lyrics view (“Time it” for a track with no synced lyrics).
1. While the track plays, {key:LrcStamp} stamps the current position on the line; {key:LrcUnstamp} takes back the last stamp.
2. {key:LrcWordMode} switches between line and word modes; {key:LrcLineUp} and {key:LrcLineDown} choose a line, {key:PlayPause} plays and pauses.
3. Write the lyrics “Beside the file (.lrc)” or “In the tag”. The earlier lyrics are never deleted.

On a phone “Stamp” and play are two large buttons at the bottom and “Save” is in the header; importing, the preview, shifting the last stamp and “Save in the tag, not an .lrc” are in ⋮.

> While it writes to the tag, Nağmedar keeps a copy of the file: the written file is read back, and if its audio does not come out the same, the copy is put back; if the app closes while writing, this check happens at the next start. A file changed elsewhere meanwhile, or not found for a week, is left alone: its copy goes into “Recovered” in the app's folder on the storage, and a notice says where. If there is no room for the copy, the lyrics are not written and you are told why.

### Scrobbling
In Settings › Scrobbling sign in with Last.fm (user name and password; the password is not kept) or ListenBrainz (user token). A track counts when half of it or four minutes has been heard; podcasts and streams are not sent. Offline, scrobbles wait on the device and are sent when the network is back.

## Podcasts {podcasts}

The Podcasts screen keeps your subscriptions, new episodes and downloads. No account is needed.

1. **Finding:** type in the search box ({key:PodcastSearch}); it searches when you pause, and the results come from Podcast Index, and from iTunes if they fall short. The **Discover** tab has your country's popular podcasts; you choose the category and the country. Tap a podcast to open its page: you can listen to its episodes without subscribing; “Subscribe” adds it to Subscriptions (there is an Undo bar). If you have an RSS address, paste it in the search box or use “Add by RSS address…” in the three-dot menu.
2. **Moving:** “Import OPML…” brings in the list of another app; AntennaPod, Pocket Casts, Podcast Addict and Overcast read the same file. “Export OPML…” gives you your list of subscriptions.
3. **Listening:** press the Play button on an episode's row; touching the row itself opens the episode page. The button of the episode that plays is filled and pauses it; a half-heard one says how much is left, a new one has a dot before it. Over the subscriptions **Continue listening** has the half-heard episodes and **New episodes** the new ones. On a podcast's page you can list only the “Unplayed” or the “Downloaded” episodes, start from the oldest (remembered for each podcast) and search them with the magnifier. Each episode resumes where you stopped (or after the intro) and counts as played near the end or at 95%, and stays so; starting it over or “Mark as unplayed” makes it unplayed again. You are not asked “Resume where you stopped?”. For an episode played without subscribing the place is not kept. An episode page has the download, and the notes, chapters and transcript the show gives (a transcript follows playback and can be searched).
4. **Chapters:** the playing episode's chapters are marked on the bar at the bottom, in the mini player, in the now playing pane, and in the phone's player; pointing at a mark shows the chapter's name. The “Previous chapter” and “Next chapter” buttons and the list of chapters are there; {key:PodcastPreviousChapter} and {key:PodcastNextChapter} move between chapters too.
5. **Downloading:** “Download” puts the episode on the device; Tools › Downloads shows the downloads running, waiting, done and failed. In Settings › Podcasts you set how often to refresh (every 1, 3, 6, 12 or 24 hours), Wi-Fi only, notifications, the storage limit and the days after which played episodes are deleted.
6. **Show settings:** “Podcast settings”, in ⋮ on the page of a podcast you follow, has automatic download, speed (0.5–3×), skipping the intro and the outro, and volume boost. Volume boost (Off, Light, Strong) plays a quietly recorded show's episodes louder than your volume; other media play as usual. While a boosted episode plays, the volume slider and keys show and change your own volume, and the episode stays boosted over it.

> Podcast subscriptions are not part of a backup; export OPML instead.

## Radio {radio}

The Radio screen finds internet radio stations in the Radio Browser directory and records them. Its tabs: Favourites, Discover, Recent and Recordings. With a favourite the page opens on Favourites, without one on Discover.

1. **Discover** opens on the most listened stations of the country you are in; “Popular” shows the whole world's. Search by name ({key:RadioSearch} goes there), change the country and the genre; language, codec, minimum bitrate and the order (most listened, votes, name, bitrate) are in “Filter”. For a name not found in the country there is “Search the whole world”.
2. Touch a station (or press Enter) to play it; the row of the one that plays is marked, and touching it again pauses it. The star on a row adds it to favourites; in ⋯ or the right-click menu you can record it, “Vote for this station” (once a day) and copy the stream address.
3. Bring in M3U, M3U8 or PLS files with ⋮ › “Import a file…”; those already saved are counted apart. The ones you brought in are in the same menu, under **Imported**.
4. While one plays, the player shows the track, the artist and the station's name; in a wide window the strip at the top of the page does too. The notification and the lock screen show it as well.

### Radio recordings
- **Recording:** {key:RadioRecord} or “Record” in a station's menu records the station that plays, and {key:RadioRecord} again stops it. The recording is cut into a new file at each new title the station announces (“Artist - Title.mp3”); the announcement is not sample-accurate, so a cut can be a second or two off. At most 3 stations are recorded at once.
- **HLS and one file:** HLS stations (.m3u8; TRT's, for example) and streams that send no titles become one file per session. Encrypted HLS streams are not recorded.
- **The Recordings tab** ({key:RadioRecordings}): the recordings running (“Stop recording”), the scheduled recordings and the recorded tracks, by station and day. Play, share, rename or delete a track (deleting can be undone); “Keep only complete tracks” deletes the partial ones.
- **Scheduled recording:** with “Schedule a recording”, choose the station, the start, the length or the end, and the repeat (Once, Every day, Weekdays, Weekly); schedules that overlap are marked. If the device or the app restarts during a recording and the schedule's time has not run out, the recording goes on in a new part and its row says it was cut off; a time that passed with nothing recorded is marked missed.
- **Settings › Radio:** the recording folder (by default the app's music folder), the shortest track, how much to keep before and after a title change, the free space to keep, the total size of recordings and what happens at the limit (“Stop recording” or “Delete the oldest”).
- **Alarm:** Settings › Alarm plays a radio station as a wake-up alarm at the time and on the days you choose.

> Scheduled recordings are part of a backup; the recorded audio is not. For a recording to start on the minute, allow Android's exact alarms; without them, the Recordings tab says “Recordings may start late”.

## Android Auto {auto}

On the car's screen Nağmedar has four tabs: Music, Podcasts, Radio and Recently played. You can also ask by voice.

- **Music:** “Shuffle all music”, Albums, Artists, Genres, Playlists (smart lists too), Years, Folders and All tracks. A list plays from the track you choose and queues the rest.
- **Podcasts:** Continue listening, My shows, New episodes and Discover. Discover has your country's popular shows, categories and other countries' lists. You can listen to the episodes of a show you do not follow, and add it with “Subscribe”.
- **Radio:** Favourites, Recent stations, Countries, Languages, Categories, Most listened and Most liked. “More stations” at the end of a long list opens the next page; the star on a station adds it to the favourites or removes it.
- Search results come in groups: music tracks, podcast episodes, shows, new podcasts and radio stations.

> Discover's lists come from Apple Podcasts' directory and the radio lists from Radio Browser's; they are asked only when you open that list.

## Casting (Chromecast and DLNA) {cast}

Send music to a Chromecast or a DLNA device (a TV, a receiver, a speaker) on the same network; libVLC does the sending.

1. Have the phone and the device on the same network.
2. Press the Cast button in the bottom bar, in the mini player, in the now playing pane or in the phone's player; {key:Cast} or the Playback menu opens it too.
3. Choose the device; found devices are updated as they come and go, and if there is none, press “Search again”. “This device” ends the cast.
4. While casting, the player's controls drive the remote device; when casting stops, the track goes on on this device where it was.

> If the device does not show in the list (“Why is it not here?” on the empty list says the same), check that both are on the same Wi-Fi (not a guest network), the TV is on and DLNA or media sharing is on, the Chromecast is awake, and the router has multicast (mDNS, UPnP) on and client isolation off. A VPN on this device can hide the local network. On Android 17 local network access must be allowed; without it the list says so and shows “Allow”.

## Remote access from a browser {remote-access}

Look at your library, control playback and send files from the browser of a computer or phone on this network. The page comes from the server on this device; it does not pass through the internet.

1. Turn on Settings › Remote access › “Open from a browser”; the server starts.
2. “Addresses and connections…” shows the server's state (Start, Stop), each address with its QR code (Copy, Share…) and the browsers connected; open one of the addresses in the browser, or scan its QR code.
3. The browser warns once, because this device makes its certificate itself: check the address and go on.
4. Enter the 6-digit one-time code the device shows in a notification (and in its window while that is in front), valid for 60 s. Every new browser needs a new code; “It is not me” turns away a connection you did not ask for.

Which parts (music, playlists, search), file and network browsers, history, playback control and log files are open to the browser is chosen on the Settings › Remote access page. “How it works…” tells all this in five steps.

> The connection is always HTTPS and there is no setting to turn that off. Turn the switch off when you are not using it; open the log files only while you are chasing a problem.

> On Android 17 browsers on this network reach remote access only with local network access; the page says so while it is missing. With the app in the background and nothing playing, a “play” given from the browser may stay silent (Android 17 lets nothing start sound from the background): bring Nağmedar to the front or start playing on the device, then control it from the browser.

## DeX, keyboard and mouse {desktop}

In a wide window (DeX, an external display) Nağmedar works like a desktop app: a menu bar on top, a sidebar on the left, the player bar at the bottom; on Music the player is in the inspector on the right.

- **Menu bar:** the Media, Playback, Audio, Tools, View and Help menus, each item with its keys beside it. Pressing Alt alone, or F10, hands the keyboard to the menu bar. The Help menu has this guide and the shortcut card.
- **Command palette** ({key:CommandPalette}): commands, screens, appearance settings and the library's artists, albums and tracks are searched in one box. A track is found by its title, its artist or its album; everything in the library that matches is listed.
- **Mouse:** a right click (or the Menu key) opens context menus; Ctrl or Shift with a click selects several items; dragging on an empty area selects with a rubber band. The mouse's back and forward buttons move between screens.
- **Drag and drop:** dropping a file from outside plays it, dropping media on the player bar adds it to the queue. To drag tracks out as files, hold the mouse button (or the pen) on a row for about half a second, then move; a quick press and move starts no drag.
- **Windows:** {key:ToggleSidebar} collapses the sidebar, {key:ToggleInspector} hides or shows Music's inspector, {key:OpenInNewWindow} opens the same screen in a new window. The window's place and size are remembered.
- **Shortcuts:** the shortcut card ({key:ShortcutList}) lists them all; to change one, click it in Settings › Keyboard shortcuts and press the new keys. There are VLC and mpv presets, export and import, and a keyboard map that shows where the keys are on a Turkish Q keyboard.
- Settings › Input: interface density and tooltip delay.

> Open the guide with {key:UserGuide}.

## Where are VLC's screens? {classic}

Nağmedar is based on VLC for Android, but VLC's classic screens no longer open: the app icon, the notifications and “Play with Nağmedar” in the share menu always open Nağmedar. What you knew from VLC is here now:

- **VLC's settings:** Settings › About › “All settings”, in Nağmedar's design. The search on the first page looks through every page; the command palette ({key:CommandPalette}) finds each setting by its name.
- **Network stream:** Sources › Streams. Type the address or press “Paste”, and Enter plays it; the streams played before stay below. {key:OpenNetwork} takes you there.
- **Files:** Sources › This device opens the internal storage, SD cards and USB disks as a folder table; from a folder's menu, play it, add it to the queue or make it a source folder of the music.
- **Downloads:** Tools › Downloads shows podcast episodes; a running download can be cancelled, a failed one tried again, and a file is deleted only after you confirm.
- **Media information:** “Media information” in a menu opens Nağmedar's window: the tags, the file's location (“Copy the location”) and the technical facts.
- **Notices and questions:** short notices such as “Copied” show at the bottom of the window for a few seconds. A server's sign-in and certificate questions come in Nağmedar's window; with no window open, tap the “Nağmedar is asking: …” notification. When a new external drive is connected, a notice with a “Library folders” button comes.
- **Resuming:** the “Resume where you stopped?” question comes in Nağmedar's window for music, radio and streams too: “Resume” or “Start over”, and if you like “The same for the rest of the list”.
- **Permissions:** Android's own window asks for the media, notification and storage permissions, and on Android 17 for local network access (“Nearby devices”).
- **Widget:** there is one Nağmedar widget for the home screen: at 4×1 the cover, what plays, previous, play or pause and next; made 4×2, the cover stands beside them.

## Long jobs and Android's time limit {jobs}

Conversions, downloads and recordings run in the background; follow them in their notification and stop them there. Conversions wait while the battery is low or the device is hot.

Android 15 and later give work in the background a time limit of six hours a day. When it is reached, Nağmedar says so in a notification and the job goes on like this:
- **Podcast downloads** go on later from where they stopped.
- **Music conversion** waits, then goes on from where it was.
- **Radio recording** stops; the tracks so far are saved.
- **The library scan** takes its notification away and goes on.

> Follow downloads in Tools › Downloads.

## Backup and restore {backup}

Write your settings, lists and ratings to one ZIP file; bring them back on another device or after a reinstall. Where: Settings › Backup.

### Making a backup
1. Press “Back up…” and choose the file's place in the system's file chooser (nagmedar-backup-<date>.zip).
2. The file holds settings, shortcuts, playlists, smart lists, ratings and play counts, your own lyrics and lyrics delays, per-file settings, the covers you chose by hand, latency profiles and scheduled radio recordings.

### Restoring
1. Press “Restore…” and choose the backup file. When it was made and by which version, and its parts with their counts, are shown.
2. Tick the parts you want back and press “Restore”.
3. Nothing is deleted: settings, lists and profiles of the same name are replaced by the backup's, and ratings and play counts are merged. The files of playlists are found from their names in the library; those that are not found are counted, and restoring again after the scan is enough. The alarms of scheduled radio recordings are set again.

> A backup does not hold your media files, the recorded audio, your account sign-ins, this device's folder permissions and the music's folders, podcast subscriptions or radio favourites. Export OPML for podcasts.

## Privacy: what goes online? {privacy}

Nağmedar has no account, no ads and no tracking. Scanning happens on the device and your media stays on it. The network is used only when you use the features below; requests carry Nağmedar's name, and neither your name nor your e-mail address is in any of them.

- **Lyrics:** if there are no synced lyrics in the file or beside it, the track's title, artist, album and length go to lrclib.net (turn it off in Settings › Lyrics). Uploading lyrics to LRCLIB happens only if you ask for it.
- **Covers:** if there is no cover in the file or the folder, the album's name and artist go to MusicBrainz, and the cover comes from the Cover Art Archive (turn it off in Settings › Covers).
- **Podcasts and radio:** the word you search for goes, as you type, to Podcast Index, iTunes or Radio Browser; when you open Discover, the code of the country whose list you ask for goes to Apple's podcast charts; the shows you subscribe to, and those whose page you open, are read from their own servers. Radio Browser is told of each play as a “click”, and of your vote if you vote.
- **Android Auto:** when you open Podcasts › Discover, the code of the country whose list you ask for goes to Apple's podcast charts; a show you do not follow is read from its own server when you open it. When you open the Radio lists, the country, language or category you choose goes to Radio Browser.
- **Scrobbling:** only if you sign in, the tracks you play go to Last.fm and ListenBrainz.
- **Inside the same network:** casting and remote access talk only to devices on this network.
- **Passwords and tokens:** server passwords, the ListenBrainz token and the Last.fm session key are encrypted with an Android Keystore key; the Last.fm password is never kept.

> To see what is on now, look at the Lyrics, Covers and Scrobbling sections of Settings.
