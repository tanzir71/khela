// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
private fun Swatch(name: String, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KhelaSpace.s4),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(KhelaRadius.r8))
                .background(color)
                .border(1.dp, KhelaColors.LineStrong, RoundedCornerShape(KhelaRadius.r8)),
        )
        Text(
            text = name,
            style = KhelaType.label,
            color = KhelaColors.TextSecondary,
        )
    }
}

@Preview(widthDp = 960, heightDp = 540, showBackground = true, backgroundColor = 0xFF050506)
@Composable
fun TokensPreview() {
    KhelaTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KhelaColors.BgBase)
                .padding(KhelaSpace.s32),
            verticalArrangement = Arrangement.spacedBy(KhelaSpace.s24),
        ) {
            Text(
                text = "KHELA DESIGN TOKENS",
                style = KhelaType.meta,
                color = KhelaColors.Accent,
            )
            Text(
                text = "Every console you grew up with",
                style = KhelaType.display,
                color = KhelaColors.TextPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(KhelaSpace.s16)) {
                Swatch("BgBase", KhelaColors.BgBase)
                Swatch("BgRaised", KhelaColors.BgRaised)
                Swatch("Surface1", KhelaColors.Surface1)
                Swatch("Surface2", KhelaColors.Surface2)
                Swatch("Surface3", KhelaColors.Surface3)
                Swatch("Accent", KhelaColors.Accent)
                Swatch("Warn", KhelaColors.Warn)
                Swatch("Danger", KhelaColors.Danger)
                Swatch("Info", KhelaColors.Info)
            }
            Column(verticalArrangement = Arrangement.spacedBy(KhelaSpace.s8)) {
                Text("Title 20 sp SemiBold", style = KhelaType.title)
                Text("Heading 15 sp SemiBold", style = KhelaType.heading)
                Text("Body 14 sp Regular — Geist font check", style = KhelaType.body)
                Text("BodySmall 13 sp Regular", style = KhelaType.bodySmall, color = KhelaColors.TextSecondary)
                Text("Label 12 sp Medium", style = KhelaType.label, color = KhelaColors.TextSecondary)
                Text("META 10 SP GEIST MONO UPPERCASE", style = KhelaType.meta, color = KhelaColors.TextTertiary)
            }
        }
    }
}
