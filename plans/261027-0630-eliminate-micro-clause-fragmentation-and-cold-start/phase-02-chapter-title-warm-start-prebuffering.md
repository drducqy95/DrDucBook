# Phase 02: Chapter-Title Warm Start Pre-buffering

## 1. Mục tiêu
Loại bỏ hoàn toàn khoảng lặng chết 1–3s khi chuyển sang chương mới (giữa Tiêu đề chương và Đoạn văn đầu tiên).

## 2. Giải pháp Kỹ thuật
Trong `LocalTtsReadAloudService.kt`:
Tại `playNextRequest(request)`:
- Nếu `request.paragraphIndex == 0` (Tiêu đề chương) và thời lượng audio của Đoạn 0 ngắn ($< 3.5\text{s}$):
  Ngay trước khi kích hoạt `player.play()`, thực hiện tổng hợp nhanh Đoạn 1 (`nextSpeechRequestAfter(0)`) và gọi `player.addMediaItem(nextItem)`.
- Khi người dùng bấm Play ở đầu chương, ExoPlayer sẽ có sẵn CẢ Đoạn 0 VÀ Đoạn 1 trong playlist (tổng thời lượng $\ge 5.0\text{s}$).
- Trong 5 giây đó, tiến trình prefetch trên background dễ dàng tổng hợp xong Đoạn 2 và Đoạn 3.
- Kết quả: Khi đọc hết Tiêu đề chương, ExoPlayer chuyển ngay sang Đoạn 1 với **độ trễ đúng 0ms (Gapless hoàn hảo)**!
