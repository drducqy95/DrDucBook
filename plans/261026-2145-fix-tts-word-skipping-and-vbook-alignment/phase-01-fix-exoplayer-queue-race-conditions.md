# Phase 1: Khắc Phục Triệt Để Lỗi ExoPlayer Queue & Chấm Dứt Mất Chữ

## 1. Mục Tiêu
Sửa toàn diện luồng quản lý ExoPlayer trong `LocalTtsReadAloudService.kt`, loại bỏ triệt để các hành vi seek sai vị trí và xung đột giữa `onPlaybackStateChanged` và `onMediaItemTransition`.

## 2. Chi Tiết Các Điểm Sửa Trong `LocalTtsReadAloudService.kt`

### 2.1. Sửa Lỗi Ngắt Ngang Đoạn Đang Phát Trong `playNextRequest`
- **Vị trí:** `LocalTtsReadAloudService.kt` dòng 560-568.
- **Hiện trạng:**
  ```kotlin
  player.addMediaItem(mediaItem)
  val newIndex = player.mediaItemCount - 1
  if (player.playbackState == Player.STATE_ENDED || player.currentMediaItemIndex != newIndex) {
      player.seekToDefaultPosition(newIndex)
      player.prepare()
  }
  ```
- **Khắc phục chuẩn:**
  ```kotlin
  player.addMediaItem(mediaItem)
  // CHỈ seek khi player chưa phát hoặc đã phát xong hết playlist (STATE_IDLE hoặc STATE_ENDED)
  // TUYỆT ĐỐI KHÔNG seek khi đang phát (isPlaying = true) vì sẽ cắt ngang đoạn hiện tại!
  val shouldStartPlayback = player.playbackState == Player.STATE_IDLE ||
          player.playbackState == Player.STATE_ENDED ||
          (!player.isPlaying && player.mediaItemCount == 1)

  if (shouldStartPlayback) {
      val targetIndex = player.mediaItemCount - 1
      player.seekToDefaultPosition(targetIndex)
      player.prepare()
      if (!pause) {
          notifyDucking(true)
          player.play()
      }
  }
  ```

### 2.2. Loại Bỏ Xung Đột Chuyển Đoạn Trong `onPlaybackStateChanged(STATE_ENDED)`
- **Vị trí:** `LocalTtsReadAloudService.kt` dòng 870-884.
- **Hiện trạng:** Code tự can thiệp seek khi playlist vẫn còn item, gây xung đột với cơ chế auto-transition của ExoPlayer.
- **Khắc phục chuẩn:**
  Để ExoPlayer tự động chuyển track qua `onMediaItemTransition`. Trong `onPlaybackStateChanged(STATE_ENDED)`, CHỈ xử lý khi playlist THỰC SỰ đã cạn item (`player.currentMediaItemIndex >= player.mediaItemCount - 1`). Khi đó mới kích hoạt `requestAdvanceAfter` để nạp chương mới hoặc đoạn kế tiếp từ bộ đệm.

### 2.3. Dọn Dẹp Playlist Tránh Rò Rỉ Bộ Nhớ
- Trong `onParagraphTransition(nextParagraph)`:
  Giữ lại 1 item trước đó để hỗ trợ nút "Câu trước" (rewind), chỉ xóa các item cũ hơn (`player.removeMediaItems(0, player.currentMediaItemIndex - 1)` khi `currentMediaItemIndex >= 2`).
