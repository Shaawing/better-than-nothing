package com.shaawing.betterthannothing.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.data.DayLog
import com.shaawing.betterthannothing.ui.theme.Diner
import java.time.DayOfWeek

// Trophy geometry on a 24-unit grid (same as the mockups and launcher icon).
private val TrophyBody by lazy {
    PathParser().parsePathString("M7 4h10v5a5 5 0 0 1-10 0V4zM10 14h4v4h-4zM7 19h10v2H7z").toPath()
}
private val TrophyHandles by lazy {
    PathParser().parsePathString("M7 6H4a3 3 0 0 0 3 4M17 6h3a3 3 0 0 1-3 4").toPath()
}

/** Earned: mustard trophy with ink outline. Missed: dashed outline. */
@Composable
fun TrophyIcon(earned: Boolean, modifier: Modifier = Modifier.size(30.dp)) {
    val c = Diner.colors
    val description = if (earned) "Logged" else "Not logged"
    Canvas(modifier.semantics { contentDescription = description }) {
        scale(scale = size.minDimension / 24f, pivot = Offset.Zero) {
            if (earned) {
                drawPath(TrophyBody, c.mustard)
                val outline = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(TrophyBody, c.ink, style = outline)
                drawPath(TrophyHandles, c.ink, style = outline)
            } else {
                drawPath(
                    TrophyBody,
                    c.dashed,
                    style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 2f))),
                )
            }
        }
    }
}

/** Single-letter day initial. The en-AU locale's narrow names include dots ("Th."). */
private fun dayInitial(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> "M"
    DayOfWeek.TUESDAY -> "T"
    DayOfWeek.WEDNESDAY -> "W"
    DayOfWeek.THURSDAY -> "T"
    DayOfWeek.FRIDAY -> "F"
    DayOfWeek.SATURDAY -> "S"
    DayOfWeek.SUNDAY -> "S"
}

/** Rows of 7 trophies on wooden planks, with day initials underneath. */
@Composable
fun TrophyShelf(days: List<DayLog>, modifier: Modifier = Modifier) {
    val c = Diner.colors
    val plank = RoundedCornerShape(4.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        days.chunked(7).forEach { week ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            TrophyIcon(earned = day.logged)
                        }
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(plank)
                        .background(c.wood)
                        .border(2.dp, c.ink, plank),
                )
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        Text(
                            text = dayInitial(day.date.dayOfWeek),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = Diner.type.captionStrong.copy(fontSize = Diner.type.caption.fontSize),
                            color = c.textMuted,
                        )
                    }
                }
            }
        }
    }
}
