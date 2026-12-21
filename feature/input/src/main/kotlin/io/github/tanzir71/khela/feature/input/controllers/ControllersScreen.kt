// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input.controllers

import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tanzir71.khela.contracts.Binding
import io.github.tanzir71.khela.contracts.Connection
import io.github.tanzir71.khela.contracts.GlyphSet
import io.github.tanzir71.khela.contracts.Pad
import io.github.tanzir71.khela.contracts.PadBrand
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.input.DataStoreBindingStore
import io.github.tanzir71.khela.designsystem.ConsoleShellScaffold
import io.github.tanzir71.khela.designsystem.KhelaButton
import io.github.tanzir71.khela.designsystem.KhelaButtonType
import io.github.tanzir71.khela.designsystem.KhelaChip
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaListRow
import io.github.tanzir71.khela.designsystem.KhelaPanel
import io.github.tanzir71.khela.designsystem.KhelaRadius
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaType
import io.github.tanzir71.khela.designsystem.LegendButton
import io.github.tanzir71.khela.designsystem.LegendItem
import io.github.tanzir71.khela.designsystem.RowTrailing
import io.github.tanzir71.khela.designsystem.ShellTabId
import io.github.tanzir71.khela.feature.input.LivePadInput

@Composable
fun ControllersRoute(
    onOpenTouchEditor: (SystemId) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ControllersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ControllersScreenContent(
        state = state,
        onCycleGlyphOverride = viewModel::cycleGlyphOverride,
        onStartACheck = viewModel::startACheck,
        onCancelCapture = viewModel::cancelCapture,
        onAssignBackButtons = viewModel::startBackButtonAssign,
        onToggleRemapPanel = viewModel::toggleRemapPanel,
        onSelectRemapSystem = viewModel::selectRemapSystem,
        onStartRemapTarget = viewModel::startRemapTarget,
        onResetBindings = viewModel::resetBindings,
        onToggleHideTouchWithPad = viewModel::setHideTouchWithPad,
        onToggleRumble = viewModel::setRumbleEnabled,
        onOpenTouchEditor = { onOpenTouchEditor(state.remapSystem) },
        modifier = modifier,
    )
}

/**
 * S13 Controllers body rendered inside Settings -> Controls (SCREENS.md S13, INPUT.md §3).
 */
