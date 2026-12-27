# Emulator smoke test: passed

- app: `app.nagmedar.debug`, APK `personal`
- installed: versionCode=14010608 minSdk=34 targetSdk=37; versionName=1.6.0; pkgFlags=[ HAS_CODE ALLOW_CLEAR_USER_DATA ALLOW_BACKUP KILL_AFTER_RESTORE LARGE_HEAP ]
- device: model=sdk_gphone64_x86_64, sdk=37, abi=x86_64, build=sdk_gphone64_x86_64-userdebug 17 CE2A.260420.051.A3 16571990 dev-keys, size=Physical size: 2560x1600, density=Physical density: 320
- source: 3eef7ba6fcee4819ba2511feda065cd9719c997e (3eef7ba6fcee4819ba2511feda065cd9719c997e, personal build, API 37.0, play-state), run 52081852204
- passes: play-state
- 9 steps in 25 min 1 s; 0 crash/ANR finding(s), 0 driver error(s), 0 StrictMode violation(s), 0 of 3 1.0 checks failed; 0 ANR/crash of the system (the emulator's, not failures)

## 1.0 checks

| pass | step | check | result | seen |
|------|------|-------|--------|------|
| play-state | 8 | three tracks to tap | ok |  |
| play-state | 9 | track to track over a paused one: what sounds is said to play, and a pause stops it | ok | 120 rounds run (240 starts, 240 sounded), 0 starts stuck, 0 put right |
| all | 9 | no film, series, video, Home, TV Lab or Whisper words on the app's screens | ok |  |

## Frames (dumpsys gfxinfo; informational on an emulator, over 40 % janky is flagged)

| pass | step | gesture | frames | janky | 50th | 90th | 95th | 99th |
|------|------|---------|--------|-------|------|------|------|------|

## The system's ANRs and crashes (the emulator's own: recorded, the step tried once more)

None.

## Steps

| # | pass | step | result | screenshot | note |
|---|------|------|--------|------------|------|
| 1 | play-state | Launch (the walk's media pushed) | ok | [001-play-state-launch-the-walk-s-media-pushed.png](shots/001-play-state-launch-the-walk-s-media-pushed.png) |  |
| 2 | play-state | First run with the media step 1 (Continue) | ok | [002-play-state-first-run-with-the-media-step-1-continue.png](shots/002-play-state-first-run-with-the-media-step-1-continue.png) |  |
| 3 | play-state | First run with the media step 2 (Continue · 2 sources) | ok | [003-play-state-first-run-with-the-media-step-2-continue-2-sourc.png](shots/003-play-state-first-run-with-the-media-step-2-continue-2-sourc.png) |  |
| 4 | play-state | First run with the media step 3 (Continue) | ok | [004-play-state-first-run-with-the-media-step-3-continue.png](shots/004-play-state-first-run-with-the-media-step-3-continue.png) |  |
| 5 | play-state | First run with the media step 4 (Start) | ok | [005-play-state-first-run-with-the-media-step-4-start.png](shots/005-play-state-first-run-with-the-media-step-4-start.png) |  |
| 6 | play-state | After the scan | ok | [006-play-state-after-the-scan.png](shots/006-play-state-after-the-scan.png) |  |
| 7 | play-state | Music | ok | [007-play-state-music.png](shots/007-play-state-music.png) |  |
| 8 | play-state | Music: Tracks | ok | [008-play-state-music-tracks.png](shots/008-play-state-music-tracks.png) |  |
| 9 | play-state | After the rounds: track to track | ok | [009-play-state-after-the-rounds-track-to-track.png](shots/009-play-state-after-the-rounds-track-to-track.png) |  |

## Warnings

None.

### Missing native libraries (arm64-only libraries on an x86_64 emulator)

No link errors were logged.

### StrictMode violations: 0 (the app's; by the system's policy for a debuggable app)


### Error-level log lines of the app (top 25)

- 2x `VLC/LibVLC/Util: WARNING: Can't find shared library`
- 1x `VLC: [0000750ebac2b450/1336] libvlc access: cannot open file /storage/emulated/0/Android/obb/ (Permission denied)`
- 1x `VLC: [0000750d6ac9c980/1336] libvlc input: Your media can't be opened`
- 1x `VLC: [0000750d6ac9c980/1336] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/obb/'. Check the log for details.`
- 1x `VLC: [0000750ebac40ff0/1339] libvlc access: cannot open file /storage/emulated/0/Android/data/ (Permission denied)`
- 1x `VLC: [0000750d6ac9c980/1339] libvlc input: Your media can't be opened`
- 1x `VLC: [0000750d6ac9c980/1339] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/data/'. Check the log for details.`
