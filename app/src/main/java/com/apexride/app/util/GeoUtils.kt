package com.apexride.app.util

import kotlin.math.*

object GeoUtils {
    private const val EARTH_RADIUS_METERS = 6371000.0

    // Stricter quality threshold for distance accumulation
    const val MAX_VALID_ACCURACY_METERS = 25.0f

    // Maximum physically possible motorcycle speed (~288 km/h or 80 m/s)
    const val MAX_PHYSICAL_SPEED_MPS = 80.0

    // Stationary thresholds:
    // Speeds below 0.8 m/s (~2.88 km/h) are considered stationary/parked.
    const val STATIONARY_SPEED_THRESHOLD_MPS = 0.8

    // Minimum physical displacement required to advance the anchor point while moving
    const val MIN_DISPLACEMENT_METERS = 3.5

    /**
     * Calculates great-circle distance between two points using the Haversine formula.
     */
    fun calculateDistanceMeters(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)

        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2).pow(2) + cos(rLat1) * cos(rLat2) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_METERS * c
    }

    /**
     * Determines whether the motorcycle has physically moved between consecutive GPS points.
     * Prevents GPS drift and phantom distance accumulation while parked.
     *
     * @param segDist Distance in meters between the anchor point and the new sample.
     * @param dtSeconds Elapsed time in seconds.
     * @param speedMps Speed reported by GPS (if available).
     * @param accuracyMeters Horizontal accuracy of the GPS sample.
     * @return Pair<isMoving: Boolean, distanceToAdd: Double>
     */
    fun evaluateMovement(
        segDist: Double,
        dtSeconds: Double,
        speedMps: Double?,
        accuracyMeters: Float?
    ): Pair<Boolean, Double> {
        // 1. Reject inaccurate samples
        if (accuracyMeters != null && accuracyMeters > MAX_VALID_ACCURACY_METERS) {
            return Pair(false, 0.0)
        }

        // 2. Reject sub-second duplicates
        if (dtSeconds < 0.2) {
            return Pair(false, 0.0)
        }

        val calculatedSpeedMps = segDist / dtSeconds

        // 3. Reject impossible speed jumps (e.g. GPS multipath glitch > 80 m/s or sudden 100m teleport)
        if (calculatedSpeedMps > MAX_PHYSICAL_SPEED_MPS || segDist > 120.0) {
            return Pair(false, 0.0)
        }

        val effectiveSpeed = speedMps ?: calculatedSpeedMps

        // 4. Movement Threshold Detection
        // If speed is below stationary threshold AND displacement is within the GPS drift radius:
        // The motorcycle is parked/stationary. Do NOT accumulate distance!
        val dynamicThreshold = max(MIN_DISPLACEMENT_METERS, (accuracyMeters ?: 10f) * 0.4)
        val isMoving = (effectiveSpeed >= STATIONARY_SPEED_THRESHOLD_MPS && segDist >= dynamicThreshold)
                || (segDist >= 8.0 && calculatedSpeedMps in STATIONARY_SPEED_THRESHOLD_MPS..MAX_PHYSICAL_SPEED_MPS)

        return if (isMoving) {
            Pair(true, segDist)
        } else {
            Pair(false, 0.0)
        }
    }

    /**
     * Rejects GPS jumps and noisy points for sample storage plausibility.
     */
    fun isSamplePlausible(
        prevLat: Double?, prevLon: Double?, prevTimeMs: Long?,
        newLat: Double, newLon: Double, newTimeMs: Long,
        accuracyMeters: Float?
    ): Boolean {
        if (accuracyMeters != null && accuracyMeters > MAX_VALID_ACCURACY_METERS) {
            return false
        }
        if (prevLat == null || prevLon == null || prevTimeMs == null) {
            return true
        }

        val dtSeconds = (newTimeMs - prevTimeMs) / 1000.0
        if (dtSeconds <= 0.1) {
            return false
        }

        val dist = calculateDistanceMeters(prevLat, prevLon, newLat, newLon)
        val speedMps = dist / dtSeconds
        return speedMps <= MAX_PHYSICAL_SPEED_MPS
    }
}
