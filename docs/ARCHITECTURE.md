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
├── online/
│   ├── OnlineApi.kt          YouTube Data API client, JSON parsers, genre list
│   ├── MusicProvider.kt      MusicProvider interface + YouTubeProvider
│   ├── LinkResolver.kt       Recognizes pasted YouTube/Spotify/Apple Music/SoundCloud links; oEmbed; embed URLs
│   └── ProviderRegistry.kt   Asks all providers in parallel, merges, isolates failures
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

- Online music (Discover and online search) uses the INTERNET permission. The only source is YouTube (official Data API, key entered by the user in Settings), behind the `MusicProvider` interface. The earlier "play any HTTPS URL" feature stays removed.
- Permissions: `READ_MEDIA_AUDIO` (Android 13+) or `READ_EXTERNAL_STORAGE` (up to Android 12), `POST_NOTIFICATIONS`, `INTERNET`, foreground-service media playback, `WAKE_LOCK`.
- The service is exported because the system and controllers (Bluetooth, lock screen) must bind to the session.
- Lyrics are read only from user-owned files. Android 13 normally blocks apps from reading arbitrary `.lrc` files beside music, so the reliable path is the per-song "Thêm file lời" import.

## Online providers

`MusicProvider` is one music source: `id`, `label`, `capabilities` (search, trending, needs a credential), `isConfigured()`, `trending(genre, limit)` and `search(query, limit)`. Implementations do blocking IO.

`ProviderRegistry` asks every provider that supports the request in parallel on `Dispatchers.IO`, then returns an `AggregateResult`: songs merged round-robin without duplicate keys, plus one `ProviderOutcome` per provider (`Ok`, `Failed`, or `Skipped` when a credential is missing). One provider failing never hides the others. `MainViewModel` builds a registry per request from the current settings and turns the outcomes into notes for the user.

Adding a source: implement `MusicProvider` and add it to `MainViewModel.providerRegistry()`. A source whose songs cannot be played by the in-app audio player needs its own official player, like `YouTubePlayerOverlay`. Only add sources whose official API and license terms allow in-app playback, and never put credentials in the repo or the APK.

## External playback (YouTube, Spotify, Apple Music, SoundCloud)

Songs from these services (`Song.isExternal`, keys `youtube:`, `spotify:`, `applemusic:`, `soundcloud:`) are never turned into media items for the audio player. `MainViewModel.playList` routes them to `playExternal`, which shows `ExternalPlayerOverlay`:

- YouTube: the official IFrame player in our own WebView, loaded with `https://<application id>` as the base URL so YouTube receives the required Referer.
- Spotify, Apple Music, SoundCloud: each service's official embed page in a WebView (`LinkResolver.embedUrl`).

The player stays visible and is paused when the app is backgrounded. Consequences: no background playback and no lock-screen controls for these songs, they cannot be added to the audio queue, and Spotify / Apple Music may play only short previews unless the user signs in to their account inside the embed. Local songs keep the normal Media3 path. Audio is never extracted from any service.

How songs get in: YouTube search and Vietnam trending through the Data API (`YouTubeProvider`), and any pasted link through `LinkResolver.parse`. Pasting a link into the Search box resolves it (`LinkApi` reads title and thumbnail from the service's public oEmbed endpoint when it has one) and shows it as a result. There is no in-app search for Spotify, Apple Music or SoundCloud, because that needs API credentials and accounts of their own.

The YouTube Data API key is entered by the user in Settings and stored in app preferences. It is never in the repo, the build, or CI.
