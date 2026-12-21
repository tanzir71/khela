// SPDX-License-Identifier: GPL-3.0-or-later
import java.net.URI

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.hilt.android) apply false
    alias(libs.plugins.ksp) apply false
}

tasks.register("fetchTestRoms") {
    group = "khela"
    description = "Download 240p-test-mini v0.23 NES, GB and GBA test ROMs (GPL-2.0) into build/testroms/."
    val outputDir = layout.buildDirectory.dir("testroms")
    outputs.dir(outputDir)
    doLast {
        val dir = outputDir.get().asFile.apply { mkdirs() }
        val baseUrl = "https://github.com/pinobatch/240p-test-mini/releases/download/v0.23"
        val files = listOf("240pee.nes", "gb240p.gb", "240pee_mb.gba")
        for (name in files) {
            val dest = dir.resolve(name)
            if (dest.exists() && dest.length() > 0L) continue
            logger.lifecycle("Downloading test ROM $name...")
            URI("$baseUrl/$name").toURL().openStream().use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
        }
    }
}

