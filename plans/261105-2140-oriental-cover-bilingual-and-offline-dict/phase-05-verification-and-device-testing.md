# Phase 05: Build, Cài Đặt Lên Thiết Bị Thật & Kiểm Thử

## 1. Mục Tiêu
- Kiểm tra tính toàn vẹn của mã nguồn qua biên dịch `:app:compileAppDebugKotlin`.
- Đóng gói APK `:app:assembleAppDebug`.
- Cài đặt APK lên thiết bị thật Huawei Nova 12 SE (`2FK0224429001286`) qua `adb install -r`.
- Thực hiện kiểm chứng trực quan trên thiết bị thật.

## 2. Kịch Bản Kiểm Thử (Test Scenarios)
1. **Kiểm Thử Ảnh Bìa Chỉ Khâu Cổ:**
   - Mở app, kiểm tra các sách không có ảnh bìa trên kệ sách (Bookshelf) và màn hình thông tin sách (BookInfo).
   - Xác nhận nền bìa sách chỉ khâu xanh cổ điển hiển thị chuẩn xác.
   - Xác nhận Tên Sách nằm trọn trong ô to với font chữ thư pháp cổ điển. Nếu là sách tiếng nước ngoài có dịch UI, hiển thị tên sách tiếng Việt đã dịch.
   - Xác nhận Tên Tác Giả nằm trọn trong ô nhỏ với font chữ thư pháp cổ điển.
2. **Kiểm Thử Chế Độ Đọc Song Ngữ:**
   - Mở một cuốn sách đã dịch (hoặc truyện chữ nước ngoài).
   - Bật tính năng "Đọc song ngữ" trong menu đọc.
   - Xác nhận câu gốc hiển thị cỡ nhỏ nằm ngay phía trên câu dịch, xen kẽ tự nhiên giữa các dòng dịch.
   - Lật trang kiểm tra việc phân trang, lề trang và khoảng cách dòng hoạt động mượt mà không bị lỗi layout.
3. **Kiểm Thử Tra Từ Điển SQLite Offline:**
   - Bôi đen một chữ Hán (ví dụ: `一`) -> Bấm "Tra từ": Kiểm tra hiển thị đầy đủ âm Hán Việt (nhất), nét, bộ thủ, Thương Hiệt, Unicode, âm đọc khác, thơ trích dẫn, các từ điển Thiều Chửu/Trần Văn Chánh/Nguyễn Quốc Hùng. Bấm loa nghe phát âm tiếng Trung.
   - Bôi đen một từ tiếng Anh (ví dụ: `my`) -> Bấm "Tra từ": Kiểm tra phiên âm `/maɪ/`, từ loại, định nghĩa, ví dụ, thành ngữ, lưu ý. Bấm loa nghe phát âm tiếng Anh.
   - Bôi đen một từ tiếng Việt (ví dụ: `anh`) -> Bấm "Tra từ": Kiểm tra định nghĩa, từ loại, ví dụ, thành ngữ, lưu ý xưng hô. Bấm loa nghe phát âm tiếng Việt.

## 3. Ràng Buộc Tuân Thủ
- **TUYỆT ĐỐI KHÔNG UPLOAD TELEGRAM** (theo chỉ thị nghiêm ngặt của user).
