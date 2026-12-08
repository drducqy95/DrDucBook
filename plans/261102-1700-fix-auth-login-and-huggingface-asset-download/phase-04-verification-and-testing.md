# Phase 04: Unit Tests, Build & Xác Minh Trực Tiếp Trên Emulator

Status: ⬜ PENDING
Dependencies: Phase 01, Phase 02, Phase 03

## Objective
Kiểm thử tự động và xác minh thực tế trên Android Emulator `emulator-5554`.

## Implementation Steps
1. [ ] Viết unit test cho:
   - `HuggingFaceAssetDownloaderTest` (Kiểm tra request header có `Authorization: Bearer <token>`).
   - `GoogleCredentialBridgeTest` (Kiểm tra timeout handling và browser URL generation).
2. [ ] Biên dịch `compileAppDebugKotlin`.
3. [ ] Cài đặt APK Debug mới lên `emulator-5554` bằng `adb install -r`.
4. [ ] Khởi chạy và kiểm tra:
   - Tải gói `dict_qt2025` thành công 100%.
   - Mở màn hình Tài khoản, kiểm tra chức năng đăng nhập.
5. [ ] Cập nhật `project_progress.json` đánh dấu hoàn thành Milestone P159.

## Test Criteria
- Toàn bộ unit tests pass.
- Logcat không còn lỗi `HTTP 401 khi tải gói dict_qt2025`.
