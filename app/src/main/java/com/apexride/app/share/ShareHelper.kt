package com.apexride.app.share

import android.content.Context
import android.content.Intent
import com.apexride.app.domain.models.Ride
import com.apexride.app.util.DistanceUnit
import com.apexride.app.util.Formatters
import com.apexride.app.util.SpeedUnit

object ShareHelper {

    /**
     * Generates a privacy-safe text summary for the Android share sheet.
     * Route coordinates and exact start/end locations are excluded by default.
     */
    fun shareRideSummary(
        context: Context,
        ride: Ride,
        speedUnit: SpeedUnit,
        distanceUnit: DistanceUnit
    ) {
        val durationStr = Formatters.formatDuration(ride.durationMs)
        val distanceStr = Formatters.formatDistance(ride.distanceMeters, distanceUnit) + " " + distanceUnit.label
        val topSpeedStr = Formatters.formatSpeed(ride.topSpeedMps, speedUnit) + " " + speedUnit.label
        val avgSpeedStr = Formatters.formatSpeed(ride.averageSpeedMps, speedUnit) + " " + speedUnit.label

        val leanSummary = if (ride.maxLeanLeftDeg != null || ride.maxLeanRightDeg != null) {
            val left = Formatters.formatDegrees(ride.maxLeanLeftDeg)
            val right = Formatters.formatDegrees(ride.maxLeanRightDeg)
            "\nLean Angles (Experimental): Left $left | Right $right\n*Lean values are experimental estimates."
        } else {
            ""
        }

        val shareText = """
            🏍️ ${ride.name}
            Date: ${Formatters.formatDateTime(ride.startTime)}
            Duration: $durationStr
            Distance: $distanceStr
            Top Speed: $topSpeedStr
            Average Speed: $avgSpeedStr$leanSummary

            Recorded with APEX RIDE · Offline Motorcycle Telemetry
        """.trimIndent()

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        val chooser = Intent.createChooser(sendIntent, "Share Ride Summary")
        context.startActivity(chooser)
    }
}
