# Phase 03: Transition & Chapter Continuity Engine (Khắc Phục Kẹt Chuyển Đoạn & Kẹt Chuyển Chương)

Status: ✅ Completed
Dependencies: Phase 02

## Objective
Khắc phục dứt điểm 2 lỗi phổ biến gây đứt gãy mạch nghe truyện:
1. **Lỗi kẹt khi chuyển đoạn (Paragraph Transition Deadlock)**: Giọng đọc ngưng bặt giữa chừng khi kết thúc một đoạn, người dùng phải bấm Pause rồi Play lại mới chạy tiếp.
2. **Lỗi kẹt khi chuyển chương (Chapter Transition Drop)**: Đọc đến hết chương thì dừng hẳn hoặc báo lỗi "Chương hiện tại chưa sẵn sàng để đọc" thay vì tự động chuyển tiếp sang chương mới.

## Root Cause Analysis
1. **Lỗi kẹt chuyển đoạn**:
   - Trong `TTSReadAloudService`: Callback `UtteranceProgressListener.onDone` bị một số TTS Engine hệ thống (hoặc ROM tùy biến) nuốt chửng khi gặp đoạn chỉ có dấu câu hoặc emoji.
   - Trong `HttpReadAloudService`: Khi fetch chunk âm thanh bị timeout hoặc trả về stream rỗng, Coroutine bị treo mà không phát sinh lỗi hoặc không kích hoạt sự kiện tiếp tục.
   - Trong `LocalTtsReadAloudService`: Đệ quy gọi `advanceAndPlay` gặp lỗi ONNX suy luận đột xuất mà không có `try-catch-finally` giải phóng khóa trạng thái.
2. **Lỗi kẹt chuyển chương**:
   - Khi hết chương, service gọi `ReadBook.moveToNextChapter(true)`. Nếu mạng chậm hoặc tệp chương mới chưa phân tích xong (`textChapter.isCompleted == false`), `ReadAloud.kt` lập tức ném Toast "Chương hiện tại chưa sẵn sàng để đọc" và hủy bỏ quá trình đọc.
   - Với `LocalTtsReadAloudService` chạy trên tiến trình `:tts_onnx`, việc phát broadcast `localTtsNext` đôi khi không được tiến trình chính phản hồi kịp thời do race condition giữa tải chương và khởi động lại session.

## Requirements

### Functional
- [x] **Watchdog Timer cho Chuyển đoạn**:
  - Thiết lập bộ đếm thời gian an toàn (Watchdog) cho mỗi câu/đoạn phát âm: Nếu sau `estimatedDuration + 3000ms` mà không nhận được tín hiệu `onDone` hoặc player bị kẹt ở trạng thái `BUFFERING`, Watchdog sẽ tự động ép buộc chuyển sang đoạn tiếp theo.
- [x] **Khử đoạn không thể phát âm (Pre-filter Non-speakable)**:
  - Kiểm tra trước toàn bộ danh sách đoạn, tự động nhảy qua các đoạn rỗng hoặc đoạn thuần ký hiệu/dấu cách trước khi đưa vào hàng đợi phát âm, triệt tiêu đệ quy lặp vô tận.
- [x] **ChapterLoadObserver & Tự động tiếp tục chuyển chương**:
  - Khi hết chương, thay vì dừng ngay nếu chương kế tiếp chưa xong, kích hoạt `waitForChapterReadyAndPlay` chờ tối đa 10 giây.
  - Khi chương tiếp theo nạp xong (`EventBus.UP_CHAPTER` hoặc `textChapter.isCompleted == true`), tự động tiếp tục đọc ngay lập tức từ đầu chương mà không cần người dùng thao tác.
- [x] **Đồng bộ IPC 2 chiều giữa `:tts_onnx` và Main Process**:
  - Main process sau khi tải xong chương kiểm tra `(BaseReadAloudService.isRun || ReadAloud.isLocalSessionRunning)` và tự động chuẩn bị file session, nạp session an toàn sang `:tts_onnx`.

### Non-Functional
- Chuyển chương mượt mà, độ trễ chuyển giữa 2 chương < 500ms đối với sách đã tải trước.

## Implementation Steps
1. [x] Xây dựng `ReadAloudWatchdog` trong `app/src/main/java/io/legado/app/help/coroutine/ReadAloudWatchdog.kt`.
2. [x] Bổ sung cơ chế retry và an toàn trong `TTSReadAloudService.kt`, `HttpReadAloudService.kt`, và `LocalTtsReadAloudService.kt`.
3. [x] Cải tiến `ReadAloud.kt`: Thêm `waitForChapterReadyAndPlay` thay thế cho câu lệnh ngắt `return` cũ.
4. [x] Bổ sung cập nhật trạng thái nạp chương hoàn tất trong `ReadBook.kt` và `LocalTtsBridgeReceiver.kt`.
5. [x] Viết Unit Test `ReadAloudWatchdogTest` mô phỏng timeout, rearm, disarm đạt 100% pass.
6. [x] Live verification trên máy ảo LDPlayer `emulator-5554`: đọc từ cuối chương 1 nhảy mượt mà sang đầu chương 2 và tiếp tục đọc đoạn tiếp theo.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/help/coroutine/ReadAloudWatchdog.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/service/BaseReadAloudService.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/service/TTSReadAloudService.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/service/HttpReadAloudService.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/model/ReadAloud.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/model/ReadBook.kt` (Chỉnh sửa)
- `app/src/main/java/io/legado/app/receiver/LocalTtsBridgeReceiver.kt` (Chỉnh sửa)
- `app/src/test/java/io/legado/app/help/coroutine/ReadAloudWatchdogTest.kt` (Tạo mới)

## Test Criteria
- [x] Đọc một chương có nhiều đoạn chứa ký tự rác, emoji: Vẫn chuyển đoạn trơn tru, không bị đứng im.
- [x] Tự động đọc tiếp khi chương tải xong bằng `waitForChapterReadyAndPlay` 10s timeout polling.
- [x] Chạy liên tục từ chương 1 (cuối trang 15/15) sang chương 2 (trang 1/15) và đọc đoạn 2: Tự động nhảy chương 100% không bị dừng bất chợt.
