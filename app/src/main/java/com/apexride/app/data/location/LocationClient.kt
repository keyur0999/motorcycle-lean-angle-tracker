package com.apexride.app.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import com.apexride.app.domain.telemetry.LocationSample
import com.apexride.app.util.GeoUtils
import com.google.android.gms.location.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

interface LocationClient {
    fun getLocationUpdates(intervalMs: Long = 1000L): Flow<LocationSample>
}

class DefaultLocationClient(
    private val context: Context
) : LocationClient {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    override fun getLocationUpdates(intervalMs: Long): Flow<LocationSample> = callbackFlow {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

        var lastLat: Double? = null
        var lastLon: Double? = null
        var lastElapsedRealtime: Long = 0L

        // Continuous high-accuracy GPS requests: distance set to 0.0f so updates continue while stationary!
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .setMinUpdateDistanceMeters(0.0f) // Crucial fix: do not block updates when stationary
            .setWaitForAccurateLocation(false)
            .build()

        fun processLocation(location: Location) {
            val nowElapsed = SystemClock.elapsedRealtime()
            var speedMps = if (location.hasSpeed() && location.speed >= 0f) {
                location.speed.toDouble()
            } else {
                0.0
            }

            // Fallback speed calculation if hardware does not provide speed
            if (speedMps <= 0.0 && lastLat != null && lastLon != null && lastElapsedRealtime > 0) {
                val dtSec = (nowElapsed - lastElapsedRealtime) / 1000.0
                if (dtSec in 0.5..5.0) {
                    val dist = GeoUtils.calculateDistanceMeters(lastLat!!, lastLon!!, location.latitude, location.longitude)
                    val calculatedSpeed = dist / dtSec
                    if (calculatedSpeed in 0.5..GeoUtils.MAX_PHYSICAL_SPEED_MPS) {
                        speedMps = calculatedSpeed
                    }
                }
            }

            lastLat = location.latitude
            lastLon = location.longitude
            lastElapsedRealtime = nowElapsed

            val sample = LocationSample(
                timestampMs = location.time,
                latitude = location.latitude,
                longitude = location.longitude,
                speedMps = speedMps,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else 25f,
                bearingDeg = if (location.hasBearing()) location.bearing else 0f
            )
            trySend(sample)
        }

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                super.onLocationResult(result)
                result.lastLocation?.let { processLocation(it) }
            }
        }

        // Native Android LocationListener fallback
        val nativeListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                processLocation(location)
            }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        try {
            fusedClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )

            // Register native GPS provider as well to ensure rock-solid satellite updates
            locationManager?.let { mgr ->
                if (mgr.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    mgr.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        intervalMs,
                        0.0f,
                        nativeListener,
                        Looper.getMainLooper()
                    )
                }
            }
        } catch (e: SecurityException) {
            close(e)
        } catch (e: Exception) {
            // Log/ignore
        }

        awaitClose {
            try {
                fusedClient.removeLocationUpdates(locationCallback)
                locationManager?.removeUpdates(nativeListener)
            } catch (e: Exception) {}
        }
    }
}
