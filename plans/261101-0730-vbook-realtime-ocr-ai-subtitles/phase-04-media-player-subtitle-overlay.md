# Phase 04: Video Subtitle Overlay UI (Đạt Chuẩn Video Demo Vbook)

Status: ⬜ Pending
Dependencies: Phase 03

## Objective
Hiện thực hóa trải nghiệm hiển thị phụ đề AI trên trình phát video (`MediaPlayerScreen.kt`), tái tạo chuẩn xác giao diện và hành vi như video demo `video_2026-11-01_07-06-47.mp4` của Vbook.

## Requirements

### Functional
- [ ] Bổ sung nút Bật/Tắt Phụ đề AI `[=]` trên thanh công cụ trên cùng của `MediaPlayerScreen.kt`:
  - Trạng thái Active / Inactive với visual feedback rõ ràng.
  - Nhấp vào nút: bật/tắt hiển thị phụ đề dịch ngay lập tức mà không làm dừng video.
  - Nhấn giữ: mở sheet cài đặt nhanh (chọn ngôn ngữ dịch, kích thước chữ, vị trí hiển thị, engine STT: SenseVoice hoặc Video OCR).
- [ ] Thiết kế `FloatingSubtitleOverlay` dạng Compose:
  - Hiển thị hộp phụ đề bo góc (rounded container `12.dp`), nền bán trong suốt (`Color(0x99000000)` đến `Color(0xCC222222)`).
  - Typography tiếng Việt sắc nét, tương phản cao, tự động căn giữa chữ (`TextAlign.Center`).
  - Vị trí nổi: đặt ở đáy video (hoặc đè ngay phía trên phụ đề tiếng Trung gốc) để người dùng đọc dễ dàng mà không che các nút điều khiển (`Tập 1/86`, icon loa, tốc độ `1x`).
- [ ] Cơ chế đồng bộ phụ đề mượt mà (Subtitle Timeline Sync):
  - Lắng nghe vị trí phát `playbackPositionMs` từ ExoPlayer/Media3 (với chu kỳ cập nhật ~100ms).
  - Tìm `SubtitleCue` tương ứng: `cue.startTimeMs <= currentPositionMs && currentPositionMs <= cue.endTimeMs`.
  - Hiển thị văn bản dịch tiếng Việt mượt mà với hiệu ứng chuyển đổi chữ (fade in/out nhẹ nhàng).
- [ ] Tự động lưu cache phụ đề đã tạo vào bộ nhớ đệm:
  - Khi xem lại tập phim đó hoặc tua tới/lui, phụ đề hiển thị ngay lập tức từ cache SQLite/Room mà không cần quét hay nhận dạng lại.

### Non-Functional
- Overlay chạy trên UI thread mượt mà 60fps/120fps, không gây drop frame khi phát video.
- Chế độ tự động ẩn controls của Media Player không làm mất hộp phụ đề đang hiển thị.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerScreen.kt`
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerViewModel.kt`
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerContract.kt`
- `app/src/main/java/io/legado/app/ui/media/player/component/FloatingSubtitleOverlay.kt`
