// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.scanner

import android.Manifest
import android.content.Context
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsProvider
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.tanzir71.khela.contracts.GameIdentifier
import io.github.tanzir71.khela.contracts.Identification
import io.github.tanzir71.khela.contracts.ScanFailure
import io.github.tanzir71.khela.contracts.ScanState
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.db.KhelaDatabase
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import io.github.tanzir71.khela.data.repository.RoomLibraryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLog
import java.io.File

@RunWith(RobolectricTestRunner::class)
class LibraryScannerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var db: KhelaDatabase
    private lateinit var repo: RoomLibraryRepository
    private lateinit var prefs: KhelaPreferences

    @Before
    fun setUp() {
        ShadowLog.stream = System.out
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, KhelaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = RoomLibraryRepository(db.gameDao())
        prefs = KhelaPreferences(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun scansThreeSystemsZipSevenZAndGroupsM3uWithTwoCuesAndRevokedPermissionMarksMissing() = runTest {
        val rootDir = tempFolder.newFolder("games")
        File(rootDir, "nes").mkdirs()
        File(rootDir, "snes").mkdirs()
        File(rootDir, "psx").mkdirs()

        // 3 systems: NES (.nes), SNES (.zip + .7z), PS1 (.m3u referencing 2 .cue files, each referencing a .bin)
        File(rootDir, "nes/240pee.nes").writeBytes(ByteArray(32) { 1 })
        File(rootDir, "snes/chrono.zip").writeBytes(ByteArray(48) { 2 })
        File(rootDir, "snes/metroid.7z").writeBytes(ByteArray(64) { 3 })

        val psxDir = File(rootDir, "psx")
        File(psxDir, "ff7.m3u").writeText("ff7_disc1.cue\nff7_disc2.cue\n")
        File(psxDir, "ff7_disc1.cue").writeText("FILE \"ff7_disc1.bin\" BINARY\n  TRACK 01 MODE2/2352\n")
        File(psxDir, "ff7_disc2.cue").writeText("FILE \"ff7_disc2.bin\" BINARY\n  TRACK 01 MODE2/2352\n")
        File(psxDir, "ff7_disc1.bin").writeBytes(ByteArray(128) { 4 })
        File(psxDir, "ff7_disc2.bin").writeBytes(ByteArray(128) { 5 })

        FakeDocsProvider.rootDir = rootDir
        val providerInfo = ProviderInfo().apply {
            authority = FakeDocsProvider.AUTHORITY
            exported = true
            grantUriPermissions = true
            readPermission = Manifest.permission.MANAGE_DOCUMENTS
            writePermission = Manifest.permission.MANAGE_DOCUMENTS
        }
        Robolectric.buildContentProvider(FakeDocsProvider::class.java)
            .create(providerInfo)

        val treeUri = DocumentsContract.buildTreeDocumentUri(FakeDocsProvider.AUTHORITY, "root")
        prefs.setGamesFolderUri(treeUri.toString())

        val fakeIdentifier = object : GameIdentifier {
            override suspend fun identify(fileUri: String, fileName: String): Identification {
                val lower = fileName.lowercase()
                val sys = when {
                    lower.endsWith(".nes") -> SystemId.NES
                    lower.endsWith(".zip") || lower.endsWith(".7z") -> SystemId.SNES
                    lower.endsWith(".m3u") -> SystemId.PSX
                    else -> null
                }
                return Identification(
                    system = sys,
                    title = fileName.substringBeforeLast('.'),
                    crc32 = if (sys != SystemId.PSX) 1234L else null,
                    serial = if (sys == SystemId.PSX) "SCUS-94163" else null,
                    region = "USA",
                    dbMatch = true,
                )
            }
        }

        val engine = LibraryScanEngine(context, prefs, db.gameDao(), repo, fakeIdentifier)
        val states = mutableListOf<ScanState>()
        val result = engine.runScan(onState = { states += it }, permissionOverride = { true })

        assertTrue("Expected Done, got $result", result is ScanState.Done)
        val done = result as ScanState.Done
        // 1 NES + 2 SNES (zip, 7z) + 1 PSX (m3u; 2 cues + 2 bins hidden) = 4 games
        assertEquals(4, done.gamesFound)
        assertEquals(0, done.unmatchedFiles)
        assertEquals(1, done.perSystem[SystemId.NES])
        assertEquals(2, done.perSystem[SystemId.SNES])
        assertEquals(1, done.perSystem[SystemId.PSX])

        val storedGames = repo.games.first()
        assertEquals(4, storedGames.size)
        assertTrue(storedGames.none { it.fileName.endsWith(".cue") || it.fileName.endsWith(".bin") })

        // Permission revoked -> Failed(PERMISSION_LOST) and all 4 games marked missing, NOT deleted
        val revoked = engine.runScan(onState = {}, permissionOverride = { false })
        assertEquals(ScanState.Failed(ScanFailure.PERMISSION_LOST), revoked)
        val afterRevoke = repo.games.first()
        assertEquals(4, afterRevoke.size)
        assertTrue(afterRevoke.all { it.isMissing })
    }
}

class FakeDocsProvider : DocumentsProvider() {
    override fun onCreate(): Boolean = true

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean =
        parentDocumentId == "root" || documentId == parentDocumentId || documentId.startsWith("$parentDocumentId/")

    override fun queryRoots(projection: Array<out String>?): Cursor =
        MatrixCursor(projection ?: arrayOf(DocumentsContract.Root.COLUMN_ROOT_ID))

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val cols = projection ?: DEFAULT_COLS
        val cursor = MatrixCursor(cols)
        val file = docIdToFile(documentId)
        addRow(cursor, cols, documentId, file)
        return cursor
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val cols = projection ?: DEFAULT_COLS
        val cursor = MatrixCursor(cols)
        val dir = docIdToFile(parentDocumentId)
        dir.listFiles()?.sortedBy { it.name }?.forEach { child ->
            val childId = if (parentDocumentId == "root") child.name else "$parentDocumentId/${child.name}"
            addRow(cursor, cols, childId, child)
        }
        return cursor
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor = ParcelFileDescriptor.open(docIdToFile(documentId), ParcelFileDescriptor.MODE_READ_ONLY)

    private fun docIdToFile(documentId: String): File =
        if (documentId == "root") rootDir else File(rootDir, documentId)

    private fun addRow(cursor: MatrixCursor, cols: Array<out String>, docId: String, file: File) {
        val row = cursor.newRow()
        for (col in cols) {
            when (col) {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID -> row.add(docId)
                DocumentsContract.Document.COLUMN_DISPLAY_NAME -> row.add(file.name)
                DocumentsContract.Document.COLUMN_MIME_TYPE -> row.add(
                    if (file.isDirectory) DocumentsContract.Document.MIME_TYPE_DIR else "application/octet-stream",
                )
                DocumentsContract.Document.COLUMN_SIZE -> row.add(file.length())
                DocumentsContract.Document.COLUMN_LAST_MODIFIED -> row.add(file.lastModified())
                else -> row.add(null)
            }
        }
    }

    companion object {
        const val AUTHORITY = "io.github.tanzir71.khela.test.docs"
        lateinit var rootDir: File
        private val DEFAULT_COLS = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
    }
}
