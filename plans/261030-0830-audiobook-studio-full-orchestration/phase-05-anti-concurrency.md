# Phase 05: Điều phối chống chồng chéo tài nguyên ONNX (Anti-concurrency)

Status: ⬜ Pending
Dependencies: Phase 02, Phase 04

## Objective
Xây dựng cơ chế chống chồng chéo tác vụ (Concurrency Control / Resource Coordinator) giữa Reader TTS (Foreground) và Audiobook Studio Batch Export (Background Service), đảm bảo không bao giờ xảy ra tình trạng xung đột tài nguyên ONNX Runtime, OOM hoặc gián đoạn giọng đọc.

## Requirements
### Functional
1. **Nguyên tắc Ưu tiên Vàng (Golden Priority Rule):**
   - **Reader TTS (Đọc to tương tác trực tiếp của người dùng) LUÔN CÓ ƯU TIÊN TUYỆT ĐỐI (Priority #1).**
   - **Audiobook Studio Export (Tác vụ xuất nền) có ưu tiên thứ cấp (Priority #2).**
2. **Cơ chế Điều phối Tự động:**
   - Xây dựng `TtsResourceCoordinator` quản lý trạng thái tài nguyên ONNX:
     - Khi `LocalTtsReadAloudService` kích hoạt: Đăng ký `ACQUIRE_FOREGROUND`.
     - Nếu `AudiobookExportCoordinator` đang chạy ngầm: Tự động chuyển sang trạng thái `PAUSED_BY_READER`, giải phóng CPU/JNI lock và dừng việc gọi model ONNX.
     - Trên giao diện Studio, thanh tiến độ hiển thị: `Tạm dừng: Nhường tài nguyên cho Đọc to tại Reader`.
     - Khi người dùng bấm dừng đọc to ở Reader: `LocalTtsReadAloudService` báo `RELEASE_FOREGROUND`.
     - `AudiobookExportCoordinator` tự động tiếp tục (`RESUME`) tiến trình xuất nền tại đúng đoạn/chương đang dở dang.
3. **Chống trùng lặp tác vụ (Deduplication Lock):**
   - Không cho phép mở 2 tác vụ xuất nền cùng lúc cho cùng một cuốn sách hoặc cùng một chương.
   - Tránh việc tái khởi tạo nhiều instance của ONNX Engine cùng lúc gây tràn heap bộ nhớ RAM.

### Non-Functional
- Thao tác khóa/mở khóa tài nguyên sử dụng Kotlin `Mutex` và `StateFlow`, phi chặn luồng chính (non-blocking).

## Implementation Steps
1. [ ] Tạo `TtsResourceCoordinator.kt` tại `io.legado.app.model.tts`:
   - Quản lý trạng thái: `IDLE`, `READER_ACTIVE`, `STUDIO_EXPORT_ACTIVE`.
   - Cung cấp phương thức: `requestReaderPriority()`, `releaseReaderPriority()`, `shouldStudioPause()`.
2. [ ] Tích hợp vào `AudiobookExportCoordinator.kt`:
   - Trong vòng lặp tổng hợp từng câu/chương, kiểm tra `TtsResourceCoordinator.shouldStudioPause()`.
   - Nếu cần tạm dừng, suspend coroutine đợi tín hiệu resume từ Reader.
3. [ ] Tích hợp vào `LocalTtsReadAloudService.kt`:
   - Khi `play()` được gọi: thông báo `requestReaderPriority()`.
   - Khi `stop()` / `onDestroy()` / `pause()` được gọi: thông báo `releaseReaderPriority()`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/model/tts/TtsResourceCoordinator.kt`
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookExportCoordinator.kt`
- `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt`

## Test Criteria
- Đang xuất sách nói ngầm ở Studio -> Mở truyện bấm Đọc to -> Studio tự động tạm dừng, giọng đọc Reader mượt mà không khựng -> Tắt đọc to -> Studio tự động chạy tiếp.
