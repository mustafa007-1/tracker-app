# Tracker — Milk / Rentees / Garage Rent tracker

A personal-use Android app (Kotlin + Jetpack Compose, Material 3, Room, DataStore).
100% offline — no internet permission, no cloud, no analytics.

## Why you're getting source code, not a ready APK

I built this entire project for you, but I generate it inside a sandboxed
environment that only has access to npm/PyPI/GitHub-style package mirrors —
it does **not** have access to Google's Maven repository or the Android SDK,
which are required to actually run Gradle and compile an Android app. So I
can't compile/sign the APK myself in this conversation.

The good news: turning this project into an installed APK on your phone takes
about 10 minutes once it's open in Android Studio, and the steps below are
exact and copy-pasteable.

## 1. Requirements

- **Android Studio** (Ladybug/2024.2 or newer) — free, from developer.android.com/studio
- That's it — Android Studio bundles the JDK and will download the Android
  SDK + Gradle + all libraries automatically the first time you open the
  project (it needs internet for this one-time setup).

## 2. Open the project

1. Unzip `TrackerApp.zip` somewhere on your computer.
2. Open Android Studio → **Open** → select the unzipped `TrackerApp` folder.
3. Wait for "Gradle sync" to finish (progress bar at the bottom). First sync
   can take a few minutes as it downloads dependencies.

## 3. Try it on your phone first (recommended)

1. On your phone: Settings → About phone → tap "Build number" 7 times to
   enable Developer Options → enable **USB debugging**.
2. Plug your phone into your computer, allow the debugging prompt.
3. In Android Studio, pick your device from the toolbar dropdown and click
   the green ▶ **Run** button. The app installs and launches directly —
   no signing needed for this.

## 4. Build a signed release APK

You have two options — pick whichever suits you.

### Option A — Android Studio (fastest if you're willing to install it)

