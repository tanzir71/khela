// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.BatteryManager
import android.os.Build

object ShellModeResolver {

    private val handheldMarkers = listOf(
        "retroid", "ayn", "odin", "thor", "anbernic", "gpd", "ayaneo", "powkiddy", "trimui",
    )

    fun isConsoleShell(
        isLandscape: Boolean,
        externalPadConnected: Boolean,
        isTv: Boolean,
        isHandheld: Boolean,
    ): Boolean = isLandscape || externalPadConnected || isTv || isHandheld

    fun isTvDevice(context: Context): Boolean {
        val pm = context.packageManager
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
        return pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            uiMode == Configuration.UI_MODE_TYPE_TELEVISION
    }

    fun isHandheldDevice(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        model: String = Build.MODEL.orEmpty(),
        device: String = Build.DEVICE.orEmpty(),
    ): Boolean {
        val combined = "$manufacturer $model $device".lowercase()
        return handheldMarkers.any { combined.contains(it) }
    }

    fun readBatteryPercent(context: Context): Int {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return 100
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        return if (level >= 0 && scale > 0) ((level * 100) / scale).coerceIn(0, 100) else 100
    }
}
