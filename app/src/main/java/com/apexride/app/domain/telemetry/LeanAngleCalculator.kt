package com.apexride.app.domain.telemetry

import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide
import com.apexride.app.domain.models.MountingOrientation
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

data class Vec3(val x: Double, val y: Double, val z: Double) {
    fun norm(): Double = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val n = norm()
        return if (n > 1e-6) Vec3(x / n, y / n, z / n) else Vec3(0.0, 1.0, 0.0)
    }

    fun dot(other: Vec3): Double = x * other.x + y * other.y + z * other.z

    fun cross(other: Vec3): Vec3 = Vec3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x
    )

    operator fun minus(other: Vec3): Vec3 = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Double): Vec3 = Vec3(x * scalar, y * scalar, z * scalar)
}

data class LeanCalculationResult(
    val angleDeg: Double,
    val signedAngleDeg: Double,
    val side: LeanSide,
    val quality: LeanQuality,
    val timestampMs: Long,
    val note: String
)

/**
 * Gimbal-lock-free 3D lean angle calculator and sensor-fusion filter.
 *
 * Uses the world "Up" vector expressed in device coordinates (from TYPE_GAME_ROTATION_VECTOR,
 * TYPE_ROTATION_VECTOR, or normalized accelerometer/gravity) projected onto the motorcycle's
 * calibrated (Right, Up) roll plane.
 *
 * Sign convention:
 *  - Negative signed angle -> LEFT lean
 *  - Positive signed angle -> RIGHT lean
 *  - Within +/- 0.6 deg deadband -> NEUTRAL (0.0 deg)
 */
class LeanAngleCalculator {

    private var filteredSignedDeg: Double = 0.0
    private var hasFilterState: Boolean = false
    private var lastSampleTimeMs: Long = 0L

    companion object {
        const val NEUTRAL_DEADBAND_DEG = 0.6
        const val MAX_LEAN_DEG = 85.0
        private const val COMPLEMENTARY_GYRO_ALPHA = 0.90
        private const val LPF_STEADY_ALPHA = 0.35
        private const val LPF_FAST_ALPHA = 0.65
        private const val FAST_DELTA_THRESHOLD_DEG = 3.0
    }

    fun reset() {
        filteredSignedDeg = 0.0
        hasFilterState = false
        lastSampleTimeMs = 0L
    }

    fun calculate(imu: ImuSample, calibration: CalibrationData): LeanCalculationResult {
        val upVec = extractUnitUpVector(imu)
            ?: return LeanCalculationResult(
                angleDeg = if (hasFilterState) abs(filteredSignedDeg) else 0.0,
                signedAngleDeg = if (hasFilterState) filteredSignedDeg else 0.0,
                side = if (hasFilterState) sideFor(filteredSignedDeg) else LeanSide.NEUTRAL,
                quality = LeanQuality.UNAVAILABLE,
                timestampMs = imu.timestampMs,
                note = "Invalid or zero sensor vector"
            )

        val (rawSignedDeg, forwardAxis) = computeRawSignedAngleAndForward(upVec, calibration)

        val directedRawDeg = if (calibration.invertLeanSign) -rawSignedDeg else rawSignedDeg
        val clampedRawDeg = directedRawDeg.coerceIn(-MAX_LEAN_DEG, MAX_LEAN_DEG)

        val dtSec = if (lastSampleTimeMs > 0L && imu.timestampMs > lastSampleTimeMs) {
            ((imu.timestampMs - lastSampleTimeMs) / 1000.0).coerceIn(0.001, 0.25)
        } else {
            0.02
        }
        lastSampleTimeMs = imu.timestampMs

        val updatedFiltered = if (!hasFilterState) {
            hasFilterState = true
            clampedRawDeg
        } else if (!imu.hasRotationVector && imu.hasGyroscope) {
            // Complementary fusion when hardware rotation vector is absent
            val gyroSign = if (calibration.invertLeanSign) -1.0 else 1.0
            val gyroVec = Vec3(imu.gyroX.toDouble(), imu.gyroY.toDouble(), imu.gyroZ.toDouble())
            val gyroRollDegPerSec = Math.toDegrees(gyroVec.dot(forwardAxis)) * gyroSign
            val predicted = filteredSignedDeg + gyroRollDegPerSec * dtSec
            COMPLEMENTARY_GYRO_ALPHA * predicted + (1.0 - COMPLEMENTARY_GYRO_ALPHA) * clampedRawDeg
        } else {
            // Responsive adaptive low-pass filter on top of hardware rotation vector / gravity
            val delta = abs(clampedRawDeg - filteredSignedDeg)
            val alpha = if (delta > FAST_DELTA_THRESHOLD_DEG) LPF_FAST_ALPHA else LPF_STEADY_ALPHA
            alpha * clampedRawDeg + (1.0 - alpha) * filteredSignedDeg
        }

        filteredSignedDeg = updatedFiltered.coerceIn(-MAX_LEAN_DEG, MAX_LEAN_DEG)
        val side = sideFor(filteredSignedDeg)
        val displayDeg = if (side == LeanSide.NEUTRAL) 0.0 else abs(filteredSignedDeg)

        val quality = if (imu.hasRotationVector || imu.hasGyroscope) {
            LeanQuality.VALID
        } else {
            LeanQuality.LOW_CONFIDENCE
        }

        val note = when {
            calibration.isCalibrated && imu.hasRotationVector -> "Calibrated 3D orientation"
            imu.hasRotationVector -> "Uncalibrated 3D orientation (${calibration.mountingOrientation.label})"
            imu.hasGyroscope -> "Complementary accel+gyro fusion"
            else -> "Accelerometer tilt only"
        }

        return LeanCalculationResult(
            angleDeg = displayDeg,
            signedAngleDeg = filteredSignedDeg,
            side = side,
            quality = quality,
            timestampMs = imu.timestampMs,
            note = note
        )
    }

