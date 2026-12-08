# Phase 03: Thiết Kế Lại Giao Diện Đăng Nhập Web (WebLoginSheet) & Nâng Cấp UX

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Khắc phục triệt để trải nghiệm sử dụng kém của `WebLoginSheet`: xung đột cử chỉ vuốt cuộn với BottomSheet, WebView bị bó hẹp chiều cao, bàn phím ảo che mất nút bấm, và thiết kế lại Tab Dán Token với giao diện hiện đại, nút tiện ích 1 chạm.

## Root Cause Analysis
1. **Xung đột cử chỉ (Gesture Conflict)**:
   - WebView được render bên trong `AppModalBottomSheet` có chứa `Modifier.verticalScroll`.
   - Khi người dùng vuốt trên trang web (để điền thông tin đăng nhập Google/Cloudflare), cử chỉ chạm bị BottomSheet chiếm quyền xử lý (drag-to-dismiss), khiến sheet bị trượt đóng hoặc giật cục.
2. **Khung hình chật chội**:
   - WebView có chiều cao cố định hoặc tỷ lệ thấp (68%), gây khó khăn khi duyệt các trang đăng nhập phức tạp. Bàn phím ảo xuất hiện đẩy toàn bộ UI lên và che lấp các nút hành động.
3. **Tab Dán Thủ Công thiếu trực quan**:
   - Các nút hướng dẫn và nút thao tác phân tán, văn bản dài dòng.
   - Thiếu các tiện ích như: nút Xóa nhanh, bộ hiển thị chi tiết Token (Email, thời hạn, trạng thái JWT), nút Kiểm tra thử kết nối (Test Token) trước khi lưu.

## Implementation Steps
1. **Khắc Phục Xung Đột Cử Chỉ & Hỗ Trợ Toàn Màn Hình (Fullscreen)**:
   - Trong `WebLoginSheet.kt`: Khi ở Tab 0 (Trình duyệt WebView), ngắt kết nối kéo đóng của BottomSheet hoặc bao bọc WebView trong container xử lý touch event độc lập.
   - Thêm nút **"Mở rộng toàn màn hình" (⛶ Fullscreen)** trên thanh tiêu đề: Cho phép phóng to WebView ra toàn màn hình để đăng nhập dễ dàng mà không bị giới hạn bởi BottomSheet.
2. **Thiết Kế Lại Tab 1 ("Dán Cookie / Token")**:
   - **Thẻ Hướng Dẫn Tối Giản**: Rút gọn các bước thành các thẻ chỉ dẫn dạng timeline rõ ràng, có độ tương phản cao.
   - **Thanh Công Cụ Thao Tác 1 Chạm**:
     - Nút `"📋 Dán từ bộ nhớ tạm"`: Tự động trích xuất chuỗi, làm sạch khoảng trắng và nhận diện định dạng (JWT, Cookie, JSON).
     - Nút `"🗑️ Xóa"`: Xóa nhanh nội dung ô nhập.
   - **Bộ Soi Token (Token Inspector)**:
     - Khi nhận diện JWT ChatGPT: Hiển thị ngay Badge xanh: `"✅ Token hợp lệ | Hết hạn: [Ngày/Giờ] | Email: [user@...]"`
     - Khi phát hiện token bị cắt cụt: Hiển thị Badge đỏ cảnh báo: `"⚠️ Token bị thiếu ký tự! Vui lòng Chọn tất cả (Select All) để sao chép đủ."`
   - **Nút "⚡ Kiểm tra thử (Test Token)"**:
     - Cho phép ping nhanh tới endpoint session/models để xác nhận token còn sống trước khi lưu vào pool.
   - **Nút "💾 Lưu & Kích hoạt"**:
     - Bấm là lưu ngay vào Room DB + Pool, có hiệu ứng loading, toast xác nhận và tự động đóng sheet.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/ai/router/WebLoginSheet.kt` - Tái cấu trúc layout, chống xung đột gesture, làm mới Tab 1 và thêm Token Inspector + Test Token button.

## Test Criteria
- [ ] Vuốt trên WebView không bị BottomSheet giật hoặc đóng nhầm.
- [ ] Bấm nút Fullscreen phóng to WebView hiển thị trọn vẹn trang web, bấm thu nhỏ quay lại bình thường.
- [ ] Dán token bằng nút 1 chạm hiển thị thông tin giải mã JWT (hạn dùng, email) tức thì.
- [ ] Bấm Kiểm tra thử (Test) xác nhận token hoạt động thành công.
- [ ] Bấm Lưu đóng sheet mượt mà và cập nhật trạng thái provider sang xanh 🟢.
