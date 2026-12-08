# Phase 02: State-driven Resilient Capture Loop & Auto-reconnect

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Xóa bỏ hoàn toàn hiện tượng Race Condition giữa việc khởi động pipeline và việc gắn kết nối bề mặt `TextureView`.

## Problem Statement
Trước đây `VideoRealtimeSubtitlePipeliner.start()` kiểm tra `if (liveFrameProvider != null)` một lần duy nhất lúc khởi động. Nếu `PlayerView` chưa gắn xong (thời điểm vài mili-giây đầu tiên), pipeline lập tức fallback sang `MediaMetadataRetriever` (thất bại với HLS `.m3u8`) và dừng hẳn vĩnh viễn (`return@launch`).

## Implementation Steps
1. [ ] Tái cấu trúc vòng lặp của `VideoRealtimeSubtitlePipeliner.start()`:
   - Thay vì kiểm tra một lần rồi dừng, vòng lặp `while (isActive)` chạy độc lập.
   - Nếu `liveFrameProvider == null` hoặc `texture.isAvailable == false`: Delay ngắn 300ms rồi tiếp tục kiểm tra ở vòng lặp kế tiếp mà KHÔNG kết thúc coroutine.
   - Chỉ fallback sang `MediaMetadataRetriever` khi đã phát hiện rõ ràng nguồn là Local File MP4/MKV hoặc luồng không có `TextureView` sau thời gian chờ timeout.
2. [ ] Bổ sung cơ chế Auto-wake khi `attachLiveFrameProvider` được gọi:
   - Khi `attachVideoFrameProvider` được gọi từ `MediaPlayerRouteScreen` với provider hợp lệ: Nếu `activeJob == null` hoặc đã bị hủy, tự động kích hoạt lại pipeline ngay lập tức nếu video đang phát.

## Test Criteria
- Mở video từ màn hình chính hoặc danh sách chương, pipeline tự động kết nối thành công và in log `Kích hoạt Live Player TextureView Frame Capture thành công` mà không cần bấm thủ công.
