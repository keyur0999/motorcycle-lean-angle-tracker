package com.apexride.app.domain.models

enum class LeanSide {
    LEFT,
    RIGHT,
    NEUTRAL
}

enum class LeanQuality {
    UNAVAILABLE,
    CALIBRATING,
    LOW_CONFIDENCE,
    VALID
}

data class TelemetryState(
    val currentSpeedMps: Double? = null,
    val accuracyMeters: Float? = null,
    val isGpsStale: Boolean = true,
    val gpsStatus: GpsStatus = GpsStatus.GPS_SEARCHING,
    val currentLeanDeg: Double? = null,
    val leanSide: LeanSide = LeanSide.NEUTRAL,
    val leanQuality: LeanQuality = LeanQuality.UNAVAILABLE,
    val leanEstimatorVersion: String = "ESP32-MPU6050-v1",
    val maxLeftLeanDeg: Double? = null,
    val maxRightLeanDeg: Double? = null,
    val distanceMeters: Double = 0.0,
    val topSpeedMps: Double? = null,
    val activeDurationMs: Long = 0L,
    val recordingState: RideRecordingState = RideRecordingState.IDLE,
    val esp32Status: Esp32ConnectionStatus = Esp32ConnectionStatus.DISCONNECTED,
    val esp32DeviceName: String? = null
)
