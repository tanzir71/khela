// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.metadata

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import io.github.tanzir71.khela.contracts.SystemId
import java.io.File

data class MetadataMatch(
    val system: SystemId,
    val name: String,
    val region: String?,
    val description: String?,
)

/**
 * Read-only wrapper around the build-time compiled `metadata.sqlite` asset.
 */
class MetadataDatabase(
    private val dbFileProvider: () -> File?,
) {
    private var db: SQLiteDatabase? = null

    private fun open(): SQLiteDatabase? {
        db?.let { if (it.isOpen) return it }
        val file = dbFileProvider() ?: return null
        if (!file.exists() || file.length() == 0L) return null
        return runCatching {
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY).also {
                db = it
            }
        }.getOrNull()
    }

    fun findByCrc(system: SystemId?, crc32: Long): MetadataMatch? {
        val database = open() ?: return null
        val sql = if (system != null) {
            "SELECT system, name, region, description FROM games_by_crc WHERE system = ? AND crc32 = ? LIMIT 1"
        } else {
            "SELECT system, name, region, description FROM games_by_crc WHERE crc32 = ? LIMIT 1"
        }
        val args = if (system != null) arrayOf(system.name, crc32.toString()) else arrayOf(crc32.toString())
        return database.rawQuery(sql, args).use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val sys = runCatching { SystemId.valueOf(cursor.getString(0)) }.getOrNull() ?: return@use null
            MetadataMatch(
                system = sys,
                name = cursor.getString(1),
                region = cursor.getString(2),
                description = cursor.getString(3),
            )
        }
    }

    fun findBySerial(system: SystemId?, serial: String): MetadataMatch? {
        val database = open() ?: return null
        val norm = serial.trim().uppercase()
        val sql = if (system != null) {
            "SELECT system, name, region, description FROM games_by_serial WHERE system = ? AND serial = ? LIMIT 1"
        } else {
            "SELECT system, name, region, description FROM games_by_serial WHERE serial = ? LIMIT 1"
        }
        val args = if (system != null) arrayOf(system.name, norm) else arrayOf(norm)
        return database.rawQuery(sql, args).use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val sys = runCatching { SystemId.valueOf(cursor.getString(0)) }.getOrNull() ?: return@use null
            MetadataMatch(
                system = sys,
                name = cursor.getString(1),
                region = cursor.getString(2),
                description = cursor.getString(3),
            )
        }
    }

    fun close() {
        runCatching { db?.close() }
        db = null
    }

    companion object {
        private const val ASSET_NAME = "metadata.sqlite"

        fun fromAssets(context: Context): MetadataDatabase = MetadataDatabase {
            val dest = File(context.filesDir, ASSET_NAME)
            if (!dest.exists() || dest.length() == 0L) {
                runCatching {
                    context.assets.open(ASSET_NAME).use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                }
            }
            if (dest.exists() && dest.length() > 0L) dest else null
        }
    }
}
