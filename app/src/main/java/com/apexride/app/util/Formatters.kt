package com.apexride.app.util

import com.apexride.app.domain.models.LeanSide
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object Formatters {

    fun formatDuration(durationMs: Long): String {
        val safeMs = if (durationMs < 0) 0L else durationMs
        val hours = TimeUnit.MILLISECONDS.toHours(safeMs)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(safeMs) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(safeMs) % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatSpeed(mps: Double?, unit: SpeedUnit): String {
        if (mps == null || mps.isNaN() || mps < 0) return "--"
        val converted = unit.fromMps(mps)
        return String.format(Locale.US, "%.0f", converted)
    }

    fun formatDistance(meters: Double, unit: DistanceUnit): String {
        if (meters <= 0.0) return "0.00"
        val converted = unit.fromMeters(meters)
        return String.format(Locale.US, "%.2f", converted)
    }

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatShortDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDegrees(deg: Double?): String {
        if (deg == null || deg.isNaN() || deg < 0) return "--°"
        return String.format(Locale.US, "%.0f°", deg)
    }

    /**
     * Formats live lean angle with numeric decimal precision and directional label:
     * - Upright / Uninitialized fallback: 0.0°
     * - Left: 2.4° LEFT, 15.8° LEFT
     * - Right: 2.4° RIGHT, 15.8° RIGHT
     */
    fun formatLeanWithSide(deg: Double?, side: LeanSide): String {
        if (deg == null || deg.isNaN() || !deg.isFinite()) return "0.0°"
        val absDeg = abs(deg)
        if (absDeg < 0.6 || side == LeanSide.NEUTRAL) return "0.0°"
        val formatted = String.format(Locale.US, "%.1f", absDeg)
        return when (side) {
            LeanSide.LEFT -> "$formatted° LEFT"
            LeanSide.RIGHT -> "$formatted° RIGHT"
            LeanSide.NEUTRAL -> "0.0°"
        }
    }
}
