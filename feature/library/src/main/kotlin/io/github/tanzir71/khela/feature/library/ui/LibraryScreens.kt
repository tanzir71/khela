// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.designsystem.ConsoleShellScaffold
import io.github.tanzir71.khela.designsystem.KhelaButton
import io.github.tanzir71.khela.designsystem.KhelaButtonType
import io.github.tanzir71.khela.designsystem.KhelaChip
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaGameCard
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaRadius
import io.github.tanzir71.khela.designsystem.KhelaSize
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaStatusDot
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaType
import io.github.tanzir71.khela.designsystem.LegendButton
import io.github.tanzir71.khela.designsystem.LegendItem
import io.github.tanzir71.khela.designsystem.PortraitShellScaffold
import io.github.tanzir71.khela.designsystem.PreviewFakeData
import io.github.tanzir71.khela.designsystem.ShellTabId
import io.github.tanzir71.khela.designsystem.StatusDotTone

enum class LibrarySort(val label: String) {
    RECENT("Recently played"),
    AZ("A–Z"),
    SYSTEM("System"),
}

data class LibraryUiState(
    val games: List<Game> = emptyList(),
    val totalCount: Int = 0,
    val systemCounts: Map<SystemId, Int> = emptyMap(),
    val selectedSystem: SystemId? = null,
    val sort: LibrarySort = LibrarySort.RECENT,
    val searchQuery: String = "",
    val unmatchedCount: Int = 0,
    val padConnected: Boolean = false,
    val permissionLost: Boolean = false,
    val folderName: String = "Internal storage / Games",
)

@Composable
fun LibraryLandscapeScreen(
    state: LibraryUiState,
    onSelectTab: (ShellTabId) -> Unit,
    onSelectSystem: (SystemId?) -> Unit,
    onCycleSort: () -> Unit,
    onGameClick: (Game) -> Unit,
    onSearchClick: () -> Unit,
    onControllersClick: () -> Unit,
    onChooseFolder: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenUnmatched: () -> Unit = {},
    clockOverride: String? = null,
) {
    var focusedGame by remember(state.games) { mutableStateOf(state.games.firstOrNull()) }
    val firstCardFocus = remember { FocusRequester() }
    var didInitialFocus by remember(state.games.firstOrNull()?.id) { mutableStateOf(false) }

    val legends = remember {
        listOf(
            LegendItem(LegendButton.CONFIRM, "Open"),
            LegendItem(LegendButton.SECONDARY, "Favourite"),
            LegendItem(LegendButton.SHOULDER_L, "System"),
            LegendItem(LegendButton.SEARCH, "Search"),
        )
    }

    ConsoleShellScaffold(
        activeTab = ShellTabId.LIBRARY,
        onSelectTab = onSelectTab,
        onSearchClick = onSearchClick,
        onControllersClick = onControllersClick,
        padConnected = state.padConnected,
        legends = legends,
        ambientCoverModel = focusedGame?.coverUri,
        ambientAlpha = 0.35f,
        clockOverride = clockOverride,
        modifier = modifier,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 40.dp),
            ) {
                if (state.permissionLost) {
                    PermissionLostBanner(
                        folderName = state.folderName,
                        onRegrantClick = onChooseFolder,
                        modifier = Modifier.padding(top = KhelaSpace.s8, bottom = KhelaSpace.s8),
                    )
                }

                // Filter chips + Sort
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = KhelaSpace.s12, bottom = KhelaSpace.s16),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                    ) {
                        item(key = "chip_all", contentType = "filter_chip") {
                            KhelaChip(
                                label = "All  ${state.totalCount}",
                                selected = state.selectedSystem == null,
                                onClick = { onSelectSystem(null) },
                            )
                        }
                        items(
                            items = state.systemCounts.entries.toList(),
                            key = { it.key.name },
                            contentType = { "filter_chip" },
                        ) { (sys, count) ->
                            KhelaChip(
                                label = "${sys.shortName}  $count",
                                selected = state.selectedSystem == sys,
                                onClick = { onSelectSystem(sys) },
                            )
                        }
                        if (state.unmatchedCount > 0) {
                            item(key = "chip_unmatched", contentType = "filter_chip") {
                                KhelaChip(
                                    label = "Unmatched  ${state.unmatchedCount}",
                                    selected = false,
                                    onClick = onOpenUnmatched,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onCycleSort)
                            .padding(horizontal = KhelaSpace.s8, vertical = KhelaSpace.s4),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = KhelaIcons.SlidersHorizontal,
                            contentDescription = "Sort",
                            tint = KhelaColors.TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = state.sort.label,
                            style = KhelaType.label,
                            color = KhelaColors.TextSecondary,
                        )
                    }
                }

                if (state.games.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                        ) {
                            Text("No games yet", style = KhelaType.title, color = KhelaColors.TextPrimary)
                            KhelaButton(
                                text = "Choose folder",
                                onClick = onChooseFolder,
                                type = KhelaButtonType.Secondary,
                                icon = KhelaIcons.Folder,
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = KhelaSize.cardCoverWidth),
                        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s16),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        contentPadding = PaddingValues(bottom = 84.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items = state.games,
                            key = { _, game -> game.id.value },
                            contentType = { _, game -> if (game.coverUri != null) "game_card" else "game_card_no_art" },
                        ) { index, game ->
                            if (index == 0 && !didInitialFocus) {
                                LaunchedEffect(game.id) {
                                    didInitialFocus = true
                                    runCatching { firstCardFocus.requestFocus() }
                                }
                            }
                            KhelaGameCard(
                                title = game.title,
                                systemShortName = game.system.shortName,
                                metaLine = formatRelativeTime(game.lastPlayedAt),
                                coverModel = game.coverUri,
                                isMissing = game.isMissing,
                                onFocused = { focusedGame = game },
                                onClick = { onGameClick(game) },
                                modifier = Modifier
                                    .then(if (index == 0) Modifier.focusRequester(firstCardFocus) else Modifier)
                                    .semantics { testTag = "lib_card_$index" },
                            )
                        }
                    }
                }
            }

            // Bottom scroll fade (96 dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to KhelaColors.BgBase,
                        ),
                    ),
            )
        }
    }
}

