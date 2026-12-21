// SPDX-License-Identifier: GPL-3.0-or-later
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.sql.DriverManager

buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("org.xerial:sqlite-jdbc:3.49.1.0")
    }
}

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "io.github.tanzir71.khela.metadata"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    api(project(":core:contracts"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.commons.compress)
    implementation(libs.tukaani.xz)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}

val libretroDbCommit = "2e90a30e1d9c97d254d4a8cf1a73c0c92a33c6d8"

val buildMetadataDb = tasks.register("buildMetadataDb") {
    group = "khela"
    description = "Download pinned libretro-database RDB files and compile src/main/assets/metadata.sqlite."
    val cacheDir = layout.buildDirectory.dir("rdb-cache/$libretroDbCommit")
    val outFile = file("src/main/assets/metadata.sqlite")
    outputs.file(outFile)

    doLast {
        if (outFile.exists() && outFile.length() > 10_000L) {
            logger.lifecycle("metadata.sqlite already exists (${outFile.length()} bytes); skipping rebuild.")
            return@doLast
        }
        val rdbCache = cacheDir.get().asFile.apply { mkdirs() }
        outFile.parentFile.mkdirs()
        val tempDb = File(outFile.parentFile, "metadata.sqlite.tmp").apply { if (exists()) delete() }

        val systems = listOf(
            "NES" to "Nintendo - Nintendo Entertainment System",
            "SNES" to "Nintendo - Super Nintendo Entertainment System",
            "GB" to "Nintendo - Game Boy",
            "GBC" to "Nintendo - Game Boy Color",
            "GBA" to "Nintendo - Game Boy Advance",
            "N64" to "Nintendo - Nintendo 64",
            "NDS" to "Nintendo - Nintendo DS",
            "MEGADRIVE" to "Sega - Mega Drive - Genesis",
            "MASTER_SYSTEM" to "Sega - Master System - Mark III",
            "GAME_GEAR" to "Sega - Game Gear",
            "SEGA_CD" to "Sega - Mega-CD - Sega CD",
            "PSX" to "Sony - PlayStation",
            "PSP" to "Sony - PlayStation Portable",
            "PCE" to "NEC - PC Engine - TurboGrafx 16",
            "NGP" to "SNK - Neo Geo Pocket Color",
            "WONDERSWAN" to "Bandai - WonderSwan Color",
            "ATARI2600" to "Atari - 2600",
            "ATARI7800" to "Atari - 7800",
            "LYNX" to "Atari - Lynx",
            "ARCADE" to "FBNeo - Arcade Games",
        )

        Class.forName("org.sqlite.JDBC")
        DriverManager.getConnection("jdbc:sqlite:${tempDb.absolutePath}").use { conn ->
            conn.createStatement().use { st ->
                st.execute("PRAGMA journal_mode = OFF")
                st.execute("PRAGMA synchronous = OFF")
            }
            conn.autoCommit = false
            conn.createStatement().use { st ->
                st.execute(
                    """
                    CREATE TABLE games_by_crc (
                        system TEXT NOT NULL,
                        crc32 INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        region TEXT,
                        description TEXT
                    )
                    """.trimIndent()
                )
                st.execute(
                    """
                    CREATE TABLE games_by_serial (
                        system TEXT NOT NULL,
                        serial TEXT NOT NULL,
                        name TEXT NOT NULL,
                        region TEXT,
                        description TEXT
                    )
                    """.trimIndent()
                )
                st.execute("CREATE TABLE meta (k TEXT PRIMARY KEY, v TEXT NOT NULL)")
                st.execute("INSERT INTO meta(k, v) VALUES ('libretro_db_commit', '$libretroDbCommit')")
            }

            val insertCrc = conn.prepareStatement(
                "INSERT INTO games_by_crc(system, crc32, name, region, description) VALUES (?, ?, ?, ?, ?)"
            )
            val insertSerial = conn.prepareStatement(
                "INSERT INTO games_by_serial(system, serial, name, region, description) VALUES (?, ?, ?, ?, ?)"
            )

            var crcCount = 0
            var serialCount = 0

            for ((systemId, dbName) in systems) {
                val rdbFile = File(rdbCache, "$systemId.rdb")
                if (!rdbFile.exists() || rdbFile.length() == 0L) {
                    val encoded = URLEncoder.encode("$dbName.rdb", "UTF-8").replace("+", "%20")
                    val url = "https://raw.githubusercontent.com/libretro/libretro-database/$libretroDbCommit/rdb/$encoded"
                    logger.lifecycle("Downloading $dbName.rdb...")
                    try {
                        URI(url).toURL().openStream().use { input ->
                            rdbFile.outputStream().use { output -> input.copyTo(output) }
                        }
                    } catch (e: Exception) {
                        logger.warn("Failed to download $url: ${e.message}")
                        continue
                    }
                }
                val records = parseRdbFile(rdbFile.readBytes())
                for (rec in records) {
                    val name = rec["name"] as? String ?: continue
                    val region = rec["region"] as? String
                    val description = rec["description"] as? String
                    val crcBytes = rec["crc"] as? ByteArray
                    if (crcBytes != null && crcBytes.size == 4) {
                        val crcVal = ((crcBytes[0].toLong() and 0xFF) shl 24) or
                            ((crcBytes[1].toLong() and 0xFF) shl 16) or
                            ((crcBytes[2].toLong() and 0xFF) shl 8) or
                            (crcBytes[3].toLong() and 0xFF)
                        insertCrc.setString(1, systemId)
                        insertCrc.setLong(2, crcVal)
                        insertCrc.setString(3, name)
                        insertCrc.setString(4, region)
                        insertCrc.setString(5, description)
                        insertCrc.addBatch()
                        crcCount++
                    }
                    val rawSerial = when (val s = rec["serial"]) {
                        is String -> s
                        is ByteArray -> String(s, Charsets.UTF_8)
                        else -> null
                    }
                    val serial = rawSerial?.trim()?.replace("\u0000", "")?.uppercase()
                    if (!serial.isNullOrEmpty()) {
                        insertSerial.setString(1, systemId)
                        insertSerial.setString(2, serial)
                        insertSerial.setString(3, name)
                        insertSerial.setString(4, region)
                        insertSerial.setString(5, description)
                        insertSerial.addBatch()
                        serialCount++
                    }
                }
                insertCrc.executeBatch()
                insertSerial.executeBatch()
            }

            conn.createStatement().use { st ->
                st.execute("CREATE INDEX idx_crc_sys ON games_by_crc(system, crc32)")
                st.execute("CREATE INDEX idx_crc_all ON games_by_crc(crc32)")
                st.execute("CREATE INDEX idx_serial_sys ON games_by_serial(system, serial)")
            }
            conn.commit()
            logger.lifecycle("Built metadata.sqlite: $crcCount CRC rows, $serialCount serial rows.")
        }

        if (outFile.exists()) outFile.delete()
        check(tempDb.renameTo(outFile)) { "Failed to move temp metadata.sqlite into place" }
    }
}

