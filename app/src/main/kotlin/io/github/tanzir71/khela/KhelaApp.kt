// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela

import android.content.res.Configuration
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaToast
import io.github.tanzir71.khela.designsystem.ShellModeResolver
import io.github.tanzir71.khela.designsystem.ShellTabId
import io.github.tanzir71.khela.feature.game.GameRoute
import io.github.tanzir71.khela.feature.input.controllers.ControllersRoute
import io.github.tanzir71.khela.feature.input.touch.TouchEditorRoute
import io.github.tanzir71.khela.feature.input.touch.TouchOverlay
import io.github.tanzir71.khela.feature.library.ui.GameDetailLandscapeScreen
import io.github.tanzir71.khela.feature.library.ui.GameDetailPortraitScreen
import io.github.tanzir71.khela.feature.library.ui.HomeLandscapeScreen
import io.github.tanzir71.khela.feature.library.ui.HomePortraitScreen
import io.github.tanzir71.khela.feature.library.ui.LibraryLandscapeScreen
import io.github.tanzir71.khela.feature.library.ui.LibraryPortraitScreen
import io.github.tanzir71.khela.feature.library.ui.SetupScreen
import io.github.tanzir71.khela.feature.library.ui.UnmatchedFilesOverlay
import io.github.tanzir71.khela.feature.settings.ui.SettingsScreen
import io.github.tanzir71.khela.feature.settings.ui.SettingsSection
import io.github.tanzir71.khela.feature.systems.ui.SystemsScreen
import kotlinx.coroutines.delay

