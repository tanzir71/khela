// FROZEN CONTRACT. Copy into :core:contracts unchanged.
package io.github.tanzir71.khela.contracts

import kotlinx.coroutines.flow.Flow

/**
 * Plain-file layout under the save root (user-picked SAF folder, default "khela/" created inside the games folder,
 * or app-private files dir if the user declines). This layout is public: Syncthing users rely on it.
 *
 *   <root>/saves/<system.folder>/<fileNameWithoutExt>.srm
 *   <root>/states/<system.folder>/<fileNameWithoutExt>.<slot>.state
 *   <root>/states/<system.folder>/<fileNameWithoutExt>.<slot>.png
 *   <root>/screenshots/<system.folder>/<fileNameWithoutExt>-<yyyyMMdd-HHmmss>.png
 */
interface SaveStore {
    val saveRoot: Flow<String?>
    suspend fun setSaveRoot(treeUri: String?)
    suspend fun readSram(game: Game): ByteArray?
    suspend fun writeSram(game: Game, data: ByteArray)
    suspend fun readState(game: Game, slot: Int): ByteArray?
    /** Write to a temp file then rename, so a crash never leaves a half state. */
    suspend fun writeState(game: Game, slot: Int, data: ByteArray, thumbnailPng: ByteArray?)
    fun slots(game: Game): Flow<List<SlotInfo>>
    suspend fun deleteState(game: Game, slot: Int)
    /** Zip of saves/, states/, screenshots/. */
    suspend fun exportAll(targetUri: String): Result<Int>
    /** Never overwrites a newer file; returns files imported. */
    suspend fun importZip(sourceUri: String): Result<Int>
}

/** v1.x only. Keep the interface so M9 does not reshape SaveStore. */
interface SyncBackend {
    val id: String                     // "webdav", "gdrive"
    suspend fun isConfigured(): Boolean
    suspend fun push(): Result<Unit>
    suspend fun pull(): Result<Unit>
}
