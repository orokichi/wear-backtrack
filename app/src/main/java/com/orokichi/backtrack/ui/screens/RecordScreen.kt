package com.orokichi.backtrack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextButton
import androidx.wear.compose.material3.TimeText
import com.orokichi.backtrack.data.BacktrackRepository
import com.orokichi.backtrack.geo.GeoMath
import com.orokichi.backtrack.sensors.rememberSensorReadings
import com.orokichi.backtrack.ui.components.DirectionArrow
import com.orokichi.backtrack.ui.displayBearing
import com.orokichi.backtrack.ui.rememberDeclination
import com.orokichi.backtrack.ui.rememberDisplayHeading
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun RecordScreen(
    repository: BacktrackRepository,
    onStopRecording: () -> Unit,
    onBack: () -> Unit,
) {
    val track by repository.track.collectAsStateWithLifecycle()
    val isRecording by repository.isRecording.collectAsStateWithLifecycle()
    val location by repository.currentLocation.collectAsStateWithLifecycle()
    val settings by repository.settings.collectAsStateWithLifecycle()
    val readings = rememberSensorReadings()

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showStopDialog by remember { mutableStateOf(false) }
    val scrollState = rememberTransformingLazyColumnState()

    LaunchedEffect(track?.id, isRecording) {
        while (isRecording) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val current = location
    val start = track?.startPoint
    val distanceToStart = if (current != null && start != null) {
        GeoMath.distanceMeters(
            current.latitude,
            current.longitude,
            start.latitude,
            start.longitude,
        )
    } else {
        null
    }
    val bearingToStartRaw = if (current != null && start != null) {
        GeoMath.bearingDegrees(
            current.latitude,
            current.longitude,
            start.latitude,
            start.longitude,
        )
    } else {
        null
    }
    val declination = rememberDeclination(current)
    val heading = rememberDisplayHeading(current, settings, readings, declination)
    val bearingToStart = bearingToStartRaw?.let {
        displayBearing(it, declination, settings.northMode)
    }

    ScreenScaffold(
        scrollState = scrollState,
        edgeButton = {
            EdgeButton(
                onClick = { if (isRecording) showStopDialog = true else onBack() },
            ) {
                Text(if (isRecording) "記録を終了" else "ホームへ")
            }
        },
        timeText = { TimeText() },
    ) { padding ->
        TransformingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = scrollState,
            contentPadding = padding,
        ) {
            item(key = "header") {
                ListHeader {
                    Text(if (isRecording) "記録中" else "経路の記録")
                }
            }

            item(key = "elapsed") {
                Text(
                    text = GeoMath.formatDuration(track?.durationMillis(now) ?: 0L),
                    style = MaterialTheme.typography.numeralLarge,
                )
            }

            item(key = "stats") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "距離",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = GeoMath.formatDistance(track?.distanceMeters ?: 0.0),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "地点",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${track?.points?.size ?: 0}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }

            if (isRecording) {
                item(key = "to-start") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "スタートまで",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (bearingToStart != null) {
                                DirectionArrow(
                                    rotationDegrees = bearingToStart - heading,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = distanceToStart?.let { GeoMath.formatDistance(it) }
                                    ?: "位置を取得中",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            if (bearingToStart != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${GeoMath.compassPoint16(bearingToStart)} ${bearingToStart.roundToInt()}°",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                item(key = "hint") {
                    Text(
                        text = "画面を消しても記録は続きます。バッテリーを節約するため、GPS は 1 秒ごとに更新します。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (track == null) {
                item(key = "empty") {
                    Text(
                        text = "記録はありません。ホームから「記録を開始」で始められます。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item(key = "back") {
                    Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                        Text("ホームへ")
                    }
                }
            } else {
                item(key = "finished") {
                    Text(
                        text = "この経路は保存されました。経路をたどる画面で戻れます。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    AlertDialog(
        visible = showStopDialog,
        onDismissRequest = { showStopDialog = false },
        title = { Text("記録を終了") },
        text = {
            Text(
                if ((track?.points?.size ?: 0) >= 2) {
                    "ここまでの経路を保存し、スタート地点までたどれるようにします。"
                } else {
                    "まだ十分な地点がありません。終了すると経路は保存されません。"
                },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    showStopDialog = false
                    onStopRecording()
                },
            ) {
                Text("終了")
            }
        },
        dismissButton = {
            TextButton(onClick = { showStopDialog = false }) {
                Text("続ける")
            }
        },
    )
}
