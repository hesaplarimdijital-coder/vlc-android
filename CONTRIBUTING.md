# Contributing to Nağmedar

Nağmedar is one person's project, made for its maintainer's own devices and published so that others can
use, study and change it. That decides what to expect:

- **Bug reports are welcome and are read.** A fix comes when the maintainer can reproduce the problem and
  has the time. Only two devices are at hand, a Galaxy S24 and a Galaxy Tab S11 Ultra; a problem on another
  device may have to wait for someone who owns one.
- **Suggestions are welcome too**, but Nağmedar stays an audio player, and what goes into it is the
  maintainer's decision. If you need something else, forking is fair: that is what the licence is for.
- You can write in **English or Turkish**.

## Reporting a problem

Open an [issue](../../issues) with:

- the version (Settings › About and licences) and where the build came from (your own build, a release);
- the device and its Android version;
- what you did, what you expected and what happened. For a playback problem, the file's format and whether
  the music engine is on (Settings › Music) help a lot.

A problem that VLC for Android has as well belongs in
[VideoLAN's tracker](https://code.videolan.org/videolan/vlc-android/-/issues).
For a security problem, see [SECURITY.md](SECURITY.md); please do not put its details in a public issue.

## Building and testing

The [README](README.md#building) has the steps: the debug build, the native engine, the API keys, and the
tests as CI runs them. CI runs on every pull request.

## Pull requests

- One change in one pull request, with what it does and why.
- **Tests.** Nağmedar's own code lives in the `application/nagmedar-*` modules and is covered by unit and
  interface tests; a change comes with its tests. The interface tests draw screenshots into
  `application/nagmedar-ui/build/outputs/screenshots`, and CI compares them with the references in
  `application/nagmedar-ui/src/test/screenshots`. If your change is meant to alter a screen, copy the new
  images over the references in the same pull request, and only those.
- **Texts.** Every text a user sees exists in English (`values/strings.xml`) and in Turkish
  (`values-tr/strings.xml`); the Turkish terms follow
  [TERIMLER.md](application/nagmedar-ui/TERIMLER.md). If a feature changes, the in-app guide changes with it
  ([guide-en.md](application/nagmedar-ui/src/main/assets/guide/guide-en.md),
  [guide-tr.md](application/nagmedar-ui/src/main/assets/guide/guide-tr.md)).
- **Privacy.** No analytics, no ads, no accounts. A feature that goes online says so in the guide's privacy
  section and can be turned off.
- **VLC's files.** Keep the files that come from VLC for Android close to upstream where you can; a fix
  that VLC needs too is better sent to VideoLAN.
- Code comments and commit messages are in English. [CHANGELOG.md](CHANGELOG.md) is in Turkish and is
  written by the maintainer.

## Licence of your contribution

There is no contributor agreement to sign. By sending a contribution you agree that it is licensed like the
files it changes: under the GNU GPL, version 2 or any later version, or, in `application/nagmedar-tags`,
under the GNU AGPL, version 3. The [README](README.md#licence) explains how the two fit together.
