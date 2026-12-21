// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.game

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tanzir71.khela.contracts.EngineSurface
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.SessionState
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.prefs.AspectMode
import io.github.tanzir71.khela.designsystem.KhelaButton
import io.github.tanzir71.khela.designsystem.KhelaButtonType
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaIcons
import io.github.tanzir71.khela.designsystem.KhelaPanel
import io.github.tanzir71.khela.designsystem.KhelaSpace
import io.github.tanzir71.khela.designsystem.KhelaToast
import io.github.tanzir71.khela.designsystem.KhelaType

@Composable
fun GameRoute(
    gameId: GameId,
    resume: Boolean,
    initialSlot: Int?,
    onExit: () -> Unit,
    onOpenTouchEditor: (SystemId) -> Unit,
    onOpenControllers: () -> Unit,
    viewModel: GameViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var surfaceRef by remember { mutableStateOf<EngineSurface?>(null) }

    // Force landscape and immersive sticky bars while playing (SPEC §2)
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        insetsController?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = prevOrientation
        }
    }

    // Lifecycle auto-pause & SRAM flush on stop (SPEC §10)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onHostStop()
                Lifecycle.Event.ON_START -> viewModel.onHostStart()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(surfaceRef, gameId) {
        val surf = surfaceRef ?: return@LaunchedEffect
        viewModel.startSession(
            gameId = gameId,
            resume = resume,
            initialSlot = initialSlot,
            surface = surf,
        )
    }

    BackHandler(enabled = !state.isExiting) {
        viewModel.onBackPressed(onExitOnError = onExit)
    }

    GameScreenContent(
        state = state,
        createSurfaceView = { ctx ->
            val created = viewModel.surfaceFactory.create(ctx)
            surfaceRef = created as? EngineSurface
            created
        },
        onResume = viewModel::resumeGame,
        onSaveAndExit = { viewModel.saveAndExit(onExit) },
        onBackToLibrary = { viewModel.exitWithoutSaving(onExit) },
        onOpenTouchEditor = {
            state.game?.system?.let(onOpenTouchEditor)
        },
        onOpenControllers = onOpenControllers,
        sidebarContent = {
            InGameSidebarOverlay(
                state = state,
                onSaveActiveSlot = viewModel::saveToActiveSlot,
                onLoadActiveSlot = viewModel::loadFromActiveSlot,
                onSelectSlot = viewModel::selectSlot,
                onSaveSlot = viewModel::saveToSlot,
                onLoadSlot = viewModel::loadFromSlot,
                onToggleFastForward = viewModel::toggleFastForward,
                onCycleSpeed = {
                    val next = if (state.speed >= 4) 1 else state.speed + 1
                    viewModel.setSpeed(next)
                },
                onScreenshot = viewModel::takeScreenshot,
                onSetAspectMode = viewModel::setAspectMode,
                onToggleIntegerScale = viewModel::setIntegerScale,
                onSetShader = viewModel::setShader,
                onSetPreset = viewModel::setPreset,
                onRestartGame = viewModel::restartGame,
                onChangeDisk = viewModel::changeDisk,
                onOpenTouchEditor = { state.game?.system?.let(onOpenTouchEditor) },
                onOpenControllers = onOpenControllers,
                onSaveAndExit = { viewModel.saveAndExit(onExit) },
                onResume = viewModel::resumeGame,
            )
        },
    )
}

@Composable
fun GameScreenContent(
    state: GameUiState,
    createSurfaceView: (Context) -> android.view.View,
    onResume: () -> Unit,
    onSaveAndExit: () -> Unit,
    onBackToLibrary: () -> Unit,
    onOpenTouchEditor: () -> Unit,
    onOpenControllers: () -> Unit,
    modifier: Modifier = Modifier,
    sidebarContent: (@Composable () -> Unit)? = null,
    overlayContent: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KhelaColors.BgSunken),
    ) {
        // Centred game viewport according to aspect & integer scale settings
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            val frameModifier = when (state.aspectMode) {
                AspectMode.STRETCH -> Modifier.fillMaxSize()
                AspectMode.FOUR_THREE -> Modifier
                    .fillMaxHeight()
                    .aspectRatio(4f / 3f, matchHeightConstraintsFirst = true)
                AspectMode.CORE -> {
                    val ratio = defaultAspectFor(state.game?.system)
                    Modifier
                        .fillMaxHeight()
                        .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                }
            }

            AndroidView(
                factory = createSurfaceView,
                modifier = frameModifier,
            )
        }

        // Touch overlay slot (populated in M5.4)
        overlayContent?.invoke()

        // Loading indicator while core initializes
        if (state.sessionState is SessionState.Loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KhelaColors.BgSunken.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                ) {
                    CircularProgressIndicator(
                        color = KhelaColors.Accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = state.game?.title ?: "Starting game",
                        style = KhelaType.label,
                        color = KhelaColors.TextSecondary,
                    )
                }
            }
        }

        // Error state
        if (state.sessionState is SessionState.Error) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(KhelaColors.BgBase.copy(alpha = 0.94f)),
                contentAlignment = Alignment.Center,
            ) {
                KhelaPanel(
                    modifier = Modifier.widthIn(max = 420.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12),
                    ) {
                        Text(
                            text = "Could not start game",
                            style = KhelaType.title,
                            color = KhelaColors.TextPrimary,
                        )
                        Text(
                            text = state.errorDetail ?: "Check that the core and BIOS files are ready.",
                            style = KhelaType.body,
                            color = KhelaColors.TextSecondary,
                        )
                        KhelaButton(
                            text = "Back to library",
                            onClick = onBackToLibrary,
                            type = KhelaButtonType.Primary,
                            icon = KhelaIcons.ChevronLeft,
                        )
                    }
                }
            }
        }

        // In-game sidebar (full S06 wired in M4.2; clean fallback for M4.1)
        if (state.sidebarOpen) {
            if (sidebarContent != null) {
                sidebarContent()
            } else {
                MinimalPauseOverlay(
                    title = state.game?.title ?: "Paused",
                    onResume = onResume,
                    onSaveAndExit = onSaveAndExit,
                )
            }
        }

        // Top-centre toast (SPEC §10)
        AnimatedVisibility(
            visible = state.toast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp),
        ) {
            state.toast?.let { toast ->
                KhelaToast(
                    text = toast.title,
                    subtitle = toast.subtitle,
                )
            }
        }
    }
}

@Composable
private fun MinimalPauseOverlay(
    title: String,
    onResume: () -> Unit,
    onSaveAndExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center,
    ) {
        KhelaPanel(modifier = Modifier.widthIn(max = 360.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(KhelaSpace.s12)) {
                Text(text = "PAUSED", style = KhelaType.meta, color = KhelaColors.TextTertiary)
                Text(text = title, style = KhelaType.title, color = KhelaColors.TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s8)) {
                    KhelaButton(
                        text = "Resume",
                        onClick = onResume,
                        type = KhelaButtonType.Primary,
                        icon = KhelaIcons.Play,
                    )
                    KhelaButton(
                        text = "Save and exit",
                        onClick = onSaveAndExit,
                        type = KhelaButtonType.Secondary,
                        icon = KhelaIcons.LogOut,
                    )
                }
            }
        }
    }
}

private fun defaultAspectFor(system: SystemId?): Float = when (system) {
    SystemId.PSP -> 16f / 9f
    SystemId.GBA -> 3f / 2f
    SystemId.GB, SystemId.GBC -> 10f / 9f
    SystemId.WONDERSWAN -> 14f / 9f
    SystemId.LYNX -> 160f / 102f
    SystemId.NGP -> 160f / 152f
    else -> 4f / 3f
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
