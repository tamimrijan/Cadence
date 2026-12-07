# Changelog

## 1.3.2 (2026-12-07)
- Added distinct, theme-aware event category colors across Calendar date dots, legend, class rows, task cards, and detail pills: soft coral-red for Exams and Quizzes, professional blue for Assignments, and fresh emerald-teal for Classes.
- Fixed dark mode contrast bugs where selected calendar date indicators were invisible (white dots on light ivory selected tile) and status pills in Task Detail and Next Up used white text on light dark-mode surfaces.

## 1.3.1 (2026-12-07)
- Updated the Cadence app icon, About screen logo, and GitHub README logo to the minimalist Ivory Reader design (obsidian student silhouette with tilted book/tablet and emerald accent dot on warm white).

## 1.3.0 (2026-12-07)
- Fixed edge-to-edge Android keyboard (IME) handling on all editors (`CourseEditorOverlay`, `TaskEditorOverlay`, `ClassSessionEditorOverlay`, `GlobalSearchOverlay`) using `navigationBarsPadding()`, `imePadding()`, `verticalScroll`, and `BringIntoViewRequester` so focused fields and save buttons stay visible and scrollable above the keyboard.
- Added Material 3 Expressive spring motion across overlay open/close transitions, directional bottom navigation tab transitions, `FloatingNav` label/icon animations, animated color swatches, animated class session add/remove, interactive pill press/selection springs, and `animateItem` list transitions.
- Added automated Compose UI test (`CourseEditorFlowTest`) covering the complete Add Course form, scrolling, session add/remove, and persistence.

## 1.2.4 (2026-12-07)
- Simplified the Home header to clean "Cadence" text above the greeting and date (logo remains on the launcher icon and About screen).

## 1.2.3 (2026-12-07)
- Refined the Inter typography scale and font weights (Medium for section headings, card titles, and labels; Regular for body and metadata; Semibold reserved for main screen titles and key metrics) while keeping spacious layouts and touch targets.

## 1.2.2 (2026-12-07)
- Redesigned the Tasks screen with a single clean filter bar, a dedicated Course and Activity Type filter sheet, and full-width 2-row task cards that never squeeze or break titles.

## 1.2.1 (2026-12-07)
- Applied Logo Concept #2 (Layered Calendar) as the Cadence adaptive launcher icon and in-app brand mark.
- Added the Cadence logo and brand title to the top of the Home screen above the personalized greeting and date.

## 1.2.0 (2026-12-07)
- Replaced the color system with a clean monochrome Obsidian Ink on Warm Paper light theme and Crisp Ivory on Matte Charcoal dark theme across the app and all three home screen widgets.

## 1.1.1 (2026-12-07)
- Removed "Load sample" from the Home screen empty state and replaced it with a direct "Add course" action.
- Made GitHub (`@tamimrijan`) and Instagram (`@tamim_ahmed_rijan`) links in Settings -> About clickable buttons that open in the browser or app.

## 1.1.0 (2026-12-07)
- Lifecycle-aware notification permission detection (`onResume` and `NotificationManagerCompat.areNotificationsEnabled()`) with first-launch request and direct Android Settings fallback.
- Upgraded visual design to Deep Academic Indigo and Neutral Obsidian Slate palette across the app and all three home screen widgets.
- Bundled static Inter typography with upscaled, spacious NETLOCK/Otter sizing across headings, cards, list rows, buttons, and floating navigation.
- Redesigned Task, Course, and Class Session creation screens into structured form cards with 2x2 Priority and Reminder grids and zero text wrapping.
- Removed em dashes and unnecessary hyphens across all user-facing text.

## 1.0.0 (2026-12-07)
- Initial production release of Cadence — Class & Exam Tracker.
- Material 3 Expressive UI with light, dark, and Android 12+ dynamic wallpaper color support.
- Home Dashboard with Next Up countdown hero, today's classes, weekly wavy progress bar, overdue highlights, and quick-add FAB.
- Course Management with color coding, instructors, credit hours, notes, archiving, inline weekly schedules, and course detail screens.
- Assignment, Quiz, and Exam Tracker with 9 activity types, 4 priority levels, multi-reminder support, quick date presets, duplication, and intelligent date bucketing.
- 3 native Android Home Screen Widgets (Small 2x2, Medium 4x2, Large 4x4) with dark/light themes, overdue badges, tap-to-complete checkboxes, deep links, and midnight auto-refresh.
- Monthly Calendar + Weekly Timetable with automatic class overlap conflict detection.
- Local notifications with inline "Mark complete" action and honest Android 12+/13+ permission handling.
- Versioned JSON local backup & restore via Android Storage Access Framework with duplicate protection.
