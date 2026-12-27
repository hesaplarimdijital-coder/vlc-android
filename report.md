# Emulator smoke test: passed

- app: `app.nagmedar.debug`, APK `debug`
- installed: versionCode=14010600 minSdk=34 targetSdk=37; versionName=1.6.0; pkgFlags=[ DEBUGGABLE HAS_CODE ALLOW_CLEAR_USER_DATA ALLOW_BACKUP LARGE_HEAP ]
- device: model=sdk_gphone64_x86_64, sdk=35, abi=x86_64, build=sdk_gphone64_x86_64-userdebug 15 AE3A.240806.043 12960925 dev-keys, size=Physical size: 2560x1600, density=Physical density: 320
- source: 1a00a03a29168b5439d1a091661343e140a59736 (128/merge, debug build, API 35, features), run 52090253434
- passes: features
- 73 steps in 16 min 19 s; 0 crash/ANR finding(s), 0 driver error(s), 0 StrictMode violation(s), 0 of 74 1.0 checks failed; 0 ANR/crash of the system (the emulator's, not failures)

## 1.0 checks

| pass | step | check | result | seen |
|------|------|-------|--------|------|
| features | 7 | with nothing followed the Podcasts open on Discover | ok | the tab: True |
| features | 8 | The popular podcasts: read, or said that it could not be | ok | loaded after 8 s |
| features | 8 | Discover lists shows | ok | 6 in sight |
| features | 10 | The popular show's page: read, or said that it could not be | ok | loaded after 10 s |
| features | 10 | the popular show's page is open, not followed | ok |  |
| features | 10 | the page offers to subscribe | ok |  |
| features | 11 | the Podcasts' search field | ok |  |
| features | 12 | a show opens by its address with its episodes, not followed | ok | 3 episodes; Subscribe: True |
| features | 12 | the unfollowed show's play button | ok |  |
| features | 13 | an episode plays without a subscription | ok | the bar: Episode 3 / Nagmedar profile feed |
| features | 14 | the show is followed from its page, which stays open | ok |  |
| features | 16 | the followed show is under Subscriptions | ok |  |
| features | 17 | without favourites the Radio opens on Discover | ok |  |
| features | 18 | The radio directory: read, or said that it could not be | ok | loaded after 8 s |
| features | 19 | the Music's Artists tab | ok |  |
| features | 20 | Nagmedar Artist 2 among the artists | ok |  |
| features | 21 | the artist's page lists the artist's albums | ok | the artist's page: True |
| features | 22 | the album opens over the artist, with its own tracks | ok | Profile track 3.1, Profile track 3.2, Profile track 3.3, Profile track 3.4 |
| features | 23 | Back from the album shows the artist again | ok |  |
| features | 23 | the artist's page has its Play | ok |  |
| features | 24 | the artist's Play plays | ok |  |
| features | 25 | Back from the artist shows the artists | ok |  |
| features | 28 | the search by touch finds a track | ok |  |
| features | 29 | the found track plays | ok | the bar: Profile track 2.5 / Nagmedar Artist 1 · Profile album 2 |
| features | 31 | the Podcasts open | ok |  |
| features | 31 | a followed podcast | ok |  |
| features | 32 | the followed show's episodes to play (playing) | ok |  |
| features | 33 | the episode is in the player (playing) | ok | the bar: Episode 1 / Nagmedar profile feed |
| features | 35 | Profile track 1.2 in the Music's tracks | ok |  |
| features | 36 | the song tapped over an episode playing is the one that plays, and stays | ok | the bar: Profile track 1.2 / Nagmedar Artist 1 · Profile album 1; plays: True |
| features | 37 | the Podcasts open | ok |  |
| features | 37 | a followed podcast | ok |  |
| features | 38 | the followed show's episodes to play (paused) | ok |  |
| features | 39 | the episode is in the player (paused) | ok | the bar: Episode 2 / Nagmedar profile feed |
| features | 41 | Profile track 1.3 in the Music's tracks | ok |  |
| features | 42 | the song tapped over an episode paused is the one that plays, and stays | ok | the bar: Profile track 1.3 / Nagmedar Artist 1 · Profile album 1; plays: True |
| features | 42 | Playlists is found on More | ok |  |
| features | 44 | turned sideways, Playlists is still open | ok |  |
| features | 44 | the rail has Music | ok |  |
| features | 45 | turned sideways, the rail's Music opens | ok |  |
| features | 45 | the rail has More | ok |  |
| features | 46 | turned sideways, the rail's More opens | ok |  |
| features | 47 | upright again, Music opens | ok |  |
| features | 47 | upright again, More opens | ok |  |
| features | 48 | More has Settings in its head, with something in the player | ok | the gear: True, the player: True |
| features | 49 | Settings opened from More | ok |  |
| features | 49 | a setting with an ⓘ | ok |  |
| features | 49 | the explanation is closed at first | ok |  |
| features | 50 | the ⓘ opens the explanation | ok |  |
| features | 51 | the ⓘ closes the explanation | ok |  |
| features | 51 | the walk's file with a long title | ok | /home/runner/work/_temp/media/long-title.mp3 |
| features | 52 | the card names the long title | ok | the bar: A title much longer than the player's card is wide, so that it has to move to be read to its end / Nagmedar QA · Smoke |
| features | 52 | a title longer than the card scrolls while it plays | ok | of the title's place changed between pictures: 30.5 %, 30.4 %, 32.0 %, 32.1 %, 31.3 %, 30.7 %, 30.5 % |
| features | 53 | the card with a long title keeps its play button | ok |  |
| features | 54 | the card's button pauses the long title | ok |  |
| features | 55 | the full player shows the long title | ok |  |
| features | 57 | the Music's Artists tab (tablet) | ok |  |
| features | 58 | Nagmedar Artist 2 among the artists (tablet) | ok |  |
| features | 59 | the artist's page lists the artist's albums (tablet) | ok | the artist's page: True |
| features | 60 | the album opens over the artist, with its own tracks (tablet) | ok | Profile track 3.1, Profile track 3.2, Profile track 3.3, Profile track 3.4 |
| features | 61 | Back from the album shows the artist again (tablet) | ok |  |
| features | 61 | the artist's page has its Play (tablet) | ok |  |
| features | 62 | the artist's Play plays (tablet) | ok |  |
| features | 63 | Back from the artist shows the artists (tablet) | ok |  |
| features | 65 | the tablet's panel names the long title | ok |  |
| features | 65 | the panel's player keeps its buttons beside a long title | ok | missing: none |
| features | 68 | a track to play on the tablet | ok |  |
| features | 69 | the sidebar's Search | ok |  |
| features | 71 | the search page finds the followed podcast | ok |  |
| features | 72 | the found podcast's page opens | ok |  |
| features | 72 | the player bar on the podcast's page | ok |  |
| features | 73 | the player bar opens the panel, not the search page again | ok | the panel: True, the search page: False |
| all | 73 | no film, series, video, Home, TV Lab or Whisper words on the app's screens | ok |  |
| all | 73 | no StrictMode violation of the app (debug build) | ok | 0 in the log, 0 in the dropbox |

## Frames (dumpsys gfxinfo; informational on an emulator, over 40 % janky is flagged)

| pass | step | gesture | frames | janky | 50th | 90th | 95th | 99th |
|------|------|---------|--------|-------|------|------|------|------|

## The system's ANRs and crashes (the emulator's own: recorded, the step tried once more)

None.

## Steps

| # | pass | step | result | screenshot | note |
|---|------|------|--------|------------|------|
| 1 | features | Launch (the walk's media pushed) | ok | [001-features-launch-the-walk-s-media-pushed.png](shots/001-features-launch-the-walk-s-media-pushed.png) |  |
| 2 | features | First run with the media step 1 (Continue) | ok | [002-features-first-run-with-the-media-step-1-continue.png](shots/002-features-first-run-with-the-media-step-1-continue.png) |  |
| 3 | features | First run with the media step 2 (Continue · 2 sources) | ok | [003-features-first-run-with-the-media-step-2-continue-2-sourc.png](shots/003-features-first-run-with-the-media-step-2-continue-2-sourc.png) |  |
| 4 | features | First run with the media step 3 (Continue) | ok | [004-features-first-run-with-the-media-step-3-continue.png](shots/004-features-first-run-with-the-media-step-3-continue.png) |  |
| 5 | features | First run with the media step 4 (Start) | ok | [005-features-first-run-with-the-media-step-4-start.png](shots/005-features-first-run-with-the-media-step-4-start.png) |  |
| 6 | features | After the scan | ok | [006-features-after-the-scan.png](shots/006-features-after-the-scan.png) |  |
| 7 | features | Podcasts (nothing followed) | ok | [007-features-podcasts-nothing-followed.png](shots/007-features-podcasts-nothing-followed.png) |  |
| 8 | features | The popular podcasts: loaded | ok | [008-features-the-popular-podcasts-loaded.png](shots/008-features-the-popular-podcasts-loaded.png) |  |
| 9 | features | A popular show opened | ok | [009-features-a-popular-show-opened.png](shots/009-features-a-popular-show-opened.png) |  |
| 10 | features | The popular show's page: loaded | ok | [010-features-the-popular-show-s-page-loaded.png](shots/010-features-the-popular-show-s-page-loaded.png) |  |
| 11 | features | Back from the popular show | ok | [011-features-back-from-the-popular-show.png](shots/011-features-back-from-the-popular-show.png) |  |
| 12 | features | The feed's page, opened by its address | ok | [012-features-the-feed-s-page-opened-by-its-address.png](shots/012-features-the-feed-s-page-opened-by-its-address.png) |  |
| 13 | features | The latest episode played without following | ok | [013-features-the-latest-episode-played-without-following.png](shots/013-features-the-latest-episode-played-without-following.png) |  |
| 14 | features | Subscribe on the show's page | ok | [014-features-subscribe-on-the-show-s-page.png](shots/014-features-subscribe-on-the-show-s-page.png) |  |
| 15 | features | Back from the followed show | ok | [015-features-back-from-the-followed-show.png](shots/015-features-back-from-the-followed-show.png) |  |
| 16 | features | Podcasts: Subscriptions | ok | [016-features-podcasts-subscriptions.png](shots/016-features-podcasts-subscriptions.png) |  |
| 17 | features | Radio (no favourites) | ok | [017-features-radio-no-favourites.png](shots/017-features-radio-no-favourites.png) |  |
| 18 | features | The radio directory: loaded | ok | [018-features-the-radio-directory-loaded.png](shots/018-features-the-radio-directory-loaded.png) |  |
| 19 | features | Music | ok | [019-features-music.png](shots/019-features-music.png) |  |
| 20 | features | Music: Artists | ok | [020-features-music-artists.png](shots/020-features-music-artists.png) |  |
| 21 | features | The artist opened | ok | [021-features-the-artist-opened.png](shots/021-features-the-artist-opened.png) |  |
| 22 | features | The album opened from the artist's page | ok | [022-features-the-album-opened-from-the-artist-s-page.png](shots/022-features-the-album-opened-from-the-artist-s-page.png) |  |
| 23 | features | Back from the album | ok | [023-features-back-from-the-album.png](shots/023-features-back-from-the-album.png) |  |
| 24 | features | The artist played | ok | [024-features-the-artist-played.png](shots/024-features-the-artist-played.png) |  |
| 25 | features | Back from the artist | ok | [025-features-back-from-the-artist.png](shots/025-features-back-from-the-artist.png) |  |
| 26 | features | Music | ok | [026-features-music.png](shots/026-features-music.png) |  |
| 27 | features | Music: Tracks | ok | [027-features-music-tracks.png](shots/027-features-music-tracks.png) |  |
| 28 | features | Search: track%s2.5 | ok | [028-features-search-track-s2-5.png](shots/028-features-search-track-s2-5.png) |  |
| 29 | features | The found track tapped | ok | [029-features-the-found-track-tapped.png](shots/029-features-the-found-track-tapped.png) |  |
| 30 | features | Back from the search | ok | [030-features-back-from-the-search.png](shots/030-features-back-from-the-search.png) |  |
| 31 | features | Podcasts | ok | [031-features-podcasts.png](shots/031-features-podcasts.png) |  |
| 32 | features | The podcast's page | ok | [032-features-the-podcast-s-page.png](shots/032-features-the-podcast-s-page.png) |  |
| 33 | features | An episode played (then playing) | ok | [033-features-an-episode-played-then-playing.png](shots/033-features-an-episode-played-then-playing.png) |  |
| 34 | features | Music | ok | [034-features-music.png](shots/034-features-music.png) |  |
| 35 | features | Music: Tracks | ok | [035-features-music-tracks.png](shots/035-features-music-tracks.png) |  |
| 36 | features | Profile track 1.2 tapped, an episode playing | ok | [036-features-profile-track-1-2-tapped-an-episode-playing.png](shots/036-features-profile-track-1-2-tapped-an-episode-playing.png) |  |
| 37 | features | Podcasts | ok | [037-features-podcasts.png](shots/037-features-podcasts.png) |  |
| 38 | features | The podcast's page | ok | [038-features-the-podcast-s-page.png](shots/038-features-the-podcast-s-page.png) |  |
| 39 | features | An episode played (then paused) | ok | [039-features-an-episode-played-then-paused.png](shots/039-features-an-episode-played-then-paused.png) |  |
| 40 | features | Music | ok | [040-features-music.png](shots/040-features-music.png) |  |
| 41 | features | Music: Tracks | ok | [041-features-music-tracks.png](shots/041-features-music-tracks.png) |  |
| 42 | features | Profile track 1.3 tapped, an episode paused | ok | [042-features-profile-track-1-3-tapped-an-episode-paused.png](shots/042-features-profile-track-1-3-tapped-an-episode-paused.png) |  |
| 43 | features | Playlists, upright | ok | [043-features-playlists-upright.png](shots/043-features-playlists-upright.png) |  |
| 44 | features | Playlists, the phone turned sideways | ok | [044-features-playlists-the-phone-turned-sideways.png](shots/044-features-playlists-the-phone-turned-sideways.png) |  |
| 45 | features | The rail's Music | ok | [045-features-the-rail-s-music.png](shots/045-features-the-rail-s-music.png) |  |
| 46 | features | The rail's More | ok | [046-features-the-rail-s-more.png](shots/046-features-the-rail-s-more.png) |  |
| 47 | features | Upright again | ok | [047-features-upright-again.png](shots/047-features-upright-again.png) |  |
| 48 | features | More, with something in the player | ok | [048-features-more-with-something-in-the-player.png](shots/048-features-more-with-something-in-the-player.png) |  |
| 49 | features | Settings (for an explanation) | ok | [049-features-settings-for-an-explanation.png](shots/049-features-settings-for-an-explanation.png) |  |
| 50 | features | The ⓘ tapped | ok | [050-features-the-tapped.png](shots/050-features-the-tapped.png) |  |
| 51 | features | The ⓘ tapped again | ok | [051-features-the-tapped-again.png](shots/051-features-the-tapped-again.png) |  |
| 52 | features | A file with a long title opened | ok | [052-features-a-file-with-a-long-title-opened.png](shots/052-features-a-file-with-a-long-title-opened.png) | Starting: Intent { act=android.intent.action.VIEW dat=file:///... typ=audio/mpeg pkg=app.nagmedar.debug } |
| 53 | features | The long title in the card (the animations off) | ok | [053-features-the-long-title-in-the-card-the-animations-off.png](shots/053-features-the-long-title-in-the-card-the-animations-off.png) |  |
| 54 | features | The card's button (pause) | ok | [054-features-the-card-s-button-pause.png](shots/054-features-the-card-s-button-pause.png) |  |
| 55 | features | The full player with the long title | ok | [055-features-the-full-player-with-the-long-title.png](shots/055-features-the-full-player-with-the-long-title.png) |  |
| 56 | features | Back from the full player (the long title) | ok | [056-features-back-from-the-full-player-the-long-title.png](shots/056-features-back-from-the-full-player-the-long-title.png) |  |
| 57 | features | Music | ok | [057-features-music.png](shots/057-features-music.png) |  |
| 58 | features | Music: Artists (tablet) | ok | [058-features-music-artists-tablet.png](shots/058-features-music-artists-tablet.png) |  |
| 59 | features | The artist opened (tablet) | ok | [059-features-the-artist-opened-tablet.png](shots/059-features-the-artist-opened-tablet.png) |  |
| 60 | features | The album opened from the artist's page (tablet) | ok | [060-features-the-album-opened-from-the-artist-s-page-tablet.png](shots/060-features-the-album-opened-from-the-artist-s-page-tablet.png) |  |
| 61 | features | Back from the album (tablet) | ok | [061-features-back-from-the-album-tablet.png](shots/061-features-back-from-the-album-tablet.png) |  |
| 62 | features | The artist played (tablet) | ok | [062-features-the-artist-played-tablet.png](shots/062-features-the-artist-played-tablet.png) |  |
| 63 | features | Back from the artist (tablet) | ok | [063-features-back-from-the-artist-tablet.png](shots/063-features-back-from-the-artist-tablet.png) |  |
| 64 | features | The long title opened on the tablet | ok | [064-features-the-long-title-opened-on-the-tablet.png](shots/064-features-the-long-title-opened-on-the-tablet.png) | Starting: Intent { act=android.intent.action.VIEW dat=file:///... typ=audio/mpeg pkg=app.nagmedar.debug } |
| 65 | features | Music | ok | [065-features-music.png](shots/065-features-music.png) |  |
| 66 | features | The tablet's panel with the long title | ok | [066-features-the-tablet-s-panel-with-the-long-title.png](shots/066-features-the-tablet-s-panel-with-the-long-title.png) |  |
| 67 | features | Music | ok | [067-features-music.png](shots/067-features-music.png) |  |
| 68 | features | Music: Tracks | ok | [068-features-music-tracks.png](shots/068-features-music-tracks.png) |  |
| 69 | features | A track played on the tablet | ok | [069-features-a-track-played-on-the-tablet.png](shots/069-features-a-track-played-on-the-tablet.png) |  |
| 70 | features | The sidebar's Search | ok | [070-features-the-sidebar-s-search.png](shots/070-features-the-sidebar-s-search.png) |  |
| 71 | features | The podcast looked for | ok | [071-features-the-podcast-looked-for.png](shots/071-features-the-podcast-looked-for.png) |  |
| 72 | features | The found podcast opened | ok | [072-features-the-found-podcast-opened.png](shots/072-features-the-found-podcast-opened.png) |  |
| 73 | features | The bar's open button, from a podcast found | ok | [073-features-the-bar-s-open-button-from-a-podcast-found.png](shots/073-features-the-bar-s-open-button-from-a-podcast-found.png) |  |

## Warnings

None.

### Missing native libraries (arm64-only libraries on an x86_64 emulator)

No link errors were logged.

### StrictMode violations: 0 (the app's; by the system's policy for a debuggable app)


### Error-level log lines of the app (top 25)

- 20x `VLC-std: s_glBindAttribLocation: bind attrib 0 name position`
- 19x `VLC-std: s_glBindAttribLocation: bind attrib 0 name inPosition`
- 19x `VLC-std: s_glBindAttribLocation: bind attrib 1 name inColor`
- 15x `VLC-std: s_glBindAttribLocation: bind attrib 2 name inCircleEdge`
- 11x `VLC-std: s_glBindAttribLocation: bind attrib 1 name color`
- 8x `VLC-std: s_glBindAttribLocation: bind attrib 1 name localCoord`
- 5x `VLC-std: s_glBindAttribLocation: bind attrib 2 name localCoord`
- 3x `VLC-std: s_glBindAttribLocation: bind attrib 2 name inTextureCoords`
- 3x `FrameTracker: force finish cuj, time out: J<IME_INSETS_HIDE_ANIMATION::1@1@app.nagmedar.debug>`
- 2x `VLC/LibVLC/Util: WARNING: Can't find shared library`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 0 name radii_selector`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 1 name corner_and_radius_outsets`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 2 name aa_bloat_and_coverage`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 3 name radii_x`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 4 name radii_y`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 5 name skew`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 6 name translate_and_localrotate`
- 2x `VLC-std: s_glBindAttribLocation: bind attrib 7 name color`
- 2x `FrameTracker: force finish cuj, time out: J<IME_INSETS_SHOW_ANIMATION::0@1@app.nagmedar.debug>`
- 1x `VLC: [00007f63c0b3ba70/11d7] libvlc access: cannot open file /storage/emulated/0/Android/obb/ (Permission denied)`
- 1x `VLC: [00007f63b0bbfb90/11d7] libvlc input: Your media can't be opened`
- 1x `VLC: [00007f63b0bbfb90/11d7] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/obb/'. Check the log for details.`
- 1x `VLC: [00007f63c0b3ba70/11d9] libvlc access: cannot open file /storage/emulated/0/Android/data/ (Permission denied)`
- 1x `VLC: [00007f63b0bbfb90/11d9] libvlc input: Your media can't be opened`
- 1x `VLC: [00007f63b0bbfb90/11d9] libvlc input: VLC is unable to open the MRL 'file:///storage/emulated/0/Android/data/'. Check the log for details.`
