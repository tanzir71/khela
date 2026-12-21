// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input

import android.os.Build
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import io.github.tanzir71.khela.contracts.Connection
import io.github.tanzir71.khela.contracts.GlyphSet
import io.github.tanzir71.khela.contracts.PadBrand

/**
 * Pure classification & filtering rules for Android [InputDevice] gamepads (INPUT.md §2 & §3).
 */
object PadClassifier {

    const val VENDOR_GAMESIR = 0x3537
    const val VENDOR_EIGHTBITDO = 0x2DC8
    const val VENDOR_XBOX = 0x045E
    const val VENDOR_PLAYSTATION = 0x054C
    const val VENDOR_NINTENDO = 0x057E

    private val HANDHELD_TOKENS = listOf("retroid", "ayn", "odin", "thor", "anbernic")

    private val ANALOG_TRIGGER_AXES = setOf(
        MotionEvent.AXIS_LTRIGGER,
        MotionEvent.AXIS_RTRIGGER,
        MotionEvent.AXIS_BRAKE,
        MotionEvent.AXIS_GAS,
    )

    val STANDARD_GAMEPAD_KEYS: Set<Int> = setOf(
        KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_BUTTON_X,
        KeyEvent.KEYCODE_BUTTON_Y,
        KeyEvent.KEYCODE_BUTTON_L1,
        KeyEvent.KEYCODE_BUTTON_R1,
        KeyEvent.KEYCODE_BUTTON_L2,
        KeyEvent.KEYCODE_BUTTON_R2,
        KeyEvent.KEYCODE_BUTTON_THUMBL,
        KeyEvent.KEYCODE_BUTTON_THUMBR,
        KeyEvent.KEYCODE_BUTTON_START,
        KeyEvent.KEYCODE_BUTTON_SELECT,
        KeyEvent.KEYCODE_BUTTON_MODE,
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER,
    )

    private val IGNORED_SYSTEM_KEYS: Set<Int> = setOf(
        KeyEvent.KEYCODE_UNKNOWN,
        KeyEvent.KEYCODE_BACK,
        KeyEvent.KEYCODE_HOME,
        KeyEvent.KEYCODE_APP_SWITCH,
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_VOLUME_MUTE,
        KeyEvent.KEYCODE_POWER,
        KeyEvent.KEYCODE_SLEEP,
        KeyEvent.KEYCODE_WAKEUP,
        KeyEvent.KEYCODE_MENU,
    )

    data class BrandGlyph(
        val brand: PadBrand,
        val defaultGlyphs: GlyphSet,
    )

    data class DeviceCandidate(
        val deviceId: Int,
        val descriptor: String,
        val name: String,
        val sources: Int,
        val isVirtual: Boolean,
        val hasPrimaryButtons: Boolean,
        val motionRangeCount: Int,
    )

    fun isBuiltInHandheldName(name: String): Boolean =
        HANDHELD_TOKENS.any { token -> name.contains(token, ignoreCase = true) }

    fun classifyConnection(
        isExternal: Boolean?,
        hasBluetoothAddress: Boolean,
        isUsbAttached: Boolean,
        name: String,
    ): Connection = when {
        isExternal == false || isBuiltInHandheldName(name) -> Connection.BUILT_IN
        hasBluetoothAddress -> Connection.BLUETOOTH
        isUsbAttached -> Connection.USB
        else -> Connection.UNKNOWN
    }

