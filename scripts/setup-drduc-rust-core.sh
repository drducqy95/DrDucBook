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
echo "Building host libdrduc_native.so for JVM parity unit tests..."
cargo build --manifest-path "$RUST_ROOT/Cargo.toml" --release -p drduc_native

echo "Building libdrduc_native.so for arm64-v8a, x86_64 (64-bit only, 16KB align)..."
(
  cd "$RUST_ROOT"
  cargo ndk --platform 26 \
    --target arm64-v8a \
    --target x86_64 \
    -o "$JNI_LIBS_DEST" \
    build --release -p drduc_native
)

for abi in arm64-v8a x86_64; do
  so_path="$JNI_LIBS_DEST/$abi/libdrduc_native.so"
  if [[ ! -f "$so_path" ]]; then
    echo "ERROR: Missing generated $so_path" >&2
    exit 1
  fi
  ls -lh "$so_path"
done

python3 "$PROJECT_ROOT/scripts/verify-apk-16kb-alignment.py" "$JNI_LIBS_DEST"

echo "DrDuc Rust native core (libdrduc_native.so) built and verified across all 64-bit ABIs."
