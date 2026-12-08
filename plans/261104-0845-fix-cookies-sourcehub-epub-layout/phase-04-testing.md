# Phase 04: Kế Hoạch Kiểm Thử & Xác Minh Hồi Quy

## 1. Unit Testing
1. **Kiểm thử Cookie Parser (`CookieJsonParserTest.kt`):**
   - Test JSON cookie từ extension Cookie-Editor cho ChatGPT (mảng chứa `__Secure-next-auth.session-token` và `accessToken`).
   - Test JSON cookie Gemini (`__Secure-1PSID`, `__Secure-1PSIDTS`).
   - Test JSON cookie DeepSeek với chuỗi URL-encoded `userToken=%7B%22value%22%3A%22test_token%22%7D` -> trích xuất chính xác `test_token`.
2. **Kiểm thử Regex Mục Lục Tiếng Việt (`TxtTocRuleVietnameseTest.kt`):**
   - Test các trường hợp đầu chương tiếng Việt:
     - `"Chương 1: Khởi đầu mới"`
     - `"Chương 102 - Biến cố"`
     - `"Hồi thứ mười: Gia Cát Lượng xuất sơn"`
     - `"Quyển 3: Ma pháp giới"`
     - `"Ngoại truyện: Ký ức tuổi thơ"`
     - `"Lời mở đầu"`
   - Đảm bảo tỷ lệ khớp 100%, không bị fallback sang chia nhỏ 10KB `第1章(1)`.
3. **Kiểm thử Bảo Toàn Thẻ `<usehtml>` & Bố Cục EPUB (`ContentProcessorEpubTest.kt`):**
   - Test văn bản chứa `<usehtml><p class="dropcap">...</p></usehtml>` qua `ContentProcessor`:
     - Kiểm tra kết quả không bị chèn tiền tố `\u3000\u3000`.
   - Test trong `TextChapterLayout`: kiểm tra điều kiện phát hiện `<usehtml>` hoạt động ngay cả khi có khoảng trắng xung quanh.

---

## 2. Compile Verification
- Chạy lệnh Gradle kiểm tra biên dịch Kotlin:
  ```bash
  .\gradlew.bat :app:compileAppDebugKotlin
  ```
- Đảm bảo 0 warning mới, 0 error.

---

## 3. Manual Scenario Checklist
- [ ] Mở tab "Dán Cookie / Token" trong Web Login Sheet -> Bấm "Chọn tệp JSON" -> Chọn file cookies.json -> Xem dữ liệu tự nạp.
- [ ] Nhập cookie DeepSeek Web -> Kiểm tra kết nối AI Router thành công.
- [ ] Vào "Kho nguồn trực tuyến" -> Bấm icon trình duyệt ngoài -> Mở chính xác website YCKCEO/MiaoGongZi.
- [ ] Nhập file EPUB ngoài có thiết kế Drop Cap và thơ ca -> Đọc sách -> Bố cục hiển thị đúng theo tác giả, không vỡ layout, không hiện thẻ HTML thô.
- [ ] Nhập file TXT tiếng Việt ngoài -> Kiểm tra danh sách chương tự động nhận dạng "Chương 1, Chương 2...", không bị "第1章(1)".
