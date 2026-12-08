# Phase 04: End-to-End Verification on LDPlayer Emulator

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03

## Objective
Biên dịch dự án, cài đặt lên giả lập LDPlayer (`emulator-5554`), kiểm tra thực tế cả 3 tính năng đã sửa lỗi.

## Implementation Steps
1. Biên dịch mã nguồn Kotlin:
   `.\gradlew.bat :app:compileAppDebugKotlin`
2. Đóng gói APK Debug:
   `.\gradlew.bat assembleAppDebug`
3. Cài đặt APK lên LDPlayer:
   `adb install -r app/build/outputs/apk/app/debug/app-app-x86_64-debug.apk` (hoặc universal apk tương thích x86_64).
4. Kiểm thử chức năng 1: Tạo giọng AI
   - Mở Studio Sách Nói -> Bấm icon Tạo giọng AI.
   - Kiểm tra dialog có nút thu âm micro và đồng hồ bấm giờ.
   - Cấp quyền Micro, thu âm 5 giây, nghe lại âm thanh mẫu.
   - Bấm tạo giọng -> Kiểm tra sinh embedding ONNX thành công và hiển thị giọng mới.
5. Kiểm thử chức năng 2: Xuất sách nói từ truyện online
   - Chọn một truyện mạng trong giá sách.
   - Chọn giọng vừa tạo hoặc giọng VieNeu Nano.
   - Bấm "Bắt đầu xuất sách nói".
   - Kiểm tra tab tự chuyển về Thư viện, thanh tiến trình hiển thị rõ ràng, Service chạy foreground với notification.
   - Kiểm tra file âm thanh được tạo trong thư mục sách nói.
6. Kiểm thử chức năng 3: Danh sách truyện & Model TTS
   - Kiểm tra danh sách truyện cuộn mượt mà, tìm kiếm truyện hoạt động.
   - Kiểm tra hàng Model TTS cuộn ngang đầy đủ.
   - Kiểm tra danh sách giọng đọc hiển thị tất cả các giọng, không bị cắt cụt ở giọng 6.

## Test Criteria
- [ ] Không có lỗi biên dịch Gradle.
- [ ] Ứng dụng chạy mượt trên LDPlayer.
- [ ] Cả 3 lỗi được khắc phục 100%.
