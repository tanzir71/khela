// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import io.github.tanzir71.khela.contracts.AxisSource
import io.github.tanzir71.khela.contracts.Binding
import io.github.tanzir71.khela.contracts.BindingStore
import io.github.tanzir71.khela.contracts.Pad
import io.github.tanzir71.khela.contracts.PadAction
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.input.ActiveInputTargetRegistry
import io.github.tanzir71.khela.data.input.DataStoreBindingStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Routes Android [KeyEvent] and [MotionEvent] from `MainActivity` through [AndroidPadManager],
 * S13 capture hooks, [HotkeyEngine], and [KeyTranslator] to the active [GameInputTarget].
 */
@Singleton
class GamepadInputRouter @Inject constructor(
    private val padManager: AndroidPadManager,
    private val bindingStore: BindingStore,
    private val targetRegistry: ActiveInputTargetRegistry,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var keyCaptureCallback: ((deviceId: Int, keyCode: Int) -> Boolean)? = null

    private data class PadRuntimeState(
        val descriptor: String,
        var system: SystemId,
        val leftTrigger: TriggerHysteresis = TriggerHysteresis(),
        val rightTrigger: TriggerHysteresis = TriggerHysteresis(),
        var lastHatDpad: DpadState = DpadState(),
        var lastStickDpad: DpadState = DpadState(),
        var systemBindings: List<Binding> = DataStoreBindingStore.defaultPositionalBindings(),
        var padBindings: List<Binding> = emptyList(),
        var defaultHotkeys: Map<PadAction, List<Int>> = DataStoreBindingStore.defaultHotkeys(),
        var padHotkeys: Map<PadAction, List<Int>> = emptyMap(),
        var bindingJob: Job? = null,
        var hotkeyEngine: HotkeyEngine? = null,
    )

    private val padStates = mutableMapOf<Int, PadRuntimeState>()

    fun setKeyCapture(callback: ((deviceId: Int, keyCode: Int) -> Boolean)?) {
        keyCaptureCallback = callback
    }

    /**
     * Dispatches a hardware [KeyEvent]. Returns true if consumed.
     */
    fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val device = event.device
        val pad = padManager.padForDevice(event.deviceId)
        val isGamepadSource = device != null && (
            (device.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (device.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            )
        if (pad == null && !isGamepadSource) return false

        val pressed = event.action == KeyEvent.ACTION_DOWN
        val released = event.action == KeyEvent.ACTION_UP
        if (!pressed && !released) return false
        if (pressed && event.repeatCount > 0) {
            // Consume repeats during active gameplay so cores never see synthetic repeats
            val active = targetRegistry.activeTarget.value
            return active != null && !active.isSidebarOpen
        }

        if (pad != null) {
            padManager.recordKeyInput(event.deviceId, event.keyCode, pressed)
        }

        // S13 capture mode (one-press A check, remap button, assign back button)
        val capture = keyCaptureCallback
        if (capture != null && pressed) {
            if (capture(event.deviceId, event.keyCode)) {
                return true
            }
        }

        val target = targetRegistry.activeTarget.value ?: return false
        if (target.isSidebarOpen) return false

        // S14 first-connection in-game one-press A check (optional toast follow-up)
        if (pad != null && pressed && target.onFirstConnectionKeyCheck(event.deviceId, pad.descriptor, event.keyCode)) {
            return true
        }

        val activePad = pad ?: return false
        val state = ensurePadState(activePad, target.system)
        val normalizedKey = KeyTranslator.applyAbSwap(event.keyCode, activePad.abSwapped)
        state.hotkeyEngine?.onKeyEvent(normalizedKey, pressed)
        return true
    }

    /**
     * If the pad has `abSwapped = true` while navigating UI screens (outside gameplay),
     * returns a remapped [KeyEvent] with A<->B and X<->Y swapped so physical A is always confirm (INPUT.md §3.4).
     */
    fun maybeSwapUiKeyEvent(event: KeyEvent): KeyEvent? {
        val pad = padManager.padForDevice(event.deviceId) ?: return null
        if (!pad.abSwapped) return null
        val swapped = KeyTranslator.applyAbSwap(event.keyCode, abSwapped = true)
        if (swapped == event.keyCode) return null
        return KeyEvent(
            event.downTime,
            event.eventTime,
            event.action,
            swapped,
            event.repeatCount,
            event.metaState,
            event.deviceId,
            event.scanCode,
            event.flags,
            event.source,
        )
    }

    /**
     * Dispatches a hardware [MotionEvent] (analog triggers, HAT D-pad, analog sticks).
     */
    fun dispatchMotionEvent(event: MotionEvent): Boolean {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK &&
            (event.source and InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD
        ) {
            return false
        }
        val pad = padManager.padForDevice(event.deviceId) ?: return false

        val (lt, rt) = KeyTranslator.readTriggerPair(event)
        padManager.recordTriggerInput(event.deviceId, lt, rt)

        val target = targetRegistry.activeTarget.value ?: return false
        if (target.isSidebarOpen) return false
        val sink = target.inputSink ?: return false

        val state = ensurePadState(pad, target.system)
        val port = ((pad.player ?: 1) - 1).coerceIn(0, 3)

        // Analog triggers -> digital L2/R2 with hysteresis (INPUT.md §3.6), routed through HotkeyEngine
        val prevLt = state.leftTrigger.isPressed
        val nextLt = state.leftTrigger.update(lt)
        if (nextLt != prevLt) {
            state.hotkeyEngine?.onKeyEvent(KeyEvent.KEYCODE_BUTTON_L2, nextLt)
        }
        val prevRt = state.rightTrigger.isPressed
        val nextRt = state.rightTrigger.update(rt)
        if (nextRt != prevRt) {
            state.hotkeyEngine?.onKeyEvent(KeyEvent.KEYCODE_BUTTON_R2, nextRt)
        }

        // HAT D-pad -> digital D-pad edge transitions routed through HotkeyEngine (for SELECT+DPAD slot hotkeys)
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        val nextHat = KeyTranslator.hatToDpad(hatX, hatY)
        emitDpadDelta(state.lastHatDpad, nextHat) { keyCode, down ->
            state.hotkeyEngine?.onKeyEvent(keyCode, down)
        }
        state.lastHatDpad = nextHat

        // Left stick: analog for N64/PSP/PS1, 8-way D-pad (deadzone 0.35) for 2D systems (INPUT.md §4)
        val lx = event.getAxisValue(MotionEvent.AXIS_X).coerceIn(-1f, 1f)
        val ly = event.getAxisValue(MotionEvent.AXIS_Y).coerceIn(-1f, 1f)
        if (KeyTranslator.usesAnalogLeftStick(target.system)) {
            sink.axis(port, AxisSource.LEFT_STICK, applySmallDeadzone(lx), applySmallDeadzone(ly))
        } else {
            val nextStickDpad = KeyTranslator.leftStickToDpad(lx, ly)
            emitDpadDelta(state.lastStickDpad, nextStickDpad) { keyCode, down ->
                sink.key(port, keyCode, down)
            }
            state.lastStickDpad = nextStickDpad
        }

        // Right stick -> RIGHT_STICK (N64 C-buttons, PS1 DualShock)
        val rx = event.getAxisValue(MotionEvent.AXIS_Z).coerceIn(-1f, 1f)
        val ry = event.getAxisValue(MotionEvent.AXIS_RZ).coerceIn(-1f, 1f)
        sink.axis(port, AxisSource.RIGHT_STICK, applySmallDeadzone(rx), applySmallDeadzone(ry))

        return true
    }

    private fun ensurePadState(pad: Pad, system: SystemId): PadRuntimeState {
        val existing = padStates[pad.deviceId]
        if (existing != null && existing.system == system && existing.descriptor == pad.descriptor) {
            // Keep extra keys synced
            existing.hotkeyEngine?.updateBindings(
                system = system,
                defaultHotkeys = existing.defaultHotkeys,
                padHotkeys = existing.padHotkeys,
                extraKeys = padManager.orderedExtraKeysFor(pad.descriptor),
            )
            return existing
        }

        existing?.bindingJob?.cancel()
        existing?.hotkeyEngine?.reset()

        val state = PadRuntimeState(descriptor = pad.descriptor, system = system)
        val engine = HotkeyEngine(
            system = system,
            defaultHotkeys = state.defaultHotkeys,
            padHotkeys = state.padHotkeys,
            extraKeys = padManager.orderedExtraKeysFor(pad.descriptor),
            onAction = { action, pressed ->
                targetRegistry.activeTarget.value?.onPadAction(action, pressed)
            },
            onForwardKey = { normalizedKey, pressed ->
                val target = targetRegistry.activeTarget.value ?: return@HotkeyEngine
                val sink = target.inputSink ?: return@HotkeyEngine
                val currentPad = padManager.padForDevice(pad.deviceId) ?: pad
                val port = ((currentPad.player ?: 1) - 1).coerceIn(0, 3)
                // Key is already abSwapped before HotkeyEngine; translate with abSwapped=false here
                val retroKey = KeyTranslator.translateKeyToLibretro(
                    rawKeyCode = normalizedKey,
                    abSwapped = false,
                    systemBindings = state.systemBindings,
                    padOverrides = state.padBindings,
                ) ?: return@HotkeyEngine
                sink.key(port, retroKey, pressed)
            },
        )
        state.hotkeyEngine = engine
        state.bindingJob = scope.launch {
            combine(
                bindingStore.bindings(system, null),
                bindingStore.bindings(system, pad.descriptor),
                bindingStore.hotkeys(null),
                bindingStore.hotkeys(pad.descriptor),
            ) { sysBind, padBind, defHot, padHot ->
                Quad(sysBind, padBind, defHot, padHot)
            }.collect { (sysBind, padBind, defHot, padHot) ->
                state.systemBindings = sysBind
                state.padBindings = padBind
                state.defaultHotkeys = defHot
                state.padHotkeys = padHot
                engine.updateBindings(
                    system = system,
                    defaultHotkeys = defHot,
                    padHotkeys = padHot,
                    extraKeys = padManager.orderedExtraKeysFor(pad.descriptor),
                )
            }
        }
        padStates[pad.deviceId] = state
        return state
    }

    private fun emitDpadDelta(prev: DpadState, next: DpadState, emit: (Int, Boolean) -> Unit) {
        if (next.up != prev.up) emit(KeyEvent.KEYCODE_DPAD_UP, next.up)
        if (next.down != prev.down) emit(KeyEvent.KEYCODE_DPAD_DOWN, next.down)
        if (next.left != prev.left) emit(KeyEvent.KEYCODE_DPAD_LEFT, next.left)
        if (next.right != prev.right) emit(KeyEvent.KEYCODE_DPAD_RIGHT, next.right)
    }

    private fun applySmallDeadzone(v: Float): Float = if (kotlin.math.abs(v) < 0.08f) 0f else v

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
