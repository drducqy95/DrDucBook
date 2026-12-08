# Phase 01: Calibration & Crop Tuning

Status: ⬜ Pending
Dependencies: None

## Objective
Căn chỉnh lại chính xác tọa độ vùng Crop khung hình bóc tách OCR phụ đề cứng cho video dọc 9:16 và ngang 16:9, đảm bảo bao trọn 100% dải phụ đề thực tế (62% - 73%) và loại bỏ hoàn toàn các vùng nhiễu.

## Requirements
- Video dọc (Portrait 9:16):
  - `cropY = (bH * 0.62f).toInt()`
  - `cropHeight = (bH * 0.11f).toInt()` (vùng từ 62% đến 73%)
  - `cropX = (bW * 0.05f).toInt()`, `cropWidth = (bW * 0.90f).toInt()`
- Video ngang (Landscape 16:9):
  - `cropY = (bH * 0.78f).toInt()`
  - `cropHeight = (bH * 0.14f).toInt()` (vùng từ 78% đến 92%)
- Rotation Handling:
  - Kiểm tra `METADATA_KEY_VIDEO_ROTATION` để không bị hoán đổi chiều ngang/dọc khi video có cờ xoay 90/270 độ.

## Files to Modify
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoHardsubOcrExtractor.kt`

## Test Criteria
- Chạy script kiểm thử `test_crop.py` bắt trọn các câu thoại tiếng Trung (23+ detections trong 40s) và 0 lỗi.
