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
}
