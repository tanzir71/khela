// FROZEN CONTRACT. Copy into :core:contracts unchanged.
package io.github.tanzir71.khela.contracts

import kotlinx.coroutines.flow.Flow

/** One entry of cores.json, parsed. */
data class CoreInfo(
    val id: String,                 // e.g. "snes9x"
    val displayName: String,        // e.g. "Snes9x"
    val systems: Set<SystemId>,
    val soFileName: String,         // e.g. "libsnes9x_libretro_android.so" (lib prefix required for jniLibs)
    val spdxLicense: String,        // e.g. "GPL-2.0-only", "LicenseRef-NonCommercial"
    val nonCommercial: Boolean,
    val sourceUrl: String,          // upstream repo
    val sourceCommit: String?,      // exact upstream commit if known
    val buildDate: String,          // buildbot date the binary came from, yyyy-MM-dd
)

enum class Preset { FAST, BALANCED, ACCURATE }

interface CoreRegistry {
    fun all(): List<CoreInfo>
    fun coresFor(system: SystemId): List<CoreInfo>
    fun selected(system: SystemId): Flow<CoreInfo>
    suspend fun select(system: SystemId, coreId: String)
    fun preset(system: SystemId): Flow<Preset>
    suspend fun setPreset(system: SystemId, preset: Preset)
    /** Absolute path inside applicationInfo.nativeLibraryDir. */
    fun corePath(core: CoreInfo): String
    /** libretro core variables for the preset. Defined per core in cores.json "presets". */
    fun variables(core: CoreInfo, preset: Preset): Map<String, String>
}

data class BiosRequirement(
    val system: SystemId,
    val fileName: String,
    val md5: String,          // lower-case hex
    val region: String?,
    /** false = the core runs without it (e.g. PCSX-ReARMed HLE BIOS). */
    val required: Boolean,
    val note: String?,
)

enum class BiosStatus { VERIFIED, MISSING, WRONG_HASH }

data class BiosCheck(val requirement: BiosRequirement, val status: BiosStatus)

sealed interface BiosImportResult {
    data class Accepted(val requirement: BiosRequirement) : BiosImportResult
    data class UnknownFile(val md5: String) : BiosImportResult
    data class Failed(val reason: String) : BiosImportResult
}

interface BiosRepository {
    fun requirements(system: SystemId): List<BiosRequirement>
    fun status(system: SystemId): Flow<List<BiosCheck>>
    /** Hashes the picked file; copies it into systemDirectory under the expected name only if the MD5 matches. */
    suspend fun import(contentUri: String): BiosImportResult
    /** App-private dir passed to GLRetroViewData.systemDirectory. */
    val systemDirectory: String
}
