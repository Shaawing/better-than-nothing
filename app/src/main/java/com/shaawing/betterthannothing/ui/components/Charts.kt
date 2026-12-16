package com.shaawing.betterthannothing.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.shaawing.betterthannothing.data.WeightPoint
import java.time.LocalDate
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

/**
 * Weight over real time: x is the date between [from] and [to] (so gaps between weigh-ins show as
 * gaps), y is padded around the values. Tap or drag to pick the nearest weigh-in ([onSelect]);
 * the picked one gets the mustard dot, otherwise the latest does.
 */
@Composable
fun WeightHistoryChart(
    points: List<WeightPoint>,
    from: LocalDate,
    to: LocalDate,
    /** Values in the display unit, one per point. */
    values: List<Double>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth().height(180.dp),
    /** The y-range used (display unit), so the caller can label the axis. */
    yRange: Pair<Double, Double>,
) {
    val c = Diner.colors
    val totalDays = (to.toEpochDay() - from.toEpochDay()).coerceAtLeast(1).toFloat()
    fun xOf(i: Int, width: Float, inset: Float) =
        inset + (width - inset * 2) * ((points[i].date.toEpochDay() - from.toEpochDay()) / totalDays)
    fun nearest(x: Float, width: Float, inset: Float): Int? =
        points.indices.minByOrNull { kotlin.math.abs(xOf(it, width, inset) - x) }

    Canvas(
        modifier
            .pointerInput(points, from, to) {
                detectTapGestures { pos -> nearest(pos.x, size.width.toFloat(), 8.dp.toPx())?.let(onSelect) }
            }
            .pointerInput(points, from, to) {
                detectHorizontalDragGestures { change, _ ->
                    nearest(change.position.x, size.width.toFloat(), 8.dp.toPx())?.let(onSelect)
                }
            },
    ) {
        val (lo, hi) = yRange
        val range = (hi - lo).takeIf { it > 0 } ?: 1.0
        val inset = 8.dp.toPx()
        fun yOf(v: Double) = (size.height * (1 - (v - lo) / range)).toFloat()

        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        listOf(0f, 0.5f, 1f).forEach { f ->
            val y = (size.height * f).coerceIn(1f, size.height - 1f)
            drawLine(c.track, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), pathEffect = dash)
        }
        if (points.isEmpty()) return@Canvas

        val line = Path().apply {
            points.indices.forEach { i ->
                val x = xOf(i, size.width, inset)
                val y = yOf(values[i])
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        if (points.size > 1) {
            val fill = Path().apply {
                addPath(line)
                lineTo(xOf(points.lastIndex, size.width, inset), size.height)
                lineTo(xOf(0, size.width, inset), size.height)
                close()
            }
            drawPath(fill, c.ketchupWash)
            drawPath(line, c.ketchupStrong, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        // Small dots while there's room for them.
        if (points.size <= 60) {
            points.indices.forEach { i -> drawCircle(c.ketchupStrong, radius = 2.5.dp.toPx(), center = Offset(xOf(i, size.width, inset), yOf(values[i]))) }
        }
        val pick = selected?.takeIf { it in points.indices } ?: points.lastIndex
        val at = Offset(xOf(pick, size.width, inset), yOf(values[pick]))
        if (selected != null) drawLine(c.ink, Offset(at.x, 0f), Offset(at.x, size.height), strokeWidth = 1.dp.toPx(), pathEffect = dash)
        drawCircle(c.mustard, radius = 6.dp.toPx(), center = at)
        drawCircle(c.ink, radius = 6.dp.toPx(), center = at, style = Stroke(width = 2.dp.toPx()))
    }
}
