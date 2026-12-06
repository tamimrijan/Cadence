<p align="center">
  <img src="docs/logo.svg" alt="Cadence logo" width="88" height="88" />
</p>

<h1 align="center">Cadence</h1>

<p align="center">
  An offline Android class schedule, assignment, and exam tracker with native home screen widgets.
</p>

<p align="center">
  <a href="https://github.com/tamimrijan/Cadence/releases/latest">
    <img src="https://img.shields.io/badge/Download_APK-v1.3.0-18181B?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
  </a>
  &nbsp;
  <a href="https://github.com/tamimrijan/Cadence/releases">
    <img src="https://img.shields.io/badge/Releases-GitHub-ECECE8?style=for-the-badge&logo=github&logoColor=18181B" alt="All Releases" />
  </a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-27272A?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack_Compose-27272A?style=flat-square" alt="Kotlin Jetpack Compose" />
  <img src="https://img.shields.io/badge/Offline-Zero_Trackers-15803D?style=flat-square" alt="100% Offline" />
  <img src="https://img.shields.io/badge/License-MIT-27272A?style=flat-square" alt="MIT License" />
</p>

<p align="center">
  <a href="#key-features">Features</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#setup-and-installation">Build</a> ·
  <a href="docs/ARCHITECTURE.md">Architecture</a> ·
  <a href="PRIVACY.md">Privacy</a>
</p>

## Overview

Cadence is built for university students who want a fast, private planner that works completely offline. Instead of burying deadlines inside menus or requiring an account, the app opens straight to what is due next, today's classes, and how much time is left before each deadline.

All courses, weekly timetables, assignments, quizzes, exams, notes, and reminders stay on the device in a local SQLite database. The app does not request internet permission and includes no ads, trackers, or analytics.

## Key Features

- **Home Dashboard:** Greeting and date, prominent Next Up countdown card, today's class schedule, weekly progress bar, overdue highlights, upcoming deadlines, and quick add button.
- **Native Home Screen Widgets (3 Sizes):**
  - **Small (2x2):** Nearest upcoming or overdue task, live countdown, course badge, and quick add button.
  - **Medium (4x2):** Next 3 deadlines with due times, course color dots, and tap-to-complete checkboxes directly on the home screen.
  - **Large (4x4):** Current date, Next Up banner, today's classes with times and rooms, upcoming tasks and exams with quick completion, and a Quick Add button.
  - Refreshes automatically on data changes, midnight date rollovers, device restarts, and timezone changes, with light and dark theme support.
- **Course Management:** Create, edit, archive, and delete courses with color coding, course codes, instructors, credit hours, notes, inline weekly class schedules, and dedicated course detail views.
- **Task, Quiz, and Exam Tracker:** Supports 9 activity types (Assignment, Quiz, Midterm Exam, Final Exam, Presentation, Project, Class Test, Reading, Other), 4 priority levels, multiple reminders per task, quick date presets, task duplication, and date grouping (Overdue, Today, Tomorrow, This Week, Next Week, Later).
- **Calendar and Weekly Timetable:** Monthly calendar with color-coded event dots, daily agenda, 7-day recurring class timetable, next/ongoing class indicator, and automatic schedule overlap warnings.
- **Local Notifications:** Scheduled via `AlarmManager` with an inline "Mark complete" action and lifecycle-aware permission detection on Android 12+ and 13+.
- **Progress and Search:** Weekly completion ratio, pending/overdue/completed counters, tasks by course, and global search across courses, tasks, and notes.
- **Local Backup and Restore:** Versioned JSON export and import via Android's Storage Access Framework with duplicate-free merge or full replace modes.

## Screenshots

### App Screens

| Home (Light) | Home (Dark) | Tasks (Light) | Tasks (Dark) |
| :---: | :---: | :---: | :---: |
| ![Home Light](docs/screenshots/home_light.png) | ![Home Dark](docs/screenshots/home_dark.png) | ![Tasks Light](docs/screenshots/tasks_light.png) | ![Tasks Dark](docs/screenshots/tasks_dark.png) |

| New Task (Light) | Courses (Light) | Calendar (Dark) | Settings (Dark) |
| :---: | :---: | :---: | :---: |
| ![New Task Light](docs/screenshots/task_editor_light.png) | ![Courses Light](docs/screenshots/courses_light.png) | ![Calendar Dark](docs/screenshots/calendar_dark.png) | ![Settings Dark](docs/screenshots/settings_dark.png) |

### Home Screen Widgets

| Small (Light) | Small (Dark) | Medium (Light) | Medium (Dark) |
| :---: | :---: | :---: | :---: |
| ![Small Widget Light](docs/screenshots/widget_small_light.png) | ![Small Widget Dark](docs/screenshots/widget_small_dark.png) | ![Medium Widget Light](docs/screenshots/widget_medium_light.png) | ![Medium Widget Dark](docs/screenshots/widget_medium_dark.png) |

