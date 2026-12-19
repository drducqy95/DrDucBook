# Phase 01: Khóa Bảo Mật, Vệ Sinh Repo & Chuẩn Hóa Build/CI

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** Không (Phase mở đầu — Khóa toàn bộ rủi ro P0 bảo mật & thiết lập cổng CI sạch trước khi can thiệp sâu mã nguồn)
- **Mức độ rủi ro:** Thấp

## 1. Mục Tiêu (Objective)
1. Triệt tiêu hoàn toàn nguy cơ rò rỉ token/API key trong APK phát hành công khai, khóa cờ `temporaryAuthBypass` ở môi trường Production và vá toàn bộ lỗ hổng xác thực/CSWSH/Brute-force trên máy chủ nội bộ `KtorServer`.
2. Bổ sung đầy đủ quy tắc bảo vệ R8/ProGuard (`@Keep`) cho mọi cầu JNI và loại trừ dữ liệu nhạy cảm khỏi Android Auto Backup.
3. Dọn sạch 357 file tạm/dump/file nhạy cảm ở thư mục gốc, đồng bộ chuẩn xác hệ thống file trạng thái Trinity + `AGENTS.md`, mở khóa tốc độ build đa luồng Gradle và khôi phục cổng chặn Unit Test trên GitHub Actions CI.

## 2. Danh Mục Yêu Cầu & Bước Triển Khai (Implementation Steps)

### A. Bảo Mật Bí Mật, Quyền Tài Khoản & Ktor WebService
1. [ ] **Gỡ bỏ Private Secrets khỏi `BuildConfig` & CI Workflows:**
   - Xóa việc đọc và nhúng `HF_DATASET_TOKEN`, `GOOGLE_DRIVE_API_KEY`, `GOOGLE_TRANSLATE_WEB_KEYS` vào `BuildConfig` trong `app/build.gradle.kts` (chỉ giữ các cấu hình định danh public hợp lệ như `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`, OAuth Client IDs, `DRDUC_UPDATE_REPOSITORY`).
   - Chuyển việc lưu trữ `hfDatasetToken` của người dùng từ plaintext `SharedPreferences` (`AppConfig.kt:931-939`) sang kho mã hóa `AndroidAiSecretStore`.
   - Gỡ bỏ các biến môi trường inject secret tương ứng và ngừng đính kèm `artifacts/mapping.txt` công khai trong `.github/workflows/auto-release.yml` & `.github/workflows/build-apk-for-user.yml` (lưu `mapping.txt` dưới dạng GitHub Actions private artifact thay vì public Release asset).
2. [ ] **Khóa cứng `temporaryAuthBypass` theo `BuildConfig.DEBUG`:**
   - Sửa `AppConfig.temporaryAuthBypass` (`AppConfig.kt:919-923`): khi `!BuildConfig.DEBUG` luôn trả về `false` (và mặc định trong Debug cũng chỉ bật khi cấu hình rõ ràng), đảm bảo `AccountAccessModels.kt` và `AccountEntitlementUseCase.kt` thực thi đúng phân quyền trên bản Release.
3. [ ] **Gia cố bảo mật toàn diện cho `KtorServer` (`WebService`):**
   - Trong `KtorServer.kt` (`requireWebSocketAccess`, dòng `1069-1078`): bắt buộc kiểm tra `call.requireSameOrigin()` + phiên xác thực Pairing hợp lệ trên mọi endpoint WebSocket (`/bookSourceDebug`, `/rssSourceDebug`, `/searchBook`).
   - Bật bắt buộc xác thực Pairing session cho cả truy cập qua mạng LAN (`0.0.0.0`) lẫn Cloudflare Tunnel (`WebServiceModels.kt:896, 971`), không cho phép request thiếu `Origin` vượt rào khi chưa có session token.
   - Thay thế cấu hình CORS `anyHost(); allowCredentials = true` (`KtorServer.kt:110-125`) bằng danh sách kiểm tra Origin chặt chẽ khớp với host của `WebService`.
   - Bổ sung bộ giới hạn tốc độ & khóa tạm thời (Rate-limit / Exponential backoff & hủy mã sau 5 lần nhập sai) cho API ghép đôi 6 chữ số `POST /api/v2/session` (`KtorServer.kt:637-669`).
4. [ ] **Khóa R8 JNI `@Keep`, Auto-Backup Rules & Deep-Link Confirmation:**
   - Gắn `@Keep` và khai báo tường minh trong `app/proguard-rules.pro` cho `com.paddle.ocr.PaddleOcrNative`, `com.reader.speech.SpeechRecognizerNative`, và `io.legado.app.model.tts.SeaG2PNative` (đồng thời cập nhật `modules/vieneu-tts/consumer-rules.pro`).
   - Xóa nhánh fallback lưu khóa riêng dạng chuỗi rõ `"b64:"` khi KeyStore lỗi trong `ServiceAccountCredentialStore.kt:66-69` (báo lỗi rõ ràng thay vì âm thầm hạ cấp bảo mật).
   - Bổ sung `android:dataExtractionRules` & `android:fullBackupContent` trong `AndroidManifest.xml` để loại trừ các file chứa kho khóa/phiên đăng nhập khỏi sao lưu đám mây.
   - Bổ sung hộp thoại xác nhận người dùng trước khi tải và áp dụng `readConfig` từ deep-link bên ngoài trong `OnLineImportActivity.kt:89-91`.

