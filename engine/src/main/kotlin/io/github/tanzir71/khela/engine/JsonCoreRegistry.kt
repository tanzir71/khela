// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tanzir71.khela.contracts.CoreInfo
import io.github.tanzir71.khela.contracts.CoreRegistry
import io.github.tanzir71.khela.contracts.Preset
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
internal data class CoresManifestJson(
    val cores: List<CoreEntryJson> = emptyList(),
)

@Serializable
internal data class CoreEntryJson(
    val id: String,
    val displayName: String,
    val systems: List<String>,
    val default: Boolean = false,
    val soFileName: String,
    val spdx: String,
    val nonCommercial: Boolean = false,
    val sourceUrl: String,
    val sourceCommit: String? = null,
    val buildDate: String? = null,
    val sha256: String? = null,
    val presets: Map<String, Map<String, String>> = emptyMap(),
)

@Singleton
class JsonCoreRegistry internal constructor(
    private val nativeLibraryDirProvider: () -> String,
    private val manifestJsonProvider: () -> String,
    private val selectedCoreIdFlow: (SystemId) -> Flow<String?>,
    private val saveSelectedCoreId: suspend (SystemId, String) -> Unit,
    private val selectedPresetFlow: (SystemId) -> Flow<Preset>,
    private val saveSelectedPreset: suspend (SystemId, Preset) -> Unit,
) : CoreRegistry {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        preferences: KhelaPreferences,
    ) : this(
        nativeLibraryDirProvider = { context.applicationInfo.nativeLibraryDir },
        manifestJsonProvider = {
            context.assets.open("cores.json").bufferedReader().use { it.readText() }
        },
        selectedCoreIdFlow = preferences::selectedCoreId,
        saveSelectedCoreId = preferences::setSelectedCoreId,
        selectedPresetFlow = preferences::selectedPreset,
        saveSelectedPreset = preferences::setSelectedPreset,
    )

    private val json = Json { ignoreUnknownKeys = true }

    private val entries: List<CoreEntryJson> by lazy {
        runCatching {
            json.decodeFromString<CoresManifestJson>(manifestJsonProvider()).cores
        }.getOrDefault(emptyList())
    }

    private val parsedCores: List<CoreInfo> by lazy {
        entries.map { entry ->
            CoreInfo(
                id = entry.id,
                displayName = entry.displayName,
                systems = entry.systems.mapNotNull { runCatching { SystemId.valueOf(it) }.getOrNull() }.toSet(),
                soFileName = entry.soFileName,
                spdxLicense = entry.spdx,
                nonCommercial = entry.nonCommercial,
                sourceUrl = entry.sourceUrl,
                sourceCommit = entry.sourceCommit,
                buildDate = entry.buildDate ?: "unreleased",
            )
        }
    }

    override fun all(): List<CoreInfo> = parsedCores

    override fun coresFor(system: SystemId): List<CoreInfo> =
        parsedCores.filter { system in it.systems }

    override fun selected(system: SystemId): Flow<CoreInfo> =
        selectedCoreIdFlow(system).map { savedId ->
            val candidates = coresFor(system)
            candidates.firstOrNull { it.id == savedId }
                ?: defaultCoreFor(system)
                ?: candidates.first()
        }

    override suspend fun select(system: SystemId, coreId: String) {
        if (coresFor(system).any { it.id == coreId }) {
            saveSelectedCoreId(system, coreId)
        }
    }

    override fun preset(system: SystemId): Flow<Preset> = selectedPresetFlow(system)

    override suspend fun setPreset(system: SystemId, preset: Preset) {
        saveSelectedPreset(system, preset)
    }

    override fun corePath(core: CoreInfo): String =
        File(nativeLibraryDirProvider(), core.soFileName).absolutePath

    override fun variables(core: CoreInfo, preset: Preset): Map<String, String> {
        val raw = entries.firstOrNull { it.id == core.id } ?: return emptyMap()
        val key = preset.name.lowercase()
        return raw.presets[key] ?: raw.presets[preset.name] ?: emptyMap()
    }

    private fun defaultCoreFor(system: SystemId): CoreInfo? {
        val defaultEntry = entries.firstOrNull { it.default && system.name in it.systems }
        return defaultEntry?.let { e -> parsedCores.firstOrNull { it.id == e.id } }
    }
}
