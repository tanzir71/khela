// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.settings.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tanzir71.khela.designsystem.ConsoleShellScaffold
import io.github.tanzir71.khela.designsystem.KhelaChip
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaListRow
import io.github.tanzir71.khela.designsystem.KhelaRadius
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaType
import io.github.tanzir71.khela.designsystem.LegendButton
import io.github.tanzir71.khela.designsystem.LegendItem
import io.github.tanzir71.khela.designsystem.PortraitShellScaffold
import io.github.tanzir71.khela.designsystem.RowTrailing
import io.github.tanzir71.khela.designsystem.ShellTabId

enum class SettingsSection(val label: String) {
    GENERAL("General"),
    DISPLAY("Display"),
    AUDIO("Audio"),
    CONTROLS("Controls"),
    SAVES("Saves and sync"),
    ACHIEVEMENTS("Achievements"),
    ABOUT("About and licences"),
}

private fun SettingsSection.icon(): ImageVector = when (this) {
    SettingsSection.GENERAL -> KhelaIcons.Settings
    SettingsSection.DISPLAY -> KhelaIcons.Monitor
    SettingsSection.AUDIO -> KhelaIcons.Volume2
    SettingsSection.CONTROLS -> KhelaIcons.Gamepad2
    SettingsSection.SAVES -> KhelaIcons.Save
    SettingsSection.ACHIEVEMENTS -> KhelaIcons.Trophy
    SettingsSection.ABOUT -> KhelaIcons.Cpu
}

data class LicenceEntryUi(
    val name: String,
    val spdx: String,
    val detail: String,
    val sourceUrl: String? = null,
)

