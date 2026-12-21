// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.debug

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.github.tanzir71.khela.contracts.BiosRepository
import io.github.tanzir71.khela.contracts.CoreRegistry
import io.github.tanzir71.khela.engine.CoreLoadProbe
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * Debug-only activity that probes every shipped libretro core via [CoreLoadProbe]
 * (dlopen + retro_get_system_info + retro_init) and logs results under tag `khela-core-probe`.
 *
 * Launch via:
 *   adb shell am start -n io.github.tanzir71.khela.debug/io.github.tanzir71.khela.debug.CoreProbeActivity
 */
@AndroidEntryPoint
class CoreProbeActivity : ComponentActivity() {

    @Inject
    lateinit var coreRegistry: CoreRegistry

    @Inject
    lateinit var biosRepository: BiosRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val requestedId = intent.getStringExtra(EXTRA_CORE_ID)
        val cores = if (requestedId.isNullOrBlank()) {
            coreRegistry.all()
        } else {
            coreRegistry.all().filter { it.id == requestedId }
        }
        val scratchSaves = File(filesDir, "probe-saves").apply { mkdirs() }
        val systemDir = biosRepository.systemDirectory

        lifecycleScope.launch {
            var passed = 0
            var failed = 0

            for (core in cores) {
                val path = coreRegistry.corePath(core)
                val result = CoreLoadProbe.probe(
                    context = this@CoreProbeActivity,
                    lifecycleOwner = this@CoreProbeActivity,
                    scope = lifecycleScope,
                    corePath = path,
                    systemDirectory = systemDir,
                    savesDirectory = scratchSaves.absolutePath,
                )
                if (result.ok) {
                    Log.i(TAG, "CORE_PROBE PASS id=${core.id} so=${core.soFileName} vars=${result.variablesCount}")
                    passed++
                } else {
                    Log.e(
                        TAG,
                        "CORE_PROBE FAIL id=${core.id} so=${core.soFileName} detail=${result.errorDetail} vars=${result.variablesCount}",
                    )
                    failed++
                }
            }

            Log.i(TAG, "CORE_PROBE_SUMMARY passed=$passed failed=$failed total=${cores.size}")
            finish()
        }
    }

    companion object {
        private const val TAG = "khela-core-probe"
        const val EXTRA_CORE_ID = "core_id"
    }
}
