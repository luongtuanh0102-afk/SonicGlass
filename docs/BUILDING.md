# Building Sonic Glass from a phone

Everything below can be done on an Android phone. You need: a GitHub account, a browser, and the free **Termux** app.

Install Termux from **F-Droid** (https://f-droid.org/packages/com.termux/), not from Google Play (the Play version is outdated and broken).

---

## Part 1: Put the code on GitHub

Why Termux: the GitHub mobile site cannot upload folders or hidden folders such as `.github`.

### 1.1 Create a GitHub token (one time)

1. GitHub → your photo → **Settings** → **Developer settings** → **Personal access tokens** → **Fine-grained tokens** → **Generate new token**.
2. Repository access: **Only select repositories** → `SonicGlass`.
3. Repository permissions: set **Contents: Read and write** and **Workflows: Read and write**.
4. Generate, then copy the token. Treat it like a password. Never paste it into the repo.

### 1.2 Push the code

Save `SonicGlass-1.0.0-source.zip` into your phone's **Downloads** folder, then in Termux:

```bash
termux-setup-storage          # tap Allow
pkg update -y && pkg install -y git unzip
cd ~
git clone https://github.com/luongtuanh0102-afk/SonicGlass.git
cd SonicGlass
git checkout -b main 2>/dev/null || true

# remove old files but keep .git
find . -mindepth 1 -maxdepth 1 ! -name .git -exec rm -rf {} +

unzip -q ~/storage/downloads/SonicGlass-1.0.0-source.zip -d ~/sg-unzip
cp -a ~/sg-unzip/SonicGlass/. .
chmod +x gradlew

git add -A
git status --short | head -20     # check: no .jks / .keystore / .b64 files!
git config user.name  "Your Name"
git config user.email "you@example.com"
git commit -m "Sonic Glass 1.0.0 source"
git push -u origin main           # username = your GitHub name, password = the token
```

## Part 2: First build (debug APK)

1. GitHub repo → **Actions** tab → **Android CI** → **Run workflow** → **Run workflow**.
2. Wait about 5 to 10 minutes. Open the run.
3. **If it is red:** open the failed step, copy the red error lines, and send them to me. This is expected on a first build of code that was never compiled. I will fix and you re-run.
4. **If it is green:** scroll to **Artifacts** → download **SonicGlass-debug-apk**. Unzip it (the Files app can do this) to get the `.apk`.

### Install the APK

1. Open the `.apk` from the Files app.
2. If asked, allow **Install unknown apps** for that app (Files / Chrome).
3. Tap **Install**. Open **Sonic Glass**, allow *Music and audio* and *Notifications*.

Then work through [TESTING.md](TESTING.md).

## Part 3: Signed release APK

The debug APK is for testing. A **release** APK must be signed with **your private key**.

### 3.1 Create the key (one time, in Termux)

```bash
pkg install -y openjdk-17
cd ~
keytool -genkeypair -v -keystore sonicglass-release.jks \
  -alias sonicglass -keyalg RSA -keysize 4096 -validity 10000
```

Choose a strong password. Keep the answers somewhere safe.

> **BACK UP `sonicglass-release.jks` AND THE PASSWORD NOW** (private cloud drive or password manager). If you lose them you can never publish an update that installs over the old version. Never commit them. Never share them. This repository is public, so never upload the key as a workflow artifact either.

### 3.2 Add the 4 GitHub secrets

Repo → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**. (On a phone, use your browser's **Desktop site** option if the menu is hard to find.)

| Secret name | Value |
|---|---|
| `SONICGLASS_KEYSTORE_BASE64` | the base64 text of the `.jks` file (see below) |
| `SONICGLASS_KEYSTORE_PASSWORD` | the keystore password |
| `SONICGLASS_KEY_ALIAS` | `sonicglass` |
| `SONICGLASS_KEY_PASSWORD` | the key password (same as above if you pressed Enter at that prompt) |

Get the base64 text:

```bash
# Easiest: install the "Termux:API" app from F-Droid, then
pkg install -y termux-api
base64 -w0 ~/sonicglass-release.jks | termux-clipboard-set
# now paste into the GitHub secret box

# Without Termux:API: print it and long-press to select all, then copy
base64 -w0 ~/sonicglass-release.jks
```

### 3.3 Build the signed APK

Run **Android CI** again. The log now has *Verify release APK signature* with the certificate details, and the **SonicGlass-release-apk** artifact contains `SonicGlass-1.0.0.apk` and a `.sha256` file.

To publish a GitHub Release automatically, see [RELEASING.md](RELEASING.md).

## Building on a computer (optional)

Needs JDK 17 and the Android SDK (platform 35). From the project folder:

```bash
./gradlew testDebugUnitTest assembleDebug     # debug APK: app/build/outputs/apk/debug/
```

For a signed release, set the four environment variables used in `app/build.gradle.kts`
(`SONICGLASS_KEYSTORE_PATH`, `SONICGLASS_KEYSTORE_PASSWORD`, `SONICGLASS_KEY_ALIAS`, `SONICGLASS_KEY_PASSWORD`) and run `./gradlew assembleRelease`.

## Troubleshooting

| Problem | Fix |
|---|---|
| Workflow red at "Unit tests" or "Build debug APK" | Send me the red error lines. |
| "Release APK skipped" warning | Signing secrets missing or misspelled (names are case-sensitive). |
| App says "App not installed" | Uninstall any older Sonic Glass first. A debug build and a release build have different signatures and cannot replace each other. |
| No notification / lock-screen controls | Allow Notifications for Sonic Glass in Android Settings. |
| Library empty | Allow *Music and audio* permission; make sure files are real audio of 20 s or longer; tap the refresh icon. |
