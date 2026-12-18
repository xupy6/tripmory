package dev.tripmory.feature.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.tripmory.R
import dev.tripmory.core.domain.map.FootprintPoint
import dev.tripmory.core.domain.map.FootprintTrip
import kotlin.math.cos
import kotlin.math.min

/**
 * Keyless local fallback for the footprint page: a schematic projection of
 * real GPS points and trip routes. It requires no AMap key and shows no base
 * map or geocoded names; the real AMap view replaces it when configured.
 */
@Composable
fun LocalFootprintMap(
    trips: List<FootprintTrip>,
    focusPlaceGroupId: String?,
    modifier: Modifier = Modifier,
) {
    val points = trips.flatMap { it.points }
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val variant = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        variant.copy(alpha = 0.55f),
                        surface.copy(alpha = 0.35f),
                    ),
                ),
            ),
    ) {
        if (points.isEmpty()) {
            Text(
                text = stringResource(R.string.map_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
            ) {
                val minLat = points.minOf { it.latitude }
                val maxLat = points.maxOf { it.latitude }
                val minLng = points.minOf { it.longitude }
                val maxLng = points.maxOf { it.longitude }
                val meanLat = (minLat + maxLat) / 2.0
                val cosLat = cos(Math.toRadians(meanLat)).coerceAtLeast(0.2)
                val xSpan = (maxLng - minLng) * cosLat
                val ySpan = maxLat - minLat
                val pad = 12.dp.toPx()
                val usableWidth = (size.width - pad * 2).coerceAtLeast(1f)
                val usableHeight = (size.height - pad * 2).coerceAtLeast(1f)
                val xScale = if (xSpan > 1e-9) usableWidth / xSpan.toFloat() else Float.MAX_VALUE
                val yScale = if (ySpan > 1e-9) usableHeight / ySpan.toFloat() else Float.MAX_VALUE
                val scale = when {
                    xScale == Float.MAX_VALUE && yScale == Float.MAX_VALUE -> 1f
                    xScale == Float.MAX_VALUE -> yScale
                    yScale == Float.MAX_VALUE -> xScale
                    else -> min(xScale, yScale)
                }
                val centerLng = (minLng + maxLng) / 2.0
                val centerLat = (minLat + maxLat) / 2.0

                fun project(point: FootprintPoint): Offset {
                    val x = size.width / 2f + ((point.longitude - centerLng) * cosLat).toFloat() * scale
                    val y = size.height / 2f - (point.latitude - centerLat).toFloat() * scale
                    return Offset(x, y)
                }

                // Very light grid so the schematic reads as a plot rather than a list.
                val gridColor = outline.copy(alpha = 0.35f)
                for (i in 1..3) {
                    val x = size.width * i / 4f
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                    val y = size.height * i / 4f
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                }

                trips.forEach { trip ->
                    val path = Path()
                    trip.points.forEachIndexed { index, point ->
                        val offset = project(point)
                        if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
                    }
                    if (trip.points.size >= 2) {
                        drawPath(
                            path = path,
                            color = primary.copy(alpha = 0.38f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }

                points.forEach { point ->
                    drawCircle(
                        color = primary.copy(alpha = 0.82f),
                        radius = 3.dp.toPx(),
                        center = project(point),
                    )
                }

                if (focusPlaceGroupId != null) {
                    points.filter { it.placeGroupId == focusPlaceGroupId }
                        .forEach { point ->
                            val center = project(point)
                            drawCircle(
                                color = Color.White.copy(alpha = 0.9f),
                                radius = 8.dp.toPx(),
                                center = center,
                            )
                            drawCircle(
                                color = primary,
                                radius = 5.5.dp.toPx(),
                                center = center,
                            )
                        }
                }
            }
        }
        Text(
            text = stringResource(R.string.map_local_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
        )
    }
}
