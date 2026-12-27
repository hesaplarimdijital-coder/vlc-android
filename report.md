# Emulator smoke test: passed

- app: `app.nagmedar.debug`, APK `personal`
- installed: versionCode=14010608 minSdk=34 targetSdk=37; versionName=1.6.0; pkgFlags=[ HAS_CODE ALLOW_CLEAR_USER_DATA ALLOW_BACKUP KILL_AFTER_RESTORE LARGE_HEAP ]
- device: model=sdk_gphone64_x86_64, sdk=37, abi=x86_64, build=sdk_gphone64_x86_64-userdebug 17 CE2A.260420.051.A3 16571990 dev-keys, size=Physical size: 2560x1600, density=Physical density: 320
- source: 3eef7ba6fcee4819ba2511feda065cd9719c997e (3eef7ba6fcee4819ba2511feda065cd9719c997e, personal build, API 37.0, page-opens), run 52081829541
- passes: page-opens
- 34 steps in 5 min 59 s; 0 crash/ANR finding(s), 0 driver error(s), 0 StrictMode violation(s), 0 of 39 1.0 checks failed; 0 ANR/crash of the system (the emulator's, not failures)

## 1.0 checks

| pass | step | check | result | seen |
|------|------|-------|--------|------|
| page-opens | 7 | the Podcasts' ⋮ | ok |  |
| page-opens | 8 | the Podcasts' ⋮ has 'Add by RSS address…' | ok |  |
| page-opens | 9 | the podcast address field | ok |  |
| page-opens | 11 | the feed is followed | ok |  |
| page-opens | 14 | the page the app opens once the show is followed: the page is on screen 2.5 s after it opened (the animations on) | ok | drawn in the page's place: 21.3 % at 0.3 s, 21.3 % at 0.8 s, 21.3 % at 2.5 s; the page in the UI's tree: yes |
| page-opens | 14 | the page the app opens once the show is followed: the bottom bar is shown | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 15 | the page the app opens once the show is followed: the page scrolls under a swipe | ok | "27 - A long titl" moved up by 1390 px under a swipe of 842 px (a page that follows the finger: 336 px at least) |
| page-opens | 17 | Back from the show's page shows the Podcasts again (after following) | ok | 1 show(s) listed |
| page-opens | 17 | Back on the Podcasts the bottom bar is shown (after following) | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 17 | a followed show on the Podcasts | ok | 1 listed |
| page-opens | 18 | the show's page, its row tapped: the page is on screen 2.5 s after it opened (the animations on) | ok | drawn in the page's place: 21.3 % at 0.3 s, 21.3 % at 0.8 s, 21.3 % at 2.5 s; the page in the UI's tree: yes |
| page-opens | 18 | the show's page, its row tapped: the bottom bar is shown | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 19 | the show's page, its row tapped: the page scrolls under a swipe | ok | "27 - A long titl" moved up by 1390 px under a swipe of 842 px (a page that follows the finger: 336 px at least) |
| page-opens | 20 | Back from the show's page shows the Podcasts again (its row tapped) | ok | 1 show(s) listed |
| page-opens | 20 | Back on the Podcasts the bottom bar is shown (its row tapped) | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 21 | the show's page, its row tapped again: the page is on screen 2.5 s after it opened (the animations on) | ok | drawn in the page's place: 21.3 % at 0.3 s, 21.3 % at 0.8 s, 21.3 % at 2.5 s; the page in the UI's tree: yes |
| page-opens | 21 | the show's page, its row tapped again: the bottom bar is shown | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 22 | the show's page, its row tapped again: the page scrolls under a swipe | ok | "27 - A long titl" moved up by 1390 px under a swipe of 842 px (a page that follows the finger: 336 px at least) |
| page-opens | 22 | an episode on the show's page to open | ok | 6 in sight |
| page-opens | 23 | an episode's page over the show's: the page is on screen 2.5 s after it opened (the animations on) | ok | drawn in the page's place: 13.3 % at 0.3 s, 13.3 % at 0.8 s, 13.3 % at 2.5 s; the page in the UI's tree: yes |
| page-opens | 23 | an episode's page over the show's: the bottom bar is shown | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 24 | the show's page again, Back from the episode: the page is on screen 2.5 s after it opened (the animations on) | ok | drawn in the page's place: 10.1 % at 0.3 s, 10.1 % at 0.8 s, 10.1 % at 2.5 s; the page in the UI's tree: yes |
| page-opens | 24 | the show's page again, Back from the episode: the bottom bar is shown | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 25 | the show's page again, Back from the episode: the page scrolls under a swipe | ok | "25 - A long titl" moved up by 758 px under a swipe of 842 px (a page that follows the finger: 336 px at least) |
| page-opens | 26 | Back from the show's page shows the Podcasts again (after the episode) | ok | 1 show(s) listed |
| page-opens | 26 | Back on the Podcasts the bottom bar is shown (after the episode) | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 28 | the shows as covers | ok | 1 tile(s) |
| page-opens | 29 | the show's page, its tile tapped: the page is on screen 2.5 s after it opened (the animations on) | ok | drawn in the page's place: 15.0 % at 0.3 s, 21.3 % at 0.8 s, 21.3 % at 2.5 s; the page in the UI's tree: yes |
| page-opens | 29 | the show's page, its tile tapped: the bottom bar is shown | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 30 | the show's page, its tile tapped: the page scrolls under a swipe | ok | "26 - A long titl" moved up by 1514 px under a swipe of 842 px (a page that follows the finger: 336 px at least) |
| page-opens | 31 | Back from the show's page shows the Podcasts again (after the tile) | ok | 1 show(s) listed |
| page-opens | 31 | Back on the Podcasts the bottom bar is shown (after the tile) | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 32 | the show's page, its tile tapped again: the page is on screen 2.5 s after it opened (the animations on) | ok | drawn in the page's place: 21.3 % at 0.3 s, 21.3 % at 0.8 s, 21.3 % at 2.5 s; the page in the UI's tree: yes |
| page-opens | 32 | the show's page, its tile tapped again: the bottom bar is shown | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 33 | the show's page, its tile tapped again: the page scrolls under a swipe | ok | "27 - A long titl" moved up by 1390 px under a swipe of 842 px (a page that follows the finger: 336 px at least) |
| page-opens | 34 | Back from the show's page shows the Podcasts again (after the tile, again) | ok | 1 show(s) listed |
| page-opens | 34 | Back on the Podcasts the bottom bar is shown (after the tile, again) | ok | its ⋯ label at y 2133 to 2176 of 2340 |
| page-opens | 34 | the pages were opened with the animations on: by following, from the row twice, an episode, from the tile twice | ok | 7 opening(s) read: the page the app opens once the show is followed; the show's page, its row tapped; the show's page, its row tapped again; an episode's page over the show's; the show's page again, Back from the episode; the show's page, its tile tapped; the show's page, its tile tapped again |
| all | 34 | no film, series, video, Home, TV Lab or Whisper words on the app's screens | ok |  |

## Frames (dumpsys gfxinfo; informational on an emulator, over 40 % janky is flagged)

| pass | step | gesture | frames | janky | 50th | 90th | 95th | 99th |
|------|------|---------|--------|-------|------|------|------|------|

## Pages opened with the animations on (1.0.5: on screen when more than 1 % of the page's place between the bars is drawn, an empty page has 0.0 %; it scrolls when it follows a swipe by 40 % of its length at least)

| pass | page | 0.3 s | 0.8 s | 2.5 s | in the UI's tree | moved under the swipe | result |
|------|------|-------|-------|-------|------------------|-----------------------|--------|
| page-opens | the page the app opens once the show is followed | [21.3 %](shots/014-page-opens-opened-the-page-the-app-opens-once-the-show-is-f-1.png) | [21.3 %](shots/014-page-opens-opened-the-page-the-app-opens-once-the-show-is-f-2.png) | [21.3 %](shots/014-page-opens-opened-the-page-the-app-opens-once-the-show-is-f-3.png) | yes | 1390 px | ok |
| page-opens | the show's page, its row tapped | [21.3 %](shots/018-page-opens-opened-the-show-s-page-its-row-tapped-1.png) | [21.3 %](shots/018-page-opens-opened-the-show-s-page-its-row-tapped-2.png) | [21.3 %](shots/018-page-opens-opened-the-show-s-page-its-row-tapped-3.png) | yes | 1390 px | ok |
| page-opens | the show's page, its row tapped again | [21.3 %](shots/021-page-opens-opened-the-show-s-page-its-row-tapped-again-1.png) | [21.3 %](shots/021-page-opens-opened-the-show-s-page-its-row-tapped-again-2.png) | [21.3 %](shots/021-page-opens-opened-the-show-s-page-its-row-tapped-again-3.png) | yes | 1390 px | ok |
| page-opens | an episode's page over the show's | [13.3 %](shots/023-page-opens-opened-an-episode-s-page-over-the-show-s-1.png) | [13.3 %](shots/023-page-opens-opened-an-episode-s-page-over-the-show-s-2.png) | [13.3 %](shots/023-page-opens-opened-an-episode-s-page-over-the-show-s-3.png) | yes | not swiped | ok |
| page-opens | the show's page again, Back from the episode | [10.1 %](shots/024-page-opens-opened-the-show-s-page-again-back-from-the-episo-1.png) | [10.1 %](shots/024-page-opens-opened-the-show-s-page-again-back-from-the-episo-2.png) | [10.1 %](shots/024-page-opens-opened-the-show-s-page-again-back-from-the-episo-3.png) | yes | 758 px | ok |
| page-opens | the show's page, its tile tapped | [15.0 %](shots/029-page-opens-opened-the-show-s-page-its-tile-tapped-1.png) | [21.3 %](shots/029-page-opens-opened-the-show-s-page-its-tile-tapped-2.png) | [21.3 %](shots/029-page-opens-opened-the-show-s-page-its-tile-tapped-3.png) | yes | 1514 px | ok |
| page-opens | the show's page, its tile tapped again | [21.3 %](shots/032-page-opens-opened-the-show-s-page-its-tile-tapped-again-1.png) | [21.3 %](shots/032-page-opens-opened-the-show-s-page-its-tile-tapped-again-2.png) | [21.3 %](shots/032-page-opens-opened-the-show-s-page-its-tile-tapped-again-3.png) | yes | 1390 px | ok |

## The system's ANRs and crashes (the emulator's own: recorded, the step tried once more)

None.

## Steps

| # | pass | step | result | screenshot | note |
|---|------|------|--------|------------|------|
| 1 | page-opens | Launch (the walk's media pushed) | ok | [001-page-opens-launch-the-walk-s-media-pushed.png](shots/001-page-opens-launch-the-walk-s-media-pushed.png) |  |
| 2 | page-opens | First run with the media step 1 (Continue) | ok | [002-page-opens-first-run-with-the-media-step-1-continue.png](shots/002-page-opens-first-run-with-the-media-step-1-continue.png) |  |
| 3 | page-opens | First run with the media step 2 (Continue · 2 sources) | ok | [003-page-opens-first-run-with-the-media-step-2-continue-2-sourc.png](shots/003-page-opens-first-run-with-the-media-step-2-continue-2-sourc.png) |  |
| 4 | page-opens | First run with the media step 3 (Continue) | ok | [004-page-opens-first-run-with-the-media-step-3-continue.png](shots/004-page-opens-first-run-with-the-media-step-3-continue.png) |  |
| 5 | page-opens | First run with the media step 4 (Start) | ok | [005-page-opens-first-run-with-the-media-step-4-start.png](shots/005-page-opens-first-run-with-the-media-step-4-start.png) |  |
| 6 | page-opens | After the scan | ok | [006-page-opens-after-the-scan.png](shots/006-page-opens-after-the-scan.png) |  |
| 7 | page-opens | Podcasts (the animations on) | ok | [007-page-opens-podcasts-the-animations-on.png](shots/007-page-opens-podcasts-the-animations-on.png) |  |
| 8 | page-opens | The Podcasts' ⋮ | ok | [008-page-opens-the-podcasts.png](shots/008-page-opens-the-podcasts.png) |  |
| 9 | page-opens | Add a podcast by its address | ok | [009-page-opens-add-a-podcast-by-its-address.png](shots/009-page-opens-add-a-podcast-by-its-address.png) |  |
| 10 | page-opens | The feed's address typed | ok | [010-page-opens-the-feed-s-address-typed.png](shots/010-page-opens-the-feed-s-address-typed.png) |  |
| 11 | page-opens | Subscribe | ok | [011-page-opens-subscribe.png](shots/011-page-opens-subscribe.png) |  |
| 12 | page-opens | Followed | ok | [012-page-opens-followed.png](shots/012-page-opens-followed.png) |  |
| 13 | page-opens | After following: the page the app opened | ok | [013-page-opens-after-following-the-page-the-app-opened.png](shots/013-page-opens-after-following-the-page-the-app-opened.png) |  |
| 14 | page-opens | the page the app opens once the show is followed: the UI asked | ok | [014-page-opens-the-page-the-app-opens-once-the-show-is-followed.png](shots/014-page-opens-the-page-the-app-opens-once-the-show-is-followed.png) |  |
| 15 | page-opens | the page the app opens once the show is followed: swiped up | ok | [015-page-opens-the-page-the-app-opens-once-the-show-is-followed.png](shots/015-page-opens-the-page-the-app-opens-once-the-show-is-followed.png) |  |
| 16 | page-opens | Back on the Podcasts (after following) | ok | [016-page-opens-back-on-the-podcasts-after-following.png](shots/016-page-opens-back-on-the-podcasts-after-following.png) |  |
| 17 | page-opens | Podcasts: Subscriptions | ok | [017-page-opens-podcasts-subscriptions.png](shots/017-page-opens-podcasts-subscriptions.png) |  |
| 18 | page-opens | the show's page, its row tapped: the UI asked | ok | [018-page-opens-the-show-s-page-its-row-tapped-the-ui-asked.png](shots/018-page-opens-the-show-s-page-its-row-tapped-the-ui-asked.png) |  |
| 19 | page-opens | the show's page, its row tapped: swiped up | ok | [019-page-opens-the-show-s-page-its-row-tapped-swiped-up.png](shots/019-page-opens-the-show-s-page-its-row-tapped-swiped-up.png) |  |
| 20 | page-opens | Back on the Podcasts (its row tapped) | ok | [020-page-opens-back-on-the-podcasts-its-row-tapped.png](shots/020-page-opens-back-on-the-podcasts-its-row-tapped.png) |  |
| 21 | page-opens | the show's page, its row tapped again: the UI asked | ok | [021-page-opens-the-show-s-page-its-row-tapped-again-the-ui-aske.png](shots/021-page-opens-the-show-s-page-its-row-tapped-again-the-ui-aske.png) |  |
| 22 | page-opens | the show's page, its row tapped again: swiped up | ok | [022-page-opens-the-show-s-page-its-row-tapped-again-swiped-up.png](shots/022-page-opens-the-show-s-page-its-row-tapped-again-swiped-up.png) |  |
| 23 | page-opens | an episode's page over the show's: the UI asked | ok | [023-page-opens-an-episode-s-page-over-the-show-s-the-ui-asked.png](shots/023-page-opens-an-episode-s-page-over-the-show-s-the-ui-asked.png) |  |
| 24 | page-opens | the show's page again, Back from the episode: the UI asked | ok | [024-page-opens-the-show-s-page-again-back-from-the-episode-the-.png](shots/024-page-opens-the-show-s-page-again-back-from-the-episode-the-.png) |  |
| 25 | page-opens | the show's page again, Back from the episode: swiped up | ok | [025-page-opens-the-show-s-page-again-back-from-the-episode-swip.png](shots/025-page-opens-the-show-s-page-again-back-from-the-episode-swip.png) |  |
| 26 | page-opens | Back on the Podcasts (after the episode) | ok | [026-page-opens-back-on-the-podcasts-after-the-episode.png](shots/026-page-opens-back-on-the-podcasts-after-the-episode.png) |  |
| 27 | page-opens | The Podcasts' menu | ok | [027-page-opens-the-podcasts-menu.png](shots/027-page-opens-the-podcasts-menu.png) |  |
| 28 | page-opens | Show as covers | ok | [028-page-opens-show-as-covers.png](shots/028-page-opens-show-as-covers.png) |  |
| 29 | page-opens | the show's page, its tile tapped: the UI asked | ok | [029-page-opens-the-show-s-page-its-tile-tapped-the-ui-asked.png](shots/029-page-opens-the-show-s-page-its-tile-tapped-the-ui-asked.png) |  |
| 30 | page-opens | the show's page, its tile tapped: swiped up | ok | [030-page-opens-the-show-s-page-its-tile-tapped-swiped-up.png](shots/030-page-opens-the-show-s-page-its-tile-tapped-swiped-up.png) |  |
| 31 | page-opens | Back on the Podcasts (after the tile) | ok | [031-page-opens-back-on-the-podcasts-after-the-tile.png](shots/031-page-opens-back-on-the-podcasts-after-the-tile.png) |  |
| 32 | page-opens | the show's page, its tile tapped again: the UI asked | ok | [032-page-opens-the-show-s-page-its-tile-tapped-again-the-ui-ask.png](shots/032-page-opens-the-show-s-page-its-tile-tapped-again-the-ui-ask.png) |  |
| 33 | page-opens | the show's page, its tile tapped again: swiped up | ok | [033-page-opens-the-show-s-page-its-tile-tapped-again-swiped-up.png](shots/033-page-opens-the-show-s-page-its-tile-tapped-again-swiped-up.png) |  |
| 34 | page-opens | Back on the Podcasts (after the tile, again) | ok | [034-page-opens-back-on-the-podcasts-after-the-tile-again.png](shots/034-page-opens-back-on-the-podcasts-after-the-tile-again.png) |  |

## Warnings

None.

### Missing native libraries (arm64-only libraries on an x86_64 emulator)

No link errors were logged.

### StrictMode violations: 0 (the app's; by the system's policy for a debuggable app)


### Error-level log lines of the app (top 25)

- 2x `VLC/LibVLC/Util: WARNING: Can't find shared library`
- 1x `VLC: [00007331b8e45ed0/13b2] libvlc access: cannot open file /storage/emulated/0/Android/obb/ (Permission denied)`
- 1x `VLC: [0000733328ec5b80/13b2] libvlc input: Your media can't be opened`
- 1x `VLC: [0000733328ec5b80/13b2] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/obb/'. Check the log for details.`
- 1x `VLC: [00007331b8e495f0/13b6] libvlc access: cannot open file /storage/emulated/0/Android/data/ (Permission denied)`
- 1x `VLC: [0000733328ec5b80/13b6] libvlc input: Your media can't be opened`
- 1x `VLC: [0000733328ec5b80/13b6] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/data/'. Check the log for details.`
