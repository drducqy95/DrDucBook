# Phase 04: Bổ Sung Tính Năng Phát Âm Thanh (Play) Từng Chương & Tuần Tự Toàn Bộ Truyện

**Files to modify:**
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioContract.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioViewModel.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`

---

## 1. Mục tiêu
1. Bổ sung nút Play/Pause tại từng item chương có audio trong `AudiobookChapterBrowserSheet`.
2. Bổ sung nút "Phát toàn bộ" (Play All) trong sheet mục lục và thẻ sách thư viện.
3. Cung cấp thanh điều khiển phát nhạc (Mini-Player) ở đáy màn hình với các chức năng: Play/Pause, Seek, Tua, Next/Prev chương, Tắt phát.
4. Tự động chuyển phát sang chương tiếp theo khi nghe hết một chương (Auto-advance sequential playback).

---

## 2. Chi tiết thực hiện

### 2.1 Cập nhật `AudiobookStudioContract.kt`
- Thêm vào `AudiobookStudioUiState`:
  ```kotlin
  val playbackPlayingIndex: Int? = null,
  val playbackIsPlaying: Boolean = false,
  val playbackProgressMs: Long = 0L,
  val playbackDurationMs: Long = 0L,
  val playbackAutoPlayNext: Boolean = true,
  ```
- Thêm Intents:
  ```kotlin
  data class PlayChapterAudio(val bookName: String, val chapterIndex: Int, val autoPlayNext: Boolean = true) : AudiobookStudioIntent
  data object TogglePlayPause : AudiobookStudioIntent
  data class SeekToPlayback(val positionMs: Long) : AudiobookStudioIntent
  data object StopPlayback : AudiobookStudioIntent
  data class PlayNextChapter(val bookName: String) : AudiobookStudioIntent
  data class PlayPreviousChapter(val bookName: String) : AudiobookStudioIntent
  data class PlayAllChapters(val bookName: String) : AudiobookStudioIntent
  ```

### 2.2 Quản lý MediaPlayer trong `AudiobookStudioViewModel`
- Quản lý thể hiện `MediaPlayer` an toàn luồng:
  - Hàm `playChapter(bookName: String, chapterIndex: Int, autoPlayNext: Boolean)`:
    - Tìm audio file `File(AudiobookStorage.getBookDir(bookName), chapterInfo.fileName)`.
    - Chuẩn bị MediaPlayer và gọi `start()`.
    - Bắt đầu coroutine cập nhật tiến trình `playbackProgressMs` mỗi 500ms.
    - Cài đặt `setOnCompletionListener`: Nếu `playbackAutoPlayNext` bật, tự động tìm chương tiếp theo có file audio để phát tiếp.
  - Hàm `togglePlayPause()`, `seekTo(ms)`, `stopPlayback()`.
  - Hủy MediaPlayer trong `onCleared()`.

### 2.3 Giao diện `AudiobookStudioScreen`
- Tại từng chapter item trong `AudiobookChapterBrowserSheet`:
  - Thêm `IconButton` với icon `Icons.Default.Pause` (nếu đang phát chính chương đó) hoặc `Icons.Default.PlayArrow` (để bắt đầu phát chương đó).
- Thêm thanh **Mini-Player Bar** ở cuối màn hình khi `playbackPlayingIndex != null`:
  - Tiêu đề chương đang phát (tiếng Việt đã dịch).
  - Nút Previous (`Icons.Default.SkipPrevious`), Play/Pause, Next (`Icons.Default.SkipNext`), Close (`Icons.Default.Close`).
  - Thanh trượt thời gian `Slider` cho phép kéo tua mượt mà.
- Nút "Phát toàn bộ" tại Header mục lục và thẻ sách thư viện.
