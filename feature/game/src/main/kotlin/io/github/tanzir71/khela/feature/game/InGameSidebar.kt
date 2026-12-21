// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.game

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tanzir71.khela.contracts.AUTO_SLOT
import io.github.tanzir71.khela.contracts.MAX_MANUAL_SLOTS
import io.github.tanzir71.khela.contracts.Preset
import io.github.tanzir71.khela.contracts.SlotInfo
import io.github.tanzir71.khela.data.prefs.AspectMode
import io.github.tanzir71.khela.data.prefs.DisplayShader
import io.github.tanzir71.khela.designsystem.ButtonLegendRow
import io.github.tanzir71.khela.designsystem.KhelaButton
import io.github.tanzir71.khela.designsystem.KhelaButtonType
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaListRow
import io.github.tanzir71.khela.designsystem.KhelaRadius
import io.github.tanzir71.khela.designsystem.KhelaSaveSlotCard
import io.github.tanzir71.khela.designsystem.KhelaSegmentedControl
import io.github.tanzir71.khela.designsystem.KhelaSize
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaType
import io.github.tanzir71.khela.designsystem.LegendButton
import io.github.tanzir71.khela.designsystem.LegendItem
import io.github.tanzir71.khela.designsystem.PreviewFakeData
import io.github.tanzir71.khela.designsystem.RowTrailing

enum class SidebarTab(val label: String) {
    QUICK("Quick"),
    CONTROLS("Controls"),
    DISPLAY("Display"),
    CORE("Core"),
}

