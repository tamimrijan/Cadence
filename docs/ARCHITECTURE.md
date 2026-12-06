# Architecture & Technical Design

Cadence is built with a lean, local-first Android architecture designed for fast startup, small R8 APK size, and reliable background widgets and reminders.

## Layer Overview

```mermaid
flowchart TD
    UI[Jetpack Compose UI\nMaterial 3 Expressive] --> VM[CadenceViewModel\nStateFlow + Ticker]
    VM --> REPO[AcademicRepository\nWrite-through SQLite]
    VM --> SETTINGS[SettingsRepository\nSharedPreferences]
    VM --> ENGINE[ScheduleEngine\nPure Kotlin Domain]
    REPO --> DB[(CadenceDatabase\nSQLite WAL + FKs)]
    REPO --> HOOKS[syncBackgroundHooks]
    SETTINGS --> HOOKS
    HOOKS --> WIDGETS[WidgetUpdater\nSmall / Medium / Large]
    HOOKS --> ALARMS[ReminderScheduler\nAlarmManager]
    BOOT[WidgetActionReceiver\nBoot / Midnight / Timezone] --> REPO
    BOOT --> WIDGETS
    BOOT --> ALARMS
```

## Database Schema (`CadenceDatabase`)
- Engine: Hand-written Android `SQLiteOpenHelper` with `enableWriteAheadLogging()` and `setForeignKeyConstraintsEnabled(true)`.
- Tables:
  - `courses`: course metadata, color ARGB, credits, notes, archive state.
  - `class_sessions`: recurring weekday slots (`1=Mon..7=Sun`, `start_minute`, `end_minute`, room), cascading delete on course removal.
  - `academic_tasks`: assignments, quizzes, midterms, finals, presentations, projects, class tests, readings, and custom tasks, with nullable FK to `courses` (`ON DELETE SET NULL`).
  - `task_reminders`: multiple reminders per task (`offset_minutes`, optional `custom_trigger_millis`, `is_fired`), cascading delete on task removal.
- Indexes on `class_sessions(course_id, day_of_week)`, `academic_tasks(due_epoch_millis, course_id, is_completed)`, and `task_reminders(task_id)`.

## Home Screen Widget Architecture
Cadence ships three native `AppWidgetProvider` widgets built with `RemoteViews` and dark/light resource qualifiers (`values/` and `values-night/`):
1. **Small (`NextDeadlineWidgetProvider`, 2×2)**: Nearest upcoming or overdue incomplete task, live countdown pill, course color dot, due time, and quick-add `+` button.
2. **Medium (`UpcomingTasksWidgetProvider`, 4×2)**: Next 3 deadlines with course color dots, overdue highlights, and interactive **tap-to-complete** checkboxes that update SQLite directly via `WidgetActionReceiver` without opening the app.
3. **Large (`AcademicOverviewWidgetProvider`, 4×4)**: Current date, Next Up countdown banner, today's recurring classes (with times and rooms), upcoming tasks & exams with tap-to-complete checkboxes, and a Quick Add button.

### Refresh Strategy (Battery-Friendly)
- Immediate refresh (`WidgetUpdater.refreshAll`) on every write to courses, classes, tasks, or widget settings.
- Single non-waking `AlarmManager.RTC` midnight alarm (`ACTION_MIDNIGHT_REFRESH`) to roll over dates and today's class list cleanly.
- `WidgetActionReceiver` listens for `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `DATE_CHANGED`, and `MY_PACKAGE_REPLACED` to restore widget state and re-register pending alarms after device restarts.

## Notification & Reminder Behavior
- Channels: `cadence_deadlines` (Assignments & Tasks) and `cadence_exams` (Quizzes & Exams).
- `ReminderScheduler.rescheduleAll` cancels previously registered alarm request codes before scheduling current unfired reminders, preventing duplicate notifications when tasks are edited, completed, or deleted.
- Android 12+ (`API 31+`): Checks `AlarmManager.canScheduleExactAlarms()`. Uses `setExactAndAllowWhileIdle` only when permitted; otherwise falls back to `setAndAllowWhileIdle` and explains the limitation honestly in Settings.
- Android 13+ (`API 33+`): Requests `POST_NOTIFICATIONS` on demand and surfaces clear status in Settings.
- Notifications include an inline **"Mark complete"** action that completes the task in SQLite, cancels remaining alarms, dismisses the notification, and refreshes all home screen widgets.
