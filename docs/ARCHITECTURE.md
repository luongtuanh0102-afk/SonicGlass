# Architecture

Single-module Android app, Kotlin, Jetpack Compose (Material 3), AndroidX Media3.

```
app/src/main/java/com/sonicglass/app/
├── MainActivity.kt           Edge-to-edge host, owns the ViewModel, forwards onResume
├── MainViewModel.kt          Single source of UI state (library, player, lyrics) + all actions
├── playback/
│   └── PlaybackService.kt    MediaSessionService + ExoPlayer (audio focus, noisy, wake lock)
├── data/
│   ├── Models.kt             Song, Playlist, SortOrder, sorting/filter/grouping (pure Kotlin)
│   ├── MediaStoreScanner.kt  Reads the device audio library
│   └── LibraryStore.kt       SharedPreferences persistence + JSON codec (StoreCodec)
├── lyrics/
│   └── Lyrics.kt             LRC parser + LyricsRepository (user-imported or sibling .lrc)
└── ui/
    ├── Theme.kt              Emerald Glass palette, glass modifier, background
    ├── Txt.kt                All Vietnamese UI text
    ├── Components.kt         Artwork loader, SongRow, dialogs, empty/loading states
    ├── Screens.kt            Library, Search, Playlists, Detail, Settings, Permission
    ├── NowPlaying.kt         Mini player, Now Playing (player / queue / lyrics pages)
    └── SonicRoot.kt          Navigation (tabs, detail routes, overlay), permission launchers
```

## How playback works

1. `MainViewModel` connects a `MediaController` to `PlaybackService` through a `SessionToken`.
2. The UI never touches ExoPlayer directly: it calls the controller (play, queue, seek).
3. `PlaybackService` owns the real `ExoPlayer` and its `MediaSession`. The session provides the media notification, lock-screen card, and headset/Bluetooth button handling.
4. `Player.Listener.onEvents` pushes state back into Compose state in the ViewModel. A 300 ms ticker updates the position only while playing.
5. Each queue entry is a `MediaItem` whose `mediaId` is the MediaStore id, so the UI can map the queue back to songs, and recents/favorites/playlists store those ids.

## Storage

SharedPreferences `sonicglass` (private): favorites, recents, playlists (JSON), sort order, shuffle, repeat.
Imported lyrics: `files/lyrics/<songId>.lrc` (private). Nothing is written to shared storage.
Room/DataStore were deliberately not used: fewer dependencies and no annotation processing, so less to go wrong in a first build. Revisit if data grows.

## Design decisions worth knowing

- No INTERNET permission, so no streaming and no online lyrics in 1.0.0. The preliminary package's "play HTTPS URL" feature was removed because it was outside the requirements and conflicts with the offline/privacy stance.
- Permissions: `READ_MEDIA_AUDIO` (Android 13+) or `READ_EXTERNAL_STORAGE` (up to Android 12), `POST_NOTIFICATIONS`, foreground-service media playback, `WAKE_LOCK`.
- The service is exported because the system and controllers (Bluetooth, lock screen) must bind to the session.
- Lyrics are read only from user-owned files. Android 13 normally blocks apps from reading arbitrary `.lrc` files beside music, so the reliable path is the per-song "Thêm file lời" import.
