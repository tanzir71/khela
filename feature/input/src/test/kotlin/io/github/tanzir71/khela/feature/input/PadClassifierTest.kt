// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input

import android.view.InputDevice
import android.view.KeyEvent
import io.github.tanzir71.khela.contracts.Connection
import io.github.tanzir71.khela.contracts.GlyphSet
import io.github.tanzir71.khela.contracts.PadBrand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PadClassifierTest {

    @Test
    fun brandAndGlyphsTableMatchesSpec() {
        assertEquals(
            PadClassifier.BrandGlyph(PadBrand.GAMESIR, GlyphSet.XBOX),
            PadClassifier.classifyBrandAndGlyphs(0x3537, "GameSir-G8 Plus"),
        )
        assertEquals(
            PadClassifier.BrandGlyph(PadBrand.EIGHTBITDO, GlyphSet.XBOX),
            PadClassifier.classifyBrandAndGlyphs(0x2DC8, "8BitDo Ultimate 2C"),
        )
        assertEquals(
            PadClassifier.BrandGlyph(PadBrand.EIGHTBITDO, GlyphSet.NINTENDO),
            PadClassifier.classifyBrandAndGlyphs(0x2DC8, "8BitDo SN30 Pro Switch"),
        )
        assertEquals(
            PadClassifier.BrandGlyph(PadBrand.EIGHTBITDO, GlyphSet.NINTENDO),
            PadClassifier.classifyBrandAndGlyphs(0x2DC8, "8BitDo Pro 2 NS"),
        )
        assertEquals(
            PadClassifier.BrandGlyph(PadBrand.XBOX, GlyphSet.XBOX),
            PadClassifier.classifyBrandAndGlyphs(0x045E, "Xbox Wireless Controller"),
        )
        assertEquals(
            PadClassifier.BrandGlyph(PadBrand.PLAYSTATION, GlyphSet.PLAYSTATION),
            PadClassifier.classifyBrandAndGlyphs(0x054C, "DualSense Wireless Controller"),
        )
        assertEquals(
            PadClassifier.BrandGlyph(PadBrand.NINTENDO, GlyphSet.NINTENDO),
            PadClassifier.classifyBrandAndGlyphs(0x057E, "Pro Controller"),
        )
        // Bluetooth GameSir nodes sometimes report vendor id 0
        assertEquals(
            PadClassifier.BrandGlyph(PadBrand.GAMESIR, GlyphSet.XBOX),
            PadClassifier.classifyBrandAndGlyphs(0, "GameSir-X5s"),
        )
        assertEquals(
            PadClassifier.BrandGlyph(PadBrand.BUILT_IN_HANDHELD, GlyphSet.XBOX),
            PadClassifier.classifyBrandAndGlyphs(0x1234, "Retroid Pocket 5 Controller", isBuiltIn = true),
        )
        assertEquals(
            PadClassifier.BrandGlyph(PadBrand.GENERIC, GlyphSet.XBOX),
            PadClassifier.classifyBrandAndGlyphs(0x1111, "Unknown USB Pad"),
        )
    }

    @Test
    fun connectionClassificationCoversBuiltInBluetoothUsbUnknown() {
        assertEquals(
            Connection.BUILT_IN,
            PadClassifier.classifyConnection(isExternal = false, hasBluetoothAddress = false, isUsbAttached = false, name = "Gamepad"),
        )
        assertEquals(
            Connection.BUILT_IN,
            PadClassifier.classifyConnection(isExternal = null, hasBluetoothAddress = false, isUsbAttached = false, name = "AYN Odin 2 Controller"),
        )
        assertEquals(
            Connection.BLUETOOTH,
            PadClassifier.classifyConnection(isExternal = true, hasBluetoothAddress = true, isUsbAttached = false, name = "GameSir G8 Plus"),
        )
        assertEquals(
            Connection.USB,
            PadClassifier.classifyConnection(isExternal = true, hasBluetoothAddress = false, isUsbAttached = true, name = "GameSir X5 Lite"),
        )
        assertEquals(
            Connection.UNKNOWN,
            PadClassifier.classifyConnection(isExternal = true, hasBluetoothAddress = false, isUsbAttached = false, name = "Generic Pad"),
        )
    }

    @Test
    fun mergesMultiNodePhysicalPadByDescriptorAndFiltersVirtual() {
        val consumerNode = PadClassifier.DeviceCandidate(
            deviceId = 5,
            descriptor = "abc123",
            name = "GameSir G8 Plus Consumer",
            sources = InputDevice.SOURCE_KEYBOARD,
            isVirtual = false,
            hasPrimaryButtons = false,
            motionRangeCount = 0,
        )
        val joyNode = PadClassifier.DeviceCandidate(
            deviceId = 6,
            descriptor = "abc123",
            name = "GameSir G8 Plus",
            sources = InputDevice.SOURCE_JOYSTICK,
            isVirtual = false,
            hasPrimaryButtons = true,
            motionRangeCount = 2,
        )
        val gamepadNode = PadClassifier.DeviceCandidate(
            deviceId = 7,
            descriptor = "abc123",
            name = "GameSir G8 Plus",
            sources = InputDevice.SOURCE_GAMEPAD or InputDevice.SOURCE_JOYSTICK,
            isVirtual = false,
            hasPrimaryButtons = true,
            motionRangeCount = 8,
        )
        val virtualNode = PadClassifier.DeviceCandidate(
            deviceId = 8,
            descriptor = "virt",
            name = "Virtual Pad",
            sources = InputDevice.SOURCE_GAMEPAD,
            isVirtual = true,
            hasPrimaryButtons = true,
            motionRangeCount = 4,
        )

        val merged = PadClassifier.mergeByDescriptor(listOf(consumerNode, joyNode, gamepadNode, virtualNode))
        assertEquals(1, merged.size)
        assertEquals(7, merged.first().deviceId)
    }

    @Test
    fun extraKeyDetectionExcludesStandardAndSystemKeys() {
        assertFalse(PadClassifier.isExtraKey(KeyEvent.KEYCODE_BUTTON_A))
        assertFalse(PadClassifier.isExtraKey(KeyEvent.KEYCODE_BUTTON_START))
        assertFalse(PadClassifier.isExtraKey(KeyEvent.KEYCODE_BUTTON_MODE))
        assertFalse(PadClassifier.isExtraKey(KeyEvent.KEYCODE_VOLUME_UP))
        assertTrue(PadClassifier.isExtraKey(KeyEvent.KEYCODE_BUTTON_C))
        assertTrue(PadClassifier.isExtraKey(KeyEvent.KEYCODE_BUTTON_Z))
        assertTrue(PadClassifier.isExtraKey(KeyEvent.KEYCODE_BUTTON_1))
        assertTrue(PadClassifier.isExtraKey(KeyEvent.KEYCODE_BUTTON_16))
    }
}
