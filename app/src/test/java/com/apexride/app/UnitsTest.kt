package com.apexride.app

import com.apexride.app.util.DistanceUnit
import com.apexride.app.util.SpeedUnit
import org.junit.Assert.*
import org.junit.Test

class UnitsTest {

    @Test
    fun testSpeedConversions() {
        // 27.7778 m/s ~ 100 km/h
        val kmh = SpeedUnit.KMH.fromMps(27.7778)
        assertEquals(100.0, kmh, 0.1)

        // 100 km/h back to mps
        val mpsFromKmh = SpeedUnit.KMH.toMps(100.0)
        assertEquals(27.7778, mpsFromKmh, 0.1)

        // 26.8224 m/s ~ 60 mph
        val mph = SpeedUnit.MPH.fromMps(26.8224)
        assertEquals(60.0, mph, 0.1)
    }

    @Test
    fun testDistanceConversions() {
        assertEquals(5.0, DistanceUnit.KILOMETERS.fromMeters(5000.0), 0.001)
        assertEquals(1.0, DistanceUnit.MILES.fromMeters(1609.344), 0.001)
    }
}
