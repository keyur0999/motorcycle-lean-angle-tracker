package com.apexride.app.domain.telemetry

import com.apexride.app.data.bluetooth.Esp32BluetoothManager
import com.apexride.app.data.preferences.PreferenceManager
import com.apexride.app.data.sensors.ImuDataSource
import com.apexride.app.data.sensors.SensorAvailability
import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.Esp32ConnectionStatus
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide
import com.apexride.app.domain.models.MountingOrientation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LeanSource {
    ESP32_MPU6050,
    PHONE_ROTATION_VECTOR,
    PHONE_COMPLEMENTARY,
    FALLBACK_DEFAULT,
    UNAVAILABLE
}

data class LiveLeanState(
    val angleDeg: Double = 0.0,
    val signedAngleDeg: Double = 0.0,
    val side: LeanSide = LeanSide.NEUTRAL,
    val quality: LeanQuality = LeanQuality.VALID,
    val isInitialized: Boolean = false,
    val isSensorSupported: Boolean = true,
    val source: LeanSource = LeanSource.FALLBACK_DEFAULT,
    val isCalibrated: Boolean = false,
    val mountingOrientation: MountingOrientation = MountingOrientation.AUTO,
    val timestampMs: Long = 0L,
    val debugNote: String = "Initializing sensor..."
)

/**
 * Single shared, lifecycle-aware lean telemetry pipeline independent of ride recording.
 *
 * - Operates before, during, and after rides without ever disappearing or resetting to "--".
 * - Reference-counted [acquire] / [release] prevents duplicate SensorManager listeners and
 *   unregisters hardware sensors when no screen is visible and no ride is recording.
 */
class LiveLeanRepository(
    private val sensorCollector: ImuDataSource,
    private val calibrationFlow: Flow<CalibrationData>,
    private val esp32BluetoothManager: Esp32BluetoothManager? = null,
    private val externalScope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
) {

    constructor(
        sensorCollector: ImuDataSource,
        preferenceManager: PreferenceManager,
        esp32BluetoothManager: Esp32BluetoothManager? = null,
        externalScope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    ) : this(sensorCollector, preferenceManager.calibrationFlow, esp32BluetoothManager, externalScope)

    private val calculator = LeanAngleCalculator()
    private val lock = Any()
    private var activeConsumers = 0
    private var sensorJob: Job? = null

    private var currentCalibration: CalibrationData = CalibrationData()
    private var latestEsp32TimeMs: Long = 0L

    private val _leanState = MutableStateFlow(
        LiveLeanState(
            isSensorSupported = sensorCollector.checkAvailability().isLeanSupported,
            source = if (sensorCollector.checkAvailability().isLeanSupported) {
                LeanSource.FALLBACK_DEFAULT
            } else {
                LeanSource.UNAVAILABLE
            },
            quality = if (sensorCollector.checkAvailability().isLeanSupported) {
                LeanQuality.VALID
            } else {
                LeanQuality.UNAVAILABLE
            },
            debugNote = if (sensorCollector.checkAvailability().isLeanSupported) {
                "Waiting for first sensor reading..."
            } else {
                "Device lacks required orientation/accelerometer sensors"
            }
        )
    )
    val leanState: StateFlow<LiveLeanState> = _leanState.asStateFlow()

    private val _imuSamples = MutableSharedFlow<ImuSample>(extraBufferCapacity = 32)
    val imuSamples: SharedFlow<ImuSample> = _imuSamples.asSharedFlow()

    val sensorAvailability: SensorAvailability
        get() = sensorCollector.checkAvailability()

    init {
        externalScope.launch {
            calibrationFlow.collect { calib ->
                currentCalibration = calib
                _leanState.update {
                    it.copy(
                        isCalibrated = calib.isCalibrated,
                        mountingOrientation = calib.mountingOrientation
                    )
                }
            }
        }

        esp32BluetoothManager?.let { bt ->
            externalScope.launch {
                bt.latestLeanPacket.collect { packet ->
                    if (packet != null && bt.connectionStatus.value == Esp32ConnectionStatus.CONNECTED) {
                        latestEsp32TimeMs = System.currentTimeMillis()
                        val signed = when (packet.side) {
                            LeanSide.LEFT -> -packet.calibratedAngleDeg
                            LeanSide.RIGHT -> packet.calibratedAngleDeg
                            LeanSide.NEUTRAL -> 0.0
                        }
                        _leanState.update {
                            it.copy(
                                angleDeg = if (packet.side == LeanSide.NEUTRAL) 0.0 else packet.calibratedAngleDeg,
                                signedAngleDeg = signed,
                                side = packet.side,
                                quality = packet.quality,
                                isInitialized = true,
                                isSensorSupported = true,
                                source = LeanSource.ESP32_MPU6050,
                                timestampMs = packet.timestampMs,
                                debugNote = "ESP32 MPU6050 live stream"
                            )
                        }
                    }
                }
            }
        }
    }

    fun acquire() {
        synchronized(lock) {
            activeConsumers++
            if (activeConsumers == 1) {
                startSensorCollectionLocked()
            }
        }
    }

    fun release() {
        synchronized(lock) {
            if (activeConsumers > 0) {
                activeConsumers--
            }
            if (activeConsumers == 0) {
                sensorJob?.cancel()
                sensorJob = null
            }
        }
    }

    fun activeConsumerCount(): Int = synchronized(lock) { activeConsumers }

    private fun startSensorCollectionLocked() {
        val availability = sensorCollector.checkAvailability()
        if (!availability.isLeanSupported) {
            _leanState.update {
                it.copy(
                    angleDeg = 0.0,
                    signedAngleDeg = 0.0,
                    side = LeanSide.NEUTRAL,
                    quality = LeanQuality.UNAVAILABLE,
                    isInitialized = false,
                    isSensorSupported = false,
                    source = LeanSource.UNAVAILABLE,
                    debugNote = "No orientation or accelerometer sensor on device"
                )
            }
            return
        }

        calculator.reset()
        sensorJob?.cancel()
        sensorJob = externalScope.launch {
            sensorCollector.observeImuSamples().collect { imu ->
                _imuSamples.tryEmit(imu)

                // If ESP32 MPU6050 is actively streaming fresh data (< 2s), prioritize ESP32
                val espConnected = esp32BluetoothManager?.connectionStatus?.value == Esp32ConnectionStatus.CONNECTED
                val espFresh = espConnected && (System.currentTimeMillis() - latestEsp32TimeMs) < 2000L
                if (espFresh) return@collect

                val result = calculator.calculate(imu, currentCalibration)
                val source = when {
                    result.quality == LeanQuality.UNAVAILABLE -> LeanSource.UNAVAILABLE
                    imu.hasRotationVector -> LeanSource.PHONE_ROTATION_VECTOR
                    else -> LeanSource.PHONE_COMPLEMENTARY
                }

                _leanState.update {
                    it.copy(
                        angleDeg = result.angleDeg,
                        signedAngleDeg = result.signedAngleDeg,
                        side = result.side,
                        quality = result.quality,
                        isInitialized = result.quality != LeanQuality.UNAVAILABLE,
                        isSensorSupported = true,
                        source = source,
                        isCalibrated = currentCalibration.isCalibrated,
                        mountingOrientation = currentCalibration.mountingOrientation,
                        timestampMs = result.timestampMs,
                        debugNote = result.note
                    )
                }
            }
        }
    }
}
