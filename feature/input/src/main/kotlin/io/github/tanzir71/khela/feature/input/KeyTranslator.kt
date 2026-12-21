// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input

import android.view.KeyEvent
import android.view.MotionEvent
import io.github.tanzir71.khela.contracts.Binding
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.input.DataStoreBindingStore

/**
 * Pure translation rules for gamepad keys, analog triggers, and sticks (INPUT.md §3.4, §3.6, §4).
 */
object KeyTranslator {

    const val TRIGGER_PRESS_THRESHOLD = 0.35f
    const val TRIGGER_RELEASE_THRESHOLD = 0.25f
    const val STICK_DPAD_DEADZONE = 0.35f
    const val HAT_THRESHOLD = 0.5f

    /**
     * Applied before any binding lookup when [abSwapped] is true (INPUT.md §3.4 & §4).
     */
    fun applyAbSwap(keyCode: Int, abSwapped: Boolean): Int {
        if (!abSwapped) return keyCode
        return when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> KeyEvent.KEYCODE_BUTTON_B
            KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BUTTON_A
            KeyEvent.KEYCODE_BUTTON_X -> KeyEvent.KEYCODE_BUTTON_Y
            KeyEvent.KEYCODE_BUTTON_Y -> KeyEvent.KEYCODE_BUTTON_X
            else -> keyCode
        }
    }

    /**
     * Resolves a raw Android keyCode to a libretro `RETRO_DEVICE_ID_JOYPAD_*` target (0..15).
     * Order: abSwapped -> per-pad override -> per-system default.
     */
    fun resolveRetroTarget(
        rawKeyCode: Int,
        abSwapped: Boolean,
        systemBindings: List<Binding> = DataStoreBindingStore.defaultPositionalBindings(),
        padOverrides: List<Binding> = emptyList(),
    ): Int? {
        val normalized = applyAbSwap(rawKeyCode, abSwapped)

        // Per-pad override takes precedence for both the newly bound key and replacing the old binding for that target.
        padOverrides.firstOrNull { it.keyCode == normalized }?.let { return it.target }

        val overriddenTargets = padOverrides.mapTo(HashSet()) { it.target }
        return systemBindings
            .firstOrNull { it.keyCode == normalized && it.target !in overriddenTargets }
            ?.target
    }

    /**
     * Maps a libretro `RETRO_DEVICE_ID_JOYPAD_*` target (0..15) to the RetroPad-labelled Android
     * keycode expected by LibretroDroid's `sendKeyEvent` (PROGRESS.md Engine notes).
     */
    fun retroTargetToLibretroKeyCode(target: Int): Int? = when (target) {
        DataStoreBindingStore.RETRO_B -> KeyEvent.KEYCODE_BUTTON_B
        DataStoreBindingStore.RETRO_Y -> KeyEvent.KEYCODE_BUTTON_Y
        DataStoreBindingStore.RETRO_SELECT -> KeyEvent.KEYCODE_BUTTON_SELECT
        DataStoreBindingStore.RETRO_START -> KeyEvent.KEYCODE_BUTTON_START
        DataStoreBindingStore.RETRO_UP -> KeyEvent.KEYCODE_DPAD_UP
        DataStoreBindingStore.RETRO_DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
        DataStoreBindingStore.RETRO_LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
        DataStoreBindingStore.RETRO_RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
        DataStoreBindingStore.RETRO_A -> KeyEvent.KEYCODE_BUTTON_A
        DataStoreBindingStore.RETRO_X -> KeyEvent.KEYCODE_BUTTON_X
        DataStoreBindingStore.RETRO_L -> KeyEvent.KEYCODE_BUTTON_L1
        DataStoreBindingStore.RETRO_R -> KeyEvent.KEYCODE_BUTTON_R1
        DataStoreBindingStore.RETRO_L2 -> KeyEvent.KEYCODE_BUTTON_L2
        DataStoreBindingStore.RETRO_R2 -> KeyEvent.KEYCODE_BUTTON_R2
        DataStoreBindingStore.RETRO_L3 -> KeyEvent.KEYCODE_BUTTON_THUMBL
        DataStoreBindingStore.RETRO_R3 -> KeyEvent.KEYCODE_BUTTON_THUMBR
        else -> null
    }

    fun translateKeyToLibretro(
        rawKeyCode: Int,
        abSwapped: Boolean,
        systemBindings: List<Binding> = DataStoreBindingStore.defaultPositionalBindings(),
        padOverrides: List<Binding> = emptyList(),
    ): Int? {
        val target = resolveRetroTarget(rawKeyCode, abSwapped, systemBindings, padOverrides) ?: return null
        return retroTargetToLibretroKeyCode(target)
    }

    /**
     * Left stick drives analog axis on N64, PSP, and PS1; D-pad on 2D systems (INPUT.md §4).
     */
    fun usesAnalogLeftStick(system: SystemId): Boolean =
        system == SystemId.N64 || system == SystemId.PSP || system == SystemId.PSX

    /**
     * Reads both LTRIGGER/BRAKE and RTRIGGER/GAS pairs and returns the max of each (INPUT.md §3.6).
     */
    fun readTriggerPair(event: MotionEvent): Pair<Float, Float> {
        val left = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE),
        ).coerceIn(0f, 1f)
        val right = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS),
        ).coerceIn(0f, 1f)
        return left to right
    }

    fun leftStickToDpad(x: Float, y: Float, deadzone: Float = STICK_DPAD_DEADZONE): DpadState =
        DpadState(
            up = y <= -deadzone,
            down = y >= deadzone,
            left = x <= -deadzone,
            right = x >= deadzone,
        )

    fun hatToDpad(hatX: Float, hatY: Float): DpadState =
        DpadState(
            up = hatY <= -HAT_THRESHOLD,
            down = hatY >= HAT_THRESHOLD,
            left = hatX <= -HAT_THRESHOLD,
            right = hatX >= HAT_THRESHOLD,
        )
}

data class DpadState(
    val up: Boolean = false,
    val down: Boolean = false,
    val left: Boolean = false,
    val right: Boolean = false,
)

/**
 * Hysteresis latch for Hall-effect / analog triggers (INPUT.md §3.6 & §7):
 * press >= 0.35, release < 0.25.
 */
class TriggerHysteresis(
    private val pressThreshold: Float = KeyTranslator.TRIGGER_PRESS_THRESHOLD,
    private val releaseThreshold: Float = KeyTranslator.TRIGGER_RELEASE_THRESHOLD,
) {
    var isPressed: Boolean = false
        private set

    fun update(value: Float): Boolean {
        isPressed = if (!isPressed) {
            value >= pressThreshold
        } else {
            value >= releaseThreshold
        }
        return isPressed
    }

    fun reset() {
        isPressed = false
    }
}
