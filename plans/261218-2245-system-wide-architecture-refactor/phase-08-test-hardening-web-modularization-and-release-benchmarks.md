# Phase 08: Kiểm Thử Vùng Rủi Ro Cao, Tách Route `KtorServer` & Benchmark Chốt Release

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** [Phase 07](phase-07-compose-mvi-stability-and-activity-consolidation.md)
- **Mức độ rủi ro:** Thấp (Cổng khóa chất lượng cuối cùng, gia cố test & xuất báo cáo định lượng Release)

## 1. Mục Tiêu (Objective)
1. Tách cấu trúc route cho máy chủ nhúng `KtorServer.kt` (1.368 dòng), đồng bộ kiểm tra bản build Vue 3 (`modules/web`) và thống nhất nguồn dữ liệu quy tắc chuyển ngữ QT2025 (tránh lệch logic giữa Python Studio và Rust/Kotlin).
2. Lấp đầy khoảng trống Unit/Integration Test ở các phân hệ rủi ro cao đang có `0–1` bài test (`:modules:rhino` sandbox, `:modules:book` EPUB/TXT parser, `web/KtorServer`, các Coordinator mới tách của `ReadBookViewModel`, và cổng kiểm tra tự động kiến trúc Clean Architecture + Compose Stability).
3. Thực hiện cổng kiểm định Release toàn diện (`assembleAppRelease` R8/ProGuard, kiểm tra 16KB ELF trên 100% `.so`, đo đạc Before/After về thời gian Cold-start, bộ nhớ JVM Heap, dung lượng APK 64-bit) và lưu tri thức vào hệ thống Trinity Memory.

## 2. Danh Mục Yêu Cầu & Bước Triển Khai (Implementation Steps)

### A. Tái Cấu Trúc `KtorServer` & Đồng Bộ Web / QT2025 Assets
1. [ ] **Tách Module Route cho `KtorServer.kt` (1.368 dòng → `web/routes/`):**
   - Tách thành các tệp định tuyến rõ ràng: `WebAuthAndPairingRoutes.kt`, `BookshelfAndReaderWebRoutes.kt`, `SourceAndRuleWebRoutes.kt`, `TranslationAndMemoryWebRoutes.kt`, `WebSocketDebugRoutes.kt`, giữ `KtorServer.kt` (< 250 dòng) chỉ lo khởi tạo engine CIO, security middleware và lifecycle.
2. [ ] **Đồng bộ quy trình build `modules/web` & nguồn quy tắc QT2025:**
   - Chuẩn hóa `modules/web/scripts/sync.js` (dùng `fs/promises` đồng bộ tuần tự + ghi hash kiểm chứng phiên bản asset Vue vào `app/src/main/assets/web/vue/.manifest.json`).
   - Trích xuất bảng quy tắc dùng chung của QT2025 thành tệp đặc tả/test vector JSON chuẩn dùng chung cho cả `native/drduc-rust/crates/qt-engine/`, nhánh fallback Kotlin và `tools/qt2025_engine.py`.

### B. Bổ Sung Bộ Kiểm Thử Tự Động Cho Vùng Rủi Ro Cao & Cổng Kiến Trúc
3. [ ] **Bộ Test Bảo Mật & Sandbox cho `:modules:rhino` (`RhinoSandboxSecurityTest`):**
   - Viết unit test xác minh `RhinoClassShutter` chặn triệt để `java.lang.Runtime`, `ProcessBuilder`, `java.io.File`, reflection và classloader escape từ script nguồn truyện `@js:`.
4. [ ] **Bộ Test Phân Tích Sách cho `:modules:book` (`EpubAndTxtParserTest`):**
   - Viết unit test kiểm định đọc mục lục, giải mã encoding, xử lý bìa/ảnh và HTML chương cho định dạng EPUB2/EPUB3 và TXT.
5. [ ] **Bộ Test Tích Hợp cho `KtorServer` & Coordinators của `ReadBookViewModel`:**
   - Kiểm thử các route v2, phân quyền Pairing/CORS/WebSocket, giới hạn kích thước upload, và kiểm thử đơn vị độc lập cho 4 Coordinator tách từ `ReadBookViewModel` ở Phase 06.
6. [ ] **Kích hoạt Cổng Kiểm Tra Kiến Trúc & Android Lint Có Chọn Lọc trên CI:**
   - Đưa `CleanArchitectureBoundaryTest` (chặn tái phát import ngược `domain -> ui`, `data -> ui`, thiếu `@Stable` trên `*UiState`, thiếu `@Keep` trên class có hàm `external fun`) và bước chạy Android Lint theo module phân tách vào GitHub Actions CI.

### C. Đo Đạc Benchmark Định Lượng, Kiểm Định R8 Release & Đóng Gói Tri Thức
7. [ ] **Kiểm định Bản Phát Hành Chính Thức (`assembleAppRelease`):**
   - Build trọn bộ APK Release 64-bit (`arm64-v8a`, `x86_64`, `universal`) với R8 minification + resource shrinking bật đầy đủ.
   - Chạy `scripts/verify-apk-16kb-alignment.py`, `scripts/security/scan-secrets.py` và kiểm tra `mapping.txt` xác nhận 100% cầu JNI được bảo toàn, `0` secret rò rỉ, `100%` file `.so` căn lề `>= 0x4000`.
8. [ ] **Xuất Báo Cáo Tổng Kết Benchmark (`reports/refactor-benchmark-summary.md`) & Lưu Trinity Brain:**
   - Lập bảng so sánh định lượng Before vs After trên 6 chỉ số: (1) Thời gian Cold-start `App.onCreate`, (2) Số lượng Coroutines nền thường trực, (3) Đỉnh JVM Heap khi dịch chương dài bằng QuickTranslator/ReplaceRules, (4) Dung lượng APK & dung lượng sau cài đặt trên máy, (5) Thời gian biên dịch incremental Kotlin/KSP, (6) Độ phủ test các module cốt lõi.
   - Cập nhật `project_progress.json` (`P205` → `DONE`) và đồng bộ toàn bộ tầng nhớ Trinity (`/save-brain`).

## 3. Danh Sách File Tạo Mới / Chỉnh Sửa
- `app/src/main/java/io/legado/app/web/{KtorServer.kt, routes/*}`
- `modules/web/scripts/sync.js`
- `modules/rhino/src/test/java/com/script/rhino/RhinoSandboxSecurityTest.kt`
- `modules/book/src/test/java/me/ag2s/epublib/EpubAndTxtParserTest.kt`
- `app/src/test/java/io/legado/app/architecture/CleanArchitectureBoundaryTest.kt`
- `app/src/test/java/io/legado/app/ui/book/read/coordinator/*Test.kt`
- `.github/workflows/auto-release.yml`
- `plans/261218-2245-system-wide-architecture-refactor/reports/refactor-benchmark-summary.md`

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `cargo test --workspace` và `./gradlew test` trên **tất cả các module** (`:app`, `:modules:native-core`, `:modules:rhino`, `:modules:book`) đạt **100% PASS**.
- [ ] `assembleAppRelease` xuất thành công 3 APK 64-bit (`arm64-v8a`, `x86_64`, `universal`) vượt qua 100% cổng kiểm tra 16KB ELF, R8 JNI Keep và Secret Scan.
- [ ] Báo cáo `reports/refactor-benchmark-summary.md` hoàn chỉnh với số liệu thực đo.
