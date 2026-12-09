package com.apexride.app.domain.telemetry

import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide

/**
 * Diagnostic phone orientation estimator using gimbal-lock-free 3D projection.
 * Explicitly labeled as phone orientation diagnostic when stationary.
 */
class StationaryOrientationEstimator : LeanEstimator {
    override val version: String = "StationaryDiagnostic-v2"
    private val calculator = LeanAngleCalculator()

    override fun estimate(
        imu: ImuSample?,
        location: LocationSample?,
        calibration: CalibrationData
    ): LeanEstimateResult {
        if (imu == null) {
            return LeanEstimateResult(
                angleDegrees = null,
                side = LeanSide.NEUTRAL,
                quality = LeanQuality.UNAVAILABLE,
                timestampMs = System.currentTimeMillis(),
                estimatorVersion = version,
                note = "No IMU data available"
            )
        }

        if (location != null && location.speedMps > 1.0) {
            return LeanEstimateResult(
                angleDegrees = null,
                side = LeanSide.NEUTRAL,
                quality = LeanQuality.UNAVAILABLE,
                timestampMs = imu.timestampMs,
                estimatorVersion = version,
                note = "Motorcycle in motion: stationary diagnostic disabled"
            )
        }

        val calc = calculator.calculate(imu, calibration)
        return LeanEstimateResult(
            angleDegrees = calc.angleDeg,
            side = calc.side,
            quality = calc.quality,
            timestampMs = calc.timestampMs,
            estimatorVersion = version,
            note = calc.note
        )
    }
}
