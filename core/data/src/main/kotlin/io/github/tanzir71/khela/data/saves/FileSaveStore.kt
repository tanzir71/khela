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
 * Plain-file [SaveStore] supporting both app-private fallback (`filesDir/saves-root`)
 * and user-selected SAF document trees (wired in M7.2).
 */
class FileSaveStore(
    private val context: Context,
    private val localRoot: File = File(context.filesDir, "saves-root"),
) : SaveStore {

    private val _saveRoot = MutableStateFlow<String?>(null)
    override val saveRoot: Flow<String?> = _saveRoot.asStateFlow()

    private val slotChangeSignal = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    init {
        localRoot.mkdirs()
    }

    override suspend fun setSaveRoot(treeUri: String?) {
        _saveRoot.value = treeUri
        slotChangeSignal.tryEmit(Unit)
    }

    override suspend fun readSram(game: Game): ByteArray? = withContext(Dispatchers.IO) {
        val safUri = _saveRoot.value
        if (safUri != null) {
            readFromSaf(safUri, SavePaths.sramRelativePath(game.system, game.fileName))
                ?.let { return@withContext it }
        }
        val file = SavePaths.sramFile(localRoot, game)
        if (file.exists() && file.length() > 0L) file.readBytes() else null
    }

    override suspend fun writeSram(game: Game, data: ByteArray) = withContext(Dispatchers.IO) {
        val file = SavePaths.sramFile(localRoot, game)
        atomicWrite(file, data)
        val safUri = _saveRoot.value
        if (safUri != null) {
            runCatching {
                writeToSaf(safUri, SavePaths.sramRelativePath(game.system, game.fileName), data, "application/octet-stream")
            }
        }
        Unit
    }

    override suspend fun readState(game: Game, slot: Int): ByteArray? = withContext(Dispatchers.IO) {
        val safUri = _saveRoot.value
        if (safUri != null) {
            readFromSaf(safUri, SavePaths.stateRelativePath(game.system, game.fileName, slot))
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
        val safUri = _saveRoot.value
        if (safUri != null) {
            runCatching {
                writeToSaf(safUri, SavePaths.stateRelativePath(game.system, game.fileName, slot), data, "application/octet-stream")
                if (thumbnailPng != null && thumbnailPng.isNotEmpty()) {
                    writeToSaf(safUri, SavePaths.thumbnailRelativePath(game.system, game.fileName, slot), thumbnailPng, "image/png")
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
        val out = mutableListOf<SlotInfo>()
        for (slot in AUTO_SLOT..MAX_MANUAL_SLOTS) {
            val stateFile = SavePaths.stateFile(localRoot, game, slot)
            if (stateFile.exists() && stateFile.length() > 0L) {
                val thumbFile = SavePaths.thumbnailFile(localRoot, game, slot)
                val thumbUri = if (thumbFile.exists() && thumbFile.length() > 0L) {
                    Uri.fromFile(thumbFile).toString()
                } else {
                    null
                }
                out += SlotInfo(
                    slot = slot,
                    savedAt = stateFile.lastModified(),
                    thumbnailUri = thumbUri,
                )
            }
        }
        return out
    }

    override suspend fun deleteState(game: Game, slot: Int) = withContext(Dispatchers.IO) {
        SavePaths.stateFile(localRoot, game, slot).delete()
        SavePaths.thumbnailFile(localRoot, game, slot).delete()
        val safUri = _saveRoot.value
        if (safUri != null) {
            runCatching {
                deleteFromSaf(safUri, SavePaths.stateRelativePath(game.system, game.fileName, slot))
                deleteFromSaf(safUri, SavePaths.thumbnailRelativePath(game.system, game.fileName, slot))
            }
        }
        slotChangeSignal.tryEmit(Unit)
        Unit
    }

    suspend fun writeScreenshot(game: Game, pngBytes: ByteArray): String = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val file = SavePaths.screenshotFile(localRoot, game, now)
        atomicWrite(file, pngBytes)
        val safUri = _saveRoot.value
        if (safUri != null) {
            runCatching {
                writeToSaf(safUri, SavePaths.screenshotRelativePath(game.system, game.fileName, now), pngBytes, "image/png")
            }
        }
        Uri.fromFile(file).toString()
    }

    /** Returns lastModified timestamp of SRAM file if present, for resume comparison (SPEC §10). */
    fun sramLastModified(game: Game): Long? {
        val file = SavePaths.sramFile(localRoot, game)
        return if (file.exists() && file.length() > 0L) file.lastModified() else null
    }

    /** Returns lastModified timestamp of AUTO_SLOT state if present. */
    fun autoStateLastModified(game: Game): Long? {
        val file = SavePaths.stateFile(localRoot, game, AUTO_SLOT)
        return if (file.exists() && file.length() > 0L) file.lastModified() else null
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

    private fun readFromSaf(treeUri: String, relativePath: String): ByteArray? {
        val doc = findSafFile(treeUri, relativePath, create = false, mimeType = "application/octet-stream") ?: return null
        return context.contentResolver.openInputStream(doc.uri)?.use { it.readBytes() }
    }

    private fun writeToSaf(treeUri: String, relativePath: String, bytes: ByteArray, mimeType: String) {
        val doc = findSafFile(treeUri, relativePath, create = true, mimeType = mimeType) ?: return
        context.contentResolver.openOutputStream(doc.uri, "wt")?.use { it.write(bytes) }
    }

    private fun deleteFromSaf(treeUri: String, relativePath: String) {
        findSafFile(treeUri, relativePath, create = false, mimeType = "application/octet-stream")?.delete()
    }

    private fun findSafFile(
        treeUri: String,
        relativePath: String,
        create: Boolean,
        mimeType: String,
    ): DocumentFile? {
        var current = DocumentFile.fromTreeUri(context, Uri.parse(treeUri)) ?: return null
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
