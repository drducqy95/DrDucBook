# Phase 07: Kiểm thử toàn diện & Xác minh trên thiết bị thật Huawei Nova 11

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04, Phase 05, Phase 06

## Objective
Kiểm thử toàn diện tất cả các tính năng trên thiết bị thật Huawei Nova 11 (`2FK0224429001286`, Android 12 / EMUI), đảm bảo tính ổn định, hiệu năng và không phát sinh lỗi ngoại lệ hay xung đột hệ thống.

## Requirements
### Test Scenarios
1. **Kiểm tra Mục lục toàn bộ:**
   - Mở Studio -> Tab Thư viện sách nói -> Nhấn vào truyện.
   - Kiểm tra hiển thị đầy đủ danh sách chương từ DB, phân định rõ chương đã có file (xanh) và chưa có file (xám).
   - Kiểm tra bộ lọc Tất cả / Đã có / Chưa có hoạt động chính xác.
2. **Kiểm tra Tự động tải cache & Tự động dịch:**
   - Chọn một chương chưa tải về từ nguồn web và chưa dịch.
   - Nhấn Tạo sách nói -> Xác nhận hệ thống tự động tải text từ web -> tự động dịch sang tiếng Việt (AI / QT) -> tổng hợp TTS và lưu file MP3.
3. **Kiểm tra Smart Skip & Tạo lại giọng khác:**
   - Bấm tạo lại chương đã có với cùng giọng đọc -> Hệ thống Smart Skip trong 1ms.
   - Đổi cấu hình sang giọng đọc khác và bấm Tạo lại -> Hệ thống tổng hợp giọng mới, xóa file cũ và ghi đè file mới.
4. **Kiểm tra Tích hợp Reader TTS & Ghi đè:**
   - Mở truyện trong Reader ở chương đã có file sách nói -> Bấm Đọc to -> Hệ thống phát trực tiếp file MP3, không tốn tài nguyên ONNX.
   - Chuyển sang giọng khác trong Reader TTS -> Hệ thống tổng hợp giọng mới và tự động ghi đè file sách nói khi kết thúc chương.
5. **Kiểm tra Chống chồng chéo tác vụ (Anti-concurrency):**
   - Đang xuất sách nói nền ở Studio -> Mở Reader bấm Đọc to -> Studio tự động tạm dừng nhường tài nguyên -> Tắt Đọc to -> Studio tự động tiếp tục xuất nền mượt mà.
6. **Kiểm tra Xuất file SAF:**
   - Thử xuất riêng 1 file ra Download.
   - Thử chia sẻ qua Zalo/Telegram.
   - Thử xuất toàn bộ truyện ra thư mục ngoài.

## Implementation Steps
1. [ ] Chạy unit tests: `.\gradlew.bat testAppDebugUnitTest`.
2. [ ] Biên dịch Kotlin: `.\gradlew.bat :app:compileAppDebugKotlin`.
3. [ ] Đóng gói APK Debug: `.\gradlew.bat assembleAppDebug`.
4. [ ] Cài đặt lên thiết bị thật: `adb -s 2FK0224429001286 install -r app/build/outputs/apk/app/debug/app-app-arm64-v8a-debug.apk`.
5. [ ] Thực hiện các kịch bản kiểm thử trên thiết bị thật, trích xuất logcat kiểm tra.

## Files to Create/Modify
- Test files & Verification report
