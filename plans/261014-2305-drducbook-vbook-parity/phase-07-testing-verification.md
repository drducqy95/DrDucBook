# Phase 07: Testing, Non-Regression & Dual Engine Coexistence Assurance

- **Mã phase:** `PHASE-07`
- **Trạng thái:** ⬜ Pending
- **Độ ưu tiên:** Cao (Quality Assurance)
- **Mục tiêu:** Kiểm thử toàn diện tất cả các tính năng đã nâng cấp: VBook runtime 1.0.9, Hệ thống quét NER, Tối ưu hóa QT Engine (Chất lượng & Tốc độ), UI Model Hub mới và bảo toàn 100% tính năng Legado BookSource song hành.

---

## 1. PHẠM VI KIỂM THỬ (TEST MATRIX)

### 1.1. Kiểm thử Runtime VBook Extension
- [ ] Giải mã thành công nguồn vBook có mã hóa DRM Native V1 & V2.
- [ ] Chạy mượt mà script extension truyện chữ và truyện tranh manga có ghép ảnh xáo trộn (Graphics2D).
- [ ] Tự động vượt Cloudflare ngầm qua Headless Browser.

### 1.2. Kiểm thử NER & Bộ nhớ Dịch
- [ ] Quét và phân loại chính xác 6 nhóm thực thể: Nhân vật, Thế lực, Địa danh, Công pháp, Pháp bảo và Tên ngoại quốc.
- [ ] Tách chính xác tước hiệu/danh xưng khỏi tên phương Tây (ví dụ: `梅杰夫大师` $\rightarrow$ `đại sư Medvedev`).
- [ ] Bấm lưu vào Story Memory cập nhật ngay lập tức vào bản dịch hiện tại.

### 1.3. Kiểm thử QT Engine (Chất lượng & Tốc độ)
- [ ] Bóc tách và định dạng chính xác số chương Hán tự phức tạp (`第一百二十四章`, `第壹佰貳拾章`) sang số Ả Rập và tiêu đề chuẩn tiếng Việt.
- [ ] Hỗ trợ chuyển đổi nguồn Phồn thể sang Giản thể tự động mượt mà.
- [ ] Benchmark thời gian dịch cả chương truyện: giảm $\ge 50\%$ thời gian dịch qua Parallel Coroutines Chunking.
- [ ] Bộ nhớ đệm `globalShortPhraseCache` hoạt động chính xác, không gây rò rỉ RAM hay lỗi đa luồng.

### 1.4. Kiểm thử UI Cài đặt & Quản lý Mô hình (Chuẩn Hình 3)
- [ ] Kiểm tra menu Cài đặt chính có mục "Cài đặt TTS & Giọng đọc".
- [ ] Kiểm tra giao diện Quản lý mô hình hiển thị đúng phong cách Hình 3 (Avatar VI/ZH, thẻ tags DrDucBook, nút tải tròn tím).
- [ ] Xác nhận không còn tên file `.zip` hay mã SHA-256 rườm rà; tuyệt đối không dùng tag `VMODEL`.
- [ ] Tải thử một mô hình giọng đọc Piper và thử phát âm thanh thành công.

### 1.5. Kiểm thử Bảo toàn Tính Song hành Legado (Non-Regression)
- [ ] Mở đọc và tìm kiếm các nguồn Legado BookSource JSON thuần: hoạt động bình thường 100%, không ảnh hưởng logic cũ.
- [ ] Kệ sách hỗn hợp (vừa có sách Legado vừa có sách vBook): đọc, đánh dấu, đồng bộ trơn tru.

---

## 2. KẾT QUẢ NGHIỆM THU CUỐI CÙNG
- [ ] Lệnh compile Kotlin thành công: `.\gradlew.bat :app:compileAppDebugKotlin`.
- [ ] Toàn bộ unit tests pass: `.\gradlew.bat test`.
- [ ] Build APK debug thử nghiệm trên thiết bị.
