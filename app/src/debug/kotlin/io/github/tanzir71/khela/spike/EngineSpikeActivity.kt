// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.spike

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import io.github.tanzir71.khela.contracts.CoreInfo
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.saves.FileSaveStore
import io.github.tanzir71.khela.engine.KhelaEngineSurface
import io.github.tanzir71.khela.engine.LibretroEmulationSession
import io.github.tanzir71.khela.engine.LibretroSessionLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Debug-only activity for M1 engine spike smoke tests.
 * Launch via:
 *   adb shell am start -n io.github.tanzir71.khela.debug/io.github.tanzir71.khela.spike.EngineSpikeActivity \
 *       --es rom_path /data/local/tmp/240pee.nes --es core_id fceumm
 *
 * Debug broadcasts:
 *   io.github.tanzir71.khela.spike.SAVE_SLOT (--ei slot 1)
 *   io.github.tanzir71.khela.spike.LOAD_SLOT (--ei slot 1)
 *   io.github.tanzir71.khela.spike.SET_SPEED (--ei speed 3)
 *   io.github.tanzir71.khela.spike.PRESS_KEY (--ei keycode 97)
 */
class EngineSpikeActivity : ComponentActivity() {

    private lateinit var surface: KhelaEngineSurface
    private lateinit var saveStore: FileSaveStore
    private var session: LibretroEmulationSession? = null

    private val spikeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val active = session ?: return
            when (intent?.action) {
                ACTION_SAVE_SLOT -> {
                    val slot = intent.getIntExtra("slot", 1)
                    lifecycleScope.launch {
                        val info = active.saveState(slot)
                        Log.i(TAG, "SAVE_SLOT done slot=${info.slot} savedAt=${info.savedAt}")
                    }
                }
                ACTION_LOAD_SLOT -> {
                    val slot = intent.getIntExtra("slot", 1)
                    lifecycleScope.launch {
                        val ok = active.loadState(slot)
                        Log.i(TAG, "LOAD_SLOT done slot=$slot ok=$ok")
                    }
                }
                ACTION_SET_SPEED -> {
                    val speed = intent.getIntExtra("speed", 1)
                    active.setSpeed(speed)
                    Log.i(TAG, "SET_SPEED speed=$speed")
                }
                ACTION_PRESS_KEY -> {
                    val keyCode = intent.getIntExtra("keycode", KeyEvent.KEYCODE_BUTTON_B)
                    lifecycleScope.launch {
                        active.input.key(0, keyCode, true)
                        kotlinx.coroutines.delay(120)
                        active.input.key(0, keyCode, false)
                        Log.i(TAG, "PRESS_KEY keyCode=$keyCode")
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        saveStore = FileSaveStore(applicationContext)

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }
        surface = KhelaEngineSurface(this)
        root.addView(
            surface,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        setContentView(root)

        val filter = IntentFilter().apply {
            addAction(ACTION_SAVE_SLOT)
            addAction(ACTION_LOAD_SLOT)
            addAction(ACTION_SET_SPEED)
            addAction(ACTION_PRESS_KEY)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(spikeReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(spikeReceiver, filter)
        }

        val romPath = intent.getStringExtra(EXTRA_ROM_PATH) ?: "/data/local/tmp/240pee.nes"
        val coreId = intent.getStringExtra(EXTRA_CORE_ID) ?: "fceumm"
        val resume = intent.getBooleanExtra(EXTRA_RESUME, false)
        val soFileName = "lib${coreId}_libretro_android.so"
        val system = when (coreId) {
            "mgba" -> SystemId.GBA
            "gambatte" -> SystemId.GB
            "snes9x" -> SystemId.SNES
            else -> SystemId.NES
        }

        val launcher = LibretroSessionLauncher(this)
        val corePath = launcher.resolveCorePath(soFileName)

        lifecycleScope.launch {
            val romFile = File(romPath)
            val romBytes = withContext(Dispatchers.IO) {
                if (romFile.exists()) romFile.readBytes() else ByteArray(0)
            }
            if (romBytes.isEmpty()) {
                Log.e(TAG, "ROM not found or empty at $romPath")
                return@launch
            }
            val game = Game(
                id = GameId(1L),
                system = system,
                title = romFile.nameWithoutExtension,
                fileUri = romFile.toURI().toString(),
                fileName = romFile.name,
                crc32 = null,
                serial = null,
                region = null,
                coverUri = null,
                isFavourite = false,
                lastPlayedAt = null,
                playTimeSeconds = 0L,
                isMissing = false,
            )
            val core = CoreInfo(
                id = coreId,
                displayName = coreId,
                systems = setOf(system),
                soFileName = soFileName,
                spdxLicense = "GPL-2.0-only",
                nonCommercial = false,
                sourceUrl = "https://github.com/libretro/libretro-fceumm",
                sourceCommit = null,
                buildDate = "2026-12-21",
            )
            Log.i(TAG, "Launching spike core=$corePath rom=${romFile.name} bytes=${romBytes.size} resume=$resume")
            session = launcher.openFromBytes(
                game = game,
                core = core,
                corePath = corePath,
                romBytes = romBytes,
                surface = surface,
                lifecycleOwner = this@EngineSpikeActivity,
                saveStore = saveStore,
                resume = resume,
            )
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (forwardKey(keyCode, pressed = true)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (forwardKey(keyCode, pressed = false)) return true
        return super.onKeyUp(keyCode, event)
    }

    private fun forwardKey(keyCode: Int, pressed: Boolean): Boolean {
        val active = session ?: return false
        val mapped = when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_START,
            KeyEvent.KEYCODE_BUTTON_SELECT,
            -> keyCode
            KeyEvent.KEYCODE_ENTER -> KeyEvent.KEYCODE_BUTTON_START
            KeyEvent.KEYCODE_Z -> KeyEvent.KEYCODE_BUTTON_B
            KeyEvent.KEYCODE_X -> KeyEvent.KEYCODE_BUTTON_A
            else -> return false
        }
        active.input.key(0, mapped, pressed)
        return true
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(spikeReceiver) }
        val active = session
        session = null
        if (active != null) {
            lifecycleScope.launch { active.close(saveAuto = true) }
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "khela-spike"
        const val EXTRA_ROM_PATH = "rom_path"
        const val EXTRA_CORE_ID = "core_id"
        const val EXTRA_RESUME = "resume"
        const val ACTION_SAVE_SLOT = "io.github.tanzir71.khela.spike.SAVE_SLOT"
        const val ACTION_LOAD_SLOT = "io.github.tanzir71.khela.spike.LOAD_SLOT"
        const val ACTION_SET_SPEED = "io.github.tanzir71.khela.spike.SET_SPEED"
        const val ACTION_PRESS_KEY = "io.github.tanzir71.khela.spike.PRESS_KEY"
    }
}