@Composable
fun LibraryPortraitScreen(
    state: LibraryUiState,
    onSelectTab: (ShellTabId) -> Unit,
    onSelectSystem: (SystemId?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onGameClick: (Game) -> Unit,
    onChooseFolder: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenUnmatched: () -> Unit = {},
) {
    PortraitShellScaffold(
        activeTab = ShellTabId.LIBRARY,
        onSelectTab = onSelectTab,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = KhelaSpace.screenEdgePortrait),
        ) {
            Spacer(Modifier.height(KhelaSpace.s16))
            Text(text = "Library", style = KhelaType.title, color = KhelaColors.TextPrimary)
            Spacer(Modifier.height(KhelaSpace.s12))

            if (state.permissionLost) {
                PermissionLostBanner(
                    folderName = state.folderName,
                    onRegrantClick = onChooseFolder,
                    modifier = Modifier.padding(bottom = KhelaSpace.s12),
                )
            }

            // Search field 42 dp pill
            val searchShape = RoundedCornerShape(percent = 50)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(searchShape)
                    .background(KhelaColors.Surface1)
                    .border(1.dp, KhelaColors.LineSubtle, searchShape)
                    .padding(horizontal = KhelaSpace.s16),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
            ) {
                Icon(
                    imageVector = KhelaIcons.Search,
                    contentDescription = null,
                    tint = KhelaColors.TextTertiary,
                    modifier = Modifier.size(18.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = "Search ${state.totalCount} games",
                            style = KhelaType.body,
                            color = KhelaColors.TextTertiary,
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = KhelaType.body.copy(color = KhelaColors.TextPrimary),
                        cursorBrush = SolidColor(KhelaColors.Accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(KhelaSpace.s12))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8)) {
                item(key = "p_all", contentType = "filter_chip") {
                    KhelaChip(
                        label = "All  ${state.totalCount}",
                        selected = state.selectedSystem == null,
                        onClick = { onSelectSystem(null) },
                    )
                }
                items(
                    items = state.systemCounts.entries.toList(),
                    key = { it.key.name },
                    contentType = { "filter_chip" },
                ) { (sys, count) ->
                    KhelaChip(
                        label = "${sys.shortName}  $count",
                        selected = state.selectedSystem == sys,
                        onClick = { onSelectSystem(sys) },
                    )
                }
                if (state.unmatchedCount > 0) {
                    item(key = "p_unmatched", contentType = "filter_chip") {
                        KhelaChip(
                            label = "Unmatched  ${state.unmatchedCount}",
                            selected = false,
                            onClick = onOpenUnmatched,
                        )
                    }
                }
            }

            Spacer(Modifier.height(KhelaSpace.s16))

            if (state.games.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                    ) {
                        Text("No games yet", style = KhelaType.title, color = KhelaColors.TextPrimary)
                        KhelaButton("Choose folder", onClick = onChooseFolder, type = KhelaButtonType.Secondary)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    contentPadding = PaddingValues(bottom = KhelaSpace.s24),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(
                        items = state.games,
                        key = { _, g -> g.id.value },
                        contentType = { _, g -> if (g.coverUri != null) "game_card" else "game_card_no_art" },
                    ) { _, game ->
                        KhelaGameCard(
                            title = game.title,
                            systemShortName = game.system.shortName,
                            metaLine = formatRelativeTime(game.lastPlayedAt),
                            coverModel = game.coverUri,
                            isMissing = game.isMissing,
                            onClick = { onGameClick(game) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionLostBanner(
    folderName: String,
    onRegrantClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(KhelaRadius.r12)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(KhelaColors.Surface1)
            .border(1.dp, KhelaColors.Warn.copy(alpha = 0.4f), shape)
            .padding(horizontal = KhelaSpace.s16, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = KhelaSpace.s12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
        ) {
            KhelaStatusDot(StatusDotTone.Warn)
            Text(
                text = "khela lost access to $folderName.",
                style = KhelaType.bodySmall,
                color = KhelaColors.TextPrimary,
            )
        }
        KhelaButton(
            text = "Pick it again",
            onClick = onRegrantClick,
            type = KhelaButtonType.Primary,
        )
    }
}

private fun sampleLibraryState() = LibraryUiState(
    games = PreviewFakeData.games,
    totalCount = 214,
    systemCounts = PreviewFakeData.systemCounts,
    selectedSystem = null,
    sort = LibrarySort.RECENT,
    padConnected = true,
)

@Preview(widthDp = 960, heightDp = 540, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun S03LibraryLandscapePreview() {
    KhelaTheme {
        LibraryLandscapeScreen(
            state = sampleLibraryState(),
            onSelectTab = {},
            onSelectSystem = {},
            onCycleSort = {},
            onGameClick = {},
            onSearchClick = {},
            onControllersClick = {},
            onChooseFolder = {},
            clockOverride = "18:24",
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun S11LibraryPortraitPreview() {
    KhelaTheme {
        LibraryPortraitScreen(
            state = sampleLibraryState(),
            onSelectTab = {},
            onSelectSystem = {},
            onSearchQueryChange = {},
            onGameClick = {},
            onChooseFolder = {},
        )
    }
}
