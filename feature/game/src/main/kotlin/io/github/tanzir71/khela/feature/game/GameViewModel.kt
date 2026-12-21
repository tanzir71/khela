// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.game

import android.view.KeyEvent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tanzir71.khela.contracts.AUTO_SLOT
import io.github.tanzir71.khela.contracts.AxisSource
import io.github.tanzir71.khela.contracts.BiosRepository
import io.github.tanzir71.khela.contracts.BiosStatus
import io.github.tanzir71.khela.contracts.CoreInfo
import io.github.tanzir71.khela.contracts.CoreRegistry
import io.github.tanzir71.khela.contracts.EmulationSession
import io.github.tanzir71.khela.contracts.EngineSurface
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.InputSink
import io.github.tanzir71.khela.contracts.LibraryRepository
import io.github.tanzir71.khela.contracts.MAX_MANUAL_SLOTS
import io.github.tanzir71.khela.contracts.PadAction
import io.github.tanzir71.khela.contracts.PadEvent
import io.github.tanzir71.khela.contracts.PadManager
import io.github.tanzir71.khela.contracts.Preset
import io.github.tanzir71.khela.contracts.SaveStore
import io.github.tanzir71.khela.contracts.SessionFactory
import io.github.tanzir71.khela.contracts.SessionState
import io.github.tanzir71.khela.contracts.SlotInfo
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.contracts.TouchLayout
import io.github.tanzir71.khela.contracts.TouchLayoutStore
import io.github.tanzir71.khela.data.engine.EngineSurfaceFactory
import io.github.tanzir71.khela.data.engine.SessionControls
import io.github.tanzir71.khela.data.input.ActiveInputTargetRegistry
import io.github.tanzir71.khela.data.input.GameInputTarget
import io.github.tanzir71.khela.data.input.PadRumbleSink
import io.github.tanzir71.khela.data.prefs.AspectMode
import io.github.tanzir71.khela.data.prefs.DisplayShader
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class GameToastIcon { CHECK, GAMEPAD }

data class GameToast(
    val title: String,
    val subtitle: String? = null,
    val durationMs: Long = 1600L,
    val icon: GameToastIcon = GameToastIcon.CHECK,
)

data class GameUiState(
    val game: Game? = null,
    val core: CoreInfo? = null,
    val sessionState: SessionState = SessionState.Loading,
    val fps: Float = 0f,
    val activeSlot: Int = 1,
    val speed: Int = 1,
    val fastForwardSpeed: Int = 2,
    val sidebarOpen: Boolean = false,
    val slots: List<SlotInfo> = emptyList(),
    val displayShader: DisplayShader = DisplayShader.SHARP,
    val aspectMode: AspectMode = AspectMode.CORE,
    val integerScale: Boolean = false,
    val selectedPreset: Preset = Preset.BALANCED,
    val availableDisks: Int = 1,
    val currentDisk: Int = 0,
    val autoSaveOnLeave: Boolean = true,
    val rumbleEnabled: Boolean = true,
    val padConnected: Boolean = false,
    val hideTouchWithPad: Boolean = true,
    val touchLayout: TouchLayout? = null,
    val toast: GameToast? = null,
    val errorDetail: String? = null,
    val isExiting: Boolean = false,
)

