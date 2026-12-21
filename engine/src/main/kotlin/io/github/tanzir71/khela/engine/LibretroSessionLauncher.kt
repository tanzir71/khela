// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import android.content.Context
import androidx.lifecycle.LifecycleOwner
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.ShaderConfig
import com.swordfish.libretrodroid.Variable
import io.github.tanzir71.khela.contracts.AUTO_SLOT
import io.github.tanzir71.khela.contracts.CoreInfo
import io.github.tanzir71.khela.contracts.EngineSurface
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.SaveStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Builds and attaches a [LibretroEmulationSession] from a core and game payload (bytes or path).
 */
class LibretroSessionLauncher(
    private val context: Context,
) {
    suspend fun openFromBytes(
        game: Game,
        core: CoreInfo,
        corePath: String,
        romBytes: ByteArray,
        surface: EngineSurface,
        lifecycleOwner: LifecycleOwner,
        systemDirectory: String = defaultSystemDir(),
        variables: Map<String, String> = emptyMap(),
        shader: ShaderConfig = ShaderConfig.Sharp,
        saveStore: SaveStore? = null,
        resume: Boolean = false,
        preferLowLatencyAudio: Boolean = true,
    ): LibretroEmulationSession {
        // LibretroDroid's loadGameFromBytes passes game_info.path = nullptr and fails on cores
        // that require need_fullpath=true or inspect the file extension (e.g. fceumm).
        // Staging bytes into cacheDir/run/<gameId>/<fileName> gives LibretroDroid both path and data.
        val stagedFile = withContext(Dispatchers.IO) {
            val runDir = File(context.cacheDir, "run/${game.id.value}").apply { mkdirs() }
            val safeName = game.fileName.substringAfterLast('/').substringAfterLast('\\')
                .ifBlank { "rom.bin" }
            val target = File(runDir, safeName)
            target.writeBytes(romBytes)
            target
        }

        return openFromPath(
            game = game,
            core = core,
            corePath = corePath,
            gameFilePath = stagedFile.absolutePath,
            surface = surface,
            lifecycleOwner = lifecycleOwner,
            systemDirectory = systemDirectory,
            variables = variables,
            shader = shader,
            saveStore = saveStore,
            resume = resume,
            preferLowLatencyAudio = preferLowLatencyAudio,
        )
    }

    suspend fun openFromPath(
        game: Game,
        core: CoreInfo,
        corePath: String,
        gameFilePath: String,
        surface: EngineSurface,
        lifecycleOwner: LifecycleOwner,
        systemDirectory: String = defaultSystemDir(),
        variables: Map<String, String> = emptyMap(),
        shader: ShaderConfig = ShaderConfig.Sharp,
        saveStore: SaveStore? = null,
        resume: Boolean = false,
        preferLowLatencyAudio: Boolean = true,
    ): LibretroEmulationSession {
        require(surface is KhelaEngineSurface) {
            "Expected KhelaEngineSurface, got ${surface::class.java.name}"
        }
        val scratchSavesDir = File(context.filesDir, "engine-scratch-saves").apply { mkdirs() }
        File(systemDirectory).mkdirs()

        val initialSram = saveStore?.let { store ->
            withContext(Dispatchers.IO) { store.readSram(game) }
        }
        val autoState = if (resume && saveStore != null) {
            withContext(Dispatchers.IO) { saveStore.readState(game, AUTO_SLOT) }
        } else {
            null
        }

        val retroView = withContext(Dispatchers.Main) {
            val data = GLRetroViewData(context).apply {
                this.coreFilePath = corePath
                this.gameFilePath = gameFilePath
                this.systemDirectory = systemDirectory
                this.savesDirectory = scratchSavesDir.absolutePath
                this.variables = variables.map { (k, v) -> Variable(k, v) }.toTypedArray()
                this.saveRAMState = initialSram
                this.shader = shader
                this.rumbleEventsEnabled = true
                this.preferLowLatencyAudio = preferLowLatencyAudio
            }
            surface.attachRetroView(data, lifecycleOwner)
        }

        return LibretroEmulationSession(
            game = game,
            core = core,
            surface = surface,
            retroView = retroView,
            saveStore = saveStore,
            pendingAutoState = autoState,
        )
    }

    fun resolveCorePath(soFileName: String): String =
        File(context.applicationInfo.nativeLibraryDir, soFileName).absolutePath

    private fun defaultSystemDir(): String =
        File(context.filesDir, "system").apply { mkdirs() }.absolutePath
}
