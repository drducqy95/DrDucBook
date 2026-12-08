# Phase 02: Realtime Manga OCR & Clustering (Chuẩn Vbook e2d)

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Thay thế Google ML Kit trong `MangaOcrRepository.kt` bằng engine Alibaba MNN PaddleOCR siêu tốc, đồng thời tích hợp thuật toán gom cụm bóng thoại (`bubble clustering`) và xác định thứ tự đọc manga của Vbook (`e2d.java`), đưa thời gian OCR từ 2-3s xuống <100ms.

## Requirements

### Functional
- [ ] Tái cấu trúc `MangaOcrRepository.kt`:
  - Trích xuất mảng ARGB `IntArray` từ `Bitmap` (sử dụng `bitmap.getPixels(...)` hoặc hàm tối ưu bộ nhớ).
  - Khởi tạo `PaddleOcrNative` với 4 luồng CPU (`numThreads = 4`, `maxSideLen = 1800`).
  - Gọi `nativeDetect(handle, argb, width, height)` để nhận chuỗi JSON kết quả.
  - Phân tích JSON trả về danh sách các `q9c(corners, text, score, angle)`.
- [ ] Cài đặt thuật toán gom cụm bóng thoại (`bubble clustering` theo chuẩn Vbook `e2d.java`):
  - Phân loại chữ dọc (`vertical`) và chữ ngang (`horizontal`) dựa trên cờ góc/tỷ lệ khung nhận dạng.
  - Với các dòng chữ cùng nằm trong 1 bóng thoại:
    - Kiểm tra độ giao thoa chiều ngang/dọc: `Math.min(b1.bottom, b2.bottom) - Math.max(b1.top, b2.top) <= minHeight * 0.5f`.
    - Khoảng cách dòng: `distance < 2.0f * lineHeight`.
    - Hợp nhất thành một khối bóng thoại duy nhất (`MangaBubbleRegion`), không bị ngắt vụn từng chữ.
- [ ] Tự động phát hiện trang đôi (Double Page):
  - Kiểm tra tỷ lệ chiều rộng / chiều cao: nếu trang truyện dạng đôi, tự động tách đôi tại trục giữa `width / 2` để xếp thứ tự đọc đúng cho từng nửa trang.
- [ ] Sắp xếp thứ tự đọc (Reading Order):
  - Hỗ trợ Right-to-Left (Manga Nhật, Manhua Trung) và Left-to-Right (Webtoon, Manhwa Hàn).
- [ ] Phối hợp với `QuickTranslationGateway`:
  - Sau khi OCR xong trong ~60-90ms, chuyển thẳng qua QuickTranslator (từ điển Hán Việt / Vietphrase nội bộ trong ~5ms).
  - Toàn bộ chu trình từ lúc ảnh hiển thị tới khi vẽ bản dịch chỉ mất **<150ms** -> đạt trải nghiệm cuộn truyện dịch tức thì (realtime).

### Non-Functional
- Tốc độ xử lý OCR < 100ms/trang trên điện thoại tầm trung / giả lập.
- Không phụ thuộc vào Google Play Services hay kết nối Internet.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/data/repository/MangaOcrRepository.kt`
- `app/src/main/java/io/legado/app/domain/manga/MangaReadingOrder.kt`
- `app/src/main/java/io/legado/app/domain/manga/MangaTranslationModels.kt`
