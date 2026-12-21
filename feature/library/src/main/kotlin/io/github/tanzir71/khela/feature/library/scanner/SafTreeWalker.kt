// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.scanner

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import java.io.BufferedReader
import java.io.InputStreamReader

data class ScannedDoc(
    val documentId: String,
    val uri: Uri,
    val name: String,
    val relativePath: String,
    val parentRelativeDir: String,
    val size: Long,
    val lastModified: Long,
)

/**
 * Fast SAF directory traversal using [DocumentsContract] queries directly
 * (avoids DocumentFile.listFiles() per-file round-trips).
 */
class SafTreeWalker(
    private val contentResolver: ContentResolver,
) {
    private val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED,
    )

    fun walk(treeUri: Uri, onFileSeen: (Int) -> Unit = {}): List<ScannedDoc> {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val result = mutableListOf<ScannedDoc>()
        val queue = ArrayDeque<Pair<String, String>>()
        queue.add(rootDocId to "")
        var seen = 0

        while (queue.isNotEmpty()) {
            val (dirDocId, dirRelPath) = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
            contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else continue
                    if (name.startsWith(".")) continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else ""
                    val relPath = if (dirRelPath.isEmpty()) name else "$dirRelPath/$name"

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        // Skip khela's own save folder if located inside the games tree
                        if (dirRelPath.isEmpty() && name.equals("khela", ignoreCase = true)) continue
                        queue.addLast(docId to relPath)
                    } else {
                        val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                        val modified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        seen++
                        onFileSeen(seen)
                        result += ScannedDoc(
                            documentId = docId,
                            uri = docUri,
                            name = name,
                            relativePath = relPath,
                            parentRelativeDir = dirRelPath,
                            size = size,
                            lastModified = modified,
                        )
                    }
                }
            }
        }
        return result
    }

    /**
     * Filters out child disc files referenced by `.m3u` playlists and `.cue` sheets
     * so multi-disc and multi-track games appear as a single library entry.
     */
    fun filterGroupedDiscFiles(docs: List<ScannedDoc>): List<ScannedDoc> {
        val hiddenRelPaths = HashSet<String>()
        val cueFileRegex = Regex("""^\s*FILE\s+"([^"]+)"|^\s*FILE\s+(\S+)""", RegexOption.IGNORE_CASE)

        val byDir = docs.groupBy { it.parentRelativeDir }
        for ((dir, files) in byDir) {
            for (doc in files) {
                val ext = doc.name.substringAfterLast('.', "").lowercase()
                if (ext == "m3u") {
                    readLinesSafe(doc.uri).forEach { rawLine ->
                        val line = rawLine.trim()
                        if (line.isNotEmpty() && !line.startsWith("#")) {
                            val target = resolveRelative(dir, line)
                            hiddenRelPaths += target.lowercase()
                        }
                    }
                }
            }
            for (doc in files) {
                val ext = doc.name.substringAfterLast('.', "").lowercase()
                if (ext == "cue") {
                    readLinesSafe(doc.uri).forEach { rawLine ->
                        val match = cueFileRegex.find(rawLine)
                        val ref = match?.groupValues?.getOrNull(1)?.takeIf { it.isNotEmpty() }
                            ?: match?.groupValues?.getOrNull(2)?.takeIf { it.isNotEmpty() }
                        if (ref != null) {
                            val target = resolveRelative(dir, ref)
                            hiddenRelPaths += target.lowercase()
                        }
                    }
                }
            }
        }

        return docs.filter { doc ->
            val ext = doc.name.substringAfterLast('.', "").lowercase()
            if (doc.relativePath.lowercase() in hiddenRelPaths) return@filter false
            ext in SUPPORTED_EXTENSIONS
        }
    }

    private fun readLinesSafe(uri: Uri): List<String> = runCatching {
        contentResolver.openInputStream(uri)?.use { input ->
            BufferedReader(InputStreamReader(input)).readLines()
        } ?: emptyList()
    }.getOrDefault(emptyList())

    private fun resolveRelative(dir: String, ref: String): String {
        val cleaned = ref.replace('\\', '/').trimStart('/', '.')
        val normalized = if (cleaned.startsWith("/")) cleaned.drop(1) else cleaned
        return if (dir.isEmpty()) normalized else "$dir/$normalized"
    }

    companion object {
        val SUPPORTED_EXTENSIONS = setOf(
            "nes", "unf", "unif", "fds",
            "sfc", "smc", "fig", "swc",
            "gb", "gbc", "gba",
            "z64", "n64", "v64",
            "nds",
            "md", "gen", "smd", "sms", "gg",
            "pce", "ngp", "ngc", "ws", "wsc",
            "a26", "a78", "lnx",
            "cue", "chd", "m3u", "iso", "cso", "pbp", "bin",
            "zip", "7z",
        )
    }
}
