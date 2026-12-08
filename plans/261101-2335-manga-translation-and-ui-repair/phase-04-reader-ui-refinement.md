# Phase 04: Reader UI Refinement & Cleanup (Dọn Dẹp Rác UI & Tinh Chỉnh Khung Đọc)

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03

## 1. Mục Tiêu (Objective)
- Xóa bỏ hộp trạng thái `"translating 12/22"` bị vẽ chết cứng giữa trang truyện.
- Khắc phục lỗi thanh chân trang (Footer "Chapter 1 Trang 3/40...") và viền trang trước đè lên tranh truyện.
- Tối ưu hóa trải nghiệm đọc truyện tranh mượt mà, không bị giật lag khi cuộn trang (Recycler / Pager).

## 2. Yêu Cầu & Phân Tích (Requirements)

### A. Vấn đề hiện tại
- `MangaTranslationOverlay.kt`: Hàm `drawStatus(canvas, status, errorText != null)` vẽ trực tiếp một hình chữ nhật đen với dòng chữ `translating 12/22` ngay tại vị trí `padding = 10f` của canvas, tức là đè thẳng lên bức tranh và nhân vật!
- Khi người dùng đang đọc, cục màu đen này nằm đè lên tranh cho đến khi trang dịch xong (hoặc thậm chí kẹt lại nếu có lỗi nhỏ).
- Thanh Footer của Manga Reader nằm ở sát đáy màn hình nhưng không có vùng đệm an toàn, khiến số trang và thời gian đè lên các bóng thoại ở cuối trang truyện.

### B. Giải pháp
1. **Di dời Status Indicator**:
   - Loại bỏ việc vẽ `drawStatus` trực tiếp lên `Canvas` của tranh truyện.
   - Chuyển trạng thái tiến trình dịch sang một thanh hiển thị tinh tế (Subtle Linear Progress Bar hoặc Badge nhỏ) ở góc trên màn hình hoặc trên thanh TopBar điều khiển.
   - Khi hoàn thành dịch, tự động ẩn đi hoàn toàn.
2. **Padding Chân Trang & Seam Boundaries**:
   - Tinh chỉnh `MangaFooterSettingDialog` / `MangaVH` để đảm bảo vùng hiển thị trang truyện không bị Footer che khuất.
   - Dọn sạch các bóng thoại của trang cũ khi cuộn sang trang mới, tránh hiện tượng hộp dịch của trang trước vương lại ở mép trang sau.

## 3. Các Tệp Cần Chỉnh Sửa
- `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOverlay.kt`: Bỏ `drawStatus` đè giữa canvas.
- `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOverlayController.kt`: Quản lý hiển thị tiến trình dịch nhẹ nhàng.
- `app/src/main/java/io/legado/app/ui/book/manga/ReadMangaActivity.kt`: Tinh chỉnh Footer padding.

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Màn hình đọc truyện hoàn toàn sạch sẽ, không có bất kỳ hộp đen `"translating X/Y"` nào đè lên tranh.
- [ ] Footer và header không che mất nội dung truyện ở 2 mép trên/dưới.
- [ ] Cuộn truyện mượt mà, chuyển trang liền mạch không bị sót hộp thoại cũ.
