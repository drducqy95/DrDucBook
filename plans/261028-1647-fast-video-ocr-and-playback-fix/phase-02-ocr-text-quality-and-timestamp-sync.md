# Phase 02: OCR Text Quality & Timestamp Synchronization

Status: ⬜ Pending
Dependencies: Phase 01

## 1. Objective
Nâng cao chất lượng nhận diện và tính chính xác thời gian hiển thị phụ đề:
- Loại bỏ triệt để các chuỗi rác OCR sinh ra từ nền đạo cụ (báo cũ, họa tiết, gạch kẻ như `|U土t六自I0\n1三+人g|048`).
- Chuẩn hóa timestamp: `startTimeMs = frameTimeMs`, `endTimeMs = frameTimeMs + stepMs`, `safeMinEnd = startTimeMs + 800L`.
- Căn chỉnh sao cho phụ đề xuất hiện đồng thời ngay khi diễn viên mở miệng nói, không xuất hiện trước hoặc giật phụ đề.

## 2. Requirements

### Functional
- Bộ lọc rác `isWatermarkOrNoise`:
  - Loại bỏ các dòng chứa ký tự lạ `|`, `\`, `_`, `^`, `+`, `=`.
  - Phụ đề CJK hợp lệ phải chứa ít nhất 2 ký tự Hán liên tiếp nằm trong bảng Unicode CJK chuẩn (`\p{IsHan}`).
  - Loại bỏ các dòng có tỷ lệ ký tự rác > 30%.
- Thuật toán ghép mốc `mergeDetectionsIntoCues`:
  - Khớp phụ đề tương đồng với ngưỡng 0.50f hoặc quan hệ chứa chuỗi `contains()`.
  - Giữ lại chuỗi dài nhất và sạch nhất giữa các frame liên tiếp.
  - Cắt `finalEnd` hợp lý không để phụ đề đè lên câu kế tiếp (`.coerceAtMost(nextItem.timeMs)`).

## 3. Files to Modify
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoHardsubOcrExtractor.kt`

## 4. Test Criteria
- File `e1345db6_1.json` không còn bất kỳ dòng rác nào như `|U土t六自I0`.
- Thời gian bắt đầu của câu "难道" chính xác lúc 24.0s (không phải 22.0s hay 22.2s).
