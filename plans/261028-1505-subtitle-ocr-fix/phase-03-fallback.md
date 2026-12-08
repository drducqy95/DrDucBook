# Phase 03: Auto Fallback & UX Feedback

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Nâng cao trải nghiệm người dùng: tự động fallback sang STT Audio nếu video không có phụ đề cứng, đồng thời cung cấp thông báo chi tiết trong UI.

## Requirements
- Khi `selectedSttEngine` là `VIDEO_OCR` hoặc `AUTO`:
  - Nếu `cues.isEmpty()` sau khi quét OCR, tự động kích hoạt `sttGenerator.generate()` (nhận dạng qua âm thanh bằng Whisper / Sherpa) thay vì kết thúc im lặng.
- Cập nhật thông báo tiến trình:
  - `Đang quét khung hình: X% (Đã tìm thấy N câu thoại)`
  - `Đang dịch phụ đề sang tiếng Việt: X%`
- Báo cáo kết quả:
  - Toast thông báo rõ: "Đã tạo thành công N câu phụ đề tiếng Việt!"

## Files to Modify
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerViewModel.kt`

## Test Criteria
- Khi mở video có hardsub: ưu tiên dùng OCR bóc tách siêu nhanh (~3s).
- Khi mở video không có hardsub: tự động fallback sang STT audio mượt mà.
