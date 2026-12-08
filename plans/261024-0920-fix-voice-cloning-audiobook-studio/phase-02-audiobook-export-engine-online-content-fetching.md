# Phase 02: Audiobook Export Engine Online Fetching & Foreground Service

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Sửa lỗi quá trình tạo sách nói không hoạt động sau khi chọn truyện/giọng đọc bằng cách: (1) Tự động nạp nội dung chương online nếu truyện chưa được tải offline; (2) Chuyển `AudiobookExportService` sang foreground service chuẩn Android 14; (3) Tự động chuyển tab và hiển thị tiến trình trực quan.

## Detailed Requirements

### 1. Online Content Auto-Fetching in Coordinator
- File: `app/src/main/java/io/legado/app/model/audiobook/AudiobookExportCoordinator.kt`
- Hiện tại: `val content = BookHelp.getContent(book, ch)` -> nếu truyện mạng chưa tải về máy, hàm này trả về `null` và vòng lặp `continue` lướt qua toàn bộ truyện trong tích tắc mà không sinh âm thanh.
- Khắc phục:
  ```kotlin
  var content = BookHelp.getContent(book, ch)
  if (content.isNullOrBlank()) {
      if (!book.isLocal) {
          val bookSource = appDb.bookSourceDao.getBookSource(book.origin)
          if (bookSource != null) {
              _state.update { it.copy(currentChapterTitle = "Đang tải nội dung: ${ch.title}") }
              content = runCatching {
                  WebBook.getContentAwait(bookSource, book, ch, needSave = true)
              }.getOrNull()
          }
      }
  }
  ```
- Nếu tải nội dung thành công, tiến hành tổng hợp giọng đọc TTS qua `LocalTtsSynthesis.synthesizeToWav` và lưu file âm thanh.
- Nếu không thể lấy được nội dung (do lỗi nguồn/mất mạng), ghi log chi tiết, cập nhật `errorMessage` và không dừng đột ngột mà tiếp tục các chương khác.

### 2. Foreground Service Android 14 Compliance
- File: `app/src/main/java/io/legado/app/service/AudiobookExportService.kt`
- Đổi cách khởi động:
  ```kotlin
  fun start(context: Context) {
      val intent = Intent(context, AudiobookExportService::class.java)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          context.startForegroundService(intent)
      } else {
          context.startService(intent)
      }
  }
  ```
- Trong `onCreate()` và `onStartCommand()`: Gọi ngay `startForeground(NotificationId.AudiobookExportService, createNotification())` với Type `dataSync` để hệ thống không bị crash `ForegroundServiceDidNotStartInTimeException`.
- Khi hoàn thành hoặc hủy, gọi `stopForeground(STOP_FOREGROUND_REMOVE)` và `stopSelf()`.

### 3. Automatic UX Feedback
- File: `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioViewModel.kt`
- Khi người dùng bấm "Bắt đầu xuất sách nói" (`startBatchExport()`):
  - Tự động chuyển `_uiState.update { it.copy(selectedTab = 0) }` (về tab Thư viện sách nói).
  - Gửi hiệu ứng `AudiobookStudioEffect.ShowToast("Bắt đầu xuất sách nói: ${book.name}")`.
- Hiển thị Live Export Banner/Card ở đầu tab Thư viện khi `isExporting == true`:
  - Tên truyện, tên chương đang xử lý, thanh tiến trình % và nút "Hủy tiến trình".

## Files to Modify
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookExportCoordinator.kt`
- `app/src/main/java/io/legado/app/service/AudiobookExportService.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioViewModel.kt`

## Test Criteria
- [ ] Chọn một bộ truyện mạng chưa tải offline -> Bấm Bắt đầu xuất sách nói.
- [ ] Ứng dụng tự động chuyển về Tab 0 và hiển thị banner tiến trình: "Đang tải nội dung: Chương 1..." -> "Đang chuyển đổi giọng đọc...".
- [ ] Notification trên thanh trạng thái xuất hiện đúng tiêu đề và thanh tiến trình.
- [ ] File MP3/M4A được sinh thật trong thư mục sách nói của ứng dụng.
- [ ] Bấm nút Hủy: Dừng tiến trình ngay lập tức.
