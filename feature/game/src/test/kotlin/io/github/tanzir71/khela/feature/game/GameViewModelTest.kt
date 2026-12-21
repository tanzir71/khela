// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.feature.game

import android.content.Context
import android.view.View
import io.github.tanzir71.khela.contracts.AUTO_SLOT
import io.github.tanzir71.khela.contracts.AxisSource
import io.github.tanzir71.khela.contracts.BiosCheck
import io.github.tanzir71.khela.contracts.BiosImportResult
import io.github.tanzir71.khela.contracts.BiosRepository
import io.github.tanzir71.khela.contracts.BiosRequirement
import io.github.tanzir71.khela.contracts.CoreInfo
import io.github.tanzir71.khela.contracts.CoreRegistry
import io.github.tanzir71.khela.contracts.EmulationSession
import io.github.tanzir71.khela.contracts.EngineSurface
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.GlyphSet
import io.github.tanzir71.khela.contracts.InputSink
import io.github.tanzir71.khela.contracts.LibraryRepository
import io.github.tanzir71.khela.contracts.Pad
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
import io.github.tanzir71.khela.data.input.DataStoreTouchLayoutStore
import io.github.tanzir71.khela.data.input.PadRumbleSink
import io.github.tanzir71.khela.data.input.RumbleSignal
import io.github.tanzir71.khela.data.prefs.DisplayShader
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GameViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val sampleGame = Game(
        id = GameId(42L),
        system = SystemId.NES,
        title = "240p Test Suite",
        fileUri = "file:///tmp/240pee.nes",
        fileName = "240pee.nes",
        crc32 = 0x1234L,
        serial = null,
        region = "USA",
        coverUri = null,
        isFavourite = false,
        lastPlayedAt = null,
        playTimeSeconds = 0L,
        isMissing = false,
    )

    private val sampleCore = CoreInfo(
        id = "fceumm",
        displayName = "FCEUmm",
        systems = setOf(SystemId.NES),
        soFileName = "libfceumm_libretro_android.so",
        spdxLicense = "GPL-2.0",
        nonCommercial = false,
        sourceUrl = "https://github.com/libretro/libretro-fceumm",
        sourceCommit = null,
        buildDate = "2026-12-21",
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun backOpensSidebarAndQuickSaveDelegatesToSession() = runTest(testDispatcher) {
        val fakeSession = FakeEmulationSession(sampleGame, sampleCore)
        val fakeControls = FakeSessionControls()
        val fakeLibrary = FakeLibraryRepository(sampleGame)
        val vm = buildViewModel(fakeSession, fakeControls, fakeLibrary)

        vm.startSession(sampleGame.id, resume = true, initialSlot = null, surface = FakeSurface)
        runCurrent()

        // Verify 5-minute periodic SRAM flush fires while running (SPEC §10)
        advanceTimeBy(GameViewModel.SRAM_FLUSH_INTERVAL_MS + 1L)
        runCurrent()
        assertEquals(1, fakeControls.flushCount)

        var exitedOnError = false
        vm.onBackPressed { exitedOnError = true }
        runCurrent()
        assertFalse(exitedOnError)
        assertTrue(vm.uiState.value.sidebarOpen)
        assertTrue(fakeSession.pausedCount > 0)

        vm.saveToActiveSlot()
        runCurrent()
        assertEquals(listOf(1), fakeSession.savedSlots)
        assertEquals("Saved to slot 1", vm.uiState.value.toast?.title)

        vm.toggleFastForward()
        assertEquals(2, vm.uiState.value.speed)
        assertEquals(2, fakeSession.lastSpeed)

        vm.handlePadAction(PadAction.NEXT_SLOT, pressed = true)
        assertEquals(2, vm.uiState.value.activeSlot)
        assertEquals("Slot 2", vm.uiState.value.toast?.title)

        vm.onHostStop()
        runCurrent()
        assertEquals(2, fakeControls.flushCount)
        assertTrue(AUTO_SLOT in fakeSession.savedSlots)

        var exited = false
        vm.saveAndExit { exited = true }
        runCurrent()
        assertTrue(exited)
        assertEquals(true, fakeSession.closedSaveAuto)
    }

    private fun buildViewModel(
        session: FakeEmulationSession,
        controls: FakeSessionControls,
        library: FakeLibraryRepository,
    ): GameViewModel {
        val ctx = RuntimeEnvironment.getApplication()
        val prefs = KhelaPreferences(ctx)
        return GameViewModel(
            surfaceFactory = object : EngineSurfaceFactory {
                override fun create(context: Context): View = View(context)
            },
            sessionFactory = object : SessionFactory {
                override suspend fun open(
                    gameId: GameId,
                    surface: EngineSurface,
                    resume: Boolean,
                ): EmulationSession = session
            },
            sessionControls = controls,
            libraryRepository = library,
            saveStore = FakeSaveStore(),
            coreRegistry = FakeCoreRegistry(sampleCore),
            biosRepository = FakeBiosRepository(),
            preferences = prefs,
            padManager = FakePadManager(),
            touchLayoutStore = FakeTouchLayoutStore(),
            inputTargetRegistry = ActiveInputTargetRegistry(),
            padRumbleSink = object : PadRumbleSink {
                override fun rumble(port: Int, weak: Float, strong: Float) = Unit
            },
        )
    }

    private object FakeSurface : EngineSurface

    private class FakePadManager : PadManager {
        override val pads: StateFlow<List<Pad>> = MutableStateFlow(emptyList())
        override val events: SharedFlow<PadEvent> = MutableSharedFlow()
        override val activeGlyphs: StateFlow<GlyphSet> = MutableStateFlow(GlyphSet.XBOX)
        override val externalPadConnected: StateFlow<Boolean> = MutableStateFlow(false)
        override fun assignPlayer(deviceId: Int, player: Int) = Unit
        override suspend fun setGlyphOverride(descriptor: String, glyphs: GlyphSet?) = Unit
        override suspend fun setAbSwapped(descriptor: String, swapped: Boolean) = Unit
    }

    private class FakeTouchLayoutStore : TouchLayoutStore {
        override fun layout(system: SystemId): Flow<TouchLayout> =
            flowOf(DataStoreTouchLayoutStore.defaultTouchLayout(system))
        override suspend fun save(layout: TouchLayout) = Unit
        override suspend fun reset(system: SystemId) = Unit
    }

    private class FakeSessionControls : SessionControls {
        var flushCount = 0
        override suspend fun flushSram(session: EmulationSession) { flushCount++ }
        override fun setShader(session: EmulationSession, shader: DisplayShader) = Unit
        override fun reset(session: EmulationSession) = Unit
        override fun availableDisks(session: EmulationSession): Int = 1
        override fun currentDisk(session: EmulationSession): Int = 0
        override fun changeDisk(session: EmulationSession, index: Int) = Unit
        override fun rumbleEvents(session: EmulationSession): Flow<RumbleSignal> = emptyFlow()
    }

    private class FakeEmulationSession(
        override val game: Game,
        override val core: CoreInfo,
    ) : EmulationSession {
        private val _state = MutableStateFlow<SessionState>(SessionState.Running)
        override val state: StateFlow<SessionState> = _state
        override val fps: StateFlow<Float> = MutableStateFlow(60f)
        override val input: InputSink = object : InputSink {
            override fun key(port: Int, keyCode: Int, pressed: Boolean) = Unit
            override fun axis(port: Int, source: AxisSource, x: Float, y: Float) = Unit
        }
        var pausedCount = 0
        var lastSpeed = 1
        var closedSaveAuto: Boolean? = null
        val savedSlots = mutableListOf<Int>()

        override fun pause() { pausedCount++; _state.value = SessionState.Paused }
        override fun resume() { _state.value = SessionState.Running }
        override fun setSpeed(multiplier: Int) { lastSpeed = multiplier }
        override suspend fun saveState(slot: Int): SlotInfo {
            savedSlots += slot
            return SlotInfo(slot, System.currentTimeMillis(), null)
        }
        override suspend fun loadState(slot: Int): Boolean = slot in savedSlots
        override suspend fun screenshot(): String = "file:///tmp/shot.png"
        override suspend fun close(saveAuto: Boolean) {
            closedSaveAuto = saveAuto
            _state.value = SessionState.Closed
        }
    }

    private class FakeLibraryRepository(private val game: Game) : LibraryRepository {
        override val games: Flow<List<Game>> = flowOf(listOf(game))
        override fun gamesFor(system: SystemId?): Flow<List<Game>> = flowOf(listOf(game))
        override fun game(id: GameId): Flow<Game?> = flowOf(if (id == game.id) game else null)
        override val recent: Flow<List<Game>> = flowOf(listOf(game))
        override val systemCounts: Flow<Map<SystemId, Int>> = flowOf(mapOf(game.system to 1))
        override suspend fun setFavourite(id: GameId, favourite: Boolean) = Unit
        override suspend fun setCoverOverride(id: GameId, imageUri: String?) = Unit
        override suspend fun assignSystem(fileUri: String, system: SystemId) = Unit
        override suspend fun recordPlay(id: GameId, startedAt: Long, seconds: Long) = Unit
    }

    private class FakeSaveStore : SaveStore {
        override val saveRoot: Flow<String?> = flowOf(null)
        override suspend fun setSaveRoot(treeUri: String?) = Unit
        override suspend fun readSram(game: Game): ByteArray? = null
        override suspend fun writeSram(game: Game, data: ByteArray) = Unit
        override suspend fun readState(game: Game, slot: Int): ByteArray? = null
        override suspend fun writeState(game: Game, slot: Int, data: ByteArray, thumbnailPng: ByteArray?) = Unit
        override fun slots(game: Game): Flow<List<SlotInfo>> = flowOf(emptyList())
        override suspend fun deleteState(game: Game, slot: Int) = Unit
        override suspend fun exportAll(targetUri: String): Result<Int> = Result.success(0)
        override suspend fun importZip(sourceUri: String): Result<Int> = Result.success(0)
    }

    private class FakeCoreRegistry(private val core: CoreInfo) : CoreRegistry {
        override fun all(): List<CoreInfo> = listOf(core)
        override fun coresFor(system: SystemId): List<CoreInfo> = listOf(core)
        override fun selected(system: SystemId): Flow<CoreInfo> = flowOf(core)
        override suspend fun select(system: SystemId, coreId: String) = Unit
        override fun preset(system: SystemId): Flow<Preset> = flowOf(Preset.BALANCED)
        override suspend fun setPreset(system: SystemId, preset: Preset) = Unit
        override fun corePath(core: CoreInfo): String = "/tmp/${core.soFileName}"
        override fun variables(core: CoreInfo, preset: Preset): Map<String, String> = emptyMap()
    }

    private class FakeBiosRepository : BiosRepository {
        override val systemDirectory: String = "/tmp/system"
        override fun requirements(system: SystemId): List<BiosRequirement> = emptyList()
        override fun status(system: SystemId): Flow<List<BiosCheck>> = flowOf(emptyList())
        override suspend fun import(contentUri: String): BiosImportResult = BiosImportResult.Failed("unused")
    }
}
