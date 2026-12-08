# Phase 01: Hạ Tầng Rust Native Core, 3-ABI, 16KB Page Alignment & CI

- **Trạng thái:** ✅ DONE (Verified locally + GitHub Actions Run `48039345820` / Release `v1.0.46`)
- **Phụ thuộc:** Không (Phase nền tảng)
- **Mức độ rủi ro:** Thấp

## 1. Mục Tiêu (Objective)
Thiết lập nền tảng Rust dùng chung duy nhất (`native/drduc-rust` → `libdrduc_native.so`) và module cầu nối Android `:modules:native-core` đạt chuẩn:
- Hỗ trợ đầy đủ 3 kiến trúc ABI mà APK đang phát hành (`arm64-v8a`, `armeabi-v7a`, `x86_64`) + thư viện host cho JVM Unit Test.
- Đạt chuẩn căn lề trang nhớ **16 KB (`0x4000`)** cho `targetSdk = 37`.
- Chống lỗi R8/ProGuard làm sập JNI (`ERR_0006`) và tích hợp liền mạch vào script local + GitHub Actions (`auto-release.yml`, `build-apk-for-user.yml`).
- Dọn dẹp file native trùng lặp (`app/src/main/jniLibs/arm64-v8a/libaudiocpp.so` trùng với CMake của `:modules:vieneu-tts`).

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional
- [x] Khởi tạo Cargo Workspace tại `native/drduc-rust/` với profile `release` tối ưu kích thước & tốc độ (`opt-level = 3`, `lto = "thin"`, `codegen-units = 1`, `panic = "abort"`, `strip = "symbols"`).
- [x] Tạo Android Library module `:modules:native-core` chứa `DrDucNativeBridge` (`@Keep`), cơ chế nạp thư viện an toàn (`System.loadLibrary("drduc_native")`) và cờ `isAvailable` để fallback mượt về Kotlin khi chạy trên môi trường không có `.so`.
- [x] Thêm công tắc `PreferKey` / `FeatureFlags.rustNativeCore` (mặc định `true`, cho phép bật/tắt tức thì khi debug hoặc A/B benchmark).
- [x] Kiểm tra và loại bỏ `app/src/main/jniLibs/arm64-v8a/libaudiocpp.so` sau khi xác nhận `:modules:vieneu-tts` đã cung cấp đầy đủ `libaudiocpp.so` cho cả `arm64-v8a` và `x86_64`.

### Non-Functional (Security, Size & Compatibility)
- [x] **16 KB Page Size:** Cấu hình `native/drduc-rust/.cargo/config.toml` với `-C link-arg=-Wl,-z,max-page-size=16384` cho tất cả Android targets.
- [x] **R8 Immunity (`ERR_0006`):** Bổ sung `consumer-rules.pro` trong `:modules:native-core` và `-keep class io.legado.app.nativecore.** { *; }` trong `app/proguard-rules.pro`.
- [x] **Zero Panic Across FFI:** Bọc toàn bộ hàm `#[no_mangle] pub extern "system" fn Java_...` bằng `ffi_guard!` (`std::panic::catch_unwind`).

## 3. Các Bước Triển Khai (Implementation Steps)
1. [x] Tạo cấu trúc `native/drduc-rust/Cargo.toml`, `.cargo/config.toml` và crate gốc `crates/ffi-android` (cùng các crate con `qt-engine`, `text-rules`, `audio-nlp`, `media-crypto`).
2. [x] Viết hàm health-check JNI đầu tiên `nativePingVersion(): String?` và `ffi_guard!` bắt `catch_unwind`.
3. [x] Tạo module `:modules:native-core` (`build.gradle.kts`, `consumer-rules.pro`, `DrDucNativeBridge.kt`, `DrDucNativeBridgeTest.kt`), khai báo vào `settings.gradle` và `app/build.gradle.kts`.
4. [x] Tạo `scripts/setup-drduc-rust-core.sh` (Linux CI) và `scripts/setup-drduc-rust-core.ps1` (Windows Local) để chạy `cargo test`, build `cargo ndk --platform 26` 3 ABI và kiểm chứng `llvm-readelf -l`.
5. [x] Cập nhật `.github/workflows/auto-release.yml` và `.github/workflows/build-apk-for-user.yml`: bổ sung target `armv7-linux-androideabi`, cache `drduc-rust-core`, và bước build/test Rust 3 ABI.
6. [x] Kiểm tra `:modules:vieneu-tts:stripReleaseDebugSymbols` & `:app:stripAppDebugDebugSymbols` sau khi gỡ `app/src/main/jniLibs/arm64-v8a/libaudiocpp.so` dư thừa.

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [x] `:modules:native-core:testDebugUnitTest`, `:modules:native-core:compileReleaseKotlin`, `:app:compileAppDebugKotlin`, `:app:stripAppDebugDebugSymbols` PASS 100%.
- [x] `cargo test --workspace` tại `native/drduc-rust` đạt 100% PASS (đã chạy xanh trên CI `ubuntu-latest` Run `48039345820`).
- [x] `llvm-readelf -l -W` xác nhận toàn bộ 4 `LOAD` segments của `libdrduc_native.so` trên `arm64-v8a` (305 KB) và `x86_64` (331 KB) đều đạt `Align 0x4000` (16 KB); `armeabi-v7a` đạt 212 KB.
- [x] `:modules:native-core:testDebugUnitTest`, `:app:compileAppDebugKotlin` và `:app:assembleAppRelease` thành công không lỗi R8 hay xung đột `.so` (đã xuất bản `DrDucBook v1.0.46`).

---
Next Phase: [Phase 02: Crypto, CENC MP4 Mmap Decryptor & DeepSeek PoW](phase-02-crypto-media-pow-native.md)
