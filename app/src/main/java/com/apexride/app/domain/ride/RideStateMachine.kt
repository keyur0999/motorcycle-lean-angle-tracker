package com.apexride.app.domain.ride

import com.apexride.app.domain.models.RideRecordingState

/**
 * Robust ride recorder state machine.
 * Derives active moving/recording duration strictly from timestamps, eliminating timer drift.
 */
class RideStateMachine {

    var state: RideRecordingState = RideRecordingState.IDLE
        private set

    var rideId: Long = 0L
        private set

    var startTimeMs: Long = 0L
        private set

    private var accumulatedDurationMs: Long = 0L
    private var lastResumeTimestampMs: Long = 0L

    fun startRide(rideId: Long, timestampMs: Long = System.currentTimeMillis()): Boolean {
        if (state != RideRecordingState.IDLE) return false

        this.rideId = rideId
        this.startTimeMs = timestampMs
        this.accumulatedDurationMs = 0L
        this.lastResumeTimestampMs = timestampMs
        this.state = RideRecordingState.RECORDING
        return true
    }

    fun pauseRide(timestampMs: Long = System.currentTimeMillis()): Boolean {
        if (state != RideRecordingState.RECORDING) return false

        accumulatedDurationMs += (timestampMs - lastResumeTimestampMs).coerceAtLeast(0L)
        state = RideRecordingState.PAUSED
        return true
    }

    fun resumeRide(timestampMs: Long = System.currentTimeMillis()): Boolean {
        if (state != RideRecordingState.PAUSED) return false

        lastResumeTimestampMs = timestampMs
        state = RideRecordingState.RECORDING
        return true
    }

    fun stopRide(timestampMs: Long = System.currentTimeMillis()): Boolean {
        if (state != RideRecordingState.RECORDING && state != RideRecordingState.PAUSED) return false

        if (state == RideRecordingState.RECORDING) {
            accumulatedDurationMs += (timestampMs - lastResumeTimestampMs).coerceAtLeast(0L)
        }
        state = RideRecordingState.COMPLETED
        return true
    }

    fun reset(): Boolean {
        if (state == RideRecordingState.RECORDING || state == RideRecordingState.PAUSED) {
            return false // Guard against resetting active ride without stop
        }
        state = RideRecordingState.IDLE
        rideId = 0L
        startTimeMs = 0L
        accumulatedDurationMs = 0L
        lastResumeTimestampMs = 0L
        return true
    }

    fun getActiveDurationMs(currentTimestampMs: Long = System.currentTimeMillis()): Long {
        return when (state) {
            RideRecordingState.IDLE -> 0L
            RideRecordingState.PAUSED, RideRecordingState.COMPLETED -> accumulatedDurationMs
            RideRecordingState.RECORDING -> {
                accumulatedDurationMs + (currentTimestampMs - lastResumeTimestampMs).coerceAtLeast(0L)
            }
        }
    }
}
