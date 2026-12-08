# Phase 02: Đại Tu fitLines & Multi-tier Adaptive Typography

## 1. Mục Tiêu
- Sửa lỗi nghiêm trọng nhất: Biến `best` bị giữ nguyên là `listOf(text)` khi câu dài vượt quá chiều cao bóng thoại, khiến toàn bộ câu biến thành một dòng duy nhất dài hàng nghìn pixel văng ra ngoài khung tranh.
- Tạo cơ chế tự động co giãn cỡ chữ thông minh (Adaptive Multi-tier Typography) dựa trên tỷ lệ diện tích và hình dạng bóng thoại.

## 2. Chi Tiết Thực Thi

### 2.1 Sửa Lỗi Cốt Lõi Trong `fitLines` (`MangaTranslationOverlay.kt`)
- **Thay đổi khởi tạo**:
  ```kotlin
  // KHÔNG BAO GIỜ khởi tạo best = listOf(text)
  // Luôn khởi tạo best = wrapElliptical(text, width) tại minSize
  textPaint.textSize = minSize
  var best = wrapElliptical(text, width)
  ```
- **Xử lý khi text vẫn quá cao ở `minSize` (Multi-tier Downscale)**:
  - Nếu `best.size * textPaint.fontSpacing > height`:
    - Cho phép hạ tiếp `fontSize` xuống mức đọc được tối thiểu (ví dụ: `floorSize = (minSize * 0.65f).coerceAtLeast(8f * displayScaledDensity)`).
    - Tính tỷ lệ diện tích ước lượng: $\text{areaFactor} = \sqrt{\frac{\text{height}}{\text{lines.size} \times \text{fontSpacing}}}$.
    - Giảm `fontSize` theo `areaFactor` để toàn bộ text vừa khít chiều cao bóng thoại.
- **Bảo vệ ngắt dòng chặt chẽ**:
  - Nếu sau khi giảm kích thước vẫn còn từ quá dài, sử dụng `splitWordToWidth` để ngắt từ có gạch nối (`-`) hoặc ngắt mềm, tuyệt đối không để bất kỳ dòng nào có độ rộng vượt quá `bubbleRect.width() - padding * 2`.

### 2.2 Tối Ưu Hóa `wrapElliptical` Cho Tiếng Việt Ngang
- Đối với bóng thoại tròn hoặc elip đứng, các dòng trên cùng và dưới cùng bị hẹp hơn dòng ở giữa.
- Công thức giới hạn độ rộng từng dòng $i$:
  $$\text{limit}(i) = \text{maxWidth} \times \sqrt{1 - \left(\frac{i - \text{mid}}{\text{mid} + 0.5}\right)^2 \times 0.40}$$
- Đảm bảo các từ tiếng Việt không bị ngắt cụt một từ một dòng kỳ dị.

## 3. Tiêu Chí Nghiệm Thu (Acceptance Criteria)
- [ ] Câu dài 65 ký tự như *"Hắn không bao giờ nghĩ chúng sẽ mọc nhanh như vậy chỉ sau một đêm."* tự động ngắt thành 4-5 dòng gọn gàng bên trong bóng thoại.
- [ ] Không có bất kỳ dòng chữ nào văng ra ngoài lề trái hoặc đâm xuyên ra ngoài panel tranh.
- [ ] Cỡ chữ hài hòa, rõ nét, dễ đọc trên màn hình điện thoại.
