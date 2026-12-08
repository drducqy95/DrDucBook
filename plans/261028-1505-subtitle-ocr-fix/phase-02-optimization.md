# Phase 02: Extraction Engine Optimization & Text Filtering

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Tối ưu thuật toán lấy frame từ `MediaMetadataRetriever`, giảm độ trễ trích xuất (< 5s cho tập 90s) và lọc rác văn bản thông minh.

## Requirements
- Bước nhảy thời gian `stepMs`:
  - 800ms đối với video ngắn (< 5 phút), 1200ms đối với video dài.
- Cơ chế giải mã frame:
  - Sử dụng `OPTION_CLOSEST_SYNC` kèm fallback `OPTION_CLOSEST` khi phát hiện keyframe bị trùng lặp.
- Lọc rác:
  - Loại bỏ các dòng text có độ dài < 2 ký tự không phải chữ Hán.
  - Lọc bỏ các ký tự biểu tượng, dấu chấm than liên tiếp hoặc watermark.
- Hợp nhất mốc thời gian:
  - Căn giữa timestamp: `(timeMs - stepMs / 2).coerceAtLeast(0L)`.
  - Đảm bảo thời lượng hiển thị tối thiểu 1000ms.

## Files to Modify
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoHardsubOcrExtractor.kt`

## Test Criteria
- Trích xuất 1 tập video 90 giây hoàn tất trong dưới 6 giây trên emulator.
- Không bị nuốt hoặc lệch các câu thoại ngắn.
