package com.apexride.app

import com.apexride.app.util.GeoUtils
import org.junit.Assert.*
import org.junit.Test

class GeoUtilsTest {

    @Test
    fun testHaversineDistanceBetweenKnownCoordinates() {
        // Paris (48.8566, 2.3522) to London (51.5074, -0.1278) ~343.5 km
        val distance = GeoUtils.calculateDistanceMeters(
            48.8566, 2.3522,
            51.5074, -0.1278
        )
        assertTrue("Distance should be approx 340-350 km", distance in 340000.0..350000.0)
    }

    @Test
    fun testZeroDistanceForIdenticalCoordinates() {
        val distance = GeoUtils.calculateDistanceMeters(
            37.7749, -122.4194,
            37.7749, -122.4194
        )
        assertEquals(0.0, distance, 0.001)
    }

    @Test
    fun testStationaryGpsDriftRejected() {
        // Motorcycle is parked. GPS reports 1.8 meters drift over 1.0 second with 0.2 m/s speed.
        val (isMoving, distToAdd) = GeoUtils.evaluateMovement(
            segDist = 1.8,
            dtSeconds = 1.0,
            speedMps = 0.2, // ~0.7 km/h, stationary GPS noise
            accuracyMeters = 8.0f
        )
        assertFalse("Stationary GPS drift should NOT be detected as movement", isMoving)
        assertEquals("Distance added while parked must be 0.00", 0.0, distToAdd, 0.001)
    }

    @Test
    fun testMovingMotorcycleAccumulatesDistance() {
        // Motorcycle traveling at 15 m/s (~54 km/h), moves 15 meters in 1 second.
        val (isMoving, distToAdd) = GeoUtils.evaluateMovement(
            segDist = 15.0,
            dtSeconds = 1.0,
            speedMps = 15.0,
            accuracyMeters = 5.0f
        )
        assertTrue("Moving motorcycle must be detected as moving", isMoving)
        assertEquals(15.0, distToAdd, 0.001)
    }

    @Test
    fun testSuddenGpsJumpTeleportRejected() {
        // Sudden 200m jump in 1 second (impossible 200 m/s jump)
        val (isMoving, distToAdd) = GeoUtils.evaluateMovement(
            segDist = 200.0,
            dtSeconds = 1.0,
            speedMps = 200.0,
            accuracyMeters = 5.0f
        )
        assertFalse("Impossible speed jump must be rejected", isMoving)
        assertEquals(0.0, distToAdd, 0.001)
    }

    @Test
    fun testPlausibilityFilterRejectsInaccurateSamples() {
        val isPlausible = GeoUtils.isSamplePlausible(
            prevLat = 37.7749, prevLon = -122.4194, prevTimeMs = 1000L,
            newLat = 37.7750, newLon = -122.4195, newTimeMs = 2000L,
            accuracyMeters = 45.0f // Exceeds threshold
        )
        assertFalse("Sample with 45m accuracy should be rejected", isPlausible)
    }
}
