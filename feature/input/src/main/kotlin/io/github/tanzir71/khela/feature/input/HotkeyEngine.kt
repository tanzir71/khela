// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input

import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import io.github.tanzir71.khela.contracts.PadAction
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.input.DataStoreBindingStore

/**
 * Cancellable delayed callback abstraction so [HotkeyEngine] is deterministic in unit tests.
 */
fun interface HotkeyScheduler {
    fun schedule(delayMs: Long, task: () -> Unit): () -> Unit
}

class MainHandlerHotkeyScheduler(
    private val handler: Handler = Handler(Looper.getMainLooper()),
) : HotkeyScheduler {
    override fun schedule(delayMs: Long, task: () -> Unit): () -> Unit {
        val runnable = Runnable(task)
        handler.postDelayed(runnable, delayMs)
        return { handler.removeCallbacks(runnable) }
    }
}

/**
 * Handles in-game hotkeys, 150 ms chord detection, and GameSir safety rules (INPUT.md §3.1, §3.2, §3.5, §5).
 */
class HotkeyEngine(
    system: SystemId,
    defaultHotkeys: Map<PadAction, List<Int>> = DataStoreBindingStore.defaultHotkeys(),
    padHotkeys: Map<PadAction, List<Int>> = emptyMap(),
    extraKeys: List<Int> = emptyList(),
    private val nowMs: () -> Long = System::currentTimeMillis,
    private val scheduler: HotkeyScheduler = MainHandlerHotkeyScheduler(),
    private val onAction: (PadAction, Boolean) -> Unit,
    private val onForwardKey: (Int, Boolean) -> Unit,
) {
    private data class PendingLead(
        val keyCode: Int,
        val downTimeMs: Long,
        val cancelTimer: () -> Unit,
    )

    private data class SelectStartChord(
        val firstDownMs: Long,
        var fired: Boolean = false,
        var selectDown: Boolean = true,
        var startDown: Boolean = true,
    )

    private var effectiveHotkeys: Map<PadAction, List<Int>> =
        resolveEffectiveHotkeys(system, defaultHotkeys, padHotkeys, extraKeys)

    private var pendingLead: PendingLead? = null
    private var selectStartChord: SelectStartChord? = null
    private val consumedKeys = mutableSetOf<Int>()
    private val activeHoldActions = mutableMapOf<PadAction, Set<Int>>()

    fun updateBindings(
        system: SystemId,
        defaultHotkeys: Map<PadAction, List<Int>>,
        padHotkeys: Map<PadAction, List<Int>>,
        extraKeys: List<Int>,
    ) {
        effectiveHotkeys = resolveEffectiveHotkeys(system, defaultHotkeys, padHotkeys, extraKeys)
    }

    fun currentHotkeys(): Map<PadAction, List<Int>> = effectiveHotkeys

    fun reset() {
        pendingLead?.cancelTimer?.invoke()
        pendingLead = null
        selectStartChord = null
        consumedKeys.clear()
        activeHoldActions.clear()
    }

    fun onKeyEvent(keyCode: Int, pressed: Boolean) {
        val now = nowMs()
        if (pressed) {
            handleKeyDown(keyCode, now)
        } else {
            handleKeyUp(keyCode, now)
        }
    }

    private fun handleKeyDown(keyCode: Int, now: Long) {
        // Check if this completes an active pending chord lead within 150 ms
        val lead = pendingLead
        if (lead != null) {
            if (lead.keyCode == keyCode) return // repeat while pending
            if (now - lead.downTimeMs <= CHORD_WINDOW_MS) {
                // GameSir rule 3.1: SELECT + START tap fallback (either order within 150 ms)
                if (isSelectStartPair(lead.keyCode, keyCode)) {
                    lead.cancelTimer()
                    pendingLead = null
                    consumedKeys += lead.keyCode
                    consumedKeys += keyCode
                    selectStartChord = SelectStartChord(firstDownMs = lead.downTimeMs)
                    return
                }
                // Check configured 2-key chords
                val matchedChord = findChordAction(lead.keyCode, keyCode)
                if (matchedChord != null) {
                    lead.cancelTimer()
                    pendingLead = null
                    consumedKeys += lead.keyCode
                    consumedKeys += keyCode
                    fireActionDown(matchedChord, setOf(lead.keyCode, keyCode))
                    return
                }
            }
            // Not a chord: flush pending lead immediately and continue processing this key
            lead.cancelTimer()
            pendingLead = null
            onForwardKey(lead.keyCode, true)
        }

        // If a chord modifier (e.g. SELECT) is already held & consumed by a previous chord, allow repeat chord triggers
        for (heldMod in consumedKeys) {
            if (heldMod == keyCode) return
            val matched = findChordAction(heldMod, keyCode)
            if (matched != null) {
                consumedKeys += keyCode
                fireActionDown(matched, setOf(heldMod, keyCode))
                return
            }
        }

        // Single-key hotkeys (Home / extra back buttons / R2 on 2D systems)
        val singleAction = findSingleKeyAction(keyCode)
        if (singleAction != null && !isChordLeadKey(keyCode)) {
            consumedKeys += keyCode
            fireActionDown(singleAction, setOf(keyCode))
            return
        }

        // Chord lead key: hold down event for up to CHORD_WINDOW_MS (150 ms)
        if (isChordLeadKey(keyCode)) {
            val cancel = scheduler.schedule(CHORD_WINDOW_MS) {
                val activeLead = pendingLead
                if (activeLead != null && activeLead.keyCode == keyCode) {
                    pendingLead = null
                    onForwardKey(keyCode, true)
                }
            }
            pendingLead = PendingLead(
                keyCode = keyCode,
                downTimeMs = now,
                cancelTimer = cancel,
            )
            return
        }

        onForwardKey(keyCode, true)
    }

    private fun handleKeyUp(keyCode: Int, now: Long) {
        // Released before the 150 ms chord window expired with no second key -> forward tap cleanly
        val lead = pendingLead
        if (lead != null && lead.keyCode == keyCode) {
            lead.cancelTimer()
            pendingLead = null
            onForwardKey(keyCode, true)
            onForwardKey(keyCode, false)
            return
        }

        // Handle SELECT + START tap release (GameSir rule 3.1: fire on release if held < 400 ms; NEVER on 2s hold)
        val ssChord = selectStartChord
        if (ssChord != null && (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT || keyCode == KeyEvent.KEYCODE_BUTTON_START)) {
            if (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT) ssChord.selectDown = false
            if (keyCode == KeyEvent.KEYCODE_BUTTON_START) ssChord.startDown = false
            consumedKeys -= keyCode
            val heldMs = now - ssChord.firstDownMs
            if (!ssChord.fired && heldMs < SELECT_START_MAX_HOLD_MS) {
                ssChord.fired = true
                onAction(PadAction.OPEN_MENU, true)
            }
            if (!ssChord.selectDown && !ssChord.startDown) {
                selectStartChord = null
            }
            return
        }

        // Release any active hold action tied to this key
        val releasedHolds = activeHoldActions.entries
            .filter { keyCode in it.value }
            .map { it.key }
        for (action in releasedHolds) {
            activeHoldActions.remove(action)
            onAction(action, false)
        }

        if (keyCode in consumedKeys) {
            consumedKeys -= keyCode
            return
        }

        onForwardKey(keyCode, false)
    }

    private fun fireActionDown(action: PadAction, keys: Set<Int>) {
        if (action == PadAction.FAST_FORWARD_HOLD) {
            activeHoldActions[action] = keys
        }
        onAction(action, true)
    }

    private fun findSingleKeyAction(keyCode: Int): PadAction? =
        effectiveHotkeys.entries.firstOrNull { (_, keys) ->
            keys.size == 1 && keys[0] == keyCode
        }?.key

    private fun findChordAction(leadKey: Int, secondKey: Int): PadAction? =
        effectiveHotkeys.entries.firstOrNull { (_, keys) ->
            keys.size == 2 && keys[0] == leadKey && keys[1] == secondKey
        }?.key

    private fun isChordLeadKey(keyCode: Int): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT || keyCode == KeyEvent.KEYCODE_BUTTON_START) {
            return true
        }
        return effectiveHotkeys.values.any { keys -> keys.size == 2 && keys[0] == keyCode }
    }

    private fun isSelectStartPair(k1: Int, k2: Int): Boolean =
        (k1 == KeyEvent.KEYCODE_BUTTON_SELECT && k2 == KeyEvent.KEYCODE_BUTTON_START) ||
            (k1 == KeyEvent.KEYCODE_BUTTON_START && k2 == KeyEvent.KEYCODE_BUTTON_SELECT)

    companion object {
        const val CHORD_WINDOW_MS = 150L
        const val SELECT_START_MAX_HOLD_MS = 400L

        private val DPAD_KEYS = setOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
        )

        /**
         * Resolves effective hotkeys for a system and pad, applying:
         * - System R2 rule (INPUT.md §5): PS1/PSP use SELECT + R2 for FAST_FORWARD_HOLD; 2D systems use R2.
         * - Extra-key defaults (INPUT.md §3.5 & §5): first extra key -> QUICK_SAVE, second -> QUICK_LOAD.
         * - GameSir safety rules 3.1 & 3.2: never bind held SELECT+START; never bind Home+D-pad.
         */
        fun resolveEffectiveHotkeys(
            system: SystemId,
            defaults: Map<PadAction, List<Int>> = DataStoreBindingStore.defaultHotkeys(),
            padOverrides: Map<PadAction, List<Int>> = emptyMap(),
            extraKeys: List<Int> = emptyList(),
        ): Map<PadAction, List<Int>> {
            val result = defaults.toMutableMap()

            // Systems that actively use R2 need SELECT + R2 for fast-forward hold
            if (system == SystemId.PSX || system == SystemId.PSP) {
                if (result[PadAction.FAST_FORWARD_HOLD] == listOf(KeyEvent.KEYCODE_BUTTON_R2)) {
                    result[PadAction.FAST_FORWARD_HOLD] = listOf(
                        KeyEvent.KEYCODE_BUTTON_SELECT,
                        KeyEvent.KEYCODE_BUTTON_R2,
                    )
                }
            }

            // Extra back-button defaults (first -> QUICK_SAVE, second -> QUICK_LOAD)
            if (extraKeys.isNotEmpty() && PadAction.QUICK_SAVE !in padOverrides) {
                result[PadAction.QUICK_SAVE] = listOf(extraKeys[0])
            }
            if (extraKeys.size >= 2 && PadAction.QUICK_LOAD !in padOverrides) {
                result[PadAction.QUICK_LOAD] = listOf(extraKeys[1])
            }

            // Merge per-pad overrides
            for ((action, keys) in padOverrides) {
                if (keys.isEmpty()) {
                    result.remove(action)
                } else {
                    result[action] = keys
                }
            }

            // Enforce GameSir rules 3.1 and 3.2
            val sanitized = mutableMapOf<PadAction, List<Int>>()
            for ((action, keys) in result) {
                if (isForbiddenBinding(keys)) continue
                sanitized[action] = keys
            }
            return sanitized
        }

        fun isForbiddenBinding(keys: List<Int>): Boolean {
            if (keys.size < 2) return false
            val set = keys.toSet()
            // Rule 3.2: never bind Home + D-pad (volume on GameSir in Android mode)
            if (KeyEvent.KEYCODE_BUTTON_MODE in set && set.any { it in DPAD_KEYS }) {
                return true
            }
            // Rule 3.1: never bind held SELECT + START (mode switch on GameSir); tap fallback is built-in
            if (set == setOf(KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_START)) {
                return true
            }
            return false
        }
    }
}
