#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="${1:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
RUST_ROOT="$PROJECT_ROOT/native/drduc-rust"
JNI_LIBS_DEST="$PROJECT_ROOT/modules/native-core/src/main/jniLibs"

if [[ ! -f "$RUST_ROOT/Cargo.toml" ]]; then
  echo "ERROR: Cargo workspace not found at $RUST_ROOT" >&2
  exit 1
fi

if ! command -v cargo >/dev/null 2>&1; then
  echo "ERROR: cargo is required to build libdrduc_native.so." >&2
  exit 1
fi

NDK_DIR="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [[ -z "$NDK_DIR" ]]; then
  SDK_DIR="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
  if [[ -n "$SDK_DIR" && -d "$SDK_DIR/ndk/27.0.12077973" ]]; then
    NDK_DIR="$SDK_DIR/ndk/27.0.12077973"
  fi
fi

if [[ -z "$NDK_DIR" || ! -d "$NDK_DIR" ]]; then
  echo "ERROR: Android NDK 27.0.12077973 not found. Set ANDROID_NDK_HOME." >&2
  exit 1
fi

if ! cargo ndk --version >/dev/null 2>&1; then
  echo "Installing cargo-ndk 4.1.2..."
  cargo install cargo-ndk --version 4.1.2 --locked
fi

export ANDROID_NDK_HOME="$NDK_DIR"
export ANDROID_NDK_ROOT="$NDK_DIR"

echo "Running Rust workspace unit tests..."
cargo test --manifest-path "$RUST_ROOT/Cargo.toml" --workspace

mkdir -p "$JNI_LIBS_DEST"
echo "Building libdrduc_native.so for arm64-v8a, armeabi-v7a, x86_64..."
(
  cd "$RUST_ROOT"
  cargo ndk --platform 26 \
    --target arm64-v8a \
    --target armeabi-v7a \
    --target x86_64 \
    -o "$JNI_LIBS_DEST" \
    build --release -p drduc_native
)

READELF_BIN=""
for candidate in \
  "$NDK_DIR/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-readelf" \
  "$(command -v llvm-readelf || true)" \
  "$(command -v readelf || true)"
do
  if [[ -n "$candidate" && -x "$candidate" ]]; then
    READELF_BIN="$candidate"
    break
  fi
done

for abi in arm64-v8a armeabi-v7a x86_64; do
  so_path="$JNI_LIBS_DEST/$abi/libdrduc_native.so"
  if [[ ! -f "$so_path" ]]; then
    echo "ERROR: Missing generated $so_path" >&2
    exit 1
  fi
  ls -lh "$so_path"
  if [[ -n "$READELF_BIN" && "$abi" != "armeabi-v7a" ]]; then
    # Android 15+ 16 KB page alignment check on 64-bit ABIs (every PT_LOAD Align >= 0x4000)
    LOAD_LINES="$("$READELF_BIN" -l -W "$so_path" | grep -E "LOAD" || true)"
    echo "$LOAD_LINES"
    if [[ -z "$LOAD_LINES" ]] || echo "$LOAD_LINES" | grep -qvE "(0x4000|0x10000)[[:space:]]*$"; then
      echo "ERROR: $so_path has a LOAD segment NOT aligned to 16 KB (0x4000)!" >&2
      "$READELF_BIN" -l -W "$so_path" >&2
      exit 1
    fi
    echo "Verified 16 KB ELF LOAD alignment (0x4000) for $so_path"
  fi
done

echo "DrDuc Rust native core (libdrduc_native.so) built and verified across all 3 ABIs."
