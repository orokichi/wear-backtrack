package com.orokichi.backtrack.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs

data class SensorReadings(
    /** Magnetic heading in degrees (0 = magnetic north), smoothed. */
    val magneticHeading: Float?,
    val pressureHpa: Float?,
    val barometricAltitudeMeters: Double?,
    val hasCompass: Boolean,
    val hasBarometer: Boolean,
)

/**
 * Rotation vector first, accelerometer + magnetometer as a fallback, plus the barometer.
 * All sensor math runs on the device; nothing is sent anywhere.
 */
@Composable
fun rememberSensorReadings(): SensorReadings {
    val context = LocalContext.current
    var heading by remember { mutableStateOf<Float?>(null) }
    var pressure by remember { mutableStateOf<Float?>(null) }
    var hasCompass by remember { mutableStateOf(false) }
    var hasBarometer by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (manager == null) {
            onDispose { }
        } else {
            val rotationSensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val magnetometer = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            val pressureSensor = manager.getDefaultSensor(Sensor.TYPE_PRESSURE)

            hasCompass = rotationSensor != null || (accelerometer != null && magnetometer != null)
            hasBarometer = pressureSensor != null

            val rotationMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            var accelerometerValues: FloatArray? = null
            var magnetometerValues: FloatArray? = null
            var smoothedHeading: Float? = null
            var lastUpdateNanos = 0L

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            val raw = normalizeDegrees(
                                Math.toDegrees(orientation[0].toDouble()).toFloat(),
                            )
                            smoothedHeading = smoothHeading(smoothedHeading, raw)
                            val now = System.nanoTime()
                            if (now - lastUpdateNanos > 30_000_000L) {
                                lastUpdateNanos = now
                                heading = smoothedHeading
                            }
                        }

                        Sensor.TYPE_ACCELEROMETER -> {
                            accelerometerValues = event.values.clone()
                        }

                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            magnetometerValues = event.values.clone()
                            if (rotationSensor == null) {
                                val accelerometerData = accelerometerValues ?: return
                                val magnetometerData = magnetometerValues ?: return
                                if (
                                    SensorManager.getRotationMatrix(
                                        rotationMatrix,
                                        null,
                                        accelerometerData,
                                        magnetometerData,
                                    )
                                ) {
                                    SensorManager.getOrientation(rotationMatrix, orientation)
                                    val raw = normalizeDegrees(
                                        Math.toDegrees(orientation[0].toDouble()).toFloat(),
                                    )
                                    smoothedHeading = smoothHeading(smoothedHeading, raw)
                                    heading = smoothedHeading
                                }
                            }
                        }

                        Sensor.TYPE_PRESSURE -> {
                            pressure = event.values[0]
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            val rotationRegistered = rotationSensor?.let {
                manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            } ?: false
            if (!rotationRegistered) {
                accelerometer?.let {
                    manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
                }
                magnetometer?.let {
                    manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
                }
            }
            pressureSensor?.let {
                manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            }

            onDispose { manager.unregisterListener(listener) }
        }
    }

    val barometricAltitude = pressure?.let {
        SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, it).toDouble()
    }
    return SensorReadings(
        magneticHeading = heading,
        pressureHpa = pressure,
        barometricAltitudeMeters = barometricAltitude,
        hasCompass = hasCompass,
        hasBarometer = hasBarometer,
    )
}

private fun normalizeDegrees(value: Float): Float {
    var result = value % 360f
    if (result < 0f) result += 360f
    return result
}

/** Low-pass filter that follows the short way around the circle. */
private fun smoothHeading(previous: Float?, next: Float): Float {
    if (previous == null) return next
    var delta = (next - previous) % 360f
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    if (abs(delta) < 0.15f) return previous
    return normalizeDegrees(previous + delta * 0.22f)
}
