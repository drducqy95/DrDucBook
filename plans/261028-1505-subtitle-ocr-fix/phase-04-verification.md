# Phase 04: End-to-End Verification on Device

Status: ⬜ Pending
Dependencies: Phase 03

## Objective
Kiểm thử toàn diện trên máy ảo Android (LDPlayer `emulator-5554`), đo đạc độ chính xác và độ khớp timeline của phụ đề tiếng Việt khi phát video thực tế.

## Implementation Steps
1. Xóa cache phụ đề cũ trong `/data/user/0/com.drducbook.app.debug/cache/vbook_subtitles/`.
2. Biên dịch Kotlin và đóng gói Debug APK:
   `.\gradlew.bat :app:compileAppDebugKotlin`
   `.\gradlew.bat assembleAppDebug`
3. Cài đặt APK vào emulator:
   `adb -s emulator-5554 install -r app\build\outputs\apk\app\debug\app-app-x86_64-debug.apk`
4. Khởi chạy app và mở video Hồng Quả (Tập 1 hoặc Tập 2).
5. Bấm tạo phụ đề, quan sát tiến trình quét OCR và dịch thuật.
6. Xác nhận phụ đề xuất hiện trên video, khớp chính xác thời gian và lời thoại của diễn viên.
7. Cập nhật `all_global_errors.jsonl` và `project_progress.json`.
