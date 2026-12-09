package com.apexride.app

import com.apexride.app.domain.models.RideRecordingState
import com.apexride.app.domain.ride.RideStateMachine
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class RideStateMachineTest {

    private lateinit var stateMachine: RideStateMachine

    @Before
    fun setUp() {
        stateMachine = RideStateMachine()
    }

    @Test
    fun testInitialStateIsIdle() {
        assertEquals(RideRecordingState.IDLE, stateMachine.state)
        assertEquals(0L, stateMachine.getActiveDurationMs())
    }

    @Test
    fun testStartRideTransition() {
        val started = stateMachine.startRide(rideId = 1L, timestampMs = 1000L)
        assertTrue("Ride start should succeed from IDLE", started)
        assertEquals(RideRecordingState.RECORDING, stateMachine.state)
        assertEquals(1L, stateMachine.rideId)

        // Duration after 5 seconds
        assertEquals(5000L, stateMachine.getActiveDurationMs(currentTimestampMs = 6000L))
    }

    @Test
    fun testCannotStartWhileAlreadyRecording() {
        stateMachine.startRide(rideId = 1L, timestampMs = 1000L)
        val secondStart = stateMachine.startRide(rideId = 2L, timestampMs = 2000L)
        assertFalse("Second start should be rejected", secondStart)
        assertEquals(1L, stateMachine.rideId)
    }

    @Test
    fun testPauseAndResumeDurationAccounting() {
        stateMachine.startRide(rideId = 1L, timestampMs = 1000L)

        // Ride for 10 seconds: 1000 -> 11000
        val paused = stateMachine.pauseRide(timestampMs = 11000L)
        assertTrue("Pause should succeed while RECORDING", paused)
        assertEquals(RideRecordingState.PAUSED, stateMachine.state)

        // While paused for 5 seconds (timestamp 16000), duration remains 10000ms
        assertEquals(10000L, stateMachine.getActiveDurationMs(currentTimestampMs = 16000L))

        // Resume at 16000
        val resumed = stateMachine.resumeRide(timestampMs = 16000L)
        assertTrue("Resume should succeed while PAUSED", resumed)
        assertEquals(RideRecordingState.RECORDING, stateMachine.state)

        // Ride for another 4 seconds (timestamp 20000): total active = 10s + 4s = 14s
        assertEquals(14000L, stateMachine.getActiveDurationMs(currentTimestampMs = 20000L))
    }

    @Test
    fun testStopRideTransitionsToCompleted() {
        stateMachine.startRide(rideId = 1L, timestampMs = 1000L)
        val stopped = stateMachine.stopRide(timestampMs = 6000L)
        assertTrue("Stop should succeed while RECORDING", stopped)
        assertEquals(RideRecordingState.COMPLETED, stateMachine.state)
        assertEquals(5000L, stateMachine.getActiveDurationMs())
    }
}
