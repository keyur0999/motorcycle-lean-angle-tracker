package com.apexride.app.domain.models

enum class MountingOrientation(val label: String) {
    AUTO("Auto-Detect"),
    PORTRAIT("Portrait (Upright)"),
    LANDSCAPE_LEFT("Landscape (Top Left)"),
    LANDSCAPE_RIGHT("Landscape (Top Right)")
}

data class CalibrationData(
    val pitchOffsetDeg: Float = 0f,
    val rollOffsetDeg: Float = 0f,
    val yawOffsetDeg: Float = 0f,
    val refUpX: Float = 0f,
    val refUpY: Float = 1f,
    val refUpZ: Float = 0f,
    val refRightX: Float = 1f,
    val refRightY: Float = 0f,
    val refRightZ: Float = 0f,
    val mountingOrientation: MountingOrientation = MountingOrientation.AUTO,
    val invertLeanSign: Boolean = false,
    val isCalibrated: Boolean = false,
    val lastCalibratedTimestamp: Long = 0L
)
