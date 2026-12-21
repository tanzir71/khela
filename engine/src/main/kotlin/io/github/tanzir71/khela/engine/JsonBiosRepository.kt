// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tanzir71.khela.contracts.BiosCheck
import io.github.tanzir71.khela.contracts.BiosImportResult
import io.github.tanzir71.khela.contracts.BiosRepository
import io.github.tanzir71.khela.contracts.BiosRequirement
import io.github.tanzir71.khela.contracts.BiosStatus
import io.github.tanzir71.khela.contracts.SystemId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
internal data class BiosManifestJson(
    val entries: List<BiosEntryJson> = emptyList(),
    val todo: List<String> = emptyList(),
)

@Serializable
internal data class BiosEntryJson(
    val system: String,
    val fileName: String,
    val md5: String,
    val region: String? = null,
    val required: Boolean = false,
    val note: String? = null,
)

@Singleton
class JsonBiosRepository internal constructor(
    private val systemDirProvider: () -> File,
    private val manifestJsonProvider: () -> String,
    private val streamOpener: (String) -> InputStream?,
) : BiosRepository {

    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : this(
        systemDirProvider = { File(context.filesDir, "system") },
        manifestJsonProvider = {
            context.assets.open("bios.json").bufferedReader().use { it.readText() }
        },
        streamOpener = { uriString ->
            context.contentResolver.openInputStream(Uri.parse(uriString))
        },
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val changeSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    private val manifest: BiosManifestJson by lazy {
        runCatching {
            json.decodeFromString<BiosManifestJson>(manifestJsonProvider())
        }.getOrDefault(BiosManifestJson())
    }

    private val allRequirements: List<BiosRequirement> by lazy {
        manifest.entries.mapNotNull { entry ->
            val sys = runCatching { SystemId.valueOf(entry.system) }.getOrNull() ?: return@mapNotNull null
            BiosRequirement(
                system = sys,
                fileName = entry.fileName,
                md5 = entry.md5.lowercase(),
                region = entry.region,
                required = entry.required,
                note = entry.note,
            )
        }
    }

    override val systemDirectory: String
        get() = systemDirProvider().apply { mkdirs() }.absolutePath

    override fun requirements(system: SystemId): List<BiosRequirement> =
        allRequirements.filter { it.system == system }

    override fun status(system: SystemId): Flow<List<BiosCheck>> = changeSignal
        .onStart { emit(Unit) }
        .map {
            withContext(Dispatchers.IO) {
                requirements(system).map { req ->
                    val file = File(systemDirectory, req.fileName)
                    val st = when {
                        !file.exists() || file.length() == 0L -> BiosStatus.MISSING
                        md5Hex(file.readBytes()).equals(req.md5, ignoreCase = true) -> BiosStatus.VERIFIED
                        else -> BiosStatus.WRONG_HASH
                    }
                    BiosCheck(requirement = req, status = st)
                }
            }
        }

    override suspend fun import(contentUri: String): BiosImportResult = withContext(Dispatchers.IO) {
        try {
            val bytes = streamOpener(contentUri)?.use { it.readBytes() }
                ?: return@withContext BiosImportResult.Failed("Could not read selected file")
            val digest = md5Hex(bytes)
            val match = allRequirements.firstOrNull { it.md5.equals(digest, ignoreCase = true) }
                ?: return@withContext BiosImportResult.UnknownFile(digest)

            val dest = File(systemDirectory, match.fileName)
            dest.parentFile?.mkdirs()
            dest.writeBytes(bytes)
            changeSignal.tryEmit(Unit)
            BiosImportResult.Accepted(match)
        } catch (e: Exception) {
            BiosImportResult.Failed(e.message ?: "Import error")
        }
    }

    companion object {
        fun md5Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("MD5")
                .digest(bytes)
                .joinToString("") { "%02x".format(it) }
    }
}
