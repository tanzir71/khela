// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.input

import io.github.tanzir71.khela.contracts.InputSink
import io.github.tanzir71.khela.contracts.PadAction
import io.github.tanzir71.khela.contracts.SystemId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Active gameplay input target registered by `:feature:game` and dispatched to by `:feature:input`
 * via `MainActivity`, keeping feature modules decoupled per SPEC §4.
 */
interface GameInputTarget {
    val system: SystemId
    val isSidebarOpen: Boolean
    val inputSink: InputSink?
    fun onPadAction(action: PadAction, pressed: Boolean)
    fun onFirstConnectionKeyCheck(deviceId: Int, descriptor: String, keyCode: Int): Boolean
}

@Singleton
class ActiveInputTargetRegistry @Inject constructor() {
    private val _activeTarget = MutableStateFlow<GameInputTarget?>(null)
    val activeTarget: StateFlow<GameInputTarget?> = _activeTarget.asStateFlow()

    fun register(target: GameInputTarget) {
        _activeTarget.value = target
    }

    fun unregister(target: GameInputTarget) {
        if (_activeTarget.value === target) {
            _activeTarget.value = null
        }
    }
}

data class RumbleSignal(
    val port: Int,
    val weak: Float,
    val strong: Float,
)

interface PadRumbleSink {
    fun rumble(port: Int, weak: Float, strong: Float)
}
