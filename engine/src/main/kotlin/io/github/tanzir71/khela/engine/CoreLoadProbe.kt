// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import android.content.Context
import androidx.lifecycle.LifecycleOwner
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.LibretroDroid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

data class CoreProbeResult(
    val ok: Boolean,
    val variablesCount: Int,
    val errorDetail: String? = null,
)

/**
 * Probes a libretro core shared library by invoking LibretroDroid's create/destroy lifecycle
 * (dlopen + retro_get_system_info + retro_init) without requiring a ROM.
 */
object CoreLoadProbe {
    suspend fun probe(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        scope: CoroutineScope,
        corePath: String,
        systemDirectory: String,
        savesDirectory: String,
    ): CoreProbeResult {
        val file = File(corePath)
        if (!file.exists()) {
            return CoreProbeResult(ok = false, variablesCount = 0, errorDetail = "missing_file:$corePath")
        }
        val errCode = AtomicInteger(Int.MIN_VALUE)
        return try {
            val data = GLRetroViewData(context).apply {
                coreFilePath = corePath
                this.systemDirectory = systemDirectory
                this.savesDirectory = savesDirectory
            }
            val view = GLRetroView(context, data)
            val errJob = scope.launch {
                view.getGLRetroErrors().collect { code ->
                    errCode.compareAndSet(Int.MIN_VALUE, code)
                }
            }
            view.onCreate(lifecycleOwner)
            delay(50)
            val varsCount = runCatching { LibretroDroid.getVariables()?.size ?: 0 }.getOrDefault(-1)
            view.onDestroy()
            errJob.cancel()

            val err = errCode.get()
            if (err == Int.MIN_VALUE) {
                CoreProbeResult(ok = true, variablesCount = varsCount)
            } else {
                CoreProbeResult(ok = false, variablesCount = varsCount, errorDetail = "libretro_error:$err")
            }
        } catch (t: Throwable) {
            CoreProbeResult(
                ok = false,
                variablesCount = 0,
                errorDetail = "${t.javaClass.simpleName}:${t.message}",
            )
        }
    }
}
