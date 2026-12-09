# Sensor & Lean Angle Telemetry Notes - APEX RIDE

## 1. Measurement Realities & Caveats
1. **Phone Tilt != Dynamic Motorcycle Lean:** When a motorcycle enters a steady turn, centrifugal acceleration combines with gravity so the net specific force vector points approximately down through the motorcycle's frame. Short-term gyroscope fusion (`TYPE_GAME_ROTATION_VECTOR` or complementary accel+gyro fusion) tracks rotation during transient turns, while long-duration steady turns gradually experience accelerometer gravity-vector drift.
2. **No Gimbal Lock:** Naive Euler `SensorManager.getOrientation()` calls suffer from gimbal lock when a phone is mounted upright (pitch near $\pm 90^\circ$) or in landscape. APEX RIDE avoids Euler angles completely by projecting the world-Up vector $(R[6], R[7], R[8])$ onto an orthonormal $(\mathbf{r}_0, \mathbf{u}_0)$ roll plane.
3. **Magnetic Interference:** `TYPE_GAME_ROTATION_VECTOR` (accel + gyro fusion without magnetometer) is preferred over `TYPE_ROTATION_VECTOR` to prevent magnetic distortion from motorcycle steel frames and electrical systems.

## 2. Architecture
- **`SensorCollector` (`ImuDataSource`)**: Registers `TYPE_GAME_ROTATION_VECTOR` (primary), `TYPE_ROTATION_VECTOR` (fallback), `TYPE_ACCELEROMETER`, and `TYPE_GYROSCOPE` at `SENSOR_DELAY_GAME`.
- **`LeanAngleCalculator`**:
  - Extracts world-Up vector $\mathbf{u}$ in device coordinates.
  - Projects onto calibrated $(\mathbf{r}_0, \mathbf{u}_0)$ basis: $\phi = \text{atan2}(-(\mathbf{u}\cdot\mathbf{r}_0),\; \mathbf{u}\cdot\mathbf{u}_0)$.
  - When uncalibrated, uses pitch-invariant roll projection for the selected or auto-detected `MountingOrientation` (`PORTRAIT`, `LANDSCAPE_LEFT`, `LANDSCAPE_RIGHT`, `AUTO`).
  - Applies responsive adaptive low-pass filtering ($\alpha = 0.35$ steady, $0.65$ fast) or $90\%$ gyro complementary fusion when only accel+gyro are available.
  - Enforces a $\pm 0.6^\circ$ neutral deadband (`0.0°` upright).
- **`LiveLeanRepository`**: Reference-counted shared stream (`acquire()` / `release()`) completely independent of `RecordingService`.
- **`Esp32BluetoothManager` + `Esp32DataParser`**: Optional Bluetooth SPP stream for external ESP32 + MPU6050 hardware.

## 3. Calibration Strategy
- **Parked-Only Requirement:** User mounts the phone securely in the intended orientation (`Auto-Detect`, `Portrait`, `Landscape Left`, or `Landscape Right`) while stationary.
- **Stationary Verification:** Rejects calibration if accelerometer deviation exceeds `1.5 m/s²` or gyroscope angular velocity exceeds `0.30 rad/s`.
- **3D Reference Storage:** Averages unit Up vectors to store $(\mathbf{u}_0, \mathbf{r}_0)$ in DataStore Preferences. Supports recalibration and Left/Right sign inversion.
