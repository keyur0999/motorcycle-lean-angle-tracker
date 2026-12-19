\<div align="center">

# 🏍️ APEX RIDE

### Smart Motorcycle Telemetry & Ride Tracking System

**Your Ride. Your Data. Your Performance.**

An Android-based motorcycle telemetry application featuring real-time lean-angle monitoring, GPS ride tracking, performance analytics, and optional ESP32-based sensor integration.

\<br/>



\


[Features](#-features) •
[Architecture](#-architecture) •
[Hardware](#-hardware-integration) •
[Installation](#-installation) •
[Documentation](#-documentation)

\</div>

---

## 📖 Overview

**APEX RIDE** is a motorcycle telemetry and ride-recording application designed to help riders monitor their riding performance through real-time data.

The application transforms an Android smartphone into a motorcycle telemetry dashboard, providing information such as lean angle, GPS speed, distance traveled, ride duration, and maximum speed.

Unlike applications that depend entirely on external hardware, APEX RIDE combines Android's built-in sensors and GPS capabilities with optional ESP32-based hardware integration.

The application follows an offline-first approach, keeping ride records and telemetry data locally on the device.

### 🎯 Project Objectives

- Develop a reliable motorcycle ride-recording application.
- Implement real-time motorcycle lean-angle estimation.
- Integrate smartphone sensors and external IMU hardware.
- Record and analyze motorcycle performance data.
- Provide an intuitive motorsport-inspired dashboard.
- Maintain user privacy through local data storage.

---

## ✨ Features

### 1. Real-Time Lean Angle Monitoring

Monitor motorcycle lean-angle estimates through the application's telemetry system.

Key capabilities:

- Real-time lean-angle display.
- Left and right lean detection.
- 3D orientation processing.
- Sensor calibration.
- Multiple estimation approaches.
- Optional external ESP32 sensor input.

The application supports Android rotation-vector sensors and an external ESP32 + MPU6050 data source.

Lean-angle estimation is experimental and should not be treated as professional measurement equipment.

### 2. GPS-Based Ride Tracking

Track important ride information using smartphone GPS.

| Metric        | Description                   |
| ------------- | ----------------------------- |
| Current Speed | Real-time GPS speed           |
| Top Speed     | Maximum recorded speed        |
| Average Speed | Average speed during the ride |
| Distance      | Total distance traveled       |
| Duration      | Active ride duration          |
| GPS Status    | Connection and signal status  |

Additional functionality:

- GPS accuracy filtering.
- Impossible speed-jump rejection.
- Stationary GPS drift rejection.
- Haversine-based distance calculation.
- Metric and imperial unit support.

### 3. Ride Recording System

APEX RIDE includes a dedicated ride-recording state machine.

Supported ride states:

`IDLE → RECORDING → PAUSED → RECORDING → COMPLETED`

Features include:

- Start and stop recording.
- Pause and resume functionality.
- Accurate duration calculation.
- Automatic ride statistics.
- Individual ride history.
- Ride renaming and deletion.

### 4. Ride History & Analytics

Every completed ride can be saved locally for future reference.

Recorded information includes:

- Ride date and time.
- Total distance.
- Ride duration.
- Average speed.
- Maximum speed.
- Maximum left lean angle.
- Maximum right lean angle.
- Available telemetry samples.

Review individual rides through dedicated detail screens and telemetry graphs.

### 5. ESP32 Hardware Integration

APEX RIDE supports optional external hardware integration using:

- ESP32 development board.
- MPU6050 accelerometer and gyroscope.
- Bluetooth Classic Serial Port Profile (SPP).

The application includes Bluetooth communication and sensor-data parsing functionality.

Supported incoming data formats include:

- Lean-angle packets.
- Roll-angle packets.
- Compact left/right angle packets.
- Six-axis accelerometer and gyroscope CSV data.
- JSON-formatted sensor data.

Additional capabilities:

- Bluetooth device connection.
- Sensor calibration and zero-tare functionality.
- Axis inversion options.
- Complementary filtering for six-axis sensor data.

This integration allows an external IMU to provide orientation information independently of the smartphone's physical orientation.

### 6. Background Ride Recording

Ride recording can continue when the application is minimized or the screen is turned off.

Implemented using an Android foreground service with a persistent notification.

### 7. Offline-First & Privacy-Focused

APEX RIDE is designed around local data storage.

- No user registration.
- No login requirement.
- No cloud synchronization.
- No analytics or advertising SDKs.
- Ride information stored locally using Room and SQLite.
- Individual ride deletion.
- Complete ride-data deletion through settings.

Ride summaries also exclude precise GPS route coordinates by default.

---

## 🛠️ Technology Stack

| Category                | Technologies                                            |
| ----------------------- | ------------------------------------------------------- |
| Programming Language    | Kotlin 1.9.22                                           |
| Platform                | Android                                                 |
| UI Framework            | Jetpack Compose                                         |
| Design System           | Material 3                                              |
| Architecture            | MVVM + Repository Pattern                               |
| Local Database          | Room + SQLite                                           |
| Preferences             | Jetpack DataStore                                       |
| Location                | Google Fused Location Provider, Android LocationManager |
| Sensors                 | Android SensorManager                                   |
| External Hardware       | ESP32 + MPU6050                                         |
| Communication           | Bluetooth Classic SPP                                   |
| Asynchronous Operations | Kotlin Coroutines & Flow                                |
| Navigation              | Navigation Compose                                      |
| Build System            | Gradle 8.7                                              |
| Android Gradle Plugin   | 8.3.2                                                   |

### Minimum Requirements

| Requirement             | Version              |
| ----------------------- | -------------------- |
| Minimum Android Version | Android 8.0 (API 26) |
| Target Android SDK      | API 34               |
| Compile SDK             | API 34               |
| Java                    | JDK 17               |
| Kotlin                  | 1.9.22               |

---

## 🏗️ Architecture

APEX RIDE follows a modular Android architecture based on MVVM, repository abstractions, and Clean Architecture principles.

The application separates presentation, business logic, data management, and background services.

```text
                 APEX RIDE
                     |
        +------------+------------+
        |                         |
     UI Layer                ViewModels
        |                         |
        +------------+------------+
                     |
                Domain Layer
                     |
          +----------+----------+
          |                     |
     Ride Manager          Telemetry Engine
          |                     |
          +----------+----------+
                     |
                  Data Layer
                     |
       +-------------+-------------+
       |             |             |
     Sensors        GPS         Database
       |             |             |
    Android       Location       Room
    SensorManager Services      SQLite
       |
    ESP32 + MPU6050
       |
   Bluetooth SPP
```

### Core Components

**Presentation Layer**

- Dashboard.
- Ride History.
- Ride Details.
- Calibration.
- Settings.
- Reusable Compose components.

**Domain Layer**

- Ride state machine.
- Ride and telemetry models.
- Lean-angle estimators.
- Telemetry processing.

**Data Layer**

- Sensor data sources.
- GPS tracking.
- Bluetooth management.
- Room database.
- DataStore preferences.

**Service Layer**

- Foreground ride-recording service.
- Background telemetry collection.
- Persistent ride notification.

---

## 📂 Project Structure

```text
motorcycle-lean-angle-tracker/
│
├── APEX_RIDE_RELEASE/
│   └── APEX_RIDE_v1.0.apk
│
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/apexride/app/
│       │   │
│       │   ├── data/
│       │   │   ├── bluetooth/
│       │   │   ├── database/
│       │   │   ├── location/
│       │   │   ├── preferences/
│       │   │   └── sensors/
│       │   │
│       │   ├── domain/
│       │   │   ├── models/
│       │   │   ├── ride/
│       │   │   └── telemetry/
│       │   │
│       │   ├── service/
│       │   │   └── recording/
│       │   │
│       │   ├── share/
│       │   │
│       │   ├── ui/
│       │   │   ├── calibration/
│       │   │   ├── components/
│       │   │   ├── dashboard/
│       │   │   ├── history/
│       │   │   ├── navigation/
│       │   │   ├── ride_detail/
│       │   │   ├── settings/
│       │   │   └── theme/
│       │   │
│       │   └── util/
│       │
│       └── test/
│
├── docs/
│   ├── ARCHITECTURE.md
│   ├── PRIVACY.md
│   └── ...
│
├── PROJECT_STATUS.md
├── LICENSE
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
└── gradle/
```

---

## 📥 Installation

### Option 1: Download APK

You can download the available application build directly from this repository.

**APK:** [`APEX_RIDE_v1.0.apk`](APEX_RIDE_RELEASE/APEX_RIDE_v1.0.apk)

Installation:

1. Download the APK.
2. Open the downloaded file on your Android device.
3. Allow installation from the relevant source if Android requests permission.
4. Complete installation.
5. Open APEX RIDE and grant the required permissions.

**Note:** The distributed APK is signed with a debug signing configuration. It is not a production Play Store signing configuration.

### Option 2: Build From Source

#### Prerequisites

- Android Studio.
- JDK 17.
- Android SDK Platform 34.
- Android Build Tools 34.
- Git.

#### Clone Repository

```bash
git clone https://github.com/keyur0999/motorcycle-lean-angle-tracker.git

cd motorcycle-lean-angle-tracker
```

#### Open in Android Studio

1. Open Android Studio.
2. Select Open Project.
3. Choose the cloned repository.
4. Allow Gradle synchronization to complete.
5. Connect an Android device or start an emulator.
6. Run the application.

#### Build Using Gradle

Build Debug APK:

```bash
./gradlew assembleDebug
```

Run Unit Tests:

```bash
./gradlew testDebugUnitTest
```

Build Release APK:

```bash
./gradlew assembleRelease
```

For Windows:

```powershell
.\gradlew.bat assembleDebug
```

The generated debug APK can be found at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## 🔬 Lean Angle Estimation

Lean-angle estimation is one of the core engineering challenges of APEX RIDE.

The application includes different approaches to obtaining orientation information.

**Android Sensor-Based Orientation**

Uses Android's built-in sensor APIs:

- TYPE_GAME_ROTATION_VECTOR
- TYPE_ROTATION_VECTOR
- TYPE_ACCELEROMETER
- TYPE_GYROSCOPE

**Physics-Based Estimation**

The application also implements a steady-state cornering estimator based on the relationship:

[
\theta = \arctan\left(\frac{v \cdot \omega}{g}\right)
]

Where:

- θ = Estimated lean angle.
- v = Vehicle speed.
- ω = Angular velocity.
- g = Gravitational acceleration.

This estimator uses quality checks to reject unreliable measurements.

**External IMU Estimation**

An ESP32 + MPU6050 can provide external accelerometer and gyroscope readings through Bluetooth.

The application supports complementary filtering for processing six-axis sensor information.

These approaches have different limitations. Smartphone orientation, motorcycle chassis lean, and physics-based estimates are not interchangeable measurements.

---

## 🧪 Testing

The project includes automated unit tests for important application components.

Testing areas include:

- Ride state transitions.
- GPS distance calculations.
- GPS sample validation.
- Speed and distance conversions.
- Lean-angle estimation.
- Data formatting.

Execute the test suite:

```bash
./gradlew testDebugUnitTest
```

Hardware-dependent behavior should additionally be tested on a physical Android device and with the supported ESP32 hardware.

---

## 🔐 Privacy

APEX RIDE follows an offline-first data management approach.

Ride records, location information, and telemetry samples are stored locally using Room Database.

The application does not require an account or cloud service.

Users can delete individual rides or clear their locally stored ride data through application settings.

Read the detailed policy:

[`docs/PRIVACY.md`](docs/PRIVACY.md)

---

## 📚 Documentation

Additional project documentation:

- [Architecture Documentation](docs/ARCHITECTURE.md)
- [Privacy & Data Retention](docs/PRIVACY.md)
- [Project Development Status](PROJECT_STATUS.md)

---

## ⚠️ Safety Disclaimer

APEX RIDE is an experimental motorcycle telemetry and ride-recording companion.

**It is NOT a safety device, navigation system, professional telemetry instrument, or substitute for motorcycle safety equipment.**

Important considerations:

- Lean-angle measurements are experimental estimates.
- GPS measurements may be inaccurate or unavailable.
- Smartphone orientation does not necessarily represent motorcycle lean.
- External sensor readings require correct mounting and calibration.
- The application has not been established as a safety-certified measurement system.

Always calibrate and configure the application while stationary.

Secure your device properly before riding.

**Never interact with, operate, or look at your smartphone while riding.**

Ride responsibly and follow local traffic regulations.

---

## 🚀 Future Development

Potential areas for further development include:

- Improved lean-angle estimation accuracy.
- Advanced IMU sensor fusion.
- Dedicated ESP32 telemetry hardware.
- Real-time telemetry visualization.
- Enhanced ride performance analytics.
- Data export and ride comparison.
- Improved sensor calibration.
- Additional hardware compatibility.

---

## 🤝 Contributing

Contributions, suggestions, and bug reports are welcome.

If you want to contribute:

1. Fork this repository.
2. Create a feature branch.
3. Implement your changes.
4. Test your implementation.
5. Submit a Pull Request.

For significant changes, consider opening an issue first to discuss the proposed implementation.

---

## 📄 License

This project is licensed under the MIT License.

See the [LICENSE](LICENSE) file for details.

##

---

\<div align="center">

### 🏍️ APEX RIDE

**Built for riders. Engineered with technology.**

If you find this project interesting, consider giving the repository a ⭐.

\</div>
