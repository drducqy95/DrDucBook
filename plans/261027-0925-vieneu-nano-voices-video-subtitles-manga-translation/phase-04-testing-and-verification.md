# Phase 04: Kiểm Thử Toàn Diện, Đo Đạc Hiệu Năng & Đóng Gói Debug APK

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03

## Objective
Chạy toàn bộ bộ kiểm thử tự động (Unit Tests), thực hiện kiểm thử thực tế trực tiếp trên máy ảo LDPlayer `emulator-5554`, đo đạc tính ổn định và đóng gói bản dựng Debug APK (`assembleAppDebug`) theo đúng quy định.

## Requirements

### Functional
- [ ] Chạy toàn bộ Unit Tests liên quan đến:
  - VieNeu Nano 25 voice presets & Sea-G2P pronunciation.
  - Video Subtitle parser & translation synchronization.
  - Manga OCR bounding box clustering & typesetting.
- [ ] Kiểm thử thực chiến trên LDPlayer `emulator-5554`:
  - Mở sách truyện chữ, chọn lần lượt các giọng mới của VieNeu Nano $\to$ đọc mượt mà, không nuốt chữ, âm điệu tự nhiên.
  - Mở video (Hongguo hoặc video local/web) $\to$ kiểm tra hiển thị phụ đề dịch tiếng Việt và chỉnh delay offset.
  - Mở truyện tranh manga $\to$ kiểm tra tính năng dịch đè bóng thoại tiếng Việt.
- [ ] Đóng gói Debug APK duy nhất (`assembleAppDebug`) để tiếp tục các bước nâng cấp tiếp theo.

### Non-Functional
- [ ] Tỷ lệ test case pass: 100%.
- [ ] Không có crash SIGSEGV, rò rỉ bộ nhớ hoặc đơ ứng dụng trong quá trình kiểm thử liên tục.

## Implementation Steps
1. [ ] Chạy lệnh kiểm thử JVM: `.\gradlew.bat test`.
2. [ ] Biên dịch bản dựng kiểm thử: `.\gradlew.bat assembleAppDebug`.
3. [ ] Cài đặt gói `app-debug.apk` lên LDPlayer `emulator-5554` qua ADB.
4. [ ] Khởi chạy và kiểm thử thực tế 3 tính năng trọng tâm: TTS 25 giọng, Phụ đề video, Dịch truyện tranh.
5. [ ] Cập nhật `project_progress.json`, lưu bộ nhớ Trinity (`/save-brain`) và báo cáo người dùng.

## Files to Create/Modify
- `project_progress.json` - Đánh dấu hoàn thành các task của Milestone P139.
- `reports/report_p139_completion.md` - Báo cáo tổng kết chi tiết kèm hình ảnh/bằng chứng kiểm thử.

## Test Criteria
- [ ] Bản dựng debug APK biên dịch thành công 0 lỗi.
- [ ] LDPlayer chạy mượt mà cả 3 tính năng mới.
- [ ] Không có lỗi mới phát sinh trong `all_global_errors.jsonl`.
