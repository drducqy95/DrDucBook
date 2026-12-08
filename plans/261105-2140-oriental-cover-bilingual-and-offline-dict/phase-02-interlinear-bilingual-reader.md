# Phase 02: Interlinear Bilingual Reader Layout

## 1. Mục Tiêu
- Bổ sung chế độ đọc song ngữ đối chiếu liên dòng (Interlinear Bilingual Reading).
- Định dạng hiển thị: Câu gốc cỡ chữ nhỏ (khoảng 55-60% cỡ chữ dịch, màu dịu mắt) nằm ngay phía trên câu dịch, xen kẽ tự nhiên trong khoảng cách giữa hai dòng dịch.

## 2. Các Bước Thực Hiện
1. **Mở Rộng Model & Cấu Hình Đọc Sách:**
   - Bổ sung `bilingualReadingEnabled: Boolean` trong cấu hình sách (`Book.config`) hoặc `ReaderContentMode.BILINGUAL_INTERLINEAR`.
   - Bổ sung công tắc bật/tắt chế độ Đọc Song Ngữ trong menu đọc sách `ReadBookMenuBar.kt` (mục Cài đặt Dịch thuật / Đọc sách).
2. **Thuật Toán Ghép Đối Chiếu Câu Gốc & Câu Dịch:**
   - Trong `ReadBook.kt` khi load nội dung chương:
     - Nếu đang bật chế độ song ngữ và chương đã có bản dịch:
     - Tách đoạn và câu của văn bản gốc (`originalContent`) và bản dịch (`translatedContent`).
     - Ghép từng cặp câu gốc - câu dịch thành khối HTML liên dòng:
       ```html
       <p class="bilingual-p" style="margin-bottom: 12px;">
         <span style="font-size: 0.6em; color: #78909c; display: block; line-height: 1.2;">{câu_gốc}</span>
         <span style="font-size: 1.0em; line-height: 1.5;">{câu_dịch}</span>
       </p>
       ```
     - Đóng gói nội dung bằng tiền tố `<usehtml>` để trình bày qua bộ xử lý HTML của engine đọc sách.
3. **Tương Thích Phân Trang trong `TextChapterLayout.kt`:**
   - Đảm bảo `setTypeHtml` tính toán đúng khoảng cách dòng (line spacing) và chiều cao khối văn bản để ngắt trang chính xác, không bị đè chữ.
