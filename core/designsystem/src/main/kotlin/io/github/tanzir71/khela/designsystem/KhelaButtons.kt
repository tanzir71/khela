// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class KhelaButtonType { Primary, Secondary, Ghost }

@Composable
fun KhelaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: KhelaButtonType = KhelaButtonType.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = KhelaSize.button,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "buttonScale",
    )

    val shape = RoundedCornerShape(percent = 50)
    val bgColor = when (type) {
        KhelaButtonType.Primary -> KhelaColors.Accent
        KhelaButtonType.Secondary -> KhelaColors.Surface2
        KhelaButtonType.Ghost -> Color.Transparent
    }
    val contentColor = when (type) {
        KhelaButtonType.Primary -> KhelaColors.OnAccent
        KhelaButtonType.Secondary, KhelaButtonType.Ghost -> KhelaColors.TextPrimary
    }
    val focusRingColor = when (type) {
        KhelaButtonType.Primary -> KhelaColors.TextPrimary
        else -> KhelaColors.Accent
    }

    val ringModifier = if (focused) {
        Modifier
            .border(KhelaSize.focusRing, focusRingColor, shape)
            .padding(if (type == KhelaButtonType.Primary) 2.dp else 0.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.4f)
            .then(ringModifier)
            .clip(shape)
            .background(bgColor)
            .then(
                if (type == KhelaButtonType.Secondary) {
                    Modifier.border(1.dp, KhelaColors.LineSubtle, shape)
                } else {
                    Modifier
                },
            )
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .height(height)
            .padding(PaddingValues(start = 16.dp, end = 18.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(KhelaSize.iconInButton),
                )
            }
            Text(
                text = text,
                style = KhelaType.button,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun KhelaChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(percent = 50)
    val bgColor = if (selected) KhelaColors.Surface3 else Color.Transparent
    val borderColor = when {
        focused -> KhelaColors.Accent
        selected -> KhelaColors.LineStrong
        else -> KhelaColors.LineSubtle
    }
    val textColor = if (selected || focused) KhelaColors.TextPrimary else KhelaColors.TextSecondary

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(if (focused) KhelaSize.focusRing else 1.dp, borderColor, shape)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .height(KhelaSize.chip)
            .padding(horizontal = KhelaSpace.s12),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = KhelaType.label,
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
fun <T> KhelaSegmentedControl(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pill = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .clip(pill)
            .background(KhelaColors.SegmentTrack)
            .border(1.dp, KhelaColors.LineSubtle, pill)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (option in options) {
            val isSelected = option == selected
            val interactionSource = remember { MutableInteractionSource() }
            val focused by interactionSource.collectIsFocusedAsState()
            Box(
                modifier = Modifier
                    .clip(pill)
                    .background(if (isSelected) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                    .then(
                        if (focused) Modifier.border(KhelaSize.focusRing, KhelaColors.Accent, pill)
                        else Modifier,
                    )
                    .focusable(interactionSource = interactionSource)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    )
                    .defaultMinSize(minHeight = 28.dp)
                    .padding(horizontal = KhelaSpace.s12, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelOf(option),
                    style = KhelaType.label,
                    color = if (isSelected) KhelaColors.TextPrimary else KhelaColors.TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
