// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

sealed interface RowTrailing {
    data object Chevron : RowTrailing
    data class Value(val text: String) : RowTrailing
    data class Toggle(val checked: Boolean, val onCheckedChange: (Boolean) -> Unit) : RowTrailing
}

@Composable
fun KhelaListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: RowTrailing = RowTrailing.Chevron,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(KhelaRadius.r12)
    val effectiveClick: (() -> Unit)? = when {
        !enabled -> null
        trailing is RowTrailing.Toggle -> ({ trailing.onCheckedChange(!trailing.checked) })
        else -> onClick
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.55f)
            .clip(shape)
            .background(KhelaColors.Surface1)
            .border(
                width = if (focused) KhelaSize.focusRing else 1.dp,
                color = if (focused) KhelaColors.Accent else KhelaColors.LineSubtle,
                shape = shape,
            )
            .then(
                if (effectiveClick != null) {
                    Modifier
                        .focusable(interactionSource = interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = if (trailing is RowTrailing.Toggle) Role.Switch else Role.Button,
                            onClick = effectiveClick,
                        )
                } else {
                    Modifier
                },
            )
            .defaultMinSize(minHeight = if (subtitle != null) 56.dp else KhelaSize.listRowMin)
            .padding(start = KhelaSpace.s12, end = 14.dp, top = KhelaSpace.s8, bottom = KhelaSpace.s8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
    ) {
        if (leadingIcon != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(KhelaRadius.r8))
                    .background(KhelaColors.Surface2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = KhelaColors.TextSecondary,
                    modifier = Modifier.size(KhelaSize.icon),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = KhelaType.body,
                color = KhelaColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = KhelaType.bodySmall,
                    color = KhelaColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        when (trailing) {
            is RowTrailing.Chevron -> Icon(
                imageVector = KhelaIcons.ChevronRight,
                contentDescription = null,
                tint = KhelaColors.TextTertiary,
                modifier = Modifier.size(KhelaSize.icon),
            )
            is RowTrailing.Value -> Text(
                text = trailing.text,
                style = KhelaType.label,
                color = KhelaColors.TextSecondary,
                maxLines = 1,
            )
            is RowTrailing.Toggle -> KhelaToggle(
                checked = trailing.checked,
                onCheckedChange = trailing.onCheckedChange,
                enabled = enabled,
            )
        }
    }
}

@Composable
fun KhelaToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val pill = RoundedCornerShape(percent = 50)
    val knobX by animateDpAsState(
        targetValue = if (checked) 17.dp else 3.dp,
        animationSpec = tween(durationMillis = KhelaMotion.standardMs, easing = KhelaMotion.easing),
        label = "toggleKnob",
    )
    val trackColor = if (checked) KhelaColors.Accent else KhelaColors.Surface3
    val knobColor = if (checked) KhelaColors.OnAccent else KhelaColors.TextSecondary

    Box(
        modifier = modifier
            .size(KhelaSize.toggleWidth, KhelaSize.toggleHeight)
            .clip(pill)
            .background(trackColor)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobX)
                .size(14.dp)
                .clip(CircleShape)
                .background(knobColor),
        )
    }
}

@Composable
fun KhelaSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = KhelaType.label, color = KhelaColors.TextSecondary)
            Text(text = valueText, style = KhelaType.label, color = KhelaColors.TextPrimary)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val newFrac = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + newFrac * span)
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(4.dp)
                        .background(KhelaColors.Accent),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(14.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(KhelaColors.TextPrimary),
                )
            }
        }
    }
}

@Composable
fun KhelaToast(
    text: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector = KhelaIcons.Check,
) {
    val pill = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .clip(pill)
            .background(KhelaColors.BgRaised.copy(alpha = 0.90f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), pill)
            .padding(horizontal = KhelaSpace.s16, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = KhelaColors.Accent,
            modifier = Modifier.size(if (subtitle != null) 18.dp else 14.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(text = text, style = KhelaType.label, color = KhelaColors.TextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle.uppercase(),
                    style = KhelaType.meta,
                    color = KhelaColors.TextSecondary,
                )
            }
        }
    }
}
