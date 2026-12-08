# Plan: Khắc Phục Triệt Để Cơ Chế Tự Động Quét & Dịch Phụ Đề Realtime (Milestone P152)

Created: 2026-11-01T22:15:00+07:00
Last Updated: 2026-11-01T22:25:00+07:00
Status: 🟡 In Progress

## Overview
1. **Nhận diện nhầm cache của video khác**: Phân tích thực tế cho thấy cơ chế sinh key cache cũ (`${bookUrl.hashCode()}_${chapterIndex}.json`) đã khiến Tập 2 của video hiện tại nhận nhầm file cache 71 câu từ một video khác đã xem trước đó.
2. **Thiếu Metadata xác thực trong Cache**: Cache cũ chỉ lưu mảng cue mà không lưu thông tin video (`videoUri`, `episodeTitle`, `bookTitle`), dẫn đến việc khi link video thay đổi hoặc chuyển nội dung vẫn bị nạp nhầm.
3. **Lỗi Threading Violation**: `TextureView.getBitmap()` và `ExoPlayer` properties bị gọi từ `Dispatchers.IO`, dẫn đến crash ngầm hoặc trả về null do vi phạm quy tắc UI thread của Android.
4. **Race Condition Lifecycle**: `start()` được gọi trước khi `TextureView` được inflate và gắn vào window, khiến pipeline rơi vào nhánh `MediaMetadataRetriever` (thất bại với HLS `.m3u8`) và dừng hẳn trước khi `TextureView` kịp sẵn sàng.
5. **Thiếu cơ chế Auto-reconnect & 1-Tap Toggle**: Khi `TextureView` sẵn sàng, không có cơ chế đánh thức luồng chụp khung hình tự động; nút trên UI chưa cho phép bật/tắt trực tiếp 1 chạm.

## Key Goals & Architectural Decisions
- **Phân biệt tuyệt đối Cache theo từng Video**:
  - Khóa cache kết hợp: `bookUrl` + `chapterIndex` + `episodeTitle` + `videoUri` (chuẩn hóa không kèm dynamic query token).
  - Tệp cache lưu kèm Header Metadata (`videoUri`, `episodeTitle`, `createdAt`). Khi nạp, nếu metadata không khớp với video đang phát -> Hủy nạp ngay, xóa cache sai và kích hoạt quét AI Realtime mới.
  - Xóa bỏ các file cache cũ định dạng lỏng lẻo (`5a57a813_*.json`) trên thiết bị.
- **Main-Thread Safe Frame Capture**:
  - Chuyển việc chụp `texture.bitmap` và lấy `player.currentPosition` sang `withContext(Dispatchers.Main.immediate)` (UI thread an toàn 100%).
  - Chỉ chuyển bitmap đã crop sang `Dispatchers.Default` cho MNN PaddleOCR C++ xử lý.
- **State-driven Resilient Capture Loop**:
  - Vòng lặp kiên nhẫn chờ `TextureView` và `isPlaying = true`, tự động chụp khi có khung hình mới mà không phụ thuộc vào thứ tự gọi `start()` hay `attach()`.
- **1-Tap Toggle UI Control**:
  - Bấm 1 chạm: Bật / Tắt ngay luồng AI Realtime ⚡.
  - Nhấn giữ: Mở bảng cài đặt nâng cao.

## Phases

| Phase | Name | Status | Progress |
|-------|------|--------|----------|
| 01 | Phân Biệt Tuyệt Đối Cache Theo Từng Video & Xác Thực Metadata | ⬜ Pending | 0% |
| 02 | Main-Thread Safe Frame Capture & Player Properties Access | ⬜ Pending | 0% |
| 03 | State-driven Resilient Capture Loop & Auto-reconnect | ⬜ Pending | 0% |
| 04 | 1-Tap Toggle UI Control, Biên Dịch & Xác Thực Logcat Thực Tế | ⬜ Pending | 0% |

## Quick Commands
- Bắt đầu thực thi: `/code`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ: `/save-brain`

