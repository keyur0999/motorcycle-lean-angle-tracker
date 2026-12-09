package com.apexride.app

import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide
import com.apexride.app.domain.telemetry.ImuSample
import com.apexride.app.domain.telemetry.LocationSample
import com.apexride.app.domain.telemetry.SteadyStateLeanEstimator
import org.junit.Assert.*
import org.junit.Test

class SteadyStateLeanEstimatorTest {

    private val estimator = SteadyStateLeanEstimator()
    private val neutralCalibration = CalibrationData(isCalibrated = true)

    @Test
    fun testGatingWhenLocationOrImuIsNull() {
        val result = estimator.estimate(null, null, neutralCalibration)
        assertEquals(LeanQuality.UNAVAILABLE, result.quality)
        assertNull(result.angleDegrees)
    }

    @Test
    fun testGatingWhenSpeedIsTooLow() {
        // Speed = 2.0 m/s (< 5 m/s threshold)
        val now = System.currentTimeMillis()
        val imu = ImuSample(now, 0f, 0f, 9.8f, 0f, 0f, 0.2f)
        val loc = LocationSample(now, 37.77, -122.41, speedMps = 2.0, accuracyMeters = 5f, bearingDeg = 0f)

        val result = estimator.estimate(imu, loc, neutralCalibration)
        assertEquals(LeanQuality.LOW_CONFIDENCE, result.quality)
        assertNull(result.angleDegrees)
    }

    @Test
    fun testValidSteadyStateCornering() {
        val now = System.currentTimeMillis()
        // Speed = 15 m/s (~54 km/h), yaw rate = 0.25 rad/s right turn
        val imu = ImuSample(now, 0f, 0f, 9.8f, 0f, 0f, 0.25f)
        val loc = LocationSample(now, 37.77, -122.41, speedMps = 15.0, accuracyMeters = 5f, bearingDeg = 90f)

        val result = estimator.estimate(imu, loc, neutralCalibration)
        assertEquals(LeanQuality.VALID, result.quality)
        assertNotNull(result.angleDegrees)
        assertEquals(LeanSide.RIGHT, result.side)
        // theta = atan(15 * 0.25 / 9.81) = atan(0.382) ~ 20.9 degrees
        assertTrue("Lean angle should be approx 20-22 deg", result.angleDegrees!! in 19.0..23.0)
    }

    @Test
    fun testStraightLineReturnsNeutral() {
        val now = System.currentTimeMillis()
        // Yaw rate ~0
        val imu = ImuSample(now, 0f, 0f, 9.8f, 0f, 0f, 0.01f)
        val loc = LocationSample(now, 37.77, -122.41, speedMps = 20.0, accuracyMeters = 5f, bearingDeg = 0f)

        val result = estimator.estimate(imu, loc, neutralCalibration)
        assertEquals(LeanQuality.VALID, result.quality)
        assertEquals(0.0, result.angleDegrees!!, 0.01)
        assertEquals(LeanSide.NEUTRAL, result.side)
    }
}
