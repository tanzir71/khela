// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.engine

import android.content.Context
import android.view.View
import io.github.tanzir71.khela.contracts.EmulationSession
import io.github.tanzir71.khela.data.input.RumbleSignal
import io.github.tanzir71.khela.data.prefs.DisplayShader
import kotlinx.coroutines.flow.Flow

/**
 * Creates a platform [View] that also implements [io.github.tanzir71.khela.contracts.EngineSurface].
 * Keeps `:feature:game` decoupled from `:engine` while preserving frozen `:core:contracts`.
 */
interface EngineSurfaceFactory {
    fun create(context: Context): View
}

/**
 * Runtime session helpers beyond the frozen [EmulationSession] contract
 * (shader switching, periodic SRAM flush, core reset, multi-disc switching, rumble stream).
 */
interface SessionControls {
    suspend fun flushSram(session: EmulationSession)
    fun setShader(session: EmulationSession, shader: DisplayShader)
    fun reset(session: EmulationSession)
    fun availableDisks(session: EmulationSession): Int
    fun currentDisk(session: EmulationSession): Int
    fun changeDisk(session: EmulationSession, index: Int)
    fun rumbleEvents(session: EmulationSession): Flow<RumbleSignal>
}
