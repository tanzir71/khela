// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.systems.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tanzir71.khela.contracts.BiosCheck
import io.github.tanzir71.khela.contracts.BiosRequirement
import io.github.tanzir71.khela.contracts.BiosStatus
import io.github.tanzir71.khela.contracts.CoreInfo
import io.github.tanzir71.khela.contracts.Preset
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.designsystem.ConsoleShellScaffold
import io.github.tanzir71.khela.designsystem.KhelaButton
import io.github.tanzir71.khela.designsystem.KhelaButtonType
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaPanel
import io.github.tanzir71.khela.designsystem.KhelaPanelDivider
import io.github.tanzir71.khela.designsystem.KhelaRadius
import io.github.tanzir71.khela.designsystem.KhelaSegmentedControl
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaStatusDot
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaType
import io.github.tanzir71.khela.designsystem.LegendButton
import io.github.tanzir71.khela.designsystem.LegendItem
import io.github.tanzir71.khela.designsystem.PortraitShellScaffold
import io.github.tanzir71.khela.designsystem.ShellTabId
import io.github.tanzir71.khela.designsystem.StatusDotTone

data class SystemRowUi(
    val system: SystemId,
    val makerYear: String,
    val gameCount: Int,
    val selectedCoreName: String,
    val biosAttention: Boolean,
)

data class SystemsUiState(
    val systems: List<SystemRowUi> = emptyList(),
    val selectedSystem: SystemId = SystemId.PSX,
    val selectedMakerYear: String = "Sony · 1994",
    val selectedGameCount: Int = 0,
    val availableCores: List<CoreInfo> = emptyList(),
    val selectedCoreId: String = "",
    val selectedPreset: Preset = Preset.BALANCED,
    val biosChecks: List<BiosCheck> = emptyList(),
    val biosPendingDocs: Boolean = false,
    val padConnected: Boolean = false,
)