@Composable
fun ControllersScreenContent(
    state: ControllersUiState,
    onCycleGlyphOverride: (Pad) -> Unit,
    onStartACheck: (descriptor: String) -> Unit,
    onCancelCapture: () -> Unit,
    onAssignBackButtons: (Pad) -> Unit,
    onToggleRemapPanel: () -> Unit,
    onSelectRemapSystem: (SystemId) -> Unit,
    onStartRemapTarget: (Pad, Int) -> Unit,
    onResetBindings: (Pad) -> Unit,
    onToggleHideTouchWithPad: (Boolean) -> Unit,
    onToggleRumble: (Boolean) -> Unit,
    onOpenTouchEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryPad = state.pads.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
    ) {
        item(key = "ctrl_title") {
            Text(
                text = "Controllers",
                style = KhelaType.title,
                color = KhelaColors.TextPrimary,
                modifier = Modifier.padding(bottom = KhelaSpace.s4),
            )
        }

        if (primaryPad == null) {
            item(key = "no_pad_help") {
                KhelaPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8)) {
                        Text(
                            text = "No controller connected. Pair it in Android Bluetooth settings or plug it in.",
                            style = KhelaType.bodySmall,
                            color = KhelaColors.TextPrimary,
                        )
                        Text(
                            text = GAMESIR_HELP_LINE,
                            style = KhelaType.bodySmall,
                            color = KhelaColors.TextSecondary,
                        )
                    }
                }
            }
        } else {
            item(key = "primary_pad_card") {
                PadCard(
                    pad = primaryPad,
                    liveInput = state.liveInput,
                    awaitingACheck = state.awaitingACheckDescriptor == primaryPad.descriptor,
                    onCancelCheck = onCancelCapture,
                )
            }

            if (state.statusNotice != null) {
                item(key = "status_notice") {
                    Text(
                        text = state.statusNotice,
                        style = KhelaType.label,
                        color = KhelaColors.Accent,
                        modifier = Modifier.padding(horizontal = KhelaSpace.s4),
                    )
                }
            }

            item(key = "row_prompts") {
                val promptValue = if (state.glyphOverride == null) {
                    "Match controller · ${glyphDisplayName(primaryPad.glyphs)}"
                } else {
                    "Always · ${glyphDisplayName(state.glyphOverride)}"
                }
                KhelaListRow(
                    title = "Button prompts",
                    leadingIcon = KhelaIcons.Image,
                    trailing = RowTrailing.Value(promptValue),
                    onClick = { onCycleGlyphOverride(primaryPad) },
                )
            }

            item(key = "row_back_buttons") {
                val backValue = when {
                    state.awaitingBackButtonAssign -> "Press a back button..."
                    primaryPad.extraKeys.isNotEmpty() -> "Quick save / Quick load"
                    else -> "Set in the GameSir app, or press one to assign"
                }
                KhelaListRow(
                    title = "Back buttons  L4 / R4",
                    leadingIcon = KhelaIcons.Save,
                    trailing = RowTrailing.Value(backValue),
                    onClick = { onAssignBackButtons(primaryPad) },
                )
            }

            item(key = "row_home") {
                KhelaListRow(
                    title = "Home button",
                    leadingIcon = KhelaIcons.Home,
                    trailing = RowTrailing.Value("Open game menu"),
                    onClick = null,
                )
            }

            item(key = "row_check_buttons") {
                KhelaListRow(
                    title = "Check buttons",
                    leadingIcon = KhelaIcons.Check,
                    trailing = RowTrailing.Value(if (primaryPad.abSwapped) "A/B swapped" else "Standard"),
                    onClick = { onStartACheck(primaryPad.descriptor) },
                )
            }

            item(key = "row_remap") {
                KhelaListRow(
                    title = "Remap buttons",
                    subtitle = "Per-controller overrides for ${state.remapSystem.displayName}",
                    leadingIcon = KhelaIcons.SlidersHorizontal,
                    trailing = RowTrailing.Chevron,
                    onClick = onToggleRemapPanel,
                )
            }

            if (state.remapExpanded) {
                item(key = "remap_panel") {
                    RemapPanel(
                        pad = primaryPad,
                        system = state.remapSystem,
                        systemBindings = state.systemBindings,
                        padOverrides = state.padOverrides,
                        awaitingTarget = state.awaitingRemapTarget,
                        onSelectSystem = onSelectRemapSystem,
                        onStartRemapTarget = { target -> onStartRemapTarget(primaryPad, target) },
                        onCancelCapture = onCancelCapture,
                        onReset = { onResetBindings(primaryPad) },
                    )
                }
            }

            if (primaryPad.hasRumble) {
                item(key = "row_rumble") {
                    KhelaListRow(
                        title = "Rumble",
                        leadingIcon = KhelaIcons.Gamepad2,
                        trailing = RowTrailing.Toggle(state.rumbleEnabled, onToggleRumble),
                    )
                }
            }

            // Additional connected pads (Players 2..4)
            items(state.pads.drop(1), key = { it.descriptor }) { extraPad ->
                PadCard(
                    pad = extraPad,
                    liveInput = state.liveInput,
                    awaitingACheck = state.awaitingACheckDescriptor == extraPad.descriptor,
                    onCancelCheck = onCancelCapture,
                )
            }

            if (state.pads.size < 4) {
                item(key = "player_join_row") {
                    val nextPlayer = (1..4).firstOrNull { p -> state.pads.none { it.player == p } } ?: (state.pads.size + 1)
                    PlayerJoinDashedRow(nextPlayer = nextPlayer)
                }
            }
        }

        item(key = "row_hide_touch") {
            KhelaListRow(
                title = "Hide touch controls while connected",
                leadingIcon = KhelaIcons.Gamepad2,
                trailing = RowTrailing.Toggle(state.hideTouchWithPad, onToggleHideTouchWithPad),
            )
        }

        item(key = "row_edit_touch") {
            KhelaListRow(
                title = "Edit touch layout",
                subtitle = "Move, resize and fade on-screen controls",
                leadingIcon = KhelaIcons.Layers,
                trailing = RowTrailing.Chevron,
                onClick = onOpenTouchEditor,
            )
        }
    }
}