### B. Vệ Sinh Workspace, Đồng Bộ Tài Liệu & Mở Khóa Build/CI
5. [ ] **Dọn dẹp 357 file rác ở thư mục gốc & Cô lập file nhạy cảm cục bộ:**
   - Di chuyển các script chẩn đoán còn giá trị tham khảo vào `scratch/legacy-diagnostics/` (gitignored), xóa các file ảnh chụp màn hình tạm (`screen_*.png`, `uidump*.xml`, `temp_*`, `*.wav`, `adb_log_dump.txt`) khỏi root.
   - Kiểm tra và dọn bỏ các bản dump nhạy cảm cục bộ (`.brain/deepseek_credentials_dump.json`, `.brain/webview_cookies.db`, di dời `.github/workflows/legado.jks` ra ngoài thư mục `.github/workflows/`), rút gọn `.gitignore` theo thư mục chuẩn thay vì 70+ dòng liệt kê tên file lẻ.
6. [ ] **Đồng bộ hóa Tài liệu Kiến trúc & Trinity State:**
   - Cập nhật `legado-with-MD3-main.json` (`applicationId` = `com.drducbook.app`, Room schema version hiện hành, danh sách modules) và `AGENTS.md` (cập nhật đúng kiến trúc Navigation 3 của `ReadBookRouteScreen`, số lượng modules/DAOs/UseCases thực tế, cấu hình Gradle).
7. [ ] **Tối ưu cấu hình `gradle.properties`:**
   - Gỡ bỏ nút thắt `org.gradle.workers.max=1` (`gradle.properties:13`), bật `org.gradle.parallel=true`, nâng `org.gradle.jvmargs=-Xmx6144m` (hoặc `8192m`), xóa dòng khai báo trùng `org.gradle.unsafe.configuration-cache=false`.
8. [ ] **Chuẩn hóa GitHub Actions CI & Cổng Chặn Chất Lượng:**
   - Xóa `continue-on-error: true` khỏi bước `Run Unit Tests` trong `.github/workflows/auto-release.yml:300-306` và bổ sung chạy Unit Test cho `build-apk-for-user.yml`.
   - Thêm bước quét secret tự động trên Linux CI (chuyển hóa logic `scripts/security/scan-secrets.ps1` sang script Python/Bash đa nền tảng chạy trên mọi PR/Release).
   - Sửa lỗi nối chuỗi mật khẩu keystore không escape vào `gradle.properties` trong `auto-release.yml:277-282` (truyền qua biến môi trường an toàn).
   - Vô hiệu hóa hoặc xóa 2 workflow upstream lỗi thời (`.github/workflows/autoupdatefork.yml` và `.github/workflows/web.yml` trỏ nhầm `HapeLee/legado-with-MD3`).

## 3. Danh Sách File Tạo Mới / Chỉnh Sửa
- `app/build.gradle.kts`
- `app/proguard-rules.pro`, `modules/vieneu-tts/consumer-rules.pro`
- `app/src/main/AndroidManifest.xml`, `app/src/main/res/xml/{backup_rules.xml, data_extraction_rules.xml}`
- `app/src/main/java/io/legado/app/help/config/AppConfig.kt`
- `app/src/main/java/io/legado/app/help/crypto/ServiceAccountCredentialStore.kt`
- `app/src/main/java/io/legado/app/ui/association/OnLineImportActivity.kt`
- `app/src/main/java/io/legado/app/web/{KtorServer.kt, WebServiceModels.kt}`
- `app/src/main/java/com/paddle/ocr/PaddleOcrNative.kt`, `app/src/main/java/com/reader/speech/SpeechRecognizerNative.kt`, `app/src/main/java/io/legado/app/model/tts/SeaG2PNative.kt`
- `gradle.properties`, `.gitignore`, `AGENTS.md`, `legado-with-MD3-main.json`
- `.github/workflows/{auto-release.yml, build-apk-for-user.yml}` (và xóa `autoupdatefork.yml`, `web.yml`)
- `scripts/security/scan-secrets.py` & `app/src/test/java/io/legado/app/web/KtorServerSecurityTest.kt`

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `.\gradlew.bat :app:compileAppDebugKotlin` biên dịch sạch 0 lỗi.
- [ ] `KtorServerSecurityTest` xác nhận: (1) kết nối WebSocket khác `Origin` hoặc chưa Pairing bị từ chối `401/403`; (2) request LAN không có Pairing token bị từ chối; (3) nhập sai mã Pairing 6 số quá 5 lần tự động khóa/hủy challenge.
- [ ] Kiểm tra bytecode/BuildConfig xác nhận không còn trường `HF_DATASET_TOKEN`, `GOOGLE_DRIVE_API_KEY`, `GOOGLE_TRANSLATE_WEB_KEYS` và `temporaryAuthBypass` trả về `false` khi `!BuildConfig.DEBUG`.
- [ ] `python scripts/security/scan-secrets.py` chạy xanh 100%; thư mục gốc dự án chỉ còn các file cấu hình chuẩn.

---
Next Phase: [Phase 02: Chuẩn Hóa 64-Bit ABI, 16KB Page Size & Đóng Gói Native](phase-02-64bit-abi-16kb-page-size-and-native-packaging.md)
