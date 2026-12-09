package com.apexride.app.domain.models

data class RideSample(
    val id: Long = 0,
    val rideId: Long,
    val timestamp: Long,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val speedMps: Double? = null,
    val locationAccuracyMeters: Float? = null,
    val bearingDegrees: Float? = null,
    val leanEstimateDegrees: Double? = null,
    val leanQualityState: String = "UNAVAILABLE"
)
