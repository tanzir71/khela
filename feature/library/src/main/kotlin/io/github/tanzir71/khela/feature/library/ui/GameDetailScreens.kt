// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import io.github.tanzir71.khela.contracts.AUTO_SLOT
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.MAX_MANUAL_SLOTS
import io.github.tanzir71.khela.contracts.SlotInfo
import io.github.tanzir71.khela.designsystem.ConsoleShellScaffold
import io.github.tanzir71.khela.designsystem.KhelaButton
import io.github.tanzir71.khela.designsystem.KhelaButtonType
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaPanel
import io.github.tanzir71.khela.designsystem.KhelaPanelDivider
import io.github.tanzir71.khela.designsystem.KhelaRadius
import io.github.tanzir71.khela.designsystem.KhelaSaveSlotCard
import io.github.tanzir71.khela.designsystem.KhelaSize
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaStatusDot
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaType
import io.github.tanzir71.khela.designsystem.LegendButton
import io.github.tanzir71.khela.designsystem.LegendItem
import io.github.tanzir71.khela.designsystem.PreviewFakeData
import io.github.tanzir71.khela.designsystem.ShellTabId
import io.github.tanzir71.khela.designsystem.StatusDotTone

data class GameDetailUiState(
    val game: Game,
    val description: String = "",
    val coreLabel: String = "snes9x · Balanced",
    val biosLabel: String = "Not required",
    val biosTone: StatusDotTone = StatusDotTone.Ok,
    val controlsLabel: String = "SNES layout · gamepad",
    val slots: List<SlotInfo> = emptyList(),
    val padConnected: Boolean = false,
)

