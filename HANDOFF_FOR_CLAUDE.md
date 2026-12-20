# SonicGlass — Handoff for Claude

## Project and source of truth
- Repository: https://github.com/luongtuanh0102-afk/SonicGlass
- Default branch: `main`
- Baseline commit at handoff preparation: `52f2f7b9531a5b0e0e24349164f1fdae094f2c4d`
- Android application ID: `com.sonicglass.app`
- Current stack: Kotlin, Jetpack Compose, AndroidX Media3; Java/Kotlin 17; minSdk 26, targetSdk 35.
- Primary test device: Samsung Galaxy A71, Android 13 / One UI 5.1, Snapdragon 730.

## Current project status
- Local MP3/MP4 import and playback were reported working by the project owner.
- Online discovery currently uses Jamendo and Audius.
- Main online implementation files include:
  - `app/src/main/java/com/sonicglass/app/online/OnlineApi.kt`
  - `app/src/main/java/com/sonicglass/app/ui/DiscoverScreen.kt`
- Existing Discover screen includes provider and genre filters, featured content, trending content, and recommendations.
- Vietnamese mainstream catalog coverage is currently limited; Jamendo/Audius do not guarantee a complete V-Pop catalog.

## Product direction agreed with the owner
Build SonicGlass as a modern, dark, multi-source music player with:
1. A unified library that can import/recognize links from YouTube Music, Spotify, Apple Music, and SoundCloud.
2. Metadata resolution (track, artist, album, artwork, duration, source) and deduplication across providers.
3. In-app playback only where the provider's official API/SDK and license terms permit it. Do not bypass DRM, subscriptions, ads, access controls, or extract unauthorized audio streams. For unsupported providers, preserve the imported item and offer a compliant playback path.
4. Keep Jamendo, Audius, and local-file playback.
5. Add a Vietnamese music/V-Pop discovery experience where lawful catalog access is available.
6. Add free-to-everyone advanced features: lossless/Hi-Res playback for genuinely lossless/high-resolution source files, equalizer/audio DSP, gapless playback, playlists, and Liquid Glass-inspired UI. Do not claim lossy sources become lossless by transcoding.
7. Prioritize smooth performance and reasonable RAM/CPU use on the Galaxy A71 / Snapdragon 730.

## Proposed technical direction
Use a hybrid architecture; do not rewrite the whole app in Rust just for novelty.
- Kotlin + Jetpack Compose: Android UI, navigation, lifecycle, permissions, provider integrations.
- AndroidX Media3: playback engine, audio focus, media session, background playback.
- Rust (NDK + JNI or UniFFI): only performance-sensitive DSP/audio processing or well-isolated native components after profiling demonstrates a benefit.
- Room: unified library and metadata cache.
- Define a provider interface so each source has explicit capabilities (metadata, search, playback, authentication, attribution, territories, and licensing constraints).

## VIP/free policy
All SonicGlass-developed features are free; no SonicGlass subscription or paywall. Third-party services may still require their own accounts or paid entitlements, and their terms must be respected.

## Build / APK handoff
- Latest verified GitHub Actions run known at handoff: https://github.com/luongtuanh0102-afk/SonicGlass/actions/runs/50560832781
- Run ID: `50560832781`
- Debug APK artifact: `SonicGlass-debug-apk` (artifact ID `17339177362`).
- Test reports artifact: `SonicGlass-test-reports` (artifact ID `17339520091`).
- The workflow reported unit tests, debug APK build, and debug artifact upload successful.
- Release signing was skipped because signing secrets were not configured; do not describe the current artifact as a signed release APK.
- Download artifacts from the Actions run page above (GitHub may require repository access).

## Suggested next steps for the incoming lead
1. Inspect the current `main` branch and CI workflow before changing anything; confirm the baseline commit is still current.
2. Map existing playback, repository, ViewModel, and data model boundaries.
3. Add a provider-neutral imported-link model and resolver, with tests for supported URL formats and malformed links.
4. Implement metadata import first; do not promise direct in-app playback until each provider's official permissions and technical capabilities are verified.
5. Add SoundCloud integration using its current official API rules, attribution, and stream authorization requirements.
6. Investigate official Apple Music / MusicKit, Spotify, and YouTube-supported integration options separately; document any requirement for the provider's own app/account.
7. Profile on the A71 before introducing Rust; add native DSP incrementally and keep a Kotlin fallback.
8. Run unit tests and build the debug APK in CI; test playback, background behavior, memory, and UI on a real device.

## Handoff notes
This document captures the product decisions and known baseline status from the prior development conversation. Re-check live repository state and provider documentation; do not assume the baseline commit or third-party API rules remain unchanged.
