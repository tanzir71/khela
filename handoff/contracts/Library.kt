// FROZEN CONTRACT. Copy into :core:contracts unchanged.
package io.github.tanzir71.khela.contracts

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface LibraryRepository {
    val games: Flow<List<Game>>
    fun gamesFor(system: SystemId?): Flow<List<Game>>
    fun game(id: GameId): Flow<Game?>
    /** Most recently played first, max 12. */
    val recent: Flow<List<Game>>
    /** Count of games per system that has at least one game. */
    val systemCounts: Flow<Map<SystemId, Int>>
    suspend fun setFavourite(id: GameId, favourite: Boolean)
    /** imageUri = content:// from the photo picker, or null to go back to fetched art. */
    suspend fun setCoverOverride(id: GameId, imageUri: String?)
    /** For files the scanner could not place (shown as "Unmatched"). */
    suspend fun assignSystem(fileUri: String, system: SystemId)
    suspend fun recordPlay(id: GameId, startedAt: Long, seconds: Long)
}

sealed interface ScanState {
    data object Idle : ScanState
    data class Running(val filesSeen: Int, val gamesFound: Int, val progress: Float?) : ScanState
    data class Done(val gamesFound: Int, val unmatchedFiles: Int, val perSystem: Map<SystemId, Int>) : ScanState
    data class Failed(val reason: ScanFailure) : ScanState
}

enum class ScanFailure { NO_FOLDER, PERMISSION_LOST, IO }

interface LibraryScanner {
    val state: StateFlow<ScanState>
    /** Root games folder as a SAF tree URI, null before setup. */
    val rootFolder: Flow<String?>
    /** Takes a persistable read permission and stores the URI. */
    suspend fun setRootFolder(treeUri: String)
    /** False after reinstall/device move: the UI must offer the re-grant flow, not a blank library. */
    suspend fun hasValidPermission(): Boolean
    /** Enqueues unique WorkManager work "library-scan" (KEEP policy). Incremental by (uri, size, lastModified). */
    fun scan()
}

data class Identification(
    val system: SystemId?,
    val title: String,
    val crc32: Long?,
    val serial: String?,
    val region: String?,
    /** True when the libretro-database matched by CRC or serial; false = title from file name. */
    val dbMatch: Boolean,
)

interface GameIdentifier {
    /** Cartridges: CRC32 of the ROM inside zip/7z if needed. Discs: serial only, never hash whole images. */
    suspend fun identify(fileUri: String, fileName: String): Identification
}
