# Architecture Specification - APEX RIDE

## 1. System Architecture
APEX RIDE follows modern Android architecture guidelines: Clean Architecture principles with MVVM (Model-View-ViewModel), unidirectional data flow (UDF), and repository abstractions.

```
+-------------------------------------------------------+
|                     UI Layer                          |
|  Compose Screens: Dashboard, History, Detail,         |
|                   Calibration, Settings               |
|  ViewModels: DashboardViewModel, HistoryViewModel,    |
|              DetailViewModel, CalibrationViewModel    |
+-------------------------------------------------------+
                           |
+-------------------------------------------------------+
|                    Domain Layer                       |
|  RideStateMachine, ActiveRideTracker                  |
|  LeanEstimator (Interface & Implementations)          |
|  Domain Models: RideRecord, TelemetrySample, Units    |
+-------------------------------------------------------+
                           |
+-------------------------------------------------------+
|                     Data Layer                        |
|  LocationClient (Fused / LocationManager)             |
|  SensorCollector (SensorManager IMU listener)         |
|  RideRepository (Room Database: RideDao, SampleDao)   |
|  UserPreferencesRepository (DataStore Preferences)    |
+-------------------------------------------------------+
                           |
+-------------------------------------------------------+
|                    Service Layer                      |
|  RecordingService (Foreground Service + Notification) |
+-------------------------------------------------------+
```

## 2. Package Structure
- `com.apexride.app.ui.dashboard`: Live dashboard UI composables and ViewModel.
- `com.apexride.app.ui.history`: Ride history list composables and ViewModel.
- `com.apexride.app.ui.ride_detail`: Ride review metrics, Canvas graphs, ViewModel.
- `com.apexride.app.ui.calibration`: Parked calibration wizard and ViewModel.
- `com.apexride.app.ui.settings`: Unit switching, permissions, data wipe, disclaimer.
- `com.apexride.app.ui.components`: Gauge, MetricCard, StatusChip, ConfirmDialog, etc.
- `com.apexride.app.ui.theme`: Color, Type, Shape, Theme.
- `com.apexride.app.domain.models`: SI-based domain models (`Ride`, `RideSample`, `LeanState`).
- `com.apexride.app.domain.ride`: State machine and ride accumulator.
- `com.apexride.app.domain.telemetry`: `LeanEstimator` interface, steady-state physics filter.
- `com.apexride.app.data.location`: GPS validation, Haversine/WGS84 distance, accuracy filter.
- `com.apexride.app.data.sensors`: Android SensorManager wrappers for Accel/Gyro/Rotation.
- `com.apexride.app.data.database`: Room DB, entities, and DAOs.
- `com.apexride.app.data.preferences`: DataStore preferences for units and calibration offsets.
- `com.apexride.app.service.recording`: Foreground service for background tracking.
- `com.apexride.app.share`: Share intent generator without route coordinates.
- `com.apexride.app.util`: Unit conversions (m/s to km/h or mph, meters to km or miles).

## 3. Storage Design (Room)
- **`rides` table:** `id`, `name`, `startTime`, `endTime`, `durationMs`, `distanceMeters`, `topSpeedMps`, `averageSpeedMps`, `maxLeanLeftDeg`, `maxLeanRightDeg`, `leanEstimatorVersion`, `dataQualitySummary`, `status`.
- **`ride_samples` table:** `id`, `rideId` (FK cascade delete), `timestamp`, `latitude`, `longitude`, `speedMps`, `locationAccuracyMeters`, `bearingDegrees`, `leanEstimateDegrees`, `leanQualityState`.
