package com.apexride.app

import com.apexride.app.domain.models.LeanSide
import com.apexride.app.util.DistanceUnit
import com.apexride.app.util.Formatters
import com.apexride.app.util.SpeedUnit
import org.junit.Assert.*
import org.junit.Test

class FormattersTest {

    @Test
    fun testDurationFormatting() {
        assertEquals("00:00:00", Formatters.formatDuration(0L))
        assertEquals("00:01:05", Formatters.formatDuration(65_000L))
        assertEquals("01:00:00", Formatters.formatDuration(3_600_000L))
        assertEquals("02:15:30", Formatters.formatDuration(8_130_000L))
    }

    @Test
    fun testSpeedFormatting() {
        assertEquals("--", Formatters.formatSpeed(null, SpeedUnit.KMH))
        assertEquals("--", Formatters.formatSpeed(-1.0, SpeedUnit.KMH))
        // 10 m/s = 36 km/h
        assertEquals("36", Formatters.formatSpeed(10.0, SpeedUnit.KMH))
        // 10 m/s = ~22 mph
        assertEquals("22", Formatters.formatSpeed(10.0, SpeedUnit.MPH))
    }

    @Test
    fun testDistanceFormatting() {
        assertEquals("0.00", Formatters.formatDistance(0.0, DistanceUnit.KILOMETERS))
        assertEquals("1.50", Formatters.formatDistance(1500.0, DistanceUnit.KILOMETERS))
        assertEquals("1.00", Formatters.formatDistance(1609.34, DistanceUnit.MILES))
    }

    @Test
    fun testDegreesFormatting() {
        assertEquals("--°", Formatters.formatDegrees(null))
        assertEquals("32°", Formatters.formatDegrees(32.4))
        assertEquals("41°", Formatters.formatDegrees(41.0))
    }

    @Test
    fun testLeanWithSideFormatting() {
        // Upright motorcycle or default fallback always displays 0.0°
        assertEquals("0.0°", Formatters.formatLeanWithSide(0.0, LeanSide.NEUTRAL))
        assertEquals("0.0°", Formatters.formatLeanWithSide(0.4, LeanSide.LEFT))
        assertEquals("0.0°", Formatters.formatLeanWithSide(null, LeanSide.NEUTRAL))
        assertEquals("0.0°", Formatters.formatLeanWithSide(Double.NaN, LeanSide.RIGHT))

        // Left lean displays e.g. 2.4° LEFT, 15.8° LEFT
        assertEquals("2.4° LEFT", Formatters.formatLeanWithSide(2.4, LeanSide.LEFT))
        assertEquals("15.8° LEFT", Formatters.formatLeanWithSide(15.8, LeanSide.LEFT))
        assertEquals("45.0° LEFT", Formatters.formatLeanWithSide(45.0, LeanSide.LEFT))

        // Right lean displays e.g. 2.4° RIGHT, 15.8° RIGHT
        assertEquals("2.4° RIGHT", Formatters.formatLeanWithSide(2.4, LeanSide.RIGHT))
        assertEquals("15.8° RIGHT", Formatters.formatLeanWithSide(15.8, LeanSide.RIGHT))
        assertEquals("45.0° RIGHT", Formatters.formatLeanWithSide(45.0, LeanSide.RIGHT))
    }
}
