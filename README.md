
# APEX RIDE

> Premium, minimal motorcycle ride recorder and telemetry dashboard for Android.

![Platform](https://img.shields.io/badge/Platform-Android-green.svg)
![Language](https://img.shields.io/badge/Language-Kotlin-blue.svg)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-purple.svg)
![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Clean-orange.svg)

---

## 🏍️ Product Overview

APEX RIDE is built specifically for motorcyclists who want glanceable, honest ride telemetry and dependable local recording without clutter, accounts, or cloud dependencies. 

### Core Features
- **Live Ride Telemetry:** Large, high-contrast GPS speed, active duration, trip distance, and top speed.
- **Ride State Machine:** Robust Start, Pause, Resume, and Stop recording with double-tap protection and confirmation dialogs.
- **Honest Telemetry:** If GPS or sensors are degraded, stale, or unavailable, the dashboard displays clear `--` indicators rather than fake or frozen values.
- **Experimental Lean Angle Estimation:** Device-orientation diagnostic and replaceable lean estimator clearly marked as experimental with quality gating (`Unavailable`, `Calibrating`, `LowConfidence`, `Valid`).
- **Parked-Only Calibration:** Step-by-step phone mounting orientation guide and stationary sensor alignment. Never encourages interaction in motion.
- **Local Persistence & Privacy:** Offline-first architecture using Room database (`Ride` and `RideSample` entities) with automatic cascade deletion. Export summaries and delete all records locally.
- **Shareable Ride Summary:** Clean motorsport-inspired summary card excluding precise routes or coordinates by default.
- **Background Foreground Service:** Android 14+ compliant foreground service with persistent status notification for uninterrupted tracking.

---

## 🛠️ Technology Stack

- **OS / Target SDK:** Android 14 (API 34), Min SDK: 26 (Android 8.0)
- **Language:** Kotlin 1.9.22
- **UI Framework:** Jetpack Compose + Material 3 (Dark Theme default)
- **Architecture:** MVVM (ViewModel + StateFlow + UI State)
- **Local Database:** Room 2.6.1 (SQLite)
- **Preferences:** Jetpack DataStore Preferences
- **Sensors:** Android `SensorManager` (Accelerometer, Gyroscope, Rotation Vector)
- **Location:** Android Location Services / Fused Location Provider
- **Graphics & Gauges:** Custom Jetpack Compose Canvas rendering
- **Build System:** Gradle 8.7 with Android Gradle Plugin 8.3.2

---

## 📂 Project Structure

```
PROJECT/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   ├── java/com/apexride/app/
│   │   │   │   ├── ApexRideApp.kt
│   │   │   │   ├── MainActivity.kt
│   │   │   │   ├── data/
│   │   │   │   │   ├── database/     # Room DB, Entities, DAOs
│   │   │   │   │   ├── location/     # Location tracker & GPS filters
│   │   │   │   │   ├── preferences/  # DataStore settings & calibration
│   │   │   │   │   └── sensors/      # SensorManager adapters
│   │   │   │   ├── domain/
│   │   │   │   │   ├── models/       # Domain ride & telemetry models
│   │   │   │   │   ├── ride/         # Ride state machine & use cases
│   │   │   │   │   └── telemetry/    # LeanEstimator interface & algorithms
│   │   │   │   ├── service/
│   │   │   │   │   └── recording/    # Foreground recording service
│   │   │   │   ├── share/            # Summary card & share sheet helpers
│   │   │   │   ├── ui/
│   │   │   │   │   ├── calibration/  # Mount calibration screen
│   │   │   │   │   ├── components/   # Reusable gauges, cards, dialogs
│   │   │   │   │   ├── dashboard/    # Live & recording dashboard
│   │   │   │   │   ├── history/      # Saved ride list
│   │   │   │   │   ├── navigation/   # Bottom nav & destinations
│   │   │   │   │   ├── ride_detail/  # Metrics, graphs, rename, delete
│   │   │   │   │   ├── settings/     # Units, permissions, privacy
│   │   │   │   │   └── theme/        # Colors, typography, shapes
│   │   │   │   └── util/             # Formatters, converters, SI units
│   │   │   └── res/
│   │   └── test/                     # Unit tests (calculations, state machine, DB)
│   └── build.gradle.kts
├── docs/                             # Architecture, Privacy, Specs
├── build.gradle.kts
├── settings.gradle.kts
└── PROJECT_STATUS.md
```

---

## 🚦 Safety & Disclaimer

> [!WARNING]
> **APEX RIDE is a ride-recording companion, not a safety device or navigation system.**
> GPS and sensor measurements may be inaccurate or unavailable. Lean-angle values are experimental estimates and cannot be assumed to equal motorcycle lean. Set up the phone while parked, mount it securely, and **never look at or interact with your phone while riding**. Ride within your skill, traffic, road, and weather conditions.

---

## 🚀 Building & Running

### Prerequisites
1. Microsoft OpenJDK 17 or Eclipse Temurin 17 LTS (`JAVA_HOME` set).
2. Android SDK with Platform 34 and Build Tools 34.0.0 installed (`ANDROID_HOME` set).

### Gradle Commands
```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Install to connected device/emulator
./gradlew installDebug
```
