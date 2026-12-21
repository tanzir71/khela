// SPDX-License-Identifier: GPL-3.0-or-later
import java.net.URI
import java.security.MessageDigest
import java.util.zip.ZipInputStream

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.tanzir71.khela.engine"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    api(project(":core:contracts"))
    implementation(project(":core:data"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.libretrodroid)
    implementation(libs.commons.compress)
    implementation(libs.tukaani.xz)
    implementation(libs.androidx.documentfile)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}

// Temporary M1 spike core fetcher; replaced by verified fetchCores from khela-cores in M6.2.
val fetchSpikeCores = tasks.register("fetchSpikeCores") {
    group = "khela"
    description = "Fetch fceumm and mgba cores (arm64-v8a + debug x86_64) for M1 spike."
    val mainArm64Dir = file("src/main/jniLibs/arm64-v8a")
    val debugX86Dir = file("src/debug/jniLibs/x86_64")
    doLast {
        mainArm64Dir.mkdirs()
        debugX86Dir.mkdirs()
        val spikeCores = listOf("fceumm", "mgba")
        val targets = listOf(
            "arm64-v8a" to mainArm64Dir,
            "x86_64" to debugX86Dir,
        )
        for ((abi, outDir) in targets) {
            for (core in spikeCores) {
                val dest = outDir.resolve("lib${core}_libretro_android.so")
                if (!dest.exists() || dest.length() == 0L) {
                    val url = "https://buildbot.libretro.com/nightly/android/latest/$abi/${core}_libretro_android.so.zip"
                    logger.lifecycle("Fetching $url -> ${dest.relativeTo(projectDir)}")
                    URI(url).toURL().openStream().use { raw ->
                        ZipInputStream(raw).use { zis ->
                            var entry = zis.nextEntry
                            var extracted = false
                            while (entry != null) {
                                if (!entry.isDirectory && entry.name.endsWith(".so")) {
                                    dest.outputStream().use { out -> zis.copyTo(out) }
                                    extracted = true
                                    break
                                }
                                entry = zis.nextEntry
                            }
                            check(extracted) { "No .so found in $url" }
                        }
                    }
                }
                val digest = MessageDigest.getInstance("SHA-256")
                    .digest(dest.readBytes())
                    .joinToString("") { "%02x".format(it) }
                logger.lifecycle("SPIKE_CORE $abi $core ${dest.name} sha256=$digest size=${dest.length()}")
            }
        }
    }
}

tasks.matching { it.name.startsWith("merge") && it.name.endsWith("JniLibFolders") }.configureEach {
    dependsOn(fetchSpikeCores)
}

val syncManifestAssets = tasks.register<Copy>("syncManifestAssets") {
    group = "khela"
    description = "Copy root cores.json and bios.json into engine assets."
    from(rootProject.file("cores.json"), rootProject.file("bios.json"))
    into(file("src/main/assets"))
}

tasks.matching {
    (it.name.startsWith("merge") && it.name.endsWith("Assets")) ||
        it.name.contains("lint", ignoreCase = true)
}.configureEach {
    dependsOn(syncManifestAssets)
}

