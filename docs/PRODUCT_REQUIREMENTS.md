# Product Requirements Document - APEX RIDE

## 1. Vision & Goals
APEX RIDE is an Android-first motorcycle telemetry dashboard and trip recorder. It empowers riders with glanceable metrics (speed, distance, top speed, duration) and saves local ride summaries without requiring accounts, internet access, or cloud backends.

## 2. Target Persona & Use Cases
- **Persona:** Motorcyclists using a handlebar/tank phone mount seeking clean trip analytics.
- **Use Case 1:** Pre-ride check & calibration while stationary.
- **Use Case 2:** Live glanceable dashboard during the ride (high contrast, zero interaction needed).
- **Use Case 3:** Post-ride review of duration, distance, speed chart, and exportable share card.

## 3. Functional Requirements
- **FR-1 Live Dashboard:** Large speed indicator in km/h or mph; trip timer in HH:MM:SS; distance traveled; top speed.
- **FR-2 State Machine:** Idle -> Recording -> Paused -> Recording -> Completed. Pause excludes stationary time from active ride duration. Stop requires user confirmation dialog.
- **FR-3 Sensor Quality & Honest Telemetry:** GPS signal loss or stale speed (>3s old) displays `--` and status banner. Lean angle is displayed as experimental and quality-gated.
- **FR-4 Parked Calibration:** Guides rider to mount phone securely and records neutral reference matrix.
- **FR-5 Local Persistence:** Room SQLite storing `Ride` and `RideSample` entities with foreign key cascade deletion.
- **FR-6 History & Detail View:** Chronological ride list, detail metrics, interactive speed/lean charts over time, rename ride, delete ride.
- **FR-7 Privacy & Share Sheet:** Share summary card without GPS route coordinates. One-click delete all data.
- **FR-8 Foreground Service:** Compliant with Android 14 foreground service types (`FOREGROUND_SERVICE_LOCATION`) with persistent notification.

## 4. Non-Functional Requirements
- **NFR-1 Offline-First:** 100% operational without data connectivity.
- **NFR-2 Battery Efficiency:** Balanced GPS update intervals (1Hz) and IMU batching to preserve battery.
- **NFR-3 Safety:** Parked-only prompts. No gamification, high-speed challenges, or lean angle leaderboards.
