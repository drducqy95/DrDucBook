# Phase 04: Tích hợp Reader TTS & Tự động dùng/ghi đè file sách nói

Status: ⬜ Pending
Dependencies: Phase 03

## Objective
Kiểm tra và hoàn thiện tích hợp liền mạch giữa Reader TTS (`LocalTtsReadAloudService`) và Thư viện sách nói (`AudiobookStorage`): Tự động phát từ file sách nói có sẵn khi mở Reader TTS; tự động tổng hợp file mới khi đổi giọng đọc; tự động tạo file cache sách nói khi nghe đọc to.

## Requirements
### Functional
1. **Tự động dùng file sách nói có sẵn:**
   - Trong `LocalTtsReadAloudService`: Khi người dùng bật tính năng đọc to ở Reader:
   - Kiểm tra `AudiobookStorage.getValidChapterAudioFile(sessionBookName, sessionChapterIndex, modelId, voiceId)`.
   - Nếu file tồn tại và khớp giọng đang chọn:
     - Nạp trực tiếp file MP3 vào ExoPlayer (`MediaItem.fromUri(Uri.fromFile(cachedFile))`).
     - Phát ngay lập tức mà không cần gọi ONNX Runtime từng câu, giúp tiết kiệm pin, CPU và không bị giật lag!
2. **Tự động tổng hợp file mới khi user đổi giọng ở Reader TTS:**
   - Nếu người dùng chuyển sang giọng đọc khác trong menu TTS của Reader:
     - `getValidChapterAudioFile` trả về `null` do lệch `voiceId`.
     - Service tự động đọc to bằng giọng mới, đồng thời chạy coroutine nền thu thập/tổng hợp để gọi `autoCacheCompletedChapter`.
     - Khi hoàn tất chương: tự động lưu file MP3 mới mang giọng mới và ghi đè file cũ trong `AudiobookStorage`.
3. **Tự động tổng hợp sách nói khi bật TTS đọc to ở Reader:**
   - Đảm bảo khi người dùng nghe đọc to, các đoạn âm thanh đã phát được cache đầy đủ và tự động đóng gói thành file sách nói chuẩn chỉnh (MP3 + Metadata) đưa vào Thư viện sách nói mà người dùng không cần xuất thủ công.

### Non-Functional
- Giữ vững tính liên tục của trải nghiệm đọc: Seek vị trí mượt mà, thông báo thanh notification phản ánh đúng tiêu đề và trạng thái.

## Implementation Steps
1. [ ] Cập nhật `LocalTtsReadAloudService.kt`:
   - Hoàn thiện nhánh phát file cache có sẵn: hỗ trợ seek offset khi người dùng bắt đầu nghe từ đoạn giữa chương.
   - Củng cố cơ chế `autoCacheCompletedChapter`: đảm bảo ghi đè khi đổi giọng đọc và cập nhật manifest chính xác.
   - Thêm logging chẩn đoán chi tiết với tag `ReaderTtsAudiobookBridge`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt`

## Test Criteria
- Mở Reader truyện "Ta Dựa Vào Học Tập Chứng Trường Sinh" ở Chương 1 -> Bật Đọc to -> Hệ thống phát trực tiếp file MP3 đã có từ Studio.
- Đổi giọng đọc khác trong TTS -> Hệ thống tổng hợp giọng mới và ghi đè file sách nói mới sau khi đọc xong chương.
