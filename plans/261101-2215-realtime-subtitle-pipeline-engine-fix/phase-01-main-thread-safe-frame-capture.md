# Phase 01: Main-Thread Safe Frame Capture & Player Properties Access

Status: ⬜ Pending
Dependencies: None

## Objective
Khắc phục triệt để lỗi Threading Violation khi truy cập `TextureView.getBitmap()` và `ExoPlayer` properties từ background thread.

## Problem Statement
Android quy định:
- `TextureView.getBitmap()` chỉ được gọi trên Main Thread (UI Thread).
- `ExoPlayer.currentPosition` và `ExoPlayer.isPlaying` chỉ được gọi từ Thread sở hữu Player (Main Thread).
Hiện tại `VideoRealtimeSubtitlePipeliner` gọi trực tiếp các lambda này trong `Dispatchers.IO`, dẫn đến ngoại lệ `CalledFromWrongThreadException` hoặc `IllegalStateException`, làm coroutine pipeline bị hủy ngay khi bắt đầu.

## Implementation Steps
1. [ ] Trong `MediaPlayerRouteScreen.kt`:
   - Đảm bảo `frameProvider: suspend () -> Bitmap?` chuyển ngữ cảnh sang `withContext(Dispatchers.Main.immediate)` trước khi gọi `texture.bitmap`.
   - Sử dụng phương thức chụp tối ưu kích thước trực tiếp: `texture.getBitmap(targetWidth, targetHeight)` để giảm 70% dung lượng RAM và thời gian xử lý thay vì chụp full 1080p rồi mới scale/crop.
   - `positionProvider` và `isPlayingProvider` cũng đảm bảo lấy trên Main Thread an toàn.
2. [ ] Trong `VideoRealtimeSubtitlePipeliner.kt`:
   - Chuyển việc gọi frame provider thành `suspend fun getLiveFrame(): Pair<Bitmap?, Long>?` an toàn qua `withContext(Dispatchers.Main)`.
   - Ngay sau khi lấy được Bitmap trên Main Thread, lập tức chuyển sang `Dispatchers.Default` để crop và chạy PaddleOCR MNN C++ native.

## Test Criteria
- Không còn bất kỳ log `CalledFromWrongThreadException` hay `Player is accessed on the wrong thread`.
- Bitmap trả về khác null khi video đang phát.
