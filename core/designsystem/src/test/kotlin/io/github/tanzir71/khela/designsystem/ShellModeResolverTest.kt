// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShellModeResolverTest {
    @Test
    fun switchesBetweenPortraitAndConsoleShellPerSpec() {
        assertFalse(ShellModeResolver.isConsoleShell(isLandscape = false, externalPadConnected = false, isTv = false, isHandheld = false))
        assertTrue(ShellModeResolver.isConsoleShell(isLandscape = true, externalPadConnected = false, isTv = false, isHandheld = false))
        assertTrue(ShellModeResolver.isConsoleShell(isLandscape = false, externalPadConnected = true, isTv = false, isHandheld = false))
        assertTrue(ShellModeResolver.isConsoleShell(isLandscape = false, externalPadConnected = false, isTv = true, isHandheld = false))
        assertTrue(ShellModeResolver.isConsoleShell(isLandscape = false, externalPadConnected = false, isTv = false, isHandheld = true))
    }

    @Test
    fun detectsKnownGamingHandhelds() {
        assertTrue(ShellModeResolver.isHandheldDevice("Retroid", "Pocket 5", "rp5"))
        assertTrue(ShellModeResolver.isHandheldDevice("AYN", "Odin 2", "odin2"))
        assertFalse(ShellModeResolver.isHandheldDevice("Google", "Pixel 9", "tokay"))
    }
}
