# Security

Nağmedar is maintained by one person in his own time. Reports are read; fixes are made as time allows, and
only the latest version is fixed.

## Reporting a vulnerability

Please do not describe a vulnerability in a public issue.

Use GitHub's private report instead: the repository's **Security** tab › **Report a vulnerability**. If that
form is not offered, open an [issue](../../issues) that says only that you have a security report, without
the details, and the maintainer will arrange a private way to receive it.

Say which version you looked at (Settings › About and licences), what an attacker needs (the same network,
a file the user opens, an installed app) and what they gain.

## What is Nağmedar's and what is VLC's

Nağmedar's own code is in the `application/nagmedar-*` modules and under `native/`: the interface, the music
engine, the podcast and radio pages, the tag editor, the converter, Copy to Walkman. Its changes to remote
access from a browser (HTTPS, the one-time code) and the way server passwords and tokens are kept (encrypted
with an Android Keystore key) are in scope too.

libVLC, the media library and the rest of VLC for Android come from VideoLAN. A vulnerability there is
VideoLAN's to fix and is best reported to them: <https://www.videolan.org/security/>. If you are not sure
which side a problem is on, report it here.

## Builds

Debug and “personal” builds are signed with a key that is published in this repository, so that every
machine can build an APK that installs over the last one. Anyone can sign an APK with that key: install such
a build only if you built it yourself, and do not pass it on. Public releases, when there are any, are
signed with a private key.
