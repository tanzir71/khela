// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tanzir71.khela.contracts.Preset
import io.github.tanzir71.khela.contracts.SystemId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.khelaPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "khela_settings")

enum class DisplayShader { SHARP, LCD, CRT, DEFAULT }
enum class AspectMode { CORE, FOUR_THREE, STRETCH }

data class AppSettings(
    val setupComplete: Boolean = false,
    val gamesFolderUri: String? = null,
    val saveRootUri: String? = null,
    val saveRootUseKhelaSubdir: Boolean = false,
    val fetchCoverArt: Boolean = true,
    val autoSaveOnLeave: Boolean = true,
    val hideTouchWithPad: Boolean = true,
    val rumbleEnabled: Boolean = true,
    val displayShader: DisplayShader = DisplayShader.SHARP,
    val aspectMode: AspectMode = AspectMode.CORE,
    val integerScale: Boolean = false,
    val lowLatencyAudio: Boolean = true,
)

@Singleton
class KhelaPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dataStore = context.khelaPrefsDataStore

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            setupComplete = prefs[KEY_SETUP_COMPLETE] ?: false,
            gamesFolderUri = prefs[KEY_GAMES_FOLDER_URI],
            saveRootUri = prefs[KEY_SAVE_ROOT_URI],
            saveRootUseKhelaSubdir = prefs[KEY_SAVE_ROOT_USE_KHELA_SUBDIR] ?: false,
            fetchCoverArt = prefs[KEY_FETCH_COVER_ART] ?: true,
            autoSaveOnLeave = prefs[KEY_AUTO_SAVE_ON_LEAVE] ?: true,
            hideTouchWithPad = prefs[KEY_HIDE_TOUCH_WITH_PAD] ?: true,
            rumbleEnabled = prefs[KEY_RUMBLE_ENABLED] ?: true,
            displayShader = prefs[KEY_DISPLAY_SHADER]?.let {
                runCatching { DisplayShader.valueOf(it) }.getOrNull()
            } ?: DisplayShader.SHARP,
            aspectMode = prefs[KEY_ASPECT_MODE]?.let {
                runCatching { AspectMode.valueOf(it) }.getOrNull()
            } ?: AspectMode.CORE,
            integerScale = prefs[KEY_INTEGER_SCALE] ?: false,
            lowLatencyAudio = prefs[KEY_LOW_LATENCY_AUDIO] ?: true,
        )
    }

    val gamesFolderUri: Flow<String?> = settings.map { it.gamesFolderUri }
    val fetchCoverArt: Flow<Boolean> = settings.map { it.fetchCoverArt }

    suspend fun setSetupComplete(done: Boolean) {
        dataStore.edit { it[KEY_SETUP_COMPLETE] = done }
    }

    suspend fun setGamesFolderUri(uri: String?) {
        dataStore.edit {
            if (uri == null) it.remove(KEY_GAMES_FOLDER_URI) else it[KEY_GAMES_FOLDER_URI] = uri
        }
    }

    suspend fun setSaveRootUri(uri: String?, useKhelaSubdir: Boolean = false) {
        dataStore.edit {
            if (uri == null) {
                it.remove(KEY_SAVE_ROOT_URI)
                it[KEY_SAVE_ROOT_USE_KHELA_SUBDIR] = false
            } else {
                it[KEY_SAVE_ROOT_URI] = uri
                it[KEY_SAVE_ROOT_USE_KHELA_SUBDIR] = useKhelaSubdir
            }
        }
    }

    suspend fun setFetchCoverArt(enabled: Boolean) {
        dataStore.edit { it[KEY_FETCH_COVER_ART] = enabled }
    }

    suspend fun setAutoSaveOnLeave(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_SAVE_ON_LEAVE] = enabled }
    }

    suspend fun setHideTouchWithPad(enabled: Boolean) {
        dataStore.edit { it[KEY_HIDE_TOUCH_WITH_PAD] = enabled }
    }

    suspend fun setRumbleEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_RUMBLE_ENABLED] = enabled }
    }

    suspend fun setDisplayShader(shader: DisplayShader) {
        dataStore.edit { it[KEY_DISPLAY_SHADER] = shader.name }
    }

    suspend fun setAspectMode(mode: AspectMode) {
        dataStore.edit { it[KEY_ASPECT_MODE] = mode.name }
    }

    suspend fun setIntegerScale(enabled: Boolean) {
        dataStore.edit { it[KEY_INTEGER_SCALE] = enabled }
    }

    suspend fun setLowLatencyAudio(enabled: Boolean) {
        dataStore.edit { it[KEY_LOW_LATENCY_AUDIO] = enabled }
    }

    fun selectedCoreId(system: SystemId): Flow<String?> = dataStore.data.map { prefs ->
        prefs[stringPreferencesKey("core_${system.folder}")]
    }

    suspend fun setSelectedCoreId(system: SystemId, coreId: String) {
        dataStore.edit { it[stringPreferencesKey("core_${system.folder}")] = coreId }
    }

    fun selectedPreset(system: SystemId): Flow<Preset> = dataStore.data.map { prefs ->
        prefs[stringPreferencesKey("preset_${system.folder}")]?.let {
            runCatching { Preset.valueOf(it) }.getOrNull()
        } ?: Preset.BALANCED
    }

    suspend fun setSelectedPreset(system: SystemId, preset: Preset) {
        dataStore.edit { it[stringPreferencesKey("preset_${system.folder}")] = preset.name }
    }

    companion object {
        private val KEY_SETUP_COMPLETE = booleanPreferencesKey("setup_complete")
        private val KEY_GAMES_FOLDER_URI = stringPreferencesKey("games_folder_uri")
        private val KEY_SAVE_ROOT_URI = stringPreferencesKey("save_root_uri")
        private val KEY_SAVE_ROOT_USE_KHELA_SUBDIR = booleanPreferencesKey("save_root_use_khela_subdir")
        private val KEY_FETCH_COVER_ART = booleanPreferencesKey("fetch_cover_art")
        private val KEY_AUTO_SAVE_ON_LEAVE = booleanPreferencesKey("auto_save_on_leave")
        private val KEY_HIDE_TOUCH_WITH_PAD = booleanPreferencesKey("hide_touch_with_pad")
        private val KEY_RUMBLE_ENABLED = booleanPreferencesKey("rumble_enabled")
        private val KEY_DISPLAY_SHADER = stringPreferencesKey("display_shader")
        private val KEY_ASPECT_MODE = stringPreferencesKey("aspect_mode")
        private val KEY_INTEGER_SCALE = booleanPreferencesKey("integer_scale")
        private val KEY_LOW_LATENCY_AUDIO = booleanPreferencesKey("low_latency_audio")
    }
}
