package com.apexride.app.data.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.apexride.app.domain.models.RideSample

@Entity(
    tableName = "ride_samples",
    foreignKeys = [
        ForeignKey(
            entity = RideEntity::class,
            parentColumns = ["id"],
            childColumns = ["rideId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("rideId"),
        Index("timestamp")
    ]
)
data class RideSampleEntity(
    @PrimaryKey(autoGenerate = true)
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
) {
    fun toDomain(): RideSample {
        return RideSample(
            id = id,
            rideId = rideId,
            timestamp = timestamp,
            latitude = latitude,
            longitude = longitude,
            speedMps = speedMps,
            locationAccuracyMeters = locationAccuracyMeters,
            bearingDegrees = bearingDegrees,
            leanEstimateDegrees = leanEstimateDegrees,
            leanQualityState = leanQualityState
        )
    }

    companion object {
        fun fromDomain(sample: RideSample): RideSampleEntity {
            return RideSampleEntity(
                id = sample.id,
                rideId = sample.rideId,
                timestamp = sample.timestamp,
                latitude = sample.latitude,
                longitude = sample.longitude,
                speedMps = sample.speedMps,
                locationAccuracyMeters = sample.locationAccuracyMeters,
                bearingDegrees = sample.bearingDegrees,
                leanEstimateDegrees = sample.leanEstimateDegrees,
                leanQualityState = sample.leanQualityState
            )
        }
    }
}
