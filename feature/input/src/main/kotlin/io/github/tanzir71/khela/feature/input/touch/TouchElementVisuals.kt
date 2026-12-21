// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input.touch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaType
import io.github.tanzir71.khela.feature.input.DpadState
import kotlin.math.roundToInt

/**
 * Stateless visual rendering for a single touch control element (S05 & S07).
 */
@Composable
internal fun TouchElementVisual(
    meta: TouchElementMeta,
    scale: Float,
    opacity: Float,
    pressed: Boolean,
    modifier: Modifier = Modifier,
    dpadState: DpadState = DpadState(),
    stickOffset: Offset = Offset.Zero,
    fastForwardActive: Boolean = false,
) {
    val w = meta.baseWidth * scale
    val h = meta.baseHeight * scale
    val effectiveAlpha = opacity.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .size(w, h)
            .alpha(if (effectiveAlpha <= 0.01f) 0f else effectiveAlpha),
        contentAlignment = Alignment.Center,
    ) {
        when (meta.kind) {
            TouchElementKind.DPAD -> DpadVisual(
                size = w,
                state = dpadState,
            )
            TouchElementKind.STICK -> AnalogStickVisual(
                size = w,
                stickOffset = stickOffset,
                pressed = pressed,
            )
            TouchElementKind.FACE -> {
                val fill = if (pressed) KhelaColors.AccentTint else KhelaColors.Frost
                val stroke = if (pressed) KhelaColors.Accent else KhelaColors.TouchStroke
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(fill)
                        .border(1.dp, stroke, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = meta.label,
                        style = KhelaType.heading,
                        color = if (pressed) KhelaColors.Accent else KhelaColors.TextPrimary,
                    )
                }
            }
            TouchElementKind.SHOULDER -> {
                val pill = RoundedCornerShape(percent = 50)
                val fill = if (pressed) KhelaColors.AccentTint else KhelaColors.Frost
                val stroke = if (pressed) KhelaColors.Accent else KhelaColors.TouchStroke
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(pill)
                        .background(fill)
                        .border(1.dp, stroke, pill),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = meta.label,
                        style = KhelaType.label,
                        color = if (pressed) KhelaColors.Accent else KhelaColors.TextPrimary,
                    )
                }
            }
            TouchElementKind.SMALL -> {
                val pill = RoundedCornerShape(percent = 50)
                val fill = if (pressed) KhelaColors.AccentTint else KhelaColors.Frost
                val stroke = if (pressed) KhelaColors.Accent else KhelaColors.TouchStroke
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(pill)
                        .background(fill)
                        .border(1.dp, stroke, pill),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = meta.label.uppercase(),
                        style = KhelaType.meta,
                        color = if (pressed) KhelaColors.Accent else KhelaColors.TextPrimary,
                    )
                }
            }
            TouchElementKind.MENU -> {
                val fill = if (pressed) KhelaColors.AccentTint else KhelaColors.Frost
                val stroke = if (pressed) KhelaColors.Accent else KhelaColors.TouchStroke
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(fill)
                        .border(1.dp, stroke, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KhelaIcons.Pause,
                        contentDescription = "Menu",
                        tint = if (pressed) KhelaColors.Accent else KhelaColors.TextPrimary,
                        modifier = Modifier.size(16.dp * scale),
                    )
                }
            }
            TouchElementKind.FAST_FORWARD -> {
                val active = pressed || fastForwardActive
                val fill = if (active) KhelaColors.AccentTint else KhelaColors.Frost
                val stroke = if (active) KhelaColors.Accent else KhelaColors.TouchStroke
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(fill)
                        .border(1.dp, stroke, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KhelaIcons.FastForward,
                        contentDescription = "Fast-forward",
                        tint = if (active) KhelaColors.Accent else KhelaColors.TextPrimary,
                        modifier = Modifier.size(16.dp * scale),
                    )
                }
            }
        }
    }
}

@Composable
private fun DpadVisual(
    size: Dp,
    state: DpadState,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val arm = w * 0.34f
        val offset = (w - arm) / 2f
        val corner = CornerRadius(arm * 0.22f, arm * 0.22f)
        val strokeWidth = 1.dp.toPx()

        // Vertical bar
        drawRoundRect(
            color = KhelaColors.Frost,
            topLeft = Offset(offset, 0f),
            size = Size(arm, h),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = KhelaColors.TouchStroke,
            topLeft = Offset(offset, 0f),
            size = Size(arm, h),
            cornerRadius = corner,
            style = Stroke(width = strokeWidth),
        )

        // Horizontal bar
        drawRoundRect(
            color = KhelaColors.Frost,
            topLeft = Offset(0f, offset),
            size = Size(w, arm),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = KhelaColors.TouchStroke,
            topLeft = Offset(0f, offset),
            size = Size(w, arm),
            cornerRadius = corner,
            style = Stroke(width = strokeWidth),
        )

        // Active directional highlights
        val highlight = KhelaColors.Accent.copy(alpha = 0.35f)
        val armLen = offset
        if (state.up) {
            drawRoundRect(highlight, Offset(offset, 0f), Size(arm, armLen), corner)
        }
        if (state.down) {
            drawRoundRect(highlight, Offset(offset, h - armLen), Size(arm, armLen), corner)
        }
        if (state.left) {
            drawRoundRect(highlight, Offset(0f, offset), Size(armLen, arm), corner)
        }
        if (state.right) {
            drawRoundRect(highlight, Offset(w - armLen, offset), Size(armLen, arm), corner)
        }
    }
}

@Composable
private fun AnalogStickVisual(
    size: Dp,
    stickOffset: Offset,
    pressed: Boolean,
) {
    val nubSize = size * 0.42f
    val maxTravel = (size - nubSize) / 2f
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(KhelaColors.Frost.copy(alpha = 0.10f))
            .border(1.dp, if (pressed) KhelaColors.Accent else KhelaColors.TouchStroke, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .offset {
                    val travelPx = maxTravel.toPx()
                    IntOffset(
                        x = (stickOffset.x * travelPx).roundToInt(),
                        y = (stickOffset.y * travelPx).roundToInt(),
                    )
                }
                .size(nubSize)
                .clip(CircleShape)
                .background(if (pressed) KhelaColors.AccentTint else KhelaColors.Frost)
                .border(1.dp, if (pressed) KhelaColors.Accent else KhelaColors.TouchStroke, CircleShape),
        )
    }
}
