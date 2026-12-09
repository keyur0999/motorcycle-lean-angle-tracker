package com.apexride.app.domain.models

enum class RideStatus {
    RECORDING,
    PAUSED,
    COMPLETED
}

data class Ride(
    val id: Long = 0,
    val name: String,
    val startTime: Long,
    val endTime: Long? = null,
    val durationMs: Long = 0L,
    val distanceMeters: Double = 0.0,
    val topSpeedMps: Double? = null,
    val averageSpeedMps: Double? = null,
    val maxLeanLeftDeg: Double? = null,
    val maxLeanRightDeg: Double? = null,
    val leanEstimatorVersion: String? = null,
    val dataQualitySummary: String = "Normal",
    val status: RideStatus = RideStatus.RECORDING
)
