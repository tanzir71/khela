// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.tanzir71.khela.contracts.AUTO_SLOT
import io.github.tanzir71.khela.contracts.BiosImportResult
import io.github.tanzir71.khela.contracts.BiosRepository
import io.github.tanzir71.khela.contracts.BiosStatus
import io.github.tanzir71.khela.contracts.CoreRegistry
import io.github.tanzir71.khela.contracts.Game
import io.github.tanzir71.khela.contracts.GameId
import io.github.tanzir71.khela.contracts.GlyphSet
import io.github.tanzir71.khela.contracts.LibraryRepository
import io.github.tanzir71.khela.contracts.LibraryScanner
import io.github.tanzir71.khela.contracts.PadManager
import io.github.tanzir71.khela.contracts.Preset
import io.github.tanzir71.khela.contracts.SaveStore
import io.github.tanzir71.khela.contracts.ScanState
import io.github.tanzir71.khela.contracts.SystemId
import io.github.tanzir71.khela.data.prefs.AppSettings
import io.github.tanzir71.khela.data.prefs.AspectMode
import io.github.tanzir71.khela.data.prefs.DisplayShader
import io.github.tanzir71.khela.data.prefs.KhelaPreferences
import io.github.tanzir71.khela.data.repository.RoomLibraryRepository
import io.github.tanzir71.khela.data.saves.FileSaveStore
import io.github.tanzir71.khela.designsystem.StatusDotTone
import io.github.tanzir71.khela.feature.library.art.CoverArtRepository
import io.github.tanzir71.khela.feature.library.ui.GameDetailUiState
import io.github.tanzir71.khela.feature.library.ui.HomeUiState
import io.github.tanzir71.khela.feature.library.ui.LibrarySort
import io.github.tanzir71.khela.feature.library.ui.LibraryUiState
import io.github.tanzir71.khela.feature.library.ui.SetupBiosRow
import io.github.tanzir71.khela.feature.library.ui.SetupSystemRow
import io.github.tanzir71.khela.feature.library.ui.SetupUiState
import io.github.tanzir71.khela.feature.library.ui.UnmatchedFileUi
import io.github.tanzir71.khela.feature.settings.ui.LicenceEntryUi
import io.github.tanzir71.khela.feature.settings.ui.SettingsSection
import io.github.tanzir71.khela.feature.settings.ui.SettingsUiState
import io.github.tanzir71.khela.feature.systems.ui.SystemRowUi
import io.github.tanzir71.khela.feature.systems.ui.SystemsUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val libraryRepository: LibraryRepository,
    private val roomLibraryRepository: RoomLibraryRepository,
    private val libraryScanner: LibraryScanner,
    private val coverArtRepository: CoverArtRepository,
    private val coreRegistry: CoreRegistry,
    private val biosRepository: BiosRepository,
    private val saveStore: SaveStore,
    private val fileSaveStore: FileSaveStore,
    private val preferences: KhelaPreferences,
    private val padManager: PadManager,
) : ViewModel() {

    val activeGlyphs: StateFlow<GlyphSet> = padManager.activeGlyphs
    val externalPadConnected: StateFlow<Boolean> = padManager.externalPadConnected

    private val _permissionLost = MutableStateFlow(false)
    private val _selectedLibrarySystem = MutableStateFlow<SystemId?>(null)
    private val _librarySort = MutableStateFlow(LibrarySort.RECENT)
    private val _libraryQuery = MutableStateFlow("")
    private val _selectedSystemDetail = MutableStateFlow(SystemId.PSX)
    private val _selectedSettingsSection = MutableStateFlow(SettingsSection.SAVES)
    private val _setupStep = MutableStateFlow(1)
    private val _bannerMessage = MutableStateFlow<String?>(null)

    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    val appSettings: StateFlow<AppSettings> = preferences.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppSettings(),
    )

    private val allGamesWithArt: StateFlow<List<Game>> = combine(
        libraryRepository.games,
        preferences.fetchCoverArt,
    ) { games, allowNet ->
        games.map { game ->
            val resolved = coverArtRepository.resolveArtModel(game, allowNet)
            if (resolved != game.coverUri) game.copy(coverUri = resolved) else game
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val homeState: StateFlow<HomeUiState> = combine(
        allGamesWithArt,
        libraryRepository.recent,
        libraryRepository.systemCounts,
        combine(appSettings, padManager.externalPadConnected) { s, pad -> s to pad },
        _permissionLost,
    ) { allGames, recentRaw, counts, (settings, padConnected), permLost ->
        val artMap = allGames.associateBy { it.id }
        val recent = recentRaw.map { artMap[it.id] ?: it }
        val hasHistory = recent.any { it.lastPlayedAt != null }
        val hero = recent.firstOrNull { it.lastPlayedAt != null } ?: allGames.firstOrNull()
        val autoSlot = hero?.let { fileSaveStore.readSlotsBlocking(it).firstOrNull { s -> s.slot == AUTO_SLOT } }
        val stamp = autoSlot?.let {
            "Auto-save ${SimpleDateFormat("HH:mm", Locale.US).format(Date(it.savedAt))}"
        }
        val subline = when {
            hero == null -> ""
            hasHistory -> buildString {
                if (autoSlot != null) {
                    append("Auto-saved ${formatRelativeTime(autoSlot.savedAt)}")
                } else {
                    append("Played ${formatRelativeTime(hero.lastPlayedAt)}")
                }
                if (hero.playTimeSeconds > 0L) {
                    append(" · ${formatPlayDuration(hero.playTimeSeconds)} played")
                }
            }
            else -> "Added from ${formatFolderLabel(settings.gamesFolderUri)}"
        }
        HomeUiState(
            heroGame = hero,
            heroAutoSaveThumb = autoSlot?.thumbnailUri ?: hero?.coverUri,
            heroAutoSaveStamp = stamp,
            heroSubline = subline,
            hasPlayHistory = hasHistory,
            recentGames = recent.take(6),
            totalGameCount = allGames.size,
            systemCounts = counts,
            systemsMissingBios = emptySet(),
            padConnected = padConnected,
            permissionLost = permLost,
            folderName = formatFolderLabel(settings.gamesFolderUri),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    val unmatchedFiles: StateFlow<List<UnmatchedFileUi>> = roomLibraryRepository.unmatchedFiles
        .map { list ->
            list.map {
                UnmatchedFileUi(
                    fileUri = it.fileUri,
                    fileName = it.fileName,
                    relativePath = it.relativePath,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val libraryState: StateFlow<LibraryUiState> = combine(
        allGamesWithArt,
        libraryRepository.systemCounts,
        _selectedLibrarySystem,
        _librarySort,
        combine(_libraryQuery, _permissionLost, appSettings, padManager.externalPadConnected, unmatchedFiles) { q, lost, s, pad, unmatched ->
            LibraryMeta(q, lost, s, pad, unmatched.size)
        },
    ) { allGames, counts, selectedSys, sort, meta ->
        val query = meta.query
        val permLost = meta.permLost
        val settings = meta.settings
        val filtered = allGames.filter { game ->
            val sysOk = selectedSys == null || game.system == selectedSys
            val qOk = query.isBlank() || game.title.contains(query, ignoreCase = true) ||
                game.fileName.contains(query, ignoreCase = true)
            sysOk && qOk
        }
        val sorted = when (sort) {
            LibrarySort.RECENT -> filtered.sortedWith(
                compareByDescending<Game> { it.lastPlayedAt ?: 0L }.thenBy { it.title.lowercase() },
            )
            LibrarySort.AZ -> filtered.sortedBy { it.title.lowercase() }
            LibrarySort.SYSTEM -> filtered.sortedWith(
                compareBy<Game> { it.system.ordinal }.thenBy { it.title.lowercase() },
            )
        }
        LibraryUiState(
            games = sorted,
            totalCount = allGames.size,
            systemCounts = counts,
            selectedSystem = selectedSys,
            sort = sort,
            searchQuery = query,
            unmatchedCount = meta.unmatchedCount,
            padConnected = meta.padConnected,
            permissionLost = permLost,
            folderName = formatFolderLabel(settings.gamesFolderUri),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    val setupState: StateFlow<SetupUiState> = combine(
        _setupStep,
        appSettings,
        libraryScanner.state,
        libraryRepository.systemCounts,
        unmatchedFiles,
    ) { step, settings, scan, counts, unmatchedList ->
        val (filesSeen, progress, scanning, unmatched) = when (scan) {
            is ScanState.Running -> Quad(
                scan.filesSeen,
                scan.progress ?: if (scan.filesSeen > 0) (scan.gamesFound.toFloat() / scan.filesSeen.toFloat()).coerceIn(0.1f, 0.95f) else 0.15f,
                true,
                unmatchedList.size,
            )
            is ScanState.Done -> Quad(scan.gamesFound + scan.unmatchedFiles, 1f, false, maxOf(scan.unmatchedFiles, unmatchedList.size))
            else -> Quad(counts.values.sum(), if (counts.isNotEmpty()) 1f else 0f, false, unmatchedList.size)
        }
        val rows = counts.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .map { (sys, count) ->
                SetupSystemRow(
                    system = sys,
                    count = count,
                    biosRecommended = biosRepository.requirements(sys).isNotEmpty(),
                )
            }
        val biosRows = rows
            .filter { it.biosRecommended }
            .flatMap { row ->
                biosRepository.status(row.system).first().map { check ->
                    SetupBiosRow(
                        system = check.requirement.system,
                        fileName = check.requirement.fileName,
                        verified = check.status == BiosStatus.VERIFIED,
                        required = check.requirement.required,
                    )
                }
            }
        SetupUiState(
            step = step,
            folderLabel = settings.gamesFolderUri?.let(::formatFolderLabel),
            filesSeen = filesSeen,
            progress = progress,
            isScanning = scanning,
            systemsFound = rows,
            biosRows = biosRows,
            unmatchedCount = unmatched,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SetupUiState())

    val systemsState: StateFlow<SystemsUiState> = combine(
        _selectedSystemDetail,
        libraryRepository.systemCounts,
    ) { selected, counts ->
        selected to counts
    }.flatMapLatest { (selected, counts) ->
        combine(
            coreRegistry.selected(selected),
            coreRegistry.preset(selected),
            biosRepository.status(selected),
            padManager.externalPadConnected,
        ) { selectedCore, selectedPreset, biosChecks, padConnected ->
            val rows = SystemId.entries.map { sys ->
                val defaultCore = coreRegistry.coresFor(sys).firstOrNull()?.displayName ?: "—"
                val hasBiosReq = biosRepository.requirements(sys).isNotEmpty()
                SystemRowUi(
                    system = sys,
                    makerYear = systemMakerYear(sys),
                    gameCount = counts[sys] ?: 0,
                    selectedCoreName = if (sys == selected) selectedCore.displayName else defaultCore,
                    biosAttention = hasBiosReq && (sys != selected || biosChecks.none { it.status == BiosStatus.VERIFIED }),
                )
            }
            SystemsUiState(
                systems = rows,
                selectedSystem = selected,
                selectedMakerYear = systemMakerYear(selected),
                selectedGameCount = counts[selected] ?: 0,
                availableCores = coreRegistry.coresFor(selected),
                selectedCoreId = selectedCore.id,
                selectedPreset = selectedPreset,
                biosChecks = biosChecks,
                biosPendingDocs = biosChecks.isEmpty() && selected in systemsWithPendingBiosDocs,
                padConnected = padConnected,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SystemsUiState())

    val settingsState: StateFlow<SettingsUiState> = combine(
        _selectedSettingsSection,
        appSettings,
        padManager.externalPadConnected,
    ) { section, settings, padConnected ->
        SettingsUiState(
            selectedSection = section,
            gamesFolderLabel = formatFolderLabel(settings.gamesFolderUri),
            saveFolderLabel = formatSaveFolderLabel(settings.saveRootUri, settings.saveRootUseKhelaSubdir),
            fetchCoverArt = settings.fetchCoverArt,
            autoSaveOnLeave = settings.autoSaveOnLeave,
            shaderLabel = when (settings.displayShader) {
                DisplayShader.SHARP -> "Sharp pixels"
                DisplayShader.LCD -> "LCD grid"
                DisplayShader.CRT -> "CRT"
                DisplayShader.DEFAULT -> "Smooth"
            },
            aspectLabel = when (settings.aspectMode) {
                AspectMode.CORE -> "Core default"
                AspectMode.FOUR_THREE -> "4:3"
                AspectMode.STRETCH -> "Stretch"
            },
            integerScale = settings.integerScale,
            lowLatencyAudio = settings.lowLatencyAudio,
            hideTouchWithPad = settings.hideTouchWithPad,
            padConnected = padConnected,
            appVersion = BuildConfig.VERSION_NAME,
            licenceEntries = buildLicenceEntries(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    init {
        viewModelScope.launch {
            val uri = preferences.gamesFolderUri.first()
            if (uri != null) {
                val valid = libraryScanner.hasValidPermission()
                _permissionLost.value = !valid
                if (valid) {
                    libraryScanner.scan()
                }
            }
            val initialSettings = preferences.settings.first()
            val subFolder = if (initialSettings.saveRootUseKhelaSubdir) FileSaveStore.DEFAULT_KHELA_SUBDIR else null
            fileSaveStore.configureSaveRoot(initialSettings.saveRootUri, subFolder)
        }
    }

    fun gameDetailFlow(gameId: GameId): Flow<GameDetailUiState?> =
        libraryRepository.game(gameId).flatMapLatest { game ->
            if (game == null) {
                flowOf(null)
            } else {
                combine(
                    saveStore.slots(game),
                    coreRegistry.selected(game.system),
                    coreRegistry.preset(game.system),
                    biosRepository.status(game.system),
                    combine(preferences.fetchCoverArt, padManager.externalPadConnected) { net, pad -> net to pad },
                ) { slots, core, preset, biosChecks, (allowNet, padConnected) ->
                    val resolvedCover = coverArtRepository.resolveArtModel(game, allowNet)
                    val displayGame = if (resolvedCover != game.coverUri) game.copy(coverUri = resolvedCover) else game
                    val (biosLabel, biosTone) = when {
                        biosChecks.isEmpty() -> "Not required" to StatusDotTone.Ok
                        biosChecks.any { it.status == BiosStatus.VERIFIED } -> "Verified" to StatusDotTone.Ok
                        biosChecks.all { !it.requirement.required } -> "Missing, using built-in" to StatusDotTone.Warn
                        else -> "Missing" to StatusDotTone.Warn
                    }
                    val desc = if (game.crc32 != null || game.serial != null) {
                        "Identified by checksum from ${game.fileName}"
                    } else {
                        "Matched by file name (${game.fileName})"
                    }
                    GameDetailUiState(
                        game = displayGame,
                        description = desc,
                        coreLabel = "${core.displayName} · ${preset.name.lowercase().replaceFirstChar { it.uppercase() }}",
                        biosLabel = biosLabel,
                        biosTone = biosTone,
                        controlsLabel = "${game.system.displayName} layout · ${if (padConnected) "gamepad" else "touch"}",
                        slots = slots,
                        padConnected = padConnected,
                    )
                }
            }
        }

    fun onGamesFolderPicked(uri: Uri) {
        viewModelScope.launch {
            libraryScanner.setRootFolder(uri.toString())
            _permissionLost.value = false
            // If user has not chosen a custom save folder yet, try creating <Games>/khela/
            val currentSettings = preferences.settings.first()
            if (currentSettings.saveRootUri == null) {
                val created = fileSaveStore.tryEnsureDefaultGamesKhelaRoot(uri.toString())
                if (created) {
                    preferences.setSaveRootUri(uri.toString(), useKhelaSubdir = true)
                } else {
                    preferences.setSaveRootUri(null, useKhelaSubdir = false)
                }
            }
            _setupStep.value = 2
            libraryScanner.scan()
        }
    }

    fun onSaveFolderPicked(uri: Uri) {
        viewModelScope.launch {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(uri, flags)
            }
            val writable = fileSaveStore.configureSaveRoot(uri.toString(), subFolder = null)
            if (writable) {
                preferences.setSaveRootUri(uri.toString(), useKhelaSubdir = false)
                showBanner("Save folder updated")
            } else {
                preferences.setSaveRootUri(null, useKhelaSubdir = false)
                showBanner("Folder is read-only; using app storage")
            }
        }
    }

    fun advanceSetupStep(onFinished: () -> Unit) {
        when (_setupStep.value) {
            1 -> Unit
            2 -> _setupStep.value = 3
            else -> completeSetup(onFinished)
        }
    }

    fun completeSetup(onFinished: () -> Unit) {
        viewModelScope.launch {
            preferences.setSetupComplete(true)
            onFinished()
        }
    }

    fun selectLibrarySystem(system: SystemId?) {
        _selectedLibrarySystem.value = system
    }

    fun cycleLibrarySort() {
        val entries = LibrarySort.entries
        _librarySort.update { entries[(it.ordinal + 1) % entries.size] }
    }

    fun setLibrarySearch(query: String) {
        _libraryQuery.value = query
    }

    fun selectSystemForDetail(system: SystemId) {
        _selectedSystemDetail.value = system
    }

    fun selectCore(coreId: String) {
        val sys = _selectedSystemDetail.value
        viewModelScope.launch { coreRegistry.select(sys, coreId) }
    }

    fun selectPreset(preset: Preset) {
        val sys = _selectedSystemDetail.value
        viewModelScope.launch { coreRegistry.setPreset(sys, preset) }
    }

    fun importBios(uri: Uri) {
        viewModelScope.launch {
            val result = biosRepository.import(uri.toString())
            val msg = when (result) {
                is BiosImportResult.Accepted -> "Added ${result.requirement.fileName}"
                is BiosImportResult.UnknownFile -> "Unrecognised BIOS file (MD5 ${result.md5.take(8)})"
                is BiosImportResult.Failed -> result.reason
            }
            showBanner(msg)
        }
    }

    fun applyCoverOverride(gameId: GameId, pickedUri: Uri) {
        viewModelScope.launch {
            coverArtRepository.applyCoverOverride(gameId, pickedUri.toString())
                .onSuccess { showBanner("Cover updated") }
                .onFailure { showBanner("Could not update cover") }
        }
    }

    fun selectSettingsSection(section: SettingsSection) {
        _selectedSettingsSection.value = section
    }

    fun setFetchCoverArt(enabled: Boolean) {
        viewModelScope.launch { preferences.setFetchCoverArt(enabled) }
    }

    fun setAutoSaveOnLeave(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoSaveOnLeave(enabled) }
    }

    fun cycleShader() {
        val entries = DisplayShader.entries
        val next = entries[(appSettings.value.displayShader.ordinal + 1) % entries.size]
        viewModelScope.launch { preferences.setDisplayShader(next) }
    }

    fun cycleAspect() {
        val entries = AspectMode.entries
        val next = entries[(appSettings.value.aspectMode.ordinal + 1) % entries.size]
        viewModelScope.launch { preferences.setAspectMode(next) }
    }

    fun setIntegerScale(enabled: Boolean) {
        viewModelScope.launch { preferences.setIntegerScale(enabled) }
    }

    fun setLowLatencyAudio(enabled: Boolean) {
        viewModelScope.launch { preferences.setLowLatencyAudio(enabled) }
    }

    fun setHideTouchWithPad(enabled: Boolean) {
        viewModelScope.launch { preferences.setHideTouchWithPad(enabled) }
    }

    fun rescanLibrary() {
        libraryScanner.scan()
        showBanner("Scanning games folder")
    }

    fun exportSaves(targetUri: Uri) {
        viewModelScope.launch {
            saveStore.exportAll(targetUri.toString())
                .onSuccess { count -> showBanner("Exported $count files") }
                .onFailure { showBanner("Export failed") }
        }
    }

    fun importSaves(sourceUri: Uri) {
        viewModelScope.launch {
            saveStore.importZip(sourceUri.toString())
                .onSuccess { count -> showBanner("Imported $count files") }
                .onFailure { showBanner("Import failed") }
        }
    }

    fun assignUnmatchedSystem(fileUri: String, system: SystemId) {
        viewModelScope.launch {
            libraryRepository.assignSystem(fileUri, system)
            showBanner("Added to ${system.displayName}")
        }
    }

    fun showMissingGameNotice() {
        showBanner("Game file is missing. Re-pick your games folder to restore access.")
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    private fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    private fun buildLicenceEntries(): List<LicenceEntryUi> {
        val coreEntries = coreRegistry.all().map { core ->
            val commitRef = core.sourceCommit?.takeIf { !it.startsWith("buildbot-") }
            val pinnedUrl = if (commitRef != null) "${core.sourceUrl}/tree/$commitRef" else core.sourceUrl
            LicenceEntryUi(
                name = core.displayName,
                spdx = core.spdxLicense,
                detail = buildString {
                    append(core.systems.joinToString(", ") { it.displayName })
                    if (core.nonCommercial) append(" · Non-commercial")
                    append(" · Built ${core.buildDate}")
                    if (commitRef != null) append(" · ${commitRef.take(8)}")
                    append("\n$pinnedUrl")
                },
                sourceUrl = pinnedUrl,
            )
        }
        val appEntries = listOf(
            LicenceEntryUi(
                name = "khela",
                spdx = "GPL-3.0-or-later",
                detail = "Retro game emulator shell · https://github.com/tanzir71/khela",
                sourceUrl = "https://github.com/tanzir71/khela",
            ),
            LicenceEntryUi(
                name = "LibretroDroid 0.14.0",
                spdx = "GPL-3.0-only",
                detail = "Android libretro runtime · https://github.com/Swordfish90/LibretroDroid",
                sourceUrl = "https://github.com/Swordfish90/LibretroDroid/tree/0.14.0",
            ),
            LicenceEntryUi(
                name = "Geist & Geist Mono",
                spdx = "OFL-1.1",
                detail = "Typefaces by Vercel · SIL Open Font License 1.1",
                sourceUrl = "https://github.com/vercel/geist-font",
            ),
            LicenceEntryUi(
                name = "Lucide Icons",
                spdx = "ISC",
                detail = "Interface icon set · https://lucide.dev",
                sourceUrl = "https://lucide.dev",
            ),
            LicenceEntryUi(
                name = "libretro-database",
                spdx = "CC-BY-SA-4.0",
                detail = "Game checksum and serial metadata · https://github.com/libretro/libretro-database",
                sourceUrl = "https://github.com/libretro/libretro-database",
            ),
            LicenceEntryUi(
                name = "AndroidX, Compose, Room, Hilt, WorkManager",
                spdx = "Apache-2.0",
                detail = "Android Jetpack and Dagger Hilt libraries",
                sourceUrl = "https://source.android.com",
            ),
            LicenceEntryUi(
                name = "Kotlin, Coroutines & Serialization",
                spdx = "Apache-2.0",
                detail = "JetBrains Kotlin standard and kotlinx libraries",
                sourceUrl = "https://github.com/JetBrains/kotlin",
            ),
            LicenceEntryUi(
                name = "Coil 3",
                spdx = "Apache-2.0",
                detail = "Image loading and disk caching",
                sourceUrl = "https://github.com/coil-kt/coil",
            ),
            LicenceEntryUi(
                name = "Apache Commons Compress & XZ for Java",
                spdx = "Apache-2.0 / 0BSD",
                detail = "Archive extraction for zip and 7z ROM containers",
                sourceUrl = "https://commons.apache.org/proper/commons-compress/",
            ),
        )
        return appEntries + coreEntries
    }

    private data class Quad(val a: Int, val b: Float, val c: Boolean, val d: Int)
    private data class LibraryMeta(
        val query: String,
        val permLost: Boolean,
        val settings: AppSettings,
        val padConnected: Boolean,
        val unmatchedCount: Int,
    )

    companion object {
        private val systemsWithPendingBiosDocs = setOf(
            SystemId.ARCADE,
        )

        fun formatSaveFolderLabel(saveRootUri: String?, useKhelaSubdir: Boolean): String {
            if (saveRootUri.isNullOrBlank()) return "App storage / saves-root"
            val base = formatFolderLabel(saveRootUri)
            return if (useKhelaSubdir) "$base / ${FileSaveStore.DEFAULT_KHELA_SUBDIR}" else base
        }

        fun formatFolderLabel(uriString: String?): String {
            if (uriString.isNullOrBlank()) return "Not chosen"
            val decoded = Uri.decode(uriString)
            val afterTree = decoded.substringAfter("/tree/", decoded)
            return when {
                afterTree.startsWith("primary:") -> {
                    val rel = afterTree.removePrefix("primary:").trim('/')
                    if (rel.isEmpty()) "Internal storage" else "Internal storage / $rel"
                }
                afterTree.contains(':') -> {
                    val volume = afterTree.substringBefore(':')
                    val rel = afterTree.substringAfter(':').trim('/')
                    if (rel.isEmpty()) volume else "$volume / $rel"
                }
                else -> afterTree.substringAfterLast('/').ifBlank { "Selected folder" }
            }
        }

        fun formatPlayDuration(seconds: Long): String {
            val mins = seconds / 60L
            val hrs = mins / 60L
            val remMins = mins % 60L
            return when {
                hrs > 0L -> "${hrs}h ${remMins}m"
                mins > 0L -> "${mins}m"
                else -> "< 1m"
            }
        }

        fun formatRelativeTime(epochMs: Long?): String {
            if (epochMs == null) return "never"
            val diffMin = ((System.currentTimeMillis() - epochMs) / 60_000L).coerceAtLeast(0L)
            return when {
                diffMin < 1L -> "just now"
                diffMin < 60L -> "$diffMin min ago"
                diffMin < 24L * 60L -> "${diffMin / 60L}h ago"
                else -> "${diffMin / (24L * 60L)}d ago"
            }
        }

        fun systemMakerYear(system: SystemId): String = when (system) {
            SystemId.NES -> "Nintendo · 1983"
            SystemId.SNES -> "Nintendo · 1990"
            SystemId.GB -> "Nintendo · 1989"
            SystemId.GBC -> "Nintendo · 1998"
            SystemId.GBA -> "Nintendo · 2001"
            SystemId.N64 -> "Nintendo · 1996"
            SystemId.NDS -> "Nintendo · 2004"
            SystemId.MEGADRIVE -> "Sega · 1988"
            SystemId.MASTER_SYSTEM -> "Sega · 1985"
            SystemId.GAME_GEAR -> "Sega · 1990"
            SystemId.SEGA_CD -> "Sega · 1991"
            SystemId.PSX -> "Sony · 1994"
            SystemId.PSP -> "Sony · 2004"
            SystemId.PCE -> "NEC · 1987"
            SystemId.NGP -> "SNK · 1998"
            SystemId.WONDERSWAN -> "Bandai · 1999"
            SystemId.ATARI2600 -> "Atari · 1977"
            SystemId.ATARI7800 -> "Atari · 1986"
            SystemId.LYNX -> "Atari · 1989"
            SystemId.ARCADE -> "Arcade · Multi"
        }
    }
}
