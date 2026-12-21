// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import android.content.Context
import android.view.View
import com.swordfish.libretrodroid.ShaderConfig
import io.github.tanzir71.khela.contracts.EmulationSession
import io.github.tanzir71.khela.data.engine.EngineSurfaceFactory
import io.github.tanzir71.khela.data.engine.SessionControls
import io.github.tanzir71.khela.data.input.RumbleSignal
import io.github.tanzir71.khela.data.prefs.DisplayShader
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultEngineSurfaceFactory @Inject constructor() : EngineSurfaceFactory {
    override fun create(context: Context): View = KhelaEngineSurface(context)
}

@Singleton
class DefaultSessionControls @Inject constructor() : SessionControls {

    override suspend fun flushSram(session: EmulationSession) {
        (session as? LibretroEmulationSession)?.flushSram()
    }

    override fun setShader(session: EmulationSession, shader: DisplayShader) {
        val libretro = session as? LibretroEmulationSession ?: return
        val config = when (shader) {
            DisplayShader.SHARP -> ShaderConfig.Sharp
            DisplayShader.LCD -> ShaderConfig.LCD
            DisplayShader.CRT -> ShaderConfig.CRT
            DisplayShader.DEFAULT -> ShaderConfig.Default
        }
        libretro.setShader(config)
    }

    override fun reset(session: EmulationSession) {
        (session as? LibretroEmulationSession)?.resetCore()
    }

    override fun availableDisks(session: EmulationSession): Int =
        (session as? LibretroEmulationSession)?.availableDisks() ?: 1

    override fun currentDisk(session: EmulationSession): Int =
        (session as? LibretroEmulationSession)?.currentDisk() ?: 0

    override fun changeDisk(session: EmulationSession, index: Int) {
        (session as? LibretroEmulationSession)?.changeDisk(index)
    }

    override fun rumbleEvents(session: EmulationSession): Flow<RumbleSignal> {
        val libretro = session as? LibretroEmulationSession ?: return emptyFlow()
        return libretro.rumbleEvents.map { ev ->
            RumbleSignal(port = ev.port, weak = ev.strengthWeak, strong = ev.strengthStrong)
        }
    }
}
