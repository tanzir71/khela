// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class DesignTokensTest {
    @Test
    fun tokensMatchSpec() {
        assertEquals(0xFF9EF0CBUL, KhelaColors.Accent.value shr 32)
        assertEquals(0xFF050506UL, KhelaColors.BgBase.value shr 32)
        assertEquals(1.04f, KhelaSize.focusScale, 0.0001f)
    }
}
