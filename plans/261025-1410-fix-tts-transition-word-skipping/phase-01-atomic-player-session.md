# Phase 01: Atomic Player Session Coordinator
Status: ⬜ Pending
Dependencies: None

## Objective
Triệt tiêu hoàn toàn hiện tượng Race Condition và Double-Seek giữa `queueNextMediaItemIfReady` và `playNextRequest`, ngăn chặn việc nạp đè hoặc restart timeline khi một đoạn mới vừa bắt đầu phát.

## Implementation Steps
1. [ ] Trong `LocalTtsReadAloudService.kt`:
   - Thiết lập cờ đồng bộ `activePlayingParagraph` hoặc `sessionMutex` khi ExoPlayer đang xử lý chuyển tiếp item.
   - Khi `queueNextMediaItemIfReady` đã nạp thành công đoạn N và gọi `seekToDefaultPosition` + `play()` cho đoạn N:
     - Đánh dấu đoạn N đã được chuyển giao cho ExoPlayer.
     - `playNextRequest(N)` khi nhận được file âm thanh sẽ kiểm tra nếu đoạn N đã nằm trong playlist và đang phát thì KHÔNG gọi `seekToDefaultPosition` lần 2 và KHÔNG gọi `player.clearMediaItems()`.
2. [ ] Loại bỏ hành vi gọi `player.stop(); player.clearMediaItems()` trong `playNextRequest` khi đoạn đó chỉ cần nối tiếp vào playlist hiện tại.
3. [ ] Bổ sung log chẩn đoán `[TTS-SYNC]` ghi rõ trạng thái playlist index và timeline position tại thời điểm chuyển đổi media item.

## Test Criteria
- Không còn bất kỳ log `ExoPlayer STATE_ENDED khi nạp đoạn X, seek sang targetIndex=Y` bị gọi lặp lại 2 lần liên tiếp cho cùng 1 đoạn.
- `mediaItemCount` không bị reset đột ngột từ 4 về 2 trong vòng < 50ms khi chuyển đoạn.
