package com.apexride.app.data.database

import com.apexride.app.domain.models.Ride
import com.apexride.app.domain.models.RideSample
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RideRepository(private val rideDao: RideDao) {

    val allRides: Flow<List<Ride>> = rideDao.getAllRides().map { entities ->
        entities.map { it.toDomain() }
    }

    val rideCount: Flow<Int> = rideDao.getRideCount()

    suspend fun getRideById(id: Long): Ride? {
        return rideDao.getRideById(id)?.toDomain()
    }

    suspend fun createRide(ride: Ride): Long {
        return rideDao.insertRide(RideEntity.fromDomain(ride))
    }

    suspend fun updateRide(ride: Ride) {
        rideDao.updateRide(RideEntity.fromDomain(ride))
    }

    suspend fun deleteRide(id: Long) {
        rideDao.deleteRide(id)
    }

    suspend fun deleteAllRides() {
        rideDao.deleteAllRides()
    }

    suspend fun renameRide(id: Long, newName: String) {
        rideDao.renameRide(id, newName)
    }

    suspend fun saveSample(sample: RideSample): Long {
        return rideDao.insertSample(RideSampleEntity.fromDomain(sample))
    }

    suspend fun saveSamples(samples: List<RideSample>) {
        rideDao.insertSamples(samples.map { RideSampleEntity.fromDomain(it) })
    }

    suspend fun getSamplesForRide(rideId: Long): List<RideSample> {
        return rideDao.getSamplesForRide(rideId).map { it.toDomain() }
    }

    fun observeSamplesForRide(rideId: Long): Flow<List<RideSample>> {
        return rideDao.observeSamplesForRide(rideId).map { list ->
            list.map { it.toDomain() }
        }
    }
}
