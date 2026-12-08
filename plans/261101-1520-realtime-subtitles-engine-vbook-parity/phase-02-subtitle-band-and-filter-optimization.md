# Phase 02: Tối Ưu Vùng Quét Phụ Đề & Bộ Lọc Thoại (Đạt Đầy Đủ Phụ Đề Như Vbook)

## Mục Tiêu
Khắc phục lỗi "không lấy được đủ phụ đề" bằng cách mở rộng vùng crop bao trọn dải đáy màn hình và nới lỏng bộ lọc câu thoại ngắn.

## Phân Tích Kỹ Thuật
1. **Vùng Subtitle Band**:
   - Hiện tại: `aspectRatio < 0.75f -> listOf(0.05f, 0.90f, 0.60f, 0.17f)`. Chiều cao chỉ rộng 17% (từ 60% đến 77% chiều cao video).
   - Vbook & các video ngắn drama đặt phụ đề ở khoảng 75% - 93%. Khoảng quét cũ bị cụt và bỏ sót toàn bộ phụ đề ở đáy!
   - Điều chỉnh:
     - Video dọc (Portrait, tỷ lệ < 0.85f): Crop Y từ **`0.62f`** đến **`0.95f`** (rộng 33% chiều cao, chiều rộng `0.04f` đến `0.92f`).
     - Video ngang (Landscape, tỷ lệ > 1.3f): Crop Y từ **`0.68f`** đến **`0.96f`**.
2. **Bộ Lọc Thoại Ngắn**:
   - Trong `isGarbageOcrNoise`: hiện tại quy định `if (cjkCount < 2) return true`.
   - Cần sửa lại: Nếu câu có 1 ký tự CJK, chỉ chấp nhận nếu điểm tin cậy OCR `score >= 0.70` (lấy từ PaddleOCR) hoặc ký tự nằm trong tập các từ thoại phổ biến ("对", "是", "好", "不", "看", "走", "等", "喂", "谁", "你", "我", "他", "啊", "嗯", "行", "快").
3. **Gắn PaddleOCR MNN Native vào toàn diện**:
   - Thay thế các đoạn gọi Google ML Kit (`recognizer.process`) trong cả `MediaCodec` lẫn `Retriever` bằng `PaddleOcrNative.nativeDetectAndRecogFromPixels` hoặc `nativeDetect`.

## Tasks Cụ Thể
- [ ] Task 2.1: Cập nhật thông số crop trong `VideoHardsubOcrExtractor.kt` và `VideoRealtimeSubtitlePipeliner.kt` theo chuẩn mở rộng (0.62f - 0.95f).
- [ ] Task 2.2: Tinh chỉnh hàm `isGarbageOcrNoise` để không loại bỏ các câu thoại 1 chữ hợp lệ.
- [ ] Task 2.3: Đảm bảo PaddleOCR MNN được ưu tiên sử dụng trên toàn bộ các phương thức bóc tách frame.
