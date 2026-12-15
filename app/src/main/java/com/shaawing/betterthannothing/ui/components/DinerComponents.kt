package com.shaawing.betterthannothing.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import com.shaawing.betterthannothing.data.todayBadgeLine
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.LogKind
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
    /** Makes the whole card tappable (ripple clipped to the card, not its shadow). */
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ink = Diner.colors.ink
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = modifier
            .padding(bottom = shadow)
            .hardShadow(Diner.colors.shadow, radius, shadow)
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick) else Modifier)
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
        Text(text, style = Diner.type.captionStrong, color = Diner.colors.onAccent)
    }
}

/**
 * Today's combined badge, once anything is logged: a full-width ticket labelled TODAY. The
 * mustard half holds the day's trophy (metal + stickers) and a headline that gets more
 * encouraging with each kind logged; an ink divider leads to the streak in its tier styling.
 */
@Composable
fun TodayBadge(kinds: Set<LogKind>, streak: Int, modifier: Modifier = Modifier) {
    val c = Diner.colors
    val t = Diner.type
    val shape = RoundedCornerShape(18.dp)
    val count = kinds.size
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = DinerDimens.buttonShadow)
            .hardShadow(c.shadow, 18.dp, DinerDimens.buttonShadow)
            .height(IntrinsicSize.Min)
            .clip(shape)
            .border(DinerDimens.outline, c.ink, shape)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(c.mustard)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LoggedTrophy(TrophyStyle.Earned, kinds, trophySize = 30.dp, stickerSize = 14.dp, lines = c.onAccent)
            Column(Modifier.weight(1f)) {
                Text("TODAY · $count OF 3", style = t.label.copy(fontSize = 10.sp, lineHeight = 13.sp), color = c.onAccent)
                Crossfade(targetState = todayBadgeLine(count), animationSpec = tween(250), label = "todayLine") { line ->
                    Text(line, style = t.cardTitle.copy(fontSize = 15.sp, lineHeight = 18.sp), color = c.onAccent)
                }
            }
        }
        if (streak > 0) {
            Box(
                Modifier
                    .width(DinerDimens.outline)
                    .fillMaxHeight()
                    .background(c.ink),
            )
            StreakBadge(streak, embedded = true, scale = 0.95f, modifier = Modifier.fillMaxHeight())
        }
    }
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
        DinerLabel(label, color = c.textMuted)
        Text(value, style = Diner.type.number.copy(fontSize = 22.sp, lineHeight = 28.sp), color = c.ink)
    }
}

/**
 * Outlined button with a solid shadow that it sinks into while pressed
 * (a cheap translate, no elevation animation). Base for all Diner buttons.
 */
@Composable
fun ShadowButton(
    onClick: () -> Unit,
    container: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    radius: Dp = DinerDimens.buttonRadius,
    shadow: Dp = DinerDimens.buttonShadow,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val ink = Diner.colors.ink
    val shape = RoundedCornerShape(radius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .padding(bottom = shadow)
            .hardShadow(Diner.colors.shadow, radius, shadow)
            .graphicsLayer {
                translationY = if (pressed) shadow.toPx() else 0f
                alpha = if (enabled) 1f else 0.5f
            }
            .clip(shape)
            .background(container)
            .border(DinerDimens.outline, ink, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = ripple(color = contentColor),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Big icon + label button for the Today screen. */
@Composable
fun QuickLogButton(
    label: String,
    @DrawableRes icon: Int,
    container: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ShadowButton(onClick, container, contentColor, modifier.height(84.dp + DinerDimens.buttonShadow)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = contentColor, modifier = Modifier.size(24.dp))
            Text(label, style = Diner.type.bodyStrong, color = contentColor)
        }
    }
}

/** Full-width primary action, e.g. "Log it". */
@Composable
fun DinerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = Diner.colors.ketchupStrong,
    contentColor: Color = Diner.colors.onKetchup,
    enabled: Boolean = true,
) {
    ShadowButton(onClick, container, contentColor, modifier.height(56.dp + DinerDimens.buttonShadow), enabled = enabled) {
        Text(text, style = Diner.type.bodyStrong.copy(fontSize = 16.sp), color = contentColor)
    }
}

/** Selectable pill, e.g. a meal slot or a duration. */
@Composable
fun DinerChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 14.dp,
) {
    val c = Diner.colors
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(if (selected) c.mustard else c.surface)
            .border(DinerDimens.outline, c.ink, CircleShape)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Diner.type.bodyStrong, color = if (selected) c.onAccent else c.ink, maxLines = 1)
    }
}

/** Outlined single-line text field in the Diner style. */
@Composable
fun DinerTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    suffix: String? = null,
    textStyle: TextStyle = Diner.type.body,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val c = Diner.colors
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.semantics { contentDescription = label },
        textStyle = textStyle.copy(color = c.ink),
        cursorBrush = SolidColor(c.ink),
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .clip(shape)
                    .background(c.surface)
                    .border(DinerDimens.outline, if (isError) c.ketchupStrong else c.ink, shape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = textStyle, color = c.textMuted, maxLines = 1)
                    inner()
                }
                if (suffix != null) Text(suffix, style = Diner.type.bodyStrong, color = c.textMuted)
            }
        },
    )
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
                Text(label, style = Diner.type.bodyStrong, color = if (isSelected) c.onAccent else c.ink)
            }
            if (index < options.lastIndex) {
                Box(Modifier.width(DinerDimens.outline).fillMaxHeight().background(c.ink))
            }
        }
    }
}

/** Pill-shaped on/off switch: mustard when on, ink outline, 48dp touch target. */
@Composable
fun DinerSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Diner.colors
    Box(
        modifier = modifier
            .size(width = 64.dp, height = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = 56.dp, height = 32.dp)
                .clip(CircleShape)
                .background(if (checked) c.mustard else c.surfaceAlt)
                .border(DinerDimens.outline, c.ink, CircleShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .offset(x = if (checked) 26.dp else 2.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (checked) c.onAccent else c.ink),
            )
        }
    }
}
