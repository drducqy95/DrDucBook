# Plan: Fix Voice Cloning In-App Recording, Real ONNX Extraction, Audiobook Export Online Fetching, and Studio UI Full List

Created: 2026-10-24T09:20:00+07:00
Status: 🟡 In Progress (Awaiting User Plan Approval)
Milestone: P128

## 1. Overview
Khắc phục triệt để 3 vấn đề người dùng phản ánh trong hệ sinh thái TTS & Studio Sách Nói:
1. **Tạo giọng AI (Voice Cloning)**:
   - Thiếu phần thu âm micro trực tiếp: Tích hợp Audio Recorder trong dialog với đếm thời gian (3-10 giây), visualizer, nghe lại trước khi clone và xin quyền `RECORD_AUDIO`.
   - Giọng clone chưa dùng mô hình thật: Thay thế bộ sinh số ngẫu nhiên giả lập trong `VieNeuVoiceCloner` bằng việc chạy suy luận qua ONNX Runtime với `speaker_encoder.onnx` để trích xuất 192-d speaker embedding thật và đồng bộ `voices_v3_nano.json`.
2. **Tạo sách nói không hoạt động sau khi chọn**:
   - Với các truyện mạng chưa tải offline, `BookHelp.getContent(book, ch)` trả về `null` khiến coordinator bỏ qua tất cả các chương trong vài mili-giây. Cần tự động tải nội dung trực tuyến qua `WebBook.getContentAwait(bookSource, book, ch, needSave = true)`.
   - `AudiobookExportService` gọi `startService` thay vì `startForegroundService` và chưa gọi `startForeground()` theo yêu cầu của Android 14.
   - Thiếu phản hồi thị giác: Tự động chuyển tab về Thư viện và hiển thị Live Progress Card có nút Hủy.
3. **Danh sách truyện và Model TTS bị thiếu**:
   - Loại bỏ `LazyColumn` lồng `LazyColumn` cao 160.dp làm tê liệt gesture cuộn danh sách truyện; thêm thanh tìm kiếm truyện và dialog/sheet chọn truyện chi tiết.
   - Cho phép `Row` chọn Model TTS cuộn ngang `horizontalScroll` để không bị cắt cụt.
   - Bỏ giới hạn `take(6)` ở danh sách giọng để hiển thị đầy đủ 100% các giọng (0..10+) và các giọng clone.

## 2. Tech Stack & Modules Affected
- **UI (Compose MVI)**: `VoiceCloningDialog.kt`, `AudiobookStudioScreen.kt`, `AudiobookStudioViewModel.kt`
- **Engine TTS / ONNX**: `VieNeuVoiceCloner.kt`, `VieNeuNanoOnnxEngine.kt`, `LocalTtsModelRegistry.kt`
- **Audiobook Coordinator & Service**: `AudiobookExportCoordinator.kt`, `AudiobookExportService.kt`
- **Platform**: Android API 26-34, AudioRecord / MediaRecorder, ForegroundServiceType `dataSync`

## 3. Phases Breakdown

| Phase | Name | Status | Progress |
|---|---|---|---|
| 01 | In-App Audio Recording & Real ONNX Voice Cloning | ⬜ Pending | 0% |
| 02 | Audiobook Export Engine Online Fetching & Foreground Service | ⬜ Pending | 0% |
| 03 | Studio UI Overhaul: Searchable Bookshelf & Full TTS Models / Voices | ⬜ Pending | 0% |
| 04 | End-to-End Verification on LDPlayer Emulator | ⬜ Pending | 0% |
| 05 | Completion Report & Progress Vector Sync | ⬜ Pending | 0% |

## 4. Verification Criteria
- [ ] Bấm tạo giọng AI có lựa chọn thu âm micro 3-10 giây, có timer đếm ngược, nút dừng và nút nghe thử.
- [ ] Quá trình clone chạy trích xuất speaker embedding thật qua `speaker_encoder.onnx`, ghi nhận giọng mới trong danh sách giọng VieNeu Nano.
- [ ] Chọn truyện mạng chưa tải offline -> Bấm xuất sách nói -> Service chạy foreground trên Android 14, tự động tải nội dung chương online, tổng hợp TTS và lưu file MP3/M4A.
- [ ] Danh sách truyện hiển thị đầy đủ không bị giới hạn 160.dp, cuộn mượt mà và tìm kiếm được theo tên sách.
- [ ] Danh sách model TTS cuộn ngang đầy đủ; danh sách giọng hiển thị tất cả các giọng không bị cắt ở giọng thứ 6.
