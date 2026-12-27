# Emulator smoke test: passed

- app: `app.nagmedar.debug`, APK `debug`
- installed: versionCode=14010600 minSdk=34 targetSdk=37; versionName=1.6.0; pkgFlags=[ DEBUGGABLE HAS_CODE ALLOW_CLEAR_USER_DATA ALLOW_BACKUP KILL_AFTER_RESTORE LARGE_HEAP ]
- device: model=sdk_gphone64_x86_64, sdk=37, abi=x86_64, build=sdk_gphone64_x86_64-userdebug 17 CE2A.260420.051.A3 16571990 dev-keys, size=Physical size: 2560x1600, density=Physical density: 320
- source: 3eef7ba6fcee4819ba2511feda065cd9719c997e (3eef7ba6fcee4819ba2511feda065cd9719c997e, debug build, API 37.0, play-state-episode), run 52081821868
- passes: play-state-episode
- 17 steps in 31 min 44 s; 0 crash/ANR finding(s), 0 driver error(s), 0 StrictMode violation(s), 0 of 11 1.0 checks failed; 1 ANR/crash of the system (the emulator's, not failures)

## 1.0 checks

| pass | step | check | result | seen |
|------|------|-------|--------|------|
| play-state-episode | 8 | three tracks to tap | ok |  |
| play-state-episode | 9 | the Podcasts open | ok |  |
| play-state-episode | 10 | the Podcasts' ⋮ | ok |  |
| play-state-episode | 11 | the Podcasts' ⋮ has 'Add by RSS address…' | ok |  |
| play-state-episode | 12 | the podcast address field | ok |  |
| play-state-episode | 14 | the feed is followed | ok |  |
| play-state-episode | 15 | the show's page with its episodes | ok |  |
| play-state-episode | 17 | episode to track over a paused one: what sounds is said to play, and a pause stops it | ok | 40 rounds run (80 starts, 80 sounded), 0 starts stuck, 4 put right |
| play-state-episode | 17 | episode to episode over a paused one: what sounds is said to play, and a pause stops it | ok | 40 rounds run (80 starts, 80 sounded), 0 starts stuck, 1 put right |
| all | 17 | no film, series, video, Home, TV Lab or Whisper words on the app's screens | ok |  |
| all | 17 | no StrictMode violation of the app (debug build) | ok | 0 in the log, 0 in the dropbox |

## Frames (dumpsys gfxinfo; informational on an emulator, over 40 % janky is flagged)

| pass | step | gesture | frames | janky | 50th | 90th | 95th | 99th |
|------|------|---------|--------|-------|------|------|------|------|

## The system's ANRs and crashes (the emulator's own: recorded, the step tried once more)

| pass | step | what | whose | seen | how |
|------|------|------|-------|------|-----|
| play-state-episode | 1 | ANR | com.google.android.gms.persistent | Reason: executing service com.google.android.gms/com.google.android.location.network.NetworkLocationService, waited 22018ms | log |

## Steps

| # | pass | step | result | screenshot | note |
|---|------|------|--------|------------|------|
| 1 | play-state-episode | Launch (the walk's media pushed) | ok | [001-play-state-episode-launch-the-walk-s-media-pushed.png](shots/001-play-state-episode-launch-the-walk-s-media-pushed.png) |  |
| 2 | play-state-episode | First run with the media step 1 (Continue) | ok | [002-play-state-episode-first-run-with-the-media-step-1-continue.png](shots/002-play-state-episode-first-run-with-the-media-step-1-continue.png) |  |
| 3 | play-state-episode | First run with the media step 2 (Continue · 2 sources) | ok | [003-play-state-episode-first-run-with-the-media-step-2-continue-2-sourc.png](shots/003-play-state-episode-first-run-with-the-media-step-2-continue-2-sourc.png) |  |
| 4 | play-state-episode | First run with the media step 3 (Continue) | ok | [004-play-state-episode-first-run-with-the-media-step-3-continue.png](shots/004-play-state-episode-first-run-with-the-media-step-3-continue.png) |  |
| 5 | play-state-episode | First run with the media step 4 (Start) | ok | [005-play-state-episode-first-run-with-the-media-step-4-start.png](shots/005-play-state-episode-first-run-with-the-media-step-4-start.png) |  |
| 6 | play-state-episode | After the scan | ok | [006-play-state-episode-after-the-scan.png](shots/006-play-state-episode-after-the-scan.png) |  |
| 7 | play-state-episode | Music | ok | [007-play-state-episode-music.png](shots/007-play-state-episode-music.png) |  |
| 8 | play-state-episode | Music: Tracks | ok | [008-play-state-episode-music-tracks.png](shots/008-play-state-episode-music-tracks.png) |  |
| 9 | play-state-episode | Podcasts | ok | [009-play-state-episode-podcasts.png](shots/009-play-state-episode-podcasts.png) |  |
| 10 | play-state-episode | Podcasts: Subscriptions | ok | [010-play-state-episode-podcasts-subscriptions.png](shots/010-play-state-episode-podcasts-subscriptions.png) |  |
| 11 | play-state-episode | The Podcasts' ⋮ | ok | [011-play-state-episode-the-podcasts.png](shots/011-play-state-episode-the-podcasts.png) |  |
| 12 | play-state-episode | Add a podcast by its address | ok | [012-play-state-episode-add-a-podcast-by-its-address.png](shots/012-play-state-episode-add-a-podcast-by-its-address.png) |  |
| 13 | play-state-episode | The feed's address typed | ok | [013-play-state-episode-the-feed-s-address-typed.png](shots/013-play-state-episode-the-feed-s-address-typed.png) |  |
| 14 | play-state-episode | Subscribe | ok | [014-play-state-episode-subscribe.png](shots/014-play-state-episode-subscribe.png) |  |
| 15 | play-state-episode | Followed | ok | [015-play-state-episode-followed.png](shots/015-play-state-episode-followed.png) |  |
| 16 | play-state-episode | After the rounds: episode to track | ok | [016-play-state-episode-after-the-rounds-episode-to-track.png](shots/016-play-state-episode-after-the-rounds-episode-to-track.png) |  |
| 17 | play-state-episode | After the rounds: episode to episode | ok | [017-play-state-episode-after-the-rounds-episode-to-episode.png](shots/017-play-state-episode-after-the-rounds-episode-to-episode.png) |  |

## Warnings

None.

### Missing native libraries (arm64-only libraries on an x86_64 emulator)

No link errors were logged.

### StrictMode violations: 0 (the app's; by the system's policy for a debuggable app)


### Error-level log lines of the app (top 25)

- 2x `VLC/LibVLC/Util: WARNING: Can't find shared library`
- 1x `VLC: [0000714959a4c4f0/1300] libvlc access: cannot open file /storage/emulated/0/Android/obb/ (Permission denied)`
- 1x `VLC: [0000714909ac0b90/1300] libvlc input: Your media can't be opened`
- 1x `VLC: [0000714909ac0b90/1300] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/obb/'. Check the log for details.`
- 1x `VLC: [0000714959a3cfb0/1303] libvlc access: cannot open file /storage/emulated/0/Android/data/ (Permission denied)`
- 1x `VLC: [0000714909ac0b90/1303] libvlc input: Your media can't be opened`
- 1x `VLC: [0000714909ac0b90/1303] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/data/'. Check the log for details.`
