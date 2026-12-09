package com.apexride.app.data.bluetooth

import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

data class Esp32LeanPacket(
    val rawAngleDeg: Double,
    val calibratedAngleDeg: Double,
    val side: LeanSide,
    val quality: LeanQuality,
    val timestampMs: Long,
    val isEsp32Live: Boolean
)

class Esp32DataParser {

    private var filterAngle: Double = 0.0
    private var lastTimestampMs: Long = 0L

    companion object {
        private const val ALPHA = 0.94 // Complementary filter weight (94% gyro, 6% accel)
        private const val NEUTRAL_DEADBAND_DEG = 0.6
        private const val MAX_VALID_LEAN_DEG = 65.0
    }

    /**
     * Parses an incoming line from the ESP32 MPU6050 stream.
     * Supports:
     * 1. Prefix: "LEAN: -25.4", "ROLL: 32.1", "L25", "R32"
     * 2. Raw 6-axis CSV: "ax, ay, az, gx, gy, gz"
     * 3. Angle CSV / Single Float: "-24.5"
     * 4. JSON: {"lean": -24.5} or {"roll": 30.2}
     */
    fun parseLine(
        line: String,
        zeroOffsetDeg: Double = 0.0,
        invertAxis: Boolean = false
    ): Esp32LeanPacket? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null

        val now = System.currentTimeMillis()
        var extractedAngle: Double? = null

        try {
            // Case 1: L / R prefix e.g. "L25.4" or "R32.0"
            if (trimmed.startsWith("L", ignoreCase = true) && trimmed.length > 1) {
                trimmed.substring(1).trim().toDoubleOrNull()?.let {
                    extractedAngle = -abs(it)
                }
            } else if (trimmed.startsWith("R", ignoreCase = true) && trimmed.length > 1) {
                trimmed.substring(1).trim().toDoubleOrNull()?.let {
                    extractedAngle = abs(it)
                }
            }

            // Case 2: Label Prefix e.g. "LEAN: -25.4", "ROLL: 32.1", "ANGLE: 15.0"
            if (extractedAngle == null && (trimmed.contains("LEAN", ignoreCase = true)
                        || trimmed.contains("ROLL", ignoreCase = true)
                        || trimmed.contains("ANGLE", ignoreCase = true))) {
                val valuePart = trimmed.substringAfter(":").trim().substringBefore(",").substringBefore("}")
                extractedAngle = valuePart.toDoubleOrNull()
            }

            // Case 3: JSON e.g. {"lean": -25.4} or {"roll": 15.2}
            if (extractedAngle == null && trimmed.startsWith("{") && trimmed.endsWith("}")) {
                val leanRegex = Regex(""""(?:lean|roll|angle)"\s*:\s*(-?[\d.]+)""", RegexOption.IGNORE_CASE)
                val match = leanRegex.find(trimmed)
                if (match != null) {
                    extractedAngle = match.groupValues[1].toDoubleOrNull()
                }
            }

            // Case 4: Raw 6-axis CSV: "ax,ay,az,gx,gy,gz" or simple comma separated numbers
            if (extractedAngle == null && trimmed.contains(",")) {
                val parts = trimmed.split(",").mapNotNull { it.trim().toDoubleOrNull() }
                if (parts.size >= 6) {
                    val ax = parts[0]
                    val ay = parts[1]
                    val az = parts[2]
                    val gx = parts[3] // deg/sec

                    val norm = sqrt(ax * ax + ay * ay + az * az)
                    val accelRoll = if (norm > 0.1) {
                        Math.toDegrees(atan2(ay, sqrt(ax * ax + az * az)))
                    } else {
                        filterAngle
                    }

                    val dt = if (lastTimestampMs > 0) (now - lastTimestampMs) / 1000.0 else 0.05
                    lastTimestampMs = now

                    // Complementary filter
                    val safeDt = dt.coerceIn(0.001, 0.5)
                    filterAngle = ALPHA * (filterAngle + gx * safeDt) + (1.0 - ALPHA) * accelRoll
                    extractedAngle = filterAngle
                } else if (parts.isNotEmpty()) {
                    extractedAngle = parts[0]
                }
            }

            // Case 5: Single bare number: "-24.5"
            if (extractedAngle == null) {
                extractedAngle = trimmed.toDoubleOrNull()
            }

        } catch (e: Exception) {
            return null
        }

        if (extractedAngle == null || extractedAngle!!.isNaN() || extractedAngle!!.isInfinite()) {
            return null
        }

        // Apply axis inversion first, then subtract tare offset in the oriented frame
        var netAngle = if (invertAxis) -extractedAngle!! else extractedAngle!!
        netAngle -= zeroOffsetDeg

        // Physical clamp
        val absAngle = abs(netAngle).coerceIn(0.0, MAX_VALID_LEAN_DEG)

        val side = when {
            netAngle < -NEUTRAL_DEADBAND_DEG -> LeanSide.LEFT
            netAngle > NEUTRAL_DEADBAND_DEG -> LeanSide.RIGHT
            else -> LeanSide.NEUTRAL
        }

        return Esp32LeanPacket(
            rawAngleDeg = extractedAngle!!,
            calibratedAngleDeg = absAngle,
            side = side,
            quality = LeanQuality.VALID,
            timestampMs = now,
            isEsp32Live = true
        )
    }

    fun resetFilter() {
        filterAngle = 0.0
        lastTimestampMs = 0L
    }
}
