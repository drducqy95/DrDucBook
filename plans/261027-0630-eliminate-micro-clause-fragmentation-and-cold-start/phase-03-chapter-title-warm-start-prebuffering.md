# Phase 03: Khởi Động Ấm Tiêu Đề Chương (Warm-Start Pre-buffering) & Loại Bỏ Trễ Chuyển Đoạn

## 1. Mục tiêu
- Loại bỏ triệt để khoảng lặng chết 3.7 giây giữa Tiêu đề chương (Đoạn 0) và Nội dung (Đoạn 1).
- Đảm bảo ExoPlayer chuyển tiếp mượt mà 0ms (`reason=1 AUTO`) trên toàn bộ các đoạn văn.

## 2. Chi tiết kỹ thuật
1. **`app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt`:**
   - Trong `playNextRequest()`, khi `paragraphIndex == 0` hoặc khi thời lượng file âm thanh của đoạn đầu $< 3.5\text{s}$:
     - Đồng thời tổng hợp trước Đoạn tiếp theo (`paragraphIndex + 1`).
     - Nạp cả Đoạn 0 và Đoạn 1 vào ExoPlayer playlist trước khi gọi `player.play()`.
   - Bảo đảm tổng dung lượng đệm ban đầu đạt $\ge 5.0\text{s}$.
2. **`triggerPrefetchPipeline()`:**
   - Tối ưu hóa việc duy trì ít nhất 2–3 MediaItem trong ExoPlayer playlist (`player.mediaItemCount >= 2`).
   - Ngăn chặn triệt để tình trạng ExoPlayer rơi vào `STATE_ENDED` (state=4) do thiếu hụt buffer.
