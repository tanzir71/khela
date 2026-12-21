// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.metadata

import io.github.tanzir71.khela.contracts.SystemId

object RomExtensionMapper {

    val discExtensions = setOf("cue", "chd", "m3u", "iso", "cso", "pbp", "bin")
    val archiveExtensions = setOf("zip", "7z")

    private val extensionToSystem: Map<String, SystemId> = mapOf(
        "nes" to SystemId.NES,
        "unf" to SystemId.NES,
        "unif" to SystemId.NES,
        "fds" to SystemId.NES,
        "sfc" to SystemId.SNES,
        "smc" to SystemId.SNES,
        "fig" to SystemId.SNES,
        "swc" to SystemId.SNES,
        "gb" to SystemId.GB,
        "gbc" to SystemId.GBC,
        "gba" to SystemId.GBA,
        "z64" to SystemId.N64,
        "n64" to SystemId.N64,
        "v64" to SystemId.N64,
        "nds" to SystemId.NDS,
        "md" to SystemId.MEGADRIVE,
        "gen" to SystemId.MEGADRIVE,
        "smd" to SystemId.MEGADRIVE,
        "sms" to SystemId.MASTER_SYSTEM,
        "gg" to SystemId.GAME_GEAR,
        "pce" to SystemId.PCE,
        "ngp" to SystemId.NGP,
        "ngc" to SystemId.NGP,
        "ws" to SystemId.WONDERSWAN,
        "wsc" to SystemId.WONDERSWAN,
        "a26" to SystemId.ATARI2600,
        "a78" to SystemId.ATARI7800,
        "lnx" to SystemId.LYNX,
        "cso" to SystemId.PSP,
        "pbp" to SystemId.PSX,
    )

    private val folderHints: Map<String, SystemId> = mapOf(
        "nes" to SystemId.NES,
        "famicom" to SystemId.NES,
        "snes" to SystemId.SNES,
        "sfc" to SystemId.SNES,
        "gb" to SystemId.GB,
        "gbc" to SystemId.GBC,
        "gba" to SystemId.GBA,
        "n64" to SystemId.N64,
        "nds" to SystemId.NDS,
        "ds" to SystemId.NDS,
        "md" to SystemId.MEGADRIVE,
        "megadrive" to SystemId.MEGADRIVE,
        "genesis" to SystemId.MEGADRIVE,
        "sms" to SystemId.MASTER_SYSTEM,
        "mastersystem" to SystemId.MASTER_SYSTEM,
        "gg" to SystemId.GAME_GEAR,
        "gamegear" to SystemId.GAME_GEAR,
        "segacd" to SystemId.SEGA_CD,
        "megacd" to SystemId.SEGA_CD,
        "psx" to SystemId.PSX,
        "ps1" to SystemId.PSX,
        "playstation" to SystemId.PSX,
        "psp" to SystemId.PSP,
        "pce" to SystemId.PCE,
        "pcengine" to SystemId.PCE,
        "tg16" to SystemId.PCE,
        "ngp" to SystemId.NGP,
        "ngpc" to SystemId.NGP,
        "ws" to SystemId.WONDERSWAN,
        "wsc" to SystemId.WONDERSWAN,
        "wonderswan" to SystemId.WONDERSWAN,
        "a2600" to SystemId.ATARI2600,
        "atari2600" to SystemId.ATARI2600,
        "2600" to SystemId.ATARI2600,
        "a7800" to SystemId.ATARI7800,
        "atari7800" to SystemId.ATARI7800,
        "7800" to SystemId.ATARI7800,
        "lynx" to SystemId.LYNX,
        "arcade" to SystemId.ARCADE,
        "fbneo" to SystemId.ARCADE,
        "neogeo" to SystemId.ARCADE,
    )

    fun extensionOf(fileName: String): String =
        fileName.substringAfterLast('.', "").lowercase()

    fun isDiscExtension(ext: String): Boolean = ext.lowercase() in discExtensions

    fun isArchiveExtension(ext: String): Boolean = ext.lowercase() in archiveExtensions

    fun isSupportedExtension(ext: String): Boolean {
        val lower = ext.lowercase()
        return lower in extensionToSystem || lower in discExtensions || lower in archiveExtensions
    }

    fun systemFromExtension(ext: String): SystemId? = extensionToSystem[ext.lowercase()]

    fun systemFromPathHint(relativePathOrUri: String): SystemId? {
        val segments = relativePathOrUri.lowercase()
            .replace("%2f", "/")
            .replace("%3a", "/")
            .split('/', '\\')
        for (segment in segments.asReversed()) {
            val cleaned = segment.replace(Regex("[^a-z0-9]"), "")
            folderHints[cleaned]?.let { return it }
        }
        return null
    }
}