fun parseRdbFile(bytes: ByteArray): List<Map<String, Any?>> {
    if (bytes.size < 16) return emptyList()
    val header = String(bytes, 0, 7, Charsets.US_ASCII)
    if (header != "RARCHDB") return emptyList()
    val dis = DataInputStream(ByteArrayInputStream(bytes))
    dis.skipBytes(8)
    val metadataOffset = dis.readLong()
    val limit = if (metadataOffset in 16L..bytes.size.toLong()) metadataOffset.toInt() else bytes.size
    val reader = MsgPackReader(bytes, 16, limit)
    val results = mutableListOf<Map<String, Any?>>()
    while (reader.hasRemaining()) {
        val obj = reader.readValue() ?: break
        @Suppress("UNCHECKED_CAST")
        if (obj is Map<*, *>) {
            results += obj as Map<String, Any?>
        }
    }
    return results
}

class MsgPackReader(
    private val data: ByteArray,
    private var pos: Int,
    private val limit: Int,
) {
    fun hasRemaining(): Boolean = pos < limit

    private fun readU8(): Int = if (pos < limit) data[pos++].toInt() and 0xFF else -1

    private fun readU16(): Int {
        val b1 = readU8()
        val b2 = readU8()
        return (b1 shl 8) or b2
    }

    private fun readU32(): Long {
        val b1 = readU8().toLong()
        val b2 = readU8().toLong()
        val b3 = readU8().toLong()
        val b4 = readU8().toLong()
        return (b1 shl 24) or (b2 shl 16) or (b3 shl 8) or b4
    }

    private fun readBytes(len: Int): ByteArray {
        val safeLen = len.coerceAtLeast(0).coerceAtMost(limit - pos)
        val out = data.copyOfRange(pos, pos + safeLen)
        pos += safeLen
        return out
    }

    fun readValue(): Any? {
        if (pos >= limit) return null
        val b = readU8()
        return when {
            b in 0x00..0x7F -> b.toLong()
            b in 0x80..0x8F -> readMap(b and 0x0F)
            b in 0x90..0x9F -> readArray(b and 0x0F)
            b in 0xA0..0xBF -> String(readBytes(b and 0x1F), Charsets.UTF_8)
            b == 0xC0 -> null
            b == 0xC2 -> false
            b == 0xC3 -> true
            b == 0xC4 -> readBytes(readU8())
            b == 0xC5 -> readBytes(readU16())
            b == 0xC6 -> readBytes(readU32().toInt())
            b == 0xCA -> { pos += 4; 0f }
            b == 0xCB -> { pos += 8; 0.0 }
            b == 0xCC -> readU8().toLong()
            b == 0xCD -> readU16().toLong()
            b == 0xCE -> readU32()
            b == 0xCF -> { pos += 8; 0L }
            b == 0xD0 -> readU8().toByte().toLong()
            b == 0xD1 -> readU16().toShort().toLong()
            b == 0xD2 -> readU32().toInt().toLong()
            b == 0xD3 -> { pos += 8; 0L }
            b == 0xD9 -> String(readBytes(readU8()), Charsets.UTF_8)
            b == 0xDA -> String(readBytes(readU16()), Charsets.UTF_8)
            b == 0xDB -> String(readBytes(readU32().toInt()), Charsets.UTF_8)
            b == 0xDC -> readArray(readU16())
            b == 0xDD -> readArray(readU32().toInt())
            b == 0xDE -> readMap(readU16())
            b == 0xDF -> readMap(readU32().toInt())
            b in 0xE0..0xFF -> b.toByte().toLong()
            else -> null
        }
    }

    private fun readArray(size: Int): List<Any?> {
        val list = ArrayList<Any?>(size.coerceAtMost(1024))
        repeat(size) { list += readValue() }
        return list
    }

    private fun readMap(size: Int): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>(size.coerceAtMost(64))
        repeat(size) {
            val k = readValue()?.toString() ?: ""
            val v = readValue()
            map[k] = v
        }
        return map
    }
}

tasks.matching {
    (it.name.startsWith("merge") && it.name.endsWith("Assets")) ||
        it.name.contains("lint", ignoreCase = true)
}.configureEach {
    dependsOn(buildMetadataDb)
}
