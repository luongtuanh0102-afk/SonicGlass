# Sonic Glass

An offline Android music player with an **Emerald Glass** look. It plays the music already on your phone, keeps playing in the background, and never needs the Internet.

- Package: `com.sonicglass.app` · Version: `1.0.0` · Android 8.0+ (minSdk 26, targetSdk 35)
- Test device: Samsung Galaxy A71, Android 13
- Distribution: direct APK (GitHub Releases). Not on Google Play.

## Status: read this first

> **Build status: NOT YET VERIFIED.**
> This source was written without access to the Android SDK, so it has **never been compiled by Gradle** and **never been run on a device**. Do not call it release-ready until the checklist in [docs/TESTING.md](docs/TESTING.md) passes.

What *has* been verified (real run, Kotlin 2.0.21 compiler + JUnit):

- Lyrics (LRC) parser and library logic (sorting, search, grouping, time formatting): **20 unit tests pass**.

What is **unverified** until you run the GitHub Actions build and test on a phone:

- Gradle/Android compilation of the app, Jetpack Compose UI, the playback service, notification, lock-screen and Bluetooth controls, audio-focus handling, permissions, and the signed APK.

## Features

| Area | What it does |
|---|---|
| Library | Scans audio through Android MediaStore. Songs, artists, albums. Search, 4 sort orders. |
| Favorites / Recents | Saved on the device, survive restarts. |
| Playlists | Create, rename, delete, add and remove songs. Saved on the device. |
| Player | Play/pause, previous/next, seek bar, shuffle, repeat (off/all/one), queue (jump, reorder, remove, play next, add). |
| Background | Media3 `MediaSessionService`: keeps playing when the app is closed; media notification; lock-screen controls; headset and Bluetooth buttons. |
| Interruptions | Pauses for calls and other apps (audio focus), pauses when headphones are unplugged. |
| Lyrics | Only from files you own: a `.lrc` (synced) or `.txt` you add per song, or a same-name `.lrc` next to the audio file if Android allows reading it. **Nothing is invented or downloaded.** |
| Design | Dark emerald glassmorphism, animated transitions, loading / empty / error states. |
| Privacy | No Internet permission. No tracking. |

Known limits of 1.0.0 (honest list): no equalizer, no sleep timer, no online lyrics, no embedded-tag lyrics, queue is reordered with up/down buttons (not drag), UI is Vietnamese only, R8 minification is off, playback queue is not restored after the app process is killed.

## Get an APK (phone only)

1. Follow **[docs/BUILDING.md](docs/BUILDING.md)** (step by step, written for a phone).
2. Run the **Android CI** workflow on GitHub.
3. Download the APK from the run's *Artifacts* (debug) or from *Releases* (signed).

## Documentation

- [docs/BUILDING.md](docs/BUILDING.md): put the code on GitHub, build, create the signing key, install.
- [docs/RELEASING.md](docs/RELEASING.md): versioning and update strategy.
- [docs/TESTING.md](docs/TESTING.md): device test checklist (nothing is tested on a device yet).
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): how the code is organised.
- [CHANGELOG.md](CHANGELOG.md)

## Security

Signing keys and passwords are never stored in the repository. The workflow reads them from GitHub Actions secrets. `.gitignore` blocks `*.jks`, `*.keystore`, `*.b64`.
