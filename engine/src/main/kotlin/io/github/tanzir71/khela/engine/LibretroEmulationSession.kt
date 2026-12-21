// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.RumbleEvent
import com.swordfish.libretrodroid.ShaderConfig
import io.github.tanzir71.khela.contracts.AUTO_SLOT
import io.github.tanzir71.khela.contracts.CoreInfo
import io.github.tanzir71.khela.contracts.EmulationSession
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.InputSink
import io.github.tanzir71.khela.contracts.SaveStore
import io.github.tanzir71.khela.contracts.SessionError
import io.github.tanzir71.khela.contracts.SessionState
import io.github.tanzir71.khela.contracts.SlotInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * [EmulationSession] backed by LibretroDroid's [GLRetroView].
 */
class LibretroEmulationSession(
    override val game: Game,
    override val core: CoreInfo,
    private val surface: KhelaEngineSurface,
    private val retroView: GLRetroView,
    private val saveStore: SaveStore?,
    private val pendingAutoState: ByteArray? = null,
) : EmulationSession {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val closed = AtomicBoolean(false)
    private val autoRestored = AtomicBoolean(false)
    private val framesInWindow = AtomicInteger(0)

    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    override val state: StateFlow<SessionState> = _state.asStateFlow()

    private val _fps = MutableStateFlow(0f)
    override val fps: StateFlow<Float> = _fps.asStateFlow()

    override val input: InputSink = LibretroInputSink {
        if (closed.get()) null else retroView
    }

    val rumbleEvents: Flow<RumbleEvent>
        get() = retroView.getRumbleEvents()

    init {
        observeEvents()
        observeErrors()
    }

    private fun observeEvents() {
        var windowStartNs = System.nanoTime()
        scope.launch {
            retroView.getGLRetroEvents().collect { event ->
                if (closed.get()) return@collect
                when (event) {
                    is GLRetroView.GLRetroEvents.SurfaceCreated -> {
                        if (BuildConfig.DEBUG) Log.i(ENGINE_TAG, "GLRetroEvents.SurfaceCreated")
                        if (_state.value is SessionState.Loading) {
                            _state.value = SessionState.Running
                        }
                    }
                    is GLRetroView.GLRetroEvents.FrameRendered -> {
                        if (_state.value is SessionState.Loading) {
                            if (BuildConfig.DEBUG) Log.i(ENGINE_TAG, "GLRetroEvents.FrameRendered (first frame)")
                            _state.value = SessionState.Running
                        }
                        if (pendingAutoState != null && autoRestored.compareAndSet(false, true)) {
                            launch(Dispatchers.IO) {
                                runCatching { retroView.unserializeState(pendingAutoState) }
                            }
                        }
                        val count = framesInWindow.incrementAndGet()
                        val nowNs = System.nanoTime()
                        val elapsedNs = nowNs - windowStartNs
                        if (elapsedNs >= 1_000_000_000L) {
                            val measuredFps = count * 1_000_000_000f / elapsedNs.toFloat()
                            _fps.value = measuredFps
                            framesInWindow.set(0)
                            windowStartNs = nowNs
                            if (BuildConfig.DEBUG) {
                                Log.i(FPS_TAG, "fps=%.1f core=%s game=%s".format(measuredFps, core.id, game.fileName))
                            }
                        }
                    }
                }
            }
        }
    }

    private fun observeErrors() {
        scope.launch {
            retroView.getGLRetroErrors().collect { code ->
                val mapped = mapLibretroError(code)
                Log.e(ENGINE_TAG, "LibretroDroid error code=$code mapped=$mapped core=${core.id}")
                _state.value = SessionState.Error(mapped, "LibretroDroid error code $code")
            }
        }
    }

    override fun pause() {
        if (closed.get()) return
        if (_state.value == SessionState.Running) {
            _state.value = SessionState.Paused
        }
        runOnMain {
            retroView.audioEnabled = false
            retroView.onPause()
        }
    }

    override fun resume() {
        if (closed.get()) return
        if (_state.value == SessionState.Paused) {
            _state.value = SessionState.Running
        }
        runOnMain {
            retroView.onResume()
            retroView.audioEnabled = true
        }
    }

    override fun setSpeed(multiplier: Int) {
        if (closed.get()) return
        val clamped = multiplier.coerceIn(1, 4)
        runOnMain {
            retroView.frameSpeed = clamped
        }
    }

    fun setShader(config: ShaderConfig) {
        if (closed.get()) return
        runOnMain {
            retroView.shader = config
        }
    }

    fun resetCore() {
        if (closed.get()) return
        scope.launch(Dispatchers.IO) {
            runCatching { retroView.reset() }
        }
    }

    fun availableDisks(): Int = runCatching { retroView.getAvailableDisks() }.getOrDefault(1)

    fun currentDisk(): Int = runCatching { retroView.getCurrentDisk() }.getOrDefault(0)

    fun changeDisk(index: Int) {
        if (closed.get()) return
        scope.launch(Dispatchers.IO) {
            runCatching { retroView.changeDisk(index) }
        }
    }

    override suspend fun saveState(slot: Int): SlotInfo {
        check(!closed.get()) { "Cannot save state on a closed session" }
        val wasPaused = _state.value == SessionState.Paused
        if (wasPaused) {
            withContext(Dispatchers.Main) { retroView.onResume() }
        }
        val thumb = surface.captureFramePng(maxWidth = 320)
        val stateBytes = withContext(Dispatchers.IO) {
            retroView.serializeState(useEmulationThread = true)
        }
        if (wasPaused) {
            withContext(Dispatchers.Main) { retroView.onPause() }
        }
        val savedAt = System.currentTimeMillis()
        saveStore?.writeState(game, slot, stateBytes, thumb)
        return SlotInfo(slot = slot, savedAt = savedAt, thumbnailUri = null)
    }

    override suspend fun loadState(slot: Int): Boolean {
        if (closed.get()) return false
        val bytes = saveStore?.readState(game, slot) ?: return false
        return loadStateBytes(bytes)
    }

    /** Internal helper for tests/spike when loading raw bytes directly. */
    suspend fun loadStateBytes(bytes: ByteArray): Boolean {
        if (closed.get() || bytes.isEmpty()) return false
        val wasPaused = _state.value == SessionState.Paused
        if (wasPaused) {
            withContext(Dispatchers.Main) { retroView.onResume() }
        }
        val ok = withContext(Dispatchers.IO) {
            retroView.unserializeState(bytes, useEmulationThread = true)
        }
        if (wasPaused) {
            withContext(Dispatchers.Main) { retroView.onPause() }
        }
        return ok
    }

    suspend fun flushSram() {
        if (closed.get()) return
        val store = saveStore ?: return
        val wasPaused = _state.value == SessionState.Paused
        if (wasPaused) {
            withContext(Dispatchers.Main) { retroView.onResume() }
        }
        val sram = withContext(Dispatchers.IO) {
            runCatching { retroView.serializeSRAM(useEmulationThread = true) }.getOrNull()
        }
        if (wasPaused) {
            withContext(Dispatchers.Main) { retroView.onPause() }
        }
        if (sram != null && sram.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                store.writeSram(game, sram)
            }
        }
    }

    override suspend fun screenshot(): String {
        val png = surface.captureFramePng(maxWidth = 0)
            ?: throw IllegalStateException("Unable to capture frame from surface")
        val screenshotsDir = java.io.File(surface.context.filesDir, "screenshots/${game.system.folder}")
        screenshotsDir.mkdirs()
        val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val baseName = game.fileName.substringBeforeLast('.')
        val outFile = java.io.File(screenshotsDir, "$baseName-$stamp.png")
        withContext(Dispatchers.IO) {
            outFile.writeBytes(png)
        }
        return android.net.Uri.fromFile(outFile).toString()
    }

    override suspend fun close(saveAuto: Boolean) {
        if (!closed.compareAndSet(false, true)) return
        val isRunningOrPaused = _state.value == SessionState.Running || _state.value == SessionState.Paused
        val store = saveStore
        if (isRunningOrPaused && store != null) {
            val wasPaused = _state.value == SessionState.Paused
            if (wasPaused) {
                withContext(Dispatchers.Main) { retroView.onResume() }
            }
            runCatching {
                val sram = withContext(Dispatchers.IO) {
                    retroView.serializeSRAM(useEmulationThread = true)
                }
                if (sram.isNotEmpty()) {
                    withContext(Dispatchers.IO) { store.writeSram(game, sram) }
                }
            }
            if (saveAuto) {
                runCatching {
                    val thumb = surface.captureFramePng(maxWidth = 320)
                    val autoBytes = withContext(Dispatchers.IO) {
                        retroView.serializeState(useEmulationThread = true)
                    }
                    if (autoBytes.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            store.writeState(game, AUTO_SLOT, autoBytes, thumb)
                        }
                    }
                }
            }
        }
        withContext(Dispatchers.Main) {
            retroView.audioEnabled = false
            retroView.onPause()
            surface.detachRetroView()
        }
        _state.value = SessionState.Closed
        scope.cancel()
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    companion object {
        const val FPS_TAG = "khela-fps"
        const val ENGINE_TAG = "khela-engine"

        fun mapLibretroError(code: Int): SessionError = when (code) {
            GLRetroView.ERROR_LOAD_LIBRARY -> SessionError.CORE_LOAD
            GLRetroView.ERROR_LOAD_GAME -> SessionError.GAME_LOAD
            GLRetroView.ERROR_GL_NOT_COMPATIBLE -> SessionError.GL
            GLRetroView.ERROR_SERIALIZATION -> SessionError.SERIALIZATION
            else -> SessionError.UNKNOWN
        }
    }
}
