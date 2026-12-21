// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.designsystem.ConsoleShellScaffold
import io.github.tanzir71.khela.designsystem.KhelaButton
import io.github.tanzir71.khela.designsystem.KhelaButtonType
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaGameCard
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaMark
import io.github.tanzir71.khela.designsystem.KhelaRadius
import io.github.tanzir71.khela.designsystem.KhelaSize
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaType
import io.github.tanzir71.khela.designsystem.LegendButton
import io.github.tanzir71.khela.designsystem.LegendItem
import io.github.tanzir71.khela.designsystem.PortraitShellScaffold
import io.github.tanzir71.khela.designsystem.PreviewFakeData
import io.github.tanzir71.khela.designsystem.ShellTabId

data class HomeUiState(
    val heroGame: Game? = null,
    val heroAutoSaveThumb: String? = null,
    val heroAutoSaveStamp: String? = null,
    val heroSubline: String = "",
    val hasPlayHistory: Boolean = false,
    val recentGames: List<Game> = emptyList(),
    val totalGameCount: Int = 0,
    val systemCounts: Map<SystemId, Int> = emptyMap(),
    val systemsMissingBios: Set<SystemId> = emptySet(),
    val padConnected: Boolean = false,
    val permissionLost: Boolean = false,
    val folderName: String = "Internal storage / Games",
)

