// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.saves

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import io.github.tanzir71.khela.contracts.AUTO_SLOT
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.MAX_MANUAL_SLOTS
import io.github.tanzir71.khela.contracts.SaveStore
import io.github.tanzir71.khela.contracts.SlotInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Abstraction over SAF document-tree operations so [FileSaveStore] can be tested
 * deterministically on JVM/Robolectric without a system ExternalStorageProvider.
 */
interface SafSaveBackend {
    /** Verifies write access on [treeUri] and ensures [subFolder] exists when non-null. */
    fun ensureWritableRoot(treeUri: String, subFolder: String?): Boolean
    fun readBytes(treeUri: String, relativePath: String): ByteArray?
    fun writeBytes(treeUri: String, relativePath: String, bytes: ByteArray, mimeType: String): Boolean
    fun delete(treeUri: String, relativePath: String): Boolean
    fun lastModified(treeUri: String, relativePath: String): Long?
    fun fileUri(treeUri: String, relativePath: String): String?
}

internal class DocumentFileSafBackend(
    private val context: Context,
) : SafSaveBackend {

    override fun ensureWritableRoot(treeUri: String, subFolder: String?): Boolean {
        val root = runCatching { DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) }.getOrNull()
            ?: return false
        if (!root.exists() || !root.canWrite()) return false
        if (subFolder.isNullOrBlank()) return true
        val segments = subFolder.split('/').filter { it.isNotEmpty() }
        var current = root
        for (seg in segments) {
            val existing = current.findFile(seg)
            current = when {
                existing != null && existing.isDirectory -> existing
                existing == null -> current.createDirectory(seg) ?: return false
                else -> return false
            }
        }
        return current.exists() && current.isDirectory && current.canWrite()
    }

    override fun readBytes(treeUri: String, relativePath: String): ByteArray? {
        val doc = findFile(treeUri, relativePath, create = false, mimeType = MIME_BIN) ?: return null
        return runCatching {
            context.contentResolver.openInputStream(doc.uri)?.use { it.readBytes() }
        }.getOrNull()
    }

    override fun writeBytes(treeUri: String, relativePath: String, bytes: ByteArray, mimeType: String): Boolean {
        val doc = findFile(treeUri, relativePath, create = true, mimeType = mimeType) ?: return false
        return runCatching {
            context.contentResolver.openOutputStream(doc.uri, "wt")?.use { it.write(bytes) } != null
        }.getOrDefault(false)
    }

    override fun delete(treeUri: String, relativePath: String): Boolean {
        val doc = findFile(treeUri, relativePath, create = false, mimeType = MIME_BIN) ?: return false
        return runCatching { doc.delete() }.getOrDefault(false)
    }

    override fun lastModified(treeUri: String, relativePath: String): Long? {
        val doc = findFile(treeUri, relativePath, create = false, mimeType = MIME_BIN) ?: return null
        return if (doc.exists() && doc.length() > 0L) doc.lastModified() else null
    }

    override fun fileUri(treeUri: String, relativePath: String): String? {
        val doc = findFile(treeUri, relativePath, create = false, mimeType = MIME_BIN) ?: return null
        return if (doc.exists() && doc.length() > 0L) doc.uri.toString() else null
    }

    private fun findFile(
        treeUri: String,
        relativePath: String,
        create: Boolean,
        mimeType: String,
    ): DocumentFile? {
        var current = runCatching { DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) }.getOrNull()
            ?: return null
        val segments = relativePath.split('/').filter { it.isNotEmpty() }
        for (i in 0 until segments.lastIndex) {
            val seg = segments[i]
            val existing = current.findFile(seg)
            current = when {
                existing != null && existing.isDirectory -> existing
                create -> current.createDirectory(seg) ?: return null
                else -> return null
            }
        }
        val fileName = segments.lastOrNull() ?: return null
        val existing = current.findFile(fileName)
        if (existing != null) return existing
        return if (create) current.createFile(mimeType, fileName) else null
    }

    companion object {
        private const val MIME_BIN = "application/octet-stream"
    }
}

/**
 * Plain-file [SaveStore] supporting both app-private fallback (`filesDir/saves-root`)
 * and user-selected SAF document trees (including the default `<Games>/khela/` subdir).
 */
