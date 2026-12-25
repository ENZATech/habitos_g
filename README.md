# HabitOS

A calm, 100% offline, ADHD-friendly Android life planner built with Kotlin, Jetpack Compose, and Material 3.

## Core Principles
- **Fast capture:** Drop tasks into Inbox in 2 taps (typing or voice).
- **One thing at a time:** Big 3, Now/Next/Later, and a visual day timeline.
- **Zero shame:** No red overdue badges. Unfinished tasks quietly roll over to today.
- **Recovery first:** Gentle Day mode ("Rough day?"), "Keeps moving" helpers, and a 2-minute Weekly Reset.
- **Private & offline:** No `INTERNET` permission, no accounts, no analytics. Everything stays on your phone with local JSON backup/restore.

## Features
- **Inbox:** Quick capture bar with voice input, swipe right to plan for today, swipe left to delete with undo.
- **Today:** Big 3 (max 3), Now/Next/Later, visual day timeline toggle, gentle day banner, and subtle confetti on completion.
- **Plan:** Mon–Sun week strip, side-by-side overlap timeline, unscheduled row, and quick reschedule actions.
- **Focus Mode:** Clock-based countdown ring that survives rotation/process death, "+5 min", "Stuck? Make it smaller", and a 5-minute break screen.
- **Routines:** Morning/Night templates, weekday scheduling, essential flag for gentle days, and a step-by-step routine runner.
- **Reminders:** Local notifications with Start / Snooze 5m / Skip actions, boot rescheduling, and a Reliable Reminders check in Settings.
- **Rewards (Me tab):** XP & levels, kind streaks with silent freeze tokens, 7-day activity dots, and 5 achievements.
- **Settings:** System/Light/Dark theme, 6 accent presets, realistic time-buffer slider, reminder lead time, and full JSON export/import.

## Tech Stack
- Kotlin `2.2.21` + Jetpack Compose (Material 3)
- Room + KSP (`2.7.1`) for local database
- Jetpack DataStore for settings & stats
- WorkManager (`2.11.0`) for daily rollover & Sunday Weekly Reset reminders
- Kotlinx Serialization for local JSON backup/restore

## Building the APK
This repo builds automatically on every push to `main` via GitHub Actions (`.github/workflows/build-apk.yml`):
1. Open the **Actions** tab on GitHub and click the latest green **Build APK** run.
2. Download the APK artifact under **Artifacts**.
3. Transfer to your Android phone (Android 8.0+ / API 26+) and install.