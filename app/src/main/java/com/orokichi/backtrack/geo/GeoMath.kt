package com.orokichi.backtrack.geo

import android.hardware.GeomagneticField
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import java.util.Locale

/** Offline geodesy helpers. No network, no Play Services. */
object GeoMath {

    private const val EARTH_RADIUS_METERS = 6_371_008.8
    private const val METERS_PER_DEGREE_LAT = 110_574.0

    private val COMPASS_16 = arrayOf(
        "北", "北北東", "北東", "東北東",
        "東", "東南東", "南東", "南南東",
        "南", "南南西", "南西", "西南西",
        "西", "西北西", "北西", "北北西",
    )

    fun normalizeDegrees(value: Double): Double {
        var result = value % 360.0
        if (result < 0) result += 360.0
        return result
    }

    fun normalizeDegrees(value: Float): Float = normalizeDegrees(value.toDouble()).toFloat()

    /** Signed shortest rotation from [from] to [to] in degrees (-180..180). */
    fun angleDelta(from: Float, to: Float): Float {
        var delta = (to - from) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return delta
    }

    /** Great-circle distance in meters (haversine). */
    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dPhi = Math.toRadians(lat2 - lat1)
        val dLambda = Math.toRadians(lon2 - lon1)
        val a = sin(dPhi / 2) * sin(dPhi / 2) +
            cos(phi1) * cos(phi2) * sin(dLambda / 2) * sin(dLambda / 2)
        return 2 * EARTH_RADIUS_METERS * asin(min(1.0, sqrt(a)))
    }

    /** Initial bearing (0 = north, clockwise) from point 1 to point 2. */
    fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        return normalizeDegrees(Math.toDegrees(atan2(y, x))).toFloat()
    }

    fun compassPoint16(degrees: Float): String {
        val index = (((normalizeDegrees(degrees) + 11.25f) / 22.5f).toInt()) % 16
        return COMPASS_16[index]
    }

    /** Declination (true north minus magnetic north) for the given place, in degrees. */
    fun declination(latitude: Double, longitude: Double, altitudeMeters: Double): Float =
        GeomagneticField(
            latitude.toFloat(),
            longitude.toFloat(),
            altitudeMeters.toFloat(),
            System.currentTimeMillis(),
        ).declination

    fun formatDistance(meters: Double): String = when {
        meters < 0 -> "--"
        meters < 1_000 -> String.format(Locale.JAPAN, "%.0f m", meters)
        meters < 10_000 -> String.format(Locale.JAPAN, "%.2f km", meters / 1_000.0)
        else -> String.format(Locale.JAPAN, "%.1f km", meters / 1_000.0)
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.JAPAN, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.JAPAN, "%d:%02d", minutes, seconds)
        }
    }

    fun formatClock(timestamp: Long): String =
        java.text.SimpleDateFormat("M/d HH:mm", Locale.JAPAN).format(java.util.Date(timestamp))

    fun formatDecimal(degrees: Double, isLatitude: Boolean): String {
        val hemisphere = if (isLatitude) {
            if (degrees >= 0) "N" else "S"
        } else {
            if (degrees >= 0) "E" else "W"
        }
        return String.format(Locale.US, "%.6f° %s", abs(degrees), hemisphere)
    }

    fun formatDms(degrees: Double, isLatitude: Boolean): String {
        val hemisphere = if (isLatitude) {
            if (degrees >= 0) "N" else "S"
        } else {
            if (degrees >= 0) "E" else "W"
        }
        val absolute = abs(degrees)
        var whole = absolute.toInt()
        val minutesFull = (absolute - whole) * 60.0
        var minutes = minutesFull.toInt()
        var seconds = (minutesFull - minutes) * 60.0
        if (seconds >= 59.95) {
            seconds = 0.0
            minutes += 1
        }
        if (minutes >= 60) {
            minutes = 0
            whole += 1
        }
        return String.format(Locale.US, "%d°%02d'%04.1f\" %s", whole, minutes, seconds, hemisphere)
    }

    /** Converts a latitude/longitude to local meters east/north of an origin. */
    fun toLocalMeters(
        latitude: Double,
        longitude: Double,
        originLatitude: Double,
        originLongitude: Double,
    ): Pair<Double, Double> {
        val north = (latitude - originLatitude) * METERS_PER_DEGREE_LAT
        val east = (longitude - originLongitude) *
            METERS_PER_DEGREE_LAT * cos(Math.toRadians(originLatitude))
        return east to north
    }

    fun roundToIntCompass(degrees: Float): Int = normalizeDegrees(degrees).roundToInt() % 360
}
