package com.apexride.app.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RideDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRide(ride: RideEntity): Long

    @Update
    suspend fun updateRide(ride: RideEntity)

    @Query("SELECT * FROM rides ORDER BY startTime DESC")
    fun getAllRides(): Flow<List<RideEntity>>

    @Query("SELECT * FROM rides WHERE id = :id LIMIT 1")
    suspend fun getRideById(id: Long): RideEntity?

    @Query("DELETE FROM rides WHERE id = :id")
    suspend fun deleteRide(id: Long)

    @Query("DELETE FROM rides")
    suspend fun deleteAllRides()

    @Query("UPDATE rides SET name = :name WHERE id = :id")
    suspend fun renameRide(id: Long, name: String)

    // Samples
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSample(sample: RideSampleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSamples(samples: List<RideSampleEntity>)

    @Query("SELECT * FROM ride_samples WHERE rideId = :rideId ORDER BY timestamp ASC")
    suspend fun getSamplesForRide(rideId: Long): List<RideSampleEntity>

    @Query("SELECT * FROM ride_samples WHERE rideId = :rideId ORDER BY timestamp ASC")
    fun observeSamplesForRide(rideId: Long): Flow<List<RideSampleEntity>>

    @Query("SELECT COUNT(*) FROM rides")
    fun getRideCount(): Flow<Int>
}
