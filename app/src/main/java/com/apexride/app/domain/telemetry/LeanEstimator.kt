package com.apexride.app.domain.telemetry

import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide

data class ImuSample(
    val timestampMs: Long,
    val accelX: Float,
    val accelY: Float,
    val accelZ: Float,
    val gyroX: Float,
    val gyroY: Float,
    val gyroZ: Float,
    val rollDeg: Float? = null,
    val pitchDeg: Float? = null,
    val yawDeg: Float? = null,
    /**
     * World-Up unit vector expressed in device coordinates (row 3 of rotation matrix, or normalized gravity).
     * Immune to Euler gimbal lock regardless of phone mounting pitch.
     */
    val upX: Float? = null,
    val upY: Float? = null,
    val upZ: Float? = null,
    /** True when upX/upY/upZ comes from hardware-fused rotation vector (GAME_ROTATION_VECTOR / ROTATION_VECTOR). */
    val hasRotationVector: Boolean = false,
    val hasGyroscope: Boolean = false
)

data class LocationSample(
    val timestampMs: Long,
    val latitude: Double,
    val longitude: Double,
    val speedMps: Double,
    val accuracyMeters: Float,
    val bearingDeg: Float
)

data class LeanEstimateResult(
    val angleDegrees: Double?,
    val side: LeanSide,
    val quality: LeanQuality,
    val timestampMs: Long,
    val estimatorVersion: String,
    val note: String
)

interface LeanEstimator {
    val version: String

    fun estimate(
        imu: ImuSample?,
        location: LocationSample?,
        calibration: CalibrationData
    ): LeanEstimateResult
}
