// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.tanzir71.khela.contracts.GlyphSet

val LocalActiveGlyphs = staticCompositionLocalOf { GlyphSet.XBOX }

private val KhelaDarkColorScheme = darkColorScheme(
    primary = KhelaColors.Accent,
    onPrimary = KhelaColors.OnAccent,
    primaryContainer = KhelaColors.AccentTint,
    onPrimaryContainer = KhelaColors.Accent,
    secondary = KhelaColors.Surface2,
    onSecondary = KhelaColors.TextPrimary,
    background = KhelaColors.BgBase,
    onBackground = KhelaColors.TextPrimary,
    surface = KhelaColors.Surface1,
    onSurface = KhelaColors.TextPrimary,
    surfaceVariant = KhelaColors.Surface2,
    onSurfaceVariant = KhelaColors.TextSecondary,
    surfaceContainerLowest = KhelaColors.BgSunken,
    surfaceContainerLow = KhelaColors.BgRaised,
    surfaceContainer = KhelaColors.Surface1,
    surfaceContainerHigh = KhelaColors.Surface2,
    surfaceContainerHighest = KhelaColors.Surface3,
    outline = KhelaColors.LineStrong,
    outlineVariant = KhelaColors.LineSubtle,
    error = KhelaColors.Danger,
    onError = KhelaColors.BgBase,
)

private val KhelaMaterialTypography = Typography(
    displaySmall = KhelaType.display,
    headlineSmall = KhelaType.title,
    titleMedium = KhelaType.heading,
    bodyLarge = KhelaType.body,
    bodyMedium = KhelaType.bodySmall,
    labelLarge = KhelaType.button,
    labelMedium = KhelaType.label,
    labelSmall = KhelaType.meta,
)

@Composable
fun KhelaTheme(
    activeGlyphs: GlyphSet = GlyphSet.XBOX,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KhelaDarkColorScheme,
        typography = KhelaMaterialTypography,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides KhelaColors.TextPrimary,
            LocalActiveGlyphs provides activeGlyphs,
        ) {
            ProvideTextStyle(KhelaType.body) {
                content()
            }
        }
    }
}
