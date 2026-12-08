# Phase 01: ExoPlayer Queue & STATE_ENDED Seek Fix

Status: ⬜ Pending
Dependencies: None

## 1. Objective
Sửa dứt điểm lỗi ExoPlayer bị treo/đứng hình khi chuyển sang `Player.STATE_ENDED` rồi sau đó mới nhận được file WAV của đoạn kế tiếp.

## 2. Requirements
### Functional
- Trong `queueNextMediaItemIfReady()` và `fillQueueFromCache()`:
  - Khi `player.playbackState == Player.STATE_ENDED`:
    1. Thêm `nextItem` vào player: `player.addMediaItem(nextItem)`.
    2. Xác định index của item vừa thêm: `val targetIndex = player.mediaItemCount - 1`.
    3. Thực hiện seek về đầu item mới: `player.seekToDefaultPosition(targetIndex)`.
    4. Gọi `player.prepare()` và `player.play()`.
    5. Cập nhật `nowSpeak = targetParagraph`, `readAloudNumber = chapterOffsetForParagraph(targetParagraph)`.
    6. Gọi `publishPendingProgress()` và `startProgressTracking()` để kích hoạt lại luồng highlight chữ.
- Trong `onPlaybackStateChanged(Player.STATE_ENDED)`:
  - Nếu `player.currentMediaItemIndex < player.mediaItemCount - 1`: Player vẫn còn item kế tiếp trong hàng đợi, tự động gọi `player.seekToNextMediaItem()` và `player.play()`.

### Non-Functional
- Không gây giật (jitter) hoặc duplicate playback.
- Đảm bảo an toàn luồng trên `Dispatchers.Main.immediate`.

## 3. Files to Modify
- `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt`

## 4. Test Criteria
- Giả lập trường hợp đoạn 1 kết thúc trong khi đoạn 2 chưa tổng hợp xong.
- Khi đoạn 2 tổng hợp xong, player lập tức bắt đầu phát đoạn 2 mà không cần người dùng can thiệp thủ công.
