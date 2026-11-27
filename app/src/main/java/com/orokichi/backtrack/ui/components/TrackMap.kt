package com.orokichi.backtrack.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.MaterialTheme
import com.orokichi.backtrack.data.Track
import com.orokichi.backtrack.geo.GeoMath
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Heading-up route map drawn on a round canvas.
 *
 * The current position stays in the centre and the route rotates with the compass; the start
 * point is a white dot, the selected waypoint a coloured dot. [zoom] scales the route around the
 * centre (rotary bezel and pinch).
 */
@Composable
fun TrackMap(
    track: Track,
    originLatitude: Double,
    originLongitude: Double,
    heading: Float,
    targetLatitude: Double?,
    targetLongitude: Double?,
    zoom: Float,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()
    val northLabel = textMeasurer.measure(
        text = AnnotatedString("N"),
        style = TextStyle(
            color = colors.onSurfaceVariant,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        ),
    )

    Canvas(modifier) {
        val radius = size.minDimension / 2f
        val mapCenter = center

        drawCircle(colors.surfaceContainerLow, radius = radius, center = mapCenter)
        drawCircle(
            color = colors.outlineVariant.copy(alpha = 0.55f),
            radius = radius,
            center = mapCenter,
            style = Stroke(width = 1.dp.toPx()),
        )
        listOf(0.34f, 0.67f).forEach { fraction ->
            drawCircle(
                color = colors.outlineVariant.copy(alpha = 0.22f),
                radius = radius * fraction,
                center = mapCenter,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // Keep very short routes visible instead of zooming them off the screen.
        var maxDistance = 30.0
        track.points.forEach { point ->
            val (east, north) = GeoMath.toLocalMeters(
                point.latitude,
                point.longitude,
                originLatitude,
                originLongitude,
            )
            maxDistance = max(maxDistance, hypot(east, north))
        }
        val scale = ((radius * 0.68f) / maxDistance.toFloat()) * zoom

        fun project(latitude: Double, longitude: Double): Offset {
            val (east, north) = GeoMath.toLocalMeters(
                latitude,
                longitude,
                originLatitude,
                originLongitude,
            )
            return Offset(
                mapCenter.x + (east * scale).toFloat(),
                mapCenter.y - (north * scale).toFloat(),
            )
        }

        val clipCircle = Path().apply {
            addOval(Rect(center = mapCenter, radius = radius - 2.dp.toPx()))
        }
        clipPath(clipCircle) {
            rotate(degrees = -heading, pivot = mapCenter) {
                if (track.points.size >= 2) {
                    val route = Path()
                    track.points.forEachIndexed { index, point ->
                        val offset = project(point.latitude, point.longitude)
                        if (index == 0) {
                            route.moveTo(offset.x, offset.y)
                        } else {
                            route.lineTo(offset.x, offset.y)
                        }
                    }
                    drawPath(
                        path = route,
                        color = colors.primary,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }

                track.startPoint?.let { start ->
                    val offset = project(start.latitude, start.longitude)
                    drawCircle(
                        color = colors.background.copy(alpha = 0.6f),
                        radius = 8.dp.toPx(),
                        center = offset,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawCircle(color = androidx.compose.ui.graphics.Color.White, radius = 4.5.dp.toPx(), center = offset)
                }

                if (targetLatitude != null && targetLongitude != null) {
                    val offset = project(targetLatitude, targetLongitude)
                    drawCircle(colors.tertiary, radius = 4.5.dp.toPx(), center = offset)
                    drawCircle(colors.background, radius = 1.8.dp.toPx(), center = offset)
                }
            }
        }

        // North marker on the rim (rotates with the route).
        val northRadians = Math.toRadians(-heading.toDouble())
        val northPosition = Offset(
            mapCenter.x + sin(northRadians).toFloat() * radius * 0.80f,
            mapCenter.y - cos(northRadians).toFloat() * radius * 0.80f,
        )
        drawText(
            textLayoutResult = northLabel,
            topLeft = Offset(
                northPosition.x - northLabel.size.width / 2f,
                northPosition.y - northLabel.size.height / 2f,
            ),
        )

        // Current position, always pointing up because the map is heading-up.
        val arrow = Path().apply {
            moveTo(mapCenter.x, mapCenter.y - 9.dp.toPx())
            lineTo(mapCenter.x - 6.5.dp.toPx(), mapCenter.y + 7.dp.toPx())
            lineTo(mapCenter.x, mapCenter.y + 3.dp.toPx())
            lineTo(mapCenter.x + 6.5.dp.toPx(), mapCenter.y + 7.dp.toPx())
            close()
        }
        drawPath(
            path = arrow,
            color = colors.background,
            style = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round),
        )
        drawPath(path = arrow, color = colors.primary)
    }
}
