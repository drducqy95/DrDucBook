# Phase 02: Chuẩn Hóa 64-Bit ABI, 16KB Page Size (`targetSdk = 37`) & Đóng Gói Native

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** [Phase 01](phase-01-security-lockdown-repo-hygiene-and-ci-gates.md)
- **Mức độ rủi ro:** Trung bình

## 1. Mục Tiêu (Objective)
1. Chuyển đổi toàn bộ hệ thống sang kiến trúc **thuần 64-bit (`arm64-v8a` và `x86_64`)**, xóa bỏ hoàn toàn `armeabi-v7a` để chấm dứt tình trạng vỡ `universal` APK, thiếu hụt 6 thư viện AI/TTS trên 32-bit và giảm ~33% thời gian biên dịch native CI.
2. Đảm bảo **100% thư viện `.so` đóng gói trong APK đạt chuẩn căn lề 16 KB (`PT_LOAD p_align >= 0x4000`)** bắt buộc cho Android 15–17 (`targetSdk = 37`), khắc phục cả 7 thư viện đang bị căn lề 4 KB (`0x1000`).
3. Loại bỏ cờ `jniLibs.useLegacyPackaging = true` để hệ điều hành `mmap` trực tiếp `.so` không nén từ APK (tiết kiệm ~140+ MB bộ nhớ thiết bị sau cài đặt) và tối ưu hóa kích thước các thư viện C++/ONNX.

## 2. Danh Mục Yêu Cầu & Bước Triển Khai (Implementation Steps)

### A. Chuyển Hệ Thống Sang Thuần 64-Bit (`arm64-v8a`, `x86_64`)
1. [ ] **Đồng bộ cấu hình ABI trên Gradle, Cargo NDK & CI:**
   - Cập nhật `splits.abi` và `defaultConfig.ndk.abiFilters` trong `app/build.gradle.kts` chỉ bao gồm `"arm64-v8a"` và `"x86_64"` (giữ `isUniversalApk = true` chứa đủ cả 2 ABI 64-bit).
   - Cập nhật `scripts/setup-drduc-rust-core.{ps1,sh}`, `scripts/setup-native-runtimes.sh` và `.github/workflows/{auto-release.yml, build-apk-for-user.yml}` bỏ target `armv7-linux-androideabi` / `armeabi-v7a`.
   - Dọn bỏ thư mục `app/src/main/jniLibs/armeabi-v7a/` (thu hồi ~25+ MB binary 32-bit trong repo).
2. [ ] **Bổ sung Guard kiểm tra khả dụng Native cho các thư viện đặc thù ABI (`libspeechasr.so` trên `x86_64`):**
   - Trong `SpeechRecognizerNative.kt` (và các wrapper JNI như `VieNeuAudioCppTtsEngine.kt`, `LocalAiEngineRepository.kt`), bọc `System.loadLibrary` bằng trạng thái `isNativeAvailable: Boolean` an toàn thay vì ném `UnsatisfiedLinkError` / crash trên giả lập `x86_64` nếu thiếu `libspeechasr.so` (hoặc biên dịch bổ sung `x86_64` nếu có nguồn).

### B. Khắc Phục Triệt Để 7 Thư Viện Vi Phạm Chuẩn 16KB Page Size (`0x4000`)
3. [ ] **Bật cờ liên kết 16KB cho CMake `local-ai` (`liblegado_local_ai.so`):**
   - Thêm `-Wl,-z,max-page-size=16384` (và `-Wl,-z,common-page-size=16384` / `-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON`) vào `app/src/main/cpp/local-ai/CMakeLists.txt` và `app/build.gradle.kts`.
4. [ ] **Bật cờ liên kết 16KB & cắt tỉa model thừa cho CMake `:modules:vieneu-tts` (`liblegado_vieneu_tts.so`, `libaudiocpp.so`):**
   - Thêm `-Wl,-z,max-page-size=16384` vào `modules/vieneu-tts/src/main/cpp/CMakeLists.txt` và `modules/vieneu-tts/build.gradle.kts` (khắc phục hồi quy 4KB từ P204 Phase 01).
   - Kiểm tra cấu hình `AUDIOCPP_MODEL_SET="custom"` để không liên kết ~110 target `engine_model_*` không sử dụng vào `libaudiocpp.so`.
5. [ ] **Build lại `go-webdav.aar` (`libgojni.so`) chuẩn 16KB & chỉ 64-bit:**
   - Biên dịch lại `app/libs/go-webdav.aar` bằng `gomobile bind -target=android/arm64,android/amd64` với `CGO_LDFLAGS="-Wl,-z,max-page-size=16384"` và `-ldflags="-extldflags=-Wl,-z,max-page-size=16384"`.
