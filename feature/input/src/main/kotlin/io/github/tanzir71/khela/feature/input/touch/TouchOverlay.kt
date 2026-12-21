// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input.touch

import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.tanzir71.khela.contracts.AxisSource
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.contracts.TouchElement
import io.github.tanzir71.khela.contracts.TouchLayout
import io.github.tanzir71.khela.data.input.DataStoreTouchLayoutStore
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaToast
import io.github.tanzir71.khela.feature.input.DpadState
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.roundToInt

private sealed interface PointerOwnership {
    data class Dpad(val elementId: String) : PointerOwnership
    data class Stick(val elementId: String) : PointerOwnership
    data class Button(val elementId: String) : PointerOwnership
}

/**
 * Multi-touch in-game control overlay (S05, INPUT.md §6).
 *
 * - 1.25x hit area per element
 * - Multi-touch with independent pointer IDs
 * - Sticky D-pad, slide-between buttons, haptic tick on press
 * - Hides automatically when [externalPadConnected] && [TouchLayout.hideWithPad]; tapping the game
 *   reveals only the Menu button for 3 seconds.
 */
@Composable
fun TouchOverlay(
    layout: TouchLayout,
    externalPadConnected: Boolean,
    fastForwardActive: Boolean,
    onKey: (keyCode: Int, pressed: Boolean) -> Unit,
    onAxis: (source: AxisSource, x: Float, y: Float) -> Unit,
    onOpenMenu: () -> Unit,
    onToggleFastForward: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showFullOverlay = TouchElementSpec.shouldShowTouchOverlay(
        externalPadConnected = externalPadConnected,
        hideWithPad = layout.hideWithPad,
    )

    if (!showFullOverlay) {
        HiddenOverlayTapMenu(
            layout = layout,
            onOpenMenu = onOpenMenu,
            modifier = modifier,
        )
        return
    }

    val view = LocalView.current
    val density = LocalDensity.current

    var pressedElementIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var dpadState by remember { mutableStateOf(DpadState()) }
    var stickOffset by remember { mutableStateOf(Offset.Zero) }

    // Track keys/axes currently emitted so we release cleanly on disposal or layout change
    val emittedKeys = remember { mutableSetOf<Int>() }
    val pointerMap = remember { mutableMapOf<PointerId, PointerOwnership>() }

    fun syncEmittedKeys(nextKeys: Set<Int>) {
        val released = emittedKeys - nextKeys
        val newlyPressed = nextKeys - emittedKeys
        for (code in released) {
            onKey(code, false)
        }
        for (code in newlyPressed) {
            onKey(code, true)
            if (layout.haptics) {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
        }
        emittedKeys.clear()
        emittedKeys.addAll(nextKeys)
    }

    DisposableEffect(layout.system) {
        onDispose {
            for (code in emittedKeys.toList()) {
                onKey(code, false)
            }
            emittedKeys.clear()
            pointerMap.clear()
            onAxis(AxisSource.LEFT_STICK, 0f, 0f)
            onAxis(AxisSource.RIGHT_STICK, 0f, 0f)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val resolvedElements = remember(layout, containerW, containerH, density) {
            layout.elements.map { el ->
                val meta = TouchElementSpec.metaFor(layout.system, el.id)
                val wPx = with(density) { (meta.baseWidth * el.scale).toPx() }
                val hPx = with(density) { (meta.baseHeight * el.scale).toPx() }
                val cxPx = el.cx * containerW
                val cyPx = el.cy * containerH
                val hitW = wPx * TouchElementSpec.HIT_AREA_MULTIPLIER
                val hitH = hPx * TouchElementSpec.HIT_AREA_MULTIPLIER
                ResolvedTouchElement(
                    element = el,
                    meta = meta,
                    center = Offset(cxPx, cyPx),
                    drawWidthPx = wPx,
                    drawHeightPx = hPx,
                    hitRect = Rect(
                        left = cxPx - hitW / 2f,
                        top = cyPx - hitH / 2f,
                        right = cxPx + hitW / 2f,
                        bottom = cyPx + hitH / 2f,
                    ),
                )
            }
        }

        val byId = remember(resolvedElements) { resolvedElements.associateBy { it.element.id } }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(resolvedElements, layout.stickyDpad, layout.slideBetween, layout.haptics) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            var nextDpad = DpadState()
                            var nextStick = Offset.Zero
                            var hasStickTouch = false

                            for (change in event.changes) {
                                val pid = change.id
                                val pos = change.position

                                if (!change.pressed) {
                                    pointerMap.remove(pid)
                                    continue
                                }

                                val existing = pointerMap[pid]
                                if (existing == null) {
                                    val hit = findBestHit(resolvedElements, pos)
                                    if (hit != null) {
                                        when (hit.meta.kind) {
                                            TouchElementKind.MENU -> {
                                                if (layout.haptics) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                                }
                                                onOpenMenu()
                                                change.consume()
                                            }
                                            TouchElementKind.FAST_FORWARD -> {
                                                if (layout.haptics) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                                }
                                                onToggleFastForward()
                                                change.consume()
                                            }
                                            TouchElementKind.DPAD -> {
                                                pointerMap[pid] = PointerOwnership.Dpad(hit.element.id)
                                                change.consume()
                                            }
                                            TouchElementKind.STICK -> {
                                                pointerMap[pid] = PointerOwnership.Stick(hit.element.id)
                                                change.consume()
                                            }
                                            else -> {
                                                pointerMap[pid] = PointerOwnership.Button(hit.element.id)
                                                change.consume()
                                            }
                                        }
                                    }
                                } else {
                                    when (existing) {
                                        is PointerOwnership.Dpad -> {
                                            val el = byId[existing.elementId]
                                            if (el != null && !layout.stickyDpad && !el.hitRect.contains(pos)) {
                                                pointerMap.remove(pid)
                                            }
                                            change.consume()
                                        }
                                        is PointerOwnership.Stick -> {
                                            change.consume()
                                        }
                                        is PointerOwnership.Button -> {
                                            if (layout.slideBetween) {
                                                val hit = findBestHit(resolvedElements, pos)
                                                if (hit != null &&
                                                    hit.meta.kind != TouchElementKind.DPAD &&
                                                    hit.meta.kind != TouchElementKind.STICK &&
                                                    hit.meta.kind != TouchElementKind.MENU &&
                                                    hit.meta.kind != TouchElementKind.FAST_FORWARD
                                                ) {
                                                    pointerMap[pid] = PointerOwnership.Button(hit.element.id)
                                                } else if (hit == null) {
                                                    pointerMap.remove(pid)
                                                }
                                            } else {
                                                val el = byId[existing.elementId]
                                                if (el != null && !el.hitRect.contains(pos)) {
                                                    pointerMap.remove(pid)
                                                }
                                            }
                                            change.consume()
                                        }
                                    }
                                }
                            }

                            // Recompute aggregate pressed state across all active pointers
                            val nextPressedIds = mutableSetOf<String>()
                            val nextKeys = mutableSetOf<Int>()
                            var rightStickX = 0f
                            var rightStickY = 0f

                            for (change in event.changes) {
                                if (!change.pressed) continue
                                val own = pointerMap[change.id] ?: continue
                                when (own) {
                                    is PointerOwnership.Dpad -> {
                                        val el = byId[own.elementId] ?: continue
                                        nextPressedIds += el.element.id
                                        val dir = computeDpadState(el.center, el.drawWidthPx / 2f, change.position)
                                        nextDpad = DpadState(
                                            up = nextDpad.up || dir.up,
                                            down = nextDpad.down || dir.down,
                                            left = nextDpad.left || dir.left,
                                            right = nextDpad.right || dir.right,
                                        )
                                    }
                                    is PointerOwnership.Stick -> {
                                        val el = byId[own.elementId] ?: continue
                                        nextPressedIds += el.element.id
                                        nextStick = computeStickVector(el.center, el.drawWidthPx / 2f, change.position)
                                        hasStickTouch = true
                                    }
                                    is PointerOwnership.Button -> {
                                        val el = byId[own.elementId] ?: continue
                                        nextPressedIds += el.element.id
                                        el.meta.libretroKeyCode?.let { nextKeys += it }
                                        el.meta.rightStickAxis?.let { (rx, ry) ->
                                            rightStickX = (rightStickX + rx).coerceIn(-1f, 1f)
                                            rightStickY = (rightStickY + ry).coerceIn(-1f, 1f)
                                        }
                                    }
                                }
                            }

                            if (nextDpad.up) nextKeys += KeyEvent.KEYCODE_DPAD_UP
                            if (nextDpad.down) nextKeys += KeyEvent.KEYCODE_DPAD_DOWN
                            if (nextDpad.left) nextKeys += KeyEvent.KEYCODE_DPAD_LEFT
                            if (nextDpad.right) nextKeys += KeyEvent.KEYCODE_DPAD_RIGHT

                            dpadState = nextDpad
                            pressedElementIds = nextPressedIds
                            syncEmittedKeys(nextKeys)

                            val finalStick = if (hasStickTouch) nextStick else Offset.Zero
                            if (finalStick != stickOffset) {
                                stickOffset = finalStick
                                onAxis(AxisSource.LEFT_STICK, finalStick.x, finalStick.y)
                            }
                            if (layout.system == SystemId.N64) {
                                onAxis(AxisSource.RIGHT_STICK, rightStickX, rightStickY)
                            }
                        }
                    }
                },
        ) {
            for (item in resolvedElements) {
                TouchElementVisual(
                    meta = item.meta,
                    scale = item.element.scale,
                    opacity = layout.opacity,
                    pressed = item.element.id in pressedElementIds,
                    dpadState = if (item.meta.kind == TouchElementKind.DPAD) dpadState else DpadState(),
                    stickOffset = if (item.meta.kind == TouchElementKind.STICK) stickOffset else Offset.Zero,
                    fastForwardActive = item.meta.kind == TouchElementKind.FAST_FORWARD && fastForwardActive,
                    modifier = Modifier.offset {
                        IntOffset(
                            x = (item.center.x - item.drawWidthPx / 2f).roundToInt(),
                            y = (item.center.y - item.drawHeightPx / 2f).roundToInt(),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun HiddenOverlayTapMenu(
    layout: TouchLayout,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuVisible by remember { mutableStateOf(false) }

    LaunchedEffect(menuVisible) {
        if (menuVisible) {
            delay(TouchElementSpec.TAP_MENU_REVEAL_MS)
            menuVisible = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { menuVisible = true },
            ),
    ) {
        AnimatedVisibility(
            visible = menuVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 24.dp, top = 24.dp),
        ) {
            val menuMeta = remember(layout.system) { TouchElementSpec.metaFor(layout.system, "menu") }
            TouchElementVisual(
                meta = menuMeta,
                scale = 1f,
                opacity = 0.85f,
                pressed = false,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        menuVisible = false
                        onOpenMenu()
                    },
                ),
            )
        }
    }
}

private data class ResolvedTouchElement(
    val element: TouchElement,
    val meta: TouchElementMeta,
    val center: Offset,
    val drawWidthPx: Float,
    val drawHeightPx: Float,
    val hitRect: Rect,
)

private fun findBestHit(elements: List<ResolvedTouchElement>, pos: Offset): ResolvedTouchElement? =
    elements
        .filter { it.hitRect.contains(pos) }
        .minByOrNull { hypot(pos.x - it.center.x, pos.y - it.center.y) }

internal fun computeDpadState(center: Offset, radius: Float, pos: Offset): DpadState {
    val dx = pos.x - center.x
    val dy = pos.y - center.y
    val dist = hypot(dx, dy)
    if (dist < radius * TouchElementSpec.DPAD_DEADZONE_RATIO) return DpadState()
    val angle = kotlin.math.atan2(dy.toDouble(), dx.toDouble())
    // 8-way octants (each sector 45 deg, centered on cardinal/diagonal directions)
    val cos = kotlin.math.cos(angle)
    val sin = kotlin.math.sin(angle)
    return DpadState(
        right = cos > 0.38,
        left = cos < -0.38,
        down = sin > 0.38,
        up = sin < -0.38,
    )
}

internal fun computeStickVector(center: Offset, radius: Float, pos: Offset): Offset {
    val safeR = radius.coerceAtLeast(1f)
    val dx = (pos.x - center.x) / safeR
    val dy = (pos.y - center.y) / safeR
    val mag = hypot(dx, dy)
    return if (mag > 1f) Offset(dx / mag, dy / mag) else Offset(dx, dy)
}

@Preview(name = "S05-ingame-touch-landscape", widthDp = 960, heightDp = 540, showBackground = true)
@Composable
fun S05IngameTouchLandscapePreview() {
    KhelaTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KhelaColors.BgSunken),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxHeight()
                    .aspectRatio(4f / 3f)
                    .background(KhelaColors.Surface1),
            )
            TouchOverlay(
                layout = DataStoreTouchLayoutStore.defaultTouchLayout(SystemId.SNES),
                externalPadConnected = false,
                fastForwardActive = false,
                onKey = { _, _ -> },
                onAxis = { _, _, _ -> },
                onOpenMenu = {},
                onToggleFastForward = {},
            )
            KhelaToast(
                text = "Saved to slot 1",
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp),
            )
        }
    }
}
