// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.input

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.contracts.TouchElement
import io.github.tanzir71.khela.contracts.TouchLayout
import io.github.tanzir71.khela.contracts.TouchLayoutStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.touchLayoutDataStore: DataStore<Preferences> by preferencesDataStore(name = "khela_touch_layouts")

@Serializable
private data class TouchElementDto(val id: String, val cx: Float, val cy: Float, val scale: Float)

@Serializable
private data class TouchLayoutDto(
    val elements: List<TouchElementDto>,
    val opacity: Float,
    val stickyDpad: Boolean,
    val slideBetween: Boolean,
    val haptics: Boolean,
    val hideWithPad: Boolean,
)

@Singleton
class DataStoreTouchLayoutStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : TouchLayoutStore {

    private val dataStore = context.touchLayoutDataStore
    private val json = Json { ignoreUnknownKeys = true }

    override fun layout(system: SystemId): Flow<TouchLayout> =
        dataStore.data.map { prefs ->
            val raw = prefs[keyFor(system)] ?: return@map defaultTouchLayout(system)
            val dto = runCatching { json.decodeFromString<TouchLayoutDto>(raw) }.getOrNull()
                ?: return@map defaultTouchLayout(system)
            TouchLayout(
                system = system,
                elements = dto.elements.map { TouchElement(it.id, it.cx, it.cy, it.scale) },
                opacity = dto.opacity.coerceIn(0f, 1f),
                stickyDpad = dto.stickyDpad,
                slideBetween = dto.slideBetween,
                haptics = dto.haptics,
                hideWithPad = dto.hideWithPad,
            )
        }

    override suspend fun save(layout: TouchLayout) {
        val dto = TouchLayoutDto(
            elements = layout.elements.map { TouchElementDto(it.id, it.cx, it.cy, it.scale) },
            opacity = layout.opacity.coerceIn(0f, 1f),
            stickyDpad = layout.stickyDpad,
            slideBetween = layout.slideBetween,
            haptics = layout.haptics,
            hideWithPad = layout.hideWithPad,
        )
        dataStore.edit { prefs ->
            prefs[keyFor(layout.system)] = json.encodeToString(dto)
        }
    }

    override suspend fun reset(system: SystemId) {
        dataStore.edit { prefs ->
            prefs.remove(keyFor(system))
        }
    }

    private fun keyFor(system: SystemId): Preferences.Key<String> =
        stringPreferencesKey("layout_${system.folder}")

