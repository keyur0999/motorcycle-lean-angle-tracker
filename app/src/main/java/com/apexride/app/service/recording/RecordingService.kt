package com.apexride.app.service.recording

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.apexride.app.ApexRideApp
import com.apexride.app.MainActivity
import com.apexride.app.R
import com.apexride.app.data.bluetooth.Esp32BluetoothManager
import com.apexride.app.data.database.ApexRideDatabase
import com.apexride.app.data.database.RideRepository
import com.apexride.app.data.location.DefaultLocationClient
import com.apexride.app.data.preferences.PreferenceManager
import com.apexride.app.domain.models.*
import com.apexride.app.domain.ride.RideStateMachine
import com.apexride.app.domain.telemetry.LiveLeanRepository
import com.apexride.app.domain.telemetry.LocationSample
import com.apexride.app.util.DistanceUnit
import com.apexride.app.util.Formatters
import com.apexride.app.util.GeoUtils
import com.apexride.app.util.SpeedUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class RecordingService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private lateinit var database: ApexRideDatabase
    private lateinit var repository: RideRepository
    private lateinit var preferenceManager: PreferenceManager
    private lateinit var locationClient: DefaultLocationClient
    private lateinit var liveLeanRepository: LiveLeanRepository
    private lateinit var esp32BluetoothManager: Esp32BluetoothManager

    private val stateMachine = RideStateMachine()

    private var currentRideId: Long = 0L

    // Anchor points for distance accumulation and stationary noise filter
    private var lastAnchorLat: Double? = null
    private var lastAnchorLon: Double? = null
    private var lastAnchorTimeMs: Long? = null

    private var accumulatedDistanceMeters: Double = 0.0
    private var topSpeedMps: Double = 0.0
    private var maxLeftLean: Double? = null
    private var maxRightLean: Double? = null

    private var currentSpeedUnit: SpeedUnit = SpeedUnit.KMH
    private var currentDistanceUnit: DistanceUnit = DistanceUnit.KILOMETERS

    private var latestLocation: LocationSample? = null
    private var lastLocationElapsedRealtime: Long = 0L

    private var locationJob: Job? = null
    private var leanAcquireActive: Boolean = false

    companion object {
        const val CHANNEL_ID = "apex_ride_recording_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.apexride.app.action.START"
        const val ACTION_PAUSE = "com.apexride.app.action.PAUSE"
        const val ACTION_RESUME = "com.apexride.app.action.RESUME"
        const val ACTION_STOP = "com.apexride.app.action.STOP"

        const val ACTION_CONNECT_ESP32 = "com.apexride.app.action.CONNECT_ESP32"
        const val ACTION_DISCONNECT_ESP32 = "com.apexride.app.action.DISCONNECT_ESP32"
        const val ACTION_TARE_ESP32 = "com.apexride.app.action.TARE_ESP32"

        private val _telemetryFlow = MutableStateFlow(TelemetryState())
        val telemetryFlow: StateFlow<TelemetryState> = _telemetryFlow.asStateFlow()

        @Volatile
        var instance: RecordingService? = null
            private set

        fun startService(context: Context) {
            val intent = Intent(context, RecordingService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pauseService(context: Context) {
            val intent = Intent(context, RecordingService::class.java).apply {
                action = ACTION_PAUSE
            }
            context.startService(intent)
        }

        fun resumeService(context: Context) {
            val intent = Intent(context, RecordingService::class.java).apply {
                action = ACTION_RESUME
            }
            context.startService(intent)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, RecordingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun connectEsp32(context: Context) {
            val intent = Intent(context, RecordingService::class.java).apply {
                action = ACTION_CONNECT_ESP32
            }
            context.startService(intent)
        }

        fun disconnectEsp32(context: Context) {
            val intent = Intent(context, RecordingService::class.java).apply {
                action = ACTION_DISCONNECT_ESP32
            }
            context.startService(intent)
        }

        fun tareEsp32(context: Context) {
            val intent = Intent(context, RecordingService::class.java).apply {
                action = ACTION_TARE_ESP32
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        val app = application as ApexRideApp
        database = ApexRideDatabase.getInstance(this)
        repository = RideRepository(database.rideDao())
        preferenceManager = app.preferenceManager
        locationClient = DefaultLocationClient(this)
        liveLeanRepository = app.liveLeanRepository
        esp32BluetoothManager = app.esp32BluetoothManager

        createNotificationChannel()

        serviceScope.launch {
            preferenceManager.speedUnitFlow.collect { unit ->
                currentSpeedUnit = unit
                currentDistanceUnit = if (unit == SpeedUnit.KMH) DistanceUnit.KILOMETERS else DistanceUnit.MILES
            }
        }

        serviceScope.launch {
            preferenceManager.esp32ZeroOffsetFlow.collect { offset ->
                esp32BluetoothManager.zeroOffsetDeg = offset.toDouble()
            }
        }

        serviceScope.launch {
            preferenceManager.esp32InvertAxisFlow.collect { invert ->
                esp32BluetoothManager.invertAxis = invert
            }
        }

        observeSharedLeanAndEsp32()
        startTimerLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart()
            ACTION_PAUSE -> handlePause()
            ACTION_RESUME -> handleResume()
            ACTION_STOP -> handleStop()
            ACTION_CONNECT_ESP32 -> {
                serviceScope.launch {
                    val savedAddress = preferenceManager.esp32AddressFlow.firstOrNull()
                    esp32BluetoothManager.connectToEsp32(savedAddress)
                }
            }
            ACTION_DISCONNECT_ESP32 -> {
                esp32BluetoothManager.disconnect()
            }
            ACTION_TARE_ESP32 -> {
                val newOffset = esp32BluetoothManager.tareZero()
                serviceScope.launch {
                    preferenceManager.saveEsp32ZeroOffset(newOffset.toFloat())
                }
            }
        }
        return START_STICKY
    }

    private fun handleStart() {
        if (stateMachine.state != RideRecordingState.IDLE) return

        // Reset ride-only statistics strictly for the new ride (never interrupts live lean sensor!)
        accumulatedDistanceMeters = 0.0
        topSpeedMps = 0.0
        maxLeftLean = null
        maxRightLean = null
        lastAnchorLat = null
        lastAnchorLon = null
        lastAnchorTimeMs = null
        latestLocation = null
        lastLocationElapsedRealtime = 0L

        if (!leanAcquireActive) {
            liveLeanRepository.acquire()
            leanAcquireActive = true
        }

        startForegroundWithNotification()

        serviceScope.launch {
            val initialRide = Ride(
                name = "Ride on " + Formatters.formatShortDate(System.currentTimeMillis()),
                startTime = System.currentTimeMillis(),
                durationMs = 0L,
                distanceMeters = 0.0,
                topSpeedMps = 0.0,
                averageSpeedMps = 0.0,
                maxLeanLeftDeg = null,
                maxLeanRightDeg = null,
                status = RideStatus.RECORDING
            )
            currentRideId = repository.createRide(initialRide)
            stateMachine.startRide(currentRideId)

            _telemetryFlow.update {
                it.copy(
                    distanceMeters = 0.0,
                    topSpeedMps = 0.0,
                    maxLeftLeanDeg = null,
                    maxRightLeanDeg = null,
                    activeDurationMs = 0L,
                    recordingState = RideRecordingState.RECORDING
                )
            }

            startLocationTracking()
        }
    }

    private fun handlePause() {
        if (stateMachine.pauseRide()) {
            updateNotification()
            serviceScope.launch {
                val current = repository.getRideById(currentRideId)
                if (current != null) {
                    repository.updateRide(current.copy(
                        durationMs = stateMachine.getActiveDurationMs(),
                        status = RideStatus.PAUSED
                    ))
                }
            }
        }
    }

    private fun handleResume() {
        if (stateMachine.resumeRide()) {
            updateNotification()
            serviceScope.launch {
                val current = repository.getRideById(currentRideId)
                if (current != null) {
                    repository.updateRide(current.copy(
                        status = RideStatus.RECORDING
                    ))
                }
            }
        }
    }

    private fun handleStop() {
        val finalDuration = stateMachine.getActiveDurationMs()
        stateMachine.stopRide()

        locationJob?.cancel()
        locationJob = null

        // Release service's hold on lean sensor; Dashboard's hold keeps live lean running if visible!
        if (leanAcquireActive) {
            liveLeanRepository.release()
            leanAcquireActive = false
        }

        serviceScope.launch {
            val current = repository.getRideById(currentRideId)
            if (current != null) {
                val finalDurationSec = finalDuration / 1000.0
                val avgSpeedMps = if (finalDurationSec > 0) accumulatedDistanceMeters / finalDurationSec else 0.0
                val finalTopSpeedMps = maxOf(topSpeedMps, avgSpeedMps)

                repository.updateRide(
                    current.copy(
                        endTime = System.currentTimeMillis(),
                        durationMs = finalDuration,
                        distanceMeters = accumulatedDistanceMeters,
                        topSpeedMps = finalTopSpeedMps,
                        averageSpeedMps = avgSpeedMps,
                        maxLeanLeftDeg = maxLeftLean,
                        maxLeanRightDeg = maxRightLean,
                        leanEstimatorVersion = liveLeanRepository.leanState.value.source.name,
                        status = RideStatus.COMPLETED
                    )
                )
            }

            stateMachine.reset()
            accumulatedDistanceMeters = 0.0
            topSpeedMps = 0.0
            maxLeftLean = null
            maxRightLean = null

            // Reset ride statistics only; preserve live lean sensor telemetry!
            _telemetryFlow.update {
                it.copy(
                    distanceMeters = 0.0,
                    topSpeedMps = 0.0,
                    maxLeftLeanDeg = null,
                    maxRightLeanDeg = null,
                    recordingState = RideRecordingState.IDLE,
                    activeDurationMs = 0L
                )
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun startLocationTracking() {
        locationJob?.cancel()
        locationJob = serviceScope.launch {
            locationClient.getLocationUpdates(intervalMs = 1000L).collect { sample ->
                if (stateMachine.state != RideRecordingState.RECORDING) return@collect

                latestLocation = sample
                lastLocationElapsedRealtime = SystemClock.elapsedRealtime()

                // Check physical movement vs GPS jitter
                if (lastAnchorLat == null || lastAnchorLon == null || lastAnchorTimeMs == null) {
                    if (sample.accuracyMeters <= GeoUtils.MAX_VALID_ACCURACY_METERS) {
                        lastAnchorLat = sample.latitude
                        lastAnchorLon = sample.longitude
                        lastAnchorTimeMs = sample.timestampMs
                    }
                } else {
                    val segDist = GeoUtils.calculateDistanceMeters(
                        lastAnchorLat!!, lastAnchorLon!!,
                        sample.latitude, sample.longitude
                    )
                    val dtSec = (sample.timestampMs - lastAnchorTimeMs!!) / 1000.0

                    val (isMoving, distToAdd) = GeoUtils.evaluateMovement(
                        segDist = segDist,
                        dtSeconds = dtSec,
                        speedMps = sample.speedMps,
                        accuracyMeters = sample.accuracyMeters
                    )

                    if (isMoving) {
                        accumulatedDistanceMeters += distToAdd
                        lastAnchorLat = sample.latitude
                        lastAnchorLon = sample.longitude
                        lastAnchorTimeMs = sample.timestampMs
                    }
                }

                // Top Speed Tracking (with spike rejection)
                if (sample.speedMps > topSpeedMps && sample.speedMps <= GeoUtils.MAX_PHYSICAL_SPEED_MPS) {
                    topSpeedMps = sample.speedMps
                }

                // Persist time-series sample with live lean angle
                val leanSnapshot = liveLeanRepository.leanState.value
                val recordedLean = if (leanSnapshot.isInitialized && leanSnapshot.quality != LeanQuality.UNAVAILABLE) {
                    leanSnapshot.angleDeg
                } else {
                    null
                }

                repository.saveSample(
                    RideSample(
                        rideId = currentRideId,
                        timestamp = sample.timestampMs,
                        latitude = sample.latitude,
                        longitude = sample.longitude,
                        speedMps = sample.speedMps,
                        locationAccuracyMeters = sample.accuracyMeters,
                        bearingDegrees = sample.bearingDeg,
                        leanEstimateDegrees = recordedLean,
                        leanQualityState = leanSnapshot.quality.name
                    )
                )

                updateNotification()
            }
        }
    }

    private fun observeSharedLeanAndEsp32() {
        serviceScope.launch {
            esp32BluetoothManager.connectionStatus.collect { status ->
                _telemetryFlow.update { it.copy(esp32Status = status) }
            }
        }

        serviceScope.launch {
            esp32BluetoothManager.connectedDeviceName.collect { name ->
                _telemetryFlow.update { it.copy(esp32DeviceName = name) }
            }
        }

        serviceScope.launch {
            liveLeanRepository.leanState.collect { lean ->
                if (stateMachine.state == RideRecordingState.RECORDING &&
                    lean.isInitialized &&
                    lean.quality != LeanQuality.UNAVAILABLE &&
                    lean.angleDeg in 1.0..85.0
                ) {
                    when (lean.side) {
                        LeanSide.LEFT -> {
                            maxLeftLean = if (maxLeftLean == null) lean.angleDeg else maxOf(maxLeftLean!!, lean.angleDeg)
                        }
                        LeanSide.RIGHT -> {
                            maxRightLean = if (maxRightLean == null) lean.angleDeg else maxOf(maxRightLean!!, lean.angleDeg)
                        }
                        LeanSide.NEUTRAL -> {}
                    }
                }

                _telemetryFlow.update { current ->
                    current.copy(
                        currentLeanDeg = lean.angleDeg,
                        leanSide = lean.side,
                        leanQuality = lean.quality,
                        leanEstimatorVersion = lean.source.name,
                        maxLeftLeanDeg = maxLeftLean,
                        maxRightLeanDeg = maxRightLean
                    )
                }
            }
        }
    }

    private fun startTimerLoop() {
        serviceScope.launch {
            while (isActive) {
                val nowElapsed = SystemClock.elapsedRealtime()
                val nowWall = System.currentTimeMillis()
                val duration = stateMachine.getActiveDurationMs(nowWall)

                val locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val isGpsEnabled = locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
                        || locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true

                val gpsStatus = when {
                    !isGpsEnabled -> GpsStatus.GPS_UNAVAILABLE
                    lastLocationElapsedRealtime == 0L || (nowElapsed - lastLocationElapsedRealtime) > 5000 -> GpsStatus.GPS_SEARCHING
                    (latestLocation?.accuracyMeters ?: 50f) > 20.0f -> GpsStatus.GPS_WEAK_SIGNAL
                    else -> GpsStatus.GPS_CONNECTED
                }

                val isGpsStale = gpsStatus != GpsStatus.GPS_CONNECTED && gpsStatus != GpsStatus.GPS_WEAK_SIGNAL

                _telemetryFlow.update {
                    it.copy(
                        activeDurationMs = duration,
                        currentSpeedMps = if (isGpsStale) null else latestLocation?.speedMps,
                        accuracyMeters = latestLocation?.accuracyMeters,
                        isGpsStale = isGpsStale,
                        gpsStatus = gpsStatus,
                        distanceMeters = accumulatedDistanceMeters,
                        topSpeedMps = topSpeedMps,
                        maxLeftLeanDeg = maxLeftLean,
                        maxRightLeanDeg = maxRightLean,
                        recordingState = stateMachine.state
                    )
                }
                delay(1000L)
            }
        }
    }

    private fun startForegroundWithNotification() {
        val notification = buildNotification("Recording ride...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification() {
        val statusText = when (stateMachine.state) {
            RideRecordingState.RECORDING -> "Recording active"
            RideRecordingState.PAUSED -> "Ride paused"
            else -> "Idle"
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(statusText))
    }

    private fun buildNotification(statusText: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val durationStr = Formatters.formatDuration(stateMachine.getActiveDurationMs())
        val distStr = Formatters.formatDistance(accumulatedDistanceMeters, currentDistanceUnit) + " " + currentDistanceUnit.label
        val speedStr = Formatters.formatSpeed(if (_telemetryFlow.value.isGpsStale) null else _telemetryFlow.value.currentSpeedMps, currentSpeedUnit) + " " + currentSpeedUnit.label

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("APEX RIDE · $statusText")
            .setContentText("$speedStr  |  $distStr  |  $durationStr")
            .setSmallIcon(R.drawable.ic_stat_recording)
            .setContentIntent(pendingIntent)
            .setOngoing(stateMachine.state == RideRecordingState.RECORDING)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_recording_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_recording_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        locationJob?.cancel()
        if (leanAcquireActive) {
            liveLeanRepository.release()
            leanAcquireActive = false
        }
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
