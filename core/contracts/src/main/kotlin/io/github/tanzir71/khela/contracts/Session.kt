// FROZEN CONTRACT. Copy into :core:contracts unchanged.
package io.github.tanzir71.khela.contracts

import kotlinx.coroutines.flow.StateFlow

sealed interface SessionState {
    data object Loading : SessionState
    data object Running : SessionState
    data object Paused : SessionState
    data class Error(val kind: SessionError, val detail: String?) : SessionState
    data object Closed : SessionState
}

enum class SessionError { CORE_LOAD, GAME_LOAD, GL, BIOS_MISSING, SERIALIZATION, UNKNOWN }

enum class AxisSource { DPAD, LEFT_STICK, RIGHT_STICK }

/** Everything that feeds input into the running core: gamepads (PadManager) and the touch overlay. */
interface InputSink {
    /** keyCode = Android KeyEvent code already translated by BindingStore. port 0..3. */
    fun key(port: Int, keyCode: Int, pressed: Boolean)
    fun axis(port: Int, source: AxisSource, x: Float, y: Float)
}

/** Marker for the view that hosts the engine (wraps LibretroDroid's GLRetroView in :engine). */
interface EngineSurface

interface EmulationSession {
    val game: Game
    val core: CoreInfo
    val state: StateFlow<SessionState>
    /** Rolling average over 1 s. Logged to logcat tag "khela-fps" for the M1 gate. */
    val fps: StateFlow<Float>
    val input: InputSink
    fun pause()
    fun resume()
    /** Fast-forward multiplier 1..4. Allowed in RetroAchievements hardcore. */
    fun setSpeed(multiplier: Int)
    suspend fun saveState(slot: Int): SlotInfo
    /** Returns false if the slot is empty. Must be disabled in hardcore mode (v1.x). */
    suspend fun loadState(slot: Int): Boolean
    /** PNG into the save root's screenshots folder; returns its URI. */
    suspend fun screenshot(): String
    /** Writes SRAM and, if saveAuto, the AUTO_SLOT state + thumbnail. Called on back, pause-to-exit and onStop. */
    suspend fun close(saveAuto: Boolean = true)
}

interface SessionFactory {
    /** Loads BIOS dir, SRAM and (if resume) AUTO_SLOT. */
    suspend fun open(gameId: GameId, surface: EngineSurface, resume: Boolean): EmulationSession
}
