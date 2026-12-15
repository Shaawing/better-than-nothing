package com.shaawing.betterthannothing.ui.today

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shaawing.betterthannothing.data.TodaySummary
import com.shaawing.betterthannothing.data.nothingYetCopy
import com.shaawing.betterthannothing.ui.components.DinerCard
import com.shaawing.betterthannothing.ui.components.TrophyStyle
import com.shaawing.betterthannothing.ui.components.drawTrophy
import com.shaawing.betterthannothing.ui.components.rememberReduceMotion
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerColors
import kotlin.math.PI
import kotlin.math.sin

/** Shown instead of the energy card until anything is logged today. */
@Composable
fun NothingYetCard(summary: TodaySummary, modifier: Modifier = Modifier) {
    val c = Diner.colors
    val t = Diner.type
    val copy = remember(summary.date, summary.streak) { nothingYetCopy(summary.date, summary.streak) }
    DinerCard(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        NappingTrophy(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 200.dp, height = 116.dp),
        )
        Text(
            copy.title,
            style = t.cardTitle,
            color = c.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            copy.line,
            style = t.bodySmall,
            color = c.textBodyMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A trophy asleep on a diner couch, with drifting z's. Drawn on a 180×104 grid. */
@Composable
private fun NappingTrophy(modifier: Modifier) {
    val c = Diner.colors
    val reduceMotion = rememberReduceMotion()
    Box(modifier.semantics { contentDescription = "A trophy asleep on a couch" }) {
        Canvas(Modifier.matchParentSize()) { drawCouchScene(c) }

        // z's drift up from the trophy's head (left end, on the pillow).
        val transition = rememberInfiniteTransition(label = "zzz")
        listOf(Triple(0, 13.sp, 0), Triple(1, 17.sp, 18), Triple(2, 22.sp, 38)).forEach { (i, size, dx) ->
            val p = if (reduceMotion) {
                0.5f
            } else {
                transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2_400, easing = LinearEasing),
                        initialStartOffset = StartOffset(i * 800),
                    ),
                    label = "z$i",
                ).value
            }
            Text(
                "z",
                style = Diner.type.cardTitle.copy(fontSize = size),
                color = c.textMuted,
                modifier = Modifier
                    .offset(x = (58 + dx).dp, y = (18 - i * 10).dp)
                    .clearAndSetSemantics { }
                    .graphicsLayer {
                        translationY = -p * 14.dp.toPx()
                        alpha = sin(PI * p).toFloat()
                    },
            )
        }
    }
}

private fun DrawScope.drawCouchScene(c: DinerColors) {
    val u = size.width / 180f
    val outline = Stroke(width = 2f * u)
    fun rr(l: Float, t: Float, r: Float, b: Float, radius: Float, fill: androidx.compose.ui.graphics.Color) {
        val tl = Offset(l * u, t * u)
        val s = Size((r - l) * u, (b - t) * u)
        drawRoundRect(fill, tl, s, CornerRadius(radius * u))
        drawRoundRect(c.ink, tl, s, CornerRadius(radius * u), style = outline)
    }

    // Floor shadow.
    drawOval(c.track, Offset(14f * u, 96f * u), Size(152f * u, 8f * u))
    // Couch: back, seat, cushion, then arms in front.
    rr(26f, 24f, 154f, 66f, 14f, c.ketchup)
    rr(20f, 60f, 160f, 92f, 10f, c.ketchup)
    rr(32f, 56f, 148f, 70f, 7f, c.mustard)
    rr(8f, 46f, 38f, 94f, 12f, c.ketchup)
    rr(142f, 46f, 172f, 94f, 12f, c.ketchup)
    // Legs.
    drawRect(c.ink, Offset(24f * u, 92f * u), Size(6f * u, 7f * u))
    drawRect(c.ink, Offset(150f * u, 92f * u), Size(6f * u, 7f * u))
    // Pillow (cream in every theme, so it never reads as a hole on dark surfaces).
    drawOval(androidx.compose.ui.graphics.Color(0xFFFFF8EC), Offset(36f * u, 41f * u), Size(32f * u, 17f * u))
    drawOval(c.ink, Offset(36f * u, 41f * u), Size(32f * u, 17f * u), style = outline)

    // The trophy, lying down: rotated so the cup rests its "head" on the pillow
    // and its side sits on the cushion (top edge at y = 56).
    val box = 62f * u
    translate(left = 90f * u - box / 2, top = 35.5f * u - box / 2) {
        rotate(degrees = -90f, pivot = Offset(box / 2, box / 2)) {
            drawTrophy(TrophyStyle.Earned, c, strokeUnits = 1.6f, box = box)
        }
    }
}
