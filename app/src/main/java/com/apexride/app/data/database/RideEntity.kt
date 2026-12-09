package com.apexride.app.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.apexride.app.domain.models.Ride
import com.apexride.app.domain.models.RideStatus

@Entity(tableName = "rides")
data class RideEntity(
    @PrimaryKey(autoGenerate = true)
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
    val status: String = RideStatus.RECORDING.name
) {
    fun toDomain(): Ride {
        return Ride(
            id = id,
            name = name,
            startTime = startTime,
            endTime = endTime,
            durationMs = durationMs,
            distanceMeters = distanceMeters,
            topSpeedMps = topSpeedMps,
            averageSpeedMps = averageSpeedMps,
            maxLeanLeftDeg = maxLeanLeftDeg,
            maxLeanRightDeg = maxLeanRightDeg,
            leanEstimatorVersion = leanEstimatorVersion,
            dataQualitySummary = dataQualitySummary,
            status = try {
                RideStatus.valueOf(status)
            } catch (e: Exception) {
                RideStatus.COMPLETED
            }
        )
    }

    companion object {
        fun fromDomain(ride: Ride): RideEntity {
            return RideEntity(
                id = ride.id,
                name = ride.name,
                startTime = ride.startTime,
                endTime = ride.endTime,
                durationMs = ride.durationMs,
                distanceMeters = ride.distanceMeters,
                topSpeedMps = ride.topSpeedMps,
                averageSpeedMps = ride.averageSpeedMps,
                maxLeanLeftDeg = ride.maxLeanLeftDeg,
                maxLeanRightDeg = ride.maxLeanRightDeg,
                leanEstimatorVersion = ride.leanEstimatorVersion,
                dataQualitySummary = ride.dataQualitySummary,
                status = ride.status.name
            )
        }
    }
}
