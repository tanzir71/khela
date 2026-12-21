// SPDX-License-Identifier: GPL-3.0-or-later
// Generated from handoff/design/tokens.json (Figma "Emulator", collection "Khela tokens"). Copy into :core:designsystem.
// Fonts: add Geist and Geist Mono (SIL OFL 1.1) as res/font/geist_*.ttf and geist_mono_medium.ttf.
package io.github.tanzir71.khela.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

object KhelaColors {
    val BgBase = Color(0xFF050506)
    val BgRaised = Color(0xFF0E0E11)
    val BgSunken = Color(0xFF000000)
    val Surface1 = Color(0xFF16161A)
    val Surface2 = Color(0xFF1E1E23)
    val Surface3 = Color(0xFF27272D)
    val LineSubtle = Color(0x17FFFFFF)
    val LineStrong = Color(0x29FFFFFF)
    val TextPrimary = Color(0xFFEDEDF0)
    val TextSecondary = Color(0xFF9A9AA6)
    val TextTertiary = Color(0xFF5F5F6A)
    val Accent = Color(0xFF9EF0CB)
    val OnAccent = Color(0xFF06140E)
    val AccentTint = Color(0x1F9EF0CB)
    val Warn = Color(0xFFF5C518)
    val Danger = Color(0xFFFF5A5F)
    val Info = Color(0xFF7CC4FF)
    val Frost = Color(0x1AFFFFFF)        // active tab pill, touch control fill
    val CardOverlay = Color(0x09FFFFFF)  // core card, BIOS panel
    val SegmentTrack = Color(0x0DFFFFFF)
    val Selected = Color(0x14FFFFFF)     // selected nav row, selected segment = 0x1F
    val TouchStroke = Color(0x47FFFFFF)
}

object KhelaSpace {
    val s4 = 4.dp; val s8 = 8.dp; val s12 = 12.dp; val s16 = 16.dp
    val s24 = 24.dp; val s32 = 32.dp; val s48 = 48.dp
    val screenEdgeLandscape = 32.dp
    val screenEdgePortrait = 16.dp
}

object KhelaRadius {
    val r8 = 8.dp; val r12 = 12.dp; val r16 = 16.dp
    // pill = RoundedCornerShape(percent = 50)
}

object KhelaSize {
    val topBar = 56.dp; val button = 36.dp; val chip = 28.dp; val tab = 36.dp
    val icon = 20.dp; val iconInButton = 16.dp; val listRowMin = 48.dp; val bottomNav = 80.dp
    val navItemWidth = 56.dp; val navItemHeight = 52.dp
    val cardCoverWidth = 112.dp; val cardCoverHeight = 150.dp
    val saveSlotWidth = 168.dp; val saveSlotThumbWidth = 152.dp; val saveSlotThumbHeight = 86.dp
    val legendGlyph = 18.dp; val toggleWidth = 34.dp; val toggleHeight = 20.dp
    val touchFace = 52.dp; val touchDpad = 132.dp; val touchIcon = 36.dp
    val touchShoulderWidth = 96.dp; val touchShoulderHeight = 36.dp
    val touchSmallWidth = 64.dp; val touchSmallHeight = 28.dp
    val focusRing = 2.dp
    const val focusScale = 1.04f
}

object KhelaMotion {
    val easing = CubicBezierEasing(0.2f, 0.7f, 0.2f, 1f)
    const val standardMs = 200
    const val emphasizedMs = 300
    const val toastMs = 1600L
    const val frostBlurDp = 24
    const val sidebarBlurDp = 30
    const val ambientBlurDp = 48
}

object KhelaFonts {
    val Geist = FontFamily(
        Font(R.font.geist_regular, FontWeight.Normal),
        Font(R.font.geist_medium, FontWeight.Medium),
        Font(R.font.geist_semibold, FontWeight.SemiBold),
    )
    val GeistMono = FontFamily(Font(R.font.geist_mono_medium, FontWeight.Medium))
}

object KhelaType {
    val display = TextStyle(fontFamily = KhelaFonts.Geist, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.015).em)
    val title = TextStyle(fontFamily = KhelaFonts.Geist, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.01).em)
    val heading = TextStyle(fontFamily = KhelaFonts.Geist, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = (-0.005).em)
    val body = TextStyle(fontFamily = KhelaFonts.Geist, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp)
    val bodySmall = TextStyle(fontFamily = KhelaFonts.Geist, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
    val label = TextStyle(fontFamily = KhelaFonts.Geist, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
    val button = TextStyle(fontFamily = KhelaFonts.Geist, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp)
    /** Always render with .uppercase() on the string. */
    val meta = TextStyle(fontFamily = KhelaFonts.GeistMono, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.06.em)
}
