package com.orokichi.backtrack.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import com.orokichi.backtrack.data.BacktrackRepository
import com.orokichi.backtrack.data.NorthMode
import com.orokichi.backtrack.geo.GeoMath
import com.orokichi.backtrack.sensors.rememberSensorReadings
import com.orokichi.backtrack.ui.components.CompassRing
import com.orokichi.backtrack.ui.displayBearing
import com.orokichi.backtrack.ui.rememberDeclination
import com.orokichi.backtrack.ui.rememberDisplayHeading
import kotlin.math.roundToInt

@Composable
fun CompassScreen(repository: BacktrackRepository) {
    val location by repository.currentLocation.collectAsStateWithLifecycle()
    val settings by repository.settings.collectAsStateWithLifecycle()
    val waypoints by repository.waypoints.collectAsStateWithLifecycle()
    val selectedWaypointId by repository.selectedWaypointId.collectAsStateWithLifecycle()
    val readings = rememberSensorReadings()
    val scrollState = rememberTransformingLazyColumnState()

    val current = location
    val selectedWaypoint = waypoints.firstOrNull { it.id == selectedWaypointId }

    val declination = rememberDeclination(current)
    val heading = rememberDisplayHeading(current, settings, readings, declination)

    val targetBearingRaw = if (current != null && selectedWaypoint != null) {
        GeoMath.bearingDegrees(
            current.latitude,
            current.longitude,
            selectedWaypoint.latitude,
            selectedWaypoint.longitude,
        )
    } else {
        null
    }
    val targetBearing = targetBearingRaw?.let {
        displayBearing(it, declination, settings.northMode)
    }
    val targetDistance = if (current != null && selectedWaypoint != null) {
        GeoMath.distanceMeters(
            current.latitude,
            current.longitude,
            selectedWaypoint.latitude,
            selectedWaypoint.longitude,
        )
    } else {
        null
    }

    ScreenScaffold(
        scrollState = scrollState,
        timeText = { TimeText() },
    ) { padding ->
        TransformingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = scrollState,
            contentPadding = padding,
        ) {
            item(key = "compass") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                ) {
                    CompassRing(
                        heading = heading,
                        targetBearing = targetBearing,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${GeoMath.roundToIntCompass(heading)}°",
                            style = MaterialTheme.typography.numeralLarge,
                        )
                        Text(
                            text = GeoMath.compassPoint16(heading),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "coordinates") {
                Card(
                    onClick = { repository.setShowDms(!settings.showDms) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (settings.showDms) "度分秒（タップで十進）" else "十進度（タップで度分秒）",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "緯度 " + (
                            current?.let {
                                if (settings.showDms) {
                                    GeoMath.formatDms(it.latitude, true)
                                } else {
                                    GeoMath.formatDecimal(it.latitude, true)
                                }
                            } ?: "--"
                            ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = "経度 " + (
                            current?.let {
                                if (settings.showDms) {
                                    GeoMath.formatDms(it.longitude, false)
                                } else {
                                    GeoMath.formatDecimal(it.longitude, false)
                                }
                            } ?: "--"
                            ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            item(key = "altitude") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "高度",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "GPS  " + (current?.altitude?.let { "${it.roundToInt()} m" } ?: "--"),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "気圧  " + (
                            readings.barometricAltitudeMeters?.let { "${it.roundToInt()} m" } ?: "--"
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "精度  " + (
                            current?.accuracyMeters?.takeIf { it >= 0f }?.let { "±${it.roundToInt()} m" }
                                ?: "--"
                            ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (selectedWaypoint != null) {
                item(key = "target") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "目標  ${selectedWaypoint.name}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (targetDistance != null && targetBearing != null) {
                                "${GeoMath.formatDistance(targetDistance)} · " +
                                    "${GeoMath.compassPoint16(targetBearing)} ${targetBearing.roundToInt()}°"
                            } else {
                                "現在地を待っています"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "north") {
                SwitchButton(
                    checked = settings.northMode == NorthMode.TRUE,
                    onCheckedChange = {
                        repository.setNorthMode(if (it) NorthMode.TRUE else NorthMode.MAGNETIC)
                    },
                    label = { Text("真北を使う") },
                    secondaryLabel = { Text(if (settings.northMode == NorthMode.TRUE) "地磁気偏角を補正" else "磁北を表示") },
                )
            }

            if (!readings.hasCompass) {
                item(key = "no-compass") {
                    Text(
                        text = "このデバイスではコンパスセンサーを利用できません。方位は GPS の進行方向で代用されます。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            item(key = "spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
