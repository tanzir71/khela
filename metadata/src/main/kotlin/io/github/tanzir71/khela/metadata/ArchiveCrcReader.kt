// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.metadata

import io.github.tanzir71.khela.contracts.SystemId
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.CRC32
import java.util.zip.ZipInputStream

data class ExtractedCrc(
    val crc32: Long,
    val innerFileName: String,
    val detectedSystem: SystemId?,
)

object ArchiveCrcReader {

    /**
     * Computes header-normalized CRC32 for a cartridge ROM (raw, .zip, or .7z).
     */
    fun computeCrcFromBytes(bytes: ByteArray, fileName: String): ExtractedCrc? {
        val ext = RomExtensionMapper.extensionOf(fileName)
        return when (ext) {
            "zip" -> computeFromZip(ByteArrayInputStream(bytes))
            "7z" -> computeFromSevenZ(bytes)
            else -> {
                val system = RomExtensionMapper.systemFromExtension(ext)
                val crc = computePayloadCrc(bytes, ext)
                ExtractedCrc(crc32 = crc, innerFileName = fileName, detectedSystem = system)
            }
        }
    }

    fun computeCrcFromStream(stream: InputStream, fileName: String, maxBytes: Long = 64L * 1024 * 1024): ExtractedCrc? {
        val ext = RomExtensionMapper.extensionOf(fileName)
        return when (ext) {
            "zip" -> computeFromZip(stream)
            "7z" -> {
                val bytes = stream.readBytes()
                if (bytes.size > maxBytes) return null
                computeFromSevenZ(bytes)
            }
            else -> {
                val bytes = stream.readBytes()
                if (bytes.size > maxBytes) return null
                val system = RomExtensionMapper.systemFromExtension(ext)
                ExtractedCrc(
                    crc32 = computePayloadCrc(bytes, ext),
                    innerFileName = fileName,
                    detectedSystem = system,
                )
            }
        }
    }

    private fun computeFromZip(stream: InputStream): ExtractedCrc? {
        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val innerName = entry.name.substringAfterLast('/')
                    val innerExt = RomExtensionMapper.extensionOf(innerName)
                    val sys = RomExtensionMapper.systemFromExtension(innerExt)
                    if (sys != null || !innerName.endsWith(".txt", ignoreCase = true)) {
                        val payload = zis.readBytes()
                        return ExtractedCrc(
                            crc32 = computePayloadCrc(payload, innerExt),
                            innerFileName = innerName,
                            detectedSystem = sys,
                        )
                    }
                }
                entry = zis.nextEntry
            }
        }
        return null
    }

    private fun computeFromSevenZ(archiveBytes: ByteArray): ExtractedCrc? {
        SeekableInMemoryByteChannel(archiveBytes).use { channel ->
            SevenZFile.builder().setSeekableByteChannel(channel).get().use { sevenZ ->
                var entry = sevenZ.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val innerName = entry.name.substringAfterLast('/')
                        val innerExt = RomExtensionMapper.extensionOf(innerName)
                        val sys = RomExtensionMapper.systemFromExtension(innerExt)
                        if (sys != null || !innerName.endsWith(".txt", ignoreCase = true)) {
                            val size = entry.size.toInt().coerceAtLeast(0)
                            val payload = ByteArray(size)
                            var offset = 0
                            while (offset < size) {
                                val read = sevenZ.read(payload, offset, size - offset)
                                if (read <= 0) break
                                offset += read
                            }
                            return ExtractedCrc(
                                crc32 = computePayloadCrc(payload, innerExt),
                                innerFileName = innerName,
                                detectedSystem = sys,
                            )
                        }
                    }
                    entry = sevenZ.nextEntry
                }
            }
        }
        return null
    }

    /**
     * Applies libretro-database header-stripping conventions before CRC32:
     * - NES iNES ("NES\u001A"): skip 16-byte header
     * - SNES copier header (size % 1024 == 512): skip 512-byte header
     * - Atari 7800 .a78 ("ATARI7800" at offset 1): skip 128-byte header
     * - Atari Lynx .lnx ("LYNX" at offset 0): skip 64-byte header
     */
    fun computePayloadCrc(bytes: ByteArray, ext: String): Long {
        val offset = headerSkipOffset(bytes, ext)
        val crc = CRC32()
        crc.update(bytes, offset, bytes.size - offset)
        return crc.value
    }

    fun headerSkipOffset(bytes: ByteArray, ext: String): Int {
        val lower = ext.lowercase()
        if (lower == "nes" && bytes.size > 16 &&
            bytes[0] == 'N'.code.toByte() &&
            bytes[1] == 'E'.code.toByte() &&
            bytes[2] == 'S'.code.toByte() &&
            bytes[3] == 0x1A.toByte()
        ) {
            return 16
        }
        if ((lower == "smc" || lower == "sfc" || lower == "swc" || lower == "fig") &&
            bytes.size > 512 && bytes.size % 1024 == 512
        ) {
            return 512
        }
        if (lower == "a78" && bytes.size > 128 &&
            String(bytes, 1, 9, Charsets.US_ASCII) == "ATARI7800"
        ) {
            return 128
        }
        if (lower == "lnx" && bytes.size > 64 &&
            String(bytes, 0, 4, Charsets.US_ASCII) == "LYNX"
        ) {
            return 64
        }
        return 0
    }
}
