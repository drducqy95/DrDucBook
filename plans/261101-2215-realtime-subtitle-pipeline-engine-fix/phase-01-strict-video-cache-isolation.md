# Phase 01: Phân Biệt Tuyệt Đối Cache Theo Từng Video & Xác Thực Metadata

Status: ⬜ Pending
Dependencies: None

## Objective
Khắc phục triệt để lỗi nạp nhầm phụ đề của video khác vào video hiện tại bằng cách phân biệt cache theo mã định danh duy nhất của video (`videoUri` + `episodeTitle` + `chapterIndex` + `bookUrl`) và kiểm tra metadata hợp lệ.

## Problem Statement
Trước đây, cache file được tạo bằng công thức:
`"${bookUrl.hashCode().toUInt().toString(16)}_${chapterIndex ?: 0}.json"`
- `bookUrl.hashCode()` có thể bị trùng lặp, hoặc khi người dùng mở các video khác nhau từ cùng một nguồn/web/luồng khám phá thì `bookUrl` giống nhau.
- File cache chỉ lưu mảng `SubtitleCue` trần trụi mà không có bất kỳ thông tin nào về video thực tế (`videoUri`, `episodeTitle`, `createdAt`).
- Kết quả: Khi mở Tập 2 của video hiện tại, app đã nạp nhầm file cache 71 câu từ một video anime/drama khác đã xem trước đó và chặn luồng quét AI Realtime.

## Implementation Steps
1. [ ] Định nghĩa cấu trúc lưu trữ cache mới có Header Metadata:
   ```kotlin
   data class EpisodeSubtitleCacheEnvelope(
       val version: Int = 1,
       val bookUrl: String,
       val chapterIndex: Int,
       val episodeTitle: String,
       val videoUri: String,
       val cachedAt: Long = System.currentTimeMillis(),
       val cues: List<SubtitleCue>,
   )
   ```
2. [ ] Tạo khóa băm duy nhất cho từng video:
   - Kết hợp: `bookUrl` + `chapterIndex` + `episodeTitle` + `videoUri.substringBefore("?")` (loại bỏ dynamic query token như expire, signature).
   - Băm SHA-256 (hoặc MD5 an toàn) để tạo tên file cache độc lập.
3. [ ] Nâng cấp hàm `loadCachedEpisodeSubtitles`:
   - Đọc và parse `EpisodeSubtitleCacheEnvelope`.
   - Kiểm tra xác thực (Validation): Nếu `videoUri` hoặc `episodeTitle` trong file không khớp với video đang phát hiện tại -> Hủy nạp ngay, xóa file rác cũ và trả về `null`.
4. [ ] Dọn dẹp cache rác cũ:
   - Tự động xóa sạch các file cache cũ định dạng lỏng lẻo (`5a57a813_*.json`) trong thư mục `vbook_subtitles` để giải phóng hoàn toàn thiết bị khỏi dữ liệu sai lệch.

## Test Criteria
- Mở video hiện tại (Tập 2), app không còn nhận nhầm 71 câu phụ đề của video cũ.
- Mỗi video phát sinh file cache riêng biệt, độc lập và chính xác 100%.
