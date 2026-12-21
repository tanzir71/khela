---
trigger: glob
globs: "engine/**,libretrodroid/**,**/cpp/**,**/*.cmake,**/CMakeLists.txt,cores.json"
description: Rules for the LibretroDroid engine, cores and native code
---

# Engine and native rules

- LibretroDroid is pinned to 0.14.0 from JitPack until M9.1. Read its Kotlin and C++ sources at that tag before calling anything. `GLRetroView` is a `GLSurfaceView`: create it on the main thread, attach to a lifecycle, never call engine methods from a background thread unless the source shows it is safe.
- Game data: cartridges as bytes (≤ 64 MB), discs by path from the run cache (SPEC §6). `systemDirectory` = BiosRepository.systemDirectory. `savesDirectory` = an app-private scratch dir; real saves go through `SaveStore` as bytes.
- Errors: map LibretroDroid error codes to `SessionError`; never crash the app on a core failure. Show the error state and offer "Back to library".
- Threading: saving states and SRAM writes run on `Dispatchers.IO`; capture the thumbnail from the GL surface at the moment of the save.
- Cores: only from `cores.json`. Every entry needs id, systems, soFileName (lib prefix), spdx, nonCommercial, sourceUrl, buildDate, sha256. The `fetchCores` task must fail on any missing field or hash mismatch. Never DuckStation.
- Native code (M9.1 fork): follow the `android-jni-security` skill; no `strcpy`/unchecked buffers; release JNI references; memory-map reads bounds-checked.
- Log FPS every second to logcat tag `khela-fps` in debug builds only.
- 16 KB pages: check each `.so` with `llvm-readelf -l` (LOAD alignment ≥ 0x4000); record misaligned cores in PROGRESS.md "Known issues".
