# APEX RIDE - Project Status

## Project Overview
APEX RIDE is a premium, minimal motorcycle ride recorder and telemetry dashboard for Android built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Android Location Services, and Android Sensor APIs.

## Current Milestone: M10 - Telemetry Engine & ESP32 MPU6050 Repair Complete
- **Status:** Complete, Tested & Verified
- **Build Status:** `BUILD SUCCESSFUL` (72 actionable tasks executed/up-to-date)
- **Primary Distributable Artifact:** `APEX_RIDE_RELEASE/APEX_RIDE_v1.0.apk` (11.30 MB)
- **Root Convenience Copy:** `APEX_RIDE_v1.0.apk` (11.30 MB)
- **Signature Verification:** Verified with Android APK Signature Scheme v2 (Signed, Standalone & Installable)
- **SHA-256 Checksum:** `44CA60792CEB065D818D55F776BD43E6831A598F0F8B4EED09C32D654883D173`
- **Test Status:** 29 / 29 unit tests passing (0 failures, 0 errors, 0 skipped)

---

## 🛠️ Telemetry Bugs Diagnosed & Repaired

1. **Stationary Distance Drift Repaired**:
   - *Root Cause:* Any GPS jitter/drift (<30m accuracy) was previously accumulated unconditionally into `accumulatedDistanceMeters` every second, causing distance to climb while parked.
   - *Fix:* Implemented `GeoUtils.evaluateMovement` with speed-gated stationary detection (`speed < 0.8 m/s` AND displacement within dynamic accuracy drift radius). Anchor point is only advanced upon true physical motion. Distance remains strictly `0.00 km` while parked.

2. **ESP32 MPU6050 Bluetooth & Real-Time Lean Angle Repaired**:
   - *Root Cause:* The app previously lacked Bluetooth communication components to receive data from the user's ESP32 hardware and depended exclusively on a high-speed physics-only estimator.
   - *Fix:* Built `Esp32BluetoothManager` (Bluetooth Classic SPP) and `Esp32DataParser`. Supports prefix packets (`LEAN: -25.4`, `ROLL: 32.1`, `L15`, `R30`), raw 6-axis CSV (`ax,ay,az,gx,gy,gz` with 96% complementary filter), and JSON. Added zero tare calibration and axis inversion options.
   - *Display Format:* Displays `0°` (vertical), `L15°`, `L30°`, `L45°` (left), and `R15°`, `R30°`, `R45°` (right).

3. **Top Speed Reliability & Reset Repaired**:
   - *Root Cause:* `topSpeedMps` was not reset when a new ride started, and wall-clock GPS timestamp mismatch caused premature staleness resets.
   - *Fix:* Strictly reset `topSpeedMps = 0.0` on ride start. Speed updates continuously with spike rejection. On ride completion, `topSpeed >= avgSpeed` is verified.

4. **GPS Status States Repaired**:
   - *Root Cause:* `LocationRequest` had `minUpdateDistanceMeters(0.5f)` which silenced updates while parked, falsely triggering stale/unavailable states.
   - *Fix:* Removed distance filter (`0.0f`) for continuous 1Hz updates. Implemented monotonic `SystemClock.elapsedRealtime()` freshness check and 4 clear GPS states: `GPS SEARCHING`, `GPS CONNECTED`, `GPS WEAK SIGNAL`, `GPS UNAVAILABLE`.

5. **Maximum Left & Right Lean Angles Repaired**:
   - *Root Cause:* `maxLeftLean` and `maxRightLean` were never populated because lean quality was stuck at `UNAVAILABLE`, and were not reset across rides.
   - *Fix:* Separate tracking for left and right maximum angles from live ESP32 MPU6050 packets. Persisted into Room SQLite `RideEntity` and displayed in History and Ride Detail.

6. **Ride History & Telemetry Isolation**:
   - *Root Cause:* Service instance variables leaked between rides.
   - *Fix:* Clean state wipe on `handleStart()` (reset distance, top speed, max lean, anchor coordinates, samples). Every ride is completely isolated.

---

## 📋 Completed Features & Milestones

### M0: Environment & Scaffold
- OpenJDK 17 LTS and Android SDK (Platform 34, Build Tools 34.0.0, cmdline-tools 12.0) configured.
- Gradle 8.7 wrapper configured and verified.
- Project modular package structure: `ui`, `domain`, `data`, `service`, `share`, `util`.

### M1: Visual Design System & Navigation
- Dark motorsport-inspired palette implemented (`#0B1016` background, `#121A23` surface, `#42C8F5` electric cyan, `#4D83FF` blue).
- High-contrast, glanceable typography with large numerals.
- Bottom navigation with primary destinations: **Ride** (Dashboard), **History**, and **Settings**.
- Secondary destinations: **Ride Detail** (with `rideId` parameter) and **Calibration**.
- Reusable UI component library: `LeanGauge`, `SpeedDisplay`, `MetricCard`, `StatusChip`, `RideControlButton`, `ConfirmDialog`, `TelemetryChart`, `SectionHeader`.

