# Tracker

**A personal assistant for Android: reminders, calendar and expenses, in English and Roman Urdu**

Type or say *"kal shaam 5 baje dawai yaad dilana"* or *"petrol 1200"*. The app shows what it understood, and saves it when you tap **Save**. It works offline, and your data stays on your phone.

[![Build APK](https://github.com/mustafa007-1/tracker-app/actions/workflows/build-apk.yml/badge.svg)](https://github.com/mustafa007-1/tracker-app/actions/workflows/build-apk.yml)
![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-All%20rights%20reserved-red)

| Today | Assistant | Calendar | Money |
|---|---|---|---|
| ![Today screen](docs/today.png) | ![Assistant understanding Roman Urdu](docs/assistant.png) | ![Calendar](docs/calendar.png) | ![Money screen](docs/money.png) |
| **Rentees** | **Milk** | **Settings** | **Dark mode** |
| ![Rentees](docs/rentees.png) | ![Milk bill](docs/milk.png) | ![Settings](docs/settings.png) | ![Today in dark mode](docs/dark.png) |

---

## Contents

- [What it does](#what-it-does)
- [Features](#features)
- [What the assistant understands](#what-the-assistant-understands)
- [What changed in version 2.1.1](#what-changed-in-version-211)
- [What changed in version 2.1](#what-changed-in-version-21)
- [What changed in version 2.0](#what-changed-in-version-20)
- [System architecture](#system-architecture)
- [How a sentence becomes a reminder](#how-a-sentence-becomes-a-reminder)
- [Privacy](#privacy)
- [Tech stack](#tech-stack)
- [Project structure](#project-structure)
- [Install](#install)
- [Signing with your own key](#signing-with-your-own-key)
- [How the numbers are calculated](#how-the-numbers-are-calculated)
- [Testing](#testing)
- [Limitations and next steps](#limitations-and-next-steps)
- [Author](#author)
- [Copyright](#copyright)

---

## What it does

| # | Question | How the app answers it |
|---|---|---|
| 1 | What do I have to do? | Reminders, events and milk days in one calendar, with notifications |
| 2 | Where does my money go? | Expenses by category, a monthly budget and a forecast |
| 3 | Who still has to pay? | Milk bill, rent from rentees and garage rent, carried over month by month |
| 4 | Can I just ask? | An assistant that understands short sentences without internet |

---

## Features

**Today.** The day's plan, everything overdue, the next days, the milk question, spending so far and open bills. Tap the circle to finish a reminder, hold a row for more, and undo a slip for a few seconds.

**Calendar.** Month view with one-time and repeating reminders (daily, weekly, monthly, yearly). Events can have a length, and the app warns you when two overlap.

**Notifications.** Each reminder rings at its time with **Done** and **In 10 minutes**. If the phone was switched off, what you missed rings when it is on again.

**Money.** Categories are guessed from the note. Milk and garage payments are added by themselves, so no bill is typed twice.

**Assistant.** Adds reminders and expenses, and answers questions about your plan, your spending and your free time. Voice input uses the phone's own speech recognition. Autocorrect is off here, because an English keyboard turns *shaam 5 baje dawai* into *Shawn 5 bake Dawson*.

**Online AI (optional, off by default).** Connect Google Gemini, Groq or another service with your own API key. It is only asked when the app does not understand a sentence, or when you tap *Not what I meant*.

**Milk, rentees and garage.** Every-other-day milk schedule with skipped days, monthly rent with automatic carry-over, and a payment history with undo.

**Backup.** Export everything to one file and restore it on another phone.

---

## What the assistant understands

| You say | It proposes |
|---|---|
| `Remind me to call Ali tomorrow at 5pm` | Reminder, tomorrow, 5:00 PM |
| `kal subah paune 9 baje bank jana hai` | Reminder, tomorrow, 8:45 AM |
| `har mahine ki 5 ko bijli ka bill yaad dilana` | Reminder, the 5th of every month |
| `project meeting tomorrow from 3 to 4pm` | Event of 1 hour, with a warning if you are busy |
| `kal 1500 ka petrol dalwaya` | Expense of 1,500, Transport, **yesterday** |
| `skip milk tomorrow` | No milk tomorrow, if it is a milk day |
| `How much did I spend this month?` | Total, top categories and forecast |
| `Am I free tomorrow?` | Free hours between 9 AM and 9 PM |

*Kal* means both yesterday and tomorrow. The app decides by the subject: money was spent yesterday, a reminder is for tomorrow. The card always shows the full date, so you can check it before you save.

---

## What changed in version 2.1.1

The assistant now reads sentences with [Roman Urdu Parser](https://github.com/mustafa007-1/roman-urdu-parser), an open-source library that began in this app.

| Sentence | Version 2.1 | Now |
|---|---|---|
| `kal shaam 5 se 7 baje class` | 5 to 7 in the morning | 5 to 7 in the evening |
| `last monday` | Next Monday | Last Monday |
| `kal paanch baje`, `kal dhai baje` | Not understood | 5:00 pm, 2:30 pm |
| `agle mahine ki 5 ko` | Not understood | The 5th of next month |
| `petrol dhai hazar` | Not understood | Rs 2,500 |

---

## What changed in version 2.1

**New look on every screen:** plain groups on a quiet page, one set of colours for light and dark, and the main button in reach of the thumb. Text stays readable at 200% size and on small phones.

**Fixed:**

| Problem in version 2.0 | Now |
|---|---|
| Ticking a later day of a repeating reminder also ticked today's | Later days of repeating reminders can't be ticked |
| A daily reminder filled the whole *Next days* list | Each reminder is listed once |
| A deleted or finished reminder was gone at once | **Undo** for a few seconds |
| New installs showed prices in ₹ | They start with Rs. You can still choose another symbol |
| At 200% text size, the calendar showed only the first digit of the day | The whole number fits |
| The window for the first milk day pushed its buttons off the screen | They are always visible |

---

## What changed in version 2.0

**New:** assistant, calendar, reminders, expenses, budget, optional online AI.

**Fixed:**

| Problem in version 1.1 | Now |
|---|---|
| A new milk price also changed the cost of milk you had already taken | The new price counts from today. You can choose to include unpaid milk |
| A new start day for the milk schedule made the earlier unpaid bill disappear | The app asks whether to keep it on the bill |
| A double tap on *Paid* could record a payment twice | Only one payment is recorded |
| Answering yesterday's milk notification changed today | The answer counts for the day of the notification |
| A damaged backup file could leave the app crashing at every start | The whole file is checked before any data is replaced |
| The text said that data stays on the phone, but Android's cloud backup was on | The cloud backup is off. Use *Export backup* |

Updating from version 1.1 keeps all your data. An automatic test installs 1.1, adds data, updates to 2.0 and checks that everything is still there.

---

## System architecture

```mermaid
flowchart TB
    subgraph UI["Screens: Jetpack Compose"]
        TODAY["Today"]
        CAL["Calendar"]
        ASK["Assistant"]
        MONEY["Money"]
        MORE["Milk, rentees,<br/>garage, settings"]
    end

    UI --> REPO["TrackerRepository<br/>one change at a time"]
    ASK --> PARSER["Sentence parser<br/>offline"]
    ASK -. "only if switched on" .-> AI["Online AI<br/>your own key"]

    REPO --> ROOM[("Room database")]
    REPO --> STORE[("DataStore settings")]
    REPO --> LOGIC["Pure logic<br/>dates, money, milk, rent"]

    REPO --> ALARM["ReminderAlarms<br/>AlarmManager"]
    ALARM --> NOTE["Notification<br/>Done / In 10 minutes"]
    NOTE --> REPO
```

All calculations are plain Kotlin without Android, so they can be tested in milliseconds.

---

## How a sentence becomes a reminder

```mermaid
flowchart TD
    A(["Sentence, typed or spoken"]) --> B{"Question, expense<br/>or reminder?"}
    B -- "Question" --> C["Answer from the<br/>data on the phone"]
    B -- "Expense" --> D["Amount, category,<br/>day in the past"]
    B -- "Reminder" --> E["Date, time, length,<br/>repeat, title"]
    B -- "Not understood" --> F{"Online AI on?"}
    F -- "No" --> G["Say so and<br/>show examples"]
    F -- "Yes" --> H["Ask the AI model,<br/>check its answer"]
    D --> I["Card with Save,<br/>Change and Cancel"]
    E --> I
    H --> I
    I -- "Save" --> J(["Stored"])
```

Neither the parser nor the AI model can save, change or delete anything by itself. Proposals from the AI model with an impossible date or amount are thrown away.

---

## Privacy

| | |
|---|---|
| **Accounts, ads, analytics** | None |
| **Where the data is** | On your phone, and in the backup files you export yourself |
| **Internet** | Only used if you switch on *Online AI* |
| **What Online AI sends** | Your sentence, your plans for the next 14 days, this month's spending by category, your budget and the milk bill. Never the names of rentees or single expenses |
| **Your API key** | Stored encrypted with the Android Keystore, sent only over HTTPS, not part of backups |

With a free Google Gemini key, Google may use what is sent to improve its products. Voice input is done by the phone's speech app, which may use the internet. The backup file is not encrypted, so keep it safe.

---

## Tech stack

| Layer | Tools |
|---|---|
| Interface | Kotlin, Jetpack Compose, Material 3, [Inter](https://rsms.me/inter/) (SIL Open Font License) |
| Storage | Room, DataStore, Android Keystore |
| Reminders | AlarmManager, notifications |
| Online AI | Any service with the OpenAI chat format, without an extra library |
| Testing | JUnit, Robolectric, Android lint, GitHub Actions |

---

## Project structure

```text
app/src/main/java/com/tracker/app/
├── MainActivity.kt       bottom bar and navigation
├── assistant/            sentence parser, answers, online AI
├── data/                 database, settings, backup and all calculations
├── notification/         milk reminder, own reminders, restart of the phone
└── ui/                   one folder per screen, shared components, theme
app/src/test/             96 tests
.github/workflows/        tests, code check and APK on every push to main
```

---

## Install

### Download a built APK

1. Open the **Actions** tab and choose the latest green **Build APK** run.
2. Under **Artifacts**, download **Tracker-release-apk** and unzip it. You need to be signed in to GitHub.
3. Copy the `.apk` to your phone, open it and allow the installation.

> **Read this before you update.** Without your own signing key, every build on GitHub is signed with a different test key. Android then refuses to install a new build over the old one. Set up [your own key](#signing-with-your-own-key) once. To change from a test build to your own key: **Settings → Export backup**, uninstall, install, then **Restore**.

### Build it yourself

You need Android Studio, or JDK 17 with Android SDK 34.

```bash
git clone https://github.com/mustafa007-1/tracker-app.git
cd tracker-app
./gradlew assembleRelease        # app/build/outputs/apk/release/
```

### Reliable notifications

Some phones (Xiaomi, Oppo, Vivo, Huawei, some Samsung models) stop background alarms. Allow notifications, set **Settings → Open app settings → Battery** to **Unrestricted**, and turn on **Autostart** on MIUI and ColorOS.

---

## Signing with your own key

1. Create a key once. Keep the file and its passwords safe: you need the same key for every update.

   ```bash
   keytool -genkeypair -v -keystore tracker-release-key.jks -alias tracker -keyalg RSA -keysize 2048 -validity 9125
   base64 -w 0 tracker-release-key.jks   # copy the output
   ```

2. In the GitHub repository, open **Settings → Secrets and variables → Actions** and add:

   | Secret | Value |
   |---|---|
   | `TRACKER_KEYSTORE_BASE64` | the text from step 1 |
   | `TRACKER_STORE_PASSWORD` | password of the key file |
   | `TRACKER_KEY_ALIAS` | `tracker` |
   | `TRACKER_KEY_PASSWORD` | password of the key |

3. Run the **Build APK** workflow again.

To sign on your own computer, put `tracker-release-key.jks` in the project folder and set the last three names as environment variables. Key files are ignored by Git.

---

## How the numbers are calculated

| | Rule |
|---|---|
| Milk day | The start day, then every 2nd day |
| Milk bill | Every milk day since the last payment that was not skipped, at the price and liters of that day |
| Spent this month | Your expenses plus milk and garage payments. Received rent is not counted |
| Forecast | Spent so far ÷ days so far × days in the month, from the 8th on |
| New month | Unpaid rent moves to *pending previous*, also for months in which the app was not opened |

---

## Testing

```bash
./gradlew testDebugUnitTest lintDebug
./gradlew connectedDebugAndroidTest   # the assistant's tests on a connected phone or emulator
```

| Area | What is checked | Tests |
|---|---|---|
| Assistant | Dates and times in two languages, expenses, questions, 10,000 random sentences | 35 |
| Online AI | Reading answers, refusing nonsense, error messages, what is sent | 7 |
| Money and milk | Prices, schedule changes, rent carry-over, forecast | 26 |
| Database | Payments, double taps, backup and restore, updates from versions 1 and 2 | 15 |
| Reminders | Ringing once, missed, done and snoozed | 4 |
| Today screen | Done, undo, the menu, milk, empty days, what "Next days" shows | 9 |
| **Total** | | **96** |

The assistant's 42 tests also run on Android 8 and Android 14 emulators on GitHub, because Android reads some text patterns differently from Java. That test exists for a reason: it found a crash that the 84 tests of that time had missed.

Version 2.1 was also used on an Android 14 emulator by a script that types and taps through every screen: adding, changing, deleting and undoing, payments, dark mode, 200% text size and a small phone. It also waited for a real notification. It was not tried on a physical phone.

---

## Limitations and next steps

- **The offline assistant knows patterns, not language.** Long or unusual sentences can be misread. That is why nothing is saved without your tap.
- **Online AI was tested with simulated answers**, not with a real key.
- **Deleting and moving** works in the calendar, not through the assistant.
- **The forecast is simple.** One large bill early in the month makes it too high.
- **Next:** a home screen widget, receipts by photo, and an Urdu interface.

---

## Author

**Mustafa Waheed** · [@mustafa007-1](https://github.com/mustafa007-1) · BS Artificial Intelligence, Bahria University

---

## Copyright

Copyright © 2026 **Mustafa** ([@mustafa007-1](https://github.com/mustafa007-1)). All rights reserved. You may not copy, change, distribute or sell the source code or the app without written permission. See [LICENSE](LICENSE).
