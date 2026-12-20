#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="${1:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"

LLAMA_COMMIT="781aadf8749c9fa26bcf12f27d891dff86916b44"
LLAMA_SHA256="4c0085b19d4fbdc8904088f461c4b00a305440a9ae55ae1a7e1a05059a23dad8"
LLAMA_DEST="$PROJECT_ROOT/app/src/main/cpp/local-ai/third_party/llama.cpp"

MNN_COMMIT="498882a2781b4a0385e3dcd0042c751cf8708143"
MNN_SHA256="2cebdb1b177caa09ac667cf6b7a3a76f919fa76ce78691364e7cf14b86e76ae5"
MNN_DEST="$PROJECT_ROOT/app/src/main/cpp/local-ai/third_party/MNN"

AUDIOCPP_COMMIT="0097d365a00b52a6991ad7618f0a04e8d2935e47"
AUDIOCPP_SHA256="567f3688cb2fca752be2de010e12d7b66ddd2fbf45450f681ca3f7bee21eb64c"
AUDIOCPP_DEST="$PROJECT_ROOT/modules/vieneu-tts/src/main/cpp/third_party/audio.cpp"

SEAG2P_COMMIT="dae5ca83ea45f356c43bdb70a1bcd42e8729ff16"
SEAG2P_SHA256="cf725fb3ecc86c7d4f28d91bc8093e45a61b9d7019ff457e27739c18a1fe2630"
JNI_LIBS_DEST="$PROJECT_ROOT/modules/vieneu-tts/src/main/jniLibs"

WORK_DIR="$(mktemp -d)"
cleanup() {
  rm -rf "$WORK_DIR"
}
trap cleanup EXIT

download_and_extract() {
  local url="$1"
  local expected_sha="$2"
  local dest="$3"
  local prefix="$4"
  shift 4
  local required_files=("$@")

  local all_present=true
  for req in "${required_files[@]}"; do
    if [[ ! -f "$dest/$req" ]]; then
      all_present=false
      break
    fi
  done
  if [[ "$all_present" == "true" ]]; then
    echo "Pinned $prefix already present: $dest"
    return 0
  fi

  rm -rf "$dest"
  local archive="$WORK_DIR/${prefix}.zip"
  local extract_dir="$WORK_DIR/extract-${prefix}"
  mkdir -p "$extract_dir"

  echo "Downloading $prefix from $url..."
  curl -fsSL --retry 3 --retry-delay 2 "$url" -o "$archive"
  echo "${expected_sha}  ${archive}" | sha256sum -c -

  unzip -q "$archive" -d "$extract_dir"
  local extracted
  extracted="$(find "$extract_dir" -mindepth 1 -maxdepth 1 -type d -name "${prefix}-*" | head -n 1)"
  if [[ -z "$extracted" ]]; then
    echo "ERROR: $prefix archive did not contain expected directory" >&2
    exit 1
  fi
  for req in "${required_files[@]}"; do
    if [[ ! -f "$extracted/$req" ]]; then
      echo "ERROR: $prefix missing required file: $req" >&2
      exit 1
    fi
  done

  mkdir -p "$(dirname "$dest")"
  mv "$extracted" "$dest"
  echo "Installed $prefix into $dest"
}

download_and_extract \
  "https://codeload.github.com/sjl623/llama.cpp/zip/$LLAMA_COMMIT" \
  "$LLAMA_SHA256" \
  "$LLAMA_DEST" \
  "llama.cpp" \
  "CMakeLists.txt" \
  "vendor/cpp-httplib/CMakeLists.txt" \
  "vendor/cpp-httplib/httplib.cpp" \
  "vendor/cpp-httplib/httplib.h"

download_and_extract \
  "https://codeload.github.com/alibaba/MNN/zip/$MNN_COMMIT" \
  "$MNN_SHA256" \
  "$MNN_DEST" \
  "MNN" \
  "CMakeLists.txt" \
  "transformers/llm/engine/CMakeLists.txt" \
  "transformers/llm/engine/include/llm/llm.hpp"
# Remove upstream sample Android Gradle wrapper jar (unused by CMake, triggers setup-gradle validation)
rm -rf "$MNN_DEST/3rd_party/flatbuffers/samples/android"

download_and_extract \
  "https://codeload.github.com/0xShug0/audio.cpp/zip/$AUDIOCPP_COMMIT" \
  "$AUDIOCPP_SHA256" \
  "$AUDIOCPP_DEST" \
  "audio.cpp" \
  "CMakeLists.txt" \
  "include/audiocpp.h" \
  "model_specs/vieneu_v3_turbo.json"

if [[ -f "$JNI_LIBS_DEST/arm64-v8a/libsea_g2p_rs.so" && -f "$JNI_LIBS_DEST/x86_64/libsea_g2p_rs.so" ]]; then
  echo "SEA-G2P Android libraries already present: $JNI_LIBS_DEST"
  exit 0
fi

if ! command -v cargo >/dev/null 2>&1; then
  echo "ERROR: cargo is required to build SEA-G2P Android libraries." >&2
  exit 1
fi

NDK_DIR="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [[ -z "$NDK_DIR" ]]; then
  SDK_DIR="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
  if [[ -n "$SDK_DIR" && -d "$SDK_DIR/ndk/27.0.12077973" ]]; then
    NDK_DIR="$SDK_DIR/ndk/27.0.12077973"
  fi
fi
if [[ -z "$NDK_DIR" || ! -f "$NDK_DIR/build/cmake/android.toolchain.cmake" ]]; then
  echo "ERROR: Android NDK 27.0.12077973 not found. Set ANDROID_NDK_HOME." >&2
  exit 1
fi

SEAG2P_SRC="$WORK_DIR/sea-g2p"
download_and_extract \
  "https://codeload.github.com/pnnbao97/sea-g2p/zip/$SEAG2P_COMMIT" \
  "$SEAG2P_SHA256" \
  "$SEAG2P_SRC" \
  "sea-g2p" \
  "Cargo.toml" \
  "src/capi.rs" \
  "src/lib.rs"

if ! cargo ndk --version >/dev/null 2>&1; then
  echo "Installing cargo-ndk 4.1.2..."
  cargo install cargo-ndk --version 4.1.2 --locked
fi

mkdir -p "$JNI_LIBS_DEST"
export ANDROID_NDK_HOME="$NDK_DIR"
export ANDROID_NDK_ROOT="$NDK_DIR"

(
  cd "$SEAG2P_SRC"
  cargo ndk --platform 26 --target arm64-v8a --target x86_64 \
    -o "$JNI_LIBS_DEST" build --release --no-default-features --features capi
)

for abi in arm64-v8a x86_64; do
  if [[ ! -f "$JNI_LIBS_DEST/$abi/libsea_g2p_rs.so" ]]; then
    echo "ERROR: Missing generated $JNI_LIBS_DEST/$abi/libsea_g2p_rs.so" >&2
    exit 1
  fi
done

echo "Native runtimes (llama.cpp, audio.cpp, SEA-G2P) are ready."
