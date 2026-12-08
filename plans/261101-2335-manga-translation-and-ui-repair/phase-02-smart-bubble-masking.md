# Phase 02: Smart Bubble Masking & Clean Inpainting (Tẩy Nền Tự Nhiên & Xóa Viền Giả Tạo)

Status: ⬜ Pending
Dependencies: Phase 01

## 1. Mục Tiêu (Objective)
- Chấm dứt tình trạng vẽ các hình chữ nhật trắng viền đen thô kệch đè lên mặt nhân vật và tranh vẽ.
- Xóa bỏ hoàn toàn nét viền đen giả tạo (`strokePaint`) quanh bóng thoại vì bản vẽ manga gốc đã có sẵn viền nét vẽ.
- Áp dụng cơ chế tẩy nền thông minh (Background Sampling) để hòa quyện bản dịch tự nhiên vào trang truyện.

## 2. Yêu Cầu & Phân Tích (Requirements)

### A. Vấn đề hiện tại
- `MangaTranslationOverlay.kt` luôn vẽ:
  ```kotlin
  canvas.drawRoundRect(bubbleRect, rx, rx, backgroundPaint) // Trắng đặc 0xFFFFFFFF
  canvas.drawRoundRect(bubbleRect, rx, rx, strokePaint)     // Viền đen Color.argb(160, 40, 40, 40)
  ```
- Kết quả:
  - Khi có nhiều hộp cạnh nhau: Các hình chữ nhật viền đen đè chồng chéo lên nhau trông như bảng lỗi phần mềm.
  - Chữ gốc tiếng Anh ở các góc không được che kín hoặc bị thò ra ngoài.
  - Ở trang bản quyền / tranh minh họa, các khối chữ nhật trắng che kín cả đầu và cơ thể nhân vật.

### B. Giải pháp
1. **Loại bỏ viền đen giả tạo (`strokePaint`)**:
   - Bóng thoại trong Manga đã được tác giả vẽ viền sẵn. Việc app vẽ thêm một viền đen hình chữ nhật là nguyên nhân chính khiến giao diện bị "lỗi bố cục".
   - Loại bỏ lệnh vẽ `strokePaint` cho các bóng thoại thông thường.
2. **Che nền thông minh (Masking)**:
   - Với bóng thoại trắng: Mở rộng vùng che (outset padding) một cách mượt mà theo hình dáng bounding box của cụm text để phủ sạch chữ gốc tiếng Anh/Nhật.
   - Thêm bo góc mềm mại (`CornerRadius = min(width, height) * 0.45f` để tạo hình elip/oval tự nhiên của bóng thoại manga thay vì góc nhọn thô).
3. **Phân biệt chữ trong bóng thoại vs Chữ tự do trên tranh (Free-floating Text / SFX)**:
   - Nếu vùng chữ không có nền trắng (ví dụ: chữ hiệu ứng âm thanh SFX, chữ dẫn chuyện trên bầu trời/mái nhà):
     - KHÔNG vẽ hộp nền trắng che tranh.
     - Vẽ trực tiếp chữ với hiệu ứng **Comic Stroke** (Chữ trắng viền đen hoặc chữ đen viền trắng) để người đọc nhìn rõ chữ mà tranh vẽ bên dưới không bị mất.

## 3. Các Tệp Cần Chỉnh Sửa
- `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOverlay.kt`: Sửa hàm `drawTranslation`.
- `app/src/main/java/io/legado/app/domain/manga/MangaTranslationModels.kt`: Bổ sung thông tin phân loại vùng text (`isSpeechBubble`, `hasSolidBackground`).

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Không còn thấy các khung viền chữ nhật màu đen bao quanh chữ dịch.
- [ ] Chữ gốc tiếng Anh được che phủ hoàn toàn, không bị lộ chữ cũ bên dưới.
- [ ] Tranh vẽ không bị các mảng trắng vuông vức che khuất mặt và cơ thể nhân vật.
