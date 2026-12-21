// FROZEN CONTRACT. Copy into :core:contracts unchanged (package line included).
// To change it, write a DECISION entry in handoff/PROGRESS.md first and keep the old shape compiling.
package io.github.tanzir71.khela.contracts

/**
 * Stable system ids. `folder` is used in save paths, cores.json and libretro-database lookups.
 * `dbName` is the libretro-database / libretro-thumbnails system name.
 */
enum class SystemId(
    val folder: String,
    val displayName: String,
    val shortName: String,
    val dbName: String,
) {
    NES("nes", "Nintendo Entertainment System", "NES", "Nintendo - Nintendo Entertainment System"),
    SNES("snes", "Super Nintendo", "SNES", "Nintendo - Super Nintendo Entertainment System"),
    GB("gb", "Game Boy", "GB", "Nintendo - Game Boy"),
    GBC("gbc", "Game Boy Color", "GBC", "Nintendo - Game Boy Color"),
    GBA("gba", "Game Boy Advance", "GBA", "Nintendo - Game Boy Advance"),
    N64("n64", "Nintendo 64", "N64", "Nintendo - Nintendo 64"),
    NDS("nds", "Nintendo DS", "DS", "Nintendo - Nintendo DS"),
    MEGADRIVE("md", "Mega Drive", "MD", "Sega - Mega Drive - Genesis"),
    MASTER_SYSTEM("sms", "Master System", "SMS", "Sega - Master System - Mark III"),
    GAME_GEAR("gg", "Game Gear", "GG", "Sega - Game Gear"),
    SEGA_CD("segacd", "Sega CD", "SCD", "Sega - Mega-CD - Sega CD"),
    PSX("psx", "PlayStation", "PS1", "Sony - PlayStation"),
    PSP("psp", "PSP", "PSP", "Sony - PlayStation Portable"),
    PCE("pce", "PC Engine", "PCE", "NEC - PC Engine - TurboGrafx 16"),
    NGP("ngp", "Neo Geo Pocket", "NGP", "SNK - Neo Geo Pocket Color"),
    WONDERSWAN("ws", "WonderSwan", "WS", "Bandai - WonderSwan Color"),
    ATARI2600("a2600", "Atari 2600", "2600", "Atari - 2600"),
    ATARI7800("a7800", "Atari 7800", "7800", "Atari - 7800"),
    LYNX("lynx", "Atari Lynx", "LYNX", "Atari - Lynx"),
    ARCADE("arcade", "Arcade", "ARC", "FBNeo - Arcade Games"),
}

@JvmInline
value class GameId(val value: Long)

data class Game(
    val id: GameId,
    val system: SystemId,
    val title: String,
    /** SAF document URI (content://...). Never a raw file path. */
    val fileUri: String,
    val fileName: String,
    /** CRC32 for cartridge systems; null for disc systems. */
    val crc32: Long?,
    /** Disc serial (PS1 SYSTEM.CNF, PSP PARAM.SFO); null for cartridges. */
    val serial: String?,
    val region: String?,
    /** Cached art (file://) or user override (content://). Null = show system placeholder. */
    val coverUri: String?,
    val isFavourite: Boolean,
    /** Epoch millis, null if never played. */
    val lastPlayedAt: Long?,
    val playTimeSeconds: Long,
    /** File is no longer reachable (moved, permission lost). Show it greyed; never delete the row. */
    val isMissing: Boolean,
)

/** Slot 0 is the automatic save written when leaving a game. Slots 1..10 are manual. */
data class SlotInfo(
    val slot: Int,
    val savedAt: Long,
    val thumbnailUri: String?,
)

const val AUTO_SLOT = 0
const val MAX_MANUAL_SLOTS = 10
