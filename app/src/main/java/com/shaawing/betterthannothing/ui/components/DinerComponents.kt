package com.shaawing.betterthannothing.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens

/**
 * Solid offset "shadow": a flat ink shape drawn below the element. No blur, so it
 * costs about the same as a border. Reserve the space with bottom padding.
 */
fun Modifier.hardShadow(color: Color, radius: Dp, offset: Dp): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        topLeft = Offset(0f, offset.toPx()),
        size = size,
        cornerRadius = CornerRadius(radius.toPx()),
    )
}

/** Cream card with an ink outline and a solid drop shadow. */
@Composable
fun DinerCard(
    modifier: Modifier = Modifier,
    radius: Dp = DinerDimens.cardRadius,
    shadow: Dp = DinerDimens.shadow,
    color: Color = Diner.colors.surface,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ink = Diner.colors.ink
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = modifier
            .padding(bottom = shadow)
            .hardShadow(ink, radius, shadow)
            .clip(shape)
            .background(color)
            .border(DinerDimens.outline, ink, shape)
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

/** Small uppercase label, e.g. "ENERGY". */
@Composable
fun DinerLabel(text: String, modifier: Modifier = Modifier, color: Color = Diner.colors.textMuted) {
    Text(text = text.uppercase(), modifier = modifier, style = Diner.type.label, color = color)
}

/** Outlined rounded pill, e.g. the streak badge. */
@Composable
fun DinerPill(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Diner.colors.mustard,
    @DrawableRes leadingImage: Int? = null,
) {
    val ink = Diner.colors.ink
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(color)
            .border(DinerDimens.outline, ink, CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (leadingImage != null) {
            Image(painterResource(leadingImage), contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Text(text, style = Diner.type.captionStrong, color = ink)
    }
}

/** The "Better than nothing" badge shown once anything is logged today. */
@Composable
fun BetterThanNothingBadge(modifier: Modifier = Modifier) {
    DinerPill(text = "Better than nothing", modifier = modifier, leadingImage = R.drawable.ic_trophy_badge)
}

/** Friendly hint in a dashed outline. */
@Composable
fun DashedHintCard(text: String, modifier: Modifier = Modifier) {
    val dashed = Diner.colors.dashed
    Box(
        modifier = modifier
            .drawBehind {
                val stroke = DinerDimens.outline.toPx()
                drawRoundRect(
                    color = dashed,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(16.dp.toPx()),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                    ),
                )
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(text, style = Diner.type.bodySmall, color = Diner.colors.textBodyMuted)
    }
}

/** Flat stat tile (no shadow), e.g. "AVG ENERGY / 8,290 kJ". */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val c = Diner.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(c.surfaceAlt)
            .border(DinerDimens.outline, c.ink, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        DinerLabel(label, color = Color(0xFF6A5646))
        Text(value, style = Diner.type.number.copy(fontSize = 22.sp, lineHeight = 28.sp), color = c.ink)
    }
}

/**
 * Big quick-log button. Sinks into its shadow while pressed: a cheap translate,
 * no elevation animation.
 */
@Composable
fun QuickLogButton(
    label: String,
    @DrawableRes icon: Int,
    container: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ink = Diner.colors.ink
    val shadow = DinerDimens.buttonShadow
    val radius = DinerDimens.buttonRadius
    val shape = RoundedCornerShape(radius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .padding(bottom = shadow)
            .hardShadow(ink, radius, shadow)
            .graphicsLayer { translationY = if (pressed) shadow.toPx() else 0f }
            .clip(shape)
            .background(container)
            .border(DinerDimens.outline, ink, shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = contentColor),
                role = Role.Button,
                onClick = onClick,
            )
            .height(84.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = contentColor, modifier = Modifier.size(24.dp))
            Text(label, style = Diner.type.bodyStrong, color = contentColor)
        }
    }
}

/** Pill-shaped segmented choice, e.g. kg | lb. Fixed-width segments so stacked rows line up. */
@Composable
fun <T> DinerSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    segmentWidth: Dp = 64.dp,
) {
    val c = Diner.colors
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(CircleShape)
            .border(DinerDimens.outline, c.ink, CircleShape)
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .width(segmentWidth)
                    .heightIn(min = 48.dp)
                    .background(if (isSelected) c.mustard else c.surface)
                    .selectable(selected = isSelected, onClick = { onSelect(value) }, role = Role.RadioButton),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = Diner.type.bodyStrong, color = c.ink)
            }
            if (index < options.lastIndex) {
                Box(Modifier.width(DinerDimens.outline).fillMaxHeight().background(c.ink))
            }
        }
    }
}
