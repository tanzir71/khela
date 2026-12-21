#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Checks 16 KB (0x4000) ELF LOAD segment alignment on all shipped arm64-v8a cores.
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SO_DIR="${1:-$REPO_ROOT/engine/src/main/jniLibs/arm64-v8a}"

find_readelf() {
    if command -v llvm-readelf >/dev/null 2>&1; then
        command -v llvm-readelf
        return 0
    fi
    local candidates=()
    if [[ -n "${ANDROID_NDK_HOME:-}" ]]; then
        candidates+=("$ANDROID_NDK_HOME"/toolchains/llvm/prebuilt/*/bin/llvm-readelf*)
    fi
    local sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-${LOCALAPPDATA:-}/Android/Sdk}}"
    if [[ -n "$sdk" && -d "$sdk/ndk" ]]; then
        candidates+=("$sdk"/ndk/*/toolchains/llvm/prebuilt/*/bin/llvm-readelf*)
    fi
    for bin in "${candidates[@]}"; do
        if [[ -x "$bin" ]]; then
            echo "$bin"
            return 0
        fi
    done
    return 1
}

READELF="$(find_readelf || true)"
if [[ -z "$READELF" ]]; then
    echo "ERROR: llvm-readelf not found. Install Android NDK or add llvm-readelf to PATH." >&2
    exit 2
fi

if [[ ! -d "$SO_DIR" ]]; then
    echo "ERROR: directory not found: $SO_DIR (run ./gradlew :engine:fetchCores first)" >&2
    exit 2
fi

echo "Using: $READELF"
echo "Checking LOAD segment alignment (>= 0x4000 / 16 KB) in $SO_DIR"
echo ""

aligned=0
misaligned=0
misaligned_list=()

shopt -s nullglob
for so in "$SO_DIR"/*.so; do
    name="$(basename "$so")"
    min_align=""
    while IFS= read -r align_hex; do
        [[ -z "$align_hex" ]] && continue
        val=$((align_hex))
        if [[ -z "$min_align" || "$val" -lt "$min_align" ]]; then
            min_align="$val"
        fi
    done < <("$READELF" -lW "$so" | awk '$1 == "LOAD" { print $NF }')

    if [[ -z "$min_align" ]]; then
        printf "FAIL  %-45s (no LOAD segments found)\n" "$name"
        misaligned=$((misaligned + 1))
        misaligned_list+=("$name")
    elif [[ "$min_align" -ge 16384 ]]; then
        printf "PASS  %-45s align=0x%x\n" "$name" "$min_align"
        aligned=$((aligned + 1))
    else
        printf "FAIL  %-45s align=0x%x (< 0x4000)\n" "$name" "$min_align"
        misaligned=$((misaligned + 1))
        misaligned_list+=("$name")
    fi
done

echo ""
echo "Summary: $aligned aligned (>= 16 KB), $misaligned misaligned (< 16 KB)"
if [[ "$misaligned" -gt 0 ]]; then
    echo "Misaligned cores: ${misaligned_list[*]}"
    exit 1
fi
