package com.orokichi.backtrack.geo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathTest {

    @Test
    fun distanceBetweenTokyoStationAndTokyoTower() {
        val meters = GeoMath.distanceMeters(35.681236, 139.767125, 35.658581, 139.745433)
        assertTrue("was $meters", meters in 2_900.0..3_300.0)
    }

    @Test
    fun bearingToNorthAndEast() {
        assertEquals(0f, GeoMath.bearingDegrees(0.0, 0.0, 1.0, 0.0), 0.5f)
        assertEquals(90f, GeoMath.bearingDegrees(0.0, 0.0, 0.0, 1.0), 0.5f)
        assertEquals(180f, GeoMath.bearingDegrees(1.0, 0.0, 0.0, 0.0), 0.5f)
    }

    @Test
    fun sixteenPointCompass() {
        assertEquals("北", GeoMath.compassPoint16(0f))
        assertEquals("北北東", GeoMath.compassPoint16(22.5f))
        assertEquals("東", GeoMath.compassPoint16(90f))
        assertEquals("南", GeoMath.compassPoint16(180f))
        assertEquals("西", GeoMath.compassPoint16(270f))
        assertEquals("北", GeoMath.compassPoint16(359f))
        assertEquals("北", GeoMath.compassPoint16(-1f))
    }

    @Test
    fun normalizedDegreesWrapAround() {
        assertEquals(350.0, GeoMath.normalizeDegrees(-10.0), 0.0001)
        assertEquals(10.0, GeoMath.normalizeDegrees(370.0), 0.0001)
    }

    @Test
    fun angleDeltaTakesShortWay() {
        assertEquals(10f, GeoMath.angleDelta(350f, 0f), 0.001f)
        assertEquals(-10f, GeoMath.angleDelta(0f, 350f), 0.001f)
    }

    @Test
    fun distanceFormatting() {
        assertEquals("850 m", GeoMath.formatDistance(850.0))
        assertEquals("1.25 km", GeoMath.formatDistance(1_250.0))
        assertEquals("12.0 km", GeoMath.formatDistance(12_000.0))
    }

    @Test
    fun durationFormatting() {
        assertEquals("0:00", GeoMath.formatDuration(0))
        assertEquals("1:05", GeoMath.formatDuration(65_000))
        assertEquals("1:02:05", GeoMath.formatDuration(3_725_000))
    }

    @Test
    fun coordinateFormatting() {
        assertEquals("35.681236° N", GeoMath.formatDecimal(35.681236, true))
        assertEquals("139.767125° E", GeoMath.formatDecimal(139.767125, false))
        assertEquals("35°40'52.4\" N", GeoMath.formatDms(35.681236, true))
    }

    @Test
    fun localMeterOffsets() {
        val (east, north) = GeoMath.toLocalMeters(35.001, 139.001, 35.0, 139.0)
        assertTrue(north in 110.0..111.0)
        assertTrue(east in 90.0..92.0)
    }
}