@Composable
fun HomeLandscapeScreen(
    state: HomeUiState,
    onSelectTab: (ShellTabId) -> Unit,
    onResumeGame: (Game) -> Unit,
    onOpenSaveStates: (Game) -> Unit,
    onOpenDetails: (Game) -> Unit,
    onOpenAllGames: () -> Unit,
    onSearchClick: () -> Unit,
    onControllersClick: () -> Unit,
    onChooseFolder: () -> Unit,
    modifier: Modifier = Modifier,
    clockOverride: String? = null,
) {
    val primaryFocusRequester = remember { FocusRequester() }
    LaunchedEffect(state.heroGame?.id) {
        runCatching { primaryFocusRequester.requestFocus() }
    }

    val legends = remember {
        listOf(
            LegendItem(LegendButton.CONFIRM, "Open"),
            LegendItem(LegendButton.SECONDARY, "Favourite"),
            LegendItem(LegendButton.SEARCH, "Search"),
            LegendItem(LegendButton.MENU, "Menu"),
        )
    }

    ConsoleShellScaffold(
        activeTab = ShellTabId.HOME,
        onSelectTab = onSelectTab,
        onSearchClick = onSearchClick,
        onControllersClick = onControllersClick,
        padConnected = state.padConnected,
        legends = legends,
        ambientCoverModel = state.heroAutoSaveThumb ?: state.heroGame?.coverUri,
        ambientAlpha = 0.4f,
        clockOverride = clockOverride,
        modifier = modifier,
    ) {
        if (state.heroGame == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                ) {
                    Text("No games yet", style = KhelaType.title, color = KhelaColors.TextPrimary)
                    Text(
                        "Pick a folder with your game files to build your library.",
                        style = KhelaType.bodySmall,
                        color = KhelaColors.TextSecondary,
                    )
                    KhelaButton(
                        text = "Choose folder",
                        onClick = onChooseFolder,
                        type = KhelaButtonType.Primary,
                        icon = KhelaIcons.Folder,
                        modifier = Modifier.focusRequester(primaryFocusRequester),
                    )
                }
            }
            return@ConsoleShellScaffold
        }

        val hero = state.heroGame
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = KhelaSpace.screenEdgeLandscape),
        ) {
            Spacer(Modifier.height(KhelaSpace.s24))

            // Hero row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = KhelaSpace.s12, end = KhelaSpace.s24),
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
                ) {
                    val eyebrow = if (state.hasPlayHistory) {
                        "Continue playing · ${hero.system.displayName}"
                    } else {
                        "Pick up something new · ${hero.system.displayName}"
                    }
                    Text(
                        text = eyebrow.uppercase(),
                        style = KhelaType.meta,
                        color = KhelaColors.TextSecondary,
                    )
                    Text(
                        text = hero.title,
                        style = KhelaType.display,
                        color = KhelaColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.heroSubline.isNotBlank()) {
                        Text(
                            text = state.heroSubline,
                            style = KhelaType.bodySmall,
                            color = KhelaColors.TextSecondary,
                        )
                    }
                    Spacer(Modifier.height(KhelaSpace.s8))
                    Row(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8)) {
                        KhelaButton(
                            text = if (state.hasPlayHistory) "Resume" else "Play",
                            onClick = { onResumeGame(hero) },
                            type = KhelaButtonType.Primary,
                            icon = KhelaIcons.Play,
                            modifier = Modifier
                                .focusRequester(primaryFocusRequester)
                                .semantics { testTag = "home_resume_btn" },
                        )
                        if (state.hasPlayHistory) {
                            KhelaButton(
                                text = "Save states",
                                onClick = { onOpenSaveStates(hero) },
                                type = KhelaButtonType.Secondary,
                                icon = KhelaIcons.Save,
                                modifier = Modifier.semantics { testTag = "home_states_btn" },
                            )
                        }
                        KhelaButton(
                            text = "Details",
                            onClick = { onOpenDetails(hero) },
                            type = KhelaButtonType.Ghost,
                            modifier = Modifier.semantics { testTag = "home_details_btn" },
                        )
                    }
                }

                // Last frame card 336 x 189
                val frameShape = RoundedCornerShape(KhelaRadius.r16)
                Box(
                    modifier = Modifier
                        .size(width = 336.dp, height = 189.dp)
                        .clip(frameShape)
                        .background(KhelaColors.Surface2)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), frameShape)
                        .clickable(role = Role.Button, onClick = { onResumeGame(hero) }),
                ) {
                    val thumb = state.heroAutoSaveThumb ?: hero.coverUri
                    if (thumb != null) {
                        SubcomposeAsyncImage(
                            model = thumb,
                            contentDescription = hero.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (!state.heroAutoSaveStamp.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(Color.Black.copy(alpha = 0.60f))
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
                                text = state.heroAutoSaveStamp.uppercase(),
                                style = KhelaType.meta,
                                color = KhelaColors.TextPrimary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(KhelaSpace.s24))

            // Recently played row header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recently played",
                    style = KhelaType.heading,
                    color = KhelaColors.TextPrimary,
                )
                Text(
                    text = "See all ${state.totalGameCount}",
                    style = KhelaType.label,
                    color = KhelaColors.TextTertiary,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onOpenAllGames),
                )
            }

            Spacer(Modifier.height(KhelaSpace.s12))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s16),
            ) {
                items(
                    items = state.recentGames.take(5),
                    key = { it.id.value },
                    contentType = { if (it.coverUri != null) "game_card" else "game_card_no_art" },
                ) { game ->
                    KhelaGameCard(
                        title = game.title,
                        systemShortName = game.system.shortName,
                        metaLine = formatRelativeTime(game.lastPlayedAt),
                        coverModel = game.coverUri,
                        isMissing = game.isMissing,
                        onClick = { onOpenDetails(game) },
                    )
                }
                item(key = "all_games_tile") {
                    AllGamesDashedTile(onClick = onOpenAllGames)
                }
            }
        }
    }
}

@Composable
private fun AllGamesDashedTile(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val strokeColor = if (focused) KhelaColors.Accent else Color.White.copy(alpha = 0.16f)

    Box(
        modifier = Modifier
            .size(KhelaSize.cardCoverWidth, KhelaSize.cardCoverHeight)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = strokeColor,
                cornerRadius = CornerRadius(KhelaRadius.r12.toPx(), KhelaRadius.r12.toPx()),
                style = Stroke(
                    width = (if (focused) 2.dp else 1.dp).toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                ),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8),
        ) {
            Icon(
                imageVector = KhelaIcons.LayoutGrid,
                contentDescription = null,
                tint = KhelaColors.TextSecondary,
                modifier = Modifier.size(KhelaSize.icon),
            )
            Text(
                text = "All games",
                style = KhelaType.label,
                color = KhelaColors.TextSecondary,
            )
        }
    }
}

