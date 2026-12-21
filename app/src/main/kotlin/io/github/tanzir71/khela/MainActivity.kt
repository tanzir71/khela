// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dagger.hilt.android.AndroidEntryPoint
import io.github.tanzir71.khela.designsystem.KhelaColors
import io.github.tanzir71.khela.designsystem.KhelaTheme
import io.github.tanzir71.khela.designsystem.KhelaType

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KhelaTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(KhelaColors.BgBase),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "khela",
                        style = KhelaType.display,
                        color = KhelaColors.TextPrimary,
                    )
                }
            }
        }
    }
}
