package com.orokichi.backtrack.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

/** A small arrow that points to a bearing relative to the top of the screen. */
@Composable
fun DirectionArrow(
    rotationDegrees: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(18.dp)) {
        rotate(rotationDegrees, pivot = center) {
            val extent = size.minDimension
            val path = Path().apply {
                moveTo(center.x, center.y - extent * 0.44f)
                lineTo(center.x - extent * 0.30f, center.y + extent * 0.34f)
                lineTo(center.x, center.y + extent * 0.14f)
                lineTo(center.x + extent * 0.30f, center.y + extent * 0.34f)
                close()
            }
            drawPath(path, color)
            drawCircle(color = color, radius = 1.4.dp.toPx(), center = Offset(center.x, center.y - extent * 0.44f))
        }
    }
}
