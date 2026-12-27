# Emulator smoke test: passed

- app: `app.nagmedar.debug`, APK `personal`
- installed: versionCode=14010608 minSdk=34 targetSdk=37; versionName=1.6.0; pkgFlags=[ HAS_CODE ALLOW_CLEAR_USER_DATA ALLOW_BACKUP KILL_AFTER_RESTORE LARGE_HEAP ]
- device: model=sdk_gphone64_x86_64, sdk=37, abi=x86_64, build=sdk_gphone64_x86_64-userdebug 17 CE2A.260420.051.A3 16571990 dev-keys, size=Physical size: 2560x1600, density=Physical density: 320
- source: 3eef7ba6fcee4819ba2511feda065cd9719c997e (3eef7ba6fcee4819ba2511feda065cd9719c997e, personal build, API 37.0, phone), run 52081806439
- passes: phone-en
- 158 steps in 31 min 29 s; 0 crash/ANR finding(s), 0 driver error(s), 0 StrictMode violation(s), 0 of 88 1.0 checks failed; 1 ANR/crash of the system (the emulator's, not failures)

## 1.0 checks

| pass | step | check | result | seen |
|------|------|-------|--------|------|
| phone-en | 6 | bottom bar is Music · Podcasts · Radio · More | ok | seen: Music · Podcasts · Radio · More |
| phone-en | 6 | the bottom bar's colour continues behind the three buttons (at the first launch) | ok | bar (244, 245, 242), behind the buttons (244, 245, 242) |
| phone-en | 34 | Settings has 'About and licences' | ok |  |
| phone-en | 35 | 'About and licences' opens its page | ok |  |
| phone-en | 36 | Back from 'About and licences' shows Settings | ok |  |
| phone-en | 36 | Settings has 'All settings' | ok |  |
| phone-en | 37 | 'All settings' opens its page | ok |  |
| phone-en | 38 | Back from 'All settings' shows Settings | ok |  |
| phone-en | 39 | Settings shows the first-run steps again | ok |  |
| phone-en | 45 | after a restart the Music lists its tracks at once, without a scanning state | ok | 4 rows seen 4.0 s after am start; list on screen 1409 ms after the process started (65 tracks, kept list); first frame 1364 ms (am start) |
| phone-en | 63 | a track's ⋯ button | ok |  |
| phone-en | 64 | a track's ⋯ opens its sheet | ok |  |
| phone-en | 65 | Back closes the track's sheet | ok |  |
| phone-en | 66 | the track's sheet opens again | ok |  |
| phone-en | 67 | a drag down from the sheet's middle closes it | ok | from y=1231 of 2400, 12 moves in 825 ms |
| phone-en | 68 | bottom bar is Music · Podcasts · Radio · More | ok | seen: Music · Podcasts · Radio · More |
| phone-en | 68 | the phone's Music page is the design's: its chips at the top, no top bar, the header with its tabs | ok | chips [True, True], top bar title False, header True, tabs True |
| phone-en | 70 | ⋯ in the bottom bar | ok |  |
| phone-en | 71 | ⋯ opens the More page | ok | seen: Downloads, Settings, Playlists |
| phone-en | 71 | Settings on the More page | ok |  |
| phone-en | 72 | Settings is a page of its own: no bottom bar | ok | bottom bar: none |
| phone-en | 72 | Settings has a back arrow | ok |  |
| phone-en | 73 | the top bar keeps its colour while the list scrolls | ok | at rest (238, 240, 236), while dragged (238, 240, 236), after (238, 240, 236) |
| phone-en | 74 | Back from Settings shows More | ok | title: Library, More |
| phone-en | 76 | the back arrow returns to More | ok |  |
| phone-en | 79 | a track in the Music's list | ok |  |
| phone-en | 80 | the mini player shows the track | ok |  |
| phone-en | 80 | a mini player to drag | ok |  |
| phone-en | 81 | dragged up, the full player shows | ok | drags: 1 |
| phone-en | 82 | dragged down, the mini player again | ok |  |
| phone-en | 83 | a sideways swipe changes the track | ok | Profile track 1.1 / Nagmedar Artist 1 · Profile album 1 → Profile track 1.2 / Nagmedar Artist 1 · Profile album 1 (swipes: 1) |
| phone-en | 83 | the bar's waveform | ok |  |
| phone-en | 84 | a swipe along the waveform changes the track, as on the card's words | ok | Profile track 1.2 / Nagmedar Artist 1 · Profile album 1 → Profile track 1.3 / Nagmedar Artist 1 · Profile album 1 |
| phone-en | 85 | a tap on the mini player opens the full player | ok |  |
| phone-en | 87 | the full player stays whole while the system's Back button is held | ok | of the page differs from the page at rest: 0.1 % a tap's length into the press, 0.1 % a second on (the button: back of com.google.android.apps.nexuslauncher at 228, 2337) |
| phone-en | 87 | the system's Back button closes the full player | ok | held and let go: closed; tapped: not needed |
| phone-en | 88 | the Podcasts open | ok |  |
| phone-en | 89 | the Podcasts' ⋮ | ok |  |
| phone-en | 90 | the Podcasts' ⋮ has 'Add by RSS address…' | ok |  |
| phone-en | 91 | the podcast address field | ok |  |
| phone-en | 93 | the feed is followed | ok |  |
| phone-en | 94 | an episode on the podcast's page | ok |  |
| phone-en | 94 | the episode's play button | ok |  |
| phone-en | 95 | the episode's play button does not move | ok | first (42, 496, 690, 622) at 2.1 s; then (42, 496, 690, 622) at +3.6 s; (42, 496, 690, 622) at +6.7 s |
| phone-en | 97 | the episode's page stays whole while the system's Back button is held | ok | of the page differs from the page at rest: 0.0 % a tap's length into the press, 0.0 % a second on (the button: back of com.google.android.apps.nexuslauncher at 228, 2337) |
| phone-en | 97 | the system's Back button closes the episode's page | ok | held and let go: closed; tapped: not needed |
| phone-en | 99 | the podcast's page stays whole while the system's Back button is held | ok | of the page differs from the page at rest: 0.0 % a tap's length into the press, 0.0 % a second on (the button: back of com.google.android.apps.nexuslauncher at 228, 2337) |
| phone-en | 99 | the system's Back button closes the podcast's page | ok | held and let go: closed; tapped: not needed |
| phone-en | 100 | the Radio opens | ok |  |
| phone-en | 103 | the search page's results show with the mini player over them | ok |  |
| phone-en | 104 | the bottom chrome is opaque over the covers (card, bar, band) | ok | card ((255.0, 255.0, 255.0), 0); bar ((244.0, 245.0, 242.0), 0); band ((244.0, 245.0, 242.0), 0) |
| phone-en | 105 | the bottom chrome stays opaque with animations on | ok | card ((255.0, 255.0, 255.0), 0); bar ((244.0, 245.0, 242.0), 0); band ((244.0, 245.0, 242.0), 0) |
| phone-en | 106 | the bottom chrome does not change as the list moves under it | ok | 10 rows moved; card ((255.0, 255.0, 255.0), 0); bar ((244.0, 245.0, 242.0), 0); band ((244.0, 245.0, 242.0), 0) |
| phone-en | 107 | a cold start shows the page's header over the Music's rows | ok | header (0, 0, 1080, 751), first row 939 |
| phone-en | 107 | from a cold start the bottom bar is opaque from its first frames | ok | first frames {'lo': (244, 245, 242), 'hi': (244, 245, 242), 'mean': (244.0, 245.0, 242.0), 'spread': 0}, settled {'lo': (244, 245, 242), 'hi': (244, 245, 242), 'mean': (244.0, 245.0, 242.0), 'spread': 0}; before (244.0, 245.0, 242.0) |
| phone-en | 108 | Android Auto: the four tabs, the walk's 64 tracks under Albums, its podcast, every list answers | ok | app.nagmedar.macrobenchmark.AutoBrowseTest:.  Time: 2.898  OK (1 test) |
| phone-en | 108 | This device is found (⋯ or the sidebar) | ok |  |
| phone-en | 109 | This device lists the places, the internal storage first | ok |  |
| phone-en | 110 | Internal storage opens and lists its folders (Music among them) | ok | rows: Alarms, Android, Audiobooks, DCIM, Dec 27, 2026 8:50 AM, Dec 27, 2026 8:51 AM, Documents, Download, More, Movies, Music, Name |
| phone-en | 111 | the Music folder lists the walk's files (tone.mp3) | ok |  |
| phone-en | 112 | a file of the folder plays | ok | mini player |
| phone-en | 113 | back up at the drive, its folders listed | ok |  |
| phone-en | 113 | the sort menu's button | ok |  |
| phone-en | 114 | the sort menu lists the orders and the hidden files | ok |  |
| phone-en | 115 | after 'By size' the drive still lists its folders | ok |  |
| phone-en | 115 | the sort menu's button | ok |  |
| phone-en | 116 | the sort menu lists the orders and the hidden files | ok |  |
| phone-en | 117 | after 'By name' the drive still lists its folders | ok |  |
| phone-en | 117 | the sort menu's button | ok |  |
| phone-en | 118 | the sort menu lists the orders and the hidden files | ok |  |
| phone-en | 119 | after 'Show hidden files' the drive still lists its folders | ok |  |
| phone-en | 119 | the sort menu's button | ok |  |
| phone-en | 120 | the sort menu lists the orders and the hidden files | ok |  |
| phone-en | 121 | after 'Show hidden files' the drive still lists its folders | ok |  |
| phone-en | 122 | Back goes on to the places | ok |  |
| phone-en | 126 | after Home the folder is still open | ok |  |
| phone-en | 127 | rotated, the folder is still open | ok |  |
| phone-en | 127 | the transport bar's open button | ok |  |
| phone-en | 128 | the bar's open button opens the big player | ok |  |
| phone-en | 128 | the big player covers the window | ok | player (0, 63, 2274, 1080) in 2400x1080 |
| phone-en | 128 | the bars stand aside under it | ok |  |
| phone-en | 130 | Back closes the big player | ok |  |
| phone-en | 130 | the bar is back after the big player | ok |  |
| phone-en | 131 | rotated back, the folder is still open | ok |  |
| phone-en | 151 | the Podcasts open | ok |  |
| phone-en | 151 | a followed podcast | ok |  |
| phone-en | 155 | an episode that plays is not on the air in the bar: a seek bar with its times | ok | the bar's line: 0:32 / 1:00 0:32 / 1:00 |
| all | 158 | no film, series, video, Home, TV Lab or Whisper words on the app's screens | ok |  |

## Frames (dumpsys gfxinfo; informational on an emulator, over 40 % janky is flagged)

| pass | step | gesture | frames | janky | 50th | 90th | 95th | 99th |
|------|------|---------|--------|-------|------|------|------|------|
| phone-en | 78 | Music list scroll | 48 | 77.1 % **(over 40 %)** | 53 ms | 150 ms | 250 ms | 450 ms |
| phone-en | 81 | player drag up | 17 | 100.0 % **(over 40 %)** | 65 ms | 350 ms | 350 ms | 350 ms |
| phone-en | 82 | player drag down | 10 | 100.0 % **(over 40 %)** | 105 ms | 350 ms | 350 ms | 350 ms |

## The system's Back button (1.0.4: touched as the owner touches it; whole: at most 2 % of the page differs)

The system: navigation_mode=0; flags: none listed

| pass | page | the button | at rest | held, a tap's length | differs | held, a second on | differs | let go | tapped |
|------|------|------------|---------|----------------------|---------|-------------------|---------|--------|--------|
| phone-en | the full player | back of com.google.android.apps.nexuslauncher at 228, 2337 | [086-phone-en-before-the-back-button-the-full-player.png](shots/086-phone-en-before-the-back-button-the-full-player.png) | [087-phone-en-back-button-held-on-the-full-player-tap.png](shots/087-phone-en-back-button-held-on-the-full-player-tap.png) | 0.1 % | [087-phone-en-back-button-held-on-the-full-player-long.png](shots/087-phone-en-back-button-held-on-the-full-player-long.png) | 0.1 % | closed | not needed |
| phone-en | the episode's page | back of com.google.android.apps.nexuslauncher at 228, 2337 | [096-phone-en-before-the-back-button-the-episode-s-page.png](shots/096-phone-en-before-the-back-button-the-episode-s-page.png) | [097-phone-en-back-button-held-on-the-episode-s-page-tap.png](shots/097-phone-en-back-button-held-on-the-episode-s-page-tap.png) | 0.0 % | [097-phone-en-back-button-held-on-the-episode-s-page-long.png](shots/097-phone-en-back-button-held-on-the-episode-s-page-long.png) | 0.0 % | closed | not needed |
| phone-en | the podcast's page | back of com.google.android.apps.nexuslauncher at 228, 2337 | [098-phone-en-before-the-back-button-the-podcast-s-page.png](shots/098-phone-en-before-the-back-button-the-podcast-s-page.png) | [099-phone-en-back-button-held-on-the-podcast-s-page-tap.png](shots/099-phone-en-back-button-held-on-the-podcast-s-page-tap.png) | 0.0 % | [099-phone-en-back-button-held-on-the-podcast-s-page-long.png](shots/099-phone-en-back-button-held-on-the-podcast-s-page-long.png) | 0.0 % | closed | not needed |

## The system's ANRs and crashes (the emulator's own: recorded, the step tried once more)

| pass | step | what | whose | seen | how |
|------|------|------|-------|------|-----|
| phone-en | 1 | ANR | com.google.android.gms.persistent | Reason: executing service com.google.android.gms/.chimera.PersistentInternalBoundBrokerService, waited 21382ms | log |

## Steps

| # | pass | step | result | screenshot | note |
|---|------|------|--------|------------|------|
| 1 | phone-en | Launch (phone) | ok | [001-phone-en-launch-phone.png](shots/001-phone-en-launch-phone.png) |  |
| 2 | phone-en | First run step 1 (Continue) | ok | [002-phone-en-first-run-step-1-continue.png](shots/002-phone-en-first-run-step-1-continue.png) |  |
| 3 | phone-en | First run step 2 (Continue · 2 sources) | ok | [003-phone-en-first-run-step-2-continue-2-sources.png](shots/003-phone-en-first-run-step-2-continue-2-sources.png) |  |
| 4 | phone-en | First run step 3 (Continue) | ok | [004-phone-en-first-run-step-3-continue.png](shots/004-phone-en-first-run-step-3-continue.png) |  |
| 5 | phone-en | First run step 4 (Start) | ok | [005-phone-en-first-run-step-4-start.png](shots/005-phone-en-first-run-step-4-start.png) |  |
| 6 | phone-en | After the first run (phone) | ok | [006-phone-en-after-the-first-run-phone.png](shots/006-phone-en-after-the-first-run-phone.png) |  |
| 7 | phone-en | Open Music | ok | [007-phone-en-open-music.png](shots/007-phone-en-open-music.png) |  |
| 8 | phone-en | Open Podcasts | ok | [008-phone-en-open-podcasts.png](shots/008-phone-en-open-podcasts.png) |  |
| 9 | phone-en | Open Radio | ok | [009-phone-en-open-radio.png](shots/009-phone-en-open-radio.png) |  |
| 10 | phone-en | Open More (overflow) | ok | [010-phone-en-open-more-overflow.png](shots/010-phone-en-open-more-overflow.png) |  |
| 11 | phone-en | Open This device | ok | [011-phone-en-open-this-device.png](shots/011-phone-en-open-this-device.png) |  |
| 12 | phone-en | Open More (overflow) | ok | [012-phone-en-open-more-overflow.png](shots/012-phone-en-open-more-overflow.png) |  |
| 13 | phone-en | Open Network | ok | [013-phone-en-open-network.png](shots/013-phone-en-open-network.png) |  |
| 14 | phone-en | Open More (overflow) | ok | [014-phone-en-open-more-overflow.png](shots/014-phone-en-open-more-overflow.png) |  |
| 15 | phone-en | Open Streams | ok | [015-phone-en-open-streams.png](shots/015-phone-en-open-streams.png) |  |
| 16 | phone-en | Open More (overflow) | ok | [016-phone-en-open-more-overflow.png](shots/016-phone-en-open-more-overflow.png) |  |
| 17 | phone-en | Open Downloads | ok | [017-phone-en-open-downloads.png](shots/017-phone-en-open-downloads.png) |  |
| 18 | phone-en | Open More (overflow) | ok | [018-phone-en-open-more-overflow.png](shots/018-phone-en-open-more-overflow.png) |  |
| 19 | phone-en | Open Playlists | ok | [019-phone-en-open-playlists.png](shots/019-phone-en-open-playlists.png) |  |
| 20 | phone-en | Open More (overflow) | ok | [020-phone-en-open-more-overflow.png](shots/020-phone-en-open-more-overflow.png) |  |
| 21 | phone-en | Open Copy to Walkman | ok | [021-phone-en-open-copy-to-walkman.png](shots/021-phone-en-open-copy-to-walkman.png) |  |
| 22 | phone-en | Open More (overflow) | ok | [022-phone-en-open-more-overflow.png](shots/022-phone-en-open-more-overflow.png) |  |
| 23 | phone-en | Settings | ok | [023-phone-en-settings.png](shots/023-phone-en-settings.png) |  |
| 24 | phone-en | Settings scroll 1 | ok | [024-phone-en-settings-scroll-1.png](shots/024-phone-en-settings-scroll-1.png) |  |
| 25 | phone-en | Settings scroll 2 | ok | [025-phone-en-settings-scroll-2.png](shots/025-phone-en-settings-scroll-2.png) |  |
| 26 | phone-en | Settings scroll 3 | ok | [026-phone-en-settings-scroll-3.png](shots/026-phone-en-settings-scroll-3.png) |  |
| 27 | phone-en | Settings scroll 4 | ok | [027-phone-en-settings-scroll-4.png](shots/027-phone-en-settings-scroll-4.png) |  |
| 28 | phone-en | Settings scroll 5 | ok | [028-phone-en-settings-scroll-5.png](shots/028-phone-en-settings-scroll-5.png) |  |
| 29 | phone-en | Settings scroll 6 | ok | [029-phone-en-settings-scroll-6.png](shots/029-phone-en-settings-scroll-6.png) |  |
| 30 | phone-en | Settings scroll 7 | ok | [030-phone-en-settings-scroll-7.png](shots/030-phone-en-settings-scroll-7.png) |  |
| 31 | phone-en | Settings scroll 8 | ok | [031-phone-en-settings-scroll-8.png](shots/031-phone-en-settings-scroll-8.png) |  |
| 32 | phone-en | Settings scroll 9 | ok | [032-phone-en-settings-scroll-9.png](shots/032-phone-en-settings-scroll-9.png) |  |
| 33 | phone-en | Settings scroll 10 | ok | [033-phone-en-settings-scroll-10.png](shots/033-phone-en-settings-scroll-10.png) |  |
| 34 | phone-en | 'Open the equaliser' not found: where the search ended | ok | [034-phone-en-open-the-equaliser-not-found-where-the-search-en.png](shots/034-phone-en-open-the-equaliser-not-found-where-the-search-en.png) |  |
| 35 | phone-en | Open About | ok | [035-phone-en-open-about.png](shots/035-phone-en-open-about.png) |  |
| 36 | phone-en | Back from About | ok | [036-phone-en-back-from-about.png](shots/036-phone-en-back-from-about.png) |  |
| 37 | phone-en | Open All settings | ok | [037-phone-en-open-all-settings.png](shots/037-phone-en-open-all-settings.png) |  |
| 38 | phone-en | Back from All settings | ok | [038-phone-en-back-from-all-settings.png](shots/038-phone-en-back-from-all-settings.png) |  |
| 39 | phone-en | Show the first run again | ok | [039-phone-en-show-the-first-run-again.png](shots/039-phone-en-show-the-first-run-again.png) |  |
| 40 | phone-en | First run again step 1 (Continue) | ok | [040-phone-en-first-run-again-step-1-continue.png](shots/040-phone-en-first-run-again-step-1-continue.png) |  |
| 41 | phone-en | First run again step 2 (Continue · 2 sources) | ok | [041-phone-en-first-run-again-step-2-continue-2-sources.png](shots/041-phone-en-first-run-again-step-2-continue-2-sources.png) |  |
| 42 | phone-en | First run again step 3 (Continue) | ok | [042-phone-en-first-run-again-step-3-continue.png](shots/042-phone-en-first-run-again-step-3-continue.png) |  |
| 43 | phone-en | First run again step 4 (Start) | ok | [043-phone-en-first-run-again-step-4-start.png](shots/043-phone-en-first-run-again-step-4-start.png) |  |
| 44 | phone-en | After the scan | ok | [044-phone-en-after-the-scan.png](shots/044-phone-en-after-the-scan.png) |  |
| 45 | phone-en | Cold start: the Music's list | ok | [045-phone-en-cold-start-the-music-s-list.png](shots/045-phone-en-cold-start-the-music-s-list.png) | 4 rows seen 4.0 s after am start; list on screen 1409 ms after the process started (65 tracks, kept list); first frame 1364 ms (am start) |
| 46 | phone-en | Reopen Music | ok | [046-phone-en-reopen-music.png](shots/046-phone-en-reopen-music.png) |  |
| 47 | phone-en | Reopen Podcasts | ok | [047-phone-en-reopen-podcasts.png](shots/047-phone-en-reopen-podcasts.png) |  |
| 48 | phone-en | Reopen Radio | ok | [048-phone-en-reopen-radio.png](shots/048-phone-en-reopen-radio.png) |  |
| 49 | phone-en | Open More (overflow) | ok | [049-phone-en-open-more-overflow.png](shots/049-phone-en-open-more-overflow.png) |  |
| 50 | phone-en | Reopen This device | ok | [050-phone-en-reopen-this-device.png](shots/050-phone-en-reopen-this-device.png) |  |
| 51 | phone-en | Open More (overflow) | ok | [051-phone-en-open-more-overflow.png](shots/051-phone-en-open-more-overflow.png) |  |
| 52 | phone-en | Reopen Network | ok | [052-phone-en-reopen-network.png](shots/052-phone-en-reopen-network.png) |  |
| 53 | phone-en | Open More (overflow) | ok | [053-phone-en-open-more-overflow.png](shots/053-phone-en-open-more-overflow.png) |  |
| 54 | phone-en | Reopen Streams | ok | [054-phone-en-reopen-streams.png](shots/054-phone-en-reopen-streams.png) |  |
| 55 | phone-en | Open More (overflow) | ok | [055-phone-en-open-more-overflow.png](shots/055-phone-en-open-more-overflow.png) |  |
| 56 | phone-en | Reopen Downloads | ok | [056-phone-en-reopen-downloads.png](shots/056-phone-en-reopen-downloads.png) |  |
| 57 | phone-en | Open More (overflow) | ok | [057-phone-en-open-more-overflow.png](shots/057-phone-en-open-more-overflow.png) |  |
| 58 | phone-en | Reopen Playlists | ok | [058-phone-en-reopen-playlists.png](shots/058-phone-en-reopen-playlists.png) |  |
| 59 | phone-en | Open More (overflow) | ok | [059-phone-en-open-more-overflow.png](shots/059-phone-en-open-more-overflow.png) |  |
| 60 | phone-en | Reopen Copy to Walkman | ok | [060-phone-en-reopen-copy-to-walkman.png](shots/060-phone-en-reopen-copy-to-walkman.png) |  |
| 61 | phone-en | Open More (overflow) | ok | [061-phone-en-open-more-overflow.png](shots/061-phone-en-open-more-overflow.png) |  |
| 62 | phone-en | Music | ok | [062-phone-en-music.png](shots/062-phone-en-music.png) |  |
| 63 | phone-en | Music: Tracks | ok | [063-phone-en-music-tracks.png](shots/063-phone-en-music-tracks.png) |  |
| 64 | phone-en | A track's ⋯ (More actions for Profile track 1.1) | ok | [064-phone-en-a-track-s-more-actions-for-profile-track-1-1.png](shots/064-phone-en-a-track-s-more-actions-for-profile-track-1-1.png) |  |
| 65 | phone-en | Back from the track's sheet | ok | [065-phone-en-back-from-the-track-s-sheet.png](shots/065-phone-en-back-from-the-track-s-sheet.png) |  |
| 66 | phone-en | A track's ⋯ again | ok | [066-phone-en-a-track-s-again.png](shots/066-phone-en-a-track-s-again.png) |  |
| 67 | phone-en | Drag the sheet down from its middle | ok | [067-phone-en-drag-the-sheet-down-from-its-middle.png](shots/067-phone-en-drag-the-sheet-down-from-its-middle.png) |  |
| 68 | phone-en | Music | ok | [068-phone-en-music.png](shots/068-phone-en-music.png) |  |
| 69 | phone-en | Music | ok | [069-phone-en-music.png](shots/069-phone-en-music.png) |  |
| 70 | phone-en | Music: Tracks | ok | [070-phone-en-music-tracks.png](shots/070-phone-en-music-tracks.png) |  |
| 71 | phone-en | Bottom bar ⋯ | ok | [071-phone-en-bottom-bar.png](shots/071-phone-en-bottom-bar.png) |  |
| 72 | phone-en | Settings from More | ok | [072-phone-en-settings-from-more.png](shots/072-phone-en-settings-from-more.png) |  |
| 73 | phone-en | Scrolled (top bar) | ok | [073-phone-en-scrolled-top-bar.png](shots/073-phone-en-scrolled-top-bar.png) |  |
| 74 | phone-en | Back from Settings | ok | [074-phone-en-back-from-settings.png](shots/074-phone-en-back-from-settings.png) |  |
| 75 | phone-en | Settings from More again | ok | [075-phone-en-settings-from-more-again.png](shots/075-phone-en-settings-from-more-again.png) |  |
| 76 | phone-en | The back arrow | ok | [076-phone-en-the-back-arrow.png](shots/076-phone-en-the-back-arrow.png) |  |
| 77 | phone-en | Music | ok | [077-phone-en-music.png](shots/077-phone-en-music.png) |  |
| 78 | phone-en | Music: Tracks | ok | [078-phone-en-music-tracks.png](shots/078-phone-en-music-tracks.png) |  |
| 79 | phone-en | Music list scroll (after the scroll) | ok | [079-phone-en-music-list-scroll-after-the-scroll.png](shots/079-phone-en-music-list-scroll-after-the-scroll.png) |  |
| 80 | phone-en | Play Profile track 1.1 | ok | [080-phone-en-play-profile-track-1-1.png](shots/080-phone-en-play-profile-track-1-1.png) |  |
| 81 | phone-en | Drag the mini player up | ok | [081-phone-en-drag-the-mini-player-up.png](shots/081-phone-en-drag-the-mini-player-up.png) |  |
| 82 | phone-en | Drag the full player down | ok | [082-phone-en-drag-the-full-player-down.png](shots/082-phone-en-drag-the-full-player-down.png) |  |
| 83 | phone-en | Swipe the mini player sideways | ok | [083-phone-en-swipe-the-mini-player-sideways.png](shots/083-phone-en-swipe-the-mini-player-sideways.png) |  |
| 84 | phone-en | Swipe along the bar's waveform | ok | [084-phone-en-swipe-along-the-bar-s-waveform.png](shots/084-phone-en-swipe-along-the-bar-s-waveform.png) |  |
| 85 | phone-en | A tap on the mini player | ok | [085-phone-en-a-tap-on-the-mini-player.png](shots/085-phone-en-a-tap-on-the-mini-player.png) |  |
| 86 | phone-en | Before the Back button: the full player | ok | [086-phone-en-before-the-back-button-the-full-player.png](shots/086-phone-en-before-the-back-button-the-full-player.png) |  |
| 87 | phone-en | The Back button held on the full player, then let go | ok | [087-phone-en-the-back-button-held-on-the-full-player-then-let.png](shots/087-phone-en-the-back-button-held-on-the-full-player-then-let.png) |  |
| 88 | phone-en | Podcasts | ok | [088-phone-en-podcasts.png](shots/088-phone-en-podcasts.png) |  |
| 89 | phone-en | Podcasts: Subscriptions | ok | [089-phone-en-podcasts-subscriptions.png](shots/089-phone-en-podcasts-subscriptions.png) |  |
| 90 | phone-en | The Podcasts' ⋮ | ok | [090-phone-en-the-podcasts.png](shots/090-phone-en-the-podcasts.png) |  |
| 91 | phone-en | Add a podcast by its address | ok | [091-phone-en-add-a-podcast-by-its-address.png](shots/091-phone-en-add-a-podcast-by-its-address.png) |  |
| 92 | phone-en | The feed's address typed | ok | [092-phone-en-the-feed-s-address-typed.png](shots/092-phone-en-the-feed-s-address-typed.png) |  |
| 93 | phone-en | Subscribe | ok | [093-phone-en-subscribe.png](shots/093-phone-en-subscribe.png) |  |
| 94 | phone-en | Followed | ok | [094-phone-en-followed.png](shots/094-phone-en-followed.png) |  |
| 95 | phone-en | Episode page (the play button watched) | ok | [095-phone-en-episode-page-the-play-button-watched.png](shots/095-phone-en-episode-page-the-play-button-watched.png) |  |
| 96 | phone-en | Before the Back button: the episode's page | ok | [096-phone-en-before-the-back-button-the-episode-s-page.png](shots/096-phone-en-before-the-back-button-the-episode-s-page.png) |  |
| 97 | phone-en | The Back button held on the episode's page, then let go | ok | [097-phone-en-the-back-button-held-on-the-episode-s-page-then-.png](shots/097-phone-en-the-back-button-held-on-the-episode-s-page-then-.png) |  |
| 98 | phone-en | Before the Back button: the podcast's page | ok | [098-phone-en-before-the-back-button-the-podcast-s-page.png](shots/098-phone-en-before-the-back-button-the-podcast-s-page.png) |  |
| 99 | phone-en | The Back button held on the podcast's page, then let go | ok | [099-phone-en-the-back-button-held-on-the-podcast-s-page-then-.png](shots/099-phone-en-the-back-button-held-on-the-podcast-s-page-then-.png) |  |
| 100 | phone-en | Radio | ok | [100-phone-en-radio.png](shots/100-phone-en-radio.png) |  |
| 101 | phone-en | Music | ok | [101-phone-en-music.png](shots/101-phone-en-music.png) |  |
| 102 | phone-en | Music: Tracks | ok | [102-phone-en-music-tracks.png](shots/102-phone-en-music-tracks.png) |  |
| 103 | phone-en | Search: track | ok | [103-phone-en-search-track.png](shots/103-phone-en-search-track.png) |  |
| 104 | phone-en | Bottom chrome: animations removed | ok | [104-phone-en-bottom-chrome-animations-removed.png](shots/104-phone-en-bottom-chrome-animations-removed.png) |  |
| 105 | phone-en | Bottom chrome: animations on over the still page | ok | [105-phone-en-bottom-chrome-animations-on-over-the-still-page.png](shots/105-phone-en-bottom-chrome-animations-on-over-the-still-page.png) |  |
| 106 | phone-en | Bottom chrome: the results moved under it | ok | [106-phone-en-bottom-chrome-the-results-moved-under-it.png](shots/106-phone-en-bottom-chrome-the-results-moved-under-it.png) |  |
| 107 | phone-en | Bottom chrome: a cold start | ok | [107-phone-en-bottom-chrome-a-cold-start.png](shots/107-phone-en-bottom-chrome-a-cold-start.png) |  |
| 108 | phone-en | Android Auto's tree read by a MediaBrowserCompat | ok | [108-phone-en-android-auto-s-tree-read-by-a-mediabrowsercompat.png](shots/108-phone-en-android-auto-s-tree-read-by-a-mediabrowsercompat.png) | AutoBrowseTest: app.nagmedar.macrobenchmark.AutoBrowseTest:. Time: 2.898 OK (1 test) |
| 109 | phone-en | Open This device | ok | [109-phone-en-open-this-device.png](shots/109-phone-en-open-this-device.png) |  |
| 110 | phone-en | Open Internal storage | ok | [110-phone-en-open-internal-storage.png](shots/110-phone-en-open-internal-storage.png) |  |
| 111 | phone-en | Open its Music folder | ok | [111-phone-en-open-its-music-folder.png](shots/111-phone-en-open-its-music-folder.png) |  |
| 112 | phone-en | Play tone.mp3 from the folder | ok | [112-phone-en-play-tone-mp3-from-the-folder.png](shots/112-phone-en-play-tone-mp3-from-the-folder.png) |  |
| 113 | phone-en | Back (up to Internal storage) | ok | [113-phone-en-back-up-to-internal-storage.png](shots/113-phone-en-back-up-to-internal-storage.png) |  |
| 114 | phone-en | Sort menu | ok | [114-phone-en-sort-menu.png](shots/114-phone-en-sort-menu.png) |  |
| 115 | phone-en | Sort menu: By size | ok | [115-phone-en-sort-menu-by-size.png](shots/115-phone-en-sort-menu-by-size.png) |  |
| 116 | phone-en | Sort menu | ok | [116-phone-en-sort-menu.png](shots/116-phone-en-sort-menu.png) |  |
| 117 | phone-en | Sort menu: By name | ok | [117-phone-en-sort-menu-by-name.png](shots/117-phone-en-sort-menu-by-name.png) |  |
| 118 | phone-en | Sort menu | ok | [118-phone-en-sort-menu.png](shots/118-phone-en-sort-menu.png) |  |
| 119 | phone-en | Sort menu: Show hidden files | ok | [119-phone-en-sort-menu-show-hidden-files.png](shots/119-phone-en-sort-menu-show-hidden-files.png) |  |
| 120 | phone-en | Sort menu | ok | [120-phone-en-sort-menu.png](shots/120-phone-en-sort-menu.png) |  |
| 121 | phone-en | Sort menu: Show hidden files | ok | [121-phone-en-sort-menu-show-hidden-files.png](shots/121-phone-en-sort-menu-show-hidden-files.png) |  |
| 122 | phone-en | Back (to the places) | ok | [122-phone-en-back-to-the-places.png](shots/122-phone-en-back-to-the-places.png) |  |
| 123 | phone-en | Open Internal storage again | ok | [123-phone-en-open-internal-storage-again.png](shots/123-phone-en-open-internal-storage-again.png) |  |
| 124 | phone-en | Open the Music folder again | ok | [124-phone-en-open-the-music-folder-again.png](shots/124-phone-en-open-the-music-folder-again.png) |  |
| 125 | phone-en | Home with the folder open | warn | [125-phone-en-home-with-the-folder-open.png](shots/125-phone-en-home-with-the-folder-open.png) | the app is not in the foreground (windows: com.google.android.apps.nexuslauncher, com.google.android.deskclock, com.google.android.googlequicksearchbox) |
| 126 | phone-en | Back in the app with the folder open | ok | [126-phone-en-back-in-the-app-with-the-folder-open.png](shots/126-phone-en-back-in-the-app-with-the-folder-open.png) |  |
| 127 | phone-en | Rotated with the folder open | ok | [127-phone-en-rotated-with-the-folder-open.png](shots/127-phone-en-rotated-with-the-folder-open.png) |  |
| 128 | phone-en | The bar's open button | ok | [128-phone-en-the-bar-s-open-button.png](shots/128-phone-en-the-bar-s-open-button.png) |  |
| 129 | phone-en | The big player (screenshot) | ok | [129-phone-en-the-big-player-screenshot.png](shots/129-phone-en-the-big-player-screenshot.png) |  |
| 130 | phone-en | Back: the big player closes | ok | [130-phone-en-back-the-big-player-closes.png](shots/130-phone-en-back-the-big-player-closes.png) |  |
| 131 | phone-en | Rotated back with the folder open | ok | [131-phone-en-rotated-back-with-the-folder-open.png](shots/131-phone-en-rotated-back-with-the-folder-open.png) |  |
| 132 | phone-en | Back (up to the drive) | ok | [132-phone-en-back-up-to-the-drive.png](shots/132-phone-en-back-up-to-the-drive.png) |  |
| 133 | phone-en | Back (to the places) | ok | [133-phone-en-back-to-the-places.png](shots/133-phone-en-back-to-the-places.png) |  |
| 134 | phone-en | Open the audio file | ok | [134-phone-en-open-the-audio-file.png](shots/134-phone-en-open-the-audio-file.png) | Starting: Intent { act=android.intent.action.VIEW dat=file:///... typ=audio/mpeg pkg=app.nagmedar.debug } |
| 135 | phone-en | Playing the audio file | ok | [135-phone-en-playing-the-audio-file.png](shots/135-phone-en-playing-the-audio-file.png) |  |
| 136 | phone-en | Back from the audio file | ok | [136-phone-en-back-from-the-audio-file.png](shots/136-phone-en-back-from-the-audio-file.png) |  |
| 137 | phone-en | Home during playback | warn | [137-phone-en-home-during-playback.png](shots/137-phone-en-home-during-playback.png) | the app is not in the foreground (windows: com.google.android.apps.nexuslauncher, com.google.android.deskclock, com.google.android.googlequicksearchbox) |
| 138 | phone-en | Back to the app after playback | ok | [138-phone-en-back-to-the-app-after-playback.png](shots/138-phone-en-back-to-the-app-after-playback.png) |  |
| 139 | phone-en | Command palette (Ctrl+K) | ok | [139-phone-en-command-palette-ctrl-k.png](shots/139-phone-en-command-palette-ctrl-k.png) |  |
| 140 | phone-en | Palette query | ok | [140-phone-en-palette-query.png](shots/140-phone-en-palette-query.png) |  |
| 141 | phone-en | Palette: select the first result | ok | [141-phone-en-palette-select-the-first-result.png](shots/141-phone-en-palette-select-the-first-result.png) |  |
| 142 | phone-en | Escape | ok | [142-phone-en-escape.png](shots/142-phone-en-escape.png) |  |
| 143 | phone-en | Shortcut list (Ctrl+/) | ok | [143-phone-en-shortcut-list-ctrl.png](shots/143-phone-en-shortcut-list-ctrl.png) |  |
| 144 | phone-en | Settings (Ctrl+,) | ok | [144-phone-en-settings-ctrl.png](shots/144-phone-en-settings-ctrl.png) |  |
| 145 | phone-en | Rotated to landscape | ok | [145-phone-en-rotated-to-landscape.png](shots/145-phone-en-rotated-to-landscape.png) |  |
| 146 | phone-en | Rotated back | ok | [146-phone-en-rotated-back.png](shots/146-phone-en-rotated-back.png) |  |
| 147 | phone-en | In the background (home screen) | warn | [147-phone-en-in-the-background-home-screen.png](shots/147-phone-en-in-the-background-home-screen.png) | the app is not in the foreground (windows: com.google.android.apps.nexuslauncher, com.google.android.deskclock, com.google.android.googlequicksearchbox) |
| 148 | phone-en | Foreground again | ok | [148-phone-en-foreground-again.png](shots/148-phone-en-foreground-again.png) |  |
| 149 | phone-en | After a memory-trim request | ok | [149-phone-en-after-a-memory-trim-request.png](shots/149-phone-en-after-a-memory-trim-request.png) |  |
| 150 | phone-en | Cold start after the process was killed | ok | [150-phone-en-cold-start-after-the-process-was-killed.png](shots/150-phone-en-cold-start-after-the-process-was-killed.png) |  |
| 151 | phone-en | Podcasts | ok | [151-phone-en-podcasts.png](shots/151-phone-en-podcasts.png) |  |
| 152 | phone-en | The podcast's page | ok | [152-phone-en-the-podcast-s-page.png](shots/152-phone-en-the-podcast-s-page.png) |  |
| 153 | phone-en | An episode's page (to play it) | ok | [153-phone-en-an-episode-s-page-to-play-it.png](shots/153-phone-en-an-episode-s-page-to-play-it.png) |  |
| 154 | phone-en | Play the episode | ok | [154-phone-en-play-the-episode.png](shots/154-phone-en-play-the-episode.png) |  |
| 155 | phone-en | The episode plays | ok | [155-phone-en-the-episode-plays.png](shots/155-phone-en-the-episode-plays.png) |  |
| 156 | phone-en | Pause the episode | ok | [156-phone-en-pause-the-episode.png](shots/156-phone-en-pause-the-episode.png) |  |
| 157 | phone-en | Back from the episode | ok | [157-phone-en-back-from-the-episode.png](shots/157-phone-en-back-from-the-episode.png) |  |
| 158 | phone-en | Back from the podcast | ok | [158-phone-en-back-from-the-podcast.png](shots/158-phone-en-back-from-the-podcast.png) |  |

## Warnings

- [phone-en] no 'Open the equaliser' control found in Settings
- [phone-en] Music list scroll: 77.1 % janky frames (over 40 %; informational on an emulator)
- [phone-en] player drag up: 100.0 % janky frames (over 40 %; informational on an emulator)
- [phone-en] player drag down: 100.0 % janky frames (over 40 %; informational on an emulator)

### Missing native libraries (arm64-only libraries on an x86_64 emulator)

No link errors were logged.

### StrictMode violations: 0 (the app's; by the system's policy for a debuggable app)


### Error-level log lines of the app (top 25)

- 3x `VLC/LibVLC/Util: WARNING: Can't find shared library`
- 2x `ActivityThread: Failed to find provider info for androidx.car.app.connection`
- 1x `VLC: [000074e376644450/136f] libvlc access: cannot open file /storage/emulated/0/Android/obb/ (Permission denied)`
- 1x `VLC: [000074e3c66c3b50/136f] libvlc input: Your media can't be opened`
- 1x `VLC: [000074e3c66c3b50/136f] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/obb/'. Check the log for details.`
- 1x `VLC: [000074e3766447b0/1372] libvlc access: cannot open file /storage/emulated/0/Android/data/ (Permission denied)`
- 1x `VLC: [000074e3c66c3b50/1372] libvlc input: Your media can't be opened`
- 1x `VLC: [000074e3c66c3b50/1372] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/data/'. Check the log for details.`
- 1x `VLC: [000074e37662dc50/206d] libvlc access: cannot open file /storage/emulated/0/Android/obb/ (Permission denied)`
- 1x `VLC: [000074e3c67392a0/206d] libvlc input: Your media can't be opened`
- 1x `VLC: [000074e3c67392a0/206d] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/obb/'. Check the log for details.`
- 1x `VLC: [000074e37662dc50/206f] libvlc access: cannot open file /storage/emulated/0/Android/data/ (Permission denied)`
- 1x `VLC: [000074e3c67392a0/206f] libvlc input: Your media can't be opened`
- 1x `VLC: [000074e3c67392a0/206f] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/data/'. Check the log for details.`
