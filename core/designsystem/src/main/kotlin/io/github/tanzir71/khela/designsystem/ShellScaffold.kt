// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.view.KeyEvent as AndroidKeyEvent
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ShellStatus(
    val clockText: String,
    val batteryPercent: Int,
)

@Composable
fun rememberShellStatus(previewTime: String? = null): ShellStatus {
    if (previewTime != null) {
        return ShellStatus(clockText = previewTime, batteryPercent = 85)
    }
    val context = LocalContext.current
    var clock by remember { mutableStateOf(formatNow()) }
    var battery by remember { mutableIntStateOf(ShellModeResolver.readBatteryPercent(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            clock = formatNow()
            battery = ShellModeResolver.readBatteryPercent(context)
            delay(30_000L)
        }
    }
    return ShellStatus(clockText = clock, batteryPercent = battery)
}

private fun formatNow(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

@Composable
fun ConsoleShellScaffold(
    activeTab: ShellTabId,
    onSelectTab: (ShellTabId) -> Unit,
    onSearchClick: () -> Unit,
    onControllersClick: () -> Unit,
    padConnected: Boolean,
    legends: List<LegendItem>,
    modifier: Modifier = Modifier,
    ambientCoverModel: Any? = null,
    ambientAlpha: Float = 0.35f,
    clockOverride: String? = null,
    enableShoulderTabSwitch: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val status = rememberShellStatus(previewTime = clockOverride)
    val tabs = ShellTabId.entries

    Box(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { keyEvent ->
                if (!enableShoulderTabSwitch || keyEvent.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent false
                }
                when (keyEvent.key.nativeKeyCode) {
                    AndroidKeyEvent.KEYCODE_BUTTON_L1 -> {
                        val idx = (tabs.indexOf(activeTab) - 1 + tabs.size) % tabs.size
                        onSelectTab(tabs[idx])
                        true
                    }
                    AndroidKeyEvent.KEYCODE_BUTTON_R1 -> {
                        val idx = (tabs.indexOf(activeTab) + 1) % tabs.size
                        onSelectTab(tabs[idx])
                        true
                    }
                    else -> false
                }
            },
    ) {
        AmbientBackground(
            coverModel = ambientCoverModel,
            imageAlpha = ambientAlpha,
        )

        Column(modifier = Modifier.fillMaxSize()) {
            KhelaTopBar(
                activeTab = activeTab,
                onSelectTab = onSelectTab,
                onSearchClick = onSearchClick,
                onControllersClick = onControllersClick,
                padConnected = padConnected,
                clockText = status.clockText,
                batteryPercent = status.batteryPercent,
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                content = content,
            )
        }

        if (legends.isNotEmpty()) {
            ButtonLegendRow(
                items = legends,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = KhelaSpace.s24, bottom = KhelaSpace.s12),
            )
        }
    }
}

@Composable
fun PortraitShellScaffold(
    activeTab: ShellTabId,
    onSelectTab: (ShellTabId) -> Unit,
    modifier: Modifier = Modifier,
    showBottomNav: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KhelaColors.BgBase),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            content = content,
        )
        if (showBottomNav) {
            KhelaBottomNav(
                activeTab = activeTab,
                onSelectTab = onSelectTab,
            )
        }
    }
}
