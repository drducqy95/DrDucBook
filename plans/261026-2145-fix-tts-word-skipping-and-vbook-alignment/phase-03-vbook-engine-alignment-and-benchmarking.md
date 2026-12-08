# Phase 3: Vbook Alignment & Kiểm Thử Toàn Diện

## 1. Mục Tiêu
Đối chiếu và tích hợp các ưu điểm về tốc độ và kiến trúc của Vbook:
1. Đồng bộ kho từ vựng và xử lý tiền xử lý 2 tầng tối ưu.
2. Kiểm thử Unit Test 100% pass cho cả `TtsWordProcessorTest` và `VieNeuPhonemizerTest`.
3. Kiểm thử thực tế trên LDPlayer `emulator-5554` với tác phẩm thực tế (Chương 4 truyện *Quái Vật Đồ Giám*).
4. Giám sát logcat xác nhận:
   - 0 lần ngắt ngang đoạn đang đọc.
   - 0 lần nhảy cóc đoạn.
   - Highlight chữ bám sát 100% âm thanh phát ra.
   - 0 native crash `SIGSEGV`.

## 2. Quy Trình Release & Báo Cáo
- Biên dịch APK Debug & Release.
- Cài đặt lên thiết bị `emulator-5554`.
- Chụp ảnh màn hình kiểm chứng reading live.
- Upload Google Drive qua Rclone controller.
- Gửi Release Card lên Telegram topic MyApps (@Drduc_bot).
- Cập nhật `project_progress.json` đánh dấu Milestone hoàn thành.
