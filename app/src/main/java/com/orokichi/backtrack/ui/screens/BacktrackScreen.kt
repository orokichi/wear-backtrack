package com.orokichi.backtrack.ui.screens

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextButton
import com.orokichi.backtrack.data.BacktrackRepository
import com.orokichi.backtrack.geo.GeoMath
import com.orokichi.backtrack.sensors.rememberSensorReadings
import com.orokichi.backtrack.ui.components.DirectionArrow
import com.orokichi.backtrack.ui.components.TrackMap
import com.orokichi.backtrack.ui.displayBearing
import com.orokichi.backtrack.ui.rememberDeclination
import com.orokichi.backtrack.ui.rememberDisplayHeading
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Full-screen heading-up map with the distance/direction back to the start point (or to the
 * selected waypoint). Rotary bezel and pinch zoom the route.
 */
@Composable
fun BacktrackScreen(
    repository: BacktrackRepository,
    onBack: () -> Unit,
) {
    val track by repository.track.collectAsStateWithLifecycle()
    val location by repository.currentLocation.collectAsStateWithLifecycle()
    val isRecording by repository.isRecording.collectAsStateWithLifecycle()
    val settings by repository.settings.collectAsStateWithLifecycle()
    val waypoints by repository.waypoints.collectAsStateWithLifecycle()
    val selectedWaypointId by repository.selectedWaypointId.collectAsStateWithLifecycle()
    val readings = rememberSensorReadings()

    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    val currentTrack = track
    if (currentTrack == null || currentTrack.points.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "まだ経路がありません",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "「記録を開始」で経路を記録すると、ここで戻る方向を確認できます。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                Button(onClick = onBack) {
                    Text("ホームへ")
                }
            }
        }
        return
    }

    val current = location ?: currentTrack.lastPoint?.let {
        com.orokichi.backtrack.data.AppLocation(
            latitude = it.latitude,
            longitude = it.longitude,
            altitude = it.altitude,
            accuracyMeters = it.accuracyMeters,
            timestamp = it.timestamp,
            bearing = null,
            speedMetersPerSecond = null,
        )
    }
    val start = currentTrack.startPoint
    val selectedWaypoint = waypoints.firstOrNull { it.id == selectedWaypointId }

    val targetLatitude = selectedWaypoint?.latitude ?: start?.latitude
    val targetLongitude = selectedWaypoint?.longitude ?: start?.longitude
    val targetLabel = selectedWaypoint?.name ?: "スタート"

    val distanceToTarget = if (current != null && targetLatitude != null && targetLongitude != null) {
        GeoMath.distanceMeters(
            current.latitude,
            current.longitude,
            targetLatitude,
            targetLongitude,
        )
    } else {
        null
    }
    val bearingToTargetRaw = if (current != null && targetLatitude != null && targetLongitude != null) {
        GeoMath.bearingDegrees(
            current.latitude,
            current.longitude,
            targetLatitude,
            targetLongitude,
        )
    } else {
        null
    }

    val declination = rememberDeclination(current)
    val heading = rememberDisplayHeading(current, settings, readings, declination)
    val bearingToTarget = bearingToTargetRaw?.let {
        displayBearing(it, declination, settings.northMode)
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onRotaryScrollEvent { event ->
                val factor = exp(event.verticalScrollPixels / 320f)
                zoom = (zoom * factor).coerceIn(0.5f, 6f)
                true
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoomChange, _ ->
                    zoom = (zoom * zoomChange).coerceIn(0.5f, 6f)
                }
            },
    ) {
        TrackMap(
            track = currentTrack,
            originLatitude = current?.latitude ?: start?.latitude ?: 0.0,
            originLongitude = current?.longitude ?: start?.longitude ?: 0.0,
            heading = heading,
            targetLatitude = targetLatitude,
            targetLongitude = targetLongitude,
            zoom = zoom,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (selectedWaypoint != null) "目標まで" else "スタートまで",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = distanceToTarget?.let { GeoMath.formatDistance(it) } ?: "位置を取得中",
                style = MaterialTheme.typography.titleLarge,
            )
            if (bearingToTarget != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DirectionArrow(
                        rotationDegrees = shortestDelta(bearingToTarget, heading),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${GeoMath.compassPoint16(bearingToTarget)} ${bearingToTarget.roundToInt()}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = if (selectedWaypoint != null) targetLabel else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "${GeoMath.formatDuration(currentTrack.durationMillis())} · " +
                    GeoMath.formatDistance(currentTrack.distanceMeters),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = { if (!isRecording) showDeleteDialog = true },
                enabled = !isRecording,
            ) {
                Text(
                    text = "削除",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isRecording) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
        }
    }

    AlertDialog(
        visible = showDeleteDialog,
        onDismissRequest = { showDeleteDialog = false },
        title = { Text("経路を削除") },
        text = { Text("この経路の記録を端末から削除します。元に戻せません。") },
        confirmButton = {
            TextButton(
                onClick = {
                    showDeleteDialog = false
                    repository.deleteTrack()
                    onBack()
                },
            ) {
                Text("削除")
            }
        },
        dismissButton = {
            TextButton(onClick = { showDeleteDialog = false }) {
                Text("やめる")
            }
        },
    )
}

private fun shortestDelta(bearing: Float, heading: Float): Float {
    var delta = (bearing - heading) % 360f
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return delta
}
