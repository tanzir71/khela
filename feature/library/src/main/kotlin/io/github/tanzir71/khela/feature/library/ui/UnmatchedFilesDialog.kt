// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.designsystem.KhelaButton
import io.github.tanzir71.khela.designsystem.KhelaButtonType
import io.github.tanzir71.khela.designsystem.KhelaChip
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaPanel
import io.github.tanzir71.khela.designsystem.KhelaPanelDivider
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaType

data class UnmatchedFileUi(
    val fileUri: String,
    val fileName: String,
    val relativePath: String,
)

@Composable
fun UnmatchedFilesOverlay(
    files: List<UnmatchedFileUi>,
    onAssignSystem: (fileUri: String, system: SystemId) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFileUri by remember(files) { mutableStateOf(files.firstOrNull()?.fileUri) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss)
            .padding(KhelaSpace.s24),
        contentAlignment = Alignment.Center,
    ) {
        KhelaPanel(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .clickable(enabled = false, onClick = {}),
        ) {
            Column(
                modifier = Modifier.padding(KhelaSpace.s16),
                verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "UNMATCHED FILES",
                            style = KhelaType.meta,
                            color = KhelaColors.TextTertiary,
                        )
                        Text(
                            text = "Pick a system for each file",
                            style = KhelaType.heading,
                            color = KhelaColors.TextPrimary,
                        )
                    }
                    KhelaButton(
                        text = "Done",
                        onClick = onDismiss,
                        type = KhelaButtonType.Secondary,
                        icon = KhelaIcons.Check,
                    )
                }

                KhelaPanelDivider()

                if (files.isEmpty()) {
                    Text(
                        text = "All files have been placed into systems.",
                        style = KhelaType.body,
                        color = KhelaColors.TextSecondary,
                        modifier = Modifier.padding(vertical = KhelaSpace.s16),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                    ) {
                        items(
                            items = files,
                            key = { it.fileUri },
                            contentType = { "unmatched_item" },
                        ) { file ->
                            val expanded = selectedFileUri == file.fileUri
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedFileUri = file.fileUri },
                                verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                            ) {
                                Text(
                                    text = file.fileName,
                                    style = KhelaType.label,
                                    color = KhelaColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = file.relativePath,
                                    style = KhelaType.bodySmall,
                                    color = KhelaColors.TextTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (expanded) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                                    ) {
                                        items(
                                            items = SystemId.entries,
                                            key = { "${file.fileUri}_${it.name}" },
                                            contentType = { "sys_chip" },
                                        ) { sys ->
                                            KhelaChip(
                                                label = sys.shortName,
                                                selected = false,
                                                onClick = { onAssignSystem(file.fileUri, sys) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
