# Phase 02: High-Visibility Expanded Editor & Auto-Resize Columns

- **Trạng thái:** ⬜ Pending
- **Mục tiêu:** Xóa bỏ hoàn toàn thanh cuộn cục bộ trong ô dịch và văn bản gốc; tự động giãn nở chiều cao theo nội dung; bổ sung chế độ bật/tắt cột Convert QT2025; tối đa hóa không gian sửa đổi bản dịch.

---

## 1. Yêu Cầu Kỹ Thuật

### 1.1. Tự Động Giãn Chiều Cao (Auto-Resize Everything)
- **Loại bỏ scrollbar cục bộ:**
  - Bỏ `max-height: 280px; overflow-y: auto;` ở `.para-zh-box` và `.para-qt-box`. Cho phép hiển thị toàn bộ văn bản Hán và Convert QT mà không bị cuộn.
- **Auto-expanding `<textarea>` cho bản dịch [VI]:**
  - Viết hàm `autoResizeTextarea(textarea)`:
    ```javascript
    textarea.style.height = 'auto';
    textarea.style.height = (textarea.scrollHeight + 4) + 'px';
    ```
  - Tự động gọi khi:
    - Render toàn bộ đoạn (`renderParagraphRows`).
    - Người dùng gõ phím (`oninput`).
    - Chép từ QT sang (`copyQtToVi`).
    - Thực hiện Undo/Redo hoặc Thay thế hàng loạt.
  - Loại bỏ scrollbar trong textarea, bảo đảm người đọc nhìn thấy 100% câu từ đầu đến cuối một cách tự nhiên.

### 1.2. Chế Độ Bật / Tắt Cột Convert (QT Column Toggle)
- Thêm nút chuyển đổi trên thanh Topbar:
  - `👁️ Ẩn/Hiện Cột Convert (QT)`
- Khi cột Convert bị ẩn (`.hide-qt-column`):
  - Bố cục grid chuyển từ `75px 1fr 1fr 1.15fr 85px` thành `55px 1fr 1.2fr 65px`.
  - Hai cột chính [ZH] và [VI] chia nhau 95% diện tích màn hình.
  - Người hiệu đính có một không gian bao quát cực kỳ rộng rãi để so sánh câu văn và sửa đổi từ ngữ.

### 1.3. Tinh Gọn Cột Chỉ Số & Công Cụ
- Cột `# Đoạn`: Giảm chiều rộng từ 75px xuống **50px - 55px**, badge nhỏ gọn, tỷ lệ hiển thị thanh mảnh.
- Cột `Công Cụ`:
  - Giảm chiều rộng từ 85px xuống **60px - 65px**.
  - Thiết kế các nút công cụ gọn gàng (`🔽 Gộp`, `➡️ Dịch`, `📋 Chép`, `🗑️ Xóa`).

---

## 2. Các Bước Thực Hiện

1. Cập nhật CSS của `.para-row`, `.para-zh-box`, `.para-qt-box`, `.para-vi-input` trong `data/audit_dataset_readable/index.html`.
2. Viết hàm `autoResizeAllTextareas()` và gắn vào sự kiện render.
3. Thêm nút Toggle `toggleQtColumn()` và cập nhật class `.hide-qt-column` cho container.
4. Kiểm thử với các đoạn văn dài (trên 300 từ) bảo đảm không còn hiện tượng scrollbar cắt cụt văn bản.
