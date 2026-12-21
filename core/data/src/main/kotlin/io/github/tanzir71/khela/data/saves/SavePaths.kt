// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.saves

import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.SystemId
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure path builder for the public plain-file layout in contracts/Saves.kt.
 *
 *   <root>/saves/<system.folder>/<fileNameWithoutExt>.srm
 *   <root>/states/<system.folder>/<fileNameWithoutExt>.<slot>.state
 *   <root>/states/<system.folder>/<fileNameWithoutExt>.<slot>.png
 *   <root>/screenshots/<system.folder>/<fileNameWithoutExt>-<yyyyMMdd-HHmmss>.png
 */
object SavePaths {

    fun baseName(fileName: String): String {
        val leaf = fileName.substringAfterLast('/').substringAfterLast('\\')
        val dot = leaf.lastIndexOf('.')
        val raw = if (dot > 0) leaf.substring(0, dot) else leaf
        return raw.replace(Regex("[/\\\\:*?\"<>|]"), "_").ifBlank { "game" }
    }

    fun sramRelativePath(system: SystemId, fileName: String): String =
        "saves/${system.folder}/${baseName(fileName)}.srm"

    fun stateRelativePath(system: SystemId, fileName: String, slot: Int): String =
        "states/${system.folder}/${baseName(fileName)}.$slot.state"

    fun thumbnailRelativePath(system: SystemId, fileName: String, slot: Int): String =
        "states/${system.folder}/${baseName(fileName)}.$slot.png"

    fun screenshotRelativePath(
        system: SystemId,
        fileName: String,
        timestampMillis: Long = System.currentTimeMillis(),
    ): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(timestampMillis))
        return "screenshots/${system.folder}/${baseName(fileName)}-$stamp.png"
    }

    fun sramFile(root: File, game: Game): File =
        File(root, sramRelativePath(game.system, game.fileName))

    fun stateFile(root: File, game: Game, slot: Int): File =
        File(root, stateRelativePath(game.system, game.fileName, slot))

    fun thumbnailFile(root: File, game: Game, slot: Int): File =
        File(root, thumbnailRelativePath(game.system, game.fileName, slot))

    fun screenshotFile(root: File, game: Game, timestampMillis: Long = System.currentTimeMillis()): File =
        File(root, screenshotRelativePath(game.system, game.fileName, timestampMillis))
}