@Composable
fun InGameSidebarOverlay(
    state: GameUiState,
    onSaveActiveSlot: () -> Unit,
    onLoadActiveSlot: () -> Unit,
    onSelectSlot: (Int) -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onToggleFastForward: () -> Unit,
    onCycleSpeed: () -> Unit,
    onScreenshot: () -> Unit,
    onSetAspectMode: (AspectMode) -> Unit,
    onToggleIntegerScale: (Boolean) -> Unit,
    onSetShader: (DisplayShader) -> Unit,
    onSetPreset: (Preset) -> Unit,
    onRestartGame: () -> Unit,
    onChangeDisk: (Int) -> Unit,
    onOpenTouchEditor: () -> Unit,
    onOpenControllers: () -> Unit,
    onSaveAndExit: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
    quickSaveHint: String = "R4",
    quickLoadHint: String = "L4",
) {
    var activeTab by remember { mutableStateOf(SidebarTab.QUICK) }
    var showSlotPicker by remember { mutableStateOf(false) }
    val saveTileFocus = remember { FocusRequester() }

    LaunchedEffect(activeTab) {
        if (activeTab == SidebarTab.QUICK) {
            runCatching { saveTileFocus.requestFocus() }
        }
    }

    val legends = remember {
        listOf(
            LegendItem(LegendButton.CONFIRM, "Select"),
            LegendItem(LegendButton.BACK, "Resume"),
            LegendItem(LegendButton.MENU, "Close"),
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Left-to-right scrim dimming the paused game frame (S06 spec: black 20% -> 75%)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.75f),
                        ),
                    ),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onResume,
                ),
        )

        // Paused label top-left (32, 28)
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = KhelaSpace.s32, top = 28.dp, end = 376.dp),
            verticalArrangement = Arrangement.spacedBy(KhelaSpace.s4),
        ) {
            val sysName = state.game?.system?.displayName ?: "Game"
            Text(
                text = "PAUSED · ${sysName.uppercase()}",
                style = KhelaType.meta,
                color = KhelaColors.TextTertiary,
            )
            Text(
                text = state.game?.title ?: "Paused",
                style = KhelaType.title,
                color = KhelaColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Bottom-left legends (32, 510)
        ButtonLegendRow(
            items = legends,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = KhelaSpace.s32, bottom = 14.dp),
        )

        // Right sidebar 344 x 540
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(344.dp)
                .fillMaxHeight()
                .background(KhelaColors.BgRaised.copy(alpha = 0.92f)),
        ) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(KhelaColors.LineSubtle),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
            ) {
                KhelaSegmentedControl(
                    options = SidebarTab.entries,
                    selected = activeTab,
                    labelOf = { it.label },
                    onSelect = { tab ->
                        activeTab = tab
                        showSlotPicker = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                // Scrollable middle section
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                    contentPadding = PaddingValues(vertical = KhelaSpace.s4),
                ) {
                    when (activeTab) {
                        SidebarTab.QUICK -> {
                            item(key = "tiles_row_1") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                                ) {
                                    QuickTile(
                                        icon = KhelaIcons.Save,
                                        label = "Save state",
                                        hint = quickSaveHint,
                                        onClick = onSaveActiveSlot,
                                        modifier = Modifier
                                            .weight(1f)
                                            .focusRequester(saveTileFocus),
                                    )
                                    QuickTile(
                                        icon = KhelaIcons.History,
                                        label = "Load state",
                                        hint = quickLoadHint,
                                        onClick = onLoadActiveSlot,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            item(key = "tiles_row_2") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                                ) {
                                    QuickTile(
                                        icon = KhelaIcons.FastForward,
                                        label = if (state.speed > 1) "Normal speed" else "Fast-forward",
                                        hint = "${if (state.speed > 1) state.speed else state.fastForwardSpeed}×",
                                        active = state.speed > 1,
                                        onClick = onToggleFastForward,
                                        modifier = Modifier.weight(1f),
                                    )
                                    QuickTile(
                                        icon = KhelaIcons.Image,
                                        label = "Screenshot",
                                        hint = "",
                                        onClick = onScreenshot,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            item(key = "row_slot") {
                                KhelaListRow(
                                    title = "State slot",
                                    trailing = RowTrailing.Value("Slot ${state.activeSlot}"),
                                    onClick = { showSlotPicker = !showSlotPicker },
                                )
                            }
                            if (showSlotPicker) {
                                item(key = "slot_picker") {
                                    SlotPickerStrip(
                                        slots = state.slots,
                                        activeSlot = state.activeSlot,
                                        onSelectSlot = onSelectSlot,
                                        onSaveSlot = onSaveSlot,
                                        onLoadSlot = onLoadSlot,
                                    )
                                }
                            }
                            item(key = "row_speed") {
                                val speedVal = if (state.speed == 1) {
                                    "1× · hold R2 for ${state.fastForwardSpeed}×"
                                } else {
                                    "${state.speed}×"
                                }
                                KhelaListRow(
                                    title = "Speed",
                                    trailing = RowTrailing.Value(speedVal),
                                    onClick = onCycleSpeed,
                                )
                            }
                            item(key = "row_screen") {
                                val screenVal = "${shaderShortLabel(state.displayShader)} · ${aspectShortLabel(state.aspectMode)}"
                                KhelaListRow(
                                    title = "Screen",
                                    trailing = RowTrailing.Value(screenVal),
                                    onClick = { activeTab = SidebarTab.DISPLAY },
                                )
                            }
                        }

                        SidebarTab.CONTROLS -> {
                            item(key = "ctrl_summary") {
                                val sys = state.game?.system?.displayName ?: "System"
                                val mode = if (state.padConnected) "gamepad" else "touch"
                                KhelaListRow(
                                    title = "Active layout",
                                    subtitle = "$sys layout · $mode",
                                    trailing = RowTrailing.Value(mode.replaceFirstChar { it.uppercase() }),
                                    onClick = null,
                                )
                            }
                            item(key = "ctrl_touch") {
                                KhelaListRow(
                                    title = "Edit touch layout",
                                    subtitle = "Move, resize and fade buttons",
                                    trailing = RowTrailing.Chevron,
                                    onClick = onOpenTouchEditor,
                                )
                            }
                            item(key = "ctrl_pads") {
                                KhelaListRow(
                                    title = "Controllers",
                                    subtitle = if (state.padConnected) "Gamepad connected" else "Manage gamepads and bindings",
                                    trailing = RowTrailing.Chevron,
                                    onClick = onOpenControllers,
                                )
                            }
                        }

                        SidebarTab.DISPLAY -> {
                            item(key = "disp_aspect_label") {
                                Text(
                                    text = "ASPECT RATIO",
                                    style = KhelaType.meta,
                                    color = KhelaColors.TextTertiary,
                                )
                            }
                            item(key = "disp_aspect") {
                                KhelaSegmentedControl(
                                    options = AspectMode.entries,
                                    selected = state.aspectMode,
                                    labelOf = ::aspectShortLabel,
                                    onSelect = onSetAspectMode,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            item(key = "disp_integer") {
                                KhelaListRow(
                                    title = "Integer scale",
                                    subtitle = "Snap pixels to whole multiples",
                                    trailing = RowTrailing.Toggle(state.integerScale, onToggleIntegerScale),
                                    onClick = { onToggleIntegerScale(!state.integerScale) },
                                )
                            }
                            item(key = "disp_filter_label") {
                                Text(
                                    text = "FILTER",
                                    style = KhelaType.meta,
                                    color = KhelaColors.TextTertiary,
                                )
                            }
                            item(key = "disp_filter") {
                                val shaderOptions = listOf(DisplayShader.SHARP, DisplayShader.LCD, DisplayShader.CRT)
                                val selectedShader = if (state.displayShader in shaderOptions) state.displayShader else DisplayShader.SHARP
                                KhelaSegmentedControl(
                                    options = shaderOptions,
                                    selected = selectedShader,
                                    labelOf = {
                                        when (it) {
                                            DisplayShader.SHARP -> "Sharp"
                                            DisplayShader.LCD -> "LCD"
                                            DisplayShader.CRT -> "CRT"
                                            DisplayShader.DEFAULT -> "Smooth"
                                        }
                                    },
                                    onSelect = onSetShader,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        SidebarTab.CORE -> {
                            item(key = "core_name") {
                                KhelaListRow(
                                    title = "Core",
                                    trailing = RowTrailing.Value(state.core?.displayName ?: "Default"),
                                    onClick = null,
                                )
                            }
                            item(key = "core_preset_label") {
                                Text(
                                    text = "PRESET",
                                    style = KhelaType.meta,
                                    color = KhelaColors.TextTertiary,
                                )
                            }
                            item(key = "core_preset") {
                                KhelaSegmentedControl(
                                    options = Preset.entries,
                                    selected = state.selectedPreset,
                                    labelOf = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                                    onSelect = onSetPreset,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            item(key = "core_restart") {
                                KhelaListRow(
                                    title = "Restart game",
                                    subtitle = "Reset the emulated console",
                                    trailing = RowTrailing.Chevron,
                                    onClick = onRestartGame,
                                )
                            }
                            if (state.availableDisks > 1) {
                                item(key = "core_disc_label") {
                                    Text(
                                        text = "DISC (${state.currentDisk + 1} OF ${state.availableDisks})",
                                        style = KhelaType.meta,
                                        color = KhelaColors.TextTertiary,
                                    )
                                }
                                item(key = "core_disc_picker") {
                                    val indices = (0 until state.availableDisks).toList()
                                    KhelaSegmentedControl(
                                        options = indices,
                                        selected = state.currentDisk.coerceIn(0, state.availableDisks - 1),
                                        labelOf = { "Disc ${it + 1}" },
                                        onSelect = onChangeDisk,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }

                // Footer actions
                Column(verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8)) {
                    SaveAndExitRow(onClick = onSaveAndExit)
                    KhelaButton(
                        text = "Resume",
                        onClick = onResume,
                        type = KhelaButtonType.Primary,
                        icon = KhelaIcons.Play,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    hint: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(KhelaRadius.r12)
    val bg = when {
        active -> KhelaColors.AccentTint
        else -> KhelaColors.Surface1
    }
    val borderColor = when {
        focused -> KhelaColors.Accent
        active -> KhelaColors.Accent.copy(alpha = 0.5f)
        else -> KhelaColors.LineSubtle
    }
    val borderWidth = if (focused) KhelaSize.focusRing else 1.dp

    Column(
        modifier = modifier
            .height(72.dp)
            .clip(shape)
            .background(bg)
            .border(borderWidth, borderColor, shape)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(KhelaSpace.s12),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active || focused) KhelaColors.Accent else KhelaColors.TextPrimary,
                modifier = Modifier.size(18.dp),
            )
            if (hint.isNotEmpty()) {
                Text(
                    text = hint.uppercase(),
                    style = KhelaType.meta,
                    color = KhelaColors.TextTertiary,
                )
            }
        }
        Text(
            text = label,
            style = KhelaType.label,
            color = KhelaColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SlotPickerStrip(
    slots: List<SlotInfo>,
    activeSlot: Int,
    onSelectSlot: (Int) -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
) {
    val slotMap = remember(slots) { slots.associateBy { it.slot } }
    val slotNumbers = remember { listOf(AUTO_SLOT) + (1..MAX_MANUAL_SLOTS).toList() }

    Column(verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8)) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
        ) {
            items(slotNumbers, key = { it }) { num ->
                val info = slotMap[num]
                val isSelected = num == activeSlot
                Column(
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s4),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    KhelaSaveSlotCard(
                        slotLabel = if (num == AUTO_SLOT) "Auto" else "Slot $num",
                        timestamp = if (info != null) "Saved" else "Empty",
                        thumbnailModel = info?.thumbnailUri,
                        onClick = {
                            if (num == AUTO_SLOT) {
                                onLoadSlot(AUTO_SLOT)
                            } else {
                                onSelectSlot(num)
                            }
                        },
                        modifier = Modifier.border(
                            width = if (isSelected) 1.5.dp else 0.dp,
                            color = if (isSelected) KhelaColors.Accent else Color.Transparent,
                            shape = RoundedCornerShape(KhelaRadius.r12),
                        ),
                    )
                    if (num != AUTO_SLOT && isSelected) {
                        Row(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s4)) {
                            KhelaButton(
                                text = "Save",
                                onClick = { onSaveSlot(num) },
                                type = KhelaButtonType.Secondary,
                            )
                            if (info != null) {
                                KhelaButton(
                                    text = "Load",
                                    onClick = { onLoadSlot(num) },
                                    type = KhelaButtonType.Ghost,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveAndExitRow(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(KhelaRadius.r12)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .background(if (focused) KhelaColors.Selected else Color.Transparent)
            .border(
                width = if (focused) KhelaSize.focusRing else 0.dp,
                color = if (focused) KhelaColors.Accent else Color.Transparent,
                shape = shape,
            )
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = KhelaSpace.s12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = KhelaIcons.LogOut,
            contentDescription = null,
            tint = KhelaColors.Danger,
            modifier = Modifier.size(KhelaSize.iconInButton),
        )
        Spacer(Modifier.width(KhelaSpace.s8))
        Text(
            text = "Save and exit",
            style = KhelaType.label,
            color = KhelaColors.Danger,
        )
    }
}

private fun shaderShortLabel(shader: DisplayShader): String = when (shader) {
    DisplayShader.SHARP -> "Sharp pixels"
    DisplayShader.LCD -> "LCD grid"
    DisplayShader.CRT -> "CRT"
    DisplayShader.DEFAULT -> "Smooth"
}

private fun aspectShortLabel(mode: AspectMode): String = when (mode) {
    AspectMode.CORE -> "Core"
    AspectMode.FOUR_THREE -> "4:3"
    AspectMode.STRETCH -> "Stretch"
}

@Preview(name = "S06-ingame-sidebar-landscape", widthDp = 960, heightDp = 540, showBackground = true)
@Composable
fun S06IngameSidebarLandscapePreview() {
    KhelaTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KhelaColors.BgSunken),
        ) {
            InGameSidebarOverlay(
                state = GameUiState(
                    game = PreviewFakeData.games.first(),
                    activeSlot = 1,
                    speed = 1,
                    fastForwardSpeed = 2,
                    sidebarOpen = true,
                    slots = listOf(
                        SlotInfo(slot = AUTO_SLOT, savedAt = 1_700_000_000_000L, thumbnailUri = null),
                        SlotInfo(slot = 1, savedAt = 1_700_000_000_000L, thumbnailUri = null),
                    ),
                    displayShader = DisplayShader.SHARP,
                    aspectMode = AspectMode.FOUR_THREE,
                    selectedPreset = Preset.BALANCED,
                    availableDisks = 1,
                ),
                onSaveActiveSlot = {},
                onLoadActiveSlot = {},
                onSelectSlot = {},
                onSaveSlot = {},
                onLoadSlot = {},
                onToggleFastForward = {},
                onCycleSpeed = {},
                onScreenshot = {},
                onSetAspectMode = {},
                onToggleIntegerScale = {},
                onSetShader = {},
                onSetPreset = {},
                onRestartGame = {},
                onChangeDisk = {},
                onOpenTouchEditor = {},
                onOpenControllers = {},
                onSaveAndExit = {},
                onResume = {},
            )
        }
    }
}
