package com.shaawing.betterthannothing.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.ui.components.DinerButton
import com.shaawing.betterthannothing.ui.components.DinerLabel
import com.shaawing.betterthannothing.ui.components.TrophyStyle
import com.shaawing.betterthannothing.ui.components.drawTrophy

/** First-launch screen: pick a colour theme. Rendered in the highlighted theme, so it previews live. */
@Composable
fun ThemePickerScreen(selected: AppTheme, onSelect: (AppTheme) -> Unit, onConfirm: () -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DinerDimens.screenPadding, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(DinerDimens.sectionGap),
    ) {
        Column {
            DinerLabel("Welcome to")
            Text("Better Than Nothing", style = t.screenTitle, color = c.ink)
        }
        Text(
            "First things first: pick a booth. You can change it any time in Settings. It's not that deep.",
            style = t.body,
            color = c.textBodyMuted,
        )
        ThemeGrid(selected, onSelect)
        DinerButton("Let's go", onClick = onConfirm, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
    }
}

/** 2×2 grid of theme cards, each a mini preview in its own colours. */
@Composable
fun ThemeGrid(selected: AppTheme, onSelect: (AppTheme) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppTheme.entries.chunked(2).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { theme ->
                    ThemeCard(theme, selected == theme, { onSelect(theme) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(theme: AppTheme, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val p = theme.colors // the card always shows its own palette
    val current = Diner.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .background(p.surface)
            .border(if (isSelected) 4.dp else 2.dp, if (isSelected) current.ketchupStrong else p.ink, shape)
            .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton),
    ) {
        Box {
            MiniPreview(theme, Modifier.fillMaxWidth().height(92.dp))
            if (isSelected) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(current.ketchupStrong),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(12.dp)) {
                        val w = size.width
                        drawLine(current.onKetchup, Offset(w * 0.1f, w * 0.55f), Offset(w * 0.4f, w * 0.85f), 2.5.dp.toPx(), StrokeCap.Round)
                        drawLine(current.onKetchup, Offset(w * 0.4f, w * 0.85f), Offset(w * 0.92f, w * 0.15f), 2.5.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(theme.label, style = Diner.type.cardTitle, color = p.ink)
            Text(theme.tagline, style = Diner.type.caption, color = p.textBodyMuted)
        }
    }
}

/** A tiny Today screen: plate ring, trophy and the three log buttons, in [theme]'s colours. */
@Composable
private fun MiniPreview(theme: AppTheme, modifier: Modifier) {
    val p = theme.colors
    Canvas(modifier) {
        val u = size.height / 92f
        drawRect(p.background)
        // Plate ring.
        val center = Offset(34f * u, 40f * u)
        drawCircle(p.surfaceAlt, 24f * u, center)
        drawCircle(p.ink, 24f * u, center, style = Stroke(1.5f * u))
        drawCircle(p.track, 17f * u, center, style = Stroke(6f * u))
        drawArc(
            p.ketchup, -90f, 250f, false,
            topLeft = Offset(center.x - 17f * u, center.y - 17f * u),
            size = Size(34f * u, 34f * u),
            style = Stroke(6f * u, cap = StrokeCap.Round),
        )
        // Trophy.
        translate(left = size.width - 52f * u, top = 14f * u) {
            drawTrophy(TrophyStyle.Earned, p, strokeUnits = 1.8f, box = 36f * u)
        }
        // Three log buttons with solid shadows.
        val bw = (size.width - 16f * u * 2 - 8f * u * 2) / 3
        listOf(p.ketchupStrong, p.mustard, p.mint).forEachIndexed { i, color ->
            val tl = Offset(16f * u + i * (bw + 8f * u), 70f * u)
            val s = Size(bw, 14f * u)
            drawRoundRect(p.shadow, tl + Offset(0f, 2.5f * u), s, CornerRadius(5f * u))
            drawRoundRect(color, tl, s, CornerRadius(5f * u))
            drawRoundRect(p.ink, tl, s, CornerRadius(5f * u), style = Stroke(1.5f * u))
        }
    }
}
