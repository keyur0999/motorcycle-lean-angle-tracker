package com.apexride.app

import com.apexride.app.data.sensors.ImuDataSource
import com.apexride.app.data.sensors.SensorAvailability
import com.apexride.app.domain.models.CalibrationData
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide
import com.apexride.app.domain.models.MountingOrientation
import com.apexride.app.domain.telemetry.ImuSample
import com.apexride.app.domain.telemetry.LeanSource
import com.apexride.app.domain.telemetry.LiveLeanRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class LiveLeanRepositoryTest {

    private class FakeImuDataSource(
        private val supported: Boolean = true
    ) : ImuDataSource {
        val samples = MutableSharedFlow<ImuSample>(extraBufferCapacity = 16)
        var activeRegistrations = 0
        var totalRegistrations = 0

        override fun checkAvailability(): SensorAvailability {
            return if (supported) {
                SensorAvailability(
                    hasAccelerometer = true,
                    hasGyroscope = true,
                    hasRotationVector = true,
                    hasGameRotationVector = true
                )
            } else {
                SensorAvailability(false, false, false, false)
            }
        }

        override fun observeImuSamples(): Flow<ImuSample> {
            return samples
                .onStart {
                    activeRegistrations++
                    totalRegistrations++
                }
                .onCompletion {
                    activeRegistrations--
                }
        }
    }

    @Test
    fun testDefaultValueBeforeInitializationIsZeroAndMarkedFallback() = runBlocking {
        val fakeSource = FakeImuDataSource(supported = true)
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val repo = LiveLeanRepository(
            sensorCollector = fakeSource,
            calibrationFlow = MutableStateFlow(CalibrationData(mountingOrientation = MountingOrientation.PORTRAIT)),
            externalScope = scope
        )

        val initial = repo.leanState.value
        assertEquals(0.0, initial.angleDeg, 0.001)
        assertEquals(LeanSide.NEUTRAL, initial.side)
        assertFalse("Before first reading, isInitialized must be false", initial.isInitialized)
        assertEquals(LeanSource.FALLBACK_DEFAULT, initial.source)
        scope.cancel()
    }

    @Test
    fun testLiveUpdatesWithoutRideAndSurvivesRideStartStopAndNavigation() = runBlocking {
        val fakeSource = FakeImuDataSource(supported = true)
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val repo = LiveLeanRepository(
            sensorCollector = fakeSource,
            calibrationFlow = MutableStateFlow(CalibrationData(mountingOrientation = MountingOrientation.PORTRAIT)),
            externalScope = scope
        )

        // 1. Dashboard becomes visible (no ride started!)
        repo.acquire()
        delay(50)
        assertEquals(1, fakeSource.activeRegistrations)

        // Tilt 20 deg left while NOT recording
        val radLeft = Math.toRadians(20.0)
        fakeSource.samples.tryEmit(
            ImuSample(
                timestampMs = 1000L,
                accelX = 3f, accelY = 9f, accelZ = 0f,
                gyroX = 0f, gyroY = 0f, gyroZ = 0f,
                upX = sin(radLeft).toFloat(),
                upY = cos(radLeft).toFloat(),
                upZ = 0f,
                hasRotationVector = true,
                hasGyroscope = true
            )
        )
        delay(50)
        assertTrue(repo.leanState.value.isInitialized)
        assertEquals(LeanSide.LEFT, repo.leanState.value.side)
        assertEquals(20.0, repo.leanState.value.angleDeg, 0.5)

        // 2. Ride starts (RecordingService acquires too -> no duplicate listener!)
        repo.acquire()
        delay(30)
        assertEquals("Should NOT create duplicate listener", 1, fakeSource.activeRegistrations)
        assertEquals(1, fakeSource.totalRegistrations)

        // 3. Ride stops (RecordingService releases) -> Dashboard still visible -> sensor MUST stay active!
        repo.release()
        delay(30)
        assertEquals("Sensor must remain active after ride stop while dashboard is open", 1, fakeSource.activeRegistrations)

        val radRight = Math.toRadians(15.0)
        repeat(4) { i ->
            fakeSource.samples.tryEmit(
                ImuSample(
                    timestampMs = 1100L + i * 20L,
                    accelX = -2.5f, accelY = 9.4f, accelZ = 0f,
                    gyroX = 0f, gyroY = 0f, gyroZ = 0f,
                    upX = (-sin(radRight)).toFloat(),
                    upY = cos(radRight).toFloat(),
                    upZ = 0f,
                    hasRotationVector = true,
                    hasGyroscope = true
                )
            )
            delay(15)
        }
        delay(50)
        assertEquals(LeanSide.RIGHT, repo.leanState.value.side)
        assertTrue(repo.leanState.value.angleDeg > 10.0)

        // 4. Navigate away / background -> all consumers release -> sensor unregisters cleanly!
        repo.release()
        delay(50)
        assertEquals(0, fakeSource.activeRegistrations)

        // 5. Navigate back to Dashboard -> sensor re-registers seamlessly!
        repo.acquire()
        delay(50)
        assertEquals(1, fakeSource.activeRegistrations)
        assertEquals(2, fakeSource.totalRegistrations)

        repo.release()
        scope.cancel()
    }

    @Test
    fun testUnsupportedSensorsHandledGracefully() = runBlocking {
        val fakeSource = FakeImuDataSource(supported = false)
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val repo = LiveLeanRepository(
            sensorCollector = fakeSource,
            calibrationFlow = MutableStateFlow(CalibrationData()),
            externalScope = scope
        )

        repo.acquire()
        delay(30)
        val state = repo.leanState.value
        assertFalse(state.isSensorSupported)
        assertEquals(LeanQuality.UNAVAILABLE, state.quality)
        assertEquals(0.0, state.angleDeg, 0.001)
        assertEquals(0, fakeSource.activeRegistrations)
        scope.cancel()
    }
}