1. **Build menu → Generate Signed App Bundle / APK…**
2. Choose **APK** → Next.
3. Click **Create new…** to make a keystore (you only do this once — keep the
   `.jks` file and passwords safe, you'll need them for any future updates):
   - Key store path: pick a folder, e.g. `tracker-release-key.jks`
   - Password: choose a strong password (write it down)
   - Alias: `tracker`, with its own password
   - Validity: 25 years is fine
   - Fill in any name/org fields (they can be anything for a personal app)
4. Next → select **release** build variant → check both **V1** and **V2**
   signature versions → **Finish**.
5. Android Studio builds the APK and shows a notification "APK generated
   successfully" with a **locate** link. The file will be at:
   `app/release/app-release.apk`

### Option B — GitHub Actions (build entirely in the cloud, nothing installed locally)

This project already includes `.github/workflows/build-apk.yml`, which
builds and signs the APK on GitHub's servers every time you push. Steps:

1. **Create a GitHub account** if you don't have one (github.com — free).
2. **Create a new repository** — click the `+` top-right → *New repository*
   → name it e.g. `tracker-app` → set it to **Private** → Create.
3. **Upload the project** — on the new repo's page: *Add file* → *Upload
   files* → drag the entire unzipped `TrackerApp` folder (including the
   hidden `.github` folder — if your OS hides it, show hidden files first)
   into the browser window → scroll down → *Commit changes*.
   - If drag-and-drop of a whole folder doesn't work in your browser, zip
     the `.github` folder separately and upload/extract it, or use
     **github.dev**: go to your repo, press `.` on your keyboard to open a
     free in-browser VS Code editor, and drag files there instead.
4. **Generate a signing keystore using GitHub Codespaces** (a free
   browser-based dev environment — no local install):
   - On your repo page, click the green **Code** button → **Codespaces**
     tab → **Create codespace on main**. Wait for it to load (it's a full
     VS Code in your browser with a JDK already installed).
   - In the Codespace's terminal (bottom panel), run:
     ```bash
     keytool -genkeypair -v -keystore tracker-release-key.jks \
       -alias tracker -keyalg RSA -keysize 2048 -validity 9125
     ```
   - It will ask for a keystore password, your name/org (anything is fine),
     and whether the key password should match the keystore password (yes
     is simplest — just press Enter).
   - Then base64-encode it so it can be pasted into a GitHub Secret:
     ```bash
     base64 -w 0 tracker-release-key.jks > keystore-base64.txt
     cat keystore-base64.txt
     ```
   - Copy the entire printed output (it's one long line).
   - **Delete the codespace when done** (Codespaces tab → your codespace →
     ⋯ → Delete) so the keystore doesn't linger anywhere, and keep a copy of
     the `.jks` file and your passwords somewhere safe on your own computer
     for future updates — download it from the Codespace via right-click →
     Download on the file in the Explorer panel before deleting.
5. **Add 4 GitHub Secrets** — repo → **Settings** → **Secrets and variables**
   → **Actions** → **New repository secret**, add each of these:
   | Name | Value |
   |---|---|
   | `TRACKER_KEYSTORE_BASE64` | the long base64 string you copied |
   | `TRACKER_STORE_PASSWORD` | the keystore password you chose |
   | `TRACKER_KEY_ALIAS` | `tracker` |
   | `TRACKER_KEY_PASSWORD` | the key password you chose (same as store password if you pressed Enter) |
6. **Run the build** — go to the **Actions** tab → **Build Signed APK** on
   the left → **Run workflow** button → **Run workflow**. It takes about
   3–5 minutes.
7. **Download the APK** — click the finished run → scroll to **Artifacts**
   → download **Tracker-release-apk** (a zip containing `app-release.apk`).

## 5. Install it on your phone

1. Copy `app-release.apk` to your phone (USB transfer, or email/Drive to
   yourself, or `adb install app-release.apk` from a terminal).
2. On your phone, open the file. Android will ask to allow installs from
   this source the first time — allow it, then **Install**.
3. Works on Android 8.0 (API 26) and up, as specified.

## 6. For reliable daily notifications

Android aggressively manages background alarms on some phones (especially
Xiaomi, Oppo, Vivo, Huawei, and some Samsung models). For the 8 AM reminder
to fire reliably every day:

- When first opened, the app will ask for **notification permission**
  (Android 13+) — allow it.
- Go to your phone's Settings → Apps → Tracker → Battery → set to
  **Unrestricted** / disable battery optimization for this app.
- On MIUI/ColorOS/etc. phones, also check for an "Autostart" toggle for
  Tracker and enable it.

## How the app works (so the numbers make sense)

- **Milk schedule**: the very first day you open the app becomes the
  "anchor" day. Milk days are the anchor day, then every other day after
  that (anchor, anchor+2, anchor+4, …), 2 liters each visit by default.
- **Skipped days** subtract from that schedule (no charge for that visit).
  You can add/remove skipped days manually from the Milk tab (+ button) —
  useful if you need to correct a day or add one from before you started
  using the app.
- **Total unpaid** automatically carries forward: it's the value of every
  milk day since you last tapped **"Mark as Paid"**, minus skips — so it
  naturally spans multiple months if you don't pay every month.
- **Rentees & Garage**: at the start of a new calendar month, if last
  month's rent wasn't marked Paid, it rolls into "Pending previous"
  automatically and the current-month toggle resets to Not Paid.
- All data lives in a local Room database + DataStore preferences under the
  app's private storage — nothing leaves the phone, no internet permission
  is even declared in the manifest.

## Project structure

```
app/src/main/java/com/tracker/app/
  MainActivity.kt              — nav host + bottom navigation, permission request
  TrackerApplication.kt        — app-wide repository instance
  data/                        — Room entities/DAOs, DataStore prefs, MilkCalculator, Repository
  notification/                — AlarmManager scheduling, BroadcastReceivers, notification builder
  ui/home, ui/milk,
  ui/rentees, ui/garage,
  ui/settings                  — one ViewModel + one Screen per section
  ui/theme                     — Material 3 light/dark theme
  ui/components                — shared Compose widgets (stat cards, status pill, formatters)
```

## If Gradle sync shows a version error

Dependency versions here (AGP 8.5.2, Kotlin 1.9.24, Compose BOM 2024.06.00)
were current as of this writing. If Android Studio suggests newer compatible
versions during sync, accepting its suggestion is safe — the code doesn't
depend on anything version-specific.
