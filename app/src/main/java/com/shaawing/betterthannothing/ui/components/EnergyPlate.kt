package com.shaawing.betterthannothing.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shaawing.betterthannothing.ui.theme.Diner

/**
 * The energy "plate": a progress ring on a plate. Geometry is authored on a
 * 140-unit grid (matching the mockup) and scaled to the composable's size.
 */
@Composable
fun EnergyPlate(
    consumed: String,
    target: String,
    progress: Float,
    modifier: Modifier = Modifier.size(140.dp),
) {
    val c = Diner.colors
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "plateProgress",
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val unit = size.minDimension / 140f
            drawCircle(c.surfaceAlt, radius = 66f * unit)
            drawCircle(c.ink, radius = 66f * unit, style = Stroke(width = 2.dp.toPx()))

            val ringRadius = 52f * unit
            val ringWidth = 12f * unit
            drawCircle(c.surface, radius = ringRadius)
            drawCircle(c.track, radius = ringRadius, style = Stroke(width = ringWidth))
            if (animated > 0f) {
                drawArc(
                    color = c.ketchup,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    size = Size(ringRadius * 2, ringRadius * 2),
                    style = Stroke(width = ringWidth, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Five digits plus a comma ("13,500") needs a smaller size to stay inside the ring.
            val style = if (consumed.length > 5) Diner.type.number.copy(fontSize = 21.sp, lineHeight = 26.sp) else Diner.type.hero
            Text(consumed, style = style, color = c.ink)
            Text(target, style = Diner.type.caption, color = c.textMuted)
        }
    }
}
