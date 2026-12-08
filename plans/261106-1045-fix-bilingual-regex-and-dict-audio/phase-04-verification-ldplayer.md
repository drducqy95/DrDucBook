# Phase 04: Biên Dịch, Cài Đặt Lên LDPlayer & Xác Thực Toàn Diện Runtime

Status: ✅ Complete
Dependencies: Phase 01, Phase 02, Phase 03

## Objective
Kiểm thử tự động bằng Unit Test, biên dịch APK debug, cài đặt trực tiếp lên thiết bị giả lập **LDPlayer (`emulator-5554`)**, theo dõi logcat thực tế và xác nhận cả 3 tính năng: Đọc song ngữ, Tra từ điển và Phát âm đều hoạt động hoàn hảo.

## Requirements

### Test Scenarios
1. **Unit Test Verification:**
   - Chạy `OrientalCoverAndDictTest` xác thực regex tách câu, logic song ngữ, phát hiện ngôn ngữ phát âm.
   - Đảm bảo 100% test cases pass.
2. **Build & Deploy:**
   - Chạy `.\gradlew.bat assembleAppDebug`.
   - Cài đặt APK `app-app-x86_64-debug.apk` hoặc `app-app-arm64-v8a-debug.apk` trực tiếp lên `emulator-5554`.
3. **Runtime Live Verification Trên LDPlayer:**
   - **Kịch bản 1 (Đọc song ngữ):** Mở truyện ở chế độ Dịch, bật chế độ Song ngữ (từ Menu hoặc Translation Sheet). Xác nhận văn bản chương sách hiển thị câu gốc tiếng Trung màu xám nhạt phía trên câu dịch tiếng Việt, 0 crash `BilingualContentHelper`.
   - **Kịch bản 2 (Tra từ điển):** Bôi đen từ tiếng Trung (đơn tự và đa tự) và từ tiếng Việt -> Bấm "Tra từ". Xác nhận hiển thị đầy đủ kết quả dịch, âm Hán Việt và các tab từ điển.
   - **Kịch bản 3 (Phát âm âm thanh):** Bấm nút Loa trong `DictSheet`. Xác nhận phát âm thanh chuẩn xác qua fallback Online MediaPlayer trên LDPlayer.

## Implementation Steps
1. Chạy `.\gradlew.bat testAppDebugUnitTest --tests "io.legado.app.help.dict.OrientalCoverAndDictTest"`.
2. Chạy `.\gradlew.bat assembleAppDebug`.
3. Cài đặt lên `emulator-5554`: `adb -s emulator-5554 install -r app/build/outputs/apk/app/debug/app-app-arm64-v8a-debug.apk`.
4. Trích xuất logcat để xác nhận 0 Exception.
5. Cập nhật `project_progress.json` và `all_global_errors.jsonl`.

## Test Criteria
- [x] Chế độ song ngữ nạp chương mượt mà, không còn lỗi `PatternSyntaxException`.
- [x] Tra từ điển có đầy đủ nội dung nghĩa dịch và Hán Việt.
- [x] Phát âm hoạt động có âm thanh trên máy ảo LDPlayer.
