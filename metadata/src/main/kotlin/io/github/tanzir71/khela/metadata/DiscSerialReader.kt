// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.metadata

import java.nio.ByteBuffer
import java.nio.ByteOrder

object DiscSerialReader {

    private val ps1BootRegex = Regex(
        """BOOT\s*=\s*cdrom[0-9]*:\\*(?:[^;\\\r\n]+\\)*([A-Za-z]{4})[_-]?(\d{3})\.?(\d{2})""",
        RegexOption.IGNORE_CASE,
    )

    private val ps1LooseSerialRegex = Regex(
        """\b(SLUS|SCUS|SLES|SCES|SLPS|SCPS|SLPM|SIPS|PAPX|PBPX|LSP)[_-]?(\d{3})\.?(\d{2})\b""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Parses a PlayStation `SYSTEM.CNF` text payload and returns normalized serial e.g. `SLUS-00594`.
     */
    fun parsePs1SystemCnf(text: String): String? {
        val match = ps1BootRegex.find(text) ?: ps1LooseSerialRegex.find(text) ?: return null
        val prefix = match.groupValues[1].uppercase()
        val p1 = match.groupValues[2]
        val p2 = match.groupValues[3]
        return "$prefix-$p1$p2"
    }

    /**
     * Parses a PSP binary `PARAM.SFO` payload (`\0PSF` magic) and extracts `DISC_ID`,
     * normalized to `XXXX-NNNNN` when 9 alphanumeric chars (e.g. `ULUS10041` -> `ULUS-10041`).
     */
    fun parsePspParamSfo(bytes: ByteArray): String? {
        val sfoOffset = findPsfMagic(bytes)
        if (sfoOffset < 0 || sfoOffset + 20 > bytes.size) return null
        val buf = ByteBuffer.wrap(bytes, sfoOffset, bytes.size - sfoOffset).order(ByteOrder.LITTLE_ENDIAN)
        // Skip magic (4) + version (4)
        buf.position(8)
        val keyTableOffset = buf.int
        val dataTableOffset = buf.int
        val entriesCount = buf.int
        if (entriesCount <= 0 || entriesCount > 512) return null

        for (i in 0 until entriesCount) {
            val entryPos = 20 + i * 16
            if (entryPos + 16 > buf.limit()) break
            buf.position(entryPos)
            val keyOffset = buf.short.toInt() and 0xFFFF
            buf.short // dataFmt
            val dataLen = buf.int
            buf.int // dataMaxLen
            val dataOffset = buf.int

            val absKeyStart = sfoOffset + keyTableOffset + keyOffset
            if (absKeyStart >= bytes.size) continue
            val key = readNullTerminatedAscii(bytes, absKeyStart)
            if (key == "DISC_ID") {
                val absDataStart = sfoOffset + dataTableOffset + dataOffset
                if (absDataStart >= bytes.size) continue
                val maxLen = dataLen.coerceAtMost(bytes.size - absDataStart).coerceAtLeast(0)
                val raw = readNullTerminatedAscii(bytes, absDataStart, maxLen).trim().uppercase()
                return normalizePspSerial(raw)
            }
        }
        return null
    }

    fun normalizePspSerial(raw: String): String {
        val clean = raw.replace("-", "").replace("_", "").uppercase()
        return if (clean.length == 9 && clean.take(4).all { it.isLetter() } && clean.drop(4).all { it.isDigit() }) {
            "${clean.take(4)}-${clean.drop(4)}"
        } else {
            raw.uppercase()
        }
    }

    /**
     * Scans a leading slice of a disc image (first ~2 MB) for PS1 `SYSTEM.CNF` or PSP `PARAM.SFO`
     * without ever hashing the full disc image.
     */
    fun extractSerialFromDiscHeader(headerBytes: ByteArray): Pair<String, Boolean>? {
        parsePspParamSfo(headerBytes)?.let { return it to true } // true = PSP
        val text = String(headerBytes, Charsets.ISO_8859_1)
        parsePs1SystemCnf(text)?.let { return it to false } // false = PS1
        return null
    }

    private fun findPsfMagic(bytes: ByteArray): Int {
        for (i in 0..bytes.size - 4) {
            if (bytes[i] == 0x00.toByte() &&
                bytes[i + 1] == 'P'.code.toByte() &&
                bytes[i + 2] == 'S'.code.toByte() &&
                bytes[i + 3] == 'F'.code.toByte()
            ) {
                return i
            }
        }
        return -1
    }

    private fun readNullTerminatedAscii(bytes: ByteArray, start: Int, maxLen: Int = 256): String {
        var end = start
        val limit = (start + maxLen).coerceAtMost(bytes.size)
        while (end < limit && bytes[end] != 0.toByte()) {
            end++
        }
        return String(bytes, start, end - start, Charsets.UTF_8)
    }
}
