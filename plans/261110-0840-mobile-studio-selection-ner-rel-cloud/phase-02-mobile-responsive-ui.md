# Phase 02: Tối Ưu Giao Diện Mobile Responsive & Header Phân Quyền Chủ/Khách

Status: ✅ DONE
Dependencies: Phase 01

## 1. Mục Tiêu (Objective)
Tối ưu hóa toàn diện giao diện `index.html` của Studio để hoạt động hoàn hảo trên điện thoại thông minh (màn hình dọc từ 360px đến 768px), đồng thời tích hợp Header hiển thị trạng thái phân quyền Chủ/Khách và Modal xác thực mã.

---

## 2. Các Cải Tiến Giao Diện Di Động & Phân Quyền

### 2.1. Thanh Header & Trạng Thái Phân Quyền Chủ / Khách
- **Navbar thích ứng mobile:**
  - Logo và tên dự án co gọn thông minh.
  - Huy hiệu trạng thái:
    - Khách: `👤 Khách (Lưu phiên)` - màu xám/vàng cam dịu. Kèm nút `🔑 Nhập Mã Chủ`.
    - Chủ: `👑 Chủ Sở Hữu (Đồng bộ HF)` - màu tím/xanh ngọc nổi bật.
  - Nút `🔑 Nhập Mã Chủ`: Mở Modal nhập passcode với bàn phím số/chữ dễ gõ trên mobile. Xác thực thành công sẽ tự động refresh trạng thái và lưu token vào `localStorage`.

### 2.2. Kệ Sách Di Động (Mobile Bookshelf)
- Lưới card sách tự động chuyển thành 1 cột trên màn hình hẹp (`grid-template-columns: 1fr`).
- Banner sách co giãn tỷ lệ vừa vặn, nút bấm công cụ to bản dễ chạm.
- Thống kê tiến độ hiển thị trực quan không bị tràn dòng.

### 2.3. Trình Soạn Thảo Đoạn Văn Trên Điện Thoại (Mobile Split Workspace)
- Chuyển đổi từ bố cục 3 cột ngang thành **Dạng Thẻ Dọc (Vertical Stack Cards)** hoặc **Tab Vuốt Chạm**:
  - Khung tiếng Trung `[ZH]` nằm trên cùng (chữ to rõ, 16px, dễ bôi đen).
  - Khung Convert `[QT]` ở giữa (có thể ẩn/hiện bằng nút gạt).
  - Khung tiếng Việt `[VI]` ở dưới cùng, tự động giãn dòng theo bàn phím ảo.
- Bộ chuyển đổi nhanh qua Tabs (`🇨🇳 Hán Gốc` | `⚡ Convert QT` | `🇻🇳 Dịch Chuẩn`) trên mobile giúp tối đa hóa không gian nhìn.

### 2.4. Thanh Điều Hướng Đáy Màn Hình Cố Định (Bottom Floating Action Bar)
- Cố định ở đáy màn hình điện thoại với các nút bấm ngón cái dễ chạm:
  - `◀ Trước` (Đoạn trước)
  - `💾 Lưu / Tải` (Nếu là Chủ: Lưu vào Space; Nếu là Khách: Lưu phiên & Mở tùy chọn Tải file)
  - `☰ Mục Lục` (Mở Drawer danh sách chương)
  - `Sau ▶` (Đoạn sau)
  - `🏷️ +NER` (Mở nhanh modal thực thể)
  - `🤝 +REL` (Mở nhanh modal quan hệ)

### 2.5. Drawer Mục Lục Dạng Trượt (Off-Canvas Mobile Drawer)
- Sidebar mục lục trên điện thoại thu gọn thành Drawer ẩn bên trái.
- Khi bấm nút `☰`, Drawer trượt ra mượt mà kèm lớp phủ mờ (backdrop). Chạm lớp phủ để đóng Drawer.

### 2.6. Tối Ưu Hóa Touch & Modals
- Tất cả các hộp thoại (Modals) trên mobile có chiều rộng 95%, tự động cuộn nội dung mượt mà, không bị che bởi bàn phím ảo.
- Nút bấm có chiều cao tối thiểu 44px đạt chuẩn Apple HIG và Android Material Design 3.

---

## 3. Tiêu Chí Kiểm Thử
- [ ] Giao diện hiển thị không bị thanh cuộn ngang trên màn hình rộng 360px - 768px.
- [ ] Drawer mục lục mở ra và đóng lại trơn tru bằng cảm ứng.
- [ ] Bottom action bar cố định và không che mất dòng cuối của văn bản.
- [ ] Nhập mã Chủ trên mobile chuyển đổi huy hiệu tức thì.
