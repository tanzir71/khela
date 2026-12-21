// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input

import android.view.KeyEvent
import io.github.tanzir71.khela.contracts.Binding
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.input.DataStoreBindingStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyTranslatorTest {

    @Test
    fun positionalDefaultMappingMatchesRetroPadLayout() {
        // Xbox A (bottom) -> RetroPad B (0) -> LibretroDroid KEYCODE_BUTTON_B
        assertEquals(
            DataStoreBindingStore.RETRO_B,
            KeyTranslator.resolveRetroTarget(KeyEvent.KEYCODE_BUTTON_A, abSwapped = false),
        )
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_B,
            KeyTranslator.translateKeyToLibretro(KeyEvent.KEYCODE_BUTTON_A, abSwapped = false),
        )
        // Xbox B (right) -> RetroPad A (8) -> LibretroDroid KEYCODE_BUTTON_A
        assertEquals(
            DataStoreBindingStore.RETRO_A,
            KeyTranslator.resolveRetroTarget(KeyEvent.KEYCODE_BUTTON_B, abSwapped = false),
        )
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_A,
            KeyTranslator.translateKeyToLibretro(KeyEvent.KEYCODE_BUTTON_B, abSwapped = false),
        )
        // Xbox X (left) -> RetroPad Y (1), Xbox Y (top) -> RetroPad X (9)
        assertEquals(
            DataStoreBindingStore.RETRO_Y,
            KeyTranslator.resolveRetroTarget(KeyEvent.KEYCODE_BUTTON_X, abSwapped = false),
        )
        assertEquals(
            DataStoreBindingStore.RETRO_X,
            KeyTranslator.resolveRetroTarget(KeyEvent.KEYCODE_BUTTON_Y, abSwapped = false),
        )
    }

    @Test
    fun abSwappedAppliesBeforeBindingLookup() {
        // Switch-mode pad sends BUTTON_B when pressing bottom button; abSwapped swaps B->A -> RetroPad B (0)
        assertEquals(
            DataStoreBindingStore.RETRO_B,
            KeyTranslator.resolveRetroTarget(KeyEvent.KEYCODE_BUTTON_B, abSwapped = true),
        )
        assertEquals(
            DataStoreBindingStore.RETRO_A,
            KeyTranslator.resolveRetroTarget(KeyEvent.KEYCODE_BUTTON_A, abSwapped = true),
        )
        assertEquals(
            DataStoreBindingStore.RETRO_X,
            KeyTranslator.resolveRetroTarget(KeyEvent.KEYCODE_BUTTON_X, abSwapped = true),
        )
        assertEquals(
            DataStoreBindingStore.RETRO_Y,
            KeyTranslator.resolveRetroTarget(KeyEvent.KEYCODE_BUTTON_Y, abSwapped = true),
        )
    }

    @Test
    fun perPadOverrideTakesPrecedenceOverPerSystemDefault() {
        val systemDefaults = DataStoreBindingStore.defaultPositionalBindings()
        val padOverrides = listOf(
            Binding(KeyEvent.KEYCODE_BUTTON_L1, DataStoreBindingStore.RETRO_A),
        )

        // L1 now triggers RETRO_A instead of RETRO_L
        assertEquals(
            DataStoreBindingStore.RETRO_A,
            KeyTranslator.resolveRetroTarget(
                rawKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
                abSwapped = false,
                systemBindings = systemDefaults,
                padOverrides = padOverrides,
            ),
        )
        // Old default key for RETRO_A (BUTTON_B) is displaced by the per-pad override
        assertNull(
            KeyTranslator.resolveRetroTarget(
                rawKeyCode = KeyEvent.KEYCODE_BUTTON_B,
                abSwapped = false,
                systemBindings = systemDefaults,
                padOverrides = padOverrides,
            ),
        )
        // Unrelated system defaults stay intact
        assertEquals(
            DataStoreBindingStore.RETRO_B,
            KeyTranslator.resolveRetroTarget(
                rawKeyCode = KeyEvent.KEYCODE_BUTTON_A,
                abSwapped = false,
                systemBindings = systemDefaults,
                padOverrides = padOverrides,
            ),
        )
    }

    @Test
    fun triggerHysteresisMatchesExactThresholds() {
        val trigger = TriggerHysteresis()
        assertFalse(trigger.update(0.34f))
        assertTrue(trigger.update(0.36f))
        assertTrue(trigger.update(0.26f))
        assertFalse(trigger.update(0.24f))
        // Needs >= 0.35 again to re-trigger
        assertFalse(trigger.update(0.30f))
        assertTrue(trigger.update(0.35f))
    }

    @Test
    fun leftStickDrivesDpadFor2dSystemsAndAnalogFor3dSystems() {
        assertFalse(KeyTranslator.usesAnalogLeftStick(SystemId.NES))
        assertFalse(KeyTranslator.usesAnalogLeftStick(SystemId.SNES))
        assertFalse(KeyTranslator.usesAnalogLeftStick(SystemId.GBA))
        assertTrue(KeyTranslator.usesAnalogLeftStick(SystemId.N64))
        assertTrue(KeyTranslator.usesAnalogLeftStick(SystemId.PSP))
        assertTrue(KeyTranslator.usesAnalogLeftStick(SystemId.PSX))

        assertEquals(DpadState(), KeyTranslator.leftStickToDpad(0.34f, -0.34f))
        assertEquals(DpadState(up = true, right = true), KeyTranslator.leftStickToDpad(0.36f, -0.36f))
        assertEquals(DpadState(down = true, left = true), KeyTranslator.leftStickToDpad(-0.5f, 0.5f))
    }
}
