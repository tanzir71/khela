// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.designsystem.ButtonLegendRow
import io.github.tanzir71.khela.designsystem.KhelaButton
import io.github.tanzir71.khela.designsystem.KhelaButtonType
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaMark
import io.github.tanzir71.khela.designsystem.KhelaPanel
import io.github.tanzir71.khela.designsystem.KhelaPanelDivider
import io.github.tanzir71.khela.designsystem.KhelaRadius
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaStatusDot
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaType
import io.github.tanzir71.khela.designsystem.LegendButton
import io.github.tanzir71.khela.designsystem.LegendItem
import io.github.tanzir71.khela.designsystem.StatusDotTone

data class SetupSystemRow(
    val system: SystemId,
    val count: Int,
    val biosRecommended: Boolean = false,
)

data class SetupBiosRow(
    val system: SystemId,
    val fileName: String,
    val verified: Boolean,
    val required: Boolean,
)

data class SetupUiState(
    val step: Int = 1, // 1 = Pick folder, 2 = Scan, 3 = BIOS
    val folderLabel: String? = null,
    val filesSeen: Int = 0,
    val progress: Float = 0f,
    val isScanning: Boolean = false,
    val systemsFound: List<SetupSystemRow> = emptyList(),
    val biosRows: List<SetupBiosRow> = emptyList(),
    val unmatchedCount: Int = 0,
)