    private fun sideFor(signedDeg: Double): LeanSide = when {
        signedDeg < -NEUTRAL_DEADBAND_DEG -> LeanSide.LEFT
        signedDeg > NEUTRAL_DEADBAND_DEG -> LeanSide.RIGHT
        else -> LeanSide.NEUTRAL
    }

    private fun computeRawSignedAngleAndForward(
        up: Vec3,
        calibration: CalibrationData
    ): Pair<Double, Vec3> {
        if (calibration.isCalibrated) {
            val refUp = Vec3(
                calibration.refUpX.toDouble(),
                calibration.refUpY.toDouble(),
                calibration.refUpZ.toDouble()
            ).normalized()

            // Re-derive orthogonal Right vector if user overrode mounting orientation, else use stored refRight
            val refRight = if (calibration.mountingOrientation != MountingOrientation.AUTO) {
                resolveRightVector(refUp, calibration.mountingOrientation)
            } else {
                val stored = Vec3(
                    calibration.refRightX.toDouble(),
                    calibration.refRightY.toDouble(),
                    calibration.refRightZ.toDouble()
                )
                val ortho = stored - refUp * stored.dot(refUp)
                if (ortho.norm() > 0.2) ortho.normalized() else resolveRightVector(refUp, MountingOrientation.AUTO)
            }

            val forward = refUp.cross(refRight).normalized()
            val uRight = up.dot(refRight)
            val uUp = up.dot(refUp)
            val angleDeg = Math.toDegrees(atan2(-uRight, uUp))
            return Pair(angleDeg, forward)
        }

        // Uncalibrated mode: pitch-invariant roll angle for the configured/detected mounting orientation
        val effectiveOrientation = detectOrientationIfAuto(up, calibration.mountingOrientation)
        return when (effectiveOrientation) {
            MountingOrientation.PORTRAIT -> {
                val sign = if (up.y >= -0.25) 1.0 else -1.0 // Handles upside-down portrait
                val horiz = sqrt(up.y * up.y + up.z * up.z)
                val angle = Math.toDegrees(atan2(-up.x * sign, horiz))
                val forward = Vec3(0.0, 0.0, -sign)
                Pair(angle, forward)
            }
            MountingOrientation.LANDSCAPE_LEFT -> {
                val horiz = sqrt(up.x * up.x + up.z * up.z)
                val angle = Math.toDegrees(atan2(up.y, horiz))
                val forward = Vec3(0.0, 0.0, -1.0)
                Pair(angle, forward)
            }
            MountingOrientation.LANDSCAPE_RIGHT -> {
                val horiz = sqrt(up.x * up.x + up.z * up.z)
                val angle = Math.toDegrees(atan2(-up.y, horiz))
                val forward = Vec3(0.0, 0.0, -1.0)
                Pair(angle, forward)
            }
            MountingOrientation.AUTO -> {
                val horiz = sqrt(up.y * up.y + up.z * up.z)
                val angle = Math.toDegrees(atan2(-up.x, horiz))
                Pair(angle, Vec3(0.0, 0.0, -1.0))
            }
        }
    }

