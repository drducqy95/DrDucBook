# Phase 03: Tái Cấu Trúc Bố Cục UI SubtitleSelector (Khắc Phục 100% Lỗi Vỡ Giao Diện)

## Mục tiêu
Loại bỏ triệt để lỗi chip bị ép ngang sinh ra dải cột dọc `⚡` kỳ dị che phủ màn hình trong ảnh chụp `media_1793525308963_460d1cdf.png`.

## Chi tiết thực hiện

### 1. Tách cấu trúc hàng trong `SubtitleSelector` (`MediaPlayerScreen.kt`)
- **Hàng 1 (Header):**
  - Bên trái: `Text("Phụ đề", style = LegadoTheme.typography.titleSmall)`
  - Bên phải: Nếu `state.isRealtimePipelining` đang chạy thì hiển thị nhãn nhẹ `"⚡ AI Realtime đang chạy"`.
- **Hàng 2 (Action Chips Toolbar):**
  - Chuyển toàn bộ các nút chức năng vào `LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp))`:
    - `FilterChip`: `[ ⚡ AI Realtime ⚡ ]` (bật/tắt hoặc mở cấu hình)
    - `FilterChip`: `[ 🔄 Quét lại từ đầu ]` (xóa cache lỗi, bắt đầu quét mới)
    - `FilterChip`: `[ 📁 Nạp file ngoài ]` (mở trình chọn file srt/vtt/ass)
  - `LazyRow` cho phép cuộn ngang độc lập, đảm bảo mỗi chip luôn giữ nguyên chiều rộng và chiều cao tiêu chuẩn, không bao giờ bị bóp ép chiều ngang.
- **Hàng 3 (Tracks):**
  - Hiển thị danh sách track có sẵn từ nguồn phim (Tắt, Track 1, Track 2...).
- **Hàng 4 (Dịch & Sync):**
  - Bảng điều khiển dịch và chỉnh lệch thời gian sync (`-1s`, `-250ms`, `+250ms`).