    /**
     * Brand and default glyphs from vendor id first, name second (INPUT.md §2).
     */
    fun classifyBrandAndGlyphs(
        vendorId: Int,
        name: String,
        isBuiltIn: Boolean = false,
    ): BrandGlyph {
        return when (vendorId) {
            VENDOR_GAMESIR -> BrandGlyph(PadBrand.GAMESIR, GlyphSet.XBOX)
            VENDOR_EIGHTBITDO -> {
                val glyphs = if (isNintendoNamed(name)) GlyphSet.NINTENDO else GlyphSet.XBOX
                BrandGlyph(PadBrand.EIGHTBITDO, glyphs)
            }
            VENDOR_XBOX -> BrandGlyph(PadBrand.XBOX, GlyphSet.XBOX)
            VENDOR_PLAYSTATION -> BrandGlyph(PadBrand.PLAYSTATION, GlyphSet.PLAYSTATION)
            VENDOR_NINTENDO -> BrandGlyph(PadBrand.NINTENDO, GlyphSet.NINTENDO)
            else -> when {
                name.contains("gamesir", ignoreCase = true) ->
                    BrandGlyph(PadBrand.GAMESIR, GlyphSet.XBOX)
                isBuiltIn || isBuiltInHandheldName(name) -> {
                    val glyphs = when {
                        name.contains("nintendo", ignoreCase = true) || name.contains("switch", ignoreCase = true) ->
                            GlyphSet.NINTENDO
                        name.contains("playstation", ignoreCase = true) || name.contains("dualshock", ignoreCase = true) ||
                            name.contains("dualsense", ignoreCase = true) ->
                            GlyphSet.PLAYSTATION
                        else -> GlyphSet.XBOX
                    }
                    BrandGlyph(PadBrand.BUILT_IN_HANDHELD, glyphs)
                }
                else -> BrandGlyph(PadBrand.GENERIC, GlyphSet.XBOX)
            }
        }
    }

    private fun isNintendoNamed(name: String): Boolean =
        name.contains("switch", ignoreCase = true) ||
            Regex("\\bNS\\b", RegexOption.IGNORE_CASE).containsMatchIn(name)

    fun isGamepadCandidate(candidate: DeviceCandidate): Boolean {
        if (candidate.isVirtual) return false
        val hasGamepad = (candidate.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val hasJoystick = (candidate.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (!hasGamepad && !hasJoystick) return false
        return candidate.hasPrimaryButtons
    }

    /**
     * Merge multi-node physical pads by descriptor, keeping the gamepad node with the richest capability.
     */
    fun mergeByDescriptor(candidates: List<DeviceCandidate>): List<DeviceCandidate> {
        val valid = candidates.filter(::isGamepadCandidate)
        return valid
            .groupBy { it.descriptor.ifBlank { "device_${it.deviceId}" } }
            .values
            .map { group ->
                group.maxBy { c ->
                    val gamepadScore = if ((c.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) 100 else 0
                    val joyScore = if ((c.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) 50 else 0
                    gamepadScore + joyScore + c.motionRangeCount
                }
            }
            .sortedBy { it.deviceId }
    }

    fun isExtraKey(keyCode: Int): Boolean =
        keyCode > 0 && keyCode !in STANDARD_GAMEPAD_KEYS && keyCode !in IGNORED_SYSTEM_KEYS

    fun toCandidate(device: InputDevice): DeviceCandidate {
        val hasButtons = runCatching {
            device.hasKeys(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B).any { it }
        }.getOrDefault(false)
        return DeviceCandidate(
            deviceId = device.id,
            descriptor = device.descriptor.orEmpty().ifBlank { "device_${device.id}" },
            name = device.name.orEmpty().ifBlank { "Controller" },
            sources = device.sources,
            isVirtual = device.isVirtual,
            hasPrimaryButtons = hasButtons,
            motionRangeCount = device.motionRanges?.size ?: 0,
        )
    }

    fun hasAnalogTriggers(device: InputDevice): Boolean =
        device.motionRanges?.any { it.axis in ANALOG_TRIGGER_AXES } == true

    fun hasRumble(device: InputDevice): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { device.vibratorManager.vibratorIds.isNotEmpty() }.getOrDefault(false)
        } else {
            @Suppress("DEPRECATION")
            runCatching { device.vibrator.hasVibrator() }.getOrDefault(false)
        }

    fun isExternalDevice(device: InputDevice): Boolean? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { device.isExternal }.getOrNull()
        } else {
            null
        }
}
