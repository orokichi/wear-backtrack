package com.orokichi.backtrack.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.orokichi.backtrack.data.AppLocation
import com.orokichi.backtrack.data.AppSettings
import com.orokichi.backtrack.data.NorthMode
import com.orokichi.backtrack.geo.GeoMath
import com.orokichi.backtrack.sensors.SensorReadings

/** Magnetic declination for the current place, 0 when the position is not known yet. */
@Composable
fun rememberDeclination(location: AppLocation?): Float =
    remember(location?.latitude, location?.longitude, location?.altitude) {
        val latitude = location?.latitude
        val longitude = location?.longitude
        if (latitude != null && longitude != null) {
            GeoMath.declination(latitude, longitude, location?.altitude ?: 0.0)
        } else {
            0f
        }
    }

/**
 * Heading shown to the wearer. The rotation vector is magnetic; the true-north mode adds the
 * declination. Without a compass sensor the GPS course is used (already true north).
 */
@Composable
fun rememberDisplayHeading(
    location: AppLocation?,
    settings: AppSettings,
    readings: SensorReadings,
    declination: Float,
): Float {
    val magnetic = readings.magneticHeading
    return when {
        magnetic != null -> if (settings.northMode == NorthMode.TRUE) {
            GeoMath.normalizeDegrees(magnetic + declination)
        } else {
            GeoMath.normalizeDegrees(magnetic)
        }

        location?.bearing != null -> GeoMath.normalizeDegrees(location.bearing)
        else -> 0f
    }
}

/** Converts a true bearing to the same reference (true or magnetic) as the displayed heading. */
fun displayBearing(bearing: Float, declination: Float, mode: NorthMode): Float =
    if (mode == NorthMode.MAGNETIC) {
        GeoMath.normalizeDegrees(bearing - declination)
    } else {
        GeoMath.normalizeDegrees(bearing)
    }
