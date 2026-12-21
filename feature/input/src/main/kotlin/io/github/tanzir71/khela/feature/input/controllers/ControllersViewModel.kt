// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input.controllers

import android.view.KeyEvent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tanzir71.khela.contracts.Binding
import io.github.tanzir71.khela.contracts.BindingStore
import io.github.tanzir71.khela.contracts.GlyphSet
import io.github.tanzir71.khela.contracts.Pad
import io.github.tanzir71.khela.contracts.PadAction
import io.github.tanzir71.khela.contracts.PadEvent
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.input.DataStoreBindingStore
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import io.github.tanzir71.khela.feature.input.AndroidPadManager
import io.github.tanzir71.khela.feature.input.GamepadInputRouter
import io.github.tanzir71.khela.feature.input.LivePadInput
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ControllersUiState(
    val pads: List<Pad> = emptyList(),
    val liveInput: LivePadInput = LivePadInput(),
    val hideTouchWithPad: Boolean = true,
    val rumbleEnabled: Boolean = true,
    val awaitingACheckDescriptor: String? = null,
    val awaitingBackButtonAssign: Boolean = false,
    val remapExpanded: Boolean = false,
    val remapSystem: SystemId = SystemId.SNES,
    val awaitingRemapTarget: Int? = null,
    val systemBindings: List<Binding> = DataStoreBindingStore.defaultPositionalBindings(),
    val padOverrides: List<Binding> = emptyList(),
    val glyphOverride: GlyphSet? = null,
    val statusNotice: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ControllersViewModel @Inject constructor(
    private val padManager: AndroidPadManager,
    private val bindingStore: BindingStore,
    private val preferences: KhelaPreferences,
    private val inputRouter: GamepadInputRouter,
) : ViewModel() {

    private val _awaitingACheck = MutableStateFlow<String?>(null)
    private val _awaitingBackAssign = MutableStateFlow(false)
    private val _remapExpanded = MutableStateFlow(false)
    private val _remapSystem = MutableStateFlow(SystemId.SNES)
    private val _awaitingRemapTarget = MutableStateFlow<Int?>(null)
    private val _statusNotice = MutableStateFlow<String?>(null)

    private val activeBindingsFlow = combine(padManager.pads, _remapSystem) { pads, sys ->
        pads.firstOrNull()?.descriptor to sys
    }.flatMapLatest { (desc, sys) ->
        if (desc == null) {
            flowOf(DataStoreBindingStore.defaultPositionalBindings() to emptyList())
        } else {
            combine(
                bindingStore.bindings(sys, null),
                bindingStore.bindings(sys, desc),
            ) { sysList, padList -> sysList to padList }
        }
    }

    val uiState: StateFlow<ControllersUiState> = combine(
        padManager.pads,
        padManager.liveInput,
        preferences.settings,
        combine(_awaitingACheck, _awaitingBackAssign, _remapExpanded, _remapSystem, _awaitingRemapTarget) { a, b, c, d, e ->
            CaptureUi(a, b, c, d, e)
        },
        combine(activeBindingsFlow, _statusNotice) { binds, notice -> binds to notice },
    ) { pads, live, settings, cap, (binds, notice) ->
        val primary = pads.firstOrNull()
        ControllersUiState(
            pads = pads,
            liveInput = live,
            hideTouchWithPad = settings.hideTouchWithPad,
            rumbleEnabled = settings.rumbleEnabled,
            awaitingACheckDescriptor = cap.awaitingACheck,
            awaitingBackButtonAssign = cap.awaitingBackAssign,
            remapExpanded = cap.remapExpanded,
            remapSystem = cap.remapSystem,
            awaitingRemapTarget = cap.awaitingRemapTarget,
            systemBindings = binds.first,
            padOverrides = binds.second,
            glyphOverride = primary?.let { padManager.getGlyphOverride(it.descriptor) },
            statusNotice = notice,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ControllersUiState())

    init {
        viewModelScope.launch {
            padManager.events.collect { event ->
                if (event is PadEvent.Connected && event.firstTime) {
                    startACheck(event.pad.descriptor)
                }
            }
        }
    }

    fun startACheck(descriptor: String) {
        _awaitingBackAssign.value = false
        _awaitingRemapTarget.value = null
        _awaitingACheck.value = descriptor
        _statusNotice.value = null
        inputRouter.setKeyCapture { deviceId, keyCode ->
            val pad = padManager.padForDevice(deviceId) ?: return@setKeyCapture false
            if (pad.descriptor != descriptor) return@setKeyCapture false
            when (keyCode) {
                KeyEvent.KEYCODE_BUTTON_B -> {
                    viewModelScope.launch { padManager.setAbSwapped(descriptor, true) }
                    _awaitingACheck.value = null
                    _statusNotice.value = "A/B swapped automatically"
                    inputRouter.setKeyCapture(null)
                    true
                }
                KeyEvent.KEYCODE_BUTTON_A -> {
                    viewModelScope.launch { padManager.setAbSwapped(descriptor, false) }
                    _awaitingACheck.value = null
                    _statusNotice.value = "Buttons match standard layout"
                    inputRouter.setKeyCapture(null)
                    true
                }
                else -> false
            }
        }
    }

    fun cancelCapture() {
        _awaitingACheck.value = null
        _awaitingBackAssign.value = false
        _awaitingRemapTarget.value = null
        inputRouter.setKeyCapture(null)
    }

    fun cycleGlyphOverride(pad: Pad) {
        val current = padManager.getGlyphOverride(pad.descriptor)
        val next = when (current) {
            null -> GlyphSet.XBOX
            GlyphSet.XBOX -> GlyphSet.NINTENDO
            GlyphSet.NINTENDO -> GlyphSet.PLAYSTATION
            GlyphSet.PLAYSTATION -> null
        }
        viewModelScope.launch {
            padManager.setGlyphOverride(pad.descriptor, next)
        }
    }

    fun startBackButtonAssign(pad: Pad) {
        _awaitingACheck.value = null
        _awaitingRemapTarget.value = null
        _awaitingBackAssign.value = true
        _statusNotice.value = "Press a back button on ${pad.name}"
        inputRouter.setKeyCapture { deviceId, keyCode ->
            val sourcePad = padManager.padForDevice(deviceId) ?: return@setKeyCapture false
            if (sourcePad.descriptor != pad.descriptor) return@setKeyCapture false
            viewModelScope.launch {
                val action = if (sourcePad.extraKeys.size <= 1) PadAction.QUICK_SAVE else PadAction.QUICK_LOAD
                bindingStore.setHotkey(pad.descriptor, action, listOf(keyCode))
            }
            _awaitingBackAssign.value = false
            _statusNotice.value = "Assigned ${KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")}"
            inputRouter.setKeyCapture(null)
            true
        }
    }

    fun toggleRemapPanel() {
        _remapExpanded.value = !_remapExpanded.value
        if (!_remapExpanded.value) {
            cancelCapture()
        }
    }

    fun selectRemapSystem(system: SystemId) {
        _remapSystem.value = system
    }

    fun startRemapTarget(pad: Pad, target: Int) {
        _awaitingACheck.value = null
        _awaitingBackAssign.value = false
        _awaitingRemapTarget.value = target
        _statusNotice.value = "Press a button on ${pad.name}"
        inputRouter.setKeyCapture { deviceId, keyCode ->
            val sourcePad = padManager.padForDevice(deviceId) ?: return@setKeyCapture false
            if (sourcePad.descriptor != pad.descriptor) return@setKeyCapture false
            val sys = _remapSystem.value
            viewModelScope.launch {
                bindingStore.setBinding(sys, pad.descriptor, Binding(keyCode = keyCode, target = target))
            }
            _awaitingRemapTarget.value = null
            _statusNotice.value = "Updated binding"
            inputRouter.setKeyCapture(null)
            true
        }
    }

    fun resetBindings(pad: Pad) {
        val sys = _remapSystem.value
        viewModelScope.launch {
            bindingStore.resetBindings(sys, pad.descriptor)
            _statusNotice.value = "Bindings reset for ${sys.displayName}"
        }
    }

    fun setHideTouchWithPad(enabled: Boolean) {
        viewModelScope.launch { preferences.setHideTouchWithPad(enabled) }
    }

    fun setRumbleEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setRumbleEnabled(enabled) }
    }

    override fun onCleared() {
        inputRouter.setKeyCapture(null)
    }

    private data class CaptureUi(
        val awaitingACheck: String?,
        val awaitingBackAssign: Boolean,
        val remapExpanded: Boolean,
        val remapSystem: SystemId,
        val awaitingRemapTarget: Int?,
    )
}
