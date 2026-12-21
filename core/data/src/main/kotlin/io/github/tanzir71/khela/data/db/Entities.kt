// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "games",
    indices = [
        Index(value = ["relativePath", "fileSize"], unique = true),
        Index(value = ["system"]),
        Index(value = ["lastPlayedAt"]),
    ],
)
data class GameEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val relativePath: String,
    val fileSize: Long,
    val lastModified: Long,
    val system: String,
    val title: String,
    val fileUri: String,
    val fileName: String,
    val crc32: Long?,
    val serial: String?,
    val region: String?,
    val dbName: String?,
    val dbMatch: Boolean,
    val cachedCoverUri: String?,
    val isFavourite: Boolean = false,
    val lastPlayedAt: Long? = null,
    val playTimeSeconds: Long = 0L,
    val isMissing: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "play_sessions",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["gameId"])],
)
data class PlaySessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val gameId: Long,
    val startedAt: Long,
    val durationSeconds: Long,
)

@Entity(
    tableName = "cover_overrides",
    foreignKeys = [
        ForeignKey(
            entity = GameEntity::class,
            parentColumns = ["id"],
            childColumns = ["gameId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class CoverOverrideEntity(
    @PrimaryKey
    val gameId: Long,
    val imageUri: String,
)

@Entity(
    tableName = "unmatched_files",
    indices = [Index(value = ["fileUri"], unique = true)],
)
data class UnmatchedFileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val fileUri: String,
    val relativePath: String,
    val fileName: String,
    val fileSize: Long,
    val lastModified: Long,
)

data class GameWithCover(
    val id: Long,
    val relativePath: String,
    val fileSize: Long,
    val lastModified: Long,
    val system: String,
    val title: String,
    val fileUri: String,
    val fileName: String,
    val crc32: Long?,
    val serial: String?,
    val region: String?,
    val cachedCoverUri: String?,
    val overrideCoverUri: String?,
    val isFavourite: Boolean,
    val lastPlayedAt: Long?,
    val playTimeSeconds: Long,
    val isMissing: Boolean,
)

data class SystemCountRow(
    val system: String,
    val count: Int,
)
