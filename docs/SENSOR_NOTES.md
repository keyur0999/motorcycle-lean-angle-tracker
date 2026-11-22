# Sensor & Lean Angle Telemetry Notes - APEX RIDE

## 1. Measurement Realities & Caveats
1. **Phone Tilt != Motorcycle Lean:** When a motorcycle enters a corner, the rider and machine lean to balance centrifugal force against gravity. The net specific force measured by an accelerometer onboard the motorcycle points roughly "downward" into the bike's frame in steady state. A phone's internal accelerometer alone measures this net vector and cannot deduce motorcycle lean angle in steady-state cornering.
2. **Dynamic Acceleration & Vibration:** Road imperfections, acceleration, braking, and engine vibrations introduce high-frequency noise that corrupts naive pitch/roll calculations.
3. **Gyroscope Integration Drift:** Integrating angular velocity yields short-term rotational changes, but accumulates drift over time and requires periodic reference correction.

## 2. Replaceable `LeanEstimator` Architecture
To respect engineering integrity and the project brief:
- The app introduces a decoupled `LeanEstimator` interface:
  ```kotlin
  interface LeanEstimator {
      fun update(
          imuSample: ImuSample,
          locationSample: LocationSample?,
          calibration: CalibrationData
      ): LeanEstimateResult
  }
  ```
- **LeanEstimateResult:**
  - `angleDegrees`: Double?
  - `side`: LeanSide (LEFT, RIGHT, NEUTRAL)
  - `quality`: LeanQuality (UNAVAILABLE, CALIBRATING, LOW_CONFIDENCE, VALID)
  - `timestamp`: Long
  - `version`: String

## 3. Calibration Strategy
- **Stationary / Parked Requirement:** Calibration is strictly disabled during active rides or when speed > 0.
- **Reference Measurement:** The rider mounts the phone securely, places the motorcycle upright on level ground, and captures a neutral orientation reference matrix.
- **Stability Gate:** If variance in accelerometer readings exceeds 0.2 m/s^2 during calibration sampling, calibration fails with a "Bike Moving or Unstable" prompt.
