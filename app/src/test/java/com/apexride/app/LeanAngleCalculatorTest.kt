package com.apexride.app

import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide
import com.apexride.app.domain.models.MountingOrientation
import com.apexride.app.domain.telemetry.ImuSample
import com.apexride.app.domain.telemetry.LeanAngleCalculator
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class LeanAngleCalculatorTest {

    private lateinit var calculator: LeanAngleCalculator

    @Before
    fun setUp() {
        calculator = LeanAngleCalculator()
    }

    private fun imuWithUp(
        upX: Double,
        upY: Double,
        upZ: Double,
        ts: Long = 1000L,
        hasRotationVector: Boolean = true,
        hasGyro: Boolean = true,
        gx: Float = 0f,
        gy: Float = 0f,
        gz: Float = 0f
    ): ImuSample {
        return ImuSample(
            timestampMs = ts,
            accelX = (upX * 9.81).toFloat(),
            accelY = (upY * 9.81).toFloat(),
            accelZ = (upZ * 9.81).toFloat(),
            gyroX = gx,
            gyroY = gy,
            gyroZ = gz,
            upX = upX.toFloat(),
            upY = upY.toFloat(),
            upZ = upZ.toFloat(),
            hasRotationVector = hasRotationVector,
            hasGyroscope = hasGyro
        )
    }

    @Test
    fun testPortraitUprightReadsZeroAndIsPitchInvariant() {
        val uncalibrated = CalibrationData(mountingOrientation = MountingOrientation.PORTRAIT)

        // Straight upright portrait: Up = (0, 1, 0)
        val upright = calculator.calculate(imuWithUp(0.0, 1.0, 0.0, ts = 1000L), uncalibrated)
        assertEquals(0.0, upright.angleDeg, 0.1)
        assertEquals(LeanSide.NEUTRAL, upright.side)

        // Handlebar mount tilted 45 deg toward rider (pitch only, zero lean): Up = (0, sin45, cos45)
        calculator.reset()
        val pitched = calculator.calculate(imuWithUp(0.0, 0.7071, 0.7071, ts = 1020L), uncalibrated)
        assertEquals("Pitching mount backward must not create false lean", 0.0, pitched.angleDeg, 0.1)
        assertEquals(LeanSide.NEUTRAL, pitched.side)
    }

    @Test
    fun testPortraitLeftAndRightSignConvention() {
        val calib = CalibrationData(mountingOrientation = MountingOrientation.PORTRAIT)

        // 25 deg LEFT lean -> world Up tilts toward +X_device
        val leftRad = Math.toRadians(25.0)
        val leftResult = calculator.calculate(
            imuWithUp(sin(leftRad), cos(leftRad), 0.0, ts = 1000L),
            calib
        )
        assertEquals(LeanSide.LEFT, leftResult.side)
        assertEquals(25.0, leftResult.angleDeg, 0.5)

        // 30 deg RIGHT lean -> world Up tilts toward -X_device
        calculator.reset()
        val rightRad = Math.toRadians(30.0)
        val rightResult = calculator.calculate(
            imuWithUp(-sin(rightRad), cos(rightRad), 0.0, ts = 2000L),
            calib
        )
        assertEquals(LeanSide.RIGHT, rightResult.side)
        assertEquals(30.0, rightResult.angleDeg, 0.5)
    }

    @Test
    fun testLandscapeLeftOrientationAndSign() {
        val calib = CalibrationData(mountingOrientation = MountingOrientation.LANDSCAPE_LEFT)

        // Landscape Left upright: +X is Up, -Y is Right
        val upright = calculator.calculate(imuWithUp(1.0, 0.0, 0.0, ts = 1000L), calib)
        assertEquals(0.0, upright.angleDeg, 0.1)
        assertEquals(LeanSide.NEUTRAL, upright.side)

        // Lean 20 deg RIGHT -> world Up tilts toward +Y_device
        calculator.reset()
        val rad = Math.toRadians(20.0)
        val rightLean = calculator.calculate(imuWithUp(cos(rad), sin(rad), 0.0, ts = 1020L), calib)
        assertEquals(LeanSide.RIGHT, rightLean.side)
        assertEquals(20.0, rightLean.angleDeg, 0.5)

        // Lean 20 deg LEFT -> world Up tilts toward -Y_device
        calculator.reset()
        val leftLean = calculator.calculate(imuWithUp(cos(rad), -sin(rad), 0.0, ts = 1040L), calib)
        assertEquals(LeanSide.LEFT, leftLean.side)
        assertEquals(20.0, leftLean.angleDeg, 0.5)
    }

    @Test
    fun testInvertSignFlipsLeftAndRight() {
        val inverted = CalibrationData(
            mountingOrientation = MountingOrientation.PORTRAIT,
            invertLeanSign = true
        )
        val rad = Math.toRadians(15.0)
        val res = calculator.calculate(imuWithUp(sin(rad), cos(rad), 0.0, ts = 1000L), inverted)
        assertEquals(LeanSide.RIGHT, res.side)
        assertEquals(15.0, res.angleDeg, 0.5)
    }

    @Test
    fun testCalibrationSubtractsCrookedMountAndBackwardTilt() {
        // Phone mounted tilted 40 deg backward AND rotated 8 deg left-crooked when bike is upright
        val crookedSamples = (1..15).map { idx ->
            imuWithUp(0.11, 0.63, 0.77, ts = 1000L + idx * 20L)
        }
        val buildResult = calculator.buildCalibration(
            samples = crookedSamples,
            mountingOrientation = MountingOrientation.PORTRAIT,
            invertLeanSign = false
        )
        assertTrue(buildResult is LeanAngleCalculator.CalibrationBuildResult.Success)
        val calib = (buildResult as LeanAngleCalculator.CalibrationBuildResult.Success).calibration

        // At that exact crooked upright mount position, lean must now read 0.0 deg NEUTRAL!
        val uprightAfterCalib = calculator.calculate(imuWithUp(0.11, 0.63, 0.77, ts = 2000L), calib)
        assertEquals(0.0, uprightAfterCalib.angleDeg, 0.2)
        assertEquals(LeanSide.NEUTRAL, uprightAfterCalib.side)
    }

    @Test
    fun testCalibrationRejectsMovingMotorcycle() {
        val shakySamples = (1..12).map { idx ->
            val shake = if (idx % 2 == 0) 2.5f else -2.5f
            ImuSample(
                timestampMs = 1000L + idx * 20L,
                accelX = shake,
                accelY = 9.8f,
                accelZ = 0f,
                gyroX = 0f,
                gyroY = 0f,
                gyroZ = 0f,
                upX = 0f,
                upY = 1f,
                upZ = 0f,
                hasRotationVector = true,
                hasGyroscope = true
            )
        }
        val result = calculator.buildCalibration(shakySamples, MountingOrientation.AUTO, false)
        assertTrue(result is LeanAngleCalculator.CalibrationBuildResult.Failure)
    }

    @Test
    fun testFilteringSmoothsStepChangeWithoutLag() {
        val calib = CalibrationData(mountingOrientation = MountingOrientation.PORTRAIT)
        calculator.calculate(imuWithUp(0.0, 1.0, 0.0, ts = 1000L), calib)

        // Step jump to 30 deg right
        val rad = Math.toRadians(30.0)
        val step1 = calculator.calculate(imuWithUp(-sin(rad), cos(rad), 0.0, ts = 1020L), calib)
        assertTrue("First sample after step should move substantially toward 30 deg", step1.angleDeg in 15.0..28.0)

        var last = step1
        for (i in 2..10) {
            last = calculator.calculate(imuWithUp(-sin(rad), cos(rad), 0.0, ts = 1000L + i * 20L), calib)
        }
        assertEquals("After a few samples at 50Hz, filter should settle at ~30 deg", 30.0, last.angleDeg, 0.5)
    }

    @Test
    fun testInvalidNanSensorValuesHandledGracefully() {
        val calib = CalibrationData(mountingOrientation = MountingOrientation.PORTRAIT)
        val badSample = ImuSample(
            timestampMs = 1000L,
            accelX = Float.NaN,
            accelY = Float.NaN,
            accelZ = Float.NaN,
            gyroX = 0f,
            gyroY = 0f,
            gyroZ = 0f,
            upX = Float.NaN,
            upY = Float.NaN,
            upZ = Float.NaN
        )
        val res = calculator.calculate(badSample, calib)
        assertEquals(LeanQuality.UNAVAILABLE, res.quality)
        assertEquals(0.0, res.angleDeg, 0.001)
    }
}
