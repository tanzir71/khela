// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input

import android.view.KeyEvent
import io.github.tanzir71.khela.contracts.PadAction
import io.github.tanzir71.khela.contracts.SystemId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HotkeyEngineTest {

    private class FakeClockAndScheduler {
        var nowMs: Long = 0L
        private val pending = mutableListOf<ScheduledTask>()

        private data class ScheduledTask(
            val runAtMs: Long,
            val task: () -> Unit,
            var cancelled: Boolean = false,
        )

        val scheduler = HotkeyScheduler { delayMs, task ->
            val entry = ScheduledTask(nowMs + delayMs, task)
            pending += entry
            return@HotkeyScheduler { entry.cancelled = true }
        }

        fun advanceBy(ms: Long) {
            val target = nowMs + ms
            while (true) {
                val next = pending
                    .filter { !it.cancelled && it.runAtMs <= target }
                    .minByOrNull { it.runAtMs } ?: break
                nowMs = next.runAtMs
                next.cancelled = true
                next.task()
            }
            nowMs = target
        }
    }

    @Test
    fun selectStartQuickTapFiresOpenMenuOnReleaseAndDoesNotForwardKeys() {
        val clock = FakeClockAndScheduler()
        val actions = mutableListOf<Pair<PadAction, Boolean>>()
        val forwarded = mutableListOf<Pair<Int, Boolean>>()

        val engine = HotkeyEngine(
            system = SystemId.NES,
            nowMs = { clock.nowMs },
            scheduler = clock.scheduler,
            onAction = { a, p -> actions += a to p },
            onForwardKey = { k, p -> forwarded += k to p },
        )

        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_SELECT, pressed = true)
        clock.advanceBy(50L)
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_START, pressed = true)
        // Not fired while held
        assertTrue(actions.isEmpty())

        clock.advanceBy(120L) // total 170 ms < 400 ms
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_START, pressed = false)
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_SELECT, pressed = false)

        assertEquals(listOf(PadAction.OPEN_MENU to true), actions)
        assertTrue("Consumed chord keys must not be forwarded", forwarded.isEmpty())
    }

    @Test
    fun selectStartHeldTwoSecondsNeverFiresOpenMenuAndDoesNotForwardKeys() {
        val clock = FakeClockAndScheduler()
        val actions = mutableListOf<Pair<PadAction, Boolean>>()
        val forwarded = mutableListOf<Pair<Int, Boolean>>()

        val engine = HotkeyEngine(
            system = SystemId.SNES,
            nowMs = { clock.nowMs },
            scheduler = clock.scheduler,
            onAction = { a, p -> actions += a to p },
            onForwardKey = { k, p -> forwarded += k to p },
        )

        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_SELECT, pressed = true)
        clock.advanceBy(40L)
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_START, pressed = true)
        clock.advanceBy(2_000L) // GameSir mode-switch hold
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_SELECT, pressed = false)
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_START, pressed = false)

        assertTrue("Held SELECT+START must never fire OPEN_MENU", actions.isEmpty())
        assertTrue("Consumed chord keys must not be forwarded", forwarded.isEmpty())
    }

    @Test
    fun selectChordQuickSaveConsumesBothKeysAndSingleSelectForwardsAfterWindow() {
        val clock = FakeClockAndScheduler()
        val actions = mutableListOf<Pair<PadAction, Boolean>>()
        val forwarded = mutableListOf<Pair<Int, Boolean>>()

        val engine = HotkeyEngine(
            system = SystemId.NES,
            nowMs = { clock.nowMs },
            scheduler = clock.scheduler,
            onAction = { a, p -> actions += a to p },
            onForwardKey = { k, p -> forwarded += k to p },
        )

        // SELECT + R1 within 150 ms -> QUICK_SAVE, nothing forwarded
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_SELECT, pressed = true)
        clock.advanceBy(80L)
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_R1, pressed = true)
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_R1, pressed = false)
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_SELECT, pressed = false)

        assertEquals(listOf(PadAction.QUICK_SAVE to true), actions)
        assertTrue(forwarded.isEmpty())

        // Single SELECT held > 150 ms -> forwarded after 150 ms
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_SELECT, pressed = true)
        clock.advanceBy(149L)
        assertTrue(forwarded.isEmpty())
        clock.advanceBy(1L)
        assertEquals(listOf(KeyEvent.KEYCODE_BUTTON_SELECT to true), forwarded)
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_SELECT, pressed = false)
        assertEquals(
            listOf(
                KeyEvent.KEYCODE_BUTTON_SELECT to true,
                KeyEvent.KEYCODE_BUTTON_SELECT to false,
            ),
            forwarded,
        )
    }

    @Test
    fun homeAloneOpensMenuAndHomePlusDpadIsForbidden() {
        val clock = FakeClockAndScheduler()
        val actions = mutableListOf<Pair<PadAction, Boolean>>()
        val forwarded = mutableListOf<Pair<Int, Boolean>>()

        val resolved = HotkeyEngine.resolveEffectiveHotkeys(
            system = SystemId.NES,
            padOverrides = mapOf(
                PadAction.SCREENSHOT to listOf(KeyEvent.KEYCODE_BUTTON_MODE, KeyEvent.KEYCODE_DPAD_UP),
                PadAction.QUICK_SAVE to listOf(KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_START),
            ),
        )
        assertFalse(PadAction.SCREENSHOT in resolved)
        assertFalse(PadAction.QUICK_SAVE in resolved)

        val engine = HotkeyEngine(
            system = SystemId.NES,
            nowMs = { clock.nowMs },
            scheduler = clock.scheduler,
            onAction = { a, p -> actions += a to p },
            onForwardKey = { k, p -> forwarded += k to p },
        )
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_MODE, pressed = true)
        engine.onKeyEvent(KeyEvent.KEYCODE_BUTTON_MODE, pressed = false)

        assertEquals(listOf(PadAction.OPEN_MENU to true), actions)
        assertTrue(forwarded.isEmpty())
    }

    @Test
    fun extraKeysAssignQuickSaveAndQuickLoadAndR2DependsOnSystem() {
        val nesHotkeys = HotkeyEngine.resolveEffectiveHotkeys(
            system = SystemId.NES,
            extraKeys = listOf(KeyEvent.KEYCODE_BUTTON_1, KeyEvent.KEYCODE_BUTTON_2),
        )
        assertEquals(listOf(KeyEvent.KEYCODE_BUTTON_1), nesHotkeys[PadAction.QUICK_SAVE])
        assertEquals(listOf(KeyEvent.KEYCODE_BUTTON_2), nesHotkeys[PadAction.QUICK_LOAD])
        assertEquals(listOf(KeyEvent.KEYCODE_BUTTON_R2), nesHotkeys[PadAction.FAST_FORWARD_HOLD])

        val psxHotkeys = HotkeyEngine.resolveEffectiveHotkeys(
            system = SystemId.PSX,
            extraKeys = listOf(KeyEvent.KEYCODE_BUTTON_C),
        )
        assertEquals(listOf(KeyEvent.KEYCODE_BUTTON_C), psxHotkeys[PadAction.QUICK_SAVE])
        assertEquals(
            listOf(KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_L1),
            psxHotkeys[PadAction.QUICK_LOAD],
        )
        assertEquals(
            listOf(KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_R2),
            psxHotkeys[PadAction.FAST_FORWARD_HOLD],
        )
    }
}
