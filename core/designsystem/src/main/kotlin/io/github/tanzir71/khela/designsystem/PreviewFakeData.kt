// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import io.github.tanzir71.khela.contracts.AUTO_SLOT
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.SlotInfo
import io.github.tanzir71.khela.contracts.SystemId

/**
 * Fictional placeholder games pointing at `preview-art/` (debug assets only) for Compose `@Preview`s.
 */
object PreviewFakeData {
    private fun art(name: String): String = "file:///android_asset/preview-art/$name.webp"

    val rustmoss = Game(
        id = GameId(1),
        system = SystemId.SNES,
        title = "Rustmoss",
        fileUri = "content://preview/snes/rustmoss.sfc",
        fileName = "rustmoss.sfc",
        crc32 = 0x12345678L,
        serial = null,
        region = "USA",
        coverUri = art("rustmoss"),
        isFavourite = true,
        lastPlayedAt = 1_797_860_000_000L,
        playTimeSeconds = 24_000L,
        isMissing = false,
    )

    val gameplayRustmossUri: String = art("gameplay-rustmoss")

    val games: List<Game> = listOf(
        Game(GameId(2), SystemId.GBA, "Frostfox", "content://p/2", "frostfox.gba", 2L, null, "USA", art("frostfox"), false, 1_797_700_000_000L, 5400L, false),
        rustmoss,
        Game(GameId(3), SystemId.MEGADRIVE, "Lantern Coast", "content://p/3", "lantern-coast.md", 3L, null, "USA", art("lantern-coast"), false, 1_797_780_000_000L, 7200L, false),
        Game(GameId(4), SystemId.PSX, "Night Circuit", "content://p/4", "night-circuit.chd", null, "SLUS-00101", "USA", art("night-circuit"), false, 1_797_500_000_000L, 3600L, false),
        Game(GameId(5), SystemId.SNES, "Orbit Nine", "content://p/5", "orbit-nine.sfc", 5L, null, "USA", art("orbit-nine"), false, null, 0L, false),
        Game(GameId(6), SystemId.N64, "Cloud Steps", "content://p/6", "cloud-steps.z64", 6L, null, "USA", art("cloud-steps"), false, null, 0L, false),
        Game(GameId(7), SystemId.NES, "Deepkeep", "content://p/7", "deepkeep.nes", 7L, null, "USA", art("deepkeep"), false, 1_797_400_000_000L, 1800L, false),
        Game(GameId(8), SystemId.GB, "Lowlight", "content://p/8", "lowlight.gb", 8L, null, "USA", art("lowlight"), false, 1_797_300_000_000L, 900L, false),
        Game(GameId(9), SystemId.PSP, "Grey Harbor", "content://p/9", "grey-harbor.iso", null, "ULUS-10001", "USA", art("grey-harbor"), false, 1_797_200_000_000L, 4200L, false),
        Game(GameId(10), SystemId.NDS, "Rain Courier", "content://p/10", "rain-courier.nds", 10L, null, "USA", art("rain-courier"), false, null, 0L, false),
        Game(GameId(11), SystemId.GBC, "Moonbridge", "content://p/11", "moonbridge.gbc", 11L, null, "USA", null, false, null, 0L, false),
        Game(GameId(12), SystemId.NGP, "Pocket Derby", "content://p/12", "pocket-derby.ngc", 12L, null, "USA", null, false, null, 0L, false),
        Game(GameId(13), SystemId.PCE, "Ferrofield", "content://p/13", "ferrofield.pce", 13L, null, "USA", null, false, null, 0L, false),
        Game(GameId(14), SystemId.ATARI2600, "Tin Comet", "content://p/14", "tin-comet.a26", 14L, null, "USA", null, false, null, 0L, false),
    )

    val recentGames: List<Game> = listOf(
        games[2], // Lantern Coast
        games[0], // Frostfox
        games[3], // Night Circuit
        games[6], // Deepkeep
        games[8], // Grey Harbor
    )

    val systemCounts: Map<SystemId, Int> = linkedMapOf(
        SystemId.SNES to 48,
        SystemId.GBA to 36,
        SystemId.NES to 31,
        SystemId.PSX to 22,
        SystemId.MEGADRIVE to 19,
        SystemId.NDS to 14,
        SystemId.PSP to 12,
        SystemId.N64 to 9,
    )

    val sampleSlots: List<SlotInfo> = listOf(
        SlotInfo(AUTO_SLOT, 1_797_860_000_000L, gameplayRustmossUri),
        SlotInfo(1, 1_797_858_000_000L, gameplayRustmossUri),
        SlotInfo(2, 1_797_780_000_000L, gameplayRustmossUri),
        SlotInfo(3, 1_797_600_000_000L, gameplayRustmossUri),
    )
}
