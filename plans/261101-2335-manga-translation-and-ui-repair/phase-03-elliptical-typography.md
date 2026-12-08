# Phase 03: Elliptical Layout & Manga Typography (Bố Cục Chữ Elip & Font Truyện Tranh)

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

## 1. Mục Tiêu (Objective)
- Khắc phục hiện tượng chữ tiếng Việt bị ép thành cột dọc hẹp 1-từ/dòng (như `Cái / Năm / Là / 20XX` hay `CH / ÀO! / !`).
- Triển khai thuật toán căn chữ hình elip (Elliptical Bubble Wrapping) phù hợp với bóng thoại truyện tranh.
- Tự động điều chỉnh kích cỡ font chữ (Adaptive Auto-fit Font Size) đảm bảo chữ hiển thị cân đối và sắc nét.

## 2. Yêu Cầu & Phân Tích (Requirements)

### A. Vấn đề hiện tại
- Chữ tiếng Nhật đọc dọc (Tate-gaki) tạo ra bounding box rất cao và hẹp (ví dụ: rộng 30px, cao 200px).
- Khi dịch sang tiếng Việt (đọc ngang):
  - Hàm `fitLines` cố gắng nhồi nhét câu tiếng Việt vào chiều rộng hẹp 30px -> mỗi dòng chỉ chứa được 1 từ ngắn, hoặc phải cắt đôi từ.
  - Văn bản đọc vô cùng phản cảm và khó chịu.

### B. Giải pháp thuật toán
1. **Chuẩn hóa tỷ lệ khung (Aspect Ratio Normalization for Horizontal Translation)**:
   - Khi dịch từ văn bản dọc (Vertical) sang ngang (Horizontal):
     - Tính diện tích vùng bóng thoại $A = \text{width} \times \text{height}$.
     - Chuyển đổi bounding box sang tỷ lệ ngang cân đối: $\text{targetAspectRatio} \approx 0.85 - 1.25$ (gần hình vuông hoặc oval tròn).
     - Mở rộng chiều ngang đối xứng quanh tâm `centerX` của bóng thoại.
2. **Căn lề elip (Elliptical Bubble Line Wrapping)**:
   - Trong bóng thoại tròn/oval, chiều rộng khả dụng tại dòng $i$ thay đổi theo công thức đường cong elip:
     $$W(y) = W_{\max} \times \sqrt{1 - \left(\frac{2(y - y_{\text{center}})}{H}\right)^2}$$
   - Các dòng ở giữa dài hơn, các dòng trên cùng và dưới cùng ngắn hơn.
   - Nhờ đó, chữ nằm trọn vẹn trong bóng thoại mà không bị tràn ra mép hoặc chạm vào nét viền cong.
3. **Typography & Font Fitting**:
   - Tự động tính toán cỡ chữ `textSize` bằng tìm kiếm nhị phân (Binary Search) sao cho toàn bộ câu vừa vặn với bóng thoại.
   - Khoảng cách dòng (`lineSpacing`) được căn chuẩn tỷ lệ 1.1x font size.

## 3. Các Tệp Cần Chỉnh Sửa
- `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOverlay.kt`: Triển khai lại `fitLines`, `wrap` và tính toán `bubbleRect`.

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Các câu tiếng Việt dài đọc tự nhiên theo chiều ngang trong bóng thoại oval.
- [ ] Không còn hiện tượng 1 từ / dòng bị xếp dọc thành cột.
- [ ] Cỡ chữ cân xứng, dễ đọc, không bị tràn ra ngoài bóng thoại.
