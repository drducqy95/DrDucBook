# Phase 01: Tối ưu Pipeline OCR Truyện Tranh & Thuật toán e2d

Status: ⬜ Pending
Dependencies: None

## Objective
Loại bỏ hoàn toàn nút thắt cổ chai nén PNG 100% khi đọc truyện tranh, kích hoạt model MNN sẵn sàng ngay từ trang đầu, và triển khai thuật toán gom cụm bóng thoại `e2d.java` của Vbook thay cho thuật toán gom dòng cũ.

## Implementation Steps
1. [ ] **Preload MNN Model**:
   - Trong `ReadMangaActivity.kt`, khi mở đọc truyện tranh, gọi ngầm `offlineModelManager.ensureOcrModel()` trong background scope để giải nén sẵn `det.mnn`, `rec.mnn`, `keys.txt`.
2. [ ] **Tối ưu truyền dữ liệu Bitmap/Bytes**:
   - Sửa `MangaTranslationOverlayController.kt`: thay thế `source.compress(Bitmap.CompressFormat.PNG, 100, output)` bằng `source.compress(Bitmap.CompressFormat.JPEG, 85, output)` hoặc trích xuất trực tiếp `IntArray` ARGB khi gọi qua MNN để giảm thời gian xử lý ảnh từ 500ms xuống <30ms.
3. [ ] **Thuật toán gom cụm bóng thoại `e2d`**:
   - Cập nhật `MangaReadingOrder.groupIntoBubbles` theo thuật toán `e2d.java` của Vbook:
     - Phân tách dòng chữ đứng (vertical) và ngang (horizontal).
     - Điều kiện gom cụm dòng ngang: độ lệch tâm trục dọc nhỏ hơn chiều cao dòng và khoảng cách dòng `< 2.0 * line_height`.
     - Phân đoạn tách trang đôi nếu kích thước ảnh lớn và chữ phân bố hai bên mép.
4. [ ] **Cập nhật OCR Version Key**:
   - Đổi `OCR_VERSION` trong `MangaTranslationOverlayController.kt` sang `"mnn-vbook-v1-2026-11"` để làm mới bộ nhớ đệm cache và phân biệt với ML Kit cũ.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/book/manga/ReadMangaActivity.kt`
- `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOverlayController.kt`
- `app/src/main/java/io/legado/app/domain/manga/MangaTranslationModels.kt`
- `app/src/main/java/io/legado/app/data/repository/MangaOcrRepository.kt`

## Test Criteria
- Không còn bị trễ nén PNG 500ms.
- Model MNN nạp ngay từ trang đầu tiên mà không fallback sang ML Kit.
- Bóc tách và gom cụm bóng thoại truyện tranh chính xác, không ghép nhầm hai câu thoại ở hai bên panel.
