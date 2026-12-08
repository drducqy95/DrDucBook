# Phase 05: Đóng Gói Debug APK & Kiểm Thử Thực Chiến LDPlayer

## 1. Mục tiêu
- Đóng gói duy nhất bản **Debug APK** theo yêu cầu của User: *"sau khi hoàn tất chỉ đóng gói debug, vẫn còn tiếp tục nâng cấp"*.
- Cài đặt lên máy ảo LDPlayer `emulator-5554` và chạy kiểm thử đọc liên tục qua Chương 1 và Chương 2.

## 2. Các bước thực hiện
1. Biên dịch và đóng gói Debug APK:
   `.\gradlew.bat :app:assembleAppDebug`
2. Cài đặt APK:
   `adb install -r app\build\outputs\apk\app\debug\app-app-x86_64-debug.apk`
3. Khởi chạy ứng dụng và bật phát TTS qua giao diện đọc sách.
4. Giám sát logcat tiến trình TTS:
   `adb logcat -d --pid=<PID>`
   Xác nhận:
   - 0% mất chữ khi khởi động đoạn.
   - 0% khựng giật vi mô giữa các vế ngắn.
   - 0ms độ trễ chuyển đoạn từ Tiêu đề sang Nội dung và giữa các đoạn thông thường (`reason=1 AUTO`).
5. Cập nhật `project_progress.json` sang `DONE` và ghi vào `all_global_errors.jsonl`.
