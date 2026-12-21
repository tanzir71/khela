// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.library.art

import io.github.tanzir71.khela.contracts.SystemId
import org.junit.Assert.assertEquals
import org.junit.Test

class LibretroThumbnailUrlBuilderTest {

    @Test
    fun replacesForbiddenCharactersWithUnderscore() {
        assertEquals(
            "Sonic _ Knuckles",
            LibretroThumbnailUrlBuilder.sanitizeName("Sonic & Knuckles"),
        )
        assertEquals(
            "Zelda_ A Link to the Past",
            LibretroThumbnailUrlBuilder.sanitizeName("Zelda: A Link to the Past"),
        )
        assertEquals(
            "Fate_Stay Night_ Who_",
            LibretroThumbnailUrlBuilder.sanitizeName("Fate/Stay Night: Who?"),
        )
        assertEquals(
            "A_B_C_D_E_F_G_H",
            LibretroThumbnailUrlBuilder.sanitizeName("A*B`C<D>E\\F|G\"H"),
        )
    }

    @Test
    fun buildsExpectedRawGithubUrlsForSystemsAndSpecialNames() {
        val snesUrl = LibretroThumbnailUrlBuilder.buildBoxArtUrl(
            SystemId.SNES,
            "The Legend of Zelda: A Link to the Past (USA)",
        )
        assertEquals(
            "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Super_Nintendo_Entertainment_System/master/Named_Boxarts/The%20Legend%20of%20Zelda_%20A%20Link%20to%20the%20Past%20(USA).png",
            snesUrl,
        )

        val mdUrl = LibretroThumbnailUrlBuilder.buildBoxArtUrl(
            SystemId.MEGADRIVE,
            "Sonic & Knuckles / Sonic 3? (World)",
        )
        assertEquals(
            "https://raw.githubusercontent.com/libretro-thumbnails/Sega_-_Mega_Drive_-_Genesis/master/Named_Boxarts/Sonic%20_%20Knuckles%20_%20Sonic%203_%20(World).png",
            mdUrl,
        )
    }
}
