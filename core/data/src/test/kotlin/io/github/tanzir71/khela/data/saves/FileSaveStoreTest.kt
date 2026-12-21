// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.saves

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import io.github.tanzir71.khela.contracts.AUTO_SLOT
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.SystemId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class FileSaveStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sampleGame(
        system: SystemId = SystemId.NES,
        fileName: String = "240pee.nes",
    ) = Game(
        id = GameId(1L),
        system = system,
        title = "240p Test Suite",
        fileUri = "content://test/$fileName",
        fileName = fileName,
        crc32 = null,
        serial = null,
        region = null,
        coverUri = null,
        isFavourite = false,
        lastPlayedAt = null,
        playTimeSeconds = 0L,
        isMissing = false,
    )

    @Test
    fun pathsMatchPublicPlainFileLayout() {
        assertEquals(
            "saves/snes/Super Mario World (USA).srm",
            SavePaths.sramRelativePath(SystemId.SNES, "Super Mario World (USA).sfc"),
        )
        assertEquals(
            "states/nes/240pee.0.state",
            SavePaths.stateRelativePath(SystemId.NES, "240pee.nes", AUTO_SLOT),
        )
        assertEquals(
            "states/nes/240pee.1.png",
            SavePaths.thumbnailRelativePath(SystemId.NES, "240pee.nes", 1),
        )
    }

    @Test
    fun atomicWriteLeavesNoTempFilesAndReplacesExisting() {
        val root = tempFolder.newFolder("atomic")
        val target = File(root, "states/nes/240pee.1.state")

        FileSaveStore.atomicWrite(target, byteArrayOf(1, 2, 3))
        assertArrayEquals(byteArrayOf(1, 2, 3), target.readBytes())
        assertTrue(target.parentFile!!.listFiles()!!.none { it.name.endsWith(".tmp") })

        FileSaveStore.atomicWrite(target, byteArrayOf(9, 8, 7, 6))
        assertArrayEquals(byteArrayOf(9, 8, 7, 6), target.readBytes())
        assertTrue(target.parentFile!!.listFiles()!!.none { it.name.endsWith(".tmp") })
    }

    @Test
    fun sramAndStatesRoundTripAndSlotsFlowUpdates() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = tempFolder.newFolder("store")
        val store = FileSaveStore(context, root)
        val game = sampleGame()

        assertNull(store.readSram(game))
        store.writeSram(game, byteArrayOf(0x42, 0x43))
        assertArrayEquals(byteArrayOf(0x42, 0x43), store.readSram(game))
        assertTrue(File(root, "saves/nes/240pee.srm").exists())

        val stateData = byteArrayOf(10, 20, 30, 40)
        val thumbData = byteArrayOf(-119, 80, 78, 71)
        store.writeState(game, slot = 1, data = stateData, thumbnailPng = thumbData)
        assertArrayEquals(stateData, store.readState(game, 1))
        assertTrue(File(root, "states/nes/240pee.1.state").exists())
        assertTrue(File(root, "states/nes/240pee.1.png").exists())

        val slots = store.slots(game).first()
        assertEquals(1, slots.size)
        assertEquals(1, slots[0].slot)
        assertNotNull(slots[0].thumbnailUri)

        store.deleteState(game, 1)
        assertNull(store.readState(game, 1))
        assertFalse(File(root, "states/nes/240pee.1.png").exists())
    }

    @Test
    fun exportAndImportNeverOverwritesNewerFile() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rootA = tempFolder.newFolder("rootA")
        val rootB = tempFolder.newFolder("rootB")
        val storeA = FileSaveStore(context, rootA)
        val storeB = FileSaveStore(context, rootB)
        val game = sampleGame()

        storeA.writeSram(game, byteArrayOf(1, 1, 1))
        storeA.writeState(game, 1, byteArrayOf(2, 2, 2), byteArrayOf(3, 3))
        val sramA = SavePaths.sramFile(rootA, game)
        sramA.setLastModified(1_700_000_000_000L)

        val zipFile = File(tempFolder.root, "export.zip")
        val exportResult = storeA.exportAll(zipFile.toURI().toString())
        assertTrue(exportResult.exceptionOrNull()?.toString() ?: "", exportResult.isSuccess)
        assertEquals(3, exportResult.getOrThrow())

        // Pre-populate rootB with a NEWER SRAM file
        storeB.writeSram(game, byteArrayOf(9, 9, 9))
        SavePaths.sramFile(rootB, game).setLastModified(1_800_000_000_000L)

        val importResult = storeB.importZip(zipFile.toURI().toString())
        assertTrue(importResult.isSuccess)
        // State + thumb imported (2), SRAM skipped because newer
        assertEquals(2, importResult.getOrThrow())
        assertArrayEquals(byteArrayOf(9, 9, 9), storeB.readSram(game))
        assertArrayEquals(byteArrayOf(2, 2, 2), storeB.readState(game, 1))
    }

    @Test
    fun defaultGamesKhelaSubdirReadsWritesDeletesAndMirrorsZipImport() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localRoot = tempFolder.newFolder("local_saf")
        val safRoot = tempFolder.newFolder("fake_games_tree")
        val fakeBackend = FakeFolderSafBackend(safRoot, writable = true)
        val store = FileSaveStore(context, localRoot, fakeBackend)
        val treeUri = "content://com.android.externalstorage.documents/tree/primary%3AGames"
        val game = sampleGame(SystemId.SNES, "Chrono Trigger (USA).sfc")

        assertEquals(
            "khela/saves/snes/Chrono Trigger (USA).srm",
            FileSaveStore.resolveSafRelativePath(
                SavePaths.sramRelativePath(game.system, game.fileName),
                FileSaveStore.DEFAULT_KHELA_SUBDIR,
            ),
        )

        val configured = store.tryEnsureDefaultGamesKhelaRoot(treeUri)
        assertTrue(configured)
        assertTrue(store.isUsingSafRoot())
        assertEquals("khela", store.activeSubFolder())
        assertEquals(treeUri, store.saveRoot.first())
        assertTrue(File(safRoot, "khela").isDirectory)

        store.writeSram(game, byteArrayOf(0x11, 0x22, 0x33))
        store.writeState(game, slot = 2, data = byteArrayOf(4, 5, 6), thumbnailPng = byteArrayOf(7, 8))

        val safSram = File(safRoot, "khela/saves/snes/Chrono Trigger (USA).srm")
        val safState = File(safRoot, "khela/states/snes/Chrono Trigger (USA).2.state")
        val safThumb = File(safRoot, "khela/states/snes/Chrono Trigger (USA).2.png")
        assertTrue(safSram.exists())
        assertTrue(safState.exists())
        assertTrue(safThumb.exists())
        assertArrayEquals(byteArrayOf(0x11, 0x22, 0x33), safSram.readBytes())

        // Even if local file is missing (e.g., synced in from another device via Syncthing), SAF read succeeds
        SavePaths.sramFile(localRoot, game).delete()
        assertArrayEquals(byteArrayOf(0x11, 0x22, 0x33), store.readSram(game))

        // Export from store and import into a second store backed by a fresh SAF khela/ tree
        val zipFile = File(tempFolder.root, "khela-saf-export.zip")
        // Restore local SRAM so export includes all 3 files
        store.writeSram(game, byteArrayOf(0x11, 0x22, 0x33))
        val exported = store.exportAll(zipFile.toURI().toString()).getOrThrow()
        assertEquals(3, exported)

        val localRoot2 = tempFolder.newFolder("local_saf_2")
        val safRoot2 = tempFolder.newFolder("fake_games_tree_2")
        val store2 = FileSaveStore(context, localRoot2, FakeFolderSafBackend(safRoot2, writable = true))
        assertTrue(store2.tryEnsureDefaultGamesKhelaRoot(treeUri))
        val imported = store2.importZip(zipFile.toURI().toString()).getOrThrow()
        assertEquals(3, imported)
        assertTrue(File(safRoot2, "khela/saves/snes/Chrono Trigger (USA).srm").exists())
        assertTrue(File(safRoot2, "khela/states/snes/Chrono Trigger (USA).2.state").exists())
        assertTrue(File(safRoot2, "khela/states/snes/Chrono Trigger (USA).2.png").exists())

        // Deleting removes from both local and SAF khela/
        store.deleteState(game, 2)
        assertFalse(safState.exists())
        assertFalse(safThumb.exists())
    }

    @Test
    fun readOnlySafTreeFallsBackCleanlyToAppPrivateRoot() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val localRoot = tempFolder.newFolder("local_fallback")
        val safRoot = tempFolder.newFolder("readonly_tree")
        val readOnlyBackend = FakeFolderSafBackend(safRoot, writable = false)
        val store = FileSaveStore(context, localRoot, readOnlyBackend)
        val treeUri = "content://com.android.externalstorage.documents/tree/primary%3AReadOnlyGames"
        val game = sampleGame()

        val configured = store.tryEnsureDefaultGamesKhelaRoot(treeUri)
        assertFalse(configured)
        assertFalse(store.isUsingSafRoot())
        assertNull(store.saveRoot.first())

        store.writeSram(game, byteArrayOf(0x55, 0x66))
        assertArrayEquals(byteArrayOf(0x55, 0x66), store.readSram(game))
        assertTrue(SavePaths.sramFile(localRoot, game).exists())
        assertFalse(File(safRoot, "khela").exists())
    }

    private class FakeFolderSafBackend(
        private val rootDir: File,
        private val writable: Boolean,
    ) : SafSaveBackend {

        override fun ensureWritableRoot(treeUri: String, subFolder: String?): Boolean {
            if (!writable) return false
            val target = if (subFolder.isNullOrBlank()) rootDir else File(rootDir, subFolder)
            return target.exists() || target.mkdirs()
        }

        override fun readBytes(treeUri: String, relativePath: String): ByteArray? {
            val f = File(rootDir, relativePath)
            return if (f.exists() && f.isFile) f.readBytes() else null
        }

        override fun writeBytes(treeUri: String, relativePath: String, bytes: ByteArray, mimeType: String): Boolean {
            if (!writable) return false
            val f = File(rootDir, relativePath)
            f.parentFile?.mkdirs()
            f.writeBytes(bytes)
            return true
        }

        override fun delete(treeUri: String, relativePath: String): Boolean =
            File(rootDir, relativePath).delete()

        override fun lastModified(treeUri: String, relativePath: String): Long? {
            val f = File(rootDir, relativePath)
            return if (f.exists() && f.length() > 0L) f.lastModified() else null
        }

        override fun fileUri(treeUri: String, relativePath: String): String? {
            val f = File(rootDir, relativePath)
            return if (f.exists() && f.length() > 0L) Uri.fromFile(f).toString() else null
        }
    }
}
