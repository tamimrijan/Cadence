# Testing & Screenshot Verification

## Unit Tests
Run all JVM and Robolectric unit tests:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Covered suites:
- `ScheduleEngineTest`: Intelligent deadline sorting (overdue -> upcoming -> completed), timezone-safe date bucketing, countdown formatting, class overlap conflict detection, ongoing/next class calculation, global search, and weekly/course-wise statistics.
- `BackupCodecTest`: Versioned JSON backup serialization, round-trip fidelity (escaped quotes, newlines, credits, reminders), and schema/corruption validation.
- `DatabaseAndWidgetTest`: Native SQLite persistence, foreign keys, task completion, duplicate-free merge restore, and RemoteViews rendering for Small, Medium, and Large widgets.

## Headless Screenshot Capture (Light & Dark)
Render real light and dark screenshots of every main screen and all three home screen widget sizes on PC using Robolectric + Roborazzi:

```powershell
.\gradlew.bat :app:testDebugUnitTest -Pscreenshots
```

Screenshots are saved to `docs/screenshots/`.

## Release Lint
```powershell
.\gradlew.bat :app:lintRelease
```
