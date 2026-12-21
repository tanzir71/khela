// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.repository.RoomLibraryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class KhelaDatabaseTest {

    private lateinit var db: KhelaDatabase
    private lateinit var dao: GameDao
    private lateinit var repo: RoomLibraryRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, KhelaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.gameDao()
        repo = RoomLibraryRepository(dao)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun missingTogglePreservesRowsAndRegrantRestoresUriWithoutLosingUserData() = runTest {
        val id = repo.upsertScannedGame(
            relativePath = "snes/Super Mario World.sfc",
            fileSize = 524_288L,
            lastModified = 1000L,
            system = SystemId.SNES,
            title = "Super Mario World",
            fileUri = "content://old-tree/snes/Super%20Mario%20World.sfc",
            fileName = "Super Mario World.sfc",
            crc32 = 0xB19ED489L,
            serial = null,
            region = "USA",
            dbName = "Super Mario World (USA)",
            dbMatch = true,
        )
        val gameId = GameId(id)
        repo.setFavourite(gameId, true)
        repo.setCoverOverride(gameId, "content://picker/custom-cover.png")
        repo.recordPlay(gameId, startedAt = 5_000L, seconds = 600L)

        // Simulate lost permission: mark all missing without deleting
        repo.markAllMissing()
        val missingGame = repo.game(gameId).first()
        assertNotNull(missingGame)
        assertTrue(missingGame!!.isMissing)
        assertTrue(missingGame.isFavourite)
        assertEquals(600L, missingGame.playTimeSeconds)
        assertEquals("content://picker/custom-cover.png", missingGame.coverUri)

        // Simulate re-grant with a new SAF URI for the same relativePath + fileSize
        val restoredId = repo.upsertScannedGame(
            relativePath = "snes/Super Mario World.sfc",
            fileSize = 524_288L,
            lastModified = 1000L,
            system = SystemId.SNES,
            title = "Super Mario World",
            fileUri = "content://new-tree/snes/Super%20Mario%20World.sfc",
            fileName = "Super Mario World.sfc",
            crc32 = 0xB19ED489L,
            serial = null,
            region = "USA",
            dbName = "Super Mario World (USA)",
            dbMatch = true,
        )
        assertEquals(id, restoredId)

        val restored = repo.game(gameId).first()!!
        assertFalse(restored.isMissing)
        assertEquals("content://new-tree/snes/Super%20Mario%20World.sfc", restored.fileUri)
        assertTrue(restored.isFavourite)
        assertEquals(600L, restored.playTimeSeconds)
        assertEquals("content://picker/custom-cover.png", restored.coverUri)

        // Clear cover override falls back to cached cover (null here)
        repo.setCoverOverride(gameId, null)
        assertNull(repo.game(gameId).first()!!.coverUri)
    }

    @Test
    fun recentCapsAt12OrderedDescendingAndSystemCountsAccurate() = runTest {
        for (i in 1..15) {
            val sys = if (i <= 10) SystemId.NES else SystemId.GBA
            val id = repo.upsertScannedGame(
                relativePath = "${sys.folder}/game$i.rom",
                fileSize = 1024L * i,
                lastModified = 100L,
                system = sys,
                title = "Game $i",
                fileUri = "content://tree/game$i",
                fileName = "game$i.rom",
                crc32 = i.toLong(),
                serial = null,
                region = null,
                dbName = null,
                dbMatch = false,
            )
            repo.recordPlay(GameId(id), startedAt = i * 1_000L, seconds = 60L)
        }

        val recent = repo.recent.first()
        assertEquals(12, recent.size)
        assertEquals("Game 15", recent.first().title)
        assertEquals("Game 4", recent.last().title)

        val counts = repo.systemCounts.first()
        assertEquals(10, counts[SystemId.NES])
        assertEquals(5, counts[SystemId.GBA])
        assertEquals(2, counts.size)
    }

    @Test
    fun assignSystemPromotesUnmatchedFile() = runTest {
        dao.upsertUnmatched(
            UnmatchedFileEntity(
                fileUri = "content://tree/mystery.bin",
                relativePath = "mystery.bin",
                fileName = "mystery.bin",
                fileSize = 4096L,
                lastModified = 500L,
            ),
        )
        repo.assignSystem("content://tree/mystery.bin", SystemId.MEGADRIVE)

        val mdGames = repo.gamesFor(SystemId.MEGADRIVE).first()
        assertEquals(1, mdGames.size)
        assertEquals("mystery", mdGames[0].title)
        assertEquals(0, repo.unmatchedFiles.first().size)
    }
}
