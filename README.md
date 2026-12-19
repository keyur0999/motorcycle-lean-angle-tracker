# 🏍️ APEX RIDE
### Smart Motorcycle Telemetry & Ride Tracking System

**Your Ride. Your Data. Your Performance.**

APEX RIDE is an Android-based motorcycle telemetry application designed to monitor riding data, estimate motorcycle lean angles, record rides, and analyze performance using smartphone sensors, GPS, and optional ESP32-based hardware.

![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack_Compose-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue)
![Status](https://img.shields.io/badge/Status-Active_Development-orange)

---

## 📌 Overview

APEX RIDE transforms an Android smartphone into a motorcycle telemetry dashboard.

It combines Android sensor technology, GPS tracking, orientation processing, and external hardware connectivity to provide useful riding information through a clean, motorsport-inspired interface.

The application is designed around three core principles:

- **Real-time telemetry:** Monitor lean angle, speed, and riding information.
- **Performance tracking:** Record rides and analyze historical performance.
- **Privacy-first design:** Keep ride information stored locally without requiring user accounts or cloud services.

The project also explores external sensor integration through an ESP32 and MPU6050, allowing the application to receive orientation data independently of the smartphone's built-in sensors.

## ✨ Features

### 1. Real-Time Lean Angle Monitoring

Monitor estimated motorcycle lean angles through the application's telemetry engine.

Features include:

- Live lean-angle visualization.
- Left and right lean detection.
- Three-dimensional orientation processing.
- Parked sensor calibration.
- Multiple orientation estimation approaches.
- Support for different smartphone mounting orientations.
- Optional ESP32 + MPU6050 integration.

The application uses Android's rotation-vector sensors and complementary accelerometer/gyroscope processing where applicable.

### 2. GPS Ride Tracking

Track riding performance using smartphone GPS.

| Metric | Description |
|---|---|
| Current Speed | Live GPS speed |
| Top Speed | Maximum speed recorded |
| Average Speed | Average riding speed |
| Distance | Total distance traveled |
| Duration | Active ride duration |
| GPS Accuracy | Available GPS accuracy information |

Additional capabilities:

- GPS accuracy filtering.
- Stationary drift rejection.
- Invalid speed-jump filtering.
- Haversine-based distance calculation.
- Metric and imperial units.

### 3. Ride Recording

A dedicated ride state machine manages the recording lifecycle.

**Ride Lifecycle**

`IDLE → RECORDING → PAUSED → RECORDING → COMPLETED`

Supported operations:

- Start a ride.
- Pause and resume recording.
- Stop and complete a ride.
- Calculate ride duration.
- Generate ride statistics.
- Save completed rides locally.

### 4. Ride History & Analytics

Review previously recorded rides through the application's history system.

Available information includes:

- Ride date and time.
- Total distance.
- Ride duration.
- Average speed.
- Maximum speed.
- Maximum left lean angle.
- Maximum right lean angle.
- Recorded telemetry samples.

Individual rides can be viewed, renamed, and deleted.

### 5. ESP32 & MPU6050 Integration

APEX RIDE includes an external hardware communication system.

**Supported hardware:**

- ESP32 development board.
- MPU6050 accelerometer and gyroscope.
- Bluetooth Classic Serial Port Profile (SPP).

Communication capabilities:

- Bluetooth device discovery and connection.
- Incoming telemetry parsing.
- JSON-formatted sensor data.
- CSV accelerometer and gyroscope data.
- Roll and lean-angle packets.
- Sensor calibration.
- Axis inversion configuration.
- Complementary filtering for six-axis sensor data.

This integration provides a foundation for developing a dedicated motorcycle telemetry hardware module.

### 6. Background Recording

Ride recording is supported through an Android foreground service.

This allows telemetry collection to continue when the application is minimized or the screen is turned off, subject to Android permissions and device restrictions.

### 7. Offline-First Architecture

APEX RIDE prioritizes local data storage and user privacy.

- No account registration.
- No login requirement.
- No cloud dependency.
- Local Room database using SQLite.
- Local application preferences using DataStore.
- Individual ride deletion.
- Complete ride-data deletion through settings.

Ride summaries exclude precise GPS route coordinates by default.

---

## 🛠️ Technology Stack

| Category | Technology |
|---|---|
| Programming Language | Kotlin 1.9.22 |
| Platform | Android |
| UI Framework | Jetpack Compose |
| Design System | Material 3 |
| Architecture | MVVM |
| Local Database | Room / SQLite |
| Preferences | Jetpack DataStore |
| Location | Fused Location Provider / LocationManager |
| Sensors | Android SensorManager |
| External Hardware | ESP32 / MPU6050 |
| Communication | Bluetooth Classic SPP |
| Asynchronous Programming | Kotlin Coroutines / Flow |
| Navigation | Navigation Compose |
| Build System | Gradle 8.7 |
| Android Gradle Plugin | 8.3.2 |

### System Requirements

| Requirement | Version |
|---|---|
| Minimum Android | Android 8.0 (API 26) |
| Compile SDK | API 34 |
| Target SDK | API 34 |
| Java | JDK 17 |
| Kotlin | 1.9.22 |

---

## 🏗️ Application Architecture

APEX RIDE uses an MVVM-based architecture with repository abstractions and separated application responsibilities.

The architecture separates the user interface, telemetry processing, data sources, and background services.

```text
                    APEX RIDE
                        |
          +-------------+-------------+
          |                           |
     Presentation                  ViewModels
          |                           |
          +-------------+-------------+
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
       Sensor API    Provider      SQLite
          |
       Bluetooth
          |
     ESP32 + MPU6050
```

### Architecture Components

**Presentation Layer**
- Dashboard.
- Ride history.
- Ride details.
- Calibration interface.
- Settings.
- Reusable UI components.

**Domain Layer**
- Ride state machine.
- Ride and telemetry models.
- Lean-angle calculation.
- Orientation estimation.
- Telemetry processing.

**Data Layer**
- Sensor data sources.
- GPS tracking.
- Bluetooth communication.
- Database repositories.
- Local preferences.

**Service Layer**
- Foreground recording service.
- Background telemetry collection.
- Persistent recording notification.

---

## 📂 Project Structure

```text
motorcycle-lean-angle-tracker/
│
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/apexride/app/
│       │   │   ├── data/
│       │   │   │   ├── bluetooth/
│       │   │   │   ├── database/
│       │   │   │   ├── location/
│       │   │   │   ├── preferences/
│       │   │   │   └── sensors/
│       │   │   │
│       │   │   ├── domain/
│       │   │   │   ├── models/
│       │   │   │   ├── ride/
│       │   │   │   └── telemetry/
│       │   │   │
│       │   │   ├── service/
│       │   │   │   └── recording/
│       │   │   │
│       │   │   ├── share/
│       │   │   │
│       │   │   ├── ui/
│       │   │   │   ├── calibration/
│       │   │   │   ├── components/
│       │   │   │   ├── dashboard/
│       │   │   │   ├── history/
│       │   │   │   ├── navigation/
│       │   │   │   ├── ride_detail/
│       │   │   │   ├── settings/
│       │   │   │   └── theme/
│       │   │   │
│       │   │   └── util/
│       │   │
│       │   └── res/
│       │
│       └── test/
│
├── APEX_RIDE_RELEASE/
│   └── APEX_RIDE_v1.0.apk
│
├── docs/
│   ├── ARCHITECTURE.md
│   ├── PRIVACY.md
│   └── ...
│
├── gradle/
├── LICENSE
├── PROJECT_STATUS.md
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## ⚙️ Installation & Setup

### Prerequisites

Before building the application, make sure you have:

- Android Studio.
- JDK 17.
- Android SDK Platform 34.
- Android Build Tools 34.
- Git.

### 1. Clone the Repository

```bash
git clone https://github.com/keyur0999/motorcycle-lean-angle-tracker.git
```

Navigate into the project:

```bash
cd motorcycle-lean-angle-tracker
```

### 2. Open the Project

1. Launch Android Studio.
2. Select **Open**.
3. Choose the cloned repository.
4. Allow Gradle synchronization to finish.
5. Connect an Android device or start an emulator.
6. Run the application.

### 3. Build Using Gradle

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

**Windows users:**

```powershell
.\gradlew.bat assembleDebug
```

The generated debug APK is available at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## 📱 Download

An Android APK build is available in the repository.

**[Download APEX RIDE v1.0](APEX_RIDE_RELEASE/APEX_RIDE_v1.0.apk)**

For the latest builds and updates, check the repository's Releases section.

---

## 🔬 Lean Angle Estimation

Lean-angle estimation is one of the central engineering challenges of APEX RIDE.

The application explores different methods of estimating orientation.

### Android Sensor-Based Orientation

The application uses Android sensor APIs, including:

- `TYPE_GAME_ROTATION_VECTOR`
- `TYPE_ROTATION_VECTOR`
- `TYPE_ACCELEROMETER`
- `TYPE_GYROSCOPE`

These sensors provide orientation and motion information that can be processed to estimate device lean.

### Physics-Based Estimation

A steady-state cornering model can estimate theoretical lean angle using:

$$
\theta = \arctan\left(\frac{v\omega}{g}\right)
$$

Where:

- θ represents the estimated lean angle.
- v represents vehicle speed in metres per second.
- ω represents angular velocity in radians per second.
- g represents gravitational acceleration.

This model assumes steady-state cornering and is not a universal measurement of motorcycle chassis lean.

### External IMU Processing

The optional ESP32 + MPU6050 integration provides accelerometer and gyroscope readings through Bluetooth.

Complementary filtering can combine these readings to estimate orientation while reducing some of the limitations associated with individual sensors.

**Important:** Smartphone orientation, external IMU orientation, and physics-based cornering estimates are different measurement approaches. Their accuracy depends on sensor placement, calibration, mounting, and operating conditions.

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

Run the unit test suite:

```bash
./gradlew testDebugUnitTest
```

Physical-device and hardware testing are also important for validating sensor behavior, GPS tracking, Bluetooth communication, and background recording.

---

## 🔐 Privacy & Data Management

APEX RIDE follows a local-first data management approach.

Ride records and telemetry samples are stored locally using Room and SQLite.

The application does not require an account or cloud synchronization.

Users can manage their locally stored ride information through application settings.

Read more:

[Privacy Policy](docs/PRIVACY.md)

---

## 🗺️ Roadmap

Potential future development areas:

- Improved lean-angle estimation.
- Advanced IMU sensor fusion.
- Dedicated ESP32 telemetry hardware.
- Enhanced real-time telemetry visualization.
- Advanced ride analytics.
- Ride comparison and data export.
- Improved calibration algorithms.
- Expanded hardware compatibility.

---

## 🤝 Contributing

Contributions, suggestions, and bug reports are welcome.

To contribute:

1. Fork the repository.
2. Create a feature branch.
3. Implement your changes.
4. Test your implementation.
5. Submit a Pull Request.

For significant changes, open an issue to discuss the proposed implementation before submitting your work.

---

## 📄 License

This project is distributed under the MIT License.

See the [LICENSE](LICENSE) file for details.

---

## 👨‍💻 Author

**Keyur Shrimali**

Developer of APEX RIDE.

Interested in Android development, embedded systems, sensor processing, and building practical engineering solutions.

GitHub: [@keyur0999](https://github.com/keyur0999)

---

## ⭐ Support

If you find APEX RIDE interesting or useful, consider giving the repository a star.

Contributions, feedback, and suggestions are always welcome.

**APEX RIDE — Built for Riders. Engineered with Technology.**
