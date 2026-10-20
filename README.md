# Tracker

**Milk, rent and garage tracker for Android.** Built with Kotlin, Jetpack Compose and Material 3.

Tracker keeps the household accounts in one place: the every-other-day milk delivery and its bill,
monthly rent from rentees, and the garage rent. It works fully offline. It has no internet permission,
no accounts and no analytics, and your data stays on your phone.

![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF)
![License](https://img.shields.io/badge/license-All%20rights%20reserved-red)

---

## Features

### Milk
- **Every-other-day schedule.** Milk days repeat every 2 days from a start day you choose.
- **One-tap daily answer.** On a milk day, the Home screen asks *"Aaj doodh laya?"* and you tap **Haan** or **Nahi**.
- **Running bill.** The unpaid amount keeps adding up across months until you tap **Mark as Paid**. Skipped days are not charged.
- **Skipped days.** Add past or future skips with the date picker (only milk days can be picked), and remove them with one tap.
- **Payment history with undo.** Every *Mark as Paid* is recorded, so a mistaken one can be undone.

### Rentees
- Add, edit and delete rentees. Each one has a monthly rent and any previous dues.
- Tap the **Paid / Not Paid** pill to set this month's status.
- **Automatic month rollover.** When a new month starts, unpaid rent moves into *pending previous*. This includes every month the app wasn't opened.
- Use **Mark received** when someone pays off their old dues.
- See the totals pending and collected this month, plus recent payments.

### Garage
- Monthly garage rent with the same rollover rules.
- Paid / Not Paid toggle, editable previous dues, a **Dues paid** button and payment history.

### Reminder
- A daily notification at a time you choose: *"mene doodh leke ana ha aj ya ni"*.
- On milk days the notification has **Haan, laya / Nahi** buttons, so you can answer without opening the app.
- It can be set to remind on milk days only, or switched off completely.
- The reminder survives reboots, app updates and time-zone changes.

### Everything else
- **Home dashboard.** Shows the milk bill, rent pending, garage status and the grand total, and updates live.
- **Backup and restore.** Export all data to a `.json` file and restore it on another phone.
- **Currency symbol.** Choose ₹, Rs, PKR, $ or type your own.
- Light and dark themes, plus Material You colours on Android 12+.

---

## Install

### Download a built APK (easiest)
1. Open the repository's **Actions** tab and select the latest green **Build APK** run.
2. Under **Artifacts**, download **Tracker-release-apk** and unzip it.
3. Copy the `.apk` to your phone, open it, and allow installs from that source.

Every push to `main` builds a new APK automatically.

> Without signing secrets (below), the APK is signed with a debug key. That works fine for personal
> use. If you later switch to your own release key, uninstall the debug-signed version first.
> **Make a backup first** (Settings → Export backup), because uninstalling deletes the app's data.

### Build it yourself
Requirements: **Android Studio** (Ladybug 2024.2 or newer), or JDK 17 + Android SDK 34.

```bash
git clone https://github.com/mustafa007-1/tracker-app.git
cd tracker-app
./gradlew assembleRelease        # APK -> app/build/outputs/apk/release/
./gradlew testDebugUnitTest      # run the unit tests
```

Or open the folder in Android Studio and press **Run ▶** with your phone connected (USB debugging on).

---

## Signing with your own key (optional)

1. Create a keystore once and keep it and its passwords safe. You need the same key for every future update.
   ```bash
   keytool -genkeypair -v -keystore tracker-release-key.jks \
     -alias tracker -keyalg RSA -keysize 2048 -validity 9125
   base64 -w 0 tracker-release-key.jks   # copy the output
   ```
2. In the GitHub repo, go to **Settings → Secrets and variables → Actions** and add:

   | Secret | Value |
   |---|---|
   | `TRACKER_KEYSTORE_BASE64` | the base64 text from step 1 |
   | `TRACKER_STORE_PASSWORD` | keystore password |
   | `TRACKER_KEY_ALIAS` | `tracker` |
   | `TRACKER_KEY_PASSWORD` | key password |

3. Re-run the **Build APK** workflow. The APK is now signed with your key.

To sign locally, put `tracker-release-key.jks` in the project root and set the same three
`TRACKER_*` variables in your environment. `*.jks` files are git-ignored and never get committed.

---

## Reliable notifications

Some phones (Xiaomi, Oppo, Vivo, Huawei, some Samsung models) stop background alarms. To keep the reminder working:
- Allow **notifications** when the app asks (Android 13+).
- Go to **Settings → Open app settings → Battery** and choose **Unrestricted**.
- On MIUI / ColorOS, also turn on **Autostart** for Tracker.

---

## How the numbers are calculated

| | Rule |
|---|---|
| Milk day | The start day, then every 2nd day after it |
| Milk bill | (milk days since the last payment − skipped days) × liters per visit × price per liter |
| "This month" | The same calculation, limited to the 1st of this month through today |
| Rent rollover | When a new month starts: pending previous += last month's rent if it was unpaid, plus the full rent for every month the app wasn't opened |
| Total pending (rentee / garage) | pending previous + this month's rent if it isn't paid yet |

Changing the price or liters per visit applies to the whole unpaid period. Settle the bill
before you change the price if you want the old rate to apply to past milk.

---

## Project structure

```
app/src/main/java/com/tracker/app/
├── MainActivity.kt          bottom navigation, permission request, foreground housekeeping
├── TrackerApplication.kt    app-wide repository
├── data/                    Room (skipped days, rentees, payments), DataStore settings,
│                            MilkCalculator + RentMath (pure logic), repository, backup
├── notification/            daily alarm, reminder + action buttons, reboot handling
└── ui/                      home, milk, rentees, garage, settings, theme, shared components
app/src/test/                unit tests for the milk and rent calculations
.github/workflows/           CI: tests + APK build on every push
```

Tech: Kotlin 1.9 · Compose BOM 2024.06 · Material 3 · Room 2.6 · DataStore · AGP 8.5 · Gradle 8.7 · min SDK 26, target SDK 34.

---

## Copyright

Copyright © 2026 **Mustafa** ([@mustafa007-1](https://github.com/mustafa007-1)). All rights reserved.

This is proprietary software. You may not copy, modify, distribute or sell the source code or the
app without written permission. See [LICENSE](LICENSE) for details. To ask for permission,
contact the owner through their [GitHub profile](https://github.com/mustafa007-1).