@Composable
fun SystemsScreen(
    state: SystemsUiState,
    isConsoleShell: Boolean,
    onSelectTab: (ShellTabId) -> Unit,
    onSelectSystem: (SystemId) -> Unit,
    onSelectCore: (String) -> Unit,
    onSelectPreset: (Preset) -> Unit,
    onAddBios: () -> Unit,
    onSearchClick: () -> Unit,
    onControllersClick: () -> Unit,
    modifier: Modifier = Modifier,
    clockOverride: String? = null,
) {
    val legends = remember {
        listOf(
            LegendItem(LegendButton.CONFIRM, "Open"),
            LegendItem(LegendButton.SECONDARY, "Add BIOS"),
            LegendItem(LegendButton.BACK, "Back"),
        )
    }

    if (isConsoleShell) {
        ConsoleShellScaffold(
            activeTab = ShellTabId.SYSTEMS,
            onSelectTab = onSelectTab,
            onSearchClick = onSearchClick,
            onControllersClick = onControllersClick,
            padConnected = state.padConnected,
            legends = legends,
            clockOverride = clockOverride,
            modifier = modifier,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = KhelaSpace.s24, end = KhelaSpace.s24, top = KhelaSpace.s12, bottom = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s24),
            ) {
                SystemsListPane(
                    systems = state.systems,
                    selected = state.selectedSystem,
                    onSelectSystem = onSelectSystem,
                    modifier = Modifier.width(300.dp).fillMaxHeight(),
                )
                SystemDetailPane(
                    state = state,
                    onSelectCore = onSelectCore,
                    onSelectPreset = onSelectPreset,
                    onAddBios = onAddBios,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    } else {
        PortraitShellScaffold(
            activeTab = ShellTabId.SYSTEMS,
            onSelectTab = onSelectTab,
            modifier = modifier,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = KhelaSpace.screenEdgePortrait),
                verticalArrangement = Arrangement.spacedBy(KhelaSpace.s16),
            ) {
                item(key = "title") {
                    Spacer(Modifier.height(KhelaSpace.s16))
                    Text("Systems", style = KhelaType.title, color = KhelaColors.TextPrimary)
                }
                item(key = "detail") {
                    SystemDetailPane(
                        state = state,
                        onSelectCore = onSelectCore,
                        onSelectPreset = onSelectPreset,
                        onAddBios = onAddBios,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                items(state.systems, key = { it.system.name }) { row ->
                    SystemListRow(
                        row = row,
                        selected = row.system == state.selectedSystem,
                        onClick = { onSelectSystem(row.system) },
                    )
                }
                item(key = "bottom_pad") { Spacer(Modifier.height(KhelaSpace.s16)) }
            }
        }
    }
}

@Composable
private fun SystemsListPane(
    systems: List<SystemRowUi>,
    selected: SystemId,
    onSelectSystem: (SystemId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedFocus = remember { FocusRequester() }
    LaunchedEffect(selected) {
        runCatching { selectedFocus.requestFocus() }
    }
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(systems, key = { it.system.name }) { row ->
            val isSelected = row.system == selected
            SystemListRow(
                row = row,
                selected = isSelected,
                onClick = { onSelectSystem(row.system) },
                modifier = if (isSelected) Modifier.focusRequester(selectedFocus) else Modifier,
            )
        }
    }
}

@Composable
private fun SystemListRow(
    row: SystemRowUi,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .then(
                when {
                    selected -> Modifier.border(1.5.dp, KhelaColors.Accent, shape)
                    focused -> Modifier.border(1.dp, KhelaColors.Accent.copy(alpha = 0.7f), shape)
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
            .padding(horizontal = KhelaSpace.s12, vertical = KhelaSpace.s8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
    ) {
        KhelaStatusDot(if (row.biosAttention) StatusDotTone.Warn else StatusDotTone.Ok)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = row.system.displayName,
                style = KhelaType.label,
                color = KhelaColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${row.gameCount} · ${row.selectedCoreName}".uppercase(),
                style = KhelaType.meta,
                color = KhelaColors.TextTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SystemDetailPane(
    state: SystemsUiState,
    onSelectCore: (String) -> Unit,
    onSelectPreset: (Preset) -> Unit,
    onAddBios: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s16),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(KhelaSpace.s4)) {
            Text(
                text = "${state.selectedMakerYear} · ${state.selectedGameCount} GAMES".uppercase(),
                style = KhelaType.meta,
                color = KhelaColors.TextTertiary,
            )
            Text(
                text = state.selectedSystem.displayName,
                style = KhelaType.title,
                color = KhelaColors.TextPrimary,
            )
        }

        // Core & Preset segmented controls side by side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s24),
        ) {
            if (state.availableCores.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CORE", style = KhelaType.meta, color = KhelaColors.TextTertiary)
                    KhelaSegmentedControl(
                        options = state.availableCores,
                        selected = state.availableCores.firstOrNull { it.id == state.selectedCoreId }
                            ?: state.availableCores.first(),
                        labelOf = { it.displayName },
                        onSelect = { onSelectCore(it.id) },
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("PRESET", style = KhelaType.meta, color = KhelaColors.TextTertiary)
                KhelaSegmentedControl(
                    options = Preset.entries,
                    selected = state.selectedPreset,
                    labelOf = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                    onSelect = onSelectPreset,
                )
            }
        }

        // BIOS panel
        KhelaPanel(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KhelaSpace.s16, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                ) {
                    Icon(
                        imageVector = KhelaIcons.ShieldCheck,
                        contentDescription = null,
                        tint = KhelaColors.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text("BIOS files", style = KhelaType.heading, color = KhelaColors.TextPrimary)
                }
                Text("CHECKED BY MD5", style = KhelaType.meta, color = KhelaColors.TextTertiary)
            }

            if (state.biosPendingDocs) {
                KhelaPanelDivider()
                Text(
                    text = "BIOS: check docs",
                    style = KhelaType.bodySmall,
                    color = KhelaColors.TextSecondary,
                    modifier = Modifier.padding(KhelaSpace.s16),
                )
            } else if (state.biosChecks.isEmpty()) {
                KhelaPanelDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KhelaSpace.s16, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                ) {
                    KhelaStatusDot(StatusDotTone.Ok)
                    Text(
                        text = "No BIOS required for ${state.selectedSystem.displayName}",
                        style = KhelaType.bodySmall,
                        color = KhelaColors.TextSecondary,
                    )
                }
            } else {
                for (check in state.biosChecks) {
                    KhelaPanelDivider()
                    val tone = when (check.status) {
                        BiosStatus.VERIFIED -> StatusDotTone.Ok
                        BiosStatus.MISSING, BiosStatus.WRONG_HASH -> StatusDotTone.Warn
                    }
                    val statusText = when (check.status) {
                        BiosStatus.VERIFIED -> "Verified"
                        BiosStatus.MISSING -> "Missing"
                        BiosStatus.WRONG_HASH -> "Wrong hash"
                    }
                    val shortHash = check.requirement.md5.take(4) + "..." + check.requirement.md5.takeLast(4)
                    val regionPrefix = check.requirement.region?.let { "$it · " }.orEmpty()
                    val sub = when (check.status) {
                        BiosStatus.VERIFIED -> "${regionPrefix}md5 $shortHash"
                        BiosStatus.MISSING -> "${regionPrefix}${check.requirement.note ?: "md5 $shortHash"}"
                        BiosStatus.WRONG_HASH -> "${regionPrefix}Expected md5 $shortHash"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = KhelaSpace.s16, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                    ) {
                        KhelaStatusDot(tone)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = check.requirement.fileName,
                                style = KhelaType.label,
                                color = KhelaColors.TextPrimary,
                            )
                            Text(
                                text = sub,
                                style = KhelaType.bodySmall,
                                color = KhelaColors.TextSecondary,
                            )
                        }
                        Text(
                            text = statusText,
                            style = KhelaType.label,
                            color = if (check.status == BiosStatus.VERIFIED) KhelaColors.TextPrimary else KhelaColors.TextSecondary,
                        )
                    }
                }
            }
        }

        // Footer
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s16),
        ) {
            KhelaButton(
                text = "Add BIOS file",
                onClick = onAddBios,
                type = KhelaButtonType.Secondary,
                icon = KhelaIcons.Plus,
            )
            Text(
                text = "Use your own console dumps. khela never downloads BIOS files.",
                style = KhelaType.bodySmall,
                color = KhelaColors.TextTertiary,
            )
        }
    }
}