@HiltViewModel
class GameViewModel @Inject constructor(
    val surfaceFactory: EngineSurfaceFactory,
    private val sessionFactory: SessionFactory,
    private val sessionControls: SessionControls,
    private val libraryRepository: LibraryRepository,
    private val saveStore: SaveStore,
    private val coreRegistry: CoreRegistry,
    private val biosRepository: BiosRepository,
    private val preferences: KhelaPreferences,
    private val padManager: PadManager,
    private val touchLayoutStore: TouchLayoutStore,
    private val inputTargetRegistry: ActiveInputTargetRegistry,
    private val padRumbleSink: PadRumbleSink,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    @Volatile
    private var activeSession: EmulationSession? = null
    private var startedForGameId: GameId? = null
    private var sessionStartEpochMs: Long = 0L
    private var accumulatedPlayMs: Long = 0L
    private var toastJob: Job? = null
    private var firstCheckJob: Job? = null
    private var stateObserverJob: Job? = null
    private var fpsObserverJob: Job? = null
    private var slotsObserverJob: Job? = null
    private var touchLayoutJob: Job? = null
    private var rumbleJob: Job? = null
    private var periodicSramJob: Job? = null

    @Volatile
    private var pendingFirstCheckDescriptor: String? = null

    private val gameInputTarget = object : GameInputTarget {
        override val system: SystemId
            get() = _uiState.value.game?.system ?: SystemId.NES
        override val isSidebarOpen: Boolean
            get() = _uiState.value.sidebarOpen
        override val inputSink: InputSink?
            get() = activeSession?.input

        override fun onPadAction(action: PadAction, pressed: Boolean) {
            handlePadAction(action, pressed)
        }

        override fun onFirstConnectionKeyCheck(deviceId: Int, descriptor: String, keyCode: Int): Boolean {
            val expected = pendingFirstCheckDescriptor ?: return false
            if (expected != descriptor) return false
            return when (keyCode) {
                KeyEvent.KEYCODE_BUTTON_B -> {
                    pendingFirstCheckDescriptor = null
                    firstCheckJob?.cancel()
                    viewModelScope.launch { padManager.setAbSwapped(descriptor, true) }
                    showToast("A/B swapped automatically", icon = GameToastIcon.GAMEPAD)
                    true
                }
                KeyEvent.KEYCODE_BUTTON_A -> {
                    pendingFirstCheckDescriptor = null
                    firstCheckJob?.cancel()
                    viewModelScope.launch { padManager.setAbSwapped(descriptor, false) }
                    showToast("Buttons checked", icon = GameToastIcon.GAMEPAD)
                    true
                }
                else -> false
            }
        }
    }

    init {
        viewModelScope.launch {
            preferences.settings.collect { settings ->
                _uiState.update {
                    it.copy(
                        displayShader = settings.displayShader,
                        aspectMode = settings.aspectMode,
                        integerScale = settings.integerScale,
                        autoSaveOnLeave = settings.autoSaveOnLeave,
                        rumbleEnabled = settings.rumbleEnabled,
                        hideTouchWithPad = settings.hideTouchWithPad,
                    )
                }
            }
        }
        viewModelScope.launch {
            padManager.externalPadConnected.collect { connected ->
                _uiState.update { it.copy(padConnected = connected) }
            }
        }
        viewModelScope.launch {
            padManager.events.collect { event ->
                if (event is PadEvent.Connected) {
                    val subtitle = if (_uiState.value.hideTouchWithPad) {
                        "Touch controls hidden · Home opens the menu"
                    } else {
                        "Home opens the menu"
                    }
                    showToast(
                        title = "${event.pad.name} connected",
                        subtitle = subtitle,
                        durationMs = PAD_TOAST_DURATION_MS,
                        icon = GameToastIcon.GAMEPAD,
                    )
                    if (event.firstTime) {
                        firstCheckJob?.cancel()
                        firstCheckJob = viewModelScope.launch {
                            delay(PAD_TOAST_DURATION_MS)
                            pendingFirstCheckDescriptor = event.pad.descriptor
                            showToast(
                                title = "Press A to check your buttons",
                                durationMs = 4_000L,
                                icon = GameToastIcon.GAMEPAD,
                            )
                            delay(10_000L)
                            if (pendingFirstCheckDescriptor == event.pad.descriptor) {
                                pendingFirstCheckDescriptor = null
                            }
                        }
                    }
                }
            }
        }
    }

    fun startSession(
        gameId: GameId,
        resume: Boolean,
        initialSlot: Int? = null,
        surface: EngineSurface,
    ) {
        if (startedForGameId == gameId) return
        startedForGameId = gameId
        viewModelScope.launch {
            val game = libraryRepository.game(gameId).first()
            if (game == null) {
                _uiState.update {
                    it.copy(
                        sessionState = SessionState.Error(
                            io.github.tanzir71.khela.contracts.SessionError.GAME_LOAD,
                            "Game not found in library",
                        ),
                        errorDetail = "Game could not be found in your library.",
                    )
                }
                return@launch
            }
            val preset = coreRegistry.preset(game.system).first()
            _uiState.update {
                it.copy(
                    game = game,
                    selectedPreset = preset,
                    sessionState = SessionState.Loading,
                    errorDetail = null,
                )
            }

            slotsObserverJob?.cancel()
            slotsObserverJob = viewModelScope.launch {
                saveStore.slots(game).collect { list ->
                    _uiState.update { it.copy(slots = list) }
                }
            }

            touchLayoutJob?.cancel()
            touchLayoutJob = viewModelScope.launch {
                touchLayoutStore.layout(game.system).collect { layout ->
                    _uiState.update { it.copy(touchLayout = layout) }
                }
            }

            try {
                val shouldResumeAuto = if (initialSlot != null) initialSlot == AUTO_SLOT else resume
                val session = sessionFactory.open(gameId, surface, shouldResumeAuto)
                activeSession = session
                inputTargetRegistry.register(gameInputTarget)
                sessionStartEpochMs = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        core = session.core,
                    )
                }

                rumbleJob?.cancel()
                rumbleJob = viewModelScope.launch {
                    sessionControls.rumbleEvents(session).collect { sig ->
                        if (_uiState.value.rumbleEnabled) {
                            padRumbleSink.rumble(sig.port, sig.weak, sig.strong)
                        }
                    }
                }

                var pendingSlotLoad = if (initialSlot != null && initialSlot != AUTO_SLOT) initialSlot else null

                stateObserverJob?.cancel()
                stateObserverJob = viewModelScope.launch {
                    session.state.collect { st ->
                        _uiState.update { current ->
                            current.copy(
                                sessionState = st,
                                errorDetail = if (st is SessionState.Error) st.detail else current.errorDetail,
                            )
                        }
                        if (st == SessionState.Running && pendingSlotLoad != null) {
                            val slotToLoad = pendingSlotLoad!!
                            pendingSlotLoad = null
                            val ok = runCatching { session.loadState(slotToLoad) }.getOrDefault(false)
                            if (ok) {
                                showToast("Loaded slot $slotToLoad")
                            }
                        }
                    }
                }

                fpsObserverJob?.cancel()
                fpsObserverJob = viewModelScope.launch {
                    session.fps.collect { measured ->
                        _uiState.update { it.copy(fps = measured) }
                    }
                }

                maybeShowOptionalBiosToast(game.system)
                startPeriodicSramFlush()
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        sessionState = SessionState.Error(
                            io.github.tanzir71.khela.contracts.SessionError.GAME_LOAD,
                            e.message ?: "Unable to start game",
                        ),
                        errorDetail = e.message ?: "Unable to start game.",
                    )
                }
            }
        }
    }

    fun currentSession(): EmulationSession? = activeSession

    fun sendTouchKey(keyCode: Int, pressed: Boolean) {
        if (!_uiState.value.sidebarOpen) {
            activeSession?.input?.key(0, keyCode, pressed)
        }
    }

    fun sendTouchAxis(source: AxisSource, x: Float, y: Float) {
        if (!_uiState.value.sidebarOpen) {
            activeSession?.input?.axis(0, source, x, y)
        }
    }

    fun handlePadAction(action: PadAction, pressed: Boolean) {
        when (action) {
            PadAction.OPEN_MENU -> if (pressed) toggleSidebar()
            PadAction.QUICK_SAVE -> if (pressed) saveToActiveSlot()
            PadAction.QUICK_LOAD -> if (pressed) loadFromActiveSlot()
            PadAction.FAST_FORWARD_HOLD -> {
                if (pressed) {
                    setSpeed(_uiState.value.fastForwardSpeed.coerceAtLeast(2))
                } else {
                    setSpeed(1)
                }
            }
            PadAction.FAST_FORWARD_TOGGLE -> if (pressed) toggleFastForward()
            PadAction.SCREENSHOT -> if (pressed) takeScreenshot()
            PadAction.NEXT_SLOT -> if (pressed) {
                val next = (_uiState.value.activeSlot % MAX_MANUAL_SLOTS) + 1
                selectSlot(next)
                showToast("Slot $next")
            }
            PadAction.PREV_SLOT -> if (pressed) {
                val prev = if (_uiState.value.activeSlot <= 1) MAX_MANUAL_SLOTS else _uiState.value.activeSlot - 1
                selectSlot(prev)
                showToast("Slot $prev")
            }
        }
    }

    fun onBackPressed(onExitOnError: () -> Unit) {
        if (_uiState.value.sessionState is SessionState.Error) {
            onExitOnError()
            return
        }
        toggleSidebar()
    }

    fun toggleSidebar() {
        val open = !_uiState.value.sidebarOpen
        if (open) {
            val session = activeSession
            val isMultiDisc = _uiState.value.game?.fileName?.endsWith(".m3u", ignoreCase = true) == true
            val disks = if (session != null && isMultiDisc) sessionControls.availableDisks(session) else 1
            val curDisk = if (session != null && isMultiDisc) sessionControls.currentDisk(session) else 0
            pauseSession()
            _uiState.update {
                it.copy(
                    sidebarOpen = true,
                    availableDisks = disks,
                    currentDisk = curDisk,
                )
            }
        } else {
            resumeGame()
        }
    }

    fun pauseSession() {
        val now = System.currentTimeMillis()
        if (sessionStartEpochMs > 0L) {
            accumulatedPlayMs += (now - sessionStartEpochMs).coerceAtLeast(0L)
            sessionStartEpochMs = 0L
        }
        activeSession?.pause()
    }

    fun resumeGame() {
        _uiState.update { it.copy(sidebarOpen = false) }
        if (sessionStartEpochMs == 0L) {
            sessionStartEpochMs = System.currentTimeMillis()
        }
        activeSession?.resume()
    }

    fun onHostStop() {
        val session = activeSession ?: return
        val shouldAutoSave = _uiState.value.autoSaveOnLeave
        viewModelScope.launch {
            runCatching { sessionControls.flushSram(session) }
            if (shouldAutoSave) {
                runCatching { session.saveState(AUTO_SLOT) }
            }
            recordPlayDelta()
            pauseSession()
        }
    }

    fun onHostStart() {
        if (!_uiState.value.sidebarOpen && activeSession != null) {
            resumeGame()
        }
    }

    fun selectSlot(slot: Int) {
        val clamped = slot.coerceIn(1, MAX_MANUAL_SLOTS)
        _uiState.update { it.copy(activeSlot = clamped) }
    }

    fun saveToActiveSlot() {
        saveToSlot(_uiState.value.activeSlot)
    }

    fun saveToSlot(slot: Int) {
        val session = activeSession ?: return
        viewModelScope.launch {
            runCatching {
                session.saveState(slot)
                showToast("Saved to slot $slot")
            }.onFailure {
                showToast("Could not save slot $slot")
            }
        }
    }

    fun loadFromActiveSlot() {
        loadFromSlot(_uiState.value.activeSlot)
    }

    fun loadFromSlot(slot: Int) {
        val session = activeSession ?: return
        viewModelScope.launch {
            val ok = runCatching { session.loadState(slot) }.getOrDefault(false)
            if (ok) {
                val label = if (slot == AUTO_SLOT) "Loaded auto-save" else "Loaded slot $slot"
                showToast(label)
                if (_uiState.value.sidebarOpen) {
                    resumeGame()
                }
            } else {
                showToast(if (slot == AUTO_SLOT) "No auto-save yet" else "Slot $slot is empty")
            }
        }
    }

    fun toggleFastForward() {
        val current = _uiState.value.speed
        val next = if (current > 1) 1 else _uiState.value.fastForwardSpeed
        setSpeed(next)
    }

    fun setSpeed(multiplier: Int) {
        val clamped = multiplier.coerceIn(1, 4)
        activeSession?.setSpeed(clamped)
        _uiState.update {
            it.copy(
                speed = clamped,
                fastForwardSpeed = if (clamped > 1) clamped else it.fastForwardSpeed,
            )
        }
    }

    fun takeScreenshot() {
        val session = activeSession ?: return
        viewModelScope.launch {
            runCatching {
                session.screenshot()
                showToast("Screenshot saved")
            }.onFailure {
                showToast("Could not capture screenshot")
            }
        }
    }

    fun setShader(shader: DisplayShader) {
        activeSession?.let { sessionControls.setShader(it, shader) }
        _uiState.update { it.copy(displayShader = shader) }
        viewModelScope.launch { preferences.setDisplayShader(shader) }
    }

    fun setAspectMode(mode: AspectMode) {
        _uiState.update { it.copy(aspectMode = mode) }
        viewModelScope.launch { preferences.setAspectMode(mode) }
    }

    fun setIntegerScale(enabled: Boolean) {
        _uiState.update { it.copy(integerScale = enabled) }
        viewModelScope.launch { preferences.setIntegerScale(enabled) }
    }

    fun setPreset(preset: Preset) {
        val system = _uiState.value.game?.system ?: return
        _uiState.update { it.copy(selectedPreset = preset) }
        viewModelScope.launch {
            coreRegistry.setPreset(system, preset)
            showToast("Preset applies next launch")
        }
    }

    fun restartGame() {
        val session = activeSession ?: return
        sessionControls.reset(session)
        resumeGame()
        showToast("Game restarted")
    }

    fun changeDisk(index: Int) {
        val session = activeSession ?: return
        sessionControls.changeDisk(session, index)
        _uiState.update { it.copy(currentDisk = index) }
        showToast("Switched to disc ${index + 1}")
    }

    fun saveAndExit(onExited: () -> Unit) {
        closeSession(saveAuto = _uiState.value.autoSaveOnLeave, onExited = onExited)
    }

    fun exitWithoutSaving(onExited: () -> Unit) {
        closeSession(saveAuto = false, onExited = onExited)
    }

    private fun closeSession(saveAuto: Boolean, onExited: () -> Unit) {
        if (_uiState.value.isExiting) return
        _uiState.update { it.copy(isExiting = true, sidebarOpen = false) }
        inputTargetRegistry.unregister(gameInputTarget)
        periodicSramJob?.cancel()
        rumbleJob?.cancel()
        val session = activeSession
        activeSession = null
        viewModelScope.launch {
            pauseSession()
            recordPlayDelta()
            if (session != null) {
                runCatching { session.close(saveAuto = saveAuto) }
            }
            onExited()
        }
    }

    fun showToast(
        title: String,
        subtitle: String? = null,
        durationMs: Long = 1600L,
        icon: GameToastIcon = GameToastIcon.CHECK,
    ) {
        toastJob?.cancel()
        _uiState.update { it.copy(toast = GameToast(title, subtitle, durationMs, icon)) }
        toastJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { it.copy(toast = null) }
        }
    }

    private fun startPeriodicSramFlush() {
        periodicSramJob?.cancel()
        periodicSramJob = viewModelScope.launch {
            while (true) {
                delay(SRAM_FLUSH_INTERVAL_MS)
                val session = activeSession ?: break
                if (_uiState.value.sessionState == SessionState.Running) {
                    runCatching { sessionControls.flushSram(session) }
                    recordPlayDelta()
                }
            }
        }
    }

    private suspend fun maybeShowOptionalBiosToast(system: SystemId) {
        if (system in warnedBiosSystems) return
        val checks = biosRepository.status(system).first()
        if (checks.isEmpty()) return
        val hasOptional = checks.any { !it.requirement.required }
        val anyVerified = checks.any { it.status == BiosStatus.VERIFIED }
        if (hasOptional && !anyVerified) {
            warnedBiosSystems += system
            showToast("Using built-in BIOS. Some games may not work.", durationMs = 2400L)
        }
    }

    private suspend fun recordPlayDelta() {
        val game = _uiState.value.game ?: return
        val now = System.currentTimeMillis()
        if (sessionStartEpochMs > 0L) {
            accumulatedPlayMs += (now - sessionStartEpochMs).coerceAtLeast(0L)
            sessionStartEpochMs = now
        }
        val seconds = accumulatedPlayMs / 1000L
        if (seconds > 0L) {
            accumulatedPlayMs %= 1000L
            runCatching {
                libraryRepository.recordPlay(
                    id = game.id,
                    startedAt = (now - seconds * 1000L).coerceAtLeast(0L),
                    seconds = seconds,
                )
            }
        }
    }

    override fun onCleared() {
        inputTargetRegistry.unregister(gameInputTarget)
        periodicSramJob?.cancel()
        stateObserverJob?.cancel()
        fpsObserverJob?.cancel()
        slotsObserverJob?.cancel()
        touchLayoutJob?.cancel()
        rumbleJob?.cancel()
        firstCheckJob?.cancel()
    }

    companion object {
        const val SRAM_FLUSH_INTERVAL_MS = 5L * 60L * 1000L
        const val PAD_TOAST_DURATION_MS = 2_400L
        private val warnedBiosSystems = mutableSetOf<SystemId>()
    }
}
