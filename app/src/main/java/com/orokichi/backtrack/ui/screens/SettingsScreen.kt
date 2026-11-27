package com.orokichi.backtrack.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import com.orokichi.backtrack.data.BacktrackRepository
import com.orokichi.backtrack.data.NorthMode

@Composable
fun SettingsScreen(repository: BacktrackRepository) {
    val settings by repository.settings.collectAsStateWithLifecycle()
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
                    Text("設定")
                }
            }

            item(key = "north") {
                SwitchButton(
                    checked = settings.northMode == NorthMode.TRUE,
                    onCheckedChange = {
                        repository.setNorthMode(if (it) NorthMode.TRUE else NorthMode.MAGNETIC)
                    },
                    label = { Text("真北を使う") },
                    secondaryLabel = { Text("オフで磁北") },
                )
            }

            item(key = "dms") {
                SwitchButton(
                    checked = settings.showDms,
                    onCheckedChange = { repository.setShowDms(it) },
                    label = { Text("度分秒表示") },
                    secondaryLabel = { Text("緯度・経度の表記") },
                )
            }

            item(key = "offline-title") {
                Text(
                    text = "完全オフライン",
                    style = MaterialTheme.typography.titleSmall,
                )
            }

            item(key = "offline-body") {
                Text(
                    text = "このアプリは通信しません。位置情報・コンパス・加速度・気圧センサーだけを使い、記録はこの時計の中にだけ保存します。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "storage-title") {
                Text(
                    text = "記録の保存",
                    style = MaterialTheme.typography.titleSmall,
                )
            }

            item(key = "storage-body") {
                Text(
                    text = "直近 20 件の経路を端末内に保存します。アプリを再起動しても、記録中の経路とたどるための軌跡は残ります。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "version") {
                Text(
                    text = "バックトレース 1.0.0 · Wear OS 7",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
