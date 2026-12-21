// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.art

import io.github.tanzir71.khela.contracts.SystemId
import java.net.URLEncoder

/**
 * Builds libretro-thumbnails box art URLs following SPEC §7:
 *   https://raw.githubusercontent.com/libretro-thumbnails/<dbName with spaces->_>/master/Named_Boxarts/<Name>.png
 * where `& * / : ` < > ? \ | "` in the game name become `_`.
 */
object LibretroThumbnailUrlBuilder {

    private val forbiddenChars = setOf('&', '*', '/', ':', '`', '<', '>', '?', '\\', '|', '"')

    fun sanitizeName(name: String): String = buildString(name.length) {
        for (ch in name) {
            append(if (ch in forbiddenChars) '_' else ch)
        }
    }.trim()

    fun sanitizeRepoName(dbName: String): String = dbName.replace(' ', '_')

    fun buildBoxArtUrl(system: SystemId, gameName: String): String {
        val repo = encodePathSegment(sanitizeRepoName(system.dbName))
        val sanitized = sanitizeName(gameName)
        val file = encodePathSegment("$sanitized.png")
        return "https://raw.githubusercontent.com/libretro-thumbnails/$repo/master/Named_Boxarts/$file"
    }

    private fun encodePathSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8")
            .replace("+", "%20")
            .replace("%28", "(")
            .replace("%29", ")")
            .replace("%2C", ",")
            .replace("%27", "'")
            .replace("%21", "!")
}
