# Versioning and update strategy

## Version numbers

Semantic versioning: `MAJOR.MINOR.PATCH`.

- **PATCH**: bug fixes only (`1.0.1`).
- **MINOR**: new features, nothing removed (`1.1.0`).
- **MAJOR**: big or breaking change (`2.0.0`).

Two values in `gradle.properties` control everything:

```properties
sonicglass.versionName=1.0.0
sonicglass.versionCode=10000
```

`versionCode = MAJOR*10000 + MINOR*100 + PATCH`. So `1.0.1` is `10001`, `1.2.0` is `10200`.
**versionCode must always go up**, otherwise Android refuses to install the update over the old one.

## Why updates keep working

Android only installs an APK over an existing app when:

1. the **package name** is the same (`com.sonicglass.app`), and
2. it is signed with the **same key**, and
3. `versionCode` is **higher**.

So: always sign releases with the same private key (see BUILDING.md part 3), and never lose it.
Playlists, favorites and settings are kept on update because they live in the app's private storage.

Debug APKs use a different (debug) key from release APKs. Switching between them needs an uninstall first.

## Release steps

1. Update `gradle.properties` (both values) and add notes to `CHANGELOG.md`.
2. Commit and push to `main`. Wait for **Android CI** to go green.
3. Test the build on your phone using [TESTING.md](TESTING.md).
4. Create and push a tag that matches the version exactly:

   ```bash
   git tag v1.0.1
   git push origin v1.0.1
   ```

5. The workflow builds the signed APK and publishes a **GitHub Release** with the APK and its SHA-256 checksum. It refuses to publish if the tag does not match `versionName` or if the APK is unsigned.

## How users get updates (direct distribution)

Version 1.0.0 has no Internet permission, so it **cannot check for updates by itself**. That is deliberate (privacy, simplicity). Updates are manual:

- Download the new APK from **Releases** and open it. It installs over the old version.
- Optional: users can install the free **Obtainium** app and point it at this GitHub repo; it watches Releases and offers updates.

Possible later step (not in 1.0.0): an opt-in "check for updates" button that reads the latest Release from GitHub. It would require adding the INTERNET permission, so it should be a conscious decision.

## Checksums

Each release has `SonicGlass-X.Y.Z.apk.sha256`. To verify on a phone (Termux): `sha256sum SonicGlass-X.Y.Z.apk`.
