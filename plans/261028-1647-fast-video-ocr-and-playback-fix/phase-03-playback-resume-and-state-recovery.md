# Phase 03: Playback Resume & State Recovery

Status: ⬜ Pending
Dependencies: Phase 02

## 1. Objective
Khắc phục triệt để lỗi "Bật lại không được" và các vấn đề đơ/kẹt trạng thái phát video:
- Sửa lỗi `STATE_ENDED` của ExoPlayer: Tự động seek về 0L khi người dùng bấm Play ở cuối video.
- Sửa lỗi hủy an toàn coroutine download đệm video để tránh làm nghẽn kết nối mạng của VBook extension.
- Cải thiện cơ chế khôi phục trạng thái player khi người dùng thoát ra màn hình chính rồi quay lại.

## 2. Requirements

### Functional
- Trong `MediaPlaybackService.play()`:
  - Kiểm tra nếu `exoPlayer.playbackState == Player.STATE_ENDED` hoặc `(exoPlayer.duration > 0 && exoPlayer.currentPosition >= exoPlayer.duration - 500L)`:
    - Tự động gọi `exoPlayer.seekTo(currentRequest?.clipStartMs ?: 0L)` trước khi gọi `exoPlayer.play()`.
- Trong `MediaPlayerViewModel.togglePlayback()`:
  - Nếu trạng thái video ở cuối bài hoặc vị trí đạt thời lượng tối đa, chuẩn bị phát lại từ đầu.
- Trong `VideoHardsubOcrExtractor.resolveLocalVideoFile`:
  - Dùng `call.cancel()` khi coroutine bị hủy (`invokeOnCancellation`), không để kết nối tải đệm chạy ngầm làm tắc nghẽn OkHttp connection pool.

## 3. Files to Modify
- `app/src/main/java/io/legado/app/service/MediaPlaybackService.kt`
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerViewModel.kt`
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoHardsubOcrExtractor.kt`

## 4. Test Criteria
- Sau khi phát hết video đến giây cuối cùng, bấm nút Play lập tức phát lại từ giây thứ 0.
- Thoát ra màn hình ngoài và mở lại video, video tải nhanh chóng và phát bình thường, không bị timeout.
