// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import io.github.tanzir71.khela.contracts.GlyphSet
import org.junit.Assert.assertEquals
import org.junit.Test

class GlyphLegendTest {
    @Test
    fun legendGlyphsMatchActiveGlyphSet() {
        assertEquals("A", glyphTextFor(GlyphSet.XBOX, LegendButton.CONFIRM))
        assertEquals("B", glyphTextFor(GlyphSet.XBOX, LegendButton.BACK))
        assertEquals("LB", glyphTextFor(GlyphSet.XBOX, LegendButton.SHOULDER_L))

        assertEquals("B", glyphTextFor(GlyphSet.NINTENDO, LegendButton.CONFIRM))
        assertEquals("A", glyphTextFor(GlyphSet.NINTENDO, LegendButton.BACK))
        assertEquals("L", glyphTextFor(GlyphSet.NINTENDO, LegendButton.SHOULDER_L))

        assertEquals("✕", glyphTextFor(GlyphSet.PLAYSTATION, LegendButton.CONFIRM))
        assertEquals("○", glyphTextFor(GlyphSet.PLAYSTATION, LegendButton.BACK))
        assertEquals("L1", glyphTextFor(GlyphSet.PLAYSTATION, LegendButton.SHOULDER_L))
        assertEquals("≡", glyphTextFor(GlyphSet.PLAYSTATION, LegendButton.MENU))
    }
}
