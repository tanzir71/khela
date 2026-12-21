// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import io.github.tanzir71.khela.contracts.GlyphSet

enum class ShellTabId(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    SYSTEMS("Systems"),
    SETTINGS("Settings"),
}

fun ShellTabId.icon(): ImageVector = when (this) {
    ShellTabId.HOME -> KhelaIcons.Home
    ShellTabId.LIBRARY -> KhelaIcons.LayoutGrid
    ShellTabId.SYSTEMS -> KhelaIcons.Cpu
    ShellTabId.SETTINGS -> KhelaIcons.Settings
}

@Composable
fun KhelaMark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
    ) {
        Icon(
            imageVector = KhelaIcons.Gamepad2,
            contentDescription = null,
            tint = KhelaColors.Accent,
            modifier = Modifier.size(KhelaSize.icon),
        )
        Text(
            text = "khela",
            style = KhelaType.heading,
            color = KhelaColors.TextPrimary,
        )
    }
}

@Composable
fun KhelaTopBar(
    activeTab: ShellTabId,
    onSelectTab: (ShellTabId) -> Unit,
    onSearchClick: () -> Unit,
    onControllersClick: () -> Unit,
    padConnected: Boolean,
    clockText: String,
    modifier: Modifier = Modifier,
    batteryPercent: Int = 85,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(KhelaSize.topBar)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s16),
        ) {
            KhelaMark()
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(Color.White.copy(alpha = 0.12f)),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (tab in ShellTabId.entries) {
                    ShellTabPill(
                        tab = tab,
                        active = tab == activeTab,
                        onClick = { onSelectTab(tab) },
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s16),
        ) {
            Icon(
                imageVector = KhelaIcons.Search,
                contentDescription = "Search",
                tint = KhelaColors.TextSecondary,
                modifier = Modifier
                    .size(KhelaSize.icon)
                    .clickable(role = Role.Button, onClick = onSearchClick),
            )
            Box(
                modifier = Modifier.clickable(role = Role.Button, onClick = onControllersClick),
            ) {
                Icon(
                    imageVector = KhelaIcons.Gamepad2,
                    contentDescription = "Controllers",
                    tint = KhelaColors.TextSecondary,
                    modifier = Modifier.size(KhelaSize.icon),
                )
                if (padConnected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(KhelaColors.Accent),
                    )
                }
            }
            Text(
                text = clockText,
                style = KhelaType.label.copy(fontFamily = KhelaFonts.GeistMono),
                color = KhelaColors.TextSecondary,
            )
            BatteryGlyph(percent = batteryPercent)
        }
    }
}

@Composable
private fun ShellTabPill(
    tab: ShellTabId,
    active: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val pill = RoundedCornerShape(percent = 50)
    Row(
        modifier = Modifier
            .animateContentSize(
                animationSpec = tween(durationMillis = KhelaMotion.emphasizedMs, easing = KhelaMotion.easing),
            )
            .height(KhelaSize.tab)
            .clip(pill)
            .background(if (active) KhelaColors.Frost else Color.Transparent)
            .then(
                when {
                    focused -> Modifier.border(KhelaSize.focusRing, KhelaColors.Accent, pill)
                    active -> Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), pill)
                    else -> Modifier
                },
            )
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(
                start = if (active) KhelaSpace.s12 else 8.dp,
                end = if (active) KhelaSpace.s16 else 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
    ) {
        Icon(
            imageVector = tab.icon(),
            contentDescription = tab.label,
            tint = if (active) KhelaColors.TextPrimary else KhelaColors.TextSecondary,
            modifier = Modifier.size(KhelaSize.icon),
        )
        if (active) {
            Text(
                text = tab.label,
                style = KhelaType.label,
                color = KhelaColors.TextPrimary,
            )
        }
    }
}

