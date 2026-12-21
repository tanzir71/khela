// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.input

import android.content.Context
import android.view.KeyEvent
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tanzir71.khela.contracts.Binding
import io.github.tanzir71.khela.contracts.BindingStore
import io.github.tanzir71.khela.contracts.GlyphSet
import io.github.tanzir71.khela.contracts.PadAction
import io.github.tanzir71.khela.contracts.SystemId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.inputDataStore: DataStore<Preferences> by preferencesDataStore(name = "khela_input")

@Serializable
private data class BindingDto(val keyCode: Int, val target: Int)

@Singleton
class PadPreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dataStore = context.inputDataStore

    suspend fun isKnownDescriptor(descriptor: String): Boolean {
        val known = dataStore.data.first()[KEY_KNOWN_PADS].orEmpty()
        return descriptor in known
    }

    suspend fun markKnownDescriptor(descriptor: String) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_KNOWN_PADS].orEmpty()
            prefs[KEY_KNOWN_PADS] = current + descriptor
        }
    }

    suspend fun getGlyphOverride(descriptor: String): GlyphSet? {
        val raw = dataStore.data.first()[stringPreferencesKey("glyph_$descriptor")] ?: return null
        return runCatching { GlyphSet.valueOf(raw) }.getOrNull()
    }

    suspend fun setGlyphOverride(descriptor: String, glyphs: GlyphSet?) {
        dataStore.edit { prefs ->
            val key = stringPreferencesKey("glyph_$descriptor")
            if (glyphs == null) prefs.remove(key) else prefs[key] = glyphs.name
        }
    }

    suspend fun isAbSwapped(descriptor: String): Boolean =
        dataStore.data.first()[booleanPreferencesKey("abswap_$descriptor")] ?: false

    suspend fun setAbSwapped(descriptor: String, swapped: Boolean) {
        dataStore.edit { prefs ->
            prefs[booleanPreferencesKey("abswap_$descriptor")] = swapped
        }
    }

    suspend fun getExtraKeys(descriptor: String): Set<Int> {
        val raw = dataStore.data.first()[stringSetPreferencesKey("extra_$descriptor")].orEmpty()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    suspend fun addExtraKey(descriptor: String, keyCode: Int): Set<Int> {
        var updated = emptySet<Int>()
        dataStore.edit { prefs ->
            val key = stringSetPreferencesKey("extra_$descriptor")
            val next = prefs[key].orEmpty() + keyCode.toString()
            prefs[key] = next
            updated = next.mapNotNull { it.toIntOrNull() }.toSet()
        }
        return updated
    }

    companion object {
        private val KEY_KNOWN_PADS = stringSetPreferencesKey("known_pad_descriptors")
    }
}

@Singleton
class DataStoreBindingStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : BindingStore {

    private val dataStore = context.inputDataStore
    private val json = Json { ignoreUnknownKeys = true }

    override fun bindings(system: SystemId, descriptor: String?): Flow<List<Binding>> =
        dataStore.data.map { prefs ->
            val key = bindingsKey(system, descriptor)
            val raw = prefs[key]
            if (raw != null) {
                runCatching {
                    json.decodeFromString<List<BindingDto>>(raw).map { Binding(it.keyCode, it.target) }
                }.getOrDefault(if (descriptor == null) defaultPositionalBindings() else emptyList())
            } else {
                if (descriptor == null) defaultPositionalBindings() else emptyList()
            }
        }

    override suspend fun setBinding(system: SystemId, descriptor: String?, binding: Binding) {
        dataStore.edit { prefs ->
            val key = bindingsKey(system, descriptor)
            val existing = prefs[key]?.let {
                runCatching { json.decodeFromString<List<BindingDto>>(it) }.getOrNull()
            } ?: if (descriptor == null) {
                defaultPositionalBindings().map { BindingDto(it.keyCode, it.target) }
            } else {
                emptyList()
            }
            val updated = existing.filterNot { it.target == binding.target } +
                BindingDto(binding.keyCode, binding.target)
            prefs[key] = json.encodeToString(updated)
        }
    }

    override suspend fun resetBindings(system: SystemId, descriptor: String?) {
        dataStore.edit { prefs ->
            prefs.remove(bindingsKey(system, descriptor))
        }
    }

