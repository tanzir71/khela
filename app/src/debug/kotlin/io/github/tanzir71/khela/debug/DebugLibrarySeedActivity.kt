// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.debug

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.github.tanzir71.khela.MainActivity
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.db.GameDao
import io.github.tanzir71.khela.data.db.GameEntity
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * Debug-only helper activity for emulator smoke tests (M4.3 / M6.5):
 * seeds a local test ROM into Room and launches [MainActivity].
 */
@AndroidEntryPoint
class DebugLibrarySeedActivity : ComponentActivity() {

    @Inject lateinit var gameDao: GameDao
    @Inject lateinit var preferences: KhelaPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val romPath = intent.getStringExtra(EXTRA_ROM_PATH)
        val systemName = intent.getStringExtra(EXTRA_SYSTEM) ?: SystemId.NES.name
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "240p Test Suite"

        lifecycleScope.launch {
            if (!romPath.isNullOrBlank()) {
                val src = File(romPath)
                if (src.exists()) {
                    val copied = withContext(Dispatchers.IO) {
                        val destDir = File(filesDir, "debug-roms").apply { mkdirs() }
                        val dest = File(destDir, src.name)
                        src.copyTo(dest, overwrite = true)
                        dest
                    }
                    val now = System.currentTimeMillis()
                    val relPath = "debug/${copied.name}"
                    val existing = gameDao.findByPathAndSize(relPath, copied.length())
                    if (existing == null) {
                        val id = gameDao.insertGame(
                            GameEntity(
                                system = systemName,
                                title = title,
                                relativePath = relPath,
                                fileUri = Uri.fromFile(copied).toString(),
                                fileName = copied.name,
                                fileSize = copied.length(),
                                lastModified = copied.lastModified(),
                                crc32 = null,
                                serial = null,
                                region = "USA",
                                dbName = null,
                                dbMatch = false,
                                cachedCoverUri = null,
                                isFavourite = false,
                                lastPlayedAt = now,
                                playTimeSeconds = 0L,
                                isMissing = false,
                            ),
                        )
                        Log.i(TAG, "Seeded debug game id=$id path=${copied.absolutePath}")
                    } else {
                        Log.i(TAG, "Reusing existing debug game id=${existing.id}")
                    }
                }
            }
            preferences.setSetupComplete(true)
            startActivity(
                Intent(this@DebugLibrarySeedActivity, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                },
            )
            finish()
        }
    }

    companion object {
        const val TAG = "khela-smoke"
        const val EXTRA_ROM_PATH = "rom_path"
        const val EXTRA_SYSTEM = "system"
        const val EXTRA_TITLE = "title"
    }
}
