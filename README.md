# Nağmedar

[![CI](https://github.com/hesaplarimdijital-coder/vlc-android/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/hesaplarimdijital-coder/vlc-android/actions/workflows/ci.yml)

Nağmedar is an audio-only player for Android phones, tablets and Samsung DeX: music, podcasts and radio.
It is a fork of [VLC for Android](https://code.videolan.org/videolan/vlc-android) by VideoLAN, runs on
libVLC 4, and replaces VLC's interface with a new Jetpack Compose one that works with touch, keyboard and mouse.
It is free software, with no account, no ads and no tracking.

<p align="center">
  <img src="application/nagmedar-ui/src/test/screenshots/music-artist-tablet-dark.png" width="98%" alt="An artist's page on a tablet: the albums, the albums the artist appears on, the tracks, and the player panel">
</p>
<p align="center">
  <img src="application/nagmedar-ui/src/test/screenshots/music-player-phone-dark.png" width="24%" alt="The player on a phone">
  <img src="application/nagmedar-ui/src/test/screenshots/music-artist-phone-dark.png" width="24%" alt="An artist's page on a phone">
  <img src="application/nagmedar-ui/src/test/screenshots/podcasts-preview-phone-dark.png" width="24%" alt="A podcast's episodes before subscribing, on a phone">
  <img src="application/nagmedar-ui/src/test/screenshots/radio-phone-dark-discover.png" width="24%" alt="The radio directory on a phone">
</p>
<p align="center">
  <img src="application/nagmedar-ui/src/test/screenshots/music-dex-dark.png" width="49%" alt="An album on Samsung DeX: menu bar, sidebar, track table and the player panel">
  <img src="application/nagmedar-ui/src/test/screenshots/podcasts-discover-tablet-dark.png" width="49%" alt="Popular podcasts on a tablet, with a show's episodes beside them">
</p>

<sub>The screenshots are the reference images of the automated interface tests and show invented test data. The interface comes in Turkish and English; these are the Turkish ones.</sub>

<details>
<summary>Türkçe özet</summary>

Nağmedar; Android telefonlar, tabletler ve Samsung DeX için yalnızca ses çalan bir oynatıcıdır: müzik, podcast ve radyo. VideoLAN'ın VLC for Android uygulamasının çatalıdır, libVLC 4 üzerinde çalışır ve VLC'nin arayüzü yerine dokunmatik, klavye ve fareyle kullanılan yeni bir Jetpack Compose arayüzü getirir. Özgür yazılımdır; hesap, reklam ve izleme yoktur.

Kaynak kodu buradadır. Herkese açık, imzalı bir APK henüz yayımlanmadı; şimdilik kaynaktan derlenir (aşağıda “Building”). Sürüm notları Türkçedir: [CHANGELOG.md](CHANGELOG.md). Uygulamanın içinde Türkçe ve İngilizce bir kullanım kılavuzu vardır. Sorun bildirmek ya da öneride bulunmak için [Issues](../../issues) sayfasına Türkçe yazabilirsiniz.

</details>

## What it does

**Music**

- A library by albums, artists, tracks, genres, composers, years and folders. An artist's page shows their albums, the albums they appear on and all their tracks.
- On tablets and DeX it is a workstation: a sidebar, sortable tables with a column chooser, multiple selection, right-click menus and a panel for what plays. On phones a mini player opens into a full-screen player driven by gestures.
- Playlists, and smart lists that fill themselves by rules; M3U, M3U8, PLS and XSPF import and export; ratings and play counts; CUE sheets; filters by bit depth and sample rate.

**Sound**

- Local music is played by Nağmedar's own engine (FFmpeg decoding, 64-bit floating point): gapless albums, crossfade, ReplayGain, bit-perfect output and direct output to a USB DAC, with a signal path view that says why an output is not bit-perfect.
- A 20-band graphic and a 10-band parametric equaliser, AutoEq headphone profiles, a limiter, and an A/B and a blind test of the whole chain. DSD files and tracker modules play too.
- Everything else (podcasts, radio, network files, casting) plays through libVLC.

**Podcasts**

- Search, the popular shows of a country and a category, and a show's episodes to listen to before subscribing. No account is needed.
- Chapters, the transcripts a show publishes, downloads with storage rules, and per show: speed, skipping the intro and the outro, volume boost. OPML import and export.

**Radio**

- The [Radio Browser](https://www.radio-browser.info/) community directory with search and filters, favourites, and M3U and PLS import.
- Recording, cut into one file per track where the station announces its titles; scheduled recordings; a station as a wake-up alarm.

**Around the music**

- Lyrics from the file, from an `.lrc` beside it or from LRCLIB, with an editor that times lines and words; scrobbling to Last.fm and ListenBrainz.
- A tag editor with online lookup, cover search and batch edits, and a check that recognises FLAC files made from a lossy source by their spectrum.
- A converter (Opus, MP3, AAC), a sleep timer, an alarm, and backup and restore of settings, lists and ratings.
- Copy to Walkman: new music is added to a Sony Walkman's card; nothing on the card is overwritten or deleted.

**Devices and network**

- SMB, FTP, SFTP, NFS, UPnP/DLNA and WebDAV sources; Chromecast and DLNA casting; Android Auto; a home screen widget.
- Remote access from a browser on the same network, over HTTPS and with a one-time code.
- In a wide window: a menu bar, a command palette (Ctrl+K), keyboard shortcuts you can change (with VLC and mpv presets), drag and drop, several windows.

The app carries its own user guide in Turkish and English, which this list is taken from:
[guide-en.md](application/nagmedar-ui/src/main/assets/guide/guide-en.md),
[guide-tr.md](application/nagmedar-ui/src/main/assets/guide/guide-tr.md).

Nağmedar plays audio only: VLC's video, subtitle and TV interfaces were removed in 1.0.

## Status

- **One person's project.** Nağmedar is made for its maintainer's own two devices, a Samsung Galaxy S24 and a
  Galaxy Tab S11 Ultra (One UI, DeX), and is published so that others can use, study and change it. CI also
  walks through the app on Android 15 and 17 emulators. Other devices are untested, and there is no warranty.
- **Android 14 or later.** The music engine is built for arm64; on another ABI music plays through libVLC.
- **No public APK yet.** A signed public build has not been published; for now Nağmedar is built from source
  (below). Debug and “personal” builds are signed with a key that is in this repository, so they are for your
  own devices only: please do not pass them on.
- The current version and the release notes are in [CHANGELOG.md](CHANGELOG.md) (Turkish).

## Privacy

Nağmedar has no account, no ads and no tracking. The library is scanned on the device and your files stay on
it. The network is used only by the features you use: lyrics (LRCLIB), covers (MusicBrainz and the Cover Art
Archive), the podcast and radio directories (Podcast Index, iTunes and Apple's charts, Radio Browser),
scrobbling if you sign in, and casting and remote access inside your own network. The guide's
[privacy section](application/nagmedar-ui/src/main/assets/guide/guide-en.md#privacy-what-goes-online-privacy)
says what each of them sends, and where to turn it off.

## Building

You need JDK 17, the Android SDK (platform 37, build tools 36.0.0) with NDK 28.2.13676358, Node.js 20 and git.

```sh
export ANDROID_SDK=/path/to/sdk ANDROID_NDK=/path/to/sdk/ndk/28.2.13676358
./buildsystem/compile.sh --init          # libvlcjni, the VLC sources, the Gradle wrapper
./buildsystem/compile-remoteaccess.sh    # the remote access web app, which goes into the APK
./gradlew :application:app:assembleDebug -PnagmedarAbis=arm64-v8a
```

- The app is built against the libVLC 4 and medialibrary AARs that VideoLAN publishes; libVLC itself is not
  compiled. VLC 4 is the default; `compile.sh -vlc3` and `-PforceVlc3` select the VLC 3 branch.
- The music engine and the lab tools are native and built apart:
  `buildsystem/nagmedar-native/build.sh android <prefix>` builds FFmpeg, TagLib, libopenmpt, libopus, LAME and
  libusb for arm64 and puts `libnagmedar_audio.so` and `libnagmedar_lab.so` into their modules. Without them
  the app still builds and runs: it says that the engine is missing and plays music through libVLC.
- Two services need API keys of your own at build time, from the environment or as Gradle properties:
  `NAGMEDAR_PODCASTINDEX_KEY` and `NAGMEDAR_PODCASTINDEX_SECRET` (without them the podcast search asks iTunes
  alone), `NAGMEDAR_LASTFM_API_KEY` and `NAGMEDAR_LASTFM_SECRET` (without them Last.fm scrobbling stays off;
  ListenBrainz needs only the user's own token).
- The tests, as CI runs them:

  ```sh
  ./gradlew :application:nagmedar-ui:testDebugUnitTest :application:tools:testDebugUnitTest \
    :application:nagmedar-data:testDebugUnitTest :application:nagmedar-session:testDebugUnitTest \
    :application:nagmedar-lab:testDebugUnitTest :application:nagmedar-audio:testDebugUnitTest \
    -PnagmedarAbis=arm64-v8a --continue
  ```

  About 3,200 tests; the interface tests also draw about 490 screenshots, which CI compares with the
  references in `application/nagmedar-ui/src/test/screenshots`.

GitHub Actions (`.github/workflows/ci.yml`) runs on every push to `master` and on every pull request: the
debug build with the tests and the screenshot comparison, the release build that R8 shrinks, and the host
tests of the native engine. A second workflow (`emulator.yml`) walks through the built app on emulators.
These runs upload no APK; releases are made by manual jobs, described in
[buildsystem/release/README.md](buildsystem/release/README.md) (Turkish).

## Where things are

| Path | What it holds |
| --- | --- |
| `application/nagmedar-ui` | The Compose interface: screens, components, their tests and the reference screenshots |
| `application/nagmedar-data` | Nağmedar's own data in Room: podcasts, radio stations, the lyrics cache, per-file settings |
| `application/nagmedar-session` | The Media3 session: lock screen, notification, Bluetooth, Android Auto |
| `application/nagmedar-audio`, `native/audio` | The music engine: its Kotlin side and its native code |
| `application/nagmedar-lab`, `native/lab` | The media probe and the USB audio tools |
| `application/nagmedar-tags` | The tag editor's core, from Metadator (AGPL-3.0, see Licence) |
| `application/nagmedar-walkman` | Copy to Walkman |
| `application/vlc-android`, `medialibrary`, `application/resources`, `application/tools`, `application/remote-access-*` | VLC for Android's code: the playback service, the media library, VLC's settings, remote access |
| `buildsystem/` | Build, CI, release and branding scripts |
| `testmedia/` | A synthesized set of test media |

## Source chain

The app, the JNI layer and the VLC engine come from three linked sources, each pinned to a tested
commit:

| Link | Source | Pinned by |
| --- | --- | --- |
| Application | this repository (`master`) | — |
| libvlcjni | branch `libvlcjni/nagmedar` of this repository, a copy of [VideoLAN's libvlcjni](https://code.videolan.org/videolan/libvlcjni) made by the *libvlcjni aynası* workflow | `LIBVLCJNI_TESTED_HASH` in `buildsystem/compile.sh` |
| VLC | [hesaplarimdijital-coder/vlc](https://github.com/hesaplarimdijital-coder/vlc) | `VLC_TESTED_HASH` in libvlcjni's `buildsystem/get-vlc.sh`, plus libvlcjni's VLC patches |

`buildsystem/compile.sh` reads the links from the environment, so each can point to another fork:

| Variable | Default |
| --- | --- |
| `LIBVLCJNI_REPOSITORY` | `https://github.com/hesaplarimdijital-coder/vlc-android.git` |
| `LIBVLCJNI_BRANCH_OVERRIDE` | `libvlcjni/nagmedar` (VLC 4) / `libvlcjni/upstream-3.x` (VLC 3) |
| `VLC_REPOSITORY` | `https://github.com/hesaplarimdijital-coder/vlc.git` (VLC 4) / VideoLAN's VLC (VLC 3) |

`compile.sh` passes `VLC_REPOSITORY` to libvlcjni's `get-vlc.sh --vlcgit`, which clones its
`master` and resets it to `VLC_TESTED_HASH`; the fork's `master` must contain that commit, so do
not rewrite its history. The *libvlcjni aynası* workflow refreshes `libvlcjni/upstream-*` from
VideoLAN on demand and never touches `libvlcjni/nagmedar`.

To change the engine: commit to the VLC fork, then on `libvlcjni/nagmedar` move
`VLC_TESTED_HASH` (and the patches) to it, then bump `LIBVLCJNI_TESTED_HASH` here. To build from
VideoLAN's libvlcjni instead, set `LIBVLCJNI_REPOSITORY=https://code.videolan.org/videolan/libvlcjni.git`
and `LIBVLCJNI_BRANCH_OVERRIDE=master`.

## Nağmedar and VLC

Nağmedar was forked from VLC for Android's `master` of 7 October 2026 (commit `91c7801451`). It keeps VLC's
playback service, media library and libVLC, replaces the interface, drops video, and adds its own music
engine, podcast and radio pages and tools. A fix that belongs in VLC itself is better sent to
[VideoLAN](https://code.videolan.org/videolan/vlc-android), whose README describes VLC for Android's own
structure and build.

Nağmedar is an independent project. It is not affiliated with VideoLAN and not endorsed by it. VLC and the VLC
cone logo are trademarks of VideoLAN; Nağmedar uses its own name and its own icons.

## Licence

- The code that comes from VLC for Android and Nağmedar's own code are free software under the **GNU General
  Public License, version 2 or (at your option) any later version**: [COPYING](COPYING).
- The tag editor's core, [`application/nagmedar-tags`](application/nagmedar-tags), comes from
  [Metadator](https://github.com/BobbyESP/Metadator) by Gabriel Fontán (BobbyESP), by way of the maintainer's
  fork of it, and is under the **GNU Affero General Public License, version 3**:
  [its LICENSE](application/nagmedar-tags/LICENSE).
- An APK is built from both. The two licences meet at version 3: code under “GPL version 2 or later” may be
  used under version 3, and GPL version 3 allows combining with code under the AGPL version 3. A build that
  contains the tag editor is therefore distributed under the GPL version 3 as a whole, with the AGPL
  version 3 applying to the tag editor's part.
- The VLC authors keep their copyright and are credited in the app, which also lists the third-party
  components it contains with their licences (Settings › About and licences): libVLC and its codecs, FFmpeg,
  TagLib and the others.

## Feedback and contributions

Problems and suggestions go to [Issues](../../issues), in English or Turkish. Pull requests are welcome; please
read [CONTRIBUTING.md](CONTRIBUTING.md) first. For a security problem see [SECURITY.md](SECURITY.md).

## How it is made

The product definition, the design decisions and the acceptance testing are the maintainer's. The code is
written with AI coding agents (Claude Code) and held in place by the tests, the reference screenshots and the
emulator walks above.
