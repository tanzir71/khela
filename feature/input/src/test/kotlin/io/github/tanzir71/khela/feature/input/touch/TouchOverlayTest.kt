// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input.touch

import androidx.compose.ui.geometry.Offset
import io.github.tanzir71.khela.feature.input.DpadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchOverlayTest {

    @Test
    fun overlayVisibilityRespectsExternalPadConnectedAndHideWithPad() {
        assertTrue(TouchElementSpec.shouldShowTouchOverlay(externalPadConnected = false, hideWithPad = true))
        assertTrue(TouchElementSpec.shouldShowTouchOverlay(externalPadConnected = false, hideWithPad = false))
        assertTrue(TouchElementSpec.shouldShowTouchOverlay(externalPadConnected = true, hideWithPad = false))
        assertFalse(TouchElementSpec.shouldShowTouchOverlay(externalPadConnected = true, hideWithPad = true))
    }

    @Test
    fun dpadGeometryHandlesDeadzoneAndEightWayDiagonals() {
        val center = Offset(100f, 100f)
        val radius = 66f
        assertEquals(DpadState(), computeDpadState(center, radius, Offset(105f, 102f)))
        assertEquals(DpadState(right = true), computeDpadState(center, radius, Offset(160f, 100f)))
        assertEquals(DpadState(up = true, right = true), computeDpadState(center, radius, Offset(145f, 55f)))
        assertEquals(DpadState(down = true, left = true), computeDpadState(center, radius, Offset(55f, 145f)))
    }
}
