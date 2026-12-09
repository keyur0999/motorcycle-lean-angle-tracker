package com.apexride.app.domain.telemetry

import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide
import kotlin.math.abs
import kotlin.math.atan

/**
 * Experimental steady-state physics estimator based on centrifugal equilibrium:
 * theta = atan(v * omega / g)
 *
 * Caveats:
 * - Steady-state cornering assumption only.
 * - Does not account for transient flick, body english, hanging off, suspension compression, or road camber.
 * - Gated as UNAVAILABLE or LOW_CONFIDENCE when speed is low (< 5 m/s or 18 km/h), GPS is inaccurate, or gyro is noisy.
 */
class SteadyStateLeanEstimator : LeanEstimator {
    override val version: String = "SteadyStatePhysics-v1"

    companion object {
        const val GRAVITY_MPS2 = 9.80665
        const val MIN_SPEED_MPS = 5.0 // ~18 km/h, below this turn rate produces erratic angles
        const val MAX_VALID_ACCURACY_METERS = 20.0f
        const val MAX_PHYSICAL_LEAN_DEG = 60.0 // Moto racing limit
    }

    override fun estimate(
        imu: ImuSample?,
        location: LocationSample?,
        calibration: CalibrationData
    ): LeanEstimateResult {
        val now = System.currentTimeMillis()

        if (imu == null || location == null) {
            return LeanEstimateResult(
                angleDegrees = null,
                side = LeanSide.NEUTRAL,
                quality = LeanQuality.UNAVAILABLE,
                timestampMs = now,
                estimatorVersion = version,
                note = "Sensors or GPS unavailable"
            )
        }

        // Stale or poor GPS accuracy gating
        if (location.accuracyMeters > MAX_VALID_ACCURACY_METERS || (now - location.timestampMs) > 3000) {
            return LeanEstimateResult(
                angleDegrees = null,
                side = LeanSide.NEUTRAL,
                quality = LeanQuality.UNAVAILABLE,
                timestampMs = now,
                estimatorVersion = version,
                note = "GPS signal poor or stale"
            )
        }

        // Speed gating: physics formula invalid at low speeds / standstill
        if (location.speedMps < MIN_SPEED_MPS) {
            return LeanEstimateResult(
                angleDegrees = null,
                side = LeanSide.NEUTRAL,
                quality = LeanQuality.LOW_CONFIDENCE,
                timestampMs = now,
                estimatorVersion = version,
                note = "Speed too low for steady-state estimation (< 18 km/h)"
            )
        }

        // Yaw rate (gyroZ adjusted for phone mounting)
        val yawRateRadPerSec = imu.gyroZ.toDouble()

        if (abs(yawRateRadPerSec) < 0.03) {
            // Straight line riding
            return LeanEstimateResult(
                angleDegrees = 0.0,
                side = LeanSide.NEUTRAL,
                quality = LeanQuality.VALID,
                timestampMs = imu.timestampMs,
                estimatorVersion = version,
                note = "Straight line motion"
            )
        }

        // theta = atan(v * omega / g)
        val centrifugalAccel = location.speedMps * yawRateRadPerSec
        val leanRad = atan(abs(centrifugalAccel) / GRAVITY_MPS2)
        val rawLeanDeg = Math.toDegrees(leanRad)

        if (rawLeanDeg > MAX_PHYSICAL_LEAN_DEG) {
            return LeanEstimateResult(
                angleDegrees = null,
                side = LeanSide.NEUTRAL,
                quality = LeanQuality.LOW_CONFIDENCE,
                timestampMs = imu.timestampMs,
                estimatorVersion = version,
                note = "Computed lean exceeds physical threshold (sensor spike)"
            )
        }

        val side = if (yawRateRadPerSec > 0) LeanSide.RIGHT else LeanSide.LEFT

        return LeanEstimateResult(
            angleDegrees = rawLeanDeg.coerceIn(0.0, MAX_PHYSICAL_LEAN_DEG),
            side = side,
            quality = LeanQuality.VALID,
            timestampMs = imu.timestampMs,
            estimatorVersion = version,
            note = "Experimental steady-state estimate"
        )
    }
}
