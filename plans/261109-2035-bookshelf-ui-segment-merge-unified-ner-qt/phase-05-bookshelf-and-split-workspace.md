# Phase 05: Bookshelf UI & Split Workspace Navigation

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04

## Objective
Tái cấu trúc toàn diện giao diện chính của Studio thành **Kệ Sách Thông Minh (Bookshelf View)** kết hợp mô hình không gian làm việc chia đôi **Split Workspace (Mục lục chương bên trái + Bảng điều chỉnh Dataset Studio bên phải)**. Giúp người dùng trải nghiệm quản lý thư viện sách trực quan, duyệt danh mục chương mượt mà, và chuyển đổi chương tức thì mà không cần mở các cửa sổ modal chồng chéo.

## Requirements

### Functional Requirements

#### 1. Màn Hình Kệ Sách (Bookshelf View - Main Screen)
- **Thiết kế thẻ sách (Book Cards Grid):**
  - Hiển thị lưới các cuốn sách với tỷ lệ chuẩn bìa sách (2:3 hoặc 3:4).
  - Mỗi thẻ sách bao gồm:
    - **Bìa sách nghệ thuật (Book Cover Art):** Ảnh bìa thực tế hoặc bìa vector SVG tự động sinh (viền vàng kim sang trọng, hoa văn cổ phong, tiêu đề thư pháp, tên tác giả và thể loại).
    - **Thông tin tác phẩm:** Tiêu đề tiếng Việt, Tên gốc tiếng Hán, Tác giả, Thể loại/Chuyên môn.
    - **Huy hiệu tiến độ:** Số chương hoàn thành / Tổng số chương (ví dụ: `30 / 30 chương (100%)`), Tổng số đoạn song ngữ đã đối soát.
    - **Các nút tác vụ nhanh trên thẻ:**
      - `📖 Vào Đọc & Hiệu Chuẩn`: Mở Split Workspace của bộ truyện.
      - `🎨 Xuất EPUB 3`: Mở nhanh modal biên tập & xuất ebook.
      - `📦 Xuất Dataset`: Mở modal xuất dữ liệu huấn luyện SFT.
- **Thanh Công Cụ Trên Cùng Của Kệ Sách:**
  - Ô tìm kiếm thông minh: Tìm kiếm theo tên truyện, tác giả, thể loại.
  - Các nút hành động chính: `➕ Nạp Tác Phẩm Mới (Raw Ingest)`, `📦 Xuất Toàn Bộ Dataset (All Novels)`, `🎨 Xuất EPUB 3`.

#### 2. Không Gian Làm Việc Chia Đôi (Split Workspace View)
Khi người dùng bấm vào một cuốn sách trên Kệ Sách, màn hình chuyển sang chế độ Split Workspace liền mạch:
- **Thanh Điều Hướng Trên Cùng (Workspace Topbar):**
  - Nút `← Quay Lại Kệ Sách` (Back to Bookshelf).
  - Breadcrumb: `Kệ Sách / [Tên Bộ Truyện] / [Chương Hiện Tại]`.
  - Các nút công cụ thao tác nhanh: `💾 Lưu Trực Tiếp`, `⚡ Chạy Convert (QT)`, `🔍 Thay Thế Hàng Loạt`, `🈴 Phiên Âm Ruby`, `➕ Thẻ Thực Thể`, `🤝 Gán Quan Hệ`, `🎨 Xuất EPUB 3`, `📦 Xuất Dataset`.
