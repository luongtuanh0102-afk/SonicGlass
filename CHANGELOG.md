# Changelog

## Unreleased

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
