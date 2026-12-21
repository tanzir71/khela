// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input.touch

import android.view.KeyEvent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.designsystem.KhelaSize

enum class TouchElementKind {
    DPAD,
    STICK,
    FACE,
    SHOULDER,
    SMALL,
    MENU,
    FAST_FORWARD,
}

data class TouchElementMeta(
    val id: String,
    val kind: TouchElementKind,
    val label: String,
    val inspectorName: String,
    val baseWidth: Dp,
    val baseHeight: Dp,
    val libretroKeyCode: Int? = null,
    val rightStickAxis: Pair<Float, Float>? = null,
)

object TouchElementSpec {

    const val HIT_AREA_MULTIPLIER = 1.25f
    const val MIN_ELEMENT_SCALE = 0.60f
    const val MAX_ELEMENT_SCALE = 1.60f
    const val DPAD_DEADZONE_RATIO = 0.22f
    const val TAP_MENU_REVEAL_MS = 3_000L

    /**
     * Pure overlay visibility rule (INPUT.md §1.4, §6, §7).
     */
    fun shouldShowTouchOverlay(
        externalPadConnected: Boolean,
        hideWithPad: Boolean,
    ): Boolean = !(externalPadConnected && hideWithPad)

    fun metaFor(system: SystemId, elementId: String): TouchElementMeta {
        return when (elementId) {
            "dpad" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.DPAD,
                label = "",
                inspectorName = "D-pad",
                baseWidth = KhelaSize.touchDpad,
                baseHeight = KhelaSize.touchDpad,
            )
            "stick" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.STICK,
                label = "",
                inspectorName = "Analog stick",
                baseWidth = 112.dp,
                baseHeight = 112.dp,
            )
            "menu" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.MENU,
                label = "",
                inspectorName = "Menu",
                baseWidth = KhelaSize.touchIcon,
                baseHeight = KhelaSize.touchIcon,
            )
            "ff" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.FAST_FORWARD,
                label = "",
                inspectorName = "Fast-forward",
                baseWidth = KhelaSize.touchIcon,
                baseHeight = KhelaSize.touchIcon,
            )
            "l" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.SHOULDER,
                label = if (system == SystemId.LYNX) "OPT1" else if (system == SystemId.PSX) "L1" else "L",
                inspectorName = if (system == SystemId.LYNX) "Option 1" else "L shoulder",
                baseWidth = KhelaSize.touchShoulderWidth,
                baseHeight = KhelaSize.touchShoulderHeight,
                libretroKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
            )
            "r" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.SHOULDER,
                label = if (system == SystemId.LYNX) "OPT2" else if (system == SystemId.PSX) "R1" else "R",
                inspectorName = if (system == SystemId.LYNX) "Option 2" else "R shoulder",
                baseWidth = KhelaSize.touchShoulderWidth,
                baseHeight = KhelaSize.touchShoulderHeight,
                libretroKeyCode = KeyEvent.KEYCODE_BUTTON_R1,
            )
            "l2" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.SHOULDER,
                label = "L2",
                inspectorName = "L2 trigger",
                baseWidth = 76.dp,
                baseHeight = 32.dp,
                libretroKeyCode = KeyEvent.KEYCODE_BUTTON_L2,
            )
            "r2" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.SHOULDER,
                label = "R2",
                inspectorName = "R2 trigger",
                baseWidth = 76.dp,
                baseHeight = 32.dp,
                libretroKeyCode = KeyEvent.KEYCODE_BUTTON_R2,
            )
            "z" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.SHOULDER,
                label = "Z",
                inspectorName = "Z trigger",
                baseWidth = 72.dp,
                baseHeight = 34.dp,
                libretroKeyCode = KeyEvent.KEYCODE_BUTTON_L2,
            )
            "select" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.SMALL,
                label = "SELECT",
                inspectorName = "Select",
                baseWidth = KhelaSize.touchSmallWidth,
                baseHeight = KhelaSize.touchSmallHeight,
                libretroKeyCode = KeyEvent.KEYCODE_BUTTON_SELECT,
            )
            "start" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.SMALL,
                label = when (system) {
                    SystemId.PCE -> "RUN"
                    SystemId.NGP -> "OPTION"
                    SystemId.ATARI2600 -> "RESET"
                    SystemId.ATARI7800, SystemId.LYNX, SystemId.MASTER_SYSTEM -> "PAUSE"
                    else -> "START"
                },
                inspectorName = "Start",
                baseWidth = KhelaSize.touchSmallWidth,
                baseHeight = KhelaSize.touchSmallHeight,
                libretroKeyCode = KeyEvent.KEYCODE_BUTTON_START,
            )
            "c_up" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.FACE,
                label = "C▲",
                inspectorName = "C-Up",
                baseWidth = 40.dp,
                baseHeight = 40.dp,
                rightStickAxis = 0f to -1f,
            )
            "c_down" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.FACE,
                label = "C▼",
                inspectorName = "C-Down",
                baseWidth = 40.dp,
                baseHeight = 40.dp,
                rightStickAxis = 0f to 1f,
            )
            "c_left" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.FACE,
                label = "C◀",
                inspectorName = "C-Left",
                baseWidth = 40.dp,
                baseHeight = 40.dp,
                rightStickAxis = -1f to 0f,
            )
            "c_right" -> TouchElementMeta(
                id = elementId,
                kind = TouchElementKind.FACE,
                label = "C▶",
                inspectorName = "C-Right",
                baseWidth = 40.dp,
                baseHeight = 40.dp,
                rightStickAxis = 1f to 0f,
            )
            else -> faceButtonMeta(system, elementId)
        }
    }

    private fun faceButtonMeta(system: SystemId, id: String): TouchElementMeta {
        val isPlayStation = system == SystemId.PSX || system == SystemId.PSP
        val isDiamond4 = system in setOf(SystemId.SNES, SystemId.NDS, SystemId.PSX, SystemId.PSP, SystemId.ARCADE)
        val isMegaDrive = system == SystemId.MEGADRIVE || system == SystemId.SEGA_CD

        val label = when {
            isPlayStation -> when (id) {
                "y" -> "△"
                "x" -> "□"
                "b" -> "○"
                "a" -> "✕"
                else -> id.uppercase()
            }
            system == SystemId.MASTER_SYSTEM || system == SystemId.GAME_GEAR || system == SystemId.ATARI7800 -> when (id) {
                "b" -> "1"
                "a" -> "2"
                else -> id.uppercase()
            }
            system == SystemId.PCE -> when (id) {
                "b" -> "II"
                "a" -> "I"
                else -> id.uppercase()
            }
            system == SystemId.ATARI2600 -> "FIRE"
            else -> id.uppercase()
        }

        val keyCode = when {
            isMegaDrive -> when (id) {
                "a" -> KeyEvent.KEYCODE_BUTTON_Y
                "b" -> KeyEvent.KEYCODE_BUTTON_B
                "c" -> KeyEvent.KEYCODE_BUTTON_A
                else -> KeyEvent.KEYCODE_BUTTON_A
            }
            isDiamond4 -> when (id) {
                // Diamond positions: y=top (RetroPad X), x=left (RetroPad Y), b=right (RetroPad A), a=bottom (RetroPad B)
                "y" -> KeyEvent.KEYCODE_BUTTON_X
                "x" -> KeyEvent.KEYCODE_BUTTON_Y
                "b" -> KeyEvent.KEYCODE_BUTTON_A
                "a" -> KeyEvent.KEYCODE_BUTTON_B
                else -> KeyEvent.KEYCODE_BUTTON_B
            }
            system == SystemId.N64 -> when (id) {
                "a" -> KeyEvent.KEYCODE_BUTTON_B
                "b" -> KeyEvent.KEYCODE_BUTTON_Y
                else -> KeyEvent.KEYCODE_BUTTON_B
            }
            else -> when (id) {
                "b" -> KeyEvent.KEYCODE_BUTTON_B
                "a" -> KeyEvent.KEYCODE_BUTTON_A
                "x" -> KeyEvent.KEYCODE_BUTTON_X
                "y" -> KeyEvent.KEYCODE_BUTTON_Y
                else -> KeyEvent.KEYCODE_BUTTON_A
            }
        }

        return TouchElementMeta(
            id = id,
            kind = TouchElementKind.FACE,
            label = label,
            inspectorName = "$label button",
            baseWidth = KhelaSize.touchFace,
            baseHeight = KhelaSize.touchFace,
            libretroKeyCode = keyCode,
        )
    }
}