@Composable
private fun PadCard(
    pad: Pad,
    liveInput: LivePadInput,
    awaitingACheck: Boolean,
    onCancelCheck: () -> Unit,
) {
    val isLiveTarget = liveInput.deviceId == pad.deviceId
    val pressedKeys = if (isLiveTarget) liveInput.pressedKeys else emptySet()
    val lt = if (isLiveTarget) liveInput.leftTrigger else 0f
    val rt = if (isLiveTarget) liveInput.rightTrigger else 0f
    val shape = RoundedCornerShape(KhelaRadius.r12)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(KhelaColors.Surface1)
            .border(1.dp, KhelaColors.LineSubtle, shape)
            .padding(horizontal = KhelaSpace.s16, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KhelaColors.Surface2),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KhelaIcons.Gamepad2,
                        contentDescription = null,
                        tint = KhelaColors.Accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = pad.name,
                        style = KhelaType.label,
                        color = KhelaColors.TextPrimary,
                    )
                    val metaText = "${connectionDisplayName(pad.connection)} · Android mode · ${glyphDisplayName(pad.glyphs)} layout"
                    Text(
                        text = metaText.uppercase(),
                        style = KhelaType.meta,
                        color = KhelaColors.TextTertiary,
                    )
                }
            }

            // Player pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(KhelaColors.AccentTint)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(KhelaColors.Accent),
                )
                Text(
                    text = "PLAYER ${pad.player ?: 1}",
                    style = KhelaType.meta,
                    color = KhelaColors.Accent,
                )
            }
        }

        if (awaitingACheck) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Press A on your controller",
                    style = KhelaType.label,
                    color = KhelaColors.Accent,
                )
                KhelaButton(
                    text = "Cancel",
                    onClick = onCancelCheck,
                    type = KhelaButtonType.Ghost,
                )
            }
        } else {
            LiveInputStrip(
                pad = pad,
                pressedKeys = pressedKeys,
                leftTrigger = lt,
                rightTrigger = rt,
            )
        }
    }
}

@Composable
private fun LiveInputStrip(
    pad: Pad,
    pressedKeys: Set<Int>,
    leftTrigger: Float,
    rightTrigger: Float,
) {
    val extraList = pad.extraKeys.toList()
    val r4Code = extraList.getOrNull(0)
    val l4Code = extraList.getOrNull(1)
    val keycaps = listOf(
        "A" to (KeyEvent.KEYCODE_BUTTON_A in pressedKeys),
        "B" to (KeyEvent.KEYCODE_BUTTON_B in pressedKeys),
        "X" to (KeyEvent.KEYCODE_BUTTON_X in pressedKeys),
        "Y" to (KeyEvent.KEYCODE_BUTTON_Y in pressedKeys),
        "LB" to (KeyEvent.KEYCODE_BUTTON_L1 in pressedKeys),
        "RB" to (KeyEvent.KEYCODE_BUTTON_R1 in pressedKeys),
        "L4" to (l4Code != null && l4Code in pressedKeys),
        "R4" to (r4Code != null && r4Code in pressedKeys),
        "View" to (KeyEvent.KEYCODE_BUTTON_SELECT in pressedKeys),
        "Menu" to (KeyEvent.KEYCODE_BUTTON_START in pressedKeys),
        "Home" to (KeyEvent.KEYCODE_BUTTON_MODE in pressedKeys),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "TEST",
            style = KhelaType.meta,
            color = KhelaColors.TextTertiary,
        )
        for ((label, isPressed) in keycaps) {
            val capShape = RoundedCornerShape(6.dp)
            Box(
                modifier = Modifier
                    .clip(capShape)
                    .background(if (isPressed) KhelaColors.Accent else Color.White.copy(alpha = 0.05f))
                    .border(
                        width = 1.dp,
                        color = if (isPressed) KhelaColors.Accent else Color.White.copy(alpha = 0.10f),
                        shape = capShape,
                    )
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = KhelaType.meta,
                    color = if (isPressed) KhelaColors.OnAccent else KhelaColors.TextSecondary,
                )
            }
        }
        TriggerBar(label = "LT", value = leftTrigger)
        TriggerBar(label = "RT", value = rightTrigger)
    }
}