class FileSaveStore(
    private val context: Context,
    private val localRoot: File = File(context.filesDir, "saves-root"),
    private val safBackend: SafSaveBackend = DocumentFileSafBackend(context),
) : SaveStore {

    private data class SafTarget(
        val treeUri: String,
        val subFolder: String? = null,
    ) {
        fun resolvePath(relativePath: String): String =
            resolveSafRelativePath(relativePath, subFolder)
    }

    private val _saveRoot = MutableStateFlow<String?>(null)
    override val saveRoot: Flow<String?> = _saveRoot.asStateFlow()

    @Volatile
    private var safTarget: SafTarget? = null

    private val slotChangeSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    init {
        localRoot.mkdirs()
    }

    override suspend fun setSaveRoot(treeUri: String?) {
        configureSaveRoot(treeUri = treeUri, subFolder = null)
    }

    /**
     * Configures a SAF save root with an optional subfolder (e.g. `"khela"` inside the games tree).
     * If [treeUri] is null or not writable, falls back cleanly to app-private [localRoot] and
     * returns `false` (or `true` when [treeUri] is explicitly null).
     */
    suspend fun configureSaveRoot(treeUri: String?, subFolder: String? = null): Boolean =
        withContext(Dispatchers.IO) {
            if (treeUri.isNullOrBlank()) {
                safTarget = null
                _saveRoot.value = null
                slotChangeSignal.tryEmit(Unit)
                return@withContext true
            }
            val cleanSub = subFolder?.trim('/')?.ifBlank { null }
            val writable = runCatching { safBackend.ensureWritableRoot(treeUri, cleanSub) }
                .getOrDefault(false)
            if (writable) {
                safTarget = SafTarget(treeUri = treeUri, subFolder = cleanSub)
                _saveRoot.value = treeUri
            } else {
                safTarget = null
                _saveRoot.value = null
            }
            slotChangeSignal.tryEmit(Unit)
            writable
        }

    /**
     * Attempts to create/use `<gamesTreeUri>/khela/` as the default Syncthing-ready save root.
     * Falls back silently to app-private [localRoot] if write permission is unavailable.
     */
    suspend fun tryEnsureDefaultGamesKhelaRoot(gamesTreeUri: String): Boolean =
        configureSaveRoot(treeUri = gamesTreeUri, subFolder = DEFAULT_KHELA_SUBDIR)

    fun isUsingSafRoot(): Boolean = safTarget != null

    fun activeSubFolder(): String? = safTarget?.subFolder

    override suspend fun readSram(game: Game): ByteArray? = withContext(Dispatchers.IO) {
        val target = safTarget
        if (target != null) {
            safBackend.readBytes(target.treeUri, target.resolvePath(SavePaths.sramRelativePath(game.system, game.fileName)))
                ?.takeIf { it.isNotEmpty() }
                ?.let { return@withContext it }
        }
        val file = SavePaths.sramFile(localRoot, game)
        if (file.exists() && file.length() > 0L) file.readBytes() else null
    }

    override suspend fun writeSram(game: Game, data: ByteArray) = withContext(Dispatchers.IO) {
        val file = SavePaths.sramFile(localRoot, game)
        atomicWrite(file, data)
        val target = safTarget
        if (target != null) {
            runCatching {
                safBackend.writeBytes(
                    target.treeUri,
                    target.resolvePath(SavePaths.sramRelativePath(game.system, game.fileName)),
                    data,
                    "application/octet-stream",
                )
            }
        }
        Unit
    }

    override suspend fun readState(game: Game, slot: Int): ByteArray? = withContext(Dispatchers.IO) {
        val target = safTarget
        if (target != null) {
            safBackend.readBytes(target.treeUri, target.resolvePath(SavePaths.stateRelativePath(game.system, game.fileName, slot)))
                ?.takeIf { it.isNotEmpty() }
                ?.let { return@withContext it }
        }
        val file = SavePaths.stateFile(localRoot, game, slot)
        if (file.exists() && file.length() > 0L) file.readBytes() else null
    }

    override suspend fun writeState(
        game: Game,
        slot: Int,
        data: ByteArray,
        thumbnailPng: ByteArray?,
    ) = withContext(Dispatchers.IO) {
        val stateFile = SavePaths.stateFile(localRoot, game, slot)
        atomicWrite(stateFile, data)
        if (thumbnailPng != null && thumbnailPng.isNotEmpty()) {
            val thumbFile = SavePaths.thumbnailFile(localRoot, game, slot)
            atomicWrite(thumbFile, thumbnailPng)
        }
        val target = safTarget
        if (target != null) {
            runCatching {
                safBackend.writeBytes(
                    target.treeUri,
                    target.resolvePath(SavePaths.stateRelativePath(game.system, game.fileName, slot)),
                    data,
                    "application/octet-stream",
                )
                if (thumbnailPng != null && thumbnailPng.isNotEmpty()) {
                    safBackend.writeBytes(
                        target.treeUri,
                        target.resolvePath(SavePaths.thumbnailRelativePath(game.system, game.fileName, slot)),
                        thumbnailPng,
                        "image/png",
                    )
                }
            }
        }
        slotChangeSignal.tryEmit(Unit)
        Unit
    }

    override fun slots(game: Game): Flow<List<SlotInfo>> = slotChangeSignal
        .onStart { emit(Unit) }
        .map {
            withContext(Dispatchers.IO) {
                readSlotsBlocking(game)
            }
        }

    fun readSlotsBlocking(game: Game): List<SlotInfo> {
        val target = safTarget
        val out = mutableListOf<SlotInfo>()
        for (slot in AUTO_SLOT..MAX_MANUAL_SLOTS) {
            val stateFile = SavePaths.stateFile(localRoot, game, slot)
            val localExists = stateFile.exists() && stateFile.length() > 0L
            val localTime = if (localExists) stateFile.lastModified() else 0L

            val safTime = target?.let {
                runCatching {
                    safBackend.lastModified(
                        it.treeUri,
                        it.resolvePath(SavePaths.stateRelativePath(game.system, game.fileName, slot)),
                    )
                }.getOrNull()
            }

            if (localExists || safTime != null) {
                val thumbFile = SavePaths.thumbnailFile(localRoot, game, slot)
                val thumbUri = when {
                    thumbFile.exists() && thumbFile.length() > 0L -> Uri.fromFile(thumbFile).toString()
                    target != null -> runCatching {
                        safBackend.fileUri(
                            target.treeUri,
                            target.resolvePath(SavePaths.thumbnailRelativePath(game.system, game.fileName, slot)),
                        )
                    }.getOrNull()
                    else -> null
                }
                out += SlotInfo(
                    slot = slot,
                    savedAt = maxOf(localTime, safTime ?: 0L),
                    thumbnailUri = thumbUri,
                )
            }
        }
        return out
    }

    override suspend fun deleteState(game: Game, slot: Int) = withContext(Dispatchers.IO) {
        SavePaths.stateFile(localRoot, game, slot).delete()
        SavePaths.thumbnailFile(localRoot, game, slot).delete()
        val target = safTarget
        if (target != null) {
            runCatching {
                safBackend.delete(
                    target.treeUri,
                    target.resolvePath(SavePaths.stateRelativePath(game.system, game.fileName, slot)),
                )
                safBackend.delete(
                    target.treeUri,
                    target.resolvePath(SavePaths.thumbnailRelativePath(game.system, game.fileName, slot)),
                )
            }
        }
        slotChangeSignal.tryEmit(Unit)
        Unit
    }

    suspend fun writeScreenshot(game: Game, pngBytes: ByteArray): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val file = SavePaths.screenshotFile(localRoot, game, now)
        atomicWrite(file, pngBytes)
        val target = safTarget
        if (target != null) {
            runCatching {
                safBackend.writeBytes(
                    target.treeUri,
                    target.resolvePath(SavePaths.screenshotRelativePath(game.system, game.fileName, now)),
                    pngBytes,
                    "image/png",
                )
            }
        }
        Uri.fromFile(file).toString()
    }

    /** Returns lastModified timestamp of SRAM file if present, for resume comparison (SPEC §10). */
    fun sramLastModified(game: Game): Long? {
        val file = SavePaths.sramFile(localRoot, game)
        val localMod = if (file.exists() && file.length() > 0L) file.lastModified() else null
        val safMod = safTarget?.let {
            runCatching {
                safBackend.lastModified(
                    it.treeUri,
                    it.resolvePath(SavePaths.sramRelativePath(game.system, game.fileName)),
                )
            }.getOrNull()
        }
        return listOfNotNull(localMod, safMod).maxOrNull()
    }

    /** Returns lastModified timestamp of AUTO_SLOT state if present. */
    fun autoStateLastModified(game: Game): Long? {
        val file = SavePaths.stateFile(localRoot, game, AUTO_SLOT)
        val localMod = if (file.exists() && file.length() > 0L) file.lastModified() else null
        val safMod = safTarget?.let {
            runCatching {
                safBackend.lastModified(
                    it.treeUri,
                    it.resolvePath(SavePaths.stateRelativePath(game.system, game.fileName, AUTO_SLOT)),
                )
            }.getOrNull()
        }
        return listOfNotNull(localMod, safMod).maxOrNull()
    }

    override suspend fun exportAll(targetUri: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(targetUri)
            val outputStream = openOutputStream(uri)
                ?: throw IOException("Cannot open target URI for writing: $targetUri")
            var count = 0
            outputStream.use { rawOut ->
                ZipOutputStream(rawOut).use { zos ->
                    for (folderName in listOf("saves", "states", "screenshots")) {
                        val dir = File(localRoot, folderName)
                        if (!dir.exists()) continue
                        dir.walkTopDown().filter { it.isFile && !it.name.endsWith(".tmp") }.forEach { file ->
                            val rel = file.relativeTo(localRoot).invariantSeparatorsPath
                            val entry = ZipEntry(rel).apply { time = file.lastModified() }
                            zos.putNextEntry(entry)
                            file.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                            count++
                        }
                    }
                }
            }
            count
        }
    }

    override suspend fun importZip(sourceUri: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(sourceUri)
            val inputStream = openInputStream(uri)
                ?: throw IOException("Cannot open source URI for reading: $sourceUri")
            var imported = 0
            val canonicalRoot = localRoot.canonicalFile
            val targetSaf = safTarget
            inputStream.use { rawIn ->
                ZipInputStream(rawIn).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val name = entry.name.replace('\\', '/').trimStart('/')
                            val allowed = name.startsWith("saves/") ||
                                name.startsWith("states/") ||
                                name.startsWith("screenshots/")
                            if (allowed) {
                                val target = File(localRoot, name).canonicalFile
                                if (target.path.startsWith(canonicalRoot.path + File.separator)) {
                                    val entryTime = entry.time
                                    val shouldWrite = !target.exists() ||
                                        (entryTime > 0L && entryTime > target.lastModified())
                                    if (shouldWrite) {
                                        val bytes = zis.readBytes()
                                        atomicWrite(target, bytes)
                                        if (entryTime > 0L) {
                                            target.setLastModified(entryTime)
                                        }
                                        if (targetSaf != null) {
                                            val mime = if (name.endsWith(".png", ignoreCase = true)) {
                                                "image/png"
                                            } else {
                                                "application/octet-stream"
                                            }
                                            runCatching {
                                                safBackend.writeBytes(
                                                    targetSaf.treeUri,
                                                    targetSaf.resolvePath(name),
                                                    bytes,
                                                    mime,
                                                )
                                            }
                                        }
                                        imported++
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            if (imported > 0) slotChangeSignal.tryEmit(Unit)
            imported
        }
    }

    private fun fileFromUri(uri: Uri): File? = when (uri.scheme) {
        "file" -> runCatching { File(java.net.URI(uri.toString())) }.getOrNull()
            ?: uri.path?.let { File(it) }
        null -> uri.path?.let { File(it) }
        else -> null
    }

    private fun openInputStream(uri: Uri) = when (uri.scheme) {
        "file", null -> fileFromUri(uri)?.inputStream()
        else -> context.contentResolver.openInputStream(uri)
    }

    private fun openOutputStream(uri: Uri) = when (uri.scheme) {
        "file", null -> fileFromUri(uri)?.apply { parentFile?.mkdirs() }?.outputStream()
        else -> context.contentResolver.openOutputStream(uri, "wt")
    }

    companion object {
        const val DEFAULT_KHELA_SUBDIR = "khela"

        fun resolveSafRelativePath(relativePath: String, subFolder: String?): String {
            val cleanRel = relativePath.trimStart('/')
            val cleanSub = subFolder?.trim('/')?.ifBlank { null }
            return if (cleanSub != null) "$cleanSub/$cleanRel" else cleanRel
        }

        /**
         * Atomic write via sibling `.tmp` file + fsync + rename so a crash never leaves a half state.
         */
        fun atomicWrite(target: File, data: ByteArray) {
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, "${target.name}.${System.nanoTime()}.tmp")
            try {
                FileOutputStream(temp).use { fos ->
                    fos.write(data)
                    fos.flush()
                    runCatching { fos.fd.sync() }
                }
                if (!temp.renameTo(target)) {
                    if (target.exists() && !target.delete()) {
                        throw IOException("Could not replace existing file: ${target.absolutePath}")
                    }
                    if (!temp.renameTo(target)) {
                        throw IOException("Could not rename temp file ${temp.name} to ${target.name}")
                    }
                }
            } catch (e: Throwable) {
                temp.delete()
                throw e
            }
        }
    }
}
