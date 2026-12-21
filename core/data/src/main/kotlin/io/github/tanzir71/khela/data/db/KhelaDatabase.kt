// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        GameEntity::class,
        PlaySessionEntity::class,
        CoverOverrideEntity::class,
        UnmatchedFileEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KhelaDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
}