@Composable
private fun TriggerBar(label: String, value: Float) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = label, style = KhelaType.meta, color = KhelaColors.TextTertiary)
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.12f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value.coerceIn(0f, 1f))
                    .height(4.dp)
                    .background(KhelaColors.Accent),
            )
        }
    }
}

@Composable
private fun PlayerJoinDashedRow(nextPlayer: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.14f),
                cornerRadius = CornerRadius(KhelaRadius.r12.toPx(), KhelaRadius.r12.toPx()),
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                ),
            )
        }
        Row(
            modifier = Modifier.padding(horizontal = KhelaSpace.s16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
        ) {
            Icon(
                imageVector = KhelaIcons.Plus,
                contentDescription = null,
                tint = KhelaColors.TextSecondary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Player $nextPlayer · press any button on another controller to join",
                style = KhelaType.label,
                color = KhelaColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun RemapPanel(
    pad: Pad,
    system: SystemId,
    systemBindings: List<Binding>,
    padOverrides: List<Binding>,
    awaitingTarget: Int?,
    onSelectSystem: (SystemId) -> Unit,
    onStartRemapTarget: (Int) -> Unit,
    onCancelCapture: () -> Unit,
    onReset: () -> Unit,
) {
    val effectiveByTarget = buildMap {
        for (b in systemBindings) put(b.target, b.keyCode)
        for (b in padOverrides) put(b.target, b.keyCode)
    }
    val remapRows = listOf(
        DataStoreBindingStore.RETRO_B to "B (bottom)",
        DataStoreBindingStore.RETRO_A to "A (right)",
        DataStoreBindingStore.RETRO_Y to "Y (left)",
        DataStoreBindingStore.RETRO_X to "X (top)",
        DataStoreBindingStore.RETRO_L to "L shoulder",
        DataStoreBindingStore.RETRO_R to "R shoulder",
        DataStoreBindingStore.RETRO_L2 to "L2 trigger",
        DataStoreBindingStore.RETRO_R2 to "R2 trigger",
        DataStoreBindingStore.RETRO_SELECT to "Select",
        DataStoreBindingStore.RETRO_START to "Start",
    )

    KhelaPanel {
        Column(verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "REMAP · ${pad.name.uppercase()}",
                    style = KhelaType.meta,
                    color = KhelaColors.TextTertiary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8)) {
                    if (awaitingTarget != null) {
                        KhelaButton(text = "Cancel", onClick = onCancelCapture, type = KhelaButtonType.Ghost)
                    }
                    KhelaButton(text = "Reset", onClick = onReset, type = KhelaButtonType.Ghost)
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8)) {
                items(
                    listOf(SystemId.NES, SystemId.SNES, SystemId.GBA, SystemId.N64, SystemId.PSX, SystemId.PSP),
                    key = { it.name },
                ) { sys ->
                    KhelaChip(
                        label = sys.displayName,
                        selected = sys == system,
                        onClick = { onSelectSystem(sys) },
                    )
                }
            }
            for ((target, label) in remapRows) {
                val code = effectiveByTarget[target]
                val valueText = if (awaitingTarget == target) {
                    "Press a button..."
                } else {
                    code?.let { KeyEvent.keyCodeToString(it).removePrefix("KEYCODE_BUTTON_").removePrefix("KEYCODE_") }
                        ?: "Unbound"
                }
                KhelaListRow(
                    title = label,
                    trailing = RowTrailing.Value(valueText),
                    onClick = { onStartRemapTarget(target) },
                )
            }
        }
    }
}