    override fun hotkeys(descriptor: String?): Flow<Map<PadAction, List<Int>>> =
        dataStore.data.map { prefs ->
            val defaults = if (descriptor == null) defaultHotkeys() else emptyMap()
            val raw = prefs[hotkeysKey(descriptor)] ?: return@map defaults
            val decoded = runCatching {
                json.decodeFromString<Map<String, List<Int>>>(raw)
            }.getOrDefault(emptyMap())
            val parsed = decoded.mapNotNull { (k, v) ->
                val action = runCatching { PadAction.valueOf(k) }.getOrNull() ?: return@mapNotNull null
                action to v
            }.toMap()
            defaults + parsed
        }

    override suspend fun setHotkey(descriptor: String?, action: PadAction, keys: List<Int>?) {
        dataStore.edit { prefs ->
            val key = hotkeysKey(descriptor)
            val current = prefs[key]?.let {
                runCatching { json.decodeFromString<Map<String, List<Int>>>(it) }.getOrNull()
            }.orEmpty().toMutableMap()
            if (keys.isNullOrEmpty()) {
                current.remove(action.name)
            } else {
                current[action.name] = keys
            }
            prefs[key] = json.encodeToString(current)
        }
    }

    private fun bindingsKey(system: SystemId, descriptor: String?): Preferences.Key<String> {
        val scope = descriptor ?: "default"
        return stringPreferencesKey("bind_${system.folder}_$scope")
    }

    private fun hotkeysKey(descriptor: String?): Preferences.Key<String> {
        val scope = descriptor ?: "default"
        return stringPreferencesKey("hotkeys_$scope")
    }

    companion object {
        // Libretro RETRO_DEVICE_ID_JOYPAD_* indices (INPUT.md §4)
        const val RETRO_B = 0
        const val RETRO_Y = 1
        const val RETRO_SELECT = 2
        const val RETRO_START = 3
        const val RETRO_UP = 4
        const val RETRO_DOWN = 5
        const val RETRO_LEFT = 6
        const val RETRO_RIGHT = 7
        const val RETRO_A = 8
        const val RETRO_X = 9
        const val RETRO_L = 10
        const val RETRO_R = 11
        const val RETRO_L2 = 12
        const val RETRO_R2 = 13
        const val RETRO_L3 = 14
        const val RETRO_R3 = 15

        fun defaultPositionalBindings(): List<Binding> = listOf(
            Binding(KeyEvent.KEYCODE_BUTTON_A, RETRO_B),
            Binding(KeyEvent.KEYCODE_BUTTON_B, RETRO_A),
            Binding(KeyEvent.KEYCODE_BUTTON_X, RETRO_Y),
            Binding(KeyEvent.KEYCODE_BUTTON_Y, RETRO_X),
            Binding(KeyEvent.KEYCODE_BUTTON_L1, RETRO_L),
            Binding(KeyEvent.KEYCODE_BUTTON_R1, RETRO_R),
            Binding(KeyEvent.KEYCODE_BUTTON_L2, RETRO_L2),
            Binding(KeyEvent.KEYCODE_BUTTON_R2, RETRO_R2),
            Binding(KeyEvent.KEYCODE_BUTTON_THUMBL, RETRO_L3),
            Binding(KeyEvent.KEYCODE_BUTTON_THUMBR, RETRO_R3),
            Binding(KeyEvent.KEYCODE_BUTTON_SELECT, RETRO_SELECT),
            Binding(KeyEvent.KEYCODE_BUTTON_START, RETRO_START),
            Binding(KeyEvent.KEYCODE_DPAD_UP, RETRO_UP),
            Binding(KeyEvent.KEYCODE_DPAD_DOWN, RETRO_DOWN),
            Binding(KeyEvent.KEYCODE_DPAD_LEFT, RETRO_LEFT),
            Binding(KeyEvent.KEYCODE_DPAD_RIGHT, RETRO_RIGHT),
        )

        fun defaultHotkeys(): Map<PadAction, List<Int>> = mapOf(
            PadAction.OPEN_MENU to listOf(KeyEvent.KEYCODE_BUTTON_MODE),
            PadAction.QUICK_SAVE to listOf(KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_R1),
            PadAction.QUICK_LOAD to listOf(KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_L1),
            PadAction.FAST_FORWARD_HOLD to listOf(KeyEvent.KEYCODE_BUTTON_R2),
            PadAction.NEXT_SLOT to listOf(KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_DPAD_RIGHT),
            PadAction.PREV_SLOT to listOf(KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_DPAD_LEFT),
        )
    }
}
