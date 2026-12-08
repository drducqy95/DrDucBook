# Phase 03: Xử Lý Cache Thông Minh & Tùy Chọn Quét Lại AI Realtime Trên UI

## Mục Tiêu
Khắc phục tình trạng phụ đề cũ (bị lỗi/thiếu) chặn đứng luồng quét mới, đồng thời cung cấp tùy chọn cho người dùng chủ động yêu cầu quét lại.

## Phân Tích Kỹ Thuật
1. Trong `MediaPlayerViewModel.kt`:
   - Hàm `load()` hiện tại: nếu tìm thấy file cache trên đĩa `!cachedSubtitles.isNullOrEmpty()`, nó nạp file đó và không chạy `startRealtimeSubtitlePipeline()`.
   - Nếu file cache đó là kết quả từ phiên bản cũ (chỉ có 1-2 câu), người dùng sẽ vĩnh viễn không xem được phụ đề mới đầy đủ trừ khi xóa cache thủ công.
2. Giải pháp:
   - Thêm Intent `ForceRestartRealtimeSubtitles`: xóa cache cũ của tập hiện tại và kích hoạt ngay `startRealtimeSubtitlePipeline()`.
   - Trong `SubtitleSelector`: khi người dùng bấm vào chip `AI Realtime ⚡` hoặc trong `SttOptionsSheet`, bổ sung nút **"⚡ Quét lại bằng AI Realtime (MNN)"**.
   - Khi chạy realtime hoàn tất, tự động ghi đè file cache mới vào đĩa với đầy đủ các câu thoại.

## Tasks Cụ Thể
- [ ] Task 3.1: Thêm `MediaPlayerIntent.ForceRestartRealtimeSubtitles` vào `MediaPlayerContract.kt`.
- [ ] Task 3.2: Xử lý `ForceRestartRealtimeSubtitles` trong `MediaPlayerViewModel.kt`: xóa cache cũ của tập, dừng luồng cũ và gọi `startRealtimeSubtitlePipeline()`.
- [ ] Task 3.3: Thêm nút "Quét lại bằng AI Realtime" trong `SttOptionsSheet` và `SubtitleSelector` của `MediaPlayerScreen.kt`.
