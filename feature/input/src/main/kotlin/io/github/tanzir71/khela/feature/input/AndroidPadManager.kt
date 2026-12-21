// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.input

import android.content.Context
import android.hardware.input.InputManager
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.view.InputDevice
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tanzir71.khela.contracts.Connection
import io.github.tanzir71.khela.contracts.GlyphSet
import io.github.tanzir71.khela.contracts.Pad
import io.github.tanzir71.khela.contracts.PadEvent
import io.github.tanzir71.khela.contracts.PadManager
import io.github.tanzir71.khela.data.input.PadPreferencesStore
import io.github.tanzir71.khela.data.input.PadRumbleSink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class LivePadInput(
    val deviceId: Int? = null,
    val pressedKeys: Set<Int> = emptySet(),
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
)

/**
 * Android [InputManager]-backed implementation of [PadManager] (INPUT.md §2 & §3).
 */
@Singleton
class AndroidPadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val padPreferencesStore: PadPreferencesStore,
) : PadManager, PadRumbleSink {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
    private val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager

    private val _pads = MutableStateFlow<List<Pad>>(emptyList())
    override val pads: StateFlow<List<Pad>> = _pads.asStateFlow()

    private val _events = MutableSharedFlow<PadEvent>(extraBufferCapacity = 16)
    override val events: SharedFlow<PadEvent> = _events.asSharedFlow()

    private val _activeGlyphs = MutableStateFlow(GlyphSet.XBOX)
    override val activeGlyphs: StateFlow<GlyphSet> = _activeGlyphs.asStateFlow()

    private val _externalPadConnected = MutableStateFlow(false)
    override val externalPadConnected: StateFlow<Boolean> = _externalPadConnected.asStateFlow()

    private val _liveInput = MutableStateFlow(LivePadInput())
    val liveInput: StateFlow<LivePadInput> = _liveInput.asStateFlow()

    private var lastActiveDeviceId: Int? = null
    private val orderedExtraKeys = mutableMapOf<String, LinkedHashSet<Int>>()
    private val manualPlayerAssignments = mutableMapOf<String, Int>()
    private val glyphOverrides = mutableMapOf<String, GlyphSet?>()
    private val abSwappedMap = mutableMapOf<String, Boolean>()

    private val deviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) {
            scope.launch { refreshDevices(emitEvents = true) }
        }

        override fun onInputDeviceRemoved(deviceId: Int) {
            scope.launch { refreshDevices(emitEvents = true) }
        }

        override fun onInputDeviceChanged(deviceId: Int) {
            scope.launch { refreshDevices(emitEvents = false) }
        }
    }

    init {
        inputManager?.registerInputDeviceListener(deviceListener, mainHandler)
        scope.launch { refreshDevices(emitEvents = false) }
    }

    override fun assignPlayer(deviceId: Int, player: Int) {
        val targetPlayer = player.coerceIn(1, MAX_PLAYERS)
        val current = _pads.value
        val target = current.firstOrNull { it.deviceId == deviceId } ?: return
        val previousHolder = current.firstOrNull { it.player == targetPlayer && it.deviceId != deviceId }
        val oldPlayer = target.player

        manualPlayerAssignments[target.descriptor] = targetPlayer
        if (previousHolder != null) {
            if (oldPlayer != null) {
                manualPlayerAssignments[previousHolder.descriptor] = oldPlayer
            } else {
                manualPlayerAssignments.remove(previousHolder.descriptor)
            }
        }

        _pads.update { list ->
            list.map { pad ->
                when (pad.deviceId) {
                    deviceId -> pad.copy(player = targetPlayer)
                    previousHolder?.deviceId -> pad.copy(player = oldPlayer)
                    else -> pad
                }
            }
        }
    }

    fun assignNextFreePlayer(deviceId: Int): Int? {
        val current = _pads.value
        val pad = current.firstOrNull { it.deviceId == deviceId } ?: return null
        if (pad.player != null) return pad.player
        val used = current.mapNotNull { it.player }.toSet()
        val next = (1..MAX_PLAYERS).firstOrNull { it !in used } ?: return null
        assignPlayer(deviceId, next)
        return next
    }

    override suspend fun setGlyphOverride(descriptor: String, glyphs: GlyphSet?) {
        padPreferencesStore.setGlyphOverride(descriptor, glyphs)
        glyphOverrides[descriptor] = glyphs
        _pads.update { list ->
            list.map { pad ->
                if (pad.descriptor == descriptor) {
                    val defaultGlyphs = PadClassifier.classifyBrandAndGlyphs(
                        vendorId = pad.vendorId,
                        name = pad.name,
                        isBuiltIn = pad.connection == Connection.BUILT_IN,
                    ).defaultGlyphs
                    pad.copy(glyphs = glyphs ?: defaultGlyphs)
                } else {
                    pad
                }
            }
        }
        recomputeActiveGlyphs()
    }

    override suspend fun setAbSwapped(descriptor: String, swapped: Boolean) {
        padPreferencesStore.setAbSwapped(descriptor, swapped)
        abSwappedMap[descriptor] = swapped
        _pads.update { list ->
            list.map { pad ->
                if (pad.descriptor == descriptor) pad.copy(abSwapped = swapped) else pad
            }
        }
    }

    fun getGlyphOverride(descriptor: String): GlyphSet? = glyphOverrides[descriptor]

    fun padForDevice(deviceId: Int): Pad? = _pads.value.firstOrNull { it.deviceId == deviceId }

    fun orderedExtraKeysFor(descriptor: String): List<Int> =
        orderedExtraKeys[descriptor]?.toList()
            ?: _pads.value.firstOrNull { it.descriptor == descriptor }?.extraKeys?.toList()
            ?: emptyList()

    /**
     * Records a live key event from a connected pad: updates [activeGlyphs], live test strip,
     * extra-key discovery (INPUT.md §2 & §3.5), and player join if unassigned.
     */
    fun recordKeyInput(deviceId: Int, keyCode: Int, pressed: Boolean) {
        val pad = padForDevice(deviceId) ?: return
        lastActiveDeviceId = deviceId
        _activeGlyphs.value = pad.glyphs
        if (pad.player == null && pressed) {
            assignNextFreePlayer(deviceId)
        }
        _liveInput.update { current ->
            val baseKeys = if (current.deviceId == deviceId) current.pressedKeys else emptySet()
            val updated = if (pressed) baseKeys + keyCode else baseKeys - keyCode
            current.copy(deviceId = deviceId, pressedKeys = updated)
        }
        if (pressed && PadClassifier.isExtraKey(keyCode)) {
            val extras = orderedExtraKeys.getOrPut(pad.descriptor) { LinkedHashSet(pad.extraKeys) }
            if (extras.add(keyCode)) {
                val snapshot = extras.toSet()
                _pads.update { list ->
                    list.map { if (it.descriptor == pad.descriptor) it.copy(extraKeys = snapshot) else it }
                }
                scope.launch {
                    padPreferencesStore.addExtraKey(pad.descriptor, keyCode)
                }
            }
        }
    }

    fun recordTriggerInput(deviceId: Int, leftTrigger: Float, rightTrigger: Float) {
        val pad = padForDevice(deviceId) ?: return
        if (leftTrigger > 0.05f || rightTrigger > 0.05f) {
            lastActiveDeviceId = deviceId
            _activeGlyphs.value = pad.glyphs
        }
        _liveInput.update { current ->
            current.copy(
                deviceId = deviceId,
                leftTrigger = leftTrigger.coerceIn(0f, 1f),
                rightTrigger = rightTrigger.coerceIn(0f, 1f),
            )
        }
    }

    /**
     * Drives gamepad vibration motors (INPUT.md §3.8):
     * amplitude = strength * 255, 60 ms one-shot refresh.
     */
    override fun rumble(port: Int, weak: Float, strong: Float) {
        val player = port + 1
        val pad = _pads.value.firstOrNull { it.player == player && it.hasRumble } ?: return
        val device = InputDevice.getDevice(pad.deviceId) ?: return
        val strongAmp = (strong.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
        val weakAmp = (weak.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val mgr = device.vibratorManager
                val ids = mgr.vibratorIds
                if (ids.isEmpty()) return
                if (ids.size >= 2) {
                    vibrateOne(mgr.getVibrator(ids[0]), strongAmp)
                    vibrateOne(mgr.getVibrator(ids[1]), weakAmp)
                } else {
                    vibrateOne(mgr.getVibrator(ids[0]), maxOf(strongAmp, weakAmp))
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                vibrateOne(device.vibrator, maxOf(strongAmp, weakAmp))
            }
        }
    }

    private fun vibrateOne(vibrator: android.os.Vibrator, amplitude: Int) {
        if (amplitude <= 0) {
            vibrator.cancel()
        } else {
            vibrator.vibrate(VibrationEffect.createOneShot(RUMBLE_REFRESH_MS, amplitude))
        }
    }

    internal suspend fun refreshDevices(emitEvents: Boolean) {
        val previous = _pads.value
        val previousByDesc = previous.associateBy { it.descriptor }

        val deviceIds = runCatching { InputDevice.getDeviceIds() }.getOrDefault(IntArray(0))
        val devices = deviceIds.asList().mapNotNull { id -> runCatching { InputDevice.getDevice(id) }.getOrNull() }
        val deviceById = devices.associateBy { it.id }
        val mergedCandidates = PadClassifier.mergeByDescriptor(devices.map(PadClassifier::toCandidate))

        val usbVidPids: Set<Pair<Int, Int>> = runCatching {
            usbManager?.deviceList?.values?.map { it.vendorId to it.productId }?.toSet().orEmpty()
        }.getOrDefault(emptySet())

        val rawPads = mutableListOf<Pad>()
        val firstTimeDescriptors = mutableSetOf<String>()

        for (candidate in mergedCandidates) {
            val device = deviceById[candidate.deviceId] ?: continue
            val descriptor = candidate.descriptor
            val isExternal = PadClassifier.isExternalDevice(device)
            val isUsb = device.vendorId != 0 && (device.vendorId to device.productId) in usbVidPids
            val connection = PadClassifier.classifyConnection(
                isExternal = isExternal,
                hasBluetoothAddress = false,
                isUsbAttached = isUsb,
                name = candidate.name,
            )
            val brandGlyph = PadClassifier.classifyBrandAndGlyphs(
                vendorId = device.vendorId,
                name = candidate.name,
                isBuiltIn = connection == Connection.BUILT_IN,
            )

            val known = padPreferencesStore.isKnownDescriptor(descriptor)
            if (!known) {
                firstTimeDescriptors += descriptor
                padPreferencesStore.markKnownDescriptor(descriptor)
            }

            val overrideGlyphs = glyphOverrides.getOrPut(descriptor) {
                padPreferencesStore.getGlyphOverride(descriptor)
            }
            val abSwapped = abSwappedMap.getOrPut(descriptor) {
                padPreferencesStore.isAbSwapped(descriptor)
            }
            val extras = orderedExtraKeys.getOrPut(descriptor) {
                LinkedHashSet(padPreferencesStore.getExtraKeys(descriptor).sorted())
            }

            val existingPlayer = manualPlayerAssignments[descriptor]
                ?: previousByDesc[descriptor]?.player

            rawPads += Pad(
                deviceId = device.id,
                descriptor = descriptor,
                name = candidate.name,
                vendorId = device.vendorId,
                productId = device.productId,
                brand = brandGlyph.brand,
                connection = connection,
                glyphs = overrideGlyphs ?: brandGlyph.defaultGlyphs,
                abSwapped = abSwapped,
                player = existingPlayer,
                hasRumble = PadClassifier.hasRumble(device),
                hasAnalogTriggers = PadClassifier.hasAnalogTriggers(device),
                extraKeys = extras.toSet(),
            )
        }

        val assigned = assignPlayersInOrder(rawPads)
        _pads.value = assigned
        _externalPadConnected.value = assigned.any { it.connection != Connection.BUILT_IN }
        recomputeActiveGlyphs()

        if (emitEvents) {
            val currentByDesc = assigned.associateBy { it.descriptor }
            for (oldPad in previous) {
                if (oldPad.descriptor !in currentByDesc) {
                    _events.tryEmit(PadEvent.Disconnected(oldPad))
                }
            }
            for (newPad in assigned) {
                if (newPad.descriptor !in previousByDesc) {
                    _events.tryEmit(
                        PadEvent.Connected(
                            pad = newPad,
                            firstTime = newPad.descriptor in firstTimeDescriptors,
                        ),
                    )
                }
            }
        }
    }

    private fun assignPlayersInOrder(pads: List<Pad>): List<Pad> {
        val result = pads.toMutableList()
        val used = result.mapNotNull { it.player }.toMutableSet()

        // Built-in handheld controls default to Player 1 unless user reassigned
        for (i in result.indices) {
            val p = result[i]
            if (p.player == null && p.connection == Connection.BUILT_IN && 1 !in used) {
                result[i] = p.copy(player = 1)
                used += 1
            }
        }
        // Remaining pads in connection order (1..4)
        for (i in result.indices) {
            val p = result[i]
            if (p.player == null) {
                val next = (1..MAX_PLAYERS).firstOrNull { it !in used }
                if (next != null) {
                    result[i] = p.copy(player = next)
                    used += next
                }
            }
        }
        return result
    }

    private fun recomputeActiveGlyphs() {
        val current = _pads.value
        val activePad = current.firstOrNull { it.deviceId == lastActiveDeviceId }
            ?: current.firstOrNull { it.connection != Connection.BUILT_IN }
            ?: current.firstOrNull()
        _activeGlyphs.value = activePad?.glyphs ?: GlyphSet.XBOX
    }

    companion object {
        const val MAX_PLAYERS = 4
        const val RUMBLE_REFRESH_MS = 60L
    }
}
