# Plan: Tái Cấu Trúc Toàn Diện Hệ Thống DrDucBook (Security, 64-Bit 16KB Native/Rust, Cold-Start/Room DB, Clean Architecture & Compose MVI)

- **Mã kế hoạch:** `261218-2245-system-wide-architecture-refactor`
- **Milestone:** `P205` *(Hợp nhất & kế thừa phần còn lại Phase 04–06 của `P204`)*
- **Thời gian tạo:** `2026-12-18T22:45:00+07:00`
- **Trạng thái:** 🟡 `PLANNING_COMPLETE_AWAITING_CODE` (Sẵn sàng bắt đầu `/code phase-01`)
- **Quy mô hệ thống:** `2.177` Kotlin files (`480.029` LOC), `6` Gradle modules, `5` Rust crates (`libdrduc_native.so`), Room Schema `v114 -> v115` (`63` Entities, `45` DAOs)

---

## 1. Các Quyết Định Kiến Trúc Đã Chốt (Confirmed Architectural Decisions)

1. **Hợp nhất Milestone `P204` vào `P205`:** Giữ nguyên thành quả đã hoàn thành của `P204` Phase 01–03 (`media-crypto`, `audio-nlp`, `ffi-android`) và đưa toàn bộ phần còn dang dở/lỗi tiềm ẩn của `P204` Phase 04–06 (Dual-Heap `QuickPack`, Host JNI Parity Test trên JVM, `postProcessToken` parity, crate `text-rules` cho `DictZipReader` + `ReplaceRule`, và tách God Classes) vào lộ trình 8 Phases thống nhất.
2. **Chiến lược Kiến trúc CPU Thuần 64-Bit (`arm64-v8a` + `x86_64`):** Loại bỏ hoàn toàn `armeabi-v7a` (32-bit) vốn đang thiếu 6 thư viện AI/TTS và xung đột với `abiFilters` làm gãy `universal` APK. Toàn bộ CMake, Cargo NDK, `splits.abi` và `jniLibs` đồng bộ 100% trên 2 kiến trúc 64-bit đạt chuẩn **16 KB Memory Page Size (`Align >= 0x4000`)** cho Android 15–17 (`targetSdk = 37`).
3. **Khóa Bảo mật Toàn diện (Zero Client Secret Leak & Authenticated Local Server):**
   - Gỡ toàn bộ private tokens/API keys (`HF_DATASET_TOKEN`, `GOOGLE_DRIVE_API_KEY`, `GOOGLE_TRANSLATE_WEB_KEYS`) khỏi `BuildConfig` và CI Release APK; khóa người dùng tự quản lý qua `AndroidAiSecretStore` mã hóa.
   - Khóa cứng `AppConfig.temporaryAuthBypass` chỉ hoạt động khi `BuildConfig.DEBUG == true`.
   - Bắt buộc kiểm tra `Same-Origin` + xác thực mã `Pairing` (có rate-limit/lockout chống brute-force 6 chữ số) trên `KtorServer` cho cả truy cập LAN (`0.0.0.0`), Cloudflare Tunnel và WebSocket (`/bookSourceDebug`, `/rssSourceDebug`, `/searchBook`), loại bỏ wildcard CORS `anyHost()`.
4. **Phạm vi UI & Legacy Views:** Thực hiện trọn vẹn 8 Phases — vá toàn bộ lỗi P0/P1 Compose & Edge-to-Edge (`AppScaffold`), xóa 116 file XML mồ côi + 4 dependency Compose chết, chuẩn hóa MVI/`@Stable`/`ImmutableList`, hợp nhất 12 `BaseComposeActivity` lẻ vào `MainNavGraph` và thay thế các `DialogFragment` đã có bản Compose tương đương; giữ nguyên các màn hình View chuyên sâu phức tạp (`BookSourceEditActivity`, `ReadMangaActivity`...) cho lộ trình di trú UI độc lập sau này.

---

## 2. Bảng Theo Dõi Tiến Độ 8 Phases (Master Roadmap)

