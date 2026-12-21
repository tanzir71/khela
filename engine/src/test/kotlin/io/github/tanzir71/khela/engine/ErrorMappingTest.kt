// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import com.swordfish.libretrodroid.GLRetroView
import io.github.tanzir71.khela.contracts.SessionError
import org.junit.Assert.assertEquals
import org.junit.Test

class ErrorMappingTest {
    @Test
    fun mapsLibretroErrorCodes() {
        assertEquals(SessionError.CORE_LOAD, LibretroEmulationSession.mapLibretroError(GLRetroView.ERROR_LOAD_LIBRARY))
        assertEquals(SessionError.GAME_LOAD, LibretroEmulationSession.mapLibretroError(GLRetroView.ERROR_LOAD_GAME))
        assertEquals(SessionError.GL, LibretroEmulationSession.mapLibretroError(GLRetroView.ERROR_GL_NOT_COMPATIBLE))
        assertEquals(SessionError.SERIALIZATION, LibretroEmulationSession.mapLibretroError(GLRetroView.ERROR_SERIALIZATION))
        assertEquals(SessionError.UNKNOWN, LibretroEmulationSession.mapLibretroError(GLRetroView.ERROR_GENERIC))
    }
}