    companion object {
        /**
         * Normalised (0..1) per-system default touch layouts derived from S05-ingame-touch-landscape
         * (960 x 540 reference frame) and INPUT.md §6.
         */
        fun defaultTouchLayout(system: SystemId): TouchLayout {
            val common = listOf(
                TouchElement("menu", 0.044f, 0.174f, 1.0f),
                TouchElement("ff", 0.956f, 0.174f, 1.0f),
            )
            val systemElements = when (system) {
                SystemId.NES, SystemId.GB, SystemId.GBC -> listOf(
                    TouchElement("dpad", 0.110f, 0.785f, 1.0f),
                    TouchElement("b", 0.820f, 0.815f, 1.0f),
                    TouchElement("a", 0.905f, 0.755f, 1.0f),
                    TouchElement("select", 0.458f, 0.935f, 1.0f),
                    TouchElement("start", 0.542f, 0.935f, 1.0f),
                )
                SystemId.GBA -> listOf(
                    TouchElement("l", 0.075f, 0.078f, 1.0f),
                    TouchElement("r", 0.925f, 0.078f, 1.0f),
                    TouchElement("dpad", 0.110f, 0.785f, 1.0f),
                    TouchElement("b", 0.820f, 0.815f, 1.0f),
                    TouchElement("a", 0.905f, 0.755f, 1.0f),
                    TouchElement("select", 0.458f, 0.935f, 1.0f),
                    TouchElement("start", 0.542f, 0.935f, 1.0f),
                )
                SystemId.SNES, SystemId.NDS -> listOf(
                    TouchElement("l", 0.075f, 0.078f, 1.0f),
                    TouchElement("r", 0.925f, 0.078f, 1.0f),
                    TouchElement("dpad", 0.110f, 0.785f, 1.0f),
                    TouchElement("y", 0.880f, 0.695f, 1.0f),
                    TouchElement("x", 0.825f, 0.790f, 1.0f),
                    TouchElement("b", 0.935f, 0.790f, 1.0f),
                    TouchElement("a", 0.880f, 0.885f, 1.0f),
                    TouchElement("select", 0.458f, 0.935f, 1.0f),
                    TouchElement("start", 0.542f, 0.935f, 1.0f),
                )
                SystemId.MEGADRIVE, SystemId.SEGA_CD -> listOf(
                    TouchElement("dpad", 0.110f, 0.785f, 1.0f),
                    TouchElement("a", 0.790f, 0.830f, 1.0f),
                    TouchElement("b", 0.865f, 0.780f, 1.0f),
                    TouchElement("c", 0.935f, 0.730f, 1.0f),
                    TouchElement("start", 0.500f, 0.935f, 1.0f),
                )
                SystemId.MASTER_SYSTEM, SystemId.GAME_GEAR -> listOf(
                    TouchElement("dpad", 0.110f, 0.785f, 1.0f),
                    TouchElement("b", 0.820f, 0.815f, 1.0f),
                    TouchElement("a", 0.905f, 0.755f, 1.0f),
                    TouchElement("start", 0.500f, 0.935f, 1.0f),
                )
                SystemId.N64 -> listOf(
                    TouchElement("l", 0.075f, 0.078f, 1.0f),
                    TouchElement("r", 0.925f, 0.078f, 1.0f),
                    TouchElement("z", 0.075f, 0.300f, 1.0f),
                    TouchElement("stick", 0.110f, 0.785f, 1.0f),
                    TouchElement("dpad", 0.110f, 0.520f, 0.82f),
                    TouchElement("a", 0.880f, 0.875f, 1.0f),
                    TouchElement("b", 0.805f, 0.800f, 1.0f),
                    TouchElement("c_up", 0.905f, 0.610f, 0.80f),
                    TouchElement("c_down", 0.905f, 0.735f, 0.80f),
                    TouchElement("c_left", 0.855f, 0.675f, 0.80f),
                    TouchElement("c_right", 0.950f, 0.675f, 0.80f),
                    TouchElement("start", 0.500f, 0.935f, 1.0f),
                )
                SystemId.PSX -> listOf(
                    TouchElement("l", 0.075f, 0.078f, 1.0f),
                    TouchElement("l2", 0.190f, 0.078f, 0.90f),
                    TouchElement("r", 0.925f, 0.078f, 1.0f),
                    TouchElement("r2", 0.810f, 0.078f, 0.90f),
                    TouchElement("dpad", 0.110f, 0.785f, 1.0f),
                    TouchElement("y", 0.880f, 0.695f, 1.0f),
                    TouchElement("x", 0.825f, 0.790f, 1.0f),
                    TouchElement("b", 0.935f, 0.790f, 1.0f),
                    TouchElement("a", 0.880f, 0.885f, 1.0f),
                    TouchElement("select", 0.458f, 0.935f, 1.0f),
                    TouchElement("start", 0.542f, 0.935f, 1.0f),
                )
                SystemId.PSP -> listOf(
                    TouchElement("l", 0.075f, 0.078f, 1.0f),
                    TouchElement("r", 0.925f, 0.078f, 1.0f),
                    TouchElement("stick", 0.110f, 0.815f, 1.0f),
                    TouchElement("dpad", 0.110f, 0.545f, 0.85f),
                    TouchElement("y", 0.880f, 0.695f, 1.0f),
                    TouchElement("x", 0.825f, 0.790f, 1.0f),
                    TouchElement("b", 0.935f, 0.790f, 1.0f),
                    TouchElement("a", 0.880f, 0.885f, 1.0f),
                    TouchElement("select", 0.458f, 0.935f, 1.0f),
                    TouchElement("start", 0.542f, 0.935f, 1.0f),
                )
                SystemId.PCE, SystemId.ATARI7800, SystemId.NGP -> listOf(
                    TouchElement("dpad", 0.110f, 0.785f, 1.0f),
                    TouchElement("b", 0.820f, 0.815f, 1.0f),
                    TouchElement("a", 0.905f, 0.755f, 1.0f),
                    TouchElement("select", 0.458f, 0.935f, 1.0f),
                    TouchElement("start", 0.542f, 0.935f, 1.0f),
                )
                SystemId.WONDERSWAN -> listOf(
                    TouchElement("dpad", 0.110f, 0.785f, 1.0f),
                    TouchElement("b", 0.820f, 0.815f, 1.0f),
                    TouchElement("a", 0.905f, 0.755f, 1.0f),
                    TouchElement("start", 0.500f, 0.935f, 1.0f),
                )
                SystemId.ATARI2600 -> listOf(
                    TouchElement("stick", 0.110f, 0.785f, 1.0f),
                    TouchElement("a", 0.880f, 0.800f, 1.10f),
                    TouchElement("select", 0.458f, 0.935f, 1.0f),
                    TouchElement("start", 0.542f, 0.935f, 1.0f),
                )
                SystemId.LYNX -> listOf(
                    TouchElement("l", 0.075f, 0.078f, 1.0f),
                    TouchElement("r", 0.925f, 0.078f, 1.0f),
                    TouchElement("dpad", 0.110f, 0.785f, 1.0f),
                    TouchElement("b", 0.820f, 0.815f, 1.0f),
                    TouchElement("a", 0.905f, 0.755f, 1.0f),
                    TouchElement("start", 0.500f, 0.935f, 1.0f),
                )
                SystemId.ARCADE -> listOf(
                    TouchElement("dpad", 0.110f, 0.785f, 1.0f),
                    TouchElement("y", 0.880f, 0.695f, 1.0f),
                    TouchElement("x", 0.825f, 0.790f, 1.0f),
                    TouchElement("b", 0.935f, 0.790f, 1.0f),
                    TouchElement("a", 0.880f, 0.885f, 1.0f),
                    TouchElement("l", 0.075f, 0.078f, 1.0f),
                    TouchElement("r", 0.925f, 0.078f, 1.0f),
                    TouchElement("select", 0.458f, 0.935f, 1.0f),
                    TouchElement("start", 0.542f, 0.935f, 1.0f),
                )
            }
            return TouchLayout(
                system = system,
                elements = common + systemElements,
                opacity = 0.60f,
                stickyDpad = true,
                slideBetween = true,
                haptics = true,
                hideWithPad = true,
            )
        }
    }
}
