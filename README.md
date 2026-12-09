# APEX RIDE

> Premium, minimal motorcycle ride recorder and telemetry dashboard for Android.

![Platform](https://img.shields.io/badge/Platform-Android-green.svg)
![Language](https://img.shields.io/badge/Language-Kotlin-blue.svg)
![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-purple.svg)
![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Clean-orange.svg)

---

## 🏍️ Product Overview

APEX RIDE is built for motorcyclists who want glanceable, honest ride telemetry and dependable local recording without clutter, accounts, or cloud dependencies.

### Core Features
- **Always-On Live Lean Angle:** Gimbal-lock-free 3D lean measurement (`TYPE_GAME_ROTATION_VECTOR` / complementary accel+gyro fusion) operating continuously before, during, and after rides, plus optional **ESP32 + MPU6050 Bluetooth SPP** streaming.
- **Parked Calibration & Mount Adaptation:** Captures a 3D upright reference basis `(refUp, refRight)` while stationary and adapts across Portrait, Landscape Left, Landscape Right, or Auto-Detect mounting orientations.
- **Live Ride Telemetry:** High-contrast GPS speed, active duration, trip distance (with stationary drift rejection), and top speed.
- **Ride State Machine:** Start, Pause, Resume, and Stop recording with timestamp-based duration and confirmation dialogs.
- **Local Persistence & Privacy:** Offline-first Room SQLite database (`Ride` and `RideSample` entities) with cascade deletion.
- **Shareable Ride Summary:** Clean summary card excluding precise GPS route coordinates by default.
- **Foreground Service:** Android 14+ compliant location foreground service with persistent live notification.

---

## 🛠️ Technology Stack

- **OS / Target SDK:** Android 14 (API 34), Min SDK: 26 (Android 8.0)
- **Language:** Kotlin 1.9.22
- **UI Framework:** Jetpack Compose + Material 3 (Dark Theme)
- **Architecture:** MVVM + Shared Lifecycle-Aware Telemetry Repositories
- **Local Database:** Room 2.6.1 (SQLite)
- **Preferences:** Jetpack DataStore Preferences
- **Sensors:** Android `SensorManager` (`TYPE_GAME_ROTATION_VECTOR`, `TYPE_ROTATION_VECTOR`, `TYPE_ACCELEROMETER`, `TYPE_GYROSCOPE`) + ESP32 Bluetooth SPP
- **Location:** Fused Location Provider + Native `LocationManager`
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
│   │   │   │   │   ├── bluetooth/    # ESP32 SPP manager & MPU6050 parser
│   │   │   │   │   ├── database/     # Room DB, Entities, DAOs, Repository
│   │   │   │   │   ├── location/     # Location tracker & GPS filters
│   │   │   │   │   ├── preferences/  # DataStore settings & 3D calibration
│   │   │   │   │   └── sensors/      # SensorManager adapters (ImuDataSource)
│   │   │   │   ├── domain/
│   │   │   │   │   ├── models/       # Ride, RideSample, Telemetry & Calibration models
│   │   │   │   │   ├── ride/         # RideStateMachine
│   │   │   │   │   └── telemetry/    # LeanAngleCalculator, LiveLeanRepository, Estimators
│   │   │   │   ├── service/
│   │   │   │   │   └── recording/    # Foreground recording service
│   │   │   │   ├── share/            # Privacy-safe share sheet helper
│   │   │   │   ├── ui/
│   │   │   │   │   ├── calibration/  # Parked 3D mount calibration screen
│   │   │   │   │   ├── components/   # LeanGauge, SpeedDisplay, MetricCard, Charts
│   │   │   │   │   ├── dashboard/    # Live & recording dashboard
│   │   │   │   │   ├── history/      # Saved ride list
│   │   │   │   │   ├── navigation/   # Bottom nav & destinations
│   │   │   │   │   ├── ride_detail/  # Metrics, graphs, rename, delete
│   │   │   │   │   ├── settings/     # Units, ESP32, permissions, privacy
│   │   │   │   │   └── theme/        # Colors, typography, shapes
│   │   │   │   └── util/             # Formatters, GeoUtils, Units
│   │   │   └── res/
│   │   └── test/                     # JUnit unit tests
│   └── build.gradle.kts
├── docs/                             # Architecture, Privacy, Sensor Notes, Test Plan
├── .gitignore
├── build.gradle.kts
├── settings.gradle.kts
├── PROJECT_STATUS.md
└── README.md
```

---

## 🚦 Safety & Disclaimer

> [!WARNING]
> **APEX RIDE is a ride-recording companion, not a safety device or navigation system.**
> GPS and sensor measurements may be inaccurate or unavailable. Lean-angle values are experimental estimates and have not been physically validated with reference instrumentation on a track. Set up and calibrate the phone while parked, mount it securely, and **never look at or interact with your phone while riding**.

---

## 🚀 Building & Running

### Prerequisites
1. JDK 17 (`JAVA_HOME` configured).
2. Android SDK Platform 34 & Build Tools 34.0.0 (`local.properties` with `sdk.dir=...` or `ANDROID_HOME` set).

### Gradle Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease
```

### Pushing to GitHub
A standard Android `.gitignore` is included to exclude `build/`, `.gradle/`, `local.properties`, `.idea/`, and binary `*.apk` files from Git history. Upload generated APKs via **GitHub Releases**.
