// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumePolicyTest {
    @Test
    fun loadsAutoStateOnlyWhenRequestedAndNewerThanSram() {
        assertFalse(ResumePolicy.shouldLoadAutoState(false, 2000L, 1000L))
        assertFalse(ResumePolicy.shouldLoadAutoState(true, null, 1000L))
        assertTrue(ResumePolicy.shouldLoadAutoState(true, 2000L, null))
        assertTrue(ResumePolicy.shouldLoadAutoState(true, 2000L, 1000L))
        assertTrue(ResumePolicy.shouldLoadAutoState(true, 2000L, 2000L))
        assertFalse(ResumePolicy.shouldLoadAutoState(true, 1000L, 2000L))
    }
}