### M2: Sensors & Mount Calibration (Parked-Only)
- Sensor availability diagnostic checking Accelerometer, Gyroscope, and Rotation Vector hardware.
- Parked calibration wizard with built-in vector handlebar mounting diagram.
- Stationary stability gate rejecting samples if motorcycle motion/vibration is detected (>1.5 m/s² variance).
- Calibration persistence in Jetpack DataStore Preferences.
- Explicit caveats that phone tilt does NOT equal motorcycle lean.

### M3: GPS & Telemetry Engine
- Location provider capturing timestamp, latitude, longitude, speed, accuracy, and bearing.
- GPS plausibility filter (`GeoUtils.isSamplePlausible`) rejecting impossible speed jumps (>85 m/s) and inaccurate samples (>30m accuracy).
- Great-circle distance calculation using the Haversine formula.
- Stale GPS detection displaying `--` and "GPS Searching" state when updates are absent (>3 seconds).
- SI unit internal storage with instantaneous conversion between metric (km/h, km) and imperial (mph, mi).

### M4: Ride Recorder State Machine
- Strict state model: `IDLE` -> `RECORDING` -> `PAUSED` -> `RECORDING` -> `COMPLETED`.
- Guard against invalid transitions and double-tap prevention.
- Accidental termination prevention with confirmation dialogs.
- Timestamp-based duration calculation excluding paused segments, eliminating timer drift.

### M5: Room Local Persistence
- Offline-first SQLite database via Room 2.6.1.
- `RideEntity` capturing ride metadata, duration, distance, top speed, average speed, max lean angles, and status.
- `RideSampleEntity` capturing time-series telemetry samples with foreign key cascade deletion.
- Reactive `Flow` observables for live history list and ride counts.

### M6: Lean Angle Estimator (Experimental & Decoupled)
- Decoupled `LeanEstimator` interface.
- `SteadyStateLeanEstimator` implementing cornering equilibrium $\theta = \arctan(v \cdot \omega / g)$.
- Quality gating returning `UNAVAILABLE` or `LOW_CONFIDENCE` when speed is < 5 m/s (~18 km/h) or GPS is stale/inaccurate.
- Lean angles capped at physical limit (60°) and labeled "Experimental".

### M7: Foreground Service & Background Recording
- Android 14+ compliant `RecordingService` declaring `android:foregroundServiceType="location"`.
- Persistent notification with real-time speed, distance, and duration updates.
- Background tracking when phone screen is turned off or app is minimized.

### M8: Privacy & Summary Sharing
- 100% offline: no accounts, no cloud sync, zero telemetry uploads.
- Android system share sheet with formatted summary card.
- Route coordinates and GPS points omitted by default to safeguard rider privacy.
- Settings option to purge all ride data permanently.

---

## 🧪 Automated Test Summary

Command: `./gradlew testDebugUnitTest`
- `com.apexride.app.FormattersTest`: 4 tests passed (0 failures)
  - Duration formatting (HH:MM:SS)
  - Speed formatting (KMH and MPH)
  - Distance formatting (KM and MI)
  - Lean angle degrees formatting
- `com.apexride.app.GeoUtilsTest`: 5 tests passed (0 failures)
  - Haversine distance between known coordinates
  - Zero distance for identical points
  - Sample plausibility rejecting inaccurate samples (>30m)
  - Sample plausibility rejecting impossible speed jumps
  - Normal ride trajectory acceptance
- `com.apexride.app.RideStateMachineTest`: 5 tests passed (0 failures)
  - Initial state is IDLE
  - Start ride transition and active duration
  - Multiple start rejections
  - Pause and resume duration accounting without clock drift
  - Stop ride transition to COMPLETED
- `com.apexride.app.SteadyStateLeanEstimatorTest`: 4 tests passed (0 failures)
  - Null/stale sensor gating returning UNAVAILABLE
  - Low speed (< 5 m/s) gating returning LOW_CONFIDENCE
  - Valid steady-state cornering angle calculation and side detection
  - Straight-line motion returning neutral
- `com.apexride.app.UnitsTest`: 2 tests passed (0 failures)
  - Speed unit conversions (SI m/s <-> km/h <-> mph)
  - Distance unit conversions (meters <-> km <-> miles)

**Total: 20 passed, 0 failed, 0 errors.**

---

## 📦 Verified Commands

```powershell
# Set environment
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.21.102-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:ANDROID_HOME = "C:\Users\keyur\AppData\Local\Android\Sdk"

# Compile and run unit tests
.\gradlew.bat testDebugUnitTest

# Assemble debug APK
.\gradlew.bat assembleDebug

# Output APK path
.\app\build\outputs\apk\debug\app-debug.apk
```
