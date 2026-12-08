# Phase 01: UI Compact Bookshelf & Collapsible TOC Sidebar

- **Trạng thái:** ⬜ Pending
- **Mục tiêu:** Thu gọn Card sách trên Kệ sách để không chiếm diện tích dọc, đồng thời tích hợp cơ chế Thu gọn / Mở rộng (Collapse/Expand) cho Sidebar Mục lục trong Split Workspace.

---

## 1. Yêu Cầu Kỹ Thuật

### 1.1. Tinh Gọn Kệ Sách (`#bookshelfView`)
- Thay đổi lưới hiển thị `.bookshelf-grid`:
  - `grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 14px;` (thay vì `minmax(320px, 1fr); gap: 22px;`).
- Thiết kế lại `.book-card`:
  - Giảm chiều cao `.book-cover-banner` từ 140px xuống còn **65px - 75px**.
  - Font tiêu đề truyện `.book-cover-title` chuyển về **15px** (thay vì 18px), gãy gọn, tinh tế.
  - Tác giả & badge thể loại nhỏ gọn (~11px).
  - Phần thân Card:
    - Hiển thị thanh tiến độ siêu mảnh (chiều cao 4px).
    - Các nút hành động chuyển thành icon-buttons tinh gọn:
      - `📖 Mở Sách` (chính)
      - `🎨 EPUB` (phụ)
      - `📦 Data` (phụ)
  - Giảm padding của `.header` và `.stats-row` trên cùng trang để toàn bộ Kệ Sách nằm gọn trong tầm mắt ngay khi tải trang.

### 1.2. Thanh Mục Lục Thu Gọn (`.workspace-toc`)
- Thêm nút Toggle Sidebar ở thanh Header hoặc ngay trên vách ngăn giữa 2 cột:
  - Nút `◀ Thu gọn mục lục` khi đang mở.
  - Nút `▶ Mục lục` khi đang thu gọn.
- Khi thu gọn:
  - Chiều rộng `.workspace-toc` chuyển thành `0px` (hoặc `display: none` / `width: 0`), kèm hiệu ứng chuyển động mượt mà `transition: width 0.2s ease`.
  - Cột soạn thảo `.workspace-main` tự động mở rộng chiếm **100% diện tích còn lại của khung nhìn**.
- Giảm độ rộng mặc định của `.workspace-toc` từ 320px xuống **250px - 260px**, tối ưu thẻ chương gọn nhẹ hơn.

---

## 2. Các Bước Thực Hiện

1. Chỉnh sửa CSS của `.bookshelf-grid`, `.book-card`, `.book-cover-banner`, `.book-actions` trong `data/audit_dataset_readable/index.html`.
2. Bổ sung nút Toggle Sidebar vào `workspace-topbar` hoặc thanh phân cách của `.workspace-toc`.
3. Thêm hàm JavaScript `toggleTocSidebar()` để chuyển đổi class `.toc-collapsed` và lưu trạng thái vào `localStorage`.
4. Kiểm thử trên nhiều độ phân giải màn hình (Laptop 1366x768, Full HD 1920x1080).