6. [ ] **Nâng cấp / xử lý `onnxruntime-extensions-android` & `x86_64/libcloudflared.so`:**
   - Nâng cấp `onnxruntime-extensions-android` lên bản hỗ trợ 16KB page size (hoặc loại bỏ dependency này nếu toàn bộ tokenizer BPE/WordPiece/SentencePiece đã chạy qua Rust `audio-nlp` / Kotlin thuần!).
   - Cập nhật binary `x86_64` của `cloudflared` lên bản liên kết `max-page-size=16384` (hoặc đóng gói `cloudflared` dưới dạng tài nguyên nén riêng trong `assets/bin/` giải nén khi người dùng bật Tunnel).

### C. Gỡ Bỏ `useLegacyPackaging = true` & Cổng Kiểm Định ELF 16KB Toàn APK
7. [ ] **Chuyển `cloudflared` sang cơ chế thực thi độc lập & đặt `jniLibs.useLegacyPackaging = false`:**
   - Nếu chuyển `cloudflared` sang tải theo yêu cầu (on-demand Asset Delivery như `CronetLoader`) hoặc giải nén một lần từ asset vào thư mục thực thi riêng của app khi bật Tunnel, xóa `libcloudflared.so` (~25–27 MB/ABI) khỏi `jniLibs` và đặt `jniLibs.useLegacyPackaging = false` trong `app/build.gradle.kts:243` (với `extractNativeLibs="false"` chuẩn SDK 37).
   - Kiểm tra lại `VieNeuAudioCppTtsEngine.kt` và `LocalAiEngineRepository.kt` để không phụ thuộc cứng vào đường dẫn file giải nén vật lý trong `nativeLibraryDir` (dùng `System.loadLibrary` chuẩn).
8. [ ] **Đánh giá & loại bỏ trùng lặp ONNX Runtime (`libonnxruntime.so` + `libsherpa-onnx-jni.so`):**
   - Kiểm tra xem `sherpa-onnx-static-link-onnxruntime-1.13.4.aar` có thể chuyển sang bản dynamic-link dùng chung `libonnxruntime.so` (hoặc có đang thực sự được gọi ở runtime hay đã thay bằng ONNX TTS trực tiếp), nhằm thu hồi ~23,6 MB / ABI nếu dư thừa.
9. [ ] **Viết script kiểm định ELF `PT_LOAD` nghiêm ngặt trên toàn bộ APK:**
   - Sửa lỗ hổng regex trong `scripts/setup-drduc-rust-core.ps1:103-105` và viết script `scripts/verify-apk-16kb-alignment.py` quét **mọi** đoạn `PT_LOAD` của **tất cả** các file `.so` bên trong file `.apk` đầu ra, gắn trực tiếp vào GitHub Actions CI.

## 3. Danh Sách File Tạo Mới / Chỉnh Sửa
- `app/build.gradle.kts`, `gradle/libs.versions.toml`
- `app/src/main/cpp/local-ai/CMakeLists.txt`
- `modules/vieneu-tts/build.gradle.kts`, `modules/vieneu-tts/src/main/cpp/CMakeLists.txt`
- `app/libs/go-webdav.aar`
- `app/src/main/java/io/legado/app/service/CloudflareTunnelManager.kt`
- `app/src/main/java/com/reader/speech/SpeechRecognizerNative.kt`
- `app/src/main/java/io/legado/app/model/tts/VieNeuAudioCppTtsEngine.kt`, `app/src/main/java/io/legado/app/data/repository/LocalAiEngineRepository.kt`
- `scripts/{setup-drduc-rust-core.ps1, setup-drduc-rust-core.sh, setup-native-runtimes.sh, verify-apk-16kb-alignment.py}`
- `.github/workflows/{auto-release.yml, build-apk-for-user.yml}`

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `python scripts/verify-apk-16kb-alignment.py app-app-arm64-v8a-release.apk` và `app-app-x86_64-release.apk` báo cáo **100% `.so` có tất cả `PT_LOAD p_align >= 0x4000`** và `.so` lưu không nén (`STORED`, 16KB zip-aligned) trong APK.
- [ ] `app-app-universal-release.apk` chỉ chứa đúng `lib/arm64-v8a/` và `lib/x86_64/` đồng nhất số lượng thư viện cốt lõi.
- [ ] Ứng dụng khởi chạy, nạp TTS/Local AI/WebDAV/Cloudflare Tunnel bình thường trên thiết bị Android.

---
Next Phase: [Phase 03: Khép Kín Rust Native Core (`qt-engine` Zero-Heap, Host JNI Parity & `text-rules`)](phase-03-rust-native-core-completion-and-host-jni-parity.md)
