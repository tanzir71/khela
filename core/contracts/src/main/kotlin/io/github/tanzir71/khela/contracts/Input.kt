// FROZEN CONTRACT. Copy into :core:contracts unchanged. Behaviour is specified in handoff/INPUT.md.
package io.github.tanzir71.khela.contracts

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

enum class PadBrand { GAMESIR, EIGHTBITDO, XBOX, PLAYSTATION, NINTENDO, BUILT_IN_HANDHELD, GENERIC }

/** Which face-button lettering the UI legends draw. */
enum class GlyphSet { XBOX, NINTENDO, PLAYSTATION }

enum class Connection { USB, BLUETOOTH, BUILT_IN, UNKNOWN }

data class Pad(
    val deviceId: Int,
    /** InputDevice.getDescriptor(): stable across reconnects; key for per-pad settings. */
    val descriptor: String,
    val name: String,
    val vendorId: Int,
    val productId: Int,
    val brand: PadBrand,
    val connection: Connection,
    val glyphs: GlyphSet,
    /** The pad reports B where its label says A (Switch mode, GameSir A/B swap). Set by the one-press check. */
    val abSwapped: Boolean,
    /** 1..4, null until assigned. */
    val player: Int?,
    val hasRumble: Boolean,
    val hasAnalogTriggers: Boolean,
    /** Key codes seen from this pad that are outside the standard set (back paddles L4/R4, M1/M2, screenshot). */
    val extraKeys: Set<Int>,
)

sealed interface PadEvent {
    data class Connected(val pad: Pad, val firstTime: Boolean) : PadEvent
    data class Disconnected(val pad: Pad) : PadEvent
}

interface PadManager {
    val pads: StateFlow<List<Pad>>
    val events: SharedFlow<PadEvent>
    /** Glyphs of the pad used most recently; drives every button legend in the UI. Falls back to XBOX. */
    val activeGlyphs: StateFlow<GlyphSet>
    /** True while any non-built-in pad is connected; the touch overlay hides when this is true (setting). */
    val externalPadConnected: StateFlow<Boolean>
    fun assignPlayer(deviceId: Int, player: Int)
    suspend fun setGlyphOverride(descriptor: String, glyphs: GlyphSet?)
    suspend fun setAbSwapped(descriptor: String, swapped: Boolean)
}

/** App actions reachable from a pad without the touch screen. */
enum class PadAction {
    OPEN_MENU, QUICK_SAVE, QUICK_LOAD, FAST_FORWARD_HOLD, FAST_FORWARD_TOGGLE, SCREENSHOT, NEXT_SLOT, PREV_SLOT,
}

/** target = libretro RETRO_DEVICE_ID_JOYPAD_* index (0..15). */
data class Binding(val keyCode: Int, val target: Int)

interface BindingStore {
    /** descriptor = null for the per-system default; non-null for a per-pad override. */
    fun bindings(system: SystemId, descriptor: String?): Flow<List<Binding>>
    suspend fun setBinding(system: SystemId, descriptor: String?, binding: Binding)
    suspend fun resetBindings(system: SystemId, descriptor: String?)
    /** A hotkey is a single key or a two-key chord encoded as listOf(k1, k2). */
    fun hotkeys(descriptor: String?): Flow<Map<PadAction, List<Int>>>
    suspend fun setHotkey(descriptor: String?, action: PadAction, keys: List<Int>?)
}

/** Positions are normalised 0..1 of the screen, so one layout fits every phone. */
data class TouchElement(val id: String, val cx: Float, val cy: Float, val scale: Float)

data class TouchLayout(
    val system: SystemId,
    val elements: List<TouchElement>,
    val opacity: Float,
    val stickyDpad: Boolean,
    val slideBetween: Boolean,
    val haptics: Boolean,
    val hideWithPad: Boolean,
)

interface TouchLayoutStore {
    fun layout(system: SystemId): Flow<TouchLayout>
    suspend fun save(layout: TouchLayout)
    suspend fun reset(system: SystemId)
}
