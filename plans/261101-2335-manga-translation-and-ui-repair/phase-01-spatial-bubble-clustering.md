# Phase 01: Spatial 2D Bubble Clustering (Gom Cụm Bóng Thoại 2D Thông Minh)

Status: ⬜ Pending
Dependencies: None

## 1. Mục Tiêu (Objective)
- Khắc phục triệt để hiện tượng 1 bóng thoại bị vỡ thành nhiều mảnh hộp rời rạc.
- Gom toàn bộ các dòng chữ thuộc cùng một bóng thoại thành duy nhất 1 `MangaBubbleRegion`.
- Ghép các dòng chữ theo thứ tự đọc tự nhiên để gửi toàn bộ câu hoàn chỉnh qua Translation Engine (Quick Translator, AI Router, ML Kit), mang lại bản dịch chuẩn nghĩa và mượt mà.

## 2. Yêu Cầu & Phân Tích (Requirements)

### A. Vấn đề hiện tại
- `MangaOcrRepository.kt`: Lấy từng line từ ML Kit hoặc từng bounding box từ PaddleOCR làm `MangaTextBlock`.
- `MangaReadingOrder.kt`: Gom cụm bằng vòng lặp greedy 1-pass tuần tự theo `readingOrder`. Nếu 2 dòng có tỷ lệ chiều rộng khác biệt (`maxWidth / minWidth > 3.2f`) hoặc bị một dòng khác xen giữa, thuật toán từ chối gom cụm.
- Hậu quả: Câu bị xé thành:
  - Mảnh 1: "Một phần là do bọn họ"
  - Mảnh 2: "Vô cùng to lớn Tính linh hoạt Ordermaids"
  - Mảnh 3: "Chúng lập tức trở thành hiện tượng toàn cầu."

### B. Giải pháp thuật toán mới
1. **Spatial Proximity & 2D IoU Graph**:
   - Sử dụng thuật toán đồ thị liên kết không gian (Connected Components trên 2D Bounding Boxes):
     - Tính khoảng cách Euclid giữa các bounding box.
     - Hai dòng text thuộc cùng 1 bóng thoại nếu:
       - Khoảng cách dọc (vertical gap) $\le 1.8 \times$ chiều cao dòng.
       - Độ phủ ngang (horizontal overlap) $> 0$ HOẶC khoảng cách tâm X nằm trong phạm vi bóng thoại.
       - Hoặc có bounding box bao quanh nhau.
2. **Loại bỏ điều kiện cứng nhắc**:
   - Bỏ giới hạn `maxWidth / minWidth > 3.2f` vì trong manga có rất nhiều từ ngắn đứng một mình trên/dưới dòng dài.
3. **Thứ tự đọc trong bóng thoại (Reading Order Inside Bubble)**:
   - Văn bản tiếng Anh / Latin: sắp xếp từ trên xuống dưới (Top-to-Bottom).
   - Văn bản tiếng Nhật (Tate-gaki): sắp xếp từ phải sang trái, từ trên xuống dưới (Right-to-Left, Top-to-Bottom).
   - Nối các dòng bằng dấu cách (tiếng Anh) hoặc nối liền không dấu cách (tiếng Nhật/Trung).

## 3. Các Tệp Cần Chỉnh Sửa
- `app/src/main/java/io/legado/app/domain/manga/MangaTranslationModels.kt`: Cập nhật `MangaReadingOrder.groupIntoBubbles` và `belongsToSameBubble`.
- `app/src/main/java/io/legado/app/data/repository/MangaOcrRepository.kt`: Tối ưu hóa việc trích xuất khối văn bản (text blocks vs lines).

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Mở trang truyện tranh chương 1 trang 3 & trang 6, toàn bộ câu thoại trong bóng thoại của Ordermaids gom thành 1 hộp duy nhất.
- [ ] Không còn hiện tượng các câu chữ bị xé nhỏ thành `Cái / Năm / Là / 20XX` hay `CH / ÀO!`.
- [ ] Dịch văn bản thể hiện nghĩa trọn vẹn và liền mạch.