@Preview(widthDp = 960, heightDp = 540, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun S08SystemsBiosLandscapePreview() {
    KhelaTheme {
        val psxCores = listOf(
            CoreInfo("pcsx_rearmed", "PCSX-ReARMed", setOf(SystemId.PSX), "libpcsx_rearmed_libretro_android.so", "GPL-2.0-only", false, "", null, "2026-12-21"),
            CoreInfo("mednafen_psx_hw", "Beetle PSX", setOf(SystemId.PSX), "libmednafen_psx_hw_libretro_android.so", "GPL-2.0-only", false, "", null, "2026-12-21"),
        )
        SystemsScreen(
            state = SystemsUiState(
                systems = listOf(
                    SystemRowUi(SystemId.SNES, "Nintendo · 1990", 48, "snes9x", false),
                    SystemRowUi(SystemId.GBA, "Nintendo · 2001", 36, "mgba", false),
                    SystemRowUi(SystemId.NES, "Nintendo · 1983", 31, "fceumm", false),
                    SystemRowUi(SystemId.PSX, "Sony · 1994", 22, "pcsx-rearmed", true),
                    SystemRowUi(SystemId.MEGADRIVE, "Sega · 1988", 19, "genesis plus gx", false),
                    SystemRowUi(SystemId.NDS, "Nintendo · 2004", 14, "melonds", false),
                    SystemRowUi(SystemId.PSP, "Sony · 2004", 12, "ppsspp", false),
                    SystemRowUi(SystemId.N64, "Nintendo · 1996", 9, "mupen64plus-next", false),
                ),
                selectedSystem = SystemId.PSX,
                selectedMakerYear = "Sony · 1994",
                selectedGameCount = 22,
                availableCores = psxCores,
                selectedCoreId = "pcsx_rearmed",
                selectedPreset = Preset.BALANCED,
                biosChecks = listOf(
                    BiosCheck(
                        BiosRequirement(SystemId.PSX, "scph5501.bin", "490f666e1afb15b7362b406ed1cea246", "USA", false, null),
                        BiosStatus.VERIFIED,
                    ),
                    BiosCheck(
                        BiosRequirement(SystemId.PSX, "scph7001.bin", "1e68c231d0896b7eadcad1d7d8e76129", "USA", false, "using built-in HLE BIOS"),
                        BiosStatus.MISSING,
                    ),
                    BiosCheck(
                        BiosRequirement(SystemId.PSX, "scph1001.bin", "924e392ed05558ffdb115408c263dccf", "USA", false, "using built-in HLE BIOS"),
                        BiosStatus.MISSING,
                    ),
                ),
                padConnected = true,
            ),
            isConsoleShell = true,
            onSelectTab = {},
            onSelectSystem = {},
            onSelectCore = {},
            onSelectPreset = {},
            onAddBios = {},
            onSearchClick = {},
            onControllersClick = {},
            clockOverride = "18:24",
        )
    }
}
