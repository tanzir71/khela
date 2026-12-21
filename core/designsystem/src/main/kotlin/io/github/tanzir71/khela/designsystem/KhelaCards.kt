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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage

enum class StatusDotTone { Ok, Warn, Neutral }

@Composable
fun KhelaStatusDot(
    tone: StatusDotTone,
    modifier: Modifier = Modifier,
) {
    val color = when (tone) {
        StatusDotTone.Ok -> KhelaColors.Accent
        StatusDotTone.Warn -> KhelaColors.Warn
        StatusDotTone.Neutral -> KhelaColors.TextTertiary
    }
    Box(
        modifier = modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun KhelaPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(KhelaRadius.r16)
    Column(
        modifier = modifier
            .clip(shape)
            .background(KhelaColors.CardOverlay)
            .border(1.dp, KhelaColors.LineSubtle, shape),
        content = content,
    )
}

@Composable
fun KhelaPanelDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = Color.White.copy(alpha = 0.07f),
    )
}

@Composable
fun KhelaGameCard(
    title: String,
    systemShortName: String,
    metaLine: String,
    coverModel: Any?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isMissing: Boolean = false,
    onFocused: () -> Unit = {},
    forceFocused: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocusedState by interactionSource.collectIsFocusedAsState()
    val focused = isFocusedState || forceFocused
    val scale by animateFloatAsState(
        targetValue = if (focused) KhelaSize.focusScale else 1f,
        animationSpec = tween(durationMillis = KhelaMotion.standardMs, easing = KhelaMotion.easing),
        label = "gameCardScale",
    )
    val coverShape = RoundedCornerShape(KhelaRadius.r12)
    val hasArt = coverModel != null

    Column(
        modifier = modifier
            .width(KhelaSize.cardCoverWidth)
            .scale(scale)
            .alpha(if (isMissing) 0.4f else 1f)
            .onFocusChanged { if (it.isFocused) onFocused() }
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
    ) {
        Box(
            modifier = Modifier
                .size(KhelaSize.cardCoverWidth, KhelaSize.cardCoverHeight)
                .then(
                    if (focused) Modifier.border(KhelaSize.focusRing, KhelaColors.Accent, coverShape)
                    else Modifier.border(1.dp, KhelaColors.LineSubtle, coverShape),
                )
                .clip(coverShape)
                .background(KhelaColors.Surface2),
        ) {
            if (hasArt) {
                SubcomposeAsyncImage(
                    model = coverModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(KhelaColors.Surface2),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = systemShortName,
                                style = KhelaType.title,
                                color = KhelaColors.TextTertiary,
                            )
                        }
                    },
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = systemShortName,
                        style = KhelaType.title,
                        color = KhelaColors.TextTertiary,
                    )
                }
            }

            // System badge top-left 8/8
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(KhelaSpace.s8)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Text(
                    text = systemShortName.uppercase(),
                    style = KhelaType.meta,
                    color = KhelaColors.TextPrimary,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = KhelaType.label,
                color = KhelaColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (hasArt) metaLine else "No art · tap to set",
                style = KhelaType.label.copy(fontSize = 11.sp, lineHeight = 14.sp),
                color = KhelaColors.TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun KhelaSaveSlotCard(
    slotLabel: String,
    timestamp: String,
    thumbnailModel: Any?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val cardShape = RoundedCornerShape(KhelaRadius.r12)
    val thumbShape = RoundedCornerShape(KhelaRadius.r8)

    Column(
        modifier = modifier
            .width(KhelaSize.saveSlotWidth)
            .clip(cardShape)
            .background(KhelaColors.Surface1)
            .border(
                width = if (focused) KhelaSize.focusRing else 1.dp,
                color = if (focused) KhelaColors.Accent else KhelaColors.LineSubtle,
                shape = cardShape,
            )
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = KhelaSpace.s8, end = KhelaSpace.s8, top = KhelaSpace.s8, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
    ) {
        Box(
            modifier = Modifier
                .size(KhelaSize.saveSlotThumbWidth, KhelaSize.saveSlotThumbHeight)
                .clip(thumbShape)
                .background(KhelaColors.Surface2),
            contentAlignment = Alignment.Center,
        ) {
            if (thumbnailModel != null) {
                SubcomposeAsyncImage(
                    model = thumbnailModel,
                    contentDescription = slotLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = "EMPTY",
                    style = KhelaType.meta,
                    color = KhelaColors.TextTertiary,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = slotLabel,
                style = KhelaType.label,
                color = KhelaColors.TextPrimary,
                maxLines = 1,
            )
            Text(
                text = timestamp.uppercase(),
                style = KhelaType.meta,
                color = KhelaColors.TextTertiary,
                maxLines = 1,
            )
        }
    }
}
