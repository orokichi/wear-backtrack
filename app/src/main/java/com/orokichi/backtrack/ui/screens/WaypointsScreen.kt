package com.orokichi.backtrack.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextButton
import androidx.wear.compose.material3.TimeText
import com.orokichi.backtrack.data.BacktrackRepository
import com.orokichi.backtrack.data.Waypoint
import com.orokichi.backtrack.geo.GeoMath

@Composable
fun WaypointsScreen(
    repository: BacktrackRepository,
) {
    val waypoints by repository.waypoints.collectAsStateWithLifecycle()
    val location by repository.currentLocation.collectAsStateWithLifecycle()
    val selectedWaypointId by repository.selectedWaypointId.collectAsStateWithLifecycle()
    val scrollState = rememberTransformingLazyColumnState()

    var editing by remember { mutableStateOf<Waypoint?>(null) }
    var deleting by remember { mutableStateOf<Waypoint?>(null) }

    ScreenScaffold(
        scrollState = scrollState,
        edgeButton = {
            EdgeButton(
                onClick = { repository.addWaypointAtCurrentLocation() },
                enabled = location != null,
            ) {
                Text("現在地を追加")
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
                    Text("ウェイポイント")
                }
            }

            if (waypoints.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "現在地を保存しておくと、コンパスと経路画面でそちらへの方角と距離を案内します。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(
                count = waypoints.size,
                key = { index -> waypoints[index].id },
            ) { index ->
                val waypoint = waypoints[index]
                val current = location
                val distance = if (current != null) {
                    GeoMath.distanceMeters(
                        current.latitude,
                        current.longitude,
                        waypoint.latitude,
                        waypoint.longitude,
                    )
                } else {
                    null
                }
                val bearing = if (current != null) {
                    GeoMath.bearingDegrees(
                        current.latitude,
                        current.longitude,
                        waypoint.latitude,
                        waypoint.longitude,
                    )
                } else {
                    null
                }
                val selected = waypoint.id == selectedWaypointId

                Card(
                    onClick = {
                        repository.selectWaypoint(if (selected) null else waypoint.id)
                    },
                    onLongClick = { editing = waypoint },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = waypoint.name,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (distance != null && bearing != null) {
                                    "${GeoMath.formatDistance(distance)} · " +
                                        "${GeoMath.compassPoint16(bearing)}"
                                } else {
                                    "位置を取得中"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (selected) {
                            Text(
                                text = "目標",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }

            item(key = "hint") {
                Text(
                    text = "タップで目標に設定、長押しで名前の変更や削除ができます。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    WaypointEditDialog(
        waypoint = editing,
        onDismiss = { editing = null },
        onSave = { name ->
            editing?.let { repository.renameWaypoint(it.id, name) }
            editing = null
        },
        onDelete = {
            deleting = editing
            editing = null
        },
    )

    AlertDialog(
        visible = deleting != null,
        onDismissRequest = { deleting = null },
        title = { Text("ウェイポイントを削除") },
        text = { Text("「${deleting?.name ?: ""}」を削除します。") },
        confirmButton = {
            TextButton(
                onClick = {
                    deleting?.let { repository.deleteWaypoint(it.id) }
                    deleting = null
                },
            ) {
                Text("削除")
            }
        },
        dismissButton = {
            TextButton(onClick = { deleting = null }) {
                Text("やめる")
            }
        },
    )
}

@Composable
private fun WaypointEditDialog(
    waypoint: Waypoint?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember(waypoint?.id) { mutableStateOf(waypoint?.name ?: "") }

    Dialog(
        visible = waypoint != null,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "名前を変更",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(10.dp))
            BasicTextField(
                value = name,
                onValueChange = { name = it.take(24) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onSave(name) }) {
                    Text("保存")
                }
                TextButton(onClick = onDelete) {
                    Text("削除", color = MaterialTheme.colorScheme.error)
                }
            }
            TextButton(onClick = onDismiss) {
                Text("閉じる", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
