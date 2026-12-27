# Emulator smoke test: passed

- app: `app.nagmedar.debug`, APK `personal`
- installed: versionCode=14010508 minSdk=34 targetSdk=37; versionName=1.5.0; pkgFlags=[ HAS_CODE ALLOW_CLEAR_USER_DATA ALLOW_BACKUP LARGE_HEAP ]
- device: model=sdk_gphone64_x86_64, sdk=35, abi=x86_64, build=sdk_gphone64_x86_64-userdebug 15 AE3A.240806.043 12960925 dev-keys, size=Physical size: 2560x1600, density=Physical density: 320
- source: 4d1de4b110a92ec75dcd0e04f97c7de14649608a (4d1de4b110a92ec75dcd0e04f97c7de14649608a, personal build, API 35, play-state), run 52059739943
- passes: play-state
- 9 steps in 25 min 36 s; 0 crash/ANR finding(s), 0 driver error(s), 0 StrictMode violation(s), 0 of 3 1.0 checks failed; 3 ANR/crash of the system (the emulator's, not failures)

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

| pass | step | what | whose | seen | how |
|------|------|------|-------|------|-----|
| play-state | 2 | ANR | com.google.android.googlesdksetup | com.google.android.googlesdksetup isn't responding Close app Wait | dialog, Wait |
| play-state | 2 | ANR | com.google.android.googlesdksetup | com.google.android.googlesdksetup isn't responding Close app Wait | dialog, Close app (not responding again) |
| play-state | 1 | ANR | com.google.android.googlesdksetup | Reason: Input dispatching timed out (Application does not have a focused window). | log |

## Steps

| # | pass | step | result | screenshot | note |
|---|------|------|--------|------------|------|
| 1 | play-state | Launch (the walk's media pushed) | ok | [001-play-state-launch-the-walk-s-media-pushed.png](shots/001-play-state-launch-the-walk-s-media-pushed.png) | a system dialog came and was dealt with |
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

- 18x `VLC-std: s_glBindAttribLocation: bind attrib 0 name position`
- 12x `VLC-std: s_glBindAttribLocation: bind attrib 1 name color`
- 10x `VLC-std: s_glBindAttribLocation: bind attrib 0 name inPosition`
- 10x `VLC-std: s_glBindAttribLocation: bind attrib 1 name inColor`
- 8x `VLC-std: s_glBindAttribLocation: bind attrib 2 name inCircleEdge`
- 6x `VLC-std: s_glBindAttribLocation: bind attrib 1 name localCoord`
- 4x `VLC-std: s_glBindAttribLocation: bind attrib 2 name localCoord`
- 2x `.nagmedar.debug: Not starting debugger since process cannot load the jdwp agent.`
- 2x `VLC/LibVLC/Util: WARNING: Can't find shared library`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 2 name inTextureCoords`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 0 name radii_selector`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 1 name corner_and_radius_outsets`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 2 name aa_bloat_and_coverage`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 3 name radii_x`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 4 name radii_y`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 5 name skew`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 6 name translate_and_localrotate`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 7 name color`
- 1x `VLC: [00007560473aced0/1245] libvlc access: cannot open file /storage/emulated/0/Android/obb/ (Permission denied)`
- 1x `VLC: [00007561b73e45d0/1245] libvlc input: Your media can't be opened`
- 1x `VLC: [00007561b73e45d0/1245] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/obb/'. Check the log for details.`
- 1x `VLC: [00007560473bbf90/1248] libvlc access: cannot open file /storage/emulated/0/Android/data/ (Permission denied)`
- 1x `VLC: [00007561b73e45d0/1248] libvlc input: Your media can't be opened`
- 1x `VLC: [00007561b73e45d0/1248] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/data/'. Check the log for details.`