| Large Widget (Light) | Large Widget (Dark) |
| :---: | :---: |
| ![Large Widget Light](docs/screenshots/widget_large_light.png) | ![Large Widget Dark](docs/screenshots/widget_large_dark.png) |

## Tech Stack

- **Language:** Kotlin 2.4
- **UI:** Jetpack Compose, Material 3 Expressive, bundled Inter font family
- **Storage:** Hand-written Android `SQLiteOpenHelper` (WAL mode, foreign keys, indexed tables) and `SharedPreferences`
- **Concurrency:** Kotlin Coroutines and `StateFlow`
- **Widgets:** Native Android `AppWidgetProvider` and `RemoteViews` (Small, Medium, Large)
- **Reminders:** `AlarmManager`, `NotificationCompat`, and `BroadcastReceiver`
- **Testing:** JUnit 4, Robolectric, and Roborazzi headless screenshot tests
- **Build:** Gradle 9.9, Android Gradle Plugin 9.5, R8 minification and resource shrinking (~1.9 MB signed release APK)

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/cadence/planner/
│       │   │   ├── data/            # SQLite database, repositories, settings
│       │   │   ├── domain/          # Pure Kotlin models, ScheduleEngine, BackupCodec
│       │   │   ├── notifications/   # Notification channels, ReminderScheduler, receiver
│       │   │   ├── ui/              # ViewModel, navigation, theme, components, screens
│       │   │   └── widget/          # 3 AppWidgetProviders, WidgetUpdater, boot/action receiver
│       │   └── res/                 # Inter fonts, widget layouts, colors, vector icons
│       └── test/                    # Unit tests, SQLite/widget tests, Roborazzi screenshots
├── docs/                            # Architecture, testing, signing, release guides, screenshots
├── gradle/                          # Version catalog and Gradle wrapper
├── scripts/                         # PowerShell keystore creation and release build scripts
├── CHANGELOG.md
├── LICENSE
└── PRIVACY.md
```

## Setup and Installation

### Requirements

- JDK 17
- Android SDK (compileSdk 37.2, minSdk 26, targetSdk 36)
- Android Studio or command-line Android SDK tools

### Build and Run Locally

1. Clone or download this repository.
2. Open the project in Android Studio (which automatically generates `local.properties` pointing to your Android SDK), or create `local.properties` manually:

```properties
sdk.dir=C\:\\Users\\<YourUser>\\AppData\\Local\\Android\\Sdk
```

3. Run unit tests:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

4. Install a debug build on a connected device or emulator:

```powershell
.\gradlew.bat :app:installDebug
```

On macOS or Linux, use `./gradlew` instead of `.\gradlew.bat`.

## Release Signing and Configuration

Release signing credentials are never committed to Git. You can configure signing in either of two ways:

1. **Local properties file:** Copy `keystore.properties.example` to `keystore.properties` (git-ignored) and fill in your keystore path, alias, and passwords, or generate a new 4096-bit RSA keystore outside the repository:

```powershell
.\scripts\create-release-keystore.ps1
```

2. **Environment variables (recommended for CI):**

```text
CADENCE_KEYSTORE
CADENCE_KEYSTORE_PASSWORD
CADENCE_KEY_ALIAS
CADENCE_KEY_PASSWORD
```

### Build a Signed Release APK

```powershell
.\scripts\build-release.ps1
```

This runs a clean build, unit tests, `:app:lintRelease`, R8-minified `:app:assembleRelease`, verifies v2/v3 APK signatures with `apksigner`, and writes the signed APK and its `.sha256` checksum to `dist/` (git-ignored).

### Capture Light and Dark Screenshots

```powershell
.\gradlew.bat :app:testDebugUnitTest -Pscreenshots
```

## Notes and Limitations

- **Exact alarm timing on Android 12+:** Android restricts exact alarms by default. If exact alarms are not granted in system settings, Cadence falls back to battery-friendly `setAndAllowWhileIdle` alarms and surfaces the current status in Settings.
- **Offline only:** There is no cloud sync or web dashboard. Use Settings -> Backup to export a versioned JSON backup before switching devices or reinstalling.

## Documentation

- [Architecture and Widget Design](docs/ARCHITECTURE.md)
- [Testing and Screenshot Capture](docs/TESTING.md)
- [Release Signing](docs/SIGNING.md)
- [Release Build Guide](docs/RELEASE.md)
- [Privacy Policy](PRIVACY.md)
- [Changelog](CHANGELOG.md)

## License

MIT License. Copyright (c) 2026 Tamim Ahmed Rijan. See [LICENSE](LICENSE) for details.
