// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import io.github.tanzir71.khela.contracts.Preset
import io.github.tanzir71.khela.contracts.SystemId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class CoreRegistryTest {

    private lateinit var selectedCores: MutableStateFlow<Map<SystemId, String>>
    private lateinit var selectedPresets: MutableStateFlow<Map<SystemId, Preset>>
    private lateinit var registry: JsonCoreRegistry

    @Before
    fun setUp() {
        val rootManifest = File("../cores.json").takeIf { it.exists() }
            ?: File("cores.json")
        assertTrue("Expected root cores.json to exist", rootManifest.exists())
        val manifestRaw = rootManifest.readText()
        selectedCores = MutableStateFlow(emptyMap())
        selectedPresets = MutableStateFlow(emptyMap())
        registry = JsonCoreRegistry(
            nativeLibraryDirProvider = { "/data/app/khela/lib/arm64" },
            manifestJsonProvider = { manifestRaw },
            selectedCoreIdFlow = { sys -> selectedCores.map { it[sys] } },
            saveSelectedCoreId = { sys, id -> selectedCores.value = selectedCores.value + (sys to id) },
            selectedPresetFlow = { sys -> selectedPresets.map { it[sys] ?: Preset.BALANCED } },
            saveSelectedPreset = { sys, preset -> selectedPresets.value = selectedPresets.value + (sys to preset) },
        )
    }

    @Test
    fun parsesAllShippedCoresWithCompleteMetadata() {
        val cores = registry.all()
        assertEquals(20, cores.size)
        for (core in cores) {
            assertTrue("id blank", core.id.isNotBlank())
            assertTrue("soFileName invalid for ${core.id}", core.soFileName.startsWith("lib") && core.soFileName.endsWith(".so"))
            assertTrue("spdx blank for ${core.id}", core.spdxLicense.isNotBlank())
            assertTrue("sourceUrl invalid for ${core.id}", core.sourceUrl.startsWith("https://"))
            assertNotNull("sourceCommit missing for ${core.id}", core.sourceCommit)
            assertFalse("buildDate unreleased for ${core.id}", core.buildDate == "unreleased")
            assertTrue("systems empty for ${core.id}", core.systems.isNotEmpty())
        }
    }

    @Test
    fun everyMvpSystemHasADefaultCore() = runTest {
        for (system in SystemId.entries) {
            val candidates = registry.coresFor(system)
            assertTrue("No core registered for $system", candidates.isNotEmpty())
            val selected = registry.selected(system).first()
            assertTrue("Selected core ${selected.id} does not support $system", system in selected.systems)
        }

        assertEquals("fceumm", registry.selected(SystemId.NES).first().id)
        assertEquals("snes9x", registry.selected(SystemId.SNES).first().id)
        assertEquals("gambatte", registry.selected(SystemId.GB).first().id)
        assertEquals("mgba", registry.selected(SystemId.GBA).first().id)
        assertEquals("mupen64plus_next_gles3", registry.selected(SystemId.N64).first().id)
        assertEquals("melonds", registry.selected(SystemId.NDS).first().id)
        assertEquals("genesis_plus_gx", registry.selected(SystemId.MEGADRIVE).first().id)
        assertEquals("pcsx_rearmed", registry.selected(SystemId.PSX).first().id)
        assertEquals("ppsspp", registry.selected(SystemId.PSP).first().id)
        assertEquals("fbneo", registry.selected(SystemId.ARCADE).first().id)
    }

    @Test
    fun selectCoreAndPresetRoundTrip() = runTest {
        registry.select(SystemId.NES, "mesen")
        assertEquals("mesen", registry.selected(SystemId.NES).first().id)

        // Core belonging to a different system must be ignored
        registry.select(SystemId.NES, "ppsspp")
        assertEquals("mesen", registry.selected(SystemId.NES).first().id)

        registry.setPreset(SystemId.PSX, Preset.ACCURATE)
        assertEquals(Preset.ACCURATE, registry.preset(SystemId.PSX).first())
    }

    @Test
    fun variablesReturnVerifiedPresetOptions() {
        val byId = registry.all().associateBy { it.id }

        val mgba = byId.getValue("mgba")
        assertEquals("1", registry.variables(mgba, Preset.FAST)["mgba_frameskip"])
        assertTrue(registry.variables(mgba, Preset.BALANCED).isEmpty())
        assertEquals("Don't Remove", registry.variables(mgba, Preset.ACCURATE)["mgba_idle_optimization"])

        val ppsspp = byId.getValue("ppsspp")
        assertEquals("480x272", registry.variables(ppsspp, Preset.FAST)["ppsspp_internal_resolution"])
        assertEquals("enabled", registry.variables(ppsspp, Preset.FAST)["ppsspp_auto_frameskip"])
        assertEquals("1440x816", registry.variables(ppsspp, Preset.ACCURATE)["ppsspp_internal_resolution"])

        val n64 = byId.getValue("mupen64plus_next_gles3")
        assertEquals("320x240", registry.variables(n64, Preset.FAST)["mupen64plus-43screensize"])
        assertEquals("True", registry.variables(n64, Preset.FAST)["mupen64plus-ThreadedRenderer"])
        assertEquals("3point", registry.variables(n64, Preset.ACCURATE)["mupen64plus-BilinearMode"])

        val psx = byId.getValue("pcsx_rearmed")
        assertEquals("Auto", registry.variables(psx, Preset.FAST)["pcsx_rearmed_frameskip_type"])
        assertEquals("Gaussian", registry.variables(psx, Preset.ACCURATE)["pcsx_rearmed_spu_interpolation"])

        val nds = byId.getValue("melonds")
        assertEquals("enabled", registry.variables(nds, Preset.FAST)["melonds_threaded_renderer"])
        assertEquals("Cubic", registry.variables(nds, Preset.ACCURATE)["melonds_audio_interpolation"])

        val md = byId.getValue("genesis_plus_gx")
        assertEquals("auto", registry.variables(md, Preset.FAST)["genesis_plus_gx_frameskip"])
        assertEquals("nuked (ym2612)", registry.variables(md, Preset.ACCURATE)["genesis_plus_gx_ym2612"])
    }
}