- **Cột Trái (Short Column ~280px - Mục Lục Chương Đa Trạng Thái):**
  - Tiêu đề: `📑 Mục Lục Chương (${total} chương)`.
  - **Bộ lọc tab trạng thái trên đầu mục lục:**
    - `Tất Cả (${count})`
    - `🟢 Checkin (${count})` - Đã đối soát đạt chuẩn dataset.
    - `🟡 Đang Làm (${count})` - Đang dịch / hiệu chỉnh dở dang.
    - `⚪ Chưa Làm (${count})` - Mới nạp raw hoặc mới có Convert, chưa có bản dịch.
  - Ô tìm kiếm lọc chương nhanh (theo số chương hoặc tiêu đề).
  - Danh sách cuộn các chương với **3 trạng thái hiển thị rõ rệt:**
    1. **Đã Checkin Dataset (🟢):** Huy hiệu màu xanh ngọc `#10b981`, viền xanh nhạt, thể hiện chương đã hoàn tất đối soát 100%, NER/REL đầy đủ, sẵn sàng huấn luyện.
    2. **Đang Thực Hiện (🟡):** Huy hiệu màu vàng hổ phách `#f59e0b`, thể hiện chương đã có bản dịch dở dang hoặc mới được hiệu chỉnh một phần.
    3. **Chưa Xây Dựng (⚪):** Huy hiệu màu xám khói `#94a3b8`, viền nét đứt (dashed border), thể hiện chương mới được nạp raw và chạy Convert QT, chưa có nội dung dịch tiếng Việt.
  - Chương đang xem được highlight màu tím đậm thanh lịch (`background: #ede9fe; border-left: 4px solid #6366f1;`).
  - Bấm vào bất kỳ chương nào: Cột bên phải lập tức nạp và hiển thị nội dung chương đó (không reload trang, lưu giữ trạng thái cuộn).
- **Cột Phải (Wide Column - Bảng Điều Chỉnh Dataset 3 Cột):**
  - Hiển thị đầy đủ giao diện Studio 3 cột: `[# Đoạn]` | `[Nguyên Tác ZH]` | `[Convert QT2025]` | `[Bản Dịch Chuẩn VI]` | `[Công Cụ]`.
  - Tích hợp thanh thẻ thực thể nhanh (`QuickMetaBar`) hiển thị các thực thể của chương và thực thể kế thừa từ truyện.
  - Hỗ trợ đầy đủ các tính năng: `📋 Chép`, `🔽 Gộp Dưới`, `Ctrl+Z`, `Ctrl+Y`, `Ctrl+H`.

## Implementation Steps
1. [ ] Tái cấu trúc layout trong `data/audit_dataset_readable/index.html`:
   - Tạo container `#bookshelfView` (Hiển thị danh sách thẻ sách dạng grid).
   - Tạo container `#splitWorkspaceView` (Chia 2 cột: `#workspaceSidebar` và `#workspaceMainContent`).
2. [ ] Xây dựng CSS styling hiện đại cho Book Cards (hiệu ứng 3D hover nhẹ, bóng đổ chân thật, gáy sách mô phỏng, huy hiệu tiến độ).
3. [ ] Viết hàm chuyển đổi màn hình:
   - `openNovelWorkspace(novelId, chapterFile)`: Ẩn kệ sách, hiện Split Workspace, nạp mục lục cột trái và nạp chương đầu tiên vào cột phải.
   - `backToBookshelf()`: Ẩn Split Workspace, hiện lại Kệ Sách.
4. [ ] Viết logic đồng bộ chọn chương trên Sidebar: Bấm vào item chương -> gọi `loadChapterInWorkspace(novelId, chapterFile)`.
5. [ ] Tối ưu hóa giao diện responsive (trên màn hình nhỏ, cột mục lục có thể thu gọn/mở rộng dạng drawer).

## Files to Create/Modify
- `data/audit_dataset_readable/index.html` - Toàn bộ layout Bookshelf, Split Workspace, CSS và JS điều hướng.

## Test Criteria
- [ ] Màn hình chính hiển thị kệ sách đẹp mắt với đầy đủ bìa, tên, tác giả, tiến độ từng truyện.
- [ ] Bấm vào thẻ sách mở ra Split Workspace: cột trái hiển thị đầy đủ danh sách chương, cột phải hiển thị giao diện đối soát 3 cột.
- [ ] Bấm chọn chương khác ở cột trái: cột phải chuyển nội dung chương ngay lập tức trong < 100ms.
- [ ] Bấm nút `← Quay Lại Kệ Sách`: trở về màn hình kho sách trơn tru.

---
Next Phase: [Phase 06: Integration Verification, Zero-Pollution & Conformance Tests](file:///plans/261109-2035-bookshelf-ui-segment-merge-unified-ner-qt/phase-06-testing-and-verification.md)
