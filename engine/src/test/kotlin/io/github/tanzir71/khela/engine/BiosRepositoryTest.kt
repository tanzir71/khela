// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.tanzir71.khela.engine

import io.github.tanzir71.khela.contracts.BiosImportResult
import io.github.tanzir71.khela.contracts.BiosStatus
import io.github.tanzir71.khela.contracts.SystemId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File

class BiosRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun parsesRootBiosManifestWithVerifiedHashes() {
        val rootBios = File("../bios.json").takeIf { it.exists() } ?: File("bios.json")
        assertTrue("Expected root bios.json to exist", rootBios.exists())

        val repo = JsonBiosRepository(
            systemDirProvider = { tempFolder.newFolder("system_manifest") },
            manifestJsonProvider = { rootBios.readText() },
            streamOpener = { null },
        )

        val md5Regex = Regex("^[0-9a-f]{32}$")
        val verifiedSystems = listOf(
            SystemId.PSX,
            SystemId.SEGA_CD,
            SystemId.PCE,
            SystemId.LYNX,
            SystemId.NDS,
            SystemId.ATARI7800,
        )
        for (system in verifiedSystems) {
            val reqs = repo.requirements(system)
            assertTrue("Expected BIOS requirements for $system", reqs.isNotEmpty())
            for (req in reqs) {
                assertTrue("Invalid MD5 for ${req.fileName}: ${req.md5}", md5Regex.matches(req.md5))
            }
        }

        assertEquals(
            setOf("bios_CD_U.bin", "bios_CD_E.bin", "bios_CD_J.bin"),
            repo.requirements(SystemId.SEGA_CD).map { it.fileName }.toSet(),
        )
        assertEquals(
            listOf("syscard3.pce"),
            repo.requirements(SystemId.PCE).map { it.fileName },
        )
        assertEquals(
            listOf("lynxboot.img"),
            repo.requirements(SystemId.LYNX).map { it.fileName },
        )
        assertEquals(
            setOf("bios7.bin", "bios9.bin"),
            repo.requirements(SystemId.NDS).map { it.fileName }.toSet(),
        )
        assertEquals(
            listOf("7800 BIOS (U).rom"),
            repo.requirements(SystemId.ATARI7800).map { it.fileName },
        )
    }

    @Test
    fun statusReportsMissingWrongHashAndVerifiedAndImportWorks() = runTest {
        val payload = "verified-test-bios-payload".toByteArray()
        val expectedMd5 = JsonBiosRepository.md5Hex(payload)
        val systemDir = tempFolder.newFolder("system_status")

        val manifestJson = """
            {
              "entries": [
                {
                  "system": "LYNX",
                  "fileName": "lynxboot.img",
                  "md5": "$expectedMd5",
                  "region": null,
                  "required": true,
                  "note": "Test BIOS"
                }
              ]
            }
        """.trimIndent()

        val streams = mapOf(
            "content://valid" to payload,
            "content://unknown" to "some-other-file".toByteArray(),
        )

        val repo = JsonBiosRepository(
            systemDirProvider = { systemDir },
            manifestJsonProvider = { manifestJson },
            streamOpener = { uri -> streams[uri]?.let(::ByteArrayInputStream) },
        )

        // 1. Missing initially
        val initial = repo.status(SystemId.LYNX).first()
        assertEquals(1, initial.size)
        assertEquals(BiosStatus.MISSING, initial.first().status)

        // 2. Wrong hash when file exists with mismatched bytes
        File(systemDir, "lynxboot.img").writeBytes("corrupted-bytes".toByteArray())
        val wrong = repo.status(SystemId.LYNX).first()
        assertEquals(BiosStatus.WRONG_HASH, wrong.first().status)

        // 3. Unknown file rejected on import
        val unknownResult = repo.import("content://unknown")
        assertTrue(unknownResult is BiosImportResult.UnknownFile)

        // 4. Unreadable URI fails cleanly
        val failedResult = repo.import("content://missing")
        assertTrue(failedResult is BiosImportResult.Failed)

        // 5. Valid BIOS accepted and status transitions to VERIFIED
        val accepted = repo.import("content://valid")
        assertTrue(accepted is BiosImportResult.Accepted)
        assertEquals("lynxboot.img", (accepted as BiosImportResult.Accepted).requirement.fileName)

        val verified = repo.status(SystemId.LYNX).first()
        assertEquals(BiosStatus.VERIFIED, verified.first().status)
    }
}
