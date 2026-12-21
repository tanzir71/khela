// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.repository

import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.LibraryRepository
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.db.CoverOverrideEntity
import io.github.tanzir71.khela.data.db.GameDao
import io.github.tanzir71.khela.data.db.GameEntity
import io.github.tanzir71.khela.data.db.GameWithCover
import io.github.tanzir71.khela.data.db.PlaySessionEntity
import io.github.tanzir71.khela.data.db.UnmatchedFileEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomLibraryRepository @Inject constructor(
    private val gameDao: GameDao,
) : LibraryRepository {

    override val games: Flow<List<Game>> = gameDao.observeAll().map { rows ->
        rows.mapNotNull { it.toContractOrNull() }
    }

    override fun gamesFor(system: SystemId?): Flow<List<Game>> {
        val source = if (system == null) {
            gameDao.observeAll()
        } else {
            gameDao.observeForSystem(system.name)
        }
        return source.map { rows -> rows.mapNotNull { it.toContractOrNull() } }
    }

    override fun game(id: GameId): Flow<Game?> = gameDao.observeById(id.value).map { it?.toContractOrNull() }

    override val recent: Flow<List<Game>> = gameDao.observeRecent().map { rows ->
        rows.mapNotNull { it.toContractOrNull() }
    }

    override val systemCounts: Flow<Map<SystemId, Int>> = gameDao.observeSystemCounts().map { rows ->
        buildMap {
            for (row in rows) {
                val sys = runCatching { SystemId.valueOf(row.system) }.getOrNull() ?: continue
                put(sys, row.count)
            }
        }
    }

    val unmatchedFiles: Flow<List<UnmatchedFileEntity>> = gameDao.observeUnmatched()

    override suspend fun setFavourite(id: GameId, favourite: Boolean) {
        gameDao.setFavourite(id.value, favourite)
    }

    override suspend fun setCoverOverride(id: GameId, imageUri: String?) {
        if (imageUri.isNullOrBlank()) {
            gameDao.deleteCoverOverride(id.value)
        } else {
            gameDao.upsertCoverOverride(CoverOverrideEntity(gameId = id.value, imageUri = imageUri))
        }
    }

    override suspend fun assignSystem(fileUri: String, system: SystemId) {
        val existing = gameDao.findByUri(fileUri)
        if (existing != null) {
            gameDao.updateSystem(existing.id, system.name)
            return
        }
        val unmatched = gameDao.findUnmatchedByUri(fileUri) ?: return
        val title = unmatched.fileName.substringBeforeLast('.')
        val byPath = gameDao.findByPathAndSize(unmatched.relativePath, unmatched.fileSize)
        if (byPath != null) {
            gameDao.updateSystem(byPath.id, system.name)
            gameDao.refreshPresentGame(byPath.id, unmatched.fileUri, unmatched.lastModified)
        } else {
            gameDao.insertGame(
                GameEntity(
                    relativePath = unmatched.relativePath,
                    fileSize = unmatched.fileSize,
                    lastModified = unmatched.lastModified,
                    system = system.name,
                    title = title,
                    fileUri = unmatched.fileUri,
                    fileName = unmatched.fileName,
                    crc32 = null,
                    serial = null,
                    region = null,
                    dbName = null,
                    dbMatch = false,
                    cachedCoverUri = null,
                ),
            )
        }
        gameDao.deleteUnmatchedByUri(fileUri)
    }

    override suspend fun recordPlay(id: GameId, startedAt: Long, seconds: Long) {
        val safeSeconds = seconds.coerceAtLeast(0L)
        gameDao.recordPlayStats(id.value, startedAt, safeSeconds)
        gameDao.insertPlaySession(
            PlaySessionEntity(
                gameId = id.value,
                startedAt = startedAt,
                durationSeconds = safeSeconds,
            ),
        )
    }

    suspend fun setCachedCoverUri(id: GameId, coverUri: String?) {
        gameDao.updateCachedCover(id.value, coverUri)
    }

    suspend fun markAllMissing() {
        gameDao.setAllMissing(true)
    }

    suspend fun upsertScannedGame(
        relativePath: String,
        fileSize: Long,
        lastModified: Long,
        system: SystemId,
        title: String,
        fileUri: String,
        fileName: String,
        crc32: Long?,
        serial: String?,
        region: String?,
        dbName: String?,
        dbMatch: Boolean,
    ): Long {
        val existing = gameDao.findByPathAndSize(relativePath, fileSize)
        return if (existing != null) {
            if (existing.lastModified == lastModified && existing.system == system.name) {
                gameDao.refreshPresentGame(existing.id, fileUri, lastModified)
            } else {
                gameDao.updateReidentifiedGame(
                    id = existing.id,
                    fileUri = fileUri,
                    lastModified = lastModified,
                    system = system.name,
                    title = title,
                    crc32 = crc32,
                    serial = serial,
                    region = region,
                    dbName = dbName,
                    dbMatch = dbMatch,
                )
            }
            existing.id
        } else {
            gameDao.insertGame(
                GameEntity(
                    relativePath = relativePath,
                    fileSize = fileSize,
                    lastModified = lastModified,
                    system = system.name,
                    title = title,
                    fileUri = fileUri,
                    fileName = fileName,
                    crc32 = crc32,
                    serial = serial,
                    region = region,
                    dbName = dbName,
                    dbMatch = dbMatch,
                    cachedCoverUri = null,
                ),
            )
        }
    }

    private fun GameWithCover.toContractOrNull(): Game? {
        val sys = runCatching { SystemId.valueOf(system) }.getOrNull() ?: return null
        return Game(
            id = GameId(id),
            system = sys,
            title = title,
            fileUri = fileUri,
            fileName = fileName,
            crc32 = crc32,
            serial = serial,
            region = region,
            coverUri = overrideCoverUri ?: cachedCoverUri,
            isFavourite = isFavourite,
            lastPlayedAt = lastPlayedAt,
            playTimeSeconds = playTimeSeconds,
            isMissing = isMissing,
        )
    }
}
