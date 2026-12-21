// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

@Preview(widthDp = 960, heightDp = 540, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun ComponentsPreview() {
    KhelaTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KhelaColors.BgBase)
                .padding(KhelaSpace.s24),
            verticalArrangement = Arrangement.spacedBy(KhelaSpace.s16),
        ) {
            KhelaTopBar(
                activeTab = ShellTabId.HOME,
                onSelectTab = {},
                onSearchClick = {},
                onControllersClick = {},
                padConnected = true,
                clockText = "18:24",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12)) {
                KhelaButton("Resume", onClick = {}, type = KhelaButtonType.Primary, icon = KhelaIcons.Play)
                KhelaButton("Save states", onClick = {}, type = KhelaButtonType.Secondary, icon = KhelaIcons.Save)
                KhelaButton("Details", onClick = {}, type = KhelaButtonType.Ghost)
                KhelaChip("All  214", selected = true, onClick = {})
                KhelaChip("SNES  48", selected = false, onClick = {})
                KhelaSegmentedControl(
                    options = listOf("Fast", "Balanced", "Accurate"),
                    selected = "Balanced",
                    labelOf = { it },
                    onSelect = {},
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s16)) {
                KhelaGameCard(
                    title = "Frostfox",
                    systemShortName = "GBA",
                    metaLine = "2 days ago",
                    coverModel = "file:///android_asset/preview-art/frostfox.webp",
                    onClick = {},
                    forceFocused = true,
                )
                KhelaGameCard(
                    title = "Moonbridge",
                    systemShortName = "GBC",
                    metaLine = "",
                    coverModel = null,
                    onClick = {},
                )
                KhelaSaveSlotCard(
                    slotLabel = "Auto",
                    timestamp = "Today 18:12",
                    thumbnailModel = "file:///android_asset/preview-art/gameplay-rustmoss.webp",
                    onClick = {},
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                ) {
                    KhelaListRow(
                        title = "Auto-save when leaving a game",
                        leadingIcon = KhelaIcons.History,
                        trailing = RowTrailing.Toggle(checked = true, onCheckedChange = {}),
                    )
                    KhelaListRow(
                        title = "Export all saves",
                        subtitle = "Zip of saves, states and screenshots",
                        leadingIcon = KhelaIcons.Download,
                        trailing = RowTrailing.Chevron,
                        onClick = {},
                    )
                    KhelaToast(text = "Saved to slot 1")
                }
            }
            ButtonLegendRow(
                items = listOf(
                    LegendItem(LegendButton.CONFIRM, "Open"),
                    LegendItem(LegendButton.SECONDARY, "Favourite"),
                    LegendItem(LegendButton.SEARCH, "Search"),
                    LegendItem(LegendButton.MENU, "Menu"),
                ),
            )
        }
    }
}
