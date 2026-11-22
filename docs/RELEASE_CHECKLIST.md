# Release Checklist - APEX RIDE MVP

## 1. Code Quality & Architecture
- [x] MVVM architecture with strict separation of UI, Domain, and Data layers.
- [x] Zero direct database, sensor, or location calls inside composables.
- [x] Unit test coverage for GPS distance, speed conversion, and state machine.
- [x] Room SQLite database with Foreign Key cascade deletion.
- [x] Proper foreground service configuration for Android 14+ (`FOREGROUND_SERVICE_LOCATION`).

## 2. UX & Visual Identity
- [x] Premium motorsport-inspired dark theme (`#0B1016` background, `#42C8F5` electric cyan accent).
- [x] High-contrast, glanceable typography with large numerals.
- [x] Idle dashboard displays honest placeholders (`--`, `00:00:00`).
- [x] Lean angle clearly labeled as "Experimental Estimate" with quality flags.
- [x] Parked-only warnings on calibration and setup screens.
- [x] Accidental ride termination prevention via confirmation dialogs.

## 3. Privacy & Safety Compliance
- [x] Offline-first: zero analytics, zero ad SDKs, zero cloud tracking.
- [x] Share sheet excludes precise route coordinates by default.
- [x] Safety disclaimer prominently displayed in Settings and About.
- [x] One-click "Delete All Ride Data" in Settings.
