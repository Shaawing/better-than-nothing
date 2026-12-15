package com.shaawing.betterthannothing.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.ui.theme.Diner

/** Maps a series onto the canvas: x evenly spaced within [inset], y scaled to [lo, hi]. */
private fun DrawScope.seriesPath(values: List<Double>, lo: Double, hi: Double, inset: Float): Path {
    val width = size.width - inset * 2
    val range = (hi - lo).takeIf { it > 0 } ?: 1.0
    return Path().apply {
        values.forEachIndexed { i, v ->
            val x = inset + width * i / (values.size - 1)
            val y = (size.height * (1 - (v - lo) / range)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
}

/** Weight trend: ketchup line over a pale wash, dashed gridlines, mustard "today" dot. */
@Composable
fun WeightChart(values: List<Double>, modifier: Modifier = Modifier.fillMaxWidth().height(120.dp)) {
    val c = Diner.colors
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max()
        val pad = ((max - min) * 0.2).coerceAtLeast(0.5)
        val lo = min - pad
        val hi = max + pad
        val dotRadius = 5.dp.toPx()
        val inset = dotRadius + 2.dp.toPx()

        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        listOf(0.25f, 0.5f, 0.75f).forEach { f ->
            drawLine(
                color = c.track,
                start = Offset(0f, size.height * f),
                end = Offset(size.width, size.height * f),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash,
            )
        }

        val line = seriesPath(values, lo, hi, inset)
        val fill = Path().apply {
            addPath(line)
            lineTo(size.width - inset, size.height)
            lineTo(inset, size.height)
            close()
        }
        drawPath(fill, c.ketchupWash)
        drawPath(line, c.ketchupStrong, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        val lastY = (size.height * (1 - (values.last() - lo) / (hi - lo))).toFloat()
        val last = Offset(size.width - inset, lastY)
        drawCircle(c.mustard, radius = dotRadius, center = last)
        drawCircle(c.ink, radius = dotRadius, center = last, style = Stroke(width = 2.dp.toPx()))
    }
}

/** Tiny trend line for summary cards. */
@Composable
fun Sparkline(
    values: List<Double>,
    color: Color,
    modifier: Modifier = Modifier.size(width = 40.dp, height = 20.dp),
) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val stroke = 2.dp.toPx()
        drawPath(
            seriesPath(values, values.min(), values.max(), inset = stroke),
            color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
