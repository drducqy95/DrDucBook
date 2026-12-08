# Phase 05: Diagnostic Logging & State Instrumentation

Status: ⬜ Pending
Dependencies: Phase 01

## 1. Objective
Trang bị hệ thống log chẩn đoán chuyên sâu cho `LocalTtsReadAloudService` và ExoPlayer, phục vụ việc quan sát, giám sát luồng phát và xử lý sự cố tức thì.

## 2. Requirements
### Functional
- Bổ sung log chi tiết cho các sự kiện:
  - `onPlaybackStateChanged(state)`: Ghi rõ `STATE_BUFFERING`, `STATE_READY`, `STATE_ENDED`, `STATE_IDLE` cùng thông tin `mediaItemIndex`, `mediaItemCount`, `currentPosition`, `duration`.
  - `onMediaItemTransition(mediaItem, reason)`: Ghi rõ chuyển từ đoạn nào sang đoạn nào, lý do chuyển (`AUTO`, `SEEK`, `PLAYLIST_CHANGED`).
  - `requestAdvanceAfter(paragraphIndex)`: Ghi rõ tiến trình yêu cầu chuyển đoạn kế tiếp.
  - `fillQueueFromCache(fromIndex)`: Ghi rõ số lượng item được nạp vào hàng đợi.
  - `onPlayerError(error)`: Ghi chi tiết mã lỗi ExoPlayer / AudioTrack sink error.

### Non-Functional
- Sử dụng tag đồng nhất `LocalTTS_Player` và `LocalTTS_Queue`.
- Không làm chậm luồng Main thread.

## 3. Files to Modify
- `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt`

## 4. Test Criteria
- Logcat hiển thị tường minh mọi bước chuyển giao giữa các đoạn văn khi đọc to.