@Composable
private fun BatteryGlyph(percent: Int) {
    val clamped = percent.coerceIn(0, 100) / 100f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 20.dp, height = 11.dp)
                .border(1.dp, KhelaColors.TextSecondary, RoundedCornerShape(2.5.dp))
                .padding(2.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(7.dp)
                    .background(KhelaColors.TextSecondary, RoundedCornerShape(1.dp)),
            )
        }
        Box(
            modifier = Modifier
                .size(width = 2.dp, height = 5.dp)
                .background(KhelaColors.TextSecondary, RoundedCornerShape(1.dp)),
        )
    }
}

@Composable
fun KhelaBottomNav(
    activeTab: ShellTabId,
    onSelectTab: (ShellTabId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(KhelaColors.BgBase.copy(alpha = 0.88f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.08f)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(KhelaSize.bottomNav)
                .padding(start = 28.dp, end = 28.dp, top = KhelaSpace.s8, bottom = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (tab in ShellTabId.entries) {
                val active = tab == activeTab
                val shape = RoundedCornerShape(KhelaRadius.r12)
                val tint = if (active) KhelaColors.TextPrimary else KhelaColors.TextTertiary
                Column(
                    modifier = Modifier
                        .size(KhelaSize.navItemWidth, KhelaSize.navItemHeight)
                        .clip(shape)
                        .background(if (active) KhelaColors.Surface2 else Color.Transparent)
                        .clickable(role = Role.Tab, onClick = { onSelectTab(tab) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s4, Alignment.CenterVertically),
                ) {
                    Icon(
                        imageVector = tab.icon(),
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(KhelaSize.icon),
                    )
                    Text(
                        text = tab.label.uppercase(),
                        style = KhelaType.meta,
                        color = tint,
                    )
                }
            }
        }
    }
}

enum class LegendButton { CONFIRM, BACK, SECONDARY, SEARCH, SHOULDER_L, MENU }

data class LegendItem(
    val button: LegendButton,
    val label: String,
)

fun glyphTextFor(glyphSet: GlyphSet, button: LegendButton): String = when (button) {
    LegendButton.CONFIRM -> when (glyphSet) {
        GlyphSet.XBOX -> "A"
        GlyphSet.NINTENDO -> "B"
        GlyphSet.PLAYSTATION -> "✕"
    }
    LegendButton.BACK -> when (glyphSet) {
        GlyphSet.XBOX -> "B"
        GlyphSet.NINTENDO -> "A"
        GlyphSet.PLAYSTATION -> "○"
    }
    LegendButton.SECONDARY -> when (glyphSet) {
        GlyphSet.XBOX -> "X"
        GlyphSet.NINTENDO -> "Y"
        GlyphSet.PLAYSTATION -> "□"
    }
    LegendButton.SEARCH -> when (glyphSet) {
        GlyphSet.XBOX -> "Y"
        GlyphSet.NINTENDO -> "X"
        GlyphSet.PLAYSTATION -> "△"
    }
    LegendButton.SHOULDER_L -> when (glyphSet) {
        GlyphSet.XBOX -> "LB"
        GlyphSet.NINTENDO -> "L"
        GlyphSet.PLAYSTATION -> "L1"
    }
    LegendButton.MENU -> "≡"
}

@Composable
fun ButtonLegendRow(
    items: List<LegendItem>,
    modifier: Modifier = Modifier,
) {
    val glyphs = LocalActiveGlyphs.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (item in items) {
            val glyph = glyphTextFor(glyphs, item.button)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(KhelaSize.legendGlyph)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = glyph,
                        style = KhelaType.meta,
                        color = KhelaColors.TextPrimary,
                    )
                }
                Text(
                    text = item.label,
                    style = KhelaType.label,
                    color = KhelaColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
fun AmbientBackground(
    coverModel: Any?,
    modifier: Modifier = Modifier,
    imageAlpha: Float = 0.35f,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KhelaColors.BgBase),
    ) {
        if (coverModel != null) {
            SubcomposeAsyncImage(
                model = coverModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(imageAlpha)
                    .blur(KhelaMotion.ambientBlurDp.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to KhelaColors.BgBase.copy(alpha = 0.35f),
                            0.55f to KhelaColors.BgBase.copy(alpha = 0.92f),
                            1.0f to KhelaColors.BgBase,
                        ),
                    ),
            )
        }
    }
}
