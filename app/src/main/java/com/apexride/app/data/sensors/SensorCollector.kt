package com.apexride.app.data.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.apexride.app.domain.telemetry.ImuSample
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.sqrt

data class SensorAvailability(
    val hasAccelerometer: Boolean,
    val hasGyroscope: Boolean,
    val hasRotationVector: Boolean,
    val hasGameRotationVector: Boolean = false
) {
    val isLeanSupported: Boolean
        get() = hasGameRotationVector || hasRotationVector || hasAccelerometer
}

interface ImuDataSource {
    fun checkAvailability(): SensorAvailability
    fun observeImuSamples(): Flow<ImuSample>
}

class SensorCollector(context: Context) : ImuDataSource {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val gameRotationVector: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
    private val rotationVector: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val gravitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)

    // Prefer GAME_ROTATION_VECTOR (gyro+accel without magnetometer interference near motorcycle metal/wiring)
    private val primaryOrientationSensor: Sensor? = gameRotationVector ?: rotationVector

    override fun checkAvailability(): SensorAvailability {
        return SensorAvailability(
            hasAccelerometer = accelerometer != null,
            hasGyroscope = gyroscope != null,
            hasRotationVector = rotationVector != null || gameRotationVector != null,
            hasGameRotationVector = gameRotationVector != null
        )
    }

    override fun observeImuSamples(): Flow<ImuSample> = callbackFlow {
        var lastAccelX = 0f
        var lastAccelY = 0f
        var lastAccelZ = 0f
        var hasAccelSample = false

        var lastGyroX = 0f
        var lastGyroY = 0f
        var lastGyroZ = 0f

        var upX: Float? = null
        var upY: Float? = null
        var upZ: Float? = null
        var rollDeg: Float? = null
        var pitchDeg: Float? = null
        var yawDeg: Float? = null
        var fromRotationVector = false

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        val useRotationSensor = primaryOrientationSensor != null
        val useGravityFallback = !useRotationSensor && gravitySensor != null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                val now = System.currentTimeMillis()
                var shouldEmit = false

                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        lastAccelX = event.values[0]
                        lastAccelY = event.values[1]
                        lastAccelZ = event.values[2]
                        hasAccelSample = true

                        if (!useRotationSensor && !useGravityFallback) {
                            val mag = sqrt(
                                lastAccelX * lastAccelX +
                                    lastAccelY * lastAccelY +
                                    lastAccelZ * lastAccelZ
                            )
                            if (mag > 0.5f) {
                                upX = lastAccelX / mag
                                upY = lastAccelY / mag
                                upZ = lastAccelZ / mag
                                fromRotationVector = false
                                shouldEmit = true
                            }
                        }
                    }
                    Sensor.TYPE_GRAVITY -> {
                        if (!useRotationSensor) {
                            val gx = event.values[0]
                            val gy = event.values[1]
                            val gz = event.values[2]
                            val mag = sqrt(gx * gx + gy * gy + gz * gz)
                            if (mag > 0.5f) {
                                upX = gx / mag
                                upY = gy / mag
                                upZ = gz / mag
                                fromRotationVector = false
                                shouldEmit = true
                            }
                        }
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        lastGyroX = event.values[0]
                        lastGyroY = event.values[1]
                        lastGyroZ = event.values[2]
                    }
                    Sensor.TYPE_GAME_ROTATION_VECTOR,
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        // Row 3 of rotationMatrix is world Up (+Z_world) expressed in device coordinates
                        upX = rotationMatrix[6]
                        upY = rotationMatrix[7]
                        upZ = rotationMatrix[8]
                        fromRotationVector = true

                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        yawDeg = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                        pitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
                        rollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
                        shouldEmit = true
                    }
                }

                if (shouldEmit) {
                    // Populate fallback accel vector from up vector if accel hasn't fired yet
                    val ax = if (hasAccelSample) lastAccelX else (upX ?: 0f) * SensorManager.GRAVITY_EARTH
                    val ay = if (hasAccelSample) lastAccelY else (upY ?: 1f) * SensorManager.GRAVITY_EARTH
                    val az = if (hasAccelSample) lastAccelZ else (upZ ?: 0f) * SensorManager.GRAVITY_EARTH

                    trySend(
                        ImuSample(
                            timestampMs = now,
                            accelX = ax,
                            accelY = ay,
                            accelZ = az,
                            gyroX = lastGyroX,
                            gyroY = lastGyroY,
                            gyroZ = lastGyroZ,
                            rollDeg = rollDeg,
                            pitchDeg = pitchDeg,
                            yawDeg = yawDeg,
                            upX = upX,
                            upY = upY,
                            upZ = upZ,
                            hasRotationVector = fromRotationVector,
                            hasGyroscope = gyroscope != null
                        )
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        // Register primary orientation sensor + accel (for stationary check) + gyro (for fusion/stationary check)
        primaryOrientationSensor?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
        }
        if (useGravityFallback) {
            gravitySensor?.let {
                sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
        accelerometer?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gyroscope?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