@Composable
fun GameDetailLandscapeScreen(
    state: GameDetailUiState,
    onSelectTab: (ShellTabId) -> Unit,
    onResume: () -> Unit,
    onStartFresh: () -> Unit,
    onChangeCover: () -> Unit,
    onOpenCoreSettings: () -> Unit,
    onOpenBiosSettings: () -> Unit,
    onOpenControlsSettings: () -> Unit,
    onSlotClick: (SlotInfo) -> Unit,
    onSearchClick: () -> Unit,
    onControllersClick: () -> Unit,
    modifier: Modifier = Modifier,
    clockOverride: String? = null,
) {
    val resumeFocus = remember { FocusRequester() }
    LaunchedEffect(state.game.id) {
        runCatching { resumeFocus.requestFocus() }
    }

    val legends = remember {
        listOf(
            LegendItem(LegendButton.CONFIRM, "Resume"),
            LegendItem(LegendButton.BACK, "Back"),
            LegendItem(LegendButton.MENU, "Settings"),
        )
    }

    ConsoleShellScaffold(
        activeTab = ShellTabId.LIBRARY,
        onSelectTab = onSelectTab,
        onSearchClick = onSearchClick,
        onControllersClick = onControllersClick,
        padConnected = state.padConnected,
        legends = legends,
        ambientCoverModel = state.game.coverUri,
        ambientAlpha = 0.5f,
        clockOverride = clockOverride,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = KhelaSpace.screenEdgeLandscape),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = KhelaSpace.s24, bottom = 72.dp),
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s24),
            ) {
                // Cover 150 x 200
                val coverShape = RoundedCornerShape(KhelaRadius.r12)
                Box(
                    modifier = Modifier
                        .size(width = 150.dp, height = 200.dp)
                        .clip(coverShape)
                        .background(KhelaColors.Surface2)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), coverShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.game.coverUri != null) {
                        SubcomposeAsyncImage(
                            model = state.game.coverUri,
                            contentDescription = state.game.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = state.game.system.shortName,
                            style = KhelaType.title,
                            color = KhelaColors.TextTertiary,
                        )
                    }
                }

                // Middle info + core card
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                ) {
                    val regionPart = state.game.region?.let { " · $it" }.orEmpty()
                    Text(
                        text = "${state.game.system.displayName}$regionPart".uppercase(),
                        style = KhelaType.meta,
                        color = KhelaColors.TextSecondary,
                    )
                    Text(
                        text = state.game.title,
                        style = KhelaType.display,
                        color = KhelaColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val desc = state.description.ifBlank {
                        if (state.game.crc32 != null) {
                            "Identified by CRC from ${state.game.fileName}"
                        } else {
                            "Matched by file name (${state.game.fileName})"
                        }
                    }
                    Text(
                        text = desc,
                        style = KhelaType.bodySmall,
                        color = KhelaColors.TextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(Modifier.height(KhelaSpace.s4))
                    GameStatsRow(
                        playTimeSeconds = state.game.playTimeSeconds,
                        lastPlayedAt = state.game.lastPlayedAt,
                        slotCount = state.slots.size,
                    )
                    Spacer(Modifier.height(KhelaSpace.s12))

                    CoreConfigPanel(
                        coreLabel = state.coreLabel,
                        biosLabel = state.biosLabel,
                        biosTone = state.biosTone,
                        controlsLabel = state.controlsLabel,
                        onCoreClick = onOpenCoreSettings,
                        onBiosClick = onOpenBiosSettings,
                        onControlsClick = onOpenControlsSettings,
                    )
                }

                // Save states 2x2 grid on right (352 dp)
                Column(
                    modifier = Modifier.width(352.dp),
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Save states", style = KhelaType.heading, color = KhelaColors.TextPrimary)
                        Text(
                            "${state.slots.size} of $MAX_MANUAL_SLOTS",
                            style = KhelaType.label,
                            color = KhelaColors.TextTertiary,
                        )
                    }
                    val displaySlots = state.slots.take(4)
                    if (displaySlots.isEmpty()) {
                        KhelaPanel(modifier = Modifier.fillMaxWidth().padding(0.dp)) {
                            Text(
                                text = "No save states yet. Auto-save is created when you leave a game.",
                                style = KhelaType.bodySmall,
                                color = KhelaColors.TextSecondary,
                                modifier = Modifier.padding(KhelaSpace.s16),
                            )
                        }
                    } else {
                        val rows = displaySlots.chunked(2)
                        for (pair in rows) {
                            Row(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s16)) {
                                for (slot in pair) {
                                    KhelaSaveSlotCard(
                                        slotLabel = if (slot.slot == AUTO_SLOT) "Auto" else "Slot ${slot.slot}",
                                        timestamp = formatRelativeTime(slot.savedAt),
                                        thumbnailModel = slot.thumbnailUri,
                                        onClick = { onSlotClick(slot) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom-left action bar
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = KhelaSpace.s16),
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
            ) {
                KhelaButton(
                    text = if (state.slots.any { it.slot == AUTO_SLOT }) "Resume" else "Play",
                    onClick = onResume,
                    type = KhelaButtonType.Primary,
                    icon = KhelaIcons.Play,
                    modifier = Modifier.focusRequester(resumeFocus),
                )
                KhelaButton(
                    text = "Start fresh",
                    onClick = onStartFresh,
                    type = KhelaButtonType.Secondary,
                    icon = KhelaIcons.RefreshCw,
                )
                KhelaButton(
                    text = "Change cover",
                    onClick = onChangeCover,
                    type = KhelaButtonType.Ghost,
                    icon = KhelaIcons.Image,
                )
            }
        }
    }
}

@Composable
fun GameDetailPortraitScreen(
    state: GameDetailUiState,
    onBack: () -> Unit,
    onResume: () -> Unit,
    onStartFresh: () -> Unit,
    onChangeCover: () -> Unit,
    onOpenCoreSettings: () -> Unit,
    onOpenBiosSettings: () -> Unit,
    onOpenControlsSettings: () -> Unit,
    onSlotClick: (SlotInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KhelaColors.BgBase),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp),
        ) {
            item(key = "backdrop") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .background(KhelaColors.Surface2),
                ) {
                    if (state.game.coverUri != null) {
                        SubcomposeAsyncImage(
                            model = state.game.coverUri,
                            contentDescription = state.game.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.6f to KhelaColors.BgBase.copy(alpha = 0.72f),
                                    1f to KhelaColors.BgBase,
                                ),
                            ),
                    )
                    // Round top-left Back and top-right More
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = KhelaSpace.s16, top = KhelaSpace.s24)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable(role = Role.Button, onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KhelaIcons.ChevronLeft,
                            contentDescription = "Back",
                            tint = KhelaColors.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = KhelaSpace.s16, top = KhelaSpace.s24)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable(role = Role.Button, onClick = onChangeCover),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KhelaIcons.Ellipsis,
                            contentDescription = "Change cover",
                            tint = KhelaColors.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            item(key = "info") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KhelaSpace.screenEdgePortrait),
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                ) {
                    val regionPart = state.game.region?.let { " · $it" }.orEmpty()
                    Text(
                        text = "${state.game.system.displayName}$regionPart".uppercase(),
                        style = KhelaType.meta,
                        color = KhelaColors.TextSecondary,
                    )
                    Text(
                        text = state.game.title,
                        style = KhelaType.display,
                        color = KhelaColors.TextPrimary,
                    )
                    val desc = state.description.ifBlank {
                        "Matched from ${state.game.fileName}"
                    }
                    Text(
                        text = desc,
                        style = KhelaType.bodySmall,
                        color = KhelaColors.TextSecondary,
                    )
                    Spacer(Modifier.height(KhelaSpace.s4))
                    GameStatsRow(
                        playTimeSeconds = state.game.playTimeSeconds,
                        lastPlayedAt = state.game.lastPlayedAt,
                        slotCount = state.slots.size,
                    )
                    Spacer(Modifier.height(KhelaSpace.s16))
                    CoreConfigPanel(
                        coreLabel = state.coreLabel,
                        biosLabel = state.biosLabel,
                        biosTone = state.biosTone,
                        controlsLabel = state.controlsLabel,
                        onCoreClick = onOpenCoreSettings,
                        onBiosClick = onOpenBiosSettings,
                        onControlsClick = onOpenControlsSettings,
                    )
                    Spacer(Modifier.height(KhelaSpace.s16))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Save states", style = KhelaType.heading, color = KhelaColors.TextPrimary)
                        Text(
                            "${state.slots.size} of $MAX_MANUAL_SLOTS",
                            style = KhelaType.label,
                            color = KhelaColors.TextTertiary,
                        )
                    }
                }
            }

            item(key = "slots") {
                LazyRow(
                    contentPadding = PaddingValues(
                        horizontal = KhelaSpace.screenEdgePortrait,
                        vertical = KhelaSpace.s12,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                ) {
                    items(state.slots, key = { it.slot }) { slot ->
                        KhelaSaveSlotCard(
                            slotLabel = if (slot.slot == AUTO_SLOT) "Auto" else "Slot ${slot.slot}",
                            timestamp = formatRelativeTime(slot.savedAt),
                            thumbnailModel = slot.thumbnailUri,
                            onClick = { onSlotClick(slot) },
                        )
                    }
                }
            }
        }

        // Sticky bottom action bar 80 dp
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(KhelaColors.BgBase.copy(alpha = 0.92f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(KhelaColors.LineSubtle),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .padding(horizontal = KhelaSpace.s16),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(KhelaColors.Surface2)
                        .border(1.dp, KhelaColors.LineSubtle, CircleShape)
                        .clickable(role = Role.Button, onClick = onStartFresh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KhelaIcons.SlidersHorizontal,
                        contentDescription = "Start fresh",
                        tint = KhelaColors.TextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                KhelaButton(
                    text = if (state.slots.any { it.slot == AUTO_SLOT }) "Resume" else "Play",
                    onClick = onResume,
                    type = KhelaButtonType.Primary,
                    icon = KhelaIcons.Play,
                    height = 44.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun GameStatsRow(
    playTimeSeconds: Long,
    lastPlayedAt: Long?,
    slotCount: Int,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s24)) {
        StatBlock("PLAYED", formatPlayTime(playTimeSeconds))
        StatBlock("LAST PLAYED", formatRelativeTime(lastPlayedAt))
        StatBlock("SAVES", "$slotCount states")
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = KhelaType.meta, color = KhelaColors.TextTertiary)
        Text(text = value, style = KhelaType.label, color = KhelaColors.TextPrimary)
    }
}

@Composable
private fun CoreConfigPanel(
    coreLabel: String,
    biosLabel: String,
    biosTone: StatusDotTone,
    controlsLabel: String,
    onCoreClick: () -> Unit,
    onBiosClick: () -> Unit,
    onControlsClick: () -> Unit,
) {
    KhelaPanel(modifier = Modifier.fillMaxWidth()) {
        CoreConfigRow("Core", StatusDotTone.Ok, coreLabel, onCoreClick)
        KhelaPanelDivider()
        CoreConfigRow("BIOS", biosTone, biosLabel, onBiosClick)
        KhelaPanelDivider()
        CoreConfigRow("Controls", StatusDotTone.Ok, controlsLabel, onControlsClick)
    }
}

@Composable
private fun CoreConfigRow(
    key: String,
    tone: StatusDotTone,
    value: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (focused) Modifier.background(KhelaColors.Selected)
                else Modifier,
            )
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = KhelaSpace.s16, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
    ) {
        Text(
            text = key,
            style = KhelaType.label,
            color = KhelaColors.TextTertiary,
            modifier = Modifier.width(60.dp),
        )
        KhelaStatusDot(tone)
        Text(
            text = value,
            style = KhelaType.label,
            color = KhelaColors.TextPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = KhelaIcons.ChevronRight,
            contentDescription = null,
            tint = KhelaColors.TextTertiary,
            modifier = Modifier.size(16.dp),
        )
    }
}

