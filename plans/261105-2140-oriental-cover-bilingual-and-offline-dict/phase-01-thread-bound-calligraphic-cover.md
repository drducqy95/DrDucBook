# Phase 01: Thread-Bound Calligraphic Book Cover Generator

## 1. Mục Tiêu
- Thay thế ảnh bìa mặc định cho tất cả các sách chưa có bìa trong thư viện bằng ảnh sách chỉ khâu xanh cổ điển (oriental thread-bound book cover).
- In chữ thư pháp dọc theo 2 khung cố định:
  - **Ô to (Tên Sách):** Tọa độ X = 62.1% - 82.5%, Y = 10.7% - 60.4%.
  - **Ô nhỏ (Tác Giả):** Tọa độ X = 87.3% - 94.4%, Y = 53.0% - 79.7%.
- Hỗ trợ dịch tự động tên sách và tác giả sang tiếng Việt nếu đang bật chế độ dịch UI (`TranslateDynamicUiTextUseCase`).

## 2. Các Bước Thực Hiện
1. **Chuẩn bị Asset Bìa:**
   - Đưa hình ảnh bìa mẫu vào thư mục `app/src/main/assets/covers/cover_oriental_thread_bound.png` (hoặc `res/drawable/`).
   - Cung cấp font thư pháp tiếng Việt chuẩn Unicode tại `app/src/main/assets/font/calligraphy_vietnamese.ttf`.
2. **Logic Sinh Bìa trong `BookCover.kt`:**
   - Xây dựng hàm `generateOrientalDefaultCoverBitmap(book: Book, width: Int, height: Int): Bitmap`.
   - Lấy tên sách: Nếu `name` chứa chữ Hán/ngoại ngữ và có cache dịch UI thì lấy tên dịch, ngược lại lấy tên gốc.
   - Lấy tên tác giả: Tương tự.
   - Sử dụng `Typeface.createFromAsset` để áp dụng font thư pháp.
   - Căn chỉnh văn bản theo chiều dọc: Nếu tên dài thì chia làm 2 cột dọc từ phải sang trái.
3. **Cập nhật UI Views & Compose:**
   - `CoilBookCover.kt`: Trong `CoverTextOverlay`, chuyển sang vẽ chữ thư pháp dọc theo đúng tỷ lệ tọa độ của 2 ô.
   - `CoverImageView.kt`: Cập nhật `drawNameAuthor` để vẽ bìa chỉ khâu cổ và chữ thư pháp dọc.
4. **Kiểm tra biên dịch:** Đảm bảo compile sạch không có lỗi.