@Composable
fun SetupScreen(
    state: SetupUiState,
    onChooseFolder: () -> Unit,
    onContinue: () -> Unit,
    onAddBios: () -> Unit,
    onSkipBios: () -> Unit,
    modifier: Modifier = Modifier,
    onUnmatchedClick: () -> Unit = {},
) {
    val primaryFocus = remember { FocusRequester() }
    LaunchedEffect(state.step) {
        runCatching { primaryFocus.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KhelaColors.BgBase),
    ) {
        KhelaMark(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = KhelaSpace.s32, top = 20.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = KhelaSpace.s32, end = KhelaSpace.s32, top = 64.dp, bottom = 52.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Left column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = KhelaSpace.s32, end = KhelaSpace.s32),
                verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
            ) {
                Text(
                    text = "SET UP · STEP ${state.step} OF 3",
                    style = KhelaType.meta,
                    color = KhelaColors.TextTertiary,
                )
                val headline = when (state.step) {
                    1 -> "Point khela at your games"
                    2 -> "Finding your games"
                    else -> "Check BIOS files"
                }
                Text(
                    text = headline,
                    style = KhelaType.display,
                    color = KhelaColors.TextPrimary,
                )
                val body = when (state.step) {
                    1 -> "Pick the folder where you keep your game files. khela keeps read access after restarts and updates."
                    2 -> "khela reads the folder you picked and matches each file by its checksum. Nothing leaves this device and no account is needed."
                    else -> "Most cartridge systems run without BIOS files. Disc consoles work best with your own console dumps."
                }
                Text(
                    text = body,
                    style = KhelaType.body,
                    color = KhelaColors.TextSecondary,
                    modifier = Modifier.width(360.dp),
                )

                Spacer(Modifier.height(KhelaSpace.s8))
                SetupStepIndicator(currentStep = state.step)
                Spacer(Modifier.height(KhelaSpace.s16))

                Row(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12)) {
                    when (state.step) {
                        1 -> {
                            KhelaButton(
                                text = "Choose folder",
                                onClick = onChooseFolder,
                                type = KhelaButtonType.Primary,
                                icon = KhelaIcons.Folder,
                                modifier = Modifier
                                    .focusRequester(primaryFocus)
                                    .semantics { testTag = "setup_choose_folder_btn" },
                            )
                        }
                        2 -> {
                            KhelaButton(
                                text = "Continue",
                                onClick = onContinue,
                                type = KhelaButtonType.Primary,
                                icon = KhelaIcons.ChevronRight,
                                modifier = Modifier
                                    .focusRequester(primaryFocus)
                                    .semantics { testTag = "setup_continue_btn" },
                            )
                            KhelaButton(
                                text = "Change folder",
                                onClick = onChooseFolder,
                                type = KhelaButtonType.Ghost,
                                icon = KhelaIcons.Folder,
                            )
                        }
                        else -> {
                            KhelaButton(
                                text = "Finish",
                                onClick = onContinue,
                                type = KhelaButtonType.Primary,
                                icon = KhelaIcons.Check,
                                modifier = Modifier
                                    .focusRequester(primaryFocus)
                                    .semantics { testTag = "setup_finish_btn" },
                            )
                            KhelaButton(
                                text = "Add BIOS file",
                                onClick = onAddBios,
                                type = KhelaButtonType.Secondary,
                                icon = KhelaIcons.Plus,
                            )
                            KhelaButton(
                                text = "Skip for now",
                                onClick = onSkipBios,
                                type = KhelaButtonType.Ghost,
                            )
                        }
                    }
                }
            }

            // Right scan panel 420 dp
            KhelaPanel(
                modifier = Modifier.width(420.dp),
            ) {
                // Folder header row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KhelaSpace.s16, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(KhelaRadius.r8))
                            .background(KhelaColors.Surface2),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KhelaIcons.Folder,
                            contentDescription = null,
                            tint = KhelaColors.TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.folderLabel ?: "No folder selected",
                            style = KhelaType.label,
                            color = KhelaColors.TextPrimary,
                        )
                        Text(
                            text = if (state.folderLabel != null) {
                                "Access kept after restarts and updates"
                            } else {
                                "Choose your games folder to begin"
                            },
                            style = KhelaType.bodySmall,
                            color = KhelaColors.TextSecondary,
                        )
                    }
                    if (state.folderLabel != null) {
                        Icon(
                            imageVector = KhelaIcons.Check,
                            contentDescription = null,
                            tint = KhelaColors.Accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                if (state.step >= 2) {
                    // Progress bar row
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = KhelaSpace.s16, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (state.isScanning) {
                                    "Scanning · ${state.filesSeen} files"
                                } else {
                                    "Scanned · ${state.filesSeen} files"
                                },
                                style = KhelaType.bodySmall,
                                color = KhelaColors.TextSecondary,
                            )
                            Text(
                                text = "${(state.progress.coerceIn(0f, 1f) * 100).toInt()}%",
                                style = KhelaType.label,
                                color = KhelaColors.TextPrimary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.12f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(state.progress.coerceIn(0f, 1f))
                                    .height(4.dp)
                                    .background(KhelaColors.Accent),
                            )
                        }
                    }

                    KhelaPanelDivider()

                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        if (state.step == 3) {
                            if (state.biosRows.isEmpty()) {
                                item(key = "bios_all_ok", contentType = "bios_empty") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = KhelaSpace.s16, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                                    ) {
                                        KhelaStatusDot(StatusDotTone.Ok)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "All BIOS files look ready",
                                                style = KhelaType.label,
                                                color = KhelaColors.TextPrimary,
                                            )
                                            Text(
                                                text = "You can add optional BIOS files any time in Systems.",
                                                style = KhelaType.bodySmall,
                                                color = KhelaColors.TextSecondary,
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(
                                    items = state.biosRows,
                                    key = { "${it.system.name}_${it.fileName}" },
                                    contentType = { "bios_row" },
                                ) { row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = KhelaSpace.s16, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                                    ) {
                                        KhelaStatusDot(if (row.verified) StatusDotTone.Ok else StatusDotTone.Warn)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${row.system.shortName} · ${row.fileName}",
                                                style = KhelaType.label,
                                                color = KhelaColors.TextPrimary,
                                            )
                                            Text(
                                                text = when {
                                                    row.verified -> "Verified"
                                                    row.required -> "Required for this system"
                                                    else -> "Optional · built-in fallback available"
                                                },
                                                style = KhelaType.bodySmall,
                                                color = KhelaColors.TextSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            items(
                                items = state.systemsFound,
                                key = { it.system.name },
                                contentType = { "system_row" },
                            ) { row ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = KhelaSpace.s16, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                                ) {
                                    KhelaStatusDot(if (row.biosRecommended) StatusDotTone.Warn else StatusDotTone.Ok)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.system.displayName,
                                            style = KhelaType.label,
                                            color = KhelaColors.TextPrimary,
                                        )
                                        if (row.biosRecommended) {
                                            Text(
                                                text = "BIOS recommended",
                                                style = KhelaType.bodySmall,
                                                color = KhelaColors.TextSecondary,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${row.count} games",
                                        style = KhelaType.bodySmall,
                                        color = KhelaColors.TextSecondary,
                                    )
                                }
                            }

                            if (state.step == 2 && state.unmatchedCount > 0) {
                                item(key = "unmatched", contentType = "unmatched_row") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(role = Role.Button, onClick = onUnmatchedClick)
                                            .padding(horizontal = KhelaSpace.s16, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                                    ) {
                                        KhelaStatusDot(StatusDotTone.Neutral)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Unmatched", style = KhelaType.label, color = KhelaColors.TextPrimary)
                                            Text(
                                                "Tap to pick a system or cover",
                                                style = KhelaType.bodySmall,
                                                color = KhelaColors.TextSecondary,
                                            )
                                        }
                                        Text(
                                            text = "${state.unmatchedCount} files",
                                            style = KhelaType.bodySmall,
                                            color = KhelaColors.TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ButtonLegendRow(
            items = listOf(
                LegendItem(LegendButton.CONFIRM, if (state.step == 1) "Choose folder" else "Continue"),
                LegendItem(LegendButton.SEARCH, "Change folder"),
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = KhelaSpace.s24, bottom = KhelaSpace.s12),
        )
    }
}

@Composable
private fun SetupStepIndicator(currentStep: Int) {
    val labels = listOf(
        1 to "Choose a games folder",
        2 to "Scan and match",
        3 to "Check BIOS files",
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for ((num, text) in labels) {
            val done = num < currentStep
            val active = num == currentStep
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .then(
                            when {
                                done -> Modifier.background(KhelaColors.AccentTint)
                                active -> Modifier.border(1.5.dp, KhelaColors.Accent, CircleShape)
                                else -> Modifier.border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        done -> Icon(
                            imageVector = KhelaIcons.Check,
                            contentDescription = null,
                            tint = KhelaColors.Accent,
                            modifier = Modifier.size(12.dp),
                        )
                        active -> Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(KhelaColors.Accent),
                        )
                    }
                }
                Text(
                    text = text,
                    style = KhelaType.label,
                    color = if (done || active) KhelaColors.TextPrimary else KhelaColors.TextTertiary,
                )
            }
        }
    }
}

@Preview(widthDp = 960, heightDp = 540, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun S01SetupLandscapePreview() {
    KhelaTheme {
        SetupScreen(
            state = SetupUiState(
                step = 2,
                folderLabel = "Internal storage / Games",
                filesSeen = 1204,
                progress = 0.72f,
                isScanning = true,
                systemsFound = listOf(
                    SetupSystemRow(SystemId.SNES, 48),
                    SetupSystemRow(SystemId.GBA, 36),
                    SetupSystemRow(SystemId.NES, 31),
                    SetupSystemRow(SystemId.PSX, 22, biosRecommended = true),
                    SetupSystemRow(SystemId.MEGADRIVE, 19),
                ),
                unmatchedCount = 7,
            ),
            onChooseFolder = {},
            onContinue = {},
            onAddBios = {},
            onSkipBios = {},
        )
    }
}