data class SettingsUiState(
    val selectedSection: SettingsSection = SettingsSection.SAVES,
    val gamesFolderLabel: String = "Internal storage / Games",
    val saveFolderLabel: String = "Internal storage / khela",
    val fetchCoverArt: Boolean = true,
    val autoSaveOnLeave: Boolean = true,
    val shaderLabel: String = "Sharp pixels",
    val aspectLabel: String = "Core default",
    val integerScale: Boolean = false,
    val lowLatencyAudio: Boolean = true,
    val hideTouchWithPad: Boolean = true,
    val padConnected: Boolean = false,
    val appVersion: String = "1.0.0",
    val licenceEntries: List<LicenceEntryUi> = emptyList(),
)

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    isConsoleShell: Boolean,
    onSelectTab: (ShellTabId) -> Unit,
    onSelectSection: (SettingsSection) -> Unit,
    onChooseGamesFolder: () -> Unit,
    onChooseSaveFolder: () -> Unit,
    onToggleFetchArt: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onCycleShader: () -> Unit,
    onCycleAspect: () -> Unit,
    onToggleIntegerScale: (Boolean) -> Unit,
    onToggleLowLatencyAudio: (Boolean) -> Unit,
    onToggleHideTouchWithPad: (Boolean) -> Unit,
    onExportSaves: () -> Unit,
    onImportSaves: () -> Unit,
    onOpenControllers: () -> Unit,
    onRescanLibrary: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    controllersContent: (@Composable () -> Unit)? = null,
    clockOverride: String? = null,
) {
    val legends = remember(state.selectedSection) {
        if (state.selectedSection == SettingsSection.CONTROLS) {
            listOf(
                LegendItem(LegendButton.CONFIRM, "Change"),
                LegendItem(LegendButton.SECONDARY, "Remap"),
                LegendItem(LegendButton.BACK, "Back"),
            )
        } else {
            listOf(
                LegendItem(LegendButton.CONFIRM, "Change"),
                LegendItem(LegendButton.SHOULDER_L, "Section"),
                LegendItem(LegendButton.BACK, "Back"),
            )
        }
    }

    val bodyContent: @Composable (Modifier) -> Unit = { bodyMod ->
        SettingsSectionBody(
            state = state,
            onChooseGamesFolder = onChooseGamesFolder,
            onChooseSaveFolder = onChooseSaveFolder,
            onToggleFetchArt = onToggleFetchArt,
            onToggleAutoSave = onToggleAutoSave,
            onCycleShader = onCycleShader,
            onCycleAspect = onCycleAspect,
            onToggleIntegerScale = onToggleIntegerScale,
            onToggleLowLatencyAudio = onToggleLowLatencyAudio,
            onToggleHideTouchWithPad = onToggleHideTouchWithPad,
            onExportSaves = onExportSaves,
            onImportSaves = onImportSaves,
            onOpenControllers = onOpenControllers,
            onRescanLibrary = onRescanLibrary,
            controllersContent = controllersContent,
            modifier = bodyMod,
        )
    }

    if (isConsoleShell) {
        ConsoleShellScaffold(
            activeTab = ShellTabId.SETTINGS,
            onSelectTab = onSelectTab,
            onSearchClick = onSearchClick,
            onControllersClick = { onSelectSection(SettingsSection.CONTROLS) },
            padConnected = state.padConnected,
            legends = legends,
            clockOverride = clockOverride,
            modifier = modifier,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = KhelaSpace.s24, end = KhelaSpace.s24, top = KhelaSpace.s16, bottom = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s32),
            ) {
                // Section nav 200 dp
                Column(
                    modifier = Modifier.width(200.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s4),
                ) {
                    for (section in SettingsSection.entries) {
                        SectionNavRow(
                            section = section,
                            selected = section == state.selectedSection,
                            onClick = { onSelectSection(section) },
                        )
                    }
                }

                bodyContent(Modifier.weight(1f).fillMaxHeight())
            }
        }
    } else {
        PortraitShellScaffold(
            activeTab = ShellTabId.SETTINGS,
            onSelectTab = onSelectTab,
            modifier = modifier,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = KhelaSpace.screenEdgePortrait),
                verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
            ) {
                Spacer(Modifier.height(KhelaSpace.s4))
                Text("Settings", style = KhelaType.title, color = KhelaColors.TextPrimary)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                ) {
                    items(
                        items = SettingsSection.entries,
                        key = { it.name },
                        contentType = { "section_chip" },
                    ) { sec ->
                        KhelaChip(
                            label = sec.label,
                            selected = sec == state.selectedSection,
                            onClick = { onSelectSection(sec) },
                        )
                    }
                }
                bodyContent(Modifier.weight(1f).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun SectionNavRow(
    section: SettingsSection,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .then(
                if (focused) Modifier.border(1.5.dp, KhelaColors.Accent, shape) else Modifier,
            )
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = KhelaSpace.s12, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
    ) {
        Icon(
            imageVector = section.icon(),
            contentDescription = null,
            tint = if (selected) KhelaColors.TextPrimary else KhelaColors.TextSecondary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = section.label,
            style = KhelaType.label,
            color = if (selected) KhelaColors.TextPrimary else KhelaColors.TextSecondary,
        )
    }
}

