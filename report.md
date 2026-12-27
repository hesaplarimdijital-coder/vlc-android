# Emulator smoke test: passed

- app: `app.nagmedar.debug`, APK `personal`
- installed: versionCode=14010608 minSdk=34 targetSdk=37; versionName=1.6.0; pkgFlags=[ HAS_CODE ALLOW_CLEAR_USER_DATA ALLOW_BACKUP LARGE_HEAP ]
- device: model=sdk_gphone64_x86_64, sdk=35, abi=x86_64, build=sdk_gphone64_x86_64-userdebug 15 AE3A.240806.043 12960925 dev-keys, size=Physical size: 2560x1600, density=Physical density: 320
- source: 3eef7ba6fcee4819ba2511feda065cd9719c997e (3eef7ba6fcee4819ba2511feda065cd9719c997e, personal build, API 35, tablet), run 52081806439
- passes: tablet-en,workstation,phone-tr
- 149 steps in 27 min 5 s; 0 crash/ANR finding(s), 0 driver error(s), 0 StrictMode violation(s), 0 of 91 1.0 checks failed; 0 ANR/crash of the system (the emulator's, not failures)

## 1.0 checks

| pass | step | check | result | seen |
|------|------|-------|--------|------|
| tablet-en | 40 | Settings has 'About and licences' | ok |  |
| tablet-en | 41 | 'About and licences' opens its page | ok |  |
| tablet-en | 42 | Back from 'About and licences' shows Settings | ok |  |
| tablet-en | 42 | Settings has 'All settings' | ok |  |
| tablet-en | 43 | 'All settings' opens its page | ok |  |
| tablet-en | 44 | Back from 'All settings' shows Settings | ok |  |
| workstation | 46 | Settings shows the first-run steps again | ok |  |
| workstation | 53 | the Music shows the inspector | ok |  |
| workstation | 54 | Ctrl+I hides the inspector | ok |  |
| workstation | 55 | Ctrl+I shows the inspector again | ok |  |
| workstation | 55 | the table's column titles | ok | Title, Artist, Album, Duration |
| workstation | 56 | the column chooser opens | ok |  |
| workstation | 57 | Escape closes the column chooser | ok |  |
| workstation | 58 | This device is found (⋯ or the sidebar) | ok |  |
| workstation | 59 | This device lists the places, the internal storage first | ok |  |
| workstation | 60 | Internal storage opens and lists its folders (Music among them) | ok | rows: Alarms, Android, Audiobooks, Changed, DCIM, Dec 27, 2026 8:51 AM, Dec 27, 2026 8:59 AM, Documents, Download, Movies, Music, Name |
| workstation | 61 | the Music folder lists the walk's files (tone.mp3) | ok |  |
| workstation | 62 | a file of the folder plays | ok | transport bar: Smoke tone |
| workstation | 62 | the transport bar's open button | ok |  |
| workstation | 63 | the bar's open button opens the Music's panel on what plays | ok | panel True, the file named in it True |
| workstation | 63 | the big player stays closed on a tablet | ok |  |
| workstation | 63 | no player bar on the Music while its panel shows | ok |  |
| workstation | 63 | the panel's player has all its buttons and its seek bar | ok | missing: none |
| workstation | 64 | the panel's button pauses the file | ok |  |
| workstation | 65 | the panel's button plays it again | ok |  |
| workstation | 66 | the player bar comes back when the panel is hidden | ok |  |
| workstation | 67 | the open button shows the hidden panel again | ok |  |
| workstation | 68 | This device keeps its open folder while the Music shows | ok |  |
| workstation | 68 | the trail names the drive | ok |  |
| workstation | 69 | back up at the drive, its folders listed | ok |  |
| workstation | 69 | the sort menu's button | ok |  |
| workstation | 70 | the sort menu lists the orders and the hidden files | ok |  |
| workstation | 71 | after 'By size' the drive still lists its folders | ok |  |
| workstation | 71 | the sort menu's button | ok |  |
| workstation | 72 | the sort menu lists the orders and the hidden files | ok |  |
| workstation | 73 | after 'By name' the drive still lists its folders | ok |  |
| workstation | 73 | the sort menu's button | ok |  |
| workstation | 74 | the sort menu lists the orders and the hidden files | ok |  |
| workstation | 75 | after 'Show hidden files' the drive still lists its folders | ok |  |
| workstation | 75 | the sort menu's button | ok |  |
| workstation | 76 | the sort menu lists the orders and the hidden files | ok |  |
| workstation | 77 | after 'Show hidden files' the drive still lists its folders | ok |  |
| workstation | 77 | the places stay beside the folder | ok |  |
| workstation | 80 | after Home the folder is still open | ok |  |
| workstation | 81 | rotated, the folder is still open | ok |  |
| workstation | 82 | rotated back, the folder is still open | ok |  |
| phone-tr | 84 | bottom bar is Müzik · Podcastler · Radyo · Daha fazla | ok | seen: Müzik · Podcastler · Radyo · Daha fazla |
| phone-tr | 84 | the phone's Music page is the design's: its chips at the top, no top bar, the header with its tabs | ok | chips [True, True], top bar title False, header True, tabs True |
| phone-tr | 86 | ⋯ in the bottom bar | ok |  |
| phone-tr | 87 | ⋯ opens the More page | ok | seen: İndirmeler, Ayarlar, Çalma listeleri |
| phone-tr | 87 | Settings on the More page | ok |  |
| phone-tr | 88 | Settings is a page of its own: no bottom bar | ok | bottom bar: none |
| phone-tr | 88 | Settings has a back arrow | ok |  |
| phone-tr | 89 | the top bar keeps its colour while the list scrolls | ok | at rest (238, 240, 236), while dragged (238, 240, 236), after (238, 240, 236) |
| phone-tr | 90 | Back from Settings shows More | ok | title: Kütüphane, Daha fazla |
| phone-tr | 92 | the back arrow returns to More | ok |  |
| phone-tr | 92 | Bu cihaz is found (⋯ or the sidebar) | ok |  |
| phone-tr | 93 | Bu cihaz lists the places, the internal storage first | ok |  |
| phone-tr | 94 | Dahili depolama opens and lists its folders (Music among them) | ok | rows: 27 Ara 2026 08:51, 27 Ara 2026 08:59, Ad, Alarms, Android, Audiobooks, DCIM, Daha fazla, Documents, Download, Movies, Music |
| phone-tr | 95 | the Music folder lists the walk's files (tone.mp3) | ok |  |
| phone-tr | 96 | a file of the folder plays | ok | mini player |
| phone-tr | 97 | back up at the drive, its folders listed | ok |  |
| phone-tr | 97 | the sort menu's button | ok |  |
| phone-tr | 98 | the sort menu lists the orders and the hidden files | ok |  |
| phone-tr | 99 | after 'Boyuta göre' the drive still lists its folders | ok |  |
| phone-tr | 99 | the sort menu's button | ok |  |
| phone-tr | 100 | the sort menu lists the orders and the hidden files | ok |  |
| phone-tr | 101 | after 'Ada göre' the drive still lists its folders | ok |  |
| phone-tr | 101 | the sort menu's button | ok |  |
| phone-tr | 102 | the sort menu lists the orders and the hidden files | ok |  |
| phone-tr | 103 | after 'Gizli dosyaları göster' the drive still lists its folders | ok |  |
| phone-tr | 103 | the sort menu's button | ok |  |
| phone-tr | 104 | the sort menu lists the orders and the hidden files | ok |  |
| phone-tr | 105 | after 'Gizli dosyaları göster' the drive still lists its folders | ok |  |
| phone-tr | 106 | Back goes on to the places | ok |  |
| phone-tr | 110 | after Home the folder is still open | ok |  |
| phone-tr | 111 | rotated, the folder is still open | ok |  |
| phone-tr | 111 | the transport bar's open button | ok |  |
| phone-tr | 112 | the bar's open button opens the big player | ok |  |
| phone-tr | 112 | the big player covers the window | ok | player (0, 63, 2400, 1080) in 2400x1080 |
| phone-tr | 112 | the bars stand aside under it | ok |  |
| phone-tr | 114 | Back closes the big player | ok |  |
| phone-tr | 114 | the bar is back after the big player | ok |  |
| phone-tr | 115 | rotated back, the folder is still open | ok |  |
| phone-tr | 145 | Settings has 'Hakkında ve lisanslar' | ok |  |
| phone-tr | 146 | 'Hakkında ve lisanslar' opens its page | ok |  |
| phone-tr | 147 | Back from 'Hakkında ve lisanslar' shows Settings | ok |  |
| phone-tr | 147 | Settings has 'Tüm ayarlar' | ok |  |
| phone-tr | 148 | 'Tüm ayarlar' opens its page | ok |  |
| phone-tr | 149 | Back from 'Tüm ayarlar' shows Settings | ok |  |
| all | 149 | no film, series, video, Home, TV Lab or Whisper words on the app's screens | ok |  |

## Frames (dumpsys gfxinfo; informational on an emulator, over 40 % janky is flagged)

| pass | step | gesture | frames | janky | 50th | 90th | 95th | 99th |
|------|------|---------|--------|-------|------|------|------|------|
| workstation | 57 | Music table scroll (tablet) | 48 | 100.0 % **(over 40 %)** | 101 ms | 150 ms | 150 ms | 200 ms |

## The system's ANRs and crashes (the emulator's own: recorded, the step tried once more)

None.

## Steps

| # | pass | step | result | screenshot | note |
|---|------|------|--------|------------|------|
| 1 | tablet-en | Launch (first run) | ok | [001-tablet-en-launch-first-run.png](shots/001-tablet-en-launch-first-run.png) |  |
| 2 | tablet-en | First run step 1 (Continue) | ok | [002-tablet-en-first-run-step-1-continue.png](shots/002-tablet-en-first-run-step-1-continue.png) |  |
| 3 | tablet-en | First run step 2 (Continue · 1 source) | ok | [003-tablet-en-first-run-step-2-continue-1-source.png](shots/003-tablet-en-first-run-step-2-continue-1-source.png) |  |
| 4 | tablet-en | First run step 3 (Continue) | ok | [004-tablet-en-first-run-step-3-continue.png](shots/004-tablet-en-first-run-step-3-continue.png) |  |
| 5 | tablet-en | First run step 4 (Start) | ok | [005-tablet-en-first-run-step-4-start.png](shots/005-tablet-en-first-run-step-4-start.png) |  |
| 6 | tablet-en | After the first run | ok | [006-tablet-en-after-the-first-run.png](shots/006-tablet-en-after-the-first-run.png) |  |
| 7 | tablet-en | Open Music | ok | [007-tablet-en-open-music.png](shots/007-tablet-en-open-music.png) |  |
| 8 | tablet-en | Open Podcasts | ok | [008-tablet-en-open-podcasts.png](shots/008-tablet-en-open-podcasts.png) |  |
| 9 | tablet-en | Open Radio | ok | [009-tablet-en-open-radio.png](shots/009-tablet-en-open-radio.png) |  |
| 10 | tablet-en | Open This device | ok | [010-tablet-en-open-this-device.png](shots/010-tablet-en-open-this-device.png) |  |
| 11 | tablet-en | Open Network | ok | [011-tablet-en-open-network.png](shots/011-tablet-en-open-network.png) |  |
| 12 | tablet-en | Open Streams | ok | [012-tablet-en-open-streams.png](shots/012-tablet-en-open-streams.png) |  |
| 13 | tablet-en | Open Downloads | ok | [013-tablet-en-open-downloads.png](shots/013-tablet-en-open-downloads.png) |  |
| 14 | tablet-en | Open Playlists | ok | [014-tablet-en-open-playlists.png](shots/014-tablet-en-open-playlists.png) |  |
| 15 | tablet-en | Open Copy to Walkman | ok | [015-tablet-en-open-copy-to-walkman.png](shots/015-tablet-en-open-copy-to-walkman.png) |  |
| 16 | tablet-en | Settings | ok | [016-tablet-en-settings.png](shots/016-tablet-en-settings.png) |  |
| 17 | tablet-en | Settings scroll 1 | ok | [017-tablet-en-settings-scroll-1.png](shots/017-tablet-en-settings-scroll-1.png) |  |
| 18 | tablet-en | Settings scroll 2 | ok | [018-tablet-en-settings-scroll-2.png](shots/018-tablet-en-settings-scroll-2.png) |  |
| 19 | tablet-en | Settings scroll 3 | ok | [019-tablet-en-settings-scroll-3.png](shots/019-tablet-en-settings-scroll-3.png) |  |
| 20 | tablet-en | Settings scroll 4 | ok | [020-tablet-en-settings-scroll-4.png](shots/020-tablet-en-settings-scroll-4.png) |  |
| 21 | tablet-en | Settings scroll 5 | ok | [021-tablet-en-settings-scroll-5.png](shots/021-tablet-en-settings-scroll-5.png) |  |
| 22 | tablet-en | Settings scroll 6 | ok | [022-tablet-en-settings-scroll-6.png](shots/022-tablet-en-settings-scroll-6.png) |  |
| 23 | tablet-en | Settings scroll 7 | ok | [023-tablet-en-settings-scroll-7.png](shots/023-tablet-en-settings-scroll-7.png) |  |
| 24 | tablet-en | Settings scroll 8 | ok | [024-tablet-en-settings-scroll-8.png](shots/024-tablet-en-settings-scroll-8.png) |  |
| 25 | tablet-en | Settings scroll 9 | ok | [025-tablet-en-settings-scroll-9.png](shots/025-tablet-en-settings-scroll-9.png) |  |
| 26 | tablet-en | Settings scroll 10 | ok | [026-tablet-en-settings-scroll-10.png](shots/026-tablet-en-settings-scroll-10.png) |  |
| 27 | tablet-en | Settings scroll 11 | ok | [027-tablet-en-settings-scroll-11.png](shots/027-tablet-en-settings-scroll-11.png) |  |
| 28 | tablet-en | Settings scroll 12 | ok | [028-tablet-en-settings-scroll-12.png](shots/028-tablet-en-settings-scroll-12.png) |  |
| 29 | tablet-en | Settings scroll 13 | ok | [029-tablet-en-settings-scroll-13.png](shots/029-tablet-en-settings-scroll-13.png) |  |
| 30 | tablet-en | Settings scroll 14 | ok | [030-tablet-en-settings-scroll-14.png](shots/030-tablet-en-settings-scroll-14.png) |  |
| 31 | tablet-en | Settings scroll 15 | ok | [031-tablet-en-settings-scroll-15.png](shots/031-tablet-en-settings-scroll-15.png) |  |
| 32 | tablet-en | Settings scroll 16 | ok | [032-tablet-en-settings-scroll-16.png](shots/032-tablet-en-settings-scroll-16.png) |  |
| 33 | tablet-en | Settings scroll 17 | ok | [033-tablet-en-settings-scroll-17.png](shots/033-tablet-en-settings-scroll-17.png) |  |
| 34 | tablet-en | Settings scroll 18 | ok | [034-tablet-en-settings-scroll-18.png](shots/034-tablet-en-settings-scroll-18.png) |  |
| 35 | tablet-en | Settings scroll 19 | ok | [035-tablet-en-settings-scroll-19.png](shots/035-tablet-en-settings-scroll-19.png) |  |
| 36 | tablet-en | Settings scroll 20 | ok | [036-tablet-en-settings-scroll-20.png](shots/036-tablet-en-settings-scroll-20.png) |  |
| 37 | tablet-en | Settings scroll 21 | ok | [037-tablet-en-settings-scroll-21.png](shots/037-tablet-en-settings-scroll-21.png) |  |
| 38 | tablet-en | Settings scroll 22 | ok | [038-tablet-en-settings-scroll-22.png](shots/038-tablet-en-settings-scroll-22.png) |  |
| 39 | tablet-en | Settings scroll 23 | ok | [039-tablet-en-settings-scroll-23.png](shots/039-tablet-en-settings-scroll-23.png) |  |
| 40 | tablet-en | 'Open the equaliser' not found: where the search ended | ok | [040-tablet-en-open-the-equaliser-not-found-where-the-search-en.png](shots/040-tablet-en-open-the-equaliser-not-found-where-the-search-en.png) |  |
| 41 | tablet-en | Open About | ok | [041-tablet-en-open-about.png](shots/041-tablet-en-open-about.png) |  |
| 42 | tablet-en | Back from About | ok | [042-tablet-en-back-from-about.png](shots/042-tablet-en-back-from-about.png) |  |
| 43 | tablet-en | Open All settings | ok | [043-tablet-en-open-all-settings.png](shots/043-tablet-en-open-all-settings.png) |  |
| 44 | tablet-en | Back from All settings | ok | [044-tablet-en-back-from-all-settings.png](shots/044-tablet-en-back-from-all-settings.png) |  |
| 45 | workstation | Launch (the walk's media pushed) | ok | [045-workstation-launch-the-walk-s-media-pushed.png](shots/045-workstation-launch-the-walk-s-media-pushed.png) |  |
| 46 | workstation | Show the first run again | ok | [046-workstation-show-the-first-run-again.png](shots/046-workstation-show-the-first-run-again.png) |  |
| 47 | workstation | First run again step 1 (Continue) | ok | [047-workstation-first-run-again-step-1-continue.png](shots/047-workstation-first-run-again-step-1-continue.png) |  |
| 48 | workstation | First run again step 2 (Continue · 2 sources) | ok | [048-workstation-first-run-again-step-2-continue-2-sources.png](shots/048-workstation-first-run-again-step-2-continue-2-sources.png) |  |
| 49 | workstation | First run again step 3 (Continue) | ok | [049-workstation-first-run-again-step-3-continue.png](shots/049-workstation-first-run-again-step-3-continue.png) |  |
| 50 | workstation | First run again step 4 (Start) | ok | [050-workstation-first-run-again-step-4-start.png](shots/050-workstation-first-run-again-step-4-start.png) |  |
| 51 | workstation | After the scan | ok | [051-workstation-after-the-scan.png](shots/051-workstation-after-the-scan.png) |  |
| 52 | workstation | Music | ok | [052-workstation-music.png](shots/052-workstation-music.png) |  |
| 53 | workstation | Music: Tracks | ok | [053-workstation-music-tracks.png](shots/053-workstation-music-tracks.png) |  |
| 54 | workstation | Ctrl+I (hide the inspector) | ok | [054-workstation-ctrl-i-hide-the-inspector.png](shots/054-workstation-ctrl-i-hide-the-inspector.png) |  |
| 55 | workstation | Ctrl+I (show the inspector) | ok | [055-workstation-ctrl-i-show-the-inspector.png](shots/055-workstation-ctrl-i-show-the-inspector.png) |  |
| 56 | workstation | Long press on the column title Artist | ok | [056-workstation-long-press-on-the-column-title-artist.png](shots/056-workstation-long-press-on-the-column-title-artist.png) |  |
| 57 | workstation | Escape closes the column chooser | ok | [057-workstation-escape-closes-the-column-chooser.png](shots/057-workstation-escape-closes-the-column-chooser.png) |  |
| 58 | workstation | Music table scroll (tablet) (after the scroll) | ok | [058-workstation-music-table-scroll-tablet-after-the-scroll.png](shots/058-workstation-music-table-scroll-tablet-after-the-scroll.png) |  |
| 59 | workstation | Open This device | ok | [059-workstation-open-this-device.png](shots/059-workstation-open-this-device.png) |  |
| 60 | workstation | Open Internal storage | ok | [060-workstation-open-internal-storage.png](shots/060-workstation-open-internal-storage.png) |  |
| 61 | workstation | Open its Music folder | ok | [061-workstation-open-its-music-folder.png](shots/061-workstation-open-its-music-folder.png) |  |
| 62 | workstation | Play tone.mp3 from the folder | ok | [062-workstation-play-tone-mp3-from-the-folder.png](shots/062-workstation-play-tone-mp3-from-the-folder.png) |  |
| 63 | workstation | The bar's open button | ok | [063-workstation-the-bar-s-open-button.png](shots/063-workstation-the-bar-s-open-button.png) |  |
| 64 | workstation | The panel's pause | ok | [064-workstation-the-panel-s-pause.png](shots/064-workstation-the-panel-s-pause.png) |  |
| 65 | workstation | The panel's play | ok | [065-workstation-the-panel-s-play.png](shots/065-workstation-the-panel-s-play.png) |  |
| 66 | workstation | Ctrl+I hides the panel while the file plays | ok | [066-workstation-ctrl-i-hides-the-panel-while-the-file-plays.png](shots/066-workstation-ctrl-i-hides-the-panel-while-the-file-plays.png) |  |
| 67 | workstation | The bar's open button on the Music | ok | [067-workstation-the-bar-s-open-button-on-the-music.png](shots/067-workstation-the-bar-s-open-button-on-the-music.png) |  |
| 68 | workstation | This device again | ok | [068-workstation-this-device-again.png](shots/068-workstation-this-device-again.png) |  |
| 69 | workstation | The trail back to Internal storage | ok | [069-workstation-the-trail-back-to-internal-storage.png](shots/069-workstation-the-trail-back-to-internal-storage.png) |  |
| 70 | workstation | Sort menu | ok | [070-workstation-sort-menu.png](shots/070-workstation-sort-menu.png) |  |
| 71 | workstation | Sort menu: By size | ok | [071-workstation-sort-menu-by-size.png](shots/071-workstation-sort-menu-by-size.png) |  |
| 72 | workstation | Sort menu | ok | [072-workstation-sort-menu.png](shots/072-workstation-sort-menu.png) |  |
| 73 | workstation | Sort menu: By name | ok | [073-workstation-sort-menu-by-name.png](shots/073-workstation-sort-menu-by-name.png) |  |
| 74 | workstation | Sort menu | ok | [074-workstation-sort-menu.png](shots/074-workstation-sort-menu.png) |  |
| 75 | workstation | Sort menu: Show hidden files | ok | [075-workstation-sort-menu-show-hidden-files.png](shots/075-workstation-sort-menu-show-hidden-files.png) |  |
| 76 | workstation | Sort menu | ok | [076-workstation-sort-menu.png](shots/076-workstation-sort-menu.png) |  |
| 77 | workstation | Sort menu: Show hidden files | ok | [077-workstation-sort-menu-show-hidden-files.png](shots/077-workstation-sort-menu-show-hidden-files.png) |  |
| 78 | workstation | Open the Music folder again | ok | [078-workstation-open-the-music-folder-again.png](shots/078-workstation-open-the-music-folder-again.png) |  |
| 79 | workstation | Home with the folder open | warn | [079-workstation-home-with-the-folder-open.png](shots/079-workstation-home-with-the-folder-open.png) | the app is not in the foreground (windows: com.google.android.apps.nexuslauncher, com.google.android.calendar, com.google.android.deskclock) |
| 80 | workstation | Back in the app with the folder open | ok | [080-workstation-back-in-the-app-with-the-folder-open.png](shots/080-workstation-back-in-the-app-with-the-folder-open.png) |  |
| 81 | workstation | Rotated with the folder open | ok | [081-workstation-rotated-with-the-folder-open.png](shots/081-workstation-rotated-with-the-folder-open.png) |  |
| 82 | workstation | Rotated back with the folder open | ok | [082-workstation-rotated-back-with-the-folder-open.png](shots/082-workstation-rotated-back-with-the-folder-open.png) |  |
| 83 | phone-tr | Launch (Turkish) | ok | [083-phone-tr-launch-turkish.png](shots/083-phone-tr-launch-turkish.png) |  |
| 84 | phone-tr | Music | ok | [084-phone-tr-music.png](shots/084-phone-tr-music.png) |  |
| 85 | phone-tr | Music | ok | [085-phone-tr-music.png](shots/085-phone-tr-music.png) |  |
| 86 | phone-tr | Music: Parçalar | ok | [086-phone-tr-music-par-alar.png](shots/086-phone-tr-music-par-alar.png) |  |
| 87 | phone-tr | Bottom bar ⋯ | ok | [087-phone-tr-bottom-bar.png](shots/087-phone-tr-bottom-bar.png) |  |
| 88 | phone-tr | Settings from More | ok | [088-phone-tr-settings-from-more.png](shots/088-phone-tr-settings-from-more.png) |  |
| 89 | phone-tr | Scrolled (top bar) | ok | [089-phone-tr-scrolled-top-bar.png](shots/089-phone-tr-scrolled-top-bar.png) |  |
| 90 | phone-tr | Back from Settings | ok | [090-phone-tr-back-from-settings.png](shots/090-phone-tr-back-from-settings.png) |  |
| 91 | phone-tr | Settings from More again | ok | [091-phone-tr-settings-from-more-again.png](shots/091-phone-tr-settings-from-more-again.png) |  |
| 92 | phone-tr | The back arrow | ok | [092-phone-tr-the-back-arrow.png](shots/092-phone-tr-the-back-arrow.png) |  |
| 93 | phone-tr | Open Bu cihaz | ok | [093-phone-tr-open-bu-cihaz.png](shots/093-phone-tr-open-bu-cihaz.png) |  |
| 94 | phone-tr | Open Dahili depolama | ok | [094-phone-tr-open-dahili-depolama.png](shots/094-phone-tr-open-dahili-depolama.png) |  |
| 95 | phone-tr | Open its Music folder | ok | [095-phone-tr-open-its-music-folder.png](shots/095-phone-tr-open-its-music-folder.png) |  |
| 96 | phone-tr | Play tone.mp3 from the folder | ok | [096-phone-tr-play-tone-mp3-from-the-folder.png](shots/096-phone-tr-play-tone-mp3-from-the-folder.png) |  |
| 97 | phone-tr | Back (up to Dahili depolama) | ok | [097-phone-tr-back-up-to-dahili-depolama.png](shots/097-phone-tr-back-up-to-dahili-depolama.png) |  |
| 98 | phone-tr | Sort menu | ok | [098-phone-tr-sort-menu.png](shots/098-phone-tr-sort-menu.png) |  |
| 99 | phone-tr | Sort menu: Boyuta göre | ok | [099-phone-tr-sort-menu-boyuta-g-re.png](shots/099-phone-tr-sort-menu-boyuta-g-re.png) |  |
| 100 | phone-tr | Sort menu | ok | [100-phone-tr-sort-menu.png](shots/100-phone-tr-sort-menu.png) |  |
| 101 | phone-tr | Sort menu: Ada göre | ok | [101-phone-tr-sort-menu-ada-g-re.png](shots/101-phone-tr-sort-menu-ada-g-re.png) |  |
| 102 | phone-tr | Sort menu | ok | [102-phone-tr-sort-menu.png](shots/102-phone-tr-sort-menu.png) |  |
| 103 | phone-tr | Sort menu: Gizli dosyaları göster | ok | [103-phone-tr-sort-menu-gizli-dosyalar-g-ster.png](shots/103-phone-tr-sort-menu-gizli-dosyalar-g-ster.png) |  |
| 104 | phone-tr | Sort menu | ok | [104-phone-tr-sort-menu.png](shots/104-phone-tr-sort-menu.png) |  |
| 105 | phone-tr | Sort menu: Gizli dosyaları göster | ok | [105-phone-tr-sort-menu-gizli-dosyalar-g-ster.png](shots/105-phone-tr-sort-menu-gizli-dosyalar-g-ster.png) |  |
| 106 | phone-tr | Back (to the places) | ok | [106-phone-tr-back-to-the-places.png](shots/106-phone-tr-back-to-the-places.png) |  |
| 107 | phone-tr | Open Dahili depolama again | ok | [107-phone-tr-open-dahili-depolama-again.png](shots/107-phone-tr-open-dahili-depolama-again.png) |  |
| 108 | phone-tr | Open the Music folder again | ok | [108-phone-tr-open-the-music-folder-again.png](shots/108-phone-tr-open-the-music-folder-again.png) |  |
| 109 | phone-tr | Home with the folder open | warn | [109-phone-tr-home-with-the-folder-open.png](shots/109-phone-tr-home-with-the-folder-open.png) | the app is not in the foreground (windows: com.google.android.apps.nexuslauncher, com.google.android.calendar, com.google.android.deskclock) |
| 110 | phone-tr | Back in the app with the folder open | ok | [110-phone-tr-back-in-the-app-with-the-folder-open.png](shots/110-phone-tr-back-in-the-app-with-the-folder-open.png) |  |
| 111 | phone-tr | Rotated with the folder open | ok | [111-phone-tr-rotated-with-the-folder-open.png](shots/111-phone-tr-rotated-with-the-folder-open.png) |  |
| 112 | phone-tr | The bar's open button | ok | [112-phone-tr-the-bar-s-open-button.png](shots/112-phone-tr-the-bar-s-open-button.png) |  |
| 113 | phone-tr | The big player (screenshot) | ok | [113-phone-tr-the-big-player-screenshot.png](shots/113-phone-tr-the-big-player-screenshot.png) |  |
| 114 | phone-tr | Back: the big player closes | ok | [114-phone-tr-back-the-big-player-closes.png](shots/114-phone-tr-back-the-big-player-closes.png) |  |
| 115 | phone-tr | Rotated back with the folder open | ok | [115-phone-tr-rotated-back-with-the-folder-open.png](shots/115-phone-tr-rotated-back-with-the-folder-open.png) |  |
| 116 | phone-tr | Back (up to the drive) | ok | [116-phone-tr-back-up-to-the-drive.png](shots/116-phone-tr-back-up-to-the-drive.png) |  |
| 117 | phone-tr | Back (to the places) | ok | [117-phone-tr-back-to-the-places.png](shots/117-phone-tr-back-to-the-places.png) |  |
| 118 | phone-tr | Open Müzik | ok | [118-phone-tr-open-m-zik.png](shots/118-phone-tr-open-m-zik.png) |  |
| 119 | phone-tr | Open Podcastler | ok | [119-phone-tr-open-podcastler.png](shots/119-phone-tr-open-podcastler.png) |  |
| 120 | phone-tr | Open Radyo | ok | [120-phone-tr-open-radyo.png](shots/120-phone-tr-open-radyo.png) |  |
| 121 | phone-tr | Open Daha fazla (overflow) | ok | [121-phone-tr-open-daha-fazla-overflow.png](shots/121-phone-tr-open-daha-fazla-overflow.png) |  |
| 122 | phone-tr | Open Bu cihaz | ok | [122-phone-tr-open-bu-cihaz.png](shots/122-phone-tr-open-bu-cihaz.png) |  |
| 123 | phone-tr | Open Daha fazla (overflow) | ok | [123-phone-tr-open-daha-fazla-overflow.png](shots/123-phone-tr-open-daha-fazla-overflow.png) |  |
| 124 | phone-tr | Open Ağ | ok | [124-phone-tr-open-a.png](shots/124-phone-tr-open-a.png) |  |
| 125 | phone-tr | Open Daha fazla (overflow) | ok | [125-phone-tr-open-daha-fazla-overflow.png](shots/125-phone-tr-open-daha-fazla-overflow.png) |  |
| 126 | phone-tr | Open Akışlar | ok | [126-phone-tr-open-ak-lar.png](shots/126-phone-tr-open-ak-lar.png) |  |
| 127 | phone-tr | Open Daha fazla (overflow) | ok | [127-phone-tr-open-daha-fazla-overflow.png](shots/127-phone-tr-open-daha-fazla-overflow.png) |  |
| 128 | phone-tr | Open İndirmeler | ok | [128-phone-tr-open-ndirmeler.png](shots/128-phone-tr-open-ndirmeler.png) |  |
| 129 | phone-tr | Open Daha fazla (overflow) | ok | [129-phone-tr-open-daha-fazla-overflow.png](shots/129-phone-tr-open-daha-fazla-overflow.png) |  |
| 130 | phone-tr | Open Çalma listeleri | ok | [130-phone-tr-open-alma-listeleri.png](shots/130-phone-tr-open-alma-listeleri.png) |  |
| 131 | phone-tr | Open Daha fazla (overflow) | ok | [131-phone-tr-open-daha-fazla-overflow.png](shots/131-phone-tr-open-daha-fazla-overflow.png) |  |
| 132 | phone-tr | Open Walkman'e aktar | ok | [132-phone-tr-open-walkman-e-aktar.png](shots/132-phone-tr-open-walkman-e-aktar.png) |  |
| 133 | phone-tr | Open Daha fazla (overflow) | ok | [133-phone-tr-open-daha-fazla-overflow.png](shots/133-phone-tr-open-daha-fazla-overflow.png) |  |
| 134 | phone-tr | Settings | ok | [134-phone-tr-settings.png](shots/134-phone-tr-settings.png) |  |
| 135 | phone-tr | Settings scroll 1 | ok | [135-phone-tr-settings-scroll-1.png](shots/135-phone-tr-settings-scroll-1.png) |  |
| 136 | phone-tr | Settings scroll 2 | ok | [136-phone-tr-settings-scroll-2.png](shots/136-phone-tr-settings-scroll-2.png) |  |
| 137 | phone-tr | Settings scroll 3 | ok | [137-phone-tr-settings-scroll-3.png](shots/137-phone-tr-settings-scroll-3.png) |  |
| 138 | phone-tr | Settings scroll 4 | ok | [138-phone-tr-settings-scroll-4.png](shots/138-phone-tr-settings-scroll-4.png) |  |
| 139 | phone-tr | Settings scroll 5 | ok | [139-phone-tr-settings-scroll-5.png](shots/139-phone-tr-settings-scroll-5.png) |  |
| 140 | phone-tr | Settings scroll 6 | ok | [140-phone-tr-settings-scroll-6.png](shots/140-phone-tr-settings-scroll-6.png) |  |
| 141 | phone-tr | Settings scroll 7 | ok | [141-phone-tr-settings-scroll-7.png](shots/141-phone-tr-settings-scroll-7.png) |  |
| 142 | phone-tr | Settings scroll 8 | ok | [142-phone-tr-settings-scroll-8.png](shots/142-phone-tr-settings-scroll-8.png) |  |
| 143 | phone-tr | Settings scroll 9 | ok | [143-phone-tr-settings-scroll-9.png](shots/143-phone-tr-settings-scroll-9.png) |  |
| 144 | phone-tr | Settings scroll 10 | ok | [144-phone-tr-settings-scroll-10.png](shots/144-phone-tr-settings-scroll-10.png) |  |
| 145 | phone-tr | 'Ekolayzeri aç' not found: where the search ended | ok | [145-phone-tr-ekolayzeri-a-not-found-where-the-search-ended.png](shots/145-phone-tr-ekolayzeri-a-not-found-where-the-search-ended.png) |  |
| 146 | phone-tr | Open About | ok | [146-phone-tr-open-about.png](shots/146-phone-tr-open-about.png) |  |
| 147 | phone-tr | Back from About | ok | [147-phone-tr-back-from-about.png](shots/147-phone-tr-back-from-about.png) |  |
| 148 | phone-tr | Open All settings | ok | [148-phone-tr-open-all-settings.png](shots/148-phone-tr-open-all-settings.png) |  |
| 149 | phone-tr | Back from All settings | ok | [149-phone-tr-back-from-all-settings.png](shots/149-phone-tr-back-from-all-settings.png) |  |

## Warnings

- [tablet-en] no 'Open the equaliser' control found in Settings
- [workstation] Music table scroll (tablet): 100.0 % janky frames (over 40 %; informational on an emulator)
- [phone-tr] no 'Ekolayzeri aç' control found in Settings

### Missing native libraries (arm64-only libraries on an x86_64 emulator)

No link errors were logged.

### StrictMode violations: 0 (the app's; by the system's policy for a debuggable app)


### Error-level log lines of the app (top 25)

- 39x `VLC-std: s_glBindAttribLocation: bind attrib 0 name position`
- 29x `VLC-std: s_glBindAttribLocation: bind attrib 0 name inPosition`
- 29x `VLC-std: s_glBindAttribLocation: bind attrib 1 name inColor`
- 23x `VLC-std: s_glBindAttribLocation: bind attrib 2 name inCircleEdge`
- 23x `VLC-std: s_glBindAttribLocation: bind attrib 1 name color`
- 14x `VLC-std: s_glBindAttribLocation: bind attrib 1 name localCoord`
- 11x `VLC-std: s_glBindAttribLocation: bind attrib 2 name localCoord`
- 4x `.nagmedar.debug: Not starting debugger since process cannot load the jdwp agent.`
- 4x `VLC/LibVLC/Util: WARNING: Can't find shared library`
- 4x `VLC-std: s_glBindAttribLocation: bind attrib 2 name inTextureCoords`
- 4x `SurfaceSyncGroup: Failed to receive transaction ready in 1000ms. Marking SurfaceSyncGroup(wmsSync-VRI[NagmedarActivity]#0) as ready`
- 4x `SurfaceSyncGroup: Failed to receive transaction ready in 1000ms. Marking SurfaceSyncGroup(VRI[NagmedarActivity]#1) as ready`
- 4x `VLC-std: s_glBindAttribLocation: bind attrib 0 name radii_selector`
- 4x `VLC-std: s_glBindAttribLocation: bind attrib 1 name corner_and_radius_outsets`
- 4x `VLC-std: s_glBindAttribLocation: bind attrib 2 name aa_bloat_and_coverage`
- 4x `VLC-std: s_glBindAttribLocation: bind attrib 3 name radii_x`
- 4x `VLC-std: s_glBindAttribLocation: bind attrib 4 name radii_y`
- 4x `VLC-std: s_glBindAttribLocation: bind attrib 5 name skew`
- 4x `VLC-std: s_glBindAttribLocation: bind attrib 6 name translate_and_localrotate`
- 4x `VLC-std: s_glBindAttribLocation: bind attrib 7 name color`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 2 name inShadowParams`
- 2x `ActivityThread: Failed to find provider info for androidx.car.app.connection`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 1 name coverage`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 2 name color`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 3 name localCoord`
