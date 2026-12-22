# Changelog

## Unreleased

- Removed: Jamendo and Audius (code, settings fields, tests, the `JAMENDO_CLIENT_ID` build variable). Saved Jamendo/Audius favorites and playlist entries are no longer shown.
- New: YouTube as the online source. Search and Vietnam trending music via the YouTube Data API (key entered in Settings), played with YouTube's official embedded player. Plays only while the player is visible; no background playback.
- New: paste a YouTube / YouTube Music, Spotify, Apple Music or SoundCloud link into the Search box to play it in that service's official embedded player (title and thumbnail from oEmbed where available). No in-app search for Spotify, Apple Music or SoundCloud.
- Changed: online sources now sit behind a `MusicProvider` interface and a `ProviderRegistry` (parallel requests, round-robin merge, per-provider failure isolation). Jamendo and Audius behave as before.
- New: unit tests for the registry (merge, duplicates, failure isolation, skipped providers, capability filtering).
- Docs: `docs/ARCHITECTURE.md` no longer claims the app has no INTERNET permission.

## 1.0.0 (unreleased: build not yet verified)

Rebuilt from the preliminary "Release 1.0.0" package. Kept: emerald palette, glass cards, Media3 session service idea.

- New: MediaStore library scan with runtime permissions (music and notifications)
- New: songs, artists, albums, search, sorting
- New: favorites, recents, playlists (persistent)
- New: queue management, shuffle, repeat, Now Playing screen, mini player
- New: audio focus, headphone-unplug pause, wake lock, session activity, task-removed handling
- New: local lyrics (.lrc synced, .txt plain), never generated
- New: app icon, theme, edge-to-edge insets, loading/empty/error states
- New: Gradle wrapper (8.9), unit tests, CI workflow with signed release and GitHub Release publishing
- Fixed: track list pushing the player off-screen; seek bar fighting the finger; unsigned release output; missing notification permission
- Removed: HTTPS URL streaming and INTERNET permission (not in requirements; keeps the app fully offline)