private fun sampleDetailState() = GameDetailUiState(
    game = PreviewFakeData.rustmoss,
    description = "A small maintenance robot wakes in a flooded ruin and climbs toward the light. Identified by CRC from rustmoss.sfc.",
    coreLabel = "snes9x · Balanced",
    biosLabel = "Not required",
    biosTone = StatusDotTone.Ok,
    controlsLabel = "SNES layout · gamepad",
    slots = PreviewFakeData.sampleSlots,
    padConnected = true,
)

@Preview(widthDp = 960, heightDp = 540, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun S04GameDetailLandscapePreview() {
    KhelaTheme {
        GameDetailLandscapeScreen(
            state = sampleDetailState(),
            onSelectTab = {},
            onResume = {},
            onStartFresh = {},
            onChangeCover = {},
            onOpenCoreSettings = {},
            onOpenBiosSettings = {},
            onOpenControlsSettings = {},
            onSlotClick = {},
            onSearchClick = {},
            onControllersClick = {},
            clockOverride = "18:24",
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun S12GameDetailPortraitPreview() {
    KhelaTheme {
        GameDetailPortraitScreen(
            state = sampleDetailState(),
            onBack = {},
            onResume = {},
            onStartFresh = {},
            onChangeCover = {},
            onOpenCoreSettings = {},
            onOpenBiosSettings = {},
            onOpenControlsSettings = {},
            onSlotClick = {},
        )
    }
}