    /**
     * Builds a calibrated [CalibrationData] from stationary IMU samples.
     * Returns null if there are insufficient samples or the phone is moving/vibrating.
     */
    fun buildCalibration(
        samples: List<ImuSample>,
        mountingOrientation: MountingOrientation,
        invertLeanSign: Boolean,
        timestampMs: Long = System.currentTimeMillis()
    ): CalibrationBuildResult {
        if (samples.size < 8) {
            return CalibrationBuildResult.Failure("Insufficient sensor samples collected.")
        }

        // Stationary verification using accelerometer deviation and gyro angular velocity
        val meanAx = samples.map { it.accelX.toDouble() }.average()
        val meanAy = samples.map { it.accelY.toDouble() }.average()
        val meanAz = samples.map { it.accelZ.toDouble() }.average()

        val maxAccelDev = samples.maxOf {
            abs(it.accelX - meanAx) + abs(it.accelY - meanAy) + abs(it.accelZ - meanAz)
        }
        if (maxAccelDev > 1.5) {
            return CalibrationBuildResult.Failure(
                "Movement or vibration detected. Keep the motorcycle completely still while calibrating."
            )
        }

        val hasGyroSamples = samples.any { it.hasGyroscope }
        if (hasGyroSamples) {
            val maxGyroRate = samples.maxOf {
                sqrt(
                    it.gyroX.toDouble() * it.gyroX +
                        it.gyroY.toDouble() * it.gyroY +
                        it.gyroZ.toDouble() * it.gyroZ
                )
            }
            if (maxGyroRate > 0.30) {
                return CalibrationBuildResult.Failure(
                    "Phone is rotating. Hold the motorcycle steady in the upright position."
                )
            }
        }

        val upVectors = samples.mapNotNull { extractUnitUpVector(it) }
        if (upVectors.isEmpty()) {
            return CalibrationBuildResult.Failure("Sensor orientation vector unavailable.")
        }

        val avgUp = Vec3(
            upVectors.map { it.x }.average(),
            upVectors.map { it.y }.average(),
            upVectors.map { it.z }.average()
        ).normalized()

        val resolvedOrientation = detectOrientationIfAuto(avgUp, mountingOrientation)
        val refRight = resolveRightVector(avgUp, resolvedOrientation)

        val avgRoll = samples.mapNotNull { it.rollDeg?.toDouble() }.takeIf { it.isNotEmpty() }?.average()?.toFloat() ?: 0f
        val avgPitch = samples.mapNotNull { it.pitchDeg?.toDouble() }.takeIf { it.isNotEmpty() }?.average()?.toFloat() ?: 0f
        val avgYaw = samples.mapNotNull { it.yawDeg?.toDouble() }.takeIf { it.isNotEmpty() }?.average()?.toFloat() ?: 0f

        val calibration = CalibrationData(
            pitchOffsetDeg = avgPitch,
            rollOffsetDeg = avgRoll,
            yawOffsetDeg = avgYaw,
            refUpX = avgUp.x.toFloat(),
            refUpY = avgUp.y.toFloat(),
            refUpZ = avgUp.z.toFloat(),
            refRightX = refRight.x.toFloat(),
            refRightY = refRight.y.toFloat(),
            refRightZ = refRight.z.toFloat(),
            mountingOrientation = mountingOrientation,
            invertLeanSign = invertLeanSign,
            isCalibrated = true,
            lastCalibratedTimestamp = timestampMs
        )
        return CalibrationBuildResult.Success(calibration, resolvedOrientation)
    }

    sealed class CalibrationBuildResult {
        data class Success(
            val calibration: CalibrationData,
            val detectedOrientation: MountingOrientation
        ) : CalibrationBuildResult()

        data class Failure(val reason: String) : CalibrationBuildResult()
    }

    fun extractUnitUpVector(imu: ImuSample): Vec3? {
        if (imu.upX != null && imu.upY != null && imu.upZ != null) {
            val v = Vec3(imu.upX.toDouble(), imu.upY.toDouble(), imu.upZ.toDouble())
            if (v.x.isFinite() && v.y.isFinite() && v.z.isFinite() && v.norm() > 0.1) {
                return v.normalized()
            }
        }
        val a = Vec3(imu.accelX.toDouble(), imu.accelY.toDouble(), imu.accelZ.toDouble())
        if (a.x.isFinite() && a.y.isFinite() && a.z.isFinite() && a.norm() > 0.5) {
            return a.normalized()
        }
        return null
    }

    fun detectOrientationIfAuto(up: Vec3, configured: MountingOrientation): MountingOrientation {
        if (configured != MountingOrientation.AUTO) return configured
        return if (abs(up.x) > abs(up.y) && abs(up.x) > 0.35) {
            if (up.x > 0) MountingOrientation.LANDSCAPE_LEFT else MountingOrientation.LANDSCAPE_RIGHT
        } else {
            MountingOrientation.PORTRAIT
        }
    }

    fun resolveRightVector(refUp: Vec3, orientation: MountingOrientation): Vec3 {
        val effective = detectOrientationIfAuto(refUp, orientation)
        val hint = when (effective) {
            MountingOrientation.PORTRAIT -> if (refUp.y >= -0.25) Vec3(1.0, 0.0, 0.0) else Vec3(-1.0, 0.0, 0.0)
            MountingOrientation.LANDSCAPE_LEFT -> Vec3(0.0, -1.0, 0.0)
            MountingOrientation.LANDSCAPE_RIGHT -> Vec3(0.0, 1.0, 0.0)
            MountingOrientation.AUTO -> Vec3(1.0, 0.0, 0.0)
        }
        val ortho = hint - refUp * hint.dot(refUp)
        return if (ortho.norm() > 0.15) {
            ortho.normalized()
        } else {
            // Fallback orthogonal vector if mount is parallel to hint
            val fallbackHint = Vec3(0.0, 0.0, 1.0).cross(refUp)
            if (fallbackHint.norm() > 0.15) fallbackHint.normalized() else Vec3(1.0, 0.0, 0.0)
        }
    }
}
