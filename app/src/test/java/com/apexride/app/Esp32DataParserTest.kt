package com.apexride.app

import com.apexride.app.data.bluetooth.Esp32DataParser
import com.apexride.app.domain.models.LeanQuality
import com.apexride.app.domain.models.LeanSide
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class Esp32DataParserTest {

    private lateinit var parser: Esp32DataParser

    @Before
    fun setUp() {
        parser = Esp32DataParser()
    }

    @Test
    fun testParseNegativeLeanAsLeft() {
        val packet = parser.parseLine("LEAN: -25.4")
        assertNotNull(packet)
        assertEquals(25.4, packet!!.calibratedAngleDeg, 0.1)
        assertEquals(LeanSide.LEFT, packet.side)
        assertEquals(LeanQuality.VALID, packet.quality)
    }

    @Test
    fun testParsePositiveRollAsRight() {
        val packet = parser.parseLine("ROLL: 32.1")
        assertNotNull(packet)
        assertEquals(32.1, packet!!.calibratedAngleDeg, 0.1)
        assertEquals(LeanSide.RIGHT, packet.side)
        assertEquals(LeanQuality.VALID, packet.quality)
    }

    @Test
    fun testParsePrefixLAndR() {
        val packetL = parser.parseLine("L35.0")
        assertNotNull(packetL)
        assertEquals(35.0, packetL!!.calibratedAngleDeg, 0.1)
        assertEquals(LeanSide.LEFT, packetL.side)

        val packetR = parser.parseLine("R28.5")
        assertNotNull(packetR)
        assertEquals(28.5, packetR!!.calibratedAngleDeg, 0.1)
        assertEquals(LeanSide.RIGHT, packetR.side)
    }

    @Test
    fun testParseVerticalAsNeutral() {
        val packet = parser.parseLine("0.3")
        assertNotNull(packet)
        assertEquals(LeanSide.NEUTRAL, packet!!.side)
    }

    @Test
    fun testTareZeroOffset() {
        // If raw is 10.0 and tare zero offset is 10.0, result is 0.0 (NEUTRAL)
        val packet = parser.parseLine("10.0", zeroOffsetDeg = 10.0)
        assertNotNull(packet)
        assertEquals(0.0, packet!!.calibratedAngleDeg, 0.1)
        assertEquals(LeanSide.NEUTRAL, packet.side)
    }

    @Test
    fun testInvertAxis() {
        // Standard: -20 is LEFT. Inverted: -20 becomes +20 (RIGHT)
        val packet = parser.parseLine("-20.0", invertAxis = true)
        assertNotNull(packet)
        assertEquals(20.0, packet!!.calibratedAngleDeg, 0.1)
        assertEquals(LeanSide.RIGHT, packet.side)
    }

    @Test
    fun testRaw6AxisCsvComplementaryFilter() {
        // ay = 4.9, az = 8.5 -> atan2(4.9, 8.5) ~ 30 deg
        val packet = parser.parseLine("0.1, 4.9, 8.5, 0.0, 0.0, 0.0")
        assertNotNull(packet)
        assertTrue("Angle should be detected from MPU6050 accelerometer roll", packet!!.calibratedAngleDeg > 0.0)
    }
}
