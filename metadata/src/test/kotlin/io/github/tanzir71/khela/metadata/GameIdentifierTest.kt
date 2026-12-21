// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.metadata

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import io.github.tanzir71.khela.contracts.SystemId
import kotlinx.coroutines.test.runTest
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
class GameIdentifierTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun crcMatchesRawZipSevenZAndStripsInesHeader() {
        val body = "HELLO_NES_ROM_PAYLOAD".toByteArray(Charsets.US_ASCII)
        val expectedCrc = CRC32().apply { update(body) }.value

        // iNES 16-byte header + body
        val ines = ByteArray(16 + body.size)
        ines[0] = 'N'.code.toByte()
        ines[1] = 'E'.code.toByte()
        ines[2] = 'S'.code.toByte()
        ines[3] = 0x1A.toByte()
        System.arraycopy(body, 0, ines, 16, body.size)

        val rawResult = ArchiveCrcReader.computeCrcFromBytes(ines, "demo.nes")
        assertNotNull(rawResult)
        assertEquals(expectedCrc, rawResult!!.crc32)
        assertEquals(SystemId.NES, rawResult.detectedSystem)

        // Zip wrapping the iNES ROM
        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("demo.nes"))
                zos.write(ines)
                zos.closeEntry()
            }
            baos.toByteArray()
        }
        val zipResult = ArchiveCrcReader.computeCrcFromBytes(zipBytes, "demo.zip")
        assertNotNull(zipResult)
        assertEquals(expectedCrc, zipResult!!.crc32)
        assertEquals(SystemId.NES, zipResult.detectedSystem)

        // 7z wrapping the iNES ROM
        val sevenZFile = File(tempFolder.root, "demo.7z")
        SevenZOutputFile(sevenZFile).use { out ->
            val entry = out.createArchiveEntry(File("demo.nes"), "demo.nes")
            out.putArchiveEntry(entry)
            out.write(ines)
            out.closeArchiveEntry()
        }
        val sevenZResult = ArchiveCrcReader.computeCrcFromBytes(sevenZFile.readBytes(), "demo.7z")
        assertNotNull(sevenZResult)
        assertEquals(expectedCrc, sevenZResult!!.crc32)
        assertEquals(SystemId.NES, sevenZResult.detectedSystem)
    }

    @Test
    fun parsesPs1SystemCnfSerial() {
        val cnf = """
            BOOT = cdrom:\SLUS_005.94;1
            TCB = 4
            EVENT = 10
            STACK = 801FFFF0
        """.trimIndent()
        assertEquals("SLUS-00594", DiscSerialReader.parsePs1SystemCnf(cnf))
    }

    @Test
    fun parsesPspParamSfoDiscId() {
        val sfo = buildMinimalParamSfo("DISC_ID", "ULUS10041")
        assertEquals("ULUS-10041", DiscSerialReader.parsePspParamSfo(sfo))
    }

    @Test
    fun identifiesFixtureFromMetadataDbAndFallsBackFor240pTestMini() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(tempFolder.root, "test-meta.sqlite")
        val payload = byteArrayOf(0x11, 0x22, 0x33, 0x44, 0x55)
        val crc = CRC32().apply { update(payload) }.value

        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { db ->
            db.execSQL("CREATE TABLE games_by_crc (system TEXT NOT NULL, crc32 INTEGER NOT NULL, name TEXT NOT NULL, region TEXT, description TEXT)")
            db.execSQL("CREATE TABLE games_by_serial (system TEXT NOT NULL, serial TEXT NOT NULL, name TEXT NOT NULL, region TEXT, description TEXT)")
            db.execSQL(
                "INSERT INTO games_by_crc(system, crc32, name, region, description) VALUES (?, ?, ?, ?, ?)",
                arrayOf<Any>("GBA", crc, "Fixture Quest (USA)", "USA", "A test fixture"),
            )
        }

        val metadataDb = MetadataDatabase { dbFile }
        val identifier = DefaultGameIdentifier(context, metadataDb)

        val gbaFile = File(tempFolder.root, "fixture.gba").apply { writeBytes(payload) }
        val matched = identifier.identify(gbaFile.toURI().toString(), gbaFile.name)
        assertEquals(SystemId.GBA, matched.system)
        assertEquals("Fixture Quest", matched.title)
        assertEquals("USA", matched.region)
        assertEquals(crc, matched.crc32)
        assertTrue(matched.dbMatch)

        // 240p-test-mini NES ROM (use real downloaded ROM if present, else synthetic iNES)
        val real240p = File("build/testroms/240pee.nes").takeIf { it.exists() }
            ?: File("../build/testroms/240pee.nes").takeIf { it.exists() }
            ?: File(tempFolder.root, "240pee.nes").apply {
                writeBytes(byteArrayOf('N'.code.toByte(), 'E'.code.toByte(), 'S'.code.toByte(), 0x1A, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0x4C, 0x00, 0x80.toByte()))
            }

        val nesId = identifier.identify(real240p.toURI().toString(), real240p.name)
        assertEquals(SystemId.NES, nesId.system)
        assertNotNull(nesId.crc32)
        assertNull(nesId.serial)
        assertFalse(nesId.dbMatch)
        assertEquals("240pee", nesId.title)
        metadataDb.close()
    }

    private fun buildMinimalParamSfo(key: String, value: String): ByteArray {
        val keyBytes = (key + "\u0000").toByteArray(Charsets.US_ASCII)
        val valBytes = (value + "\u0000").toByteArray(Charsets.UTF_8)
        val keyTableOffset = 20 + 16
        val dataTableOffset = keyTableOffset + ((keyBytes.size + 3) and 3.inv())
        val total = dataTableOffset + valBytes.size
        val buf = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(0x00)
        buf.put('P'.code.toByte())
        buf.put('S'.code.toByte())
        buf.put('F'.code.toByte())
        buf.putInt(0x00000101) // version
        buf.putInt(keyTableOffset)
        buf.putInt(dataTableOffset)
        buf.putInt(1) // 1 entry
        // Entry 0
        buf.putShort(0) // keyOffset
        buf.putShort(0x0204) // UTF-8 null-terminated
        buf.putInt(valBytes.size)
        buf.putInt(valBytes.size)
        buf.putInt(0) // dataOffset
        buf.position(keyTableOffset)
        buf.put(keyBytes)
        buf.position(dataTableOffset)
        buf.put(valBytes)
        return buf.array()
    }
}
