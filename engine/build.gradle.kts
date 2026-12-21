// SPDX-License-Identifier: GPL-3.0-or-later
import groovy.json.JsonSlurper
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest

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

// Verified core fetcher reading root cores.json and downloading release assets from tanzir71/khela-cores.
val fetchCores = tasks.register("fetchCores") {
    group = "khela"
    description = "Download and verify SHA-256 + licence metadata for all shipped cores from khela-cores."
    val manifestFile = rootProject.file(
        (project.findProperty("khelaCoresManifest") as String?) ?: "cores.json",
    )
    val mainArm64Dir = file("src/main/jniLibs/arm64-v8a")
    val debugX86Dir = file("src/debug/jniLibs/x86_64")

    inputs.file(manifestFile)

    doLast {
        fun sha256Of(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().buffered().use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    md.update(buf, 0, read)
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }

        fun downloadFile(urlStr: String, dest: File) {
            dest.parentFile.mkdirs()
            val tmp = File(dest.parentFile, "${dest.name}.part")
            var currentUrl = urlStr
            var redirects = 0
            while (true) {
                val conn = (URI(currentUrl).toURL().openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 30_000
                    readTimeout = 120_000
                    setRequestProperty("User-Agent", "khela-gradle-fetchCores/1.0")
                }
                val code = conn.responseCode
                if (code in 301..308) {
                    val loc = conn.getHeaderField("Location")
                        ?: throw GradleException("Redirect ($code) without Location header for $currentUrl")
                    conn.disconnect()
                    redirects++
                    if (redirects > 10) throw GradleException("Too many redirects downloading $urlStr")
                    currentUrl = URI(currentUrl).resolve(loc).toString()
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    conn.disconnect()
                    throw GradleException("HTTP $code downloading $currentUrl")
                }
                conn.inputStream.buffered().use { input ->
                    tmp.outputStream().buffered().use { output ->
                        input.copyTo(output)
                    }
                }
                conn.disconnect()
                break
            }
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
        }

        if (!manifestFile.exists()) {
            throw GradleException("Core manifest not found: ${manifestFile.absolutePath}")
        }
        @Suppress("UNCHECKED_CAST")
        val root = JsonSlurper().parse(manifestFile) as Map<String, Any?>
        @Suppress("UNCHECKED_CAST")
        val release = root["release"] as? Map<String, Any?>
            ?: throw GradleException("cores.json missing 'release' block")
        val repo = (release["repo"] as? String)?.trim().orEmpty()
        val tag = (release["tag"] as? String)?.trim().orEmpty()
        if (repo.isBlank() || tag.isBlank()) {
            throw GradleException("cores.json release.repo and release.tag must be non-blank")
        }

        @Suppress("UNCHECKED_CAST")
        val cores = root["cores"] as? List<Map<String, Any?>>
            ?: throw GradleException("cores.json missing 'cores' array")
        if (cores.isEmpty()) {
            throw GradleException("cores.json contains no cores")
        }

        mainArm64Dir.mkdirs()
        debugX86Dir.mkdirs()

        val releaseBase = "https://github.com/$repo/releases/download/$tag"
        val expectedArm64Files = mutableSetOf<String>()
        val expectedX86Files = mutableSetOf<String>()

        for (entry in cores) {
            val id = (entry["id"] as? String)?.trim().orEmpty()
            val soFileName = (entry["soFileName"] as? String)?.trim().orEmpty()
            val spdx = (entry["spdx"] as? String)?.trim().orEmpty()
            val sourceUrl = (entry["sourceUrl"] as? String)?.trim().orEmpty()
            val buildDate = (entry["buildDate"] as? String)?.trim().orEmpty()
            val sha256Arm64 = (entry["sha256"] as? String)?.trim()?.lowercase().orEmpty()
            val sha256X86 = (entry["sha256X86_64"] as? String)?.trim()?.lowercase().orEmpty()
            val licenceNote = (entry["licenceNote"] as? String)?.trim().orEmpty()

            if (id.isBlank() || soFileName.isBlank()) {
                throw GradleException("Core entry missing id or soFileName: $entry")
            }
            if (spdx.isBlank() || sourceUrl.isBlank() || buildDate.isBlank() || sha256Arm64.isBlank()) {
                throw GradleException(
                    "Core '$id' is missing required metadata (spdx, sourceUrl, buildDate, or sha256) in cores.json",
                )
            }
            if (licenceNote.contains("verify", ignoreCase = true)) {
                throw GradleException(
                    "Core '$id' still has an unverified licenceNote in cores.json: $licenceNote",
                )
            }

            // 1. arm64-v8a (required for all builds)
            expectedArm64Files += soFileName
            val arm64Dest = mainArm64Dir.resolve(soFileName)
            if (!arm64Dest.exists() || arm64Dest.length() == 0L) {
                val url = "$releaseBase/$soFileName"
                logger.lifecycle("fetchCores: downloading arm64-v8a $id from $url")
                downloadFile(url, arm64Dest)
            }
            val actualArm64 = sha256Of(arm64Dest)
            if (actualArm64 != sha256Arm64) {
                throw GradleException(
                    "SHA-256 mismatch for arm64-v8a core '$id' (${arm64Dest.name}): " +
                        "expected $sha256Arm64, actual $actualArm64",
                )
            }

            // 2. x86_64 (debug emulator builds when present in manifest)
            if (sha256X86.isNotBlank()) {
                expectedX86Files += soFileName
                val x86Dest = debugX86Dir.resolve(soFileName)
                if (!x86Dest.exists() || x86Dest.length() == 0L) {
                    val url = "$releaseBase/x86_64-$soFileName"
                    logger.lifecycle("fetchCores: downloading x86_64 $id from $url")
                    downloadFile(url, x86Dest)
                }
                val actualX86 = sha256Of(x86Dest)
                if (actualX86 != sha256X86) {
                    throw GradleException(
                        "SHA-256 mismatch for x86_64 core '$id' (${x86Dest.name}): " +
                            "expected $sha256X86, actual $actualX86",
                    )
                }
            }
        }

        // Clean any stale .so files no longer listed in cores.json
        mainArm64Dir.listFiles()?.filter { it.name.endsWith(".so") && it.name !in expectedArm64Files }?.forEach {
            logger.lifecycle("fetchCores: removing unlisted arm64-v8a binary ${it.name}")
            it.delete()
        }
        debugX86Dir.listFiles()?.filter { it.name.endsWith(".so") && it.name !in expectedX86Files }?.forEach {
            logger.lifecycle("fetchCores: removing unlisted x86_64 binary ${it.name}")
            it.delete()
        }

        logger.lifecycle(
            "fetchCores: verified ${expectedArm64Files.size} arm64-v8a and ${expectedX86Files.size} x86_64 cores from $repo@$tag",
        )
    }
}

tasks.matching {
    (it.name.startsWith("merge") && it.name.endsWith("JniLibFolders")) ||
        (it.name.startsWith("copy") && it.name.contains("JniLibs"))
}.configureEach {
    dependsOn(fetchCores)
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

