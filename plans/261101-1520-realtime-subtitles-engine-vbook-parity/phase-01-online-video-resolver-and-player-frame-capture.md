# Phase 01: Hỗ Trợ Video Mạng Online (Remote URL Retriever & Player Frame Capture)

## Mục Tiêu
Khắc phục triệt để lỗi `VideoRealtimeSubtitlePipeliner` bị dừng ngay lập tức khi phát video online (HTTP/HTTPS/M3U8).

## Phân Tích Kỹ Thuật
1. Hiện tại `VideoRealtimeSubtitlePipeliner.resolveVideo()` chỉ giải mã được khi video có file lưu sẵn trên đĩa (`scheme == "file"` hoặc `"content"`). Khi người dùng xem phim online, `videoUri` bắt đầu bằng `http://` hoặc `https://`. `resolveVideo` trả về `null` dẫn đến pipeline dừng ngay tại chỗ.
2. Giải pháp kỹ thuật:
   - Trong `VideoRealtimeSubtitlePipeliner.kt`:
     - Bổ sung luồng giải mã từ xa trực tiếp qua `MediaMetadataRetriever.setDataSource(url, headers)` cho video HTTP/HTTPS.
     - Tận dụng `MediaMetadataRetriever.getFrameAtTime(timeUs, OPTION_CLOSEST)` theo sliding window: `[currentPositionMs, currentPositionMs + 15_000L]`.
     - Đồng bộ tốc độ xử lý: khi ExoPlayer đang phát ở giây thứ $t$, pipeline ưu tiên quét trước các khung hình tại $[t, t + 10s]$.

## Tasks Cụ Thể
- [ ] Task 1.1: Mở rộng `resolveVideo` hoặc xử lý nhánh `videoUri.scheme?.startsWith("http") == true` trong `VideoRealtimeSubtitlePipeliner.kt`.
- [ ] Task 1.2: Cấu hình `MediaMetadataRetriever` với `headers` (Referer, User-Agent) để bóc tách frame trực tiếp từ URL streaming mà không cần chờ tải file MP4 đầy đủ.
- [ ] Task 1.3: Thêm logcat chẩn đoán chi tiết (`TAG: REALTIME_ONLINE_START`, `REALTIME_FRAME_DECODED`, `REALTIME_OCR_DONE`) để theo dõi từng frame trên thiết bị thực.