private fun connectionDisplayName(connection: Connection): String = when (connection) {
    Connection.BLUETOOTH -> "Bluetooth"
    Connection.USB -> "USB"
    Connection.BUILT_IN -> "Built-in"
    Connection.UNKNOWN -> "Connected"
}

private fun glyphDisplayName(glyphs: GlyphSet): String = when (glyphs) {
    GlyphSet.XBOX -> "Xbox"
    GlyphSet.NINTENDO -> "Nintendo"
    GlyphSet.PLAYSTATION -> "PlayStation"
}

const val GAMESIR_HELP_LINE =
    "Not listed? Hold View and Menu for 2 seconds to put your GameSir in Android mode. Touch-mapping modes are not supported."

@Preview(name = "S13-controllers-landscape", widthDp = 960, heightDp = 540, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun S13ControllersLandscapePreview() {
    val samplePad = Pad(
        deviceId = 1,
        descriptor = "gamesir_g8_plus",
        name = "GameSir G8 Plus",
        vendorId = 0x3537,
        productId = 0x1001,
        brand = PadBrand.GAMESIR,
        connection = Connection.BLUETOOTH,
        glyphs = GlyphSet.XBOX,
        abSwapped = false,
        player = 1,
        hasRumble = true,
        hasAnalogTriggers = true,
        extraKeys = setOf(KeyEvent.KEYCODE_BUTTON_1, KeyEvent.KEYCODE_BUTTON_2),
    )
    val legends = listOf(
        LegendItem(LegendButton.CONFIRM, "Change"),
        LegendItem(LegendButton.SECONDARY, "Remap"),
        LegendItem(LegendButton.BACK, "Back"),
    )
    KhelaTheme {
        ConsoleShellScaffold(
            activeTab = ShellTabId.SETTINGS,
            onSelectTab = {},
            onSearchClick = {},
            onControllersClick = {},
            padConnected = true,
            legends = legends,
            clockOverride = "18:24",
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = KhelaSpace.s24, end = KhelaSpace.s24, top = KhelaSpace.s16, bottom = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s32),
            ) {
                Column(
                    modifier = Modifier.width(200.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s4),
                ) {
                    val navItems = listOf(
                        "General" to KhelaIcons.Settings,
                        "Display" to KhelaIcons.Monitor,
                        "Audio" to KhelaIcons.Volume2,
                        "Controls" to KhelaIcons.Gamepad2,
                        "Saves and sync" to KhelaIcons.Save,
                        "Achievements" to KhelaIcons.Trophy,
                        "About and licences" to KhelaIcons.Cpu,
                    )
                    for ((label, icon) in navItems) {
                        val selected = label == "Controls"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                                .padding(horizontal = KhelaSpace.s12, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) KhelaColors.TextPrimary else KhelaColors.TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = label,
                                style = KhelaType.label,
                                color = if (selected) KhelaColors.TextPrimary else KhelaColors.TextSecondary,
                            )
                        }
                    }
                }
                ControllersScreenContent(
                    state = ControllersUiState(
                        pads = listOf(samplePad),
                        liveInput = LivePadInput(
                            deviceId = 1,
                            pressedKeys = setOf(KeyEvent.KEYCODE_BUTTON_1),
                            leftTrigger = 0f,
                            rightTrigger = 0.65f,
                        ),
                    ),
                    onCycleGlyphOverride = {},
                    onStartACheck = {},
                    onCancelCapture = {},
                    onAssignBackButtons = {},
                    onToggleRemapPanel = {},
                    onSelectRemapSystem = {},
                    onStartRemapTarget = { _, _ -> },
                    onResetBindings = {},
                    onToggleHideTouchWithPad = {},
                    onToggleRumble = {},
                    onOpenTouchEditor = {},
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}
