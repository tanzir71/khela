// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tanzir71.khela.contracts.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.net.URI
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stages ROMs and disc sets (with `.m3u` / `.cue` siblings) into `cacheDir/run/<gameId>/`
 * with LRU eviction capped at 4 GB (SPEC §6).
 */
@Singleton
class RunCacheManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val cacheRoot: File
        get() = File(context.cacheDir, "run").apply { mkdirs() }

    suspend fun stageGame(game: Game): File = withContext(Dispatchers.IO) {
        evictIfNeeded()
        val gameDir = File(cacheRoot, game.id.value.toString()).apply { mkdirs() }
        val ext = game.fileName.substringAfterLast('.', "").lowercase()

        val staged = when (ext) {
            "zip" -> stageZip(game, gameDir)
            "7z" -> stageSevenZ(game, gameDir)
            "m3u", "cue" -> stageDiscSet(game, gameDir)
            else -> stageSingleFile(game, gameDir)
        }
        gameDir.setLastModified(System.currentTimeMillis())
        staged
    }

    private fun stageSingleFile(game: Game, gameDir: File): File {
        val safeName = sanitizeLeaf(game.fileName)
        val target = File(gameDir, safeName)
        if (target.exists() && target.length() > 0L) return target
        openInputStream(game.fileUri).use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        return target
    }

    private fun stageZip(game: Game, gameDir: File): File {
        // Reuse already extracted ROM if present
        gameDir.listFiles()?.firstOrNull { it.isFile && it.length() > 0L }?.let { return it }
        openInputStream(game.fileUri).use { raw ->
            ZipInputStream(raw).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && !entry.name.endsWith(".txt", ignoreCase = true)) {
                        val leaf = sanitizeLeaf(entry.name)
                        val out = File(gameDir, leaf)
                        out.outputStream().use { fos -> zis.copyTo(fos) }
                        return out
                    }
                    entry = zis.nextEntry
                }
            }
        }
        throw IOException("Zip archive contains no ROM entry: ${game.fileName}")
    }

    private fun stageSevenZ(game: Game, gameDir: File): File {
        gameDir.listFiles()?.firstOrNull { it.isFile && it.length() > 0L }?.let { return it }
        val bytes = openInputStream(game.fileUri).use { it.readBytes() }
        SeekableInMemoryByteChannel(bytes).use { channel ->
            SevenZFile.builder().setSeekableByteChannel(channel).get().use { sevenZ ->
                var entry = sevenZ.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && !entry.name.endsWith(".txt", ignoreCase = true)) {
                        val leaf = sanitizeLeaf(entry.name)
                        val out = File(gameDir, leaf)
                        out.outputStream().use { fos ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val n = sevenZ.read(buf)
                                if (n <= 0) break
                                fos.write(buf, 0, n)
                            }
                        }
                        return out
                    }
                    entry = sevenZ.nextEntry
                }
            }
        }
        throw IOException("7z archive contains no ROM entry: ${game.fileName}")
    }

    private fun stageDiscSet(game: Game, gameDir: File): File {
        val mainFile = stageSingleFile(game, gameDir)
        val uri = Uri.parse(game.fileUri)
        if (uri.scheme == "content") {
            copySafSiblings(uri, mainFile, gameDir)
        } else if (uri.scheme == "file" || uri.scheme == null) {
            val sourceParent = runCatching {
                if (uri.scheme == "file") File(URI(game.fileUri)).parentFile else File(game.fileUri).parentFile
            }.getOrNull()
            if (sourceParent != null) {
                for (ref in parseReferencedFiles(mainFile)) {
                    val sibling = File(sourceParent, ref)
                    if (sibling.exists() && sibling.isFile) {
                        val dest = File(gameDir, sanitizeLeaf(ref))
                        if (!dest.exists()) sibling.copyTo(dest, overwrite = true)
                        if (dest.extension.equals("cue", ignoreCase = true)) {
                            for (track in parseReferencedFiles(dest)) {
                                val trackSrc = File(sourceParent, track)
                                val trackDst = File(gameDir, sanitizeLeaf(track))
                                if (trackSrc.exists() && !trackDst.exists()) {
                                    trackSrc.copyTo(trackDst, overwrite = true)
                                }
                            }
                        }
                    }
                }
            }
        }
        return mainFile
    }

    private fun copySafSiblings(docUri: Uri, mainFile: File, gameDir: File) {
        val needed = LinkedHashSet<String>()
        needed.addAll(parseReferencedFiles(mainFile))
        if (needed.isEmpty()) return

        val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(docUri) }.getOrNull() ?: return
        val docId = runCatching { DocumentsContract.getDocumentId(docUri) }.getOrNull() ?: return
        val parentDocId = docId.substringBeforeLast('/', treeDocId)
        val treeUri = DocumentsContract.buildTreeDocumentUri(docUri.authority, treeDocId)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)

        val siblingUris = HashMap<String, Uri>()
        val proj = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        )
        runCatching {
            context.contentResolver.query(childrenUri, proj, null, null)?.use { c ->
                val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (c.moveToNext()) {
                    val cid = c.getString(idIdx) ?: continue
                    val cname = c.getString(nameIdx) ?: continue
                    siblingUris[cname.lowercase()] = DocumentsContract.buildDocumentUriUsingTree(treeUri, cid)
                }
            }
        }

        val queue = ArrayDeque(needed)
        val copied = HashSet<String>()
        while (queue.isNotEmpty()) {
            val ref = sanitizeLeaf(queue.removeFirst())
            val key = ref.lowercase()
            if (!copied.add(key)) continue
            val sibUri = siblingUris[key] ?: continue
            val dest = File(gameDir, ref)
            if (!dest.exists()) {
                runCatching {
                    context.contentResolver.openInputStream(sibUri)?.use { input ->
                        dest.outputStream().use { out -> input.copyTo(out) }
                    }
                }
            }
            if (dest.exists() && dest.extension.equals("cue", ignoreCase = true)) {
                parseReferencedFiles(dest).forEach { queue.addLast(it) }
            }
        }
    }

    private fun parseReferencedFiles(file: File): List<String> {
        val ext = file.extension.lowercase()
        val cueRegex = Regex("""^\s*FILE\s+"([^"]+)"|^\s*FILE\s+(\S+)""", RegexOption.IGNORE_CASE)
        return runCatching {
            BufferedReader(InputStreamReader(file.inputStream())).use { br ->
                br.readLines().mapNotNull { raw ->
                    val line = raw.trim()
                    if (line.isEmpty() || line.startsWith("#")) return@mapNotNull null
                    if (ext == "m3u") {
                        line
                    } else if (ext == "cue") {
                        val m = cueRegex.find(line)
                        m?.groupValues?.getOrNull(1)?.takeIf { it.isNotEmpty() }
                            ?: m?.groupValues?.getOrNull(2)?.takeIf { it.isNotEmpty() }
                    } else {
                        null
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun openInputStream(fileUri: String): InputStream {
        val uri = Uri.parse(fileUri)
        return when (uri.scheme) {
            "file" -> File(URI(fileUri)).inputStream()
            null -> File(fileUri).inputStream()
            else -> context.contentResolver.openInputStream(uri)
                ?: throw IOException("Unable to open SAF URI: $fileUri")
        }
    }

    private fun sanitizeLeaf(name: String): String =
        name.substringAfterLast('/').substringAfterLast('\\').ifBlank { "rom.bin" }

    internal fun evictIfNeeded(maxBytes: Long = MAX_CACHE_BYTES) {
        val dirs = cacheRoot.listFiles()?.filter { it.isDirectory } ?: return
        var total = dirs.sumOf { dirSize(it) }
        if (total <= maxBytes) return
        val oldestFirst = dirs.sortedBy { it.lastModified() }
        for (dir in oldestFirst) {
            if (total <= maxBytes) break
            val size = dirSize(dir)
            dir.deleteRecursively()
            total -= size
        }
    }

    private fun dirSize(dir: File): Long =
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    companion object {
        const val MAX_CACHE_BYTES: Long = 4L * 1024L * 1024L * 1024L
    }
}