@Composable
fun HomePortraitScreen(
    state: HomeUiState,
    onSelectTab: (ShellTabId) -> Unit,
    onResumeGame: (Game) -> Unit,
    onOpenDetails: (Game) -> Unit,
    onOpenAllGames: () -> Unit,
    onOpenSystem: (SystemId) -> Unit,
    onSearchClick: () -> Unit,
    onChooseFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PortraitShellScaffold(
        activeTab = ShellTabId.HOME,
        onSelectTab = onSelectTab,
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = KhelaSpace.screenEdgePortrait,
                end = KhelaSpace.screenEdgePortrait,
                top = KhelaSpace.s16,
                bottom = KhelaSpace.s24,
            ),
            verticalArrangement = Arrangement.spacedBy(KhelaSpace.s24),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KhelaMark()
                    Icon(
                        imageVector = KhelaIcons.Search,
                        contentDescription = "Search",
                        tint = KhelaColors.TextSecondary,
                        modifier = Modifier
                            .size(KhelaSize.icon)
                            .clickable(role = Role.Button, onClick = onSearchClick),
                    )
                }
            }

            item(key = "continue_card") {
                val hero = state.heroGame
                if (hero == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(KhelaRadius.r16))
                            .background(KhelaColors.Surface1)
                            .border(1.dp, KhelaColors.LineSubtle, RoundedCornerShape(KhelaRadius.r16))
                            .padding(KhelaSpace.s24),
                        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                    ) {
                        Text("No games yet", style = KhelaType.title, color = KhelaColors.TextPrimary)
                        Text(
                            "Pick a folder with your game files to start playing.",
                            style = KhelaType.bodySmall,
                            color = KhelaColors.TextSecondary,
                        )
                        KhelaButton("Choose folder", onClick = onChooseFolder, icon = KhelaIcons.Folder)
                    }
                } else {
                    val cardShape = RoundedCornerShape(KhelaRadius.r16)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(cardShape)
                            .background(KhelaColors.Surface2)
                            .border(1.dp, KhelaColors.LineSubtle, cardShape)
                            .clickable(role = Role.Button, onClick = { onOpenDetails(hero) }),
                    ) {
                        val thumb = state.heroAutoSaveThumb ?: hero.coverUri
                        if (thumb != null) {
                            SubcomposeAsyncImage(
                                model = thumb,
                                contentDescription = hero.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.2f to Color.Transparent,
                                        1.0f to KhelaColors.BgBase.copy(alpha = 0.95f),
                                    ),
                                ),
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(KhelaSpace.s16),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = KhelaSpace.s12),
                                verticalArrangement = Arrangement.spacedBy(KhelaSpace.s4),
                            ) {
                                Text(
                                    text = "CONTINUE · ${hero.system.displayName}".uppercase(),
                                    style = KhelaType.meta,
                                    color = KhelaColors.TextSecondary,
                                )
                                Text(
                                    text = hero.title,
                                    style = KhelaType.title,
                                    color = KhelaColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (state.heroSubline.isNotBlank()) {
                                    Text(
                                        text = state.heroSubline.substringBefore(" · "),
                                        style = KhelaType.bodySmall,
                                        color = KhelaColors.TextSecondary,
                                    )
                                }
                            }
                            KhelaButton(
                                text = if (state.hasPlayHistory) "Resume" else "Play",
                                onClick = { onResumeGame(hero) },
                                type = KhelaButtonType.Primary,
                                icon = KhelaIcons.Play,
                            )
                        }
                    }
                }
            }

            if (state.recentGames.isNotEmpty()) {
                item(key = "recent_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Recently played", style = KhelaType.heading, color = KhelaColors.TextPrimary)
                            Text(
                                text = "See all",
                                style = KhelaType.label,
                                color = KhelaColors.TextTertiary,
                                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenAllGames),
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12)) {
                            items(
                                items = state.recentGames,
                                key = { it.id.value },
                                contentType = { if (it.coverUri != null) "game_card" else "game_card_no_art" },
                            ) { game ->
                                KhelaGameCard(
                                    title = game.title,
                                    systemShortName = game.system.shortName,
                                    metaLine = formatRelativeTime(game.lastPlayedAt),
                                    coverModel = game.coverUri,
                                    isMissing = game.isMissing,
                                    onClick = { onOpenDetails(game) },
                                )
                            }
                        }
                    }
                }
            }

            if (state.systemCounts.isNotEmpty()) {
                item(key = "systems_section") {
                    val entries = state.systemCounts.entries.toList()
                    Column(verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Systems", style = KhelaType.heading, color = KhelaColors.TextPrimary)
                            Text(
                                "${entries.size} with games",
                                style = KhelaType.label,
                                color = KhelaColors.TextTertiary,
                            )
                        }
                        val rows = entries.chunked(2)
                        for (pair in rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                            ) {
                                for ((sys, count) in pair) {
                                    val biosWarn = sys in state.systemsMissingBios
                                    PortraitSystemTile(
                                        system = sys,
                                        count = count,
                                        biosWarn = biosWarn,
                                        onClick = { onOpenSystem(sys) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortraitSystemTile(
    system: SystemId,
    count: Int,
    biosWarn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(KhelaRadius.r12)
    Row(
        modifier = modifier
            .height(60.dp)
            .clip(shape)
            .background(KhelaColors.Surface1)
            .border(1.dp, KhelaColors.LineSubtle, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = KhelaSpace.s12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(KhelaRadius.r8))
                .background(KhelaColors.Surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = KhelaIcons.Cpu,
                contentDescription = null,
                tint = KhelaColors.TextSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = system.displayName,
                style = KhelaType.label,
                color = KhelaColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (biosWarn) "$count · BIOS" else "$count GAMES",
                style = KhelaType.meta,
                color = if (biosWarn) KhelaColors.Warn else KhelaColors.TextTertiary,
            )
        }
    }
}

internal fun formatRelativeTime(epochMillis: Long?): String {
    if (epochMillis == null) return "Not played"
    val diffHours = ((System.currentTimeMillis() - epochMillis) / 3_600_000L).coerceAtLeast(0L)
    return when {
        diffHours < 1L -> "Just now"
        diffHours < 24L -> "Today"
        diffHours < 48L -> "Yesterday"
        diffHours < 168L -> "${diffHours / 24} days ago"
        else -> "Last week"
    }
}

internal fun formatPlayTime(seconds: Long): String {
    if (seconds < 60L) return "Under 1m"
    val mins = seconds / 60L
    val hours = mins / 60L
    val remMins = mins % 60L
    return if (hours > 0L) "${hours}h ${remMins}m" else "${remMins}m"
}

private fun sampleHomeState() = HomeUiState(
    heroGame = PreviewFakeData.rustmoss,
    heroAutoSaveThumb = PreviewFakeData.gameplayRustmossUri,
    heroAutoSaveStamp = "Auto-save  18:12",
    heroSubline = "Auto-saved 12 min ago · 6h 40m played",
    hasPlayHistory = true,
    recentGames = PreviewFakeData.recentGames,
    totalGameCount = 214,
    systemCounts = PreviewFakeData.systemCounts,
    systemsMissingBios = setOf(SystemId.PSX),
    padConnected = true,
)

@Preview(widthDp = 960, heightDp = 540, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun S02HomeLandscapePreview() {
    KhelaTheme {
        HomeLandscapeScreen(
            state = sampleHomeState(),
            onSelectTab = {},
            onResumeGame = {},
            onOpenSaveStates = {},
            onOpenDetails = {},
            onOpenAllGames = {},
            onSearchClick = {},
            onControllersClick = {},
            onChooseFolder = {},
            clockOverride = "18:24",
        )
    }
}

@Preview(widthDp = 412, heightDp = 915, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun S10HomePortraitPreview() {
    KhelaTheme {
        HomePortraitScreen(
            state = sampleHomeState(),
            onSelectTab = {},
            onResumeGame = {},
            onOpenDetails = {},
            onOpenAllGames = {},
            onOpenSystem = {},
            onSearchClick = {},
            onChooseFolder = {},
        )
    }
}
