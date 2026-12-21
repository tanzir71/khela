// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

/**
 * Resume selection logic per SPEC §10:
 * "Resume = load AUTO_SLOT if newer than SRAM write."
 */
object ResumePolicy {
    fun shouldLoadAutoState(
        userRequestedResume: Boolean,
        autoStateTimestamp: Long?,
        sramTimestamp: Long?,
    ): Boolean {
        if (!userRequestedResume) return false
        if (autoStateTimestamp == null) return false
        if (sramTimestamp == null) return true
        return autoStateTimestamp >= sramTimestamp
    }
}