@Composable
private fun SettingsSectionBody(
    state: SettingsUiState,
    onChooseGamesFolder: () -> Unit,
    onChooseSaveFolder: () -> Unit,
    onToggleFetchArt: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onCycleShader: () -> Unit,
    onCycleAspect: () -> Unit,
    onToggleIntegerScale: (Boolean) -> Unit,
    onToggleLowLatencyAudio: (Boolean) -> Unit,
    onToggleHideTouchWithPad: (Boolean) -> Unit,
    onExportSaves: () -> Unit,
    onImportSaves: () -> Unit,
    onOpenControllers: () -> Unit,
    onRescanLibrary: () -> Unit,
    controllersContent: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (state.selectedSection == SettingsSection.CONTROLS && controllersContent != null) {
        Box(modifier = modifier) {
            controllersContent()
        }
        return
    }

    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = KhelaSpace.s24),
        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
    ) {
        item(key = "sec_title", contentType = "header") {
            Text(
                text = state.selectedSection.label,
                style = KhelaType.title,
                color = KhelaColors.TextPrimary,
                modifier = Modifier.padding(bottom = KhelaSpace.s8),
            )
        }

        when (state.selectedSection) {
            SettingsSection.GENERAL -> {
                item(key = "g_folder", contentType = "row") {
                    KhelaListRow(
                        title = "Games folder",
                        leadingIcon = KhelaIcons.Folder,
                        trailing = RowTrailing.Value(state.gamesFolderLabel),
                        onClick = onChooseGamesFolder,
                    )
                }
                item(key = "g_rescan", contentType = "row") {
                    KhelaListRow(
                        title = "Rescan library",
                        subtitle = "Check for new or moved files",
                        leadingIcon = KhelaIcons.RefreshCw,
                        trailing = RowTrailing.Chevron,
                        onClick = onRescanLibrary,
                    )
                }
                item(key = "g_art", contentType = "row") {
                    KhelaListRow(
                        title = "Fetch cover art",
                        subtitle = "Download box art from libretro-thumbnails on device",
                        leadingIcon = KhelaIcons.Image,
                        trailing = RowTrailing.Toggle(state.fetchCoverArt, onToggleFetchArt),
                    )
                }
                item(key = "g_lang", contentType = "row") {
                    KhelaListRow(
                        title = "Language",
                        leadingIcon = KhelaIcons.Settings,
                        trailing = RowTrailing.Value("System default · English"),
                    )
                }
            }

            SettingsSection.DISPLAY -> {
                item(key = "d_shader", contentType = "row") {
                    KhelaListRow(
                        title = "Video filter",
                        leadingIcon = KhelaIcons.Monitor,
                        trailing = RowTrailing.Value(state.shaderLabel),
                        onClick = onCycleShader,
                    )
                }
                item(key = "d_aspect", contentType = "row") {
                    KhelaListRow(
                        title = "Aspect ratio",
                        leadingIcon = KhelaIcons.Layers,
                        trailing = RowTrailing.Value(state.aspectLabel),
                        onClick = onCycleAspect,
                    )
                }
                item(key = "d_int", contentType = "row") {
                    KhelaListRow(
                        title = "Integer scaling",
                        subtitle = "Keep pixel sizes uniform with black borders",
                        leadingIcon = KhelaIcons.LayoutGrid,
                        trailing = RowTrailing.Toggle(state.integerScale, onToggleIntegerScale),
                    )
                }
            }

            SettingsSection.AUDIO -> {
                item(key = "a_latency", contentType = "row") {
                    KhelaListRow(
                        title = "Low-latency audio",
                        subtitle = "Prefer AAudio / Oboe fast path when supported",
                        leadingIcon = KhelaIcons.Volume2,
                        trailing = RowTrailing.Toggle(state.lowLatencyAudio, onToggleLowLatencyAudio),
                    )
                }
            }

            SettingsSection.CONTROLS -> {
                item(key = "c_pads", contentType = "row") {
                    KhelaListRow(
                        title = "Controllers",
                        subtitle = "Manage connected gamepads, prompts and back buttons",
                        leadingIcon = KhelaIcons.Gamepad2,
                        trailing = RowTrailing.Chevron,
                        onClick = onOpenControllers,
                    )
                }
                item(key = "c_hide", contentType = "row") {
                    KhelaListRow(
                        title = "Hide touch controls while connected",
                        leadingIcon = KhelaIcons.Gamepad2,
                        trailing = RowTrailing.Toggle(state.hideTouchWithPad, onToggleHideTouchWithPad),
                    )
                }
            }

            SettingsSection.SAVES -> {
                item(key = "s_folder", contentType = "row") {
                    KhelaListRow(
                        title = "Save folder",
                        leadingIcon = KhelaIcons.Folder,
                        trailing = RowTrailing.Value(state.saveFolderLabel),
                        onClick = onChooseSaveFolder,
                    )
                }
                item(key = "s_auto", contentType = "row") {
                    KhelaListRow(
                        title = "Auto-save when leaving a game",
                        leadingIcon = KhelaIcons.History,
                        trailing = RowTrailing.Toggle(state.autoSaveOnLeave, onToggleAutoSave),
                    )
                }
                item(key = "s_export", contentType = "row") {
                    KhelaListRow(
                        title = "Export all saves",
                        subtitle = "Zip of saves, states and screenshots",
                        leadingIcon = KhelaIcons.Download,
                        trailing = RowTrailing.Chevron,
                        onClick = onExportSaves,
                    )
                }
                item(key = "s_import", contentType = "row") {
                    KhelaListRow(
                        title = "Import saves zip",
                        subtitle = "Merges without overwriting newer files",
                        leadingIcon = KhelaIcons.Folder,
                        trailing = RowTrailing.Chevron,
                        onClick = onImportSaves,
                    )
                }
                item(key = "s_tip", contentType = "tip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(KhelaRadius.r12))
                            .background(KhelaColors.AccentTint)
                            .border(1.dp, KhelaColors.Accent.copy(alpha = 0.25f), RoundedCornerShape(KhelaRadius.r12))
                            .padding(horizontal = KhelaSpace.s16, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                    ) {
                        Icon(
                            imageVector = KhelaIcons.Cloud,
                            contentDescription = null,
                            tint = KhelaColors.Accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Plain files in saves/<system>/<game>.srm and states/. Point Syncthing at this folder to sync across devices today.",
                            style = KhelaType.bodySmall,
                            color = KhelaColors.TextPrimary,
                        )
                    }
                }
                item(key = "s_cloud_hdr", contentType = "sub_header") {
                    Row(
                        modifier = Modifier.padding(top = KhelaSpace.s12),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                    ) {
                        Text("Cloud sync", style = KhelaType.heading, color = KhelaColors.TextPrimary)
                        VersionPill("v1.1")
                    }
                }
                item(key = "s_webdav", contentType = "row") {
                    KhelaListRow(
                        title = "WebDAV",
                        subtitle = "Nextcloud, NAS or any WebDAV server",
                        leadingIcon = KhelaIcons.Cloud,
                        trailing = RowTrailing.Value("Not set"),
                        enabled = false,
                    )
                }
            }

            SettingsSection.ACHIEVEMENTS -> {
                item(key = "ach_hdr", contentType = "sub_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                    ) {
                        Text("RetroAchievements", style = KhelaType.heading, color = KhelaColors.TextPrimary)
                        VersionPill("v1.1")
                    }
                }
                item(key = "ach_v11", contentType = "row") {
                    KhelaListRow(
                        title = "RetroAchievements account",
                        subtitle = "Opt-in token sign-in and hardcore mode planned for v1.1. No account is needed to play.",
                        leadingIcon = KhelaIcons.Trophy,
                        trailing = RowTrailing.Value("Not set"),
                        enabled = false,
                    )
                }
            }

            SettingsSection.ABOUT -> {
                item(key = "ab_app", contentType = "row") {
                    KhelaListRow(
                        title = "khela ${state.appVersion}",
                        subtitle = "Free, open source retro emulator (GPL-3.0-or-later). No ads, accounts or analytics.",
                        leadingIcon = KhelaIcons.Gamepad2,
                        trailing = RowTrailing.Value("GPL-3.0"),
                    )
                }
                items(
                    items = state.licenceEntries,
                    key = { it.name },
                    contentType = { "licence_row" },
                ) { entry ->
                    KhelaListRow(
                        title = entry.name,
                        subtitle = entry.detail,
                        trailing = RowTrailing.Value(entry.spdx),
                        onClick = entry.sourceUrl?.let { url ->
                            { runCatching { uriHandler.openUri(url) } }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionPill(label: String) {
    Box(
        modifier = Modifier
            .border(1.dp, KhelaColors.LineStrong, RoundedCornerShape(percent = 50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(label, style = KhelaType.meta, color = KhelaColors.TextSecondary)
    }
}

@Preview(widthDp = 960, heightDp = 540, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun S09SettingsSavesLandscapePreview() {
    KhelaTheme {
        SettingsScreen(
            state = SettingsUiState(
                selectedSection = SettingsSection.SAVES,
                saveFolderLabel = "Internal storage / khela",
                autoSaveOnLeave = true,
                padConnected = true,
            ),
            isConsoleShell = true,
            onSelectTab = {},
            onSelectSection = {},
            onChooseGamesFolder = {},
            onChooseSaveFolder = {},
            onToggleFetchArt = {},
            onToggleAutoSave = {},
            onCycleShader = {},
            onCycleAspect = {},
            onToggleIntegerScale = {},
            onToggleLowLatencyAudio = {},
            onToggleHideTouchWithPad = {},
            onExportSaves = {},
            onImportSaves = {},
            onOpenControllers = {},
            onRescanLibrary = {},
            onSearchClick = {},
            clockOverride = "18:24",
        )
    }
}
