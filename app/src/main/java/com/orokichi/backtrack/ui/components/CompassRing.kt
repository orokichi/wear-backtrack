package com.orokichi.backtrack.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.MaterialTheme
import com.orokichi.backtrack.geo.GeoMath
import kotlin.math.cos
import kotlin.math.sin

/**
 * Round compass rose: ticks and 8 direction labels rotate with the heading, the top marker is
 * the direction the wearer faces, and the dot on the rim is the selected waypoint bearing.
 */
@Composable
fun CompassRing(
    heading: Float,
    targetBearing: Float?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()
    val directions = remember {
        listOf(
            "北" to 0f,
            "北東" to 45f,
            "東" to 90f,
            "南東" to 135f,
            "南" to 180f,
            "南西" to 225f,
            "西" to 270f,
            "北西" to 315f,
        )
    }

    Canvas(modifier) {
        val radius = size.minDimension / 2f
        val compassCenter = center
        val outer = radius - 2.dp.toPx()

        drawCircle(colors.surfaceContainerLow, radius = outer, center = compassCenter)
        drawCircle(
            color = colors.outlineVariant.copy(alpha = 0.7f),
            radius = outer,
            center = compassCenter,
            style = Stroke(width = 1.dp.toPx()),
        )

        for (index in 0 until 72) {
            val angle = index * 5f - heading
            val radians = Math.toRadians(angle.toDouble())
            val dx = sin(radians).toFloat()
            val dy = -cos(radians).toFloat()
            val isMajor = index % 9 == 0
            val isMedium = index % 3 == 0
            val length = when {
                isMajor -> 9.dp.toPx()
                isMedium -> 5.dp.toPx()
                else -> 3.dp.toPx()
            }
            val start = Offset(
                compassCenter.x + dx * (outer - length),
                compassCenter.y + dy * (outer - length),
            )
            val end = Offset(compassCenter.x + dx * outer, compassCenter.y + dy * outer)
            drawLine(
                color = if (isMajor) colors.onSurface else colors.outline,
                start = start,
                end = end,
                strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        directions.forEachIndexed { index, entry ->
            val bearing = entry.second
            val angle = bearing - heading
            val radians = Math.toRadians(angle.toDouble())
            val labelRadius = outer * 0.74f
            val position = Offset(
                compassCenter.x + sin(radians).toFloat() * labelRadius,
                compassCenter.y - cos(radians).toFloat() * labelRadius,
            )
            val isCardinal = index % 2 == 0
            val layout = textMeasurer.measure(
                text = AnnotatedString(entry.first),
                style = TextStyle(
                    color = if (isCardinal) colors.onSurface else colors.onSurfaceVariant,
                    fontSize = if (isCardinal) 13.sp else 9.sp,
                    fontWeight = if (isCardinal) FontWeight.Bold else FontWeight.Medium,
                ),
            )
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    position.x - layout.size.width / 2f,
                    position.y - layout.size.height / 2f,
                ),
            )
        }

        // Fixed caret at the top: the direction the wearer is facing.
        val markerY = compassCenter.y - outer + 6.dp.toPx()
        val marker = Path().apply {
            moveTo(compassCenter.x, markerY + 5.dp.toPx())
            lineTo(compassCenter.x - 4.dp.toPx(), markerY)
            lineTo(compassCenter.x + 4.dp.toPx(), markerY)
            close()
        }
        drawPath(marker, colors.primary)

        if (targetBearing != null) {
            val radians = Math.toRadians(GeoMath.normalizeDegrees(targetBearing - heading).toDouble())
            val position = Offset(
                compassCenter.x + sin(radians).toFloat() * outer * 0.89f,
                compassCenter.y - cos(radians).toFloat() * outer * 0.89f,
            )
            drawCircle(colors.tertiary, radius = 4.5.dp.toPx(), center = position)
            drawCircle(colors.background, radius = 1.8.dp.toPx(), center = position)
        }
    }
}
