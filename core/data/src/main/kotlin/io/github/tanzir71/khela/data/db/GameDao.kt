// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {

    @Query(
        """
        SELECT g.id, g.relativePath, g.fileSize, g.lastModified, g.system, g.title,
               g.fileUri, g.fileName, g.crc32, g.serial, g.region,
               g.cachedCoverUri, c.imageUri AS overrideCoverUri,
               g.isFavourite, g.lastPlayedAt, g.playTimeSeconds, g.isMissing
        FROM games g
        LEFT JOIN cover_overrides c ON g.id = c.gameId
        ORDER BY g.title COLLATE NOCASE ASC
        """,
    )
    fun observeAll(): Flow<List<GameWithCover>>

    @Query(
        """
        SELECT g.id, g.relativePath, g.fileSize, g.lastModified, g.system, g.title,
               g.fileUri, g.fileName, g.crc32, g.serial, g.region,
               g.cachedCoverUri, c.imageUri AS overrideCoverUri,
               g.isFavourite, g.lastPlayedAt, g.playTimeSeconds, g.isMissing
        FROM games g
        LEFT JOIN cover_overrides c ON g.id = c.gameId
        WHERE g.system = :system
        ORDER BY g.title COLLATE NOCASE ASC
        """,
    )
    fun observeForSystem(system: String): Flow<List<GameWithCover>>

    @Query(
        """
        SELECT g.id, g.relativePath, g.fileSize, g.lastModified, g.system, g.title,
               g.fileUri, g.fileName, g.crc32, g.serial, g.region,
               g.cachedCoverUri, c.imageUri AS overrideCoverUri,
               g.isFavourite, g.lastPlayedAt, g.playTimeSeconds, g.isMissing
        FROM games g
        LEFT JOIN cover_overrides c ON g.id = c.gameId
        WHERE g.id = :id
        LIMIT 1
        """,
    )
    fun observeById(id: Long): Flow<GameWithCover?>

    @Query(
        """
        SELECT g.id, g.relativePath, g.fileSize, g.lastModified, g.system, g.title,
               g.fileUri, g.fileName, g.crc32, g.serial, g.region,
               g.cachedCoverUri, c.imageUri AS overrideCoverUri,
               g.isFavourite, g.lastPlayedAt, g.playTimeSeconds, g.isMissing
        FROM games g
        LEFT JOIN cover_overrides c ON g.id = c.gameId
        WHERE g.lastPlayedAt IS NOT NULL
        ORDER BY g.lastPlayedAt DESC
        LIMIT 12
        """,
    )
    fun observeRecent(): Flow<List<GameWithCover>>

    @Query("SELECT system, COUNT(*) AS count FROM games GROUP BY system HAVING COUNT(*) > 0")
    fun observeSystemCounts(): Flow<List<SystemCountRow>>

    @Query("SELECT * FROM games WHERE relativePath = :relativePath AND fileSize = :fileSize LIMIT 1")
    suspend fun findByPathAndSize(relativePath: String, fileSize: Long): GameEntity?

    @Query("SELECT * FROM games WHERE fileUri = :fileUri LIMIT 1")
    suspend fun findByUri(fileUri: String): GameEntity?

    @Query("SELECT * FROM games WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): GameEntity?

    @Query("SELECT * FROM games")
    suspend fun getAllSnapshot(): List<GameEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGame(entity: GameEntity): Long

    @Query(
        """
        UPDATE games
        SET fileUri = :fileUri,
            lastModified = :lastModified,
            isMissing = 0
        WHERE id = :id
        """,
    )
    suspend fun refreshPresentGame(id: Long, fileUri: String, lastModified: Long)

    @Query(
        """
        UPDATE games
        SET fileUri = :fileUri,
            lastModified = :lastModified,
            system = :system,
            title = :title,
            crc32 = :crc32,
            serial = :serial,
            region = :region,
            dbName = :dbName,
            dbMatch = :dbMatch,
            isMissing = 0
        WHERE id = :id
        """,
    )
    suspend fun updateReidentifiedGame(
        id: Long,
        fileUri: String,
        lastModified: Long,
        system: String,
        title: String,
        crc32: Long?,
        serial: String?,
        region: String?,
        dbName: String?,
        dbMatch: Boolean,
    )

    @Query("UPDATE games SET isMissing = :missing")
    suspend fun setAllMissing(missing: Boolean)

    @Query("UPDATE games SET isMissing = :missing WHERE id = :id")
    suspend fun setMissing(id: Long, missing: Boolean)

    @Query("UPDATE games SET isFavourite = :favourite WHERE id = :id")
    suspend fun setFavourite(id: Long, favourite: Boolean)

    @Query("UPDATE games SET system = :system WHERE id = :id")
    suspend fun updateSystem(id: Long, system: String)

    @Query("UPDATE games SET cachedCoverUri = :coverUri WHERE id = :id")
    suspend fun updateCachedCover(id: Long, coverUri: String?)

    @Query(
        """
        UPDATE games
        SET lastPlayedAt = :startedAt,
            playTimeSeconds = playTimeSeconds + :seconds
        WHERE id = :id
        """,
    )
    suspend fun recordPlayStats(id: Long, startedAt: Long, seconds: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaySession(session: PlaySessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCoverOverride(override: CoverOverrideEntity)

    @Query("DELETE FROM cover_overrides WHERE gameId = :gameId")
    suspend fun deleteCoverOverride(gameId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnmatched(entity: UnmatchedFileEntity)

    @Query("SELECT * FROM unmatched_files WHERE fileUri = :fileUri LIMIT 1")
    suspend fun findUnmatchedByUri(fileUri: String): UnmatchedFileEntity?

    @Query("SELECT * FROM unmatched_files ORDER BY fileName COLLATE NOCASE ASC")
    fun observeUnmatched(): Flow<List<UnmatchedFileEntity>>

    @Query("DELETE FROM unmatched_files WHERE fileUri = :fileUri")
    suspend fun deleteUnmatchedByUri(fileUri: String)

    @Query("DELETE FROM unmatched_files")
    suspend fun clearUnmatched()
}
