package com.orokichi.backtrack.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextButton
import androidx.wear.compose.material3.TimeText

@Composable
fun PermissionScreen(
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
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
                    Text("位置情報が必要です")
                }
            }

            item(key = "body") {
                Text(
                    text = "経路の記録とコンパスに使います。位置情報はこの時計の中だけで処理し、外部へ送信しません。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "items") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text("・現在地の記録（GPS）", style = MaterialTheme.typography.bodySmall)
                    Text("・スタート地点までの距離と方角", style = MaterialTheme.typography.bodySmall)
                    Text("・ウェイポイントの保存", style = MaterialTheme.typography.bodySmall)
                }
            }

            item(key = "request") {
                Button(
                    onClick = onRequest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("位置情報を許可")
                }
            }

            item(key = "notifications") {
                Text(
                    text = "通知も許可すると、記録中であることを画面の外でも確認できます。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "settings") {
                TextButton(onClick = onOpenSettings) {
                    Text("設定アプリで許可する")
                }
            }

            item(key = "spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
