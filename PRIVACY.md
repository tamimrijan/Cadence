# Privacy Policy

Cadence is an offline-first academic planner built for students.

## Data Storage
- All courses, class timetables, assignments, quizzes, exams, notes, reminders, and settings are stored strictly on your device in a local SQLite database and Android SharedPreferences.
- Cadence does not require an account, login, or cloud sync.

## Network & Permissions
- Cadence does **not** request `android.permission.INTERNET`. Your academic data never leaves your device unless you explicitly export a backup file.
- `POST_NOTIFICATIONS` (Android 13+): Used only to show local reminders you configure for your assignments, quizzes, and exams.
- `SCHEDULE_EXACT_ALARM` (Android 12+, optional): Used when permitted by the user to fire exam and deadline reminders at the exact minute configured. If not granted, Android delivers reminders using battery-friendly inexact alarms.
- `RECEIVE_BOOT_COMPLETED`: Used to re-register your pending local reminders and refresh your home screen widgets after a device restart.

## Analytics & Third-Party SDKs
- Cadence contains zero ads, zero analytics SDKs, and zero third-party tracking libraries.

## Backups
- When you export a backup using Android's Storage Access Framework, you choose where the JSON file is saved. Deleting the app removes local database files on the device.

## Contact
Developer: Tamim Ahmed Rijan (`@tamimrijan`)
