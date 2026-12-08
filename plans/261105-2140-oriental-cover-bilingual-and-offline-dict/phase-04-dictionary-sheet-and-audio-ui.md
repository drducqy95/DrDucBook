# Phase 04: UI Tra Từ Điển Đa Nguồn & Phát Âm Mẫu Audio/TTS

## 1. Mục Tiêu
- Nâng cấp toàn diện giao diện `DictSheet` (Material 3 Bottom Sheet) khi người dùng bôi đen từ/cụm từ trong lúc đọc sách và chọn "Tra từ".
- Tự động hiển thị các tab tương ứng với ngữ cảnh ngôn ngữ:
  - **Khi tra chữ Hán / từ tiếng Trung:**
    - Tab 1: **Hán Việt Toàn Diện** (Bộ thủ, tổng nét, lục thư, Thương Hiệt, Unicode, độ thông dụng, âm đọc khác Quan thoại/Nôm/Nhật/Hàn/Quảng Đông, các bài thơ Đường trích dẫn, các từ điển Thiều Chửu, Trần Văn Chánh, Nguyễn Quốc Hùng).
    - Tab 2: **Từ Điển Trung - Việt** (161k từ từ `star_trungviet`).
    - Tab 3: **Bách Khoa Wikipedia** (218k bài viết từ `Wikipedia`).
  - **Khi tra từ tiếng Anh:**
    - Tab 1: **Từ Điển Anh - Việt** (513k từ từ `SPDict` với phiên âm IPA, từ loại, định nghĩa, ví dụ câu, thành ngữ, lưu ý).
    - Tab 2: **Bách Khoa Wikipedia**.
  - **Khi tra từ tiếng Việt:**
    - Tab 1: **Từ Điển Việt - Anh / Giải Nghĩa** (từ `SPDict`).
    - Tab 2: **Bách Khoa Wikipedia** (bài viết bách khoa chi tiết).
- Nút loa 🔊 phát âm mẫu qua TTS cục bộ theo đúng locale (`Locale.CHINESE`, `Locale.US`, `Locale("vi", "VN")`).

---

## 2. Thiết Kế Giao Diện Chi Tiết (Material 3 Expressive)

### 2.1. Thẻ Từ Vựng & Nút Phát Âm
- **Tiêu đề từ:** Chữ to, rõ ràng, hiển thị font chữ đặc trưng tương ứng với ngôn ngữ.
- **Nút loa nghe phát âm (🔊):** Nằm ngay cạnh từ vựng và phiên âm IPA / Pinyin. Khi bấm vào, kích hoạt TTS phát âm chuẩn xác.

### 2.2. Trình Bày Tab Hán Việt Toàn Diện
- **Hộp thông số Hán tự:**
  - Lưới hiển thị: Tổng nét | Bộ thủ (+ số nét) | Lục thư | Thương Hiệt | Mã Unicode | Độ thông dụng cổ & hiện đại.
- **Hộp âm đọc đa ngôn ngữ:**
  - Quan thoại (pinyin kèm thanh điệu) | Âm Nôm | Âm Nhật (Onyomi, Kunyomi) | Âm Hàn | Âm Quảng Đông.
- **Hộp thơ trích dẫn:**
  - Danh sách thơ Đường, thơ cổ điển (Lý Bạch, Đỗ Phủ, Trần Nhân Tông, Hồ Xuân Hương...) minh họa vị trí và cách dùng chữ trong văn học cổ.
- **Hộp các từ điển chuyên sâu:**
  - Phân mục chuyển đổi nhanh: Từ điển phổ thông, Từ điển trích dẫn, Thiều Chửu, Trần Văn Chánh, Nguyễn Quốc Hùng.

### 2.3. Trình Bày Tab Anh - Việt (`SPDict`)
- Badge từ loại nổi bật: `[Danh từ]`, `[Tính từ]`, `[Động từ]`, `[Thán từ]`.
- Khối định nghĩa phân cấp rõ ràng.
- Khối câu ví dụ song ngữ Anh - Việt với icon trích dẫn.
- Khối thành ngữ & cụm từ đặc trưng (Phrases & Idioms).
- Khối lưu ý ngữ pháp & phân biệt từ tương đồng (Usage notes).

### 2.4. Trình Bày Tab Wikipedia
- Hiển thị bài viết bách khoa với định dạng Markdown / Rich HTML (hỗ trợ bảng biểu, đề mục, chú thích).
- Giúp người đọc hiểu ngay các kiến thức văn hóa, lịch sử, tu chân, địa danh mà truyện đề cập.
