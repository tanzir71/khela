// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.scanner

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tanzir71.khela.contracts.GameIdentifier
import io.github.tanzir71.khela.contracts.ScanFailure
import io.github.tanzir71.khela.contracts.ScanState
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.db.GameDao
import io.github.tanzir71.khela.data.db.UnmatchedFileEntity
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import io.github.tanzir71.khela.data.repository.RoomLibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LibraryScanEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: KhelaPreferences,
    private val gameDao: GameDao,
    private val repository: RoomLibraryRepository,
    private val identifier: GameIdentifier,
) {
    fun hasValidTreePermission(treeUriString: String?): Boolean {
        if (treeUriString.isNullOrBlank()) return false
        val uri = Uri.parse(treeUriString)
        val hasPersisted = context.contentResolver.persistedUriPermissions.any { perm ->
            perm.uri == uri && perm.isReadPermission
        }
        return hasPersisted
    }

    suspend fun runScan(
        onState: (ScanState) -> Unit,
        permissionOverride: ((String) -> Boolean)? = null,
    ): ScanState = withContext(Dispatchers.IO) {
        val treeUriStr = preferences.gamesFolderUri.first()
        if (treeUriStr.isNullOrBlank()) {
            val failed = ScanState.Failed(ScanFailure.NO_FOLDER)
            onState(failed)
            return@withContext failed
        }

        val hasPerm = permissionOverride?.invoke(treeUriStr) ?: hasValidTreePermission(treeUriStr)
        if (!hasPerm) {
            repository.markAllMissing()
            val failed = ScanState.Failed(ScanFailure.PERMISSION_LOST)
            onState(failed)
            return@withContext failed
        }

        return@withContext try {
            onState(ScanState.Running(filesSeen = 0, gamesFound = 0, progress = null))
            val walker = SafTreeWalker(context.contentResolver)
            val allDocs = walker.walk(Uri.parse(treeUriStr)) { seen ->
                if (seen % 25 == 0) {
                    onState(ScanState.Running(filesSeen = seen, gamesFound = 0, progress = null))
                }
            }
            val candidates = walker.filterGroupedDiscFiles(allDocs)
            val total = candidates.size.coerceAtLeast(1)

            val existingGames = gameDao.getAllSnapshot()
            val existingByKey = existingGames.associateBy { it.relativePath to it.fileSize }
            val seenIds = HashSet<Long>()
            val perSystem = LinkedHashMap<SystemId, Int>()
            var gamesFound = 0
            var unmatched = 0

            gameDao.clearUnmatched()

            candidates.forEachIndexed { idx, doc ->
                val key = doc.relativePath to doc.size
                val existing = existingByKey[key]
                val system: SystemId? = if (existing != null && existing.lastModified == doc.lastModified) {
                    // Incremental hit: skip re-hashing
                    gameDao.refreshPresentGame(existing.id, doc.uri.toString(), doc.lastModified)
                    seenIds += existing.id
                    runCatching { SystemId.valueOf(existing.system) }.getOrNull()
                } else {
                    val identified = identifier.identify(doc.uri.toString(), doc.name)
                    val sys = identified.system
                    if (sys != null) {
                        val id = repository.upsertScannedGame(
                            relativePath = doc.relativePath,
                            fileSize = doc.size,
                            lastModified = doc.lastModified,
                            system = sys,
                            title = identified.title,
                            fileUri = doc.uri.toString(),
                            fileName = doc.name,
                            crc32 = identified.crc32,
                            serial = identified.serial,
                            region = identified.region,
                            dbName = if (identified.dbMatch) identified.title else null,
                            dbMatch = identified.dbMatch,
                        )
                        seenIds += id
                        sys
                    } else {
                        gameDao.upsertUnmatched(
                            UnmatchedFileEntity(
                                fileUri = doc.uri.toString(),
                                relativePath = doc.relativePath,
                                fileName = doc.name,
                                fileSize = doc.size,
                                lastModified = doc.lastModified,
                            ),
                        )
                        unmatched++
                        null
                    }
                }

                if (system != null) {
                    gamesFound++
                    perSystem[system] = (perSystem[system] ?: 0) + 1
                }

                onState(
                    ScanState.Running(
                        filesSeen = allDocs.size,
                        gamesFound = gamesFound,
                        progress = (idx + 1).toFloat() / total.toFloat(),
                    ),
                )
            }

            // Mark previously known games not seen in this scan as missing (never delete)
            for (existing in existingGames) {
                if (existing.id !in seenIds && !existing.isMissing) {
                    gameDao.setMissing(existing.id, true)
                }
            }

            val done = ScanState.Done(
                gamesFound = gamesFound,
                unmatchedFiles = unmatched,
                perSystem = perSystem,
            )
            onState(done)
            done
        } catch (_: SecurityException) {
            repository.markAllMissing()
            val failed = ScanState.Failed(ScanFailure.PERMISSION_LOST)
            onState(failed)
            failed
        } catch (e: Exception) {
            android.util.Log.e("khela-scan", "Scan failed with IO error", e)
            val failed = ScanState.Failed(ScanFailure.IO)
            onState(failed)
            failed
        }
    }
}