| Phase | Tên Giai Đoạn | File Chi Tiết | Số Tasks | Rủi Ro | Trạng Thái | Tiến Độ |
|---:|---|---|---:|---|---|---:|
| **01** | Khóa Bảo Mật, Vệ Sinh Repo & Chuẩn Hóa Build/CI | [phase-01](phase-01-security-lockdown-repo-hygiene-and-ci-gates.md) | 10 | Thấp | ⬜ Pending | 0% |
| **02** | Chuẩn Hóa 64-Bit ABI, 16KB Page Size (`targetSdk = 37`) & Đóng Gói Native | [phase-02](phase-02-64bit-abi-16kb-page-size-and-native-packaging.md) | 9 | Trung bình | ⬜ Pending | 0% |
| **03** | Khép Kín Rust Native Core (`qt-engine` Zero-Heap, Host JNI Parity & `text-rules`) | [phase-03](phase-03-rust-native-core-completion-and-host-jni-parity.md) | 9 | Trung bình | ⬜ Pending | 0% |
| **04** | Giải Phóng Cold-Start Main Thread, `PrefDelegate` Demux, Concurrency & Room v115 | [phase-04](phase-04-cold-start-concurrency-prefdelegate-and-room-db.md) | 10 | Cao | ⬜ Pending | 0% |
| **05** | Vá Lỗi P0/P1 UI, Edge-to-Edge `AppScaffold`, Nav3 & Xóa 116 XML / 4 Dead Deps | [phase-05](phase-05-ui-p0-fixes-edge-to-edge-nav3-and-orphan-cleanup.md) | 10 | Thấp | ⬜ Pending | 0% |
| **06** | Giải Phẫu God Classes, Tái Thiết Ranh Giới Clean Architecture & Modular Koin DI | [phase-06](phase-06-god-class-decomposition-clean-arch-and-modular-koin.md) | 10 | Trung bình | ⬜ Pending | 0% |
| **07** | Chuẩn Hóa Compose MVI / `@Stable` Toàn Diện & Hợp Nhất Điều Hướng `MainActivity` | [phase-07](phase-07-compose-mvi-stability-and-activity-consolidation.md) | 9 | Trung bình | ⬜ Pending | 0% |
| **08** | Kiểm Thử Vùng Rủi Ro Cao, Tách Route `KtorServer` & Benchmark Chốt Release | [phase-08](phase-08-test-hardening-web-modularization-and-release-benchmarks.md) | 8 | Thấp | ⬜ Pending | 0% |

**Tổng cộng:** `75` hạng mục thực thi có cổng kiểm định tự động sau từng Phase.

---

## 3. Chỉ Số Mục Tiêu Định Lượng (Target KPIs)

- **Bảo mật & Bí mật:** `0` secret/token cá nhân xuất hiện trong `BuildConfig` hoặc `classes.dex`; `temporaryAuthBypass == false` tuyệt đối trên bản `release` / `noR8`; `100%` HTTP & WebSocket endpoints trên `KtorServer` có kiểm tra Origin + Pairing + Rate-limit.
- **Tương thích Android 15–17 (`targetSdk = 37`) & Đóng gói Native:** `100%` file `.so` trong APK (`arm64-v8a`, `x86_64`, `universal`) đạt `PT_LOAD Align >= 0x4000` (16 KB); loại bỏ `armeabi-v7a` và gỡ `jniLibs.useLegacyPackaging = true`, giảm ~**140+ MB** dung lượng giải nén cài đặt trên thiết bị.
- **Hiệu năng Khởi động & Bộ nhớ Runtime:**
  - `0` truy vấn/ghi SQLite và `0` giải mã CSV/Bitmap đồng bộ trên Main Thread trong `App.onCreate()` và `BaseService.onCreate()`.
  - Giảm số `CoroutineScope` cấu hình từ **459 scopes / 918 coroutines** trong `PrefDelegate` xuống **1 Shared Scope + 1 DataStore Demux Flow**.
  - Giảm **65% – 85%** JVM Heap khi nạp `QuickTranslator` (xóa hiện tượng nạp kép `QuickPack` JVM + Rust `QtPack`).
- **Chất lượng Kiến trúc & Thời gian Build:**
  - Không còn file Kotlin nào trong nhóm điều phối chính vượt ngưỡng >2.000 dòng không kiểm soát (`ReadBookViewModel` từ 9.200 dòng giảm xuống <1.500 dòng nhờ tách Coordinators; `QuickTranslationRepository` từ 5.639 dòng xuống <500 dòng).
  - `0` import ngược `domain -> ui` (từ 44) và `data -> ui` (từ 14); xóa 116 file XML mồ côi + 4 dependency thừa; mở khóa đa nhân Gradle (`org.gradle.workers.max` & `parallel`).

---

## 4. Lệnh Điều Phối Nhanh (Trinity Quick Commands)
- Bắt đầu Phase 01: `/code phase-01`
- Xem tiến độ kế tiếp: `/next`
- Chạy bộ test kiểm định: `/test`
- Lưu trạng thái dài hạn: `/save-brain`