@Composable
fun KhelaApp(
    hostSurfaceView: View? = null,
    viewModel: MainViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTv = remember(context) { ShellModeResolver.isTvDevice(context) }
    val isHandheld = remember { ShellModeResolver.isHandheldDevice() }
    val activeGlyphs by viewModel.activeGlyphs.collectAsStateWithLifecycle()
    val externalPadConnected by viewModel.externalPadConnected.collectAsStateWithLifecycle()
    val isConsoleShell = ShellModeResolver.isConsoleShell(
        isLandscape = isLandscape,
        externalPadConnected = externalPadConnected,
        isTv = isTv,
        isHandheld = isHandheld,
    )

    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val setupState by viewModel.setupState.collectAsStateWithLifecycle()
    val systemsState by viewModel.systemsState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val unmatchedFiles by viewModel.unmatchedFiles.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    var pendingCoverGameId by remember { mutableStateOf<GameId?>(null) }
    var showUnmatchedOverlay by remember { mutableStateOf(false) }

    val gamesFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) viewModel.onGamesFolderPicked(uri)
    }

    val saveFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) viewModel.onSaveFolderPicked(uri)
    }

    val biosPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importBios(uri)
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val gameId = pendingCoverGameId
        pendingCoverGameId = null
        if (uri != null && gameId != null) {
            viewModel.applyCoverOverride(gameId, uri)
        }
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) viewModel.exportSaves(uri)
    }

    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importSaves(uri)
    }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(2200L)
            viewModel.clearBanner()
        }
    }

    fun navigateToTab(tab: ShellTabId) {
        val route = when (tab) {
            ShellTabId.HOME -> Routes.HOME
            ShellTabId.LIBRARY -> Routes.LIBRARY
            ShellTabId.SYSTEMS -> Routes.SYSTEMS
            ShellTabId.SETTINGS -> Routes.SETTINGS
        }
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openGame(gameId: GameId, resume: Boolean, slot: Int? = null, isMissing: Boolean = false) {
        if (isMissing) {
            viewModel.showMissingGameNotice()
            return
        }
        val slotParam = slot ?: -1
        navController.navigate("game/${gameId.value}?resume=$resume&slot=$slotParam")
    }

    val startDestination = if (appSettings.setupComplete || appSettings.gamesFolderUri != null) {
        Routes.HOME
    } else {
        Routes.SETUP
    }

    KhelaTheme(activeGlyphs = activeGlyphs) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(Routes.SETUP) {
                    SetupScreen(
                        state = setupState,
                        onChooseFolder = { gamesFolderLauncher.launch(null) },
                        onContinue = {
                            viewModel.advanceSetupStep {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.SETUP) { inclusive = true }
                                }
                            }
                        },
                        onAddBios = { biosPickerLauncher.launch(arrayOf("*/*")) },
                        onSkipBios = {
                            viewModel.completeSetup {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.SETUP) { inclusive = true }
                                }
                            }
                        },
                        onUnmatchedClick = { showUnmatchedOverlay = true },
                    )
                }

                composable(Routes.HOME) {
                    if (isConsoleShell) {
                        HomeLandscapeScreen(
                            state = homeState,
                            onSelectTab = ::navigateToTab,
                            onResumeGame = { game -> openGame(game.id, resume = true, isMissing = game.isMissing) },
                            onOpenSaveStates = { game -> navController.navigate("detail/${game.id.value}") },
                            onOpenDetails = { game -> navController.navigate("detail/${game.id.value}") },
                            onOpenAllGames = { navigateToTab(ShellTabId.LIBRARY) },
                            onSearchClick = { navigateToTab(ShellTabId.LIBRARY) },
                            onControllersClick = {
                                viewModel.selectSettingsSection(SettingsSection.CONTROLS)
                                navigateToTab(ShellTabId.SETTINGS)
                            },
                            onChooseFolder = { gamesFolderLauncher.launch(null) },
                        )
                    } else {
                        HomePortraitScreen(
                            state = homeState,
                            onSelectTab = ::navigateToTab,
                            onResumeGame = { game -> openGame(game.id, resume = true, isMissing = game.isMissing) },
                            onOpenDetails = { game -> navController.navigate("detail/${game.id.value}") },
                            onOpenAllGames = { navigateToTab(ShellTabId.LIBRARY) },
                            onOpenSystem = { sys ->
                                viewModel.selectLibrarySystem(sys)
                                navigateToTab(ShellTabId.LIBRARY)
                            },
                            onSearchClick = { navigateToTab(ShellTabId.LIBRARY) },
                            onChooseFolder = { gamesFolderLauncher.launch(null) },
                        )
                    }
                }

                composable(Routes.LIBRARY) {
                    if (isConsoleShell) {
                        LibraryLandscapeScreen(
                            state = libraryState,
                            onSelectTab = ::navigateToTab,
                            onSelectSystem = viewModel::selectLibrarySystem,
                            onCycleSort = viewModel::cycleLibrarySort,
                            onGameClick = { game -> navController.navigate("detail/${game.id.value}") },
                            onSearchClick = {},
                            onControllersClick = {
                                viewModel.selectSettingsSection(SettingsSection.CONTROLS)
                                navigateToTab(ShellTabId.SETTINGS)
                            },
                            onChooseFolder = { gamesFolderLauncher.launch(null) },
                            onOpenUnmatched = { showUnmatchedOverlay = true },
                        )
                    } else {
                        LibraryPortraitScreen(
                            state = libraryState,
                            onSelectTab = ::navigateToTab,
                            onSelectSystem = viewModel::selectLibrarySystem,
                            onSearchQueryChange = viewModel::setLibrarySearch,
                            onGameClick = { game -> navController.navigate("detail/${game.id.value}") },
                            onChooseFolder = { gamesFolderLauncher.launch(null) },
                            onOpenUnmatched = { showUnmatchedOverlay = true },
                        )
                    }
                }

                composable(
                    route = "detail/{gameId}",
                    arguments = listOf(navArgument("gameId") { type = NavType.LongType }),
                ) { backStackEntry ->
                    val rawId = backStackEntry.arguments?.getLong("gameId") ?: return@composable
                    val gameId = GameId(rawId)
                    val detailFlow = remember(gameId) { viewModel.gameDetailFlow(gameId) }
                    val detailState by detailFlow.collectAsStateWithLifecycle(initialValue = null)
                    val state = detailState ?: return@composable

                    val onChangeCover = {
                        pendingCoverGameId = gameId
                        coverPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    }
                    val onOpenSystems = {
                        viewModel.selectSystemForDetail(state.game.system)
                        navigateToTab(ShellTabId.SYSTEMS)
                    }
                    val onOpenControls = {
                        viewModel.selectSettingsSection(SettingsSection.CONTROLS)
                        navigateToTab(ShellTabId.SETTINGS)
                    }

                    if (isConsoleShell) {
                        GameDetailLandscapeScreen(
                            state = state,
                            onSelectTab = ::navigateToTab,
                            onResume = { openGame(gameId, resume = true, isMissing = state.game.isMissing) },
                            onStartFresh = { openGame(gameId, resume = false, isMissing = state.game.isMissing) },
                            onChangeCover = onChangeCover,
                            onOpenCoreSettings = onOpenSystems,
                            onOpenBiosSettings = onOpenSystems,
                            onOpenControlsSettings = onOpenControls,
                            onSlotClick = { slot -> openGame(gameId, resume = false, slot = slot.slot, isMissing = state.game.isMissing) },
                            onSearchClick = { navigateToTab(ShellTabId.LIBRARY) },
                            onControllersClick = onOpenControls,
                        )
                    } else {
                        GameDetailPortraitScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onResume = { openGame(gameId, resume = true, isMissing = state.game.isMissing) },
                            onStartFresh = { openGame(gameId, resume = false, isMissing = state.game.isMissing) },
                            onChangeCover = onChangeCover,
                            onOpenCoreSettings = onOpenSystems,
                            onOpenBiosSettings = onOpenSystems,
                            onOpenControlsSettings = onOpenControls,
                            onSlotClick = { slot -> openGame(gameId, resume = false, slot = slot.slot, isMissing = state.game.isMissing) },
                        )
                    }
                }

                composable(Routes.SYSTEMS) {
                    SystemsScreen(
                        state = systemsState,
                        isConsoleShell = isConsoleShell,
                        onSelectTab = ::navigateToTab,
                        onSelectSystem = viewModel::selectSystemForDetail,
                        onSelectCore = viewModel::selectCore,
                        onSelectPreset = viewModel::selectPreset,
                        onAddBios = { biosPickerLauncher.launch(arrayOf("*/*")) },
                        onSearchClick = { navigateToTab(ShellTabId.LIBRARY) },
                        onControllersClick = {
                            viewModel.selectSettingsSection(SettingsSection.CONTROLS)
                            navigateToTab(ShellTabId.SETTINGS)
                        },
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        state = settingsState,
                        isConsoleShell = isConsoleShell,
                        onSelectTab = ::navigateToTab,
                        onSelectSection = viewModel::selectSettingsSection,
                        onChooseGamesFolder = { gamesFolderLauncher.launch(null) },
                        onChooseSaveFolder = { saveFolderLauncher.launch(null) },
                        onToggleFetchArt = viewModel::setFetchCoverArt,
                        onToggleAutoSave = viewModel::setAutoSaveOnLeave,
                        onCycleShader = viewModel::cycleShader,
                        onCycleAspect = viewModel::cycleAspect,
                        onToggleIntegerScale = viewModel::setIntegerScale,
                        onToggleLowLatencyAudio = viewModel::setLowLatencyAudio,
                        onToggleHideTouchWithPad = viewModel::setHideTouchWithPad,
                        onExportSaves = { exportZipLauncher.launch("khela-saves.zip") },
                        onImportSaves = { importZipLauncher.launch(arrayOf("application/zip", "*/*")) },
                        onOpenControllers = { viewModel.selectSettingsSection(SettingsSection.CONTROLS) },
                        onRescanLibrary = viewModel::rescanLibrary,
                        onSearchClick = { navigateToTab(ShellTabId.LIBRARY) },
                        controllersContent = {
                            ControllersRoute(
                                onOpenTouchEditor = { sys ->
                                    navController.navigate("touch-editor/${sys.name}")
                                },
                            )
                        },
                    )
                }

                composable(
                    route = "touch-editor/{system}",
                    arguments = listOf(navArgument("system") { type = NavType.StringType }),
                ) { backStackEntry ->
                    val rawSys = backStackEntry.arguments?.getString("system")
                    val system = rawSys?.let { runCatching { SystemId.valueOf(it) }.getOrNull() } ?: SystemId.SNES
                    TouchEditorRoute(
                        system = system,
                        onDone = { navController.popBackStack() },
                    )
                }

                composable(
                    route = "game/{gameId}?resume={resume}&slot={slot}",
                    arguments = listOf(
                        navArgument("gameId") { type = NavType.LongType },
                        navArgument("resume") {
                            type = NavType.BoolType
                            defaultValue = true
                        },
                        navArgument("slot") {
                            type = NavType.IntType
                            defaultValue = -1
                        },
                    ),
                ) { backStackEntry ->
                    val rawId = backStackEntry.arguments?.getLong("gameId") ?: return@composable
                    val resume = backStackEntry.arguments?.getBoolean("resume") ?: true
                    val rawSlot = backStackEntry.arguments?.getInt("slot") ?: -1
                    GameRoute(
                        gameId = GameId(rawId),
                        resume = resume,
                        initialSlot = rawSlot.takeIf { it >= 0 },
                        onExit = { navController.popBackStack() },
                        onOpenTouchEditor = { sys ->
                            navController.navigate("touch-editor/${sys.name}")
                        },
                        onOpenControllers = {
                            viewModel.selectSettingsSection(SettingsSection.CONTROLS)
                            navController.popBackStack()
                            navigateToTab(ShellTabId.SETTINGS)
                        },
                        hostSurfaceView = hostSurfaceView,
                        touchOverlay = { layout, padConnected, ffActive, onKey, onAxis, onOpenMenu, onToggleFf ->
                            TouchOverlay(
                                layout = layout,
                                externalPadConnected = padConnected,
                                fastForwardActive = ffActive,
                                onKey = onKey,
                                onAxis = onAxis,
                                onOpenMenu = onOpenMenu,
                                onToggleFastForward = onToggleFf,
                            )
                        },
                    )
                }
            }

            if (showUnmatchedOverlay) {
                UnmatchedFilesOverlay(
                    files = unmatchedFiles,
                    onAssignSystem = viewModel::assignUnmatchedSystem,
                    onDismiss = { showUnmatchedOverlay = false },
                )
            }

            AnimatedVisibility(
                visible = bannerMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp),
            ) {
                bannerMessage?.let { msg ->
                    KhelaToast(text = msg)
                }
            }
        }
    }
}

object Routes {
    const val SETUP = "setup"
    const val HOME = "home"
    const val LIBRARY = "library"
    const val SYSTEMS = "systems"
    const val SETTINGS = "settings"
}
