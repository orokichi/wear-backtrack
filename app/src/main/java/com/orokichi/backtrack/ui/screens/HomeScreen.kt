package com.orokichi.backtrack.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import com.orokichi.backtrack.data.BacktrackRepository
import com.orokichi.backtrack.geo.GeoMath

@Composable
fun HomeScreen(
    repository: BacktrackRepository,
    onStartRecording: () -> Unit,
    onOpenRecord: () -> Unit,
    onOpenCompass: () -> Unit,
    onOpenBacktrack: () -> Unit,
    onOpenWaypoints: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val track by repository.track.collectAsStateWithLifecycle()
    val isRecording by repository.isRecording.collectAsStateWithLifecycle()
    val waypoints by repository.waypoints.collectAsStateWithLifecycle()
    val scrollState = rememberTransformingLazyColumnState()

    ScreenScaffold(
        scrollState = scrollState,
        timeText = { TimeText() },
    ) { padding ->
        TransformingLazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = scrollState,
            contentPadding = padding,
        ) {
            item(key = "header") {
                ListHeader {
                    Text("バックトレース")
                }
            }

            item(key = "record") {
                Card(
                    onClick = { if (isRecording) onOpenRecord() else onStartRecording() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isRecording) "記録中" else "記録を開始",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = if (isRecording) {
                            "タップして記録画面へ"
                        } else {
                            "スタート地点まで戻れるようにする"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "compass") {
                Card(onClick = onOpenCompass, modifier = Modifier.fillMaxWidth()) {
                    Text("コンパス", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "方位・緯度経度・高度",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "backtrack") {
                Card(onClick = onOpenBacktrack, modifier = Modifier.fillMaxWidth()) {
                    Text("経路をたどる", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = track?.let {
                            "${GeoMath.formatDistance(it.distanceMeters)} · ${GeoMath.formatDuration(it.durationMillis())}"
                        } ?: "記録がありません",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "waypoints") {
                Card(onClick = onOpenWaypoints, modifier = Modifier.fillMaxWidth()) {
                    Text("ウェイポイント", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (waypoints.isEmpty()) "現在地を保存できます" else "${waypoints.size} 件",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "settings") {
                Card(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                    Text("設定", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "真北・座標表示・アプリ情報",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
