# Plan: Thu Gọn UI, Cách Ly Cuộn Mục Lục, Khóa Khung Hình E-Reader Theo Tỷ Lệ & Tối Ưu Đa Nền Tảng (Mobile Dọc, Ngang, Desktop)

- **Plan Directory:** `plans/261110-1815-compact-ui-isolated-toc-locked-ereader-omni-responsive/`
- **Milestone:** P201
- **Created:** 2026-11-10T18:30:00+07:00
- **Status:** 🟡 AWAITING USER APPROVAL (PHASE 1: PLANNING)
- **Scope:** `data/audit_dataset_readable/index.html`, `tools/epub3_publisher.py`, `tools/serve_audit_dashboard.py`, `tests/`

---

## 1. Bối Cảnh & Vấn Đề Cần Giải Quyết

Từ phản hồi và ảnh chụp màn hình thực tế của người dùng (`media_1794308792688_37244576.jpg`):
1. **Giao diện Topbar quá cồng kềnh:** Hơn 14 nút bấm cỡ lớn trải dài nhiều hàng (`Hoàn Tác`, `Làm Lại`, `Thay Thế`, `Convert QT`, `Phiên Âm Ruby`, `Nạp Raw`, `Xuất MD`, `Xuất Dataset`...) chiếm tới 100px chiều cao màn hình, đè nghẽn không gian làm việc. Đặc biệt khi đang ở Tab Xuất Bản EPUB, các nút dịch thuật vẫn hiển thị gây nhiễu thị giác.
2. **Lỗi cuộn Mục Lục kéo theo cả trang (Scroll Chaining Leak):** Khi lăn chuột hoặc vuốt cảm ứng trên danh sách chương, sự kiện cuộn bị lan ra ngoài cửa sổ chính (`window`/`body`), làm header và toàn bộ giao diện trồi sụt, giật cục.
3. **Khung xem trước EPUB tràn tự do, thiếu tỷ lệ chuẩn:** Nội dung chương (52 đoạn văn, hơn 3.300 từ) giãn dài vô tận theo chiều dọc. Người dùng muốn soát duyệt phải cuộn toàn bộ trang web xuống dưới, làm trôi mất bảng điều khiển bố cục bên trái. Cần một **khung hình thiết bị khóa theo tỷ lệ chuẩn** (Smartphone, Tablet/Kindle, Desktop) với **2 cơ chế điều hướng**: cuộn nội bộ độc lập HOẶC lật trang từng trang như máy đọc sách thực thụ.
4. **Tối ưu hiển thị đa kịch bản:** Cần hiển thị hoàn hảo trên cả 3 môi trường: Mobile màn hình dọc (Portrait), Mobile màn hình ngang (Landscape), và Màn hình Desktop/Tablet.

---

## 2. Các Phase Thực Thi (5 Phases)

| Phase | Tên Phân Hệ | Nội Dung Trọng Tâm | Trạng Thái |
|-------|-------------|---------------------|------------|
| **01** | **Header & Toolbar Compaction** | Thu gọn Topbar xuống 46px, gom tác vụ phụ vào menu dropdown `[⚡ Công Cụ ▾]`, ẩn nút không liên quan theo ngữ cảnh tab | ⬜ Chờ duyệt |
| **02** | **Isolated TOC Scrolling** | Khóa cứng `.workspace-wrapper` cố định `100vh`, áp dụng `overscroll-behavior: contain;` cho `.workspace-toc`, cuộn độc lập 100% không kéo trang | ⬜ Chờ duyệt |
| **03** | **Locked Aspect Ratio & E-Reader Pagination** | Khóa khung `.ereader-mockup-frame` theo tỷ lệ chuẩn (Phone 9:19.5, Kindle 3:4, Book 16:10), tích hợp 2 chế độ: **Cuộn Nội Bộ** & **Lật Trang E-Reader** | ⬜ Chờ duyệt |
| **04** | **Omni-Responsive Layout** | Tối ưu chuyên biệt cho Mobile Dọc (1 cột + toggle preview/settings + drawer TOC), Mobile Ngang (2 cột gọn gàng), Desktop (3 cột pro) | ⬜ Chờ duyệt |
| **05** | **Testing Suite & Trinity State** | Viết test tự động kiểm định W3C, tỷ lệ khung, scroll isolation, lật trang, cập nhật memory `project_progress.json` | ⬜ Chờ duyệt |

---

## 3. Kiến Trúc Chi Tiết Từng Phase

### Phase 01: Thu Gọn Topbar & Thanh Công Cụ (Header & Toolbar Compaction)
- **Topbar Thon Gọn (~46px):**
  - Giữ lại các nút cốt lõi ở thanh chính:
    - `[← Kệ Sách]` (Quay về thư viện)
    - `[◀ Mục Lục]` (Ẩn/hiện danh sách chương)
    - Tên chương & Tên bộ truyện (Cắt ngắn có tooltip)
    - `[💾 Lưu Trực Tiếp]` (Lưu nhanh văn bản)
    - `[⚡ Công Cụ ▾]` (Dropdown menu tổng hợp)
- **Menu Dropdown `[⚡ Công Cụ ▾]`:** Gom gọn các nút ít dùng thường xuyên:
  - `[↩ Hoàn Tác (Ctrl+Z)]` & `[↪ Làm Lại (Ctrl+Y)]`
  - `[🔍 Thay Thế Hàng Loạt]`
  - `[➕ Nạp Raw Mới]`
  - `[📥 Xuất File MD]`
  - `[📦 Xuất Dataset Huấn Luyện]`
  - `[✨ HF AI Studio]`
- **Ẩn Hiện Theo Ngữ Cảnh Tab (Context-Aware Header):**
  - Khi ở Tab `📖 Dịch`: Hiển thị các nút thao tác dịch thuật (`Ẩn/Hiện Convert QT`, `Hiện Ruby`).
  - Khi ở Tab `🎨 Xuất Bản (EPUB)`: Tự động ẩn các nút dịch thuật, nhường toàn bộ không gian cho việc biên tập sách.

### Phase 02: Cách Ly Tuyệt Đối Cuộn Mục Lục (Isolated TOC Scrolling)
- Khóa toàn bộ khung ngoài:
  ```css
  .workspace-wrapper {
    position: fixed;
    top: 0; left: 0; width: 100vw; height: 100vh;
    overflow: hidden;
  }
  ```
- Cách ly sự kiện cuộn của Mục lục (`.workspace-toc` & `.toc-list-container`):
  ```css
  .workspace-toc {
    height: 100%;
    max-height: calc(100vh - 48px);
    overflow: hidden;
    display: flex;
    flex-direction: column;
  }
  .toc-list-container {
    flex: 1;
    overflow-y: auto;
    overscroll-behavior: contain; /* Chặn đứng scroll lan ra ngoài */
    -webkit-overflow-scrolling: touch;
  }
  ```
- Kết quả: Khi người dùng cuộn hết danh sách chương lên trên cùng hoặc xuống dưới cùng, trình duyệt dừng lại nhẹ nhàng, **không làm xê dịch cửa sổ trang web hay header dù chỉ 1 pixel**.

### Phase 03: Khóa Khung Hình Preview Theo Tỷ Lệ & Điều Hướng Kép (Cuộn / Lật Trang)
- **Khóa Khung Hình Thiết Bị (`.ereader-mockup-frame`):**
  - Chiều cao khung máy được ghim cố định vừa vặn màn hình làm việc:
    ```css
    .ereader-mockup-frame {
      height: calc(100vh - 140px);
      min-height: 520px;
      max-height: 840px;
      display: flex;
      flex-direction: column;
      position: relative;
    }
    ```
  - **Bộ Chọn Tỷ Lệ / Thiết Bị (Device Ratio Selector):**
    - `📱 Điện Thoại (9:19.5 - Khổ đứng)`: Max width 420px, canh giữa.
    - `📖 Máy Đọc Sách / Kindle (3:4)`: Max width 580px (Tiêu chuẩn sách in).
    - `💻 Khổ Rộng Tự Do (Responsive)`: Chiếm toàn bộ không gian cột phải.
- **Chế Độ 1: Cuộn Nội Bộ Độc Lập (Isolated Scroll Mode):**
  - `#epubPreviewViewport`: `height: 100%; overflow-y: auto; overscroll-behavior: contain;`.
  - Toàn bộ thanh tiêu đề sách, thanh định dạng nhanh và chân trang máy đọc sách giữ cố định, chỉ có chữ bên trong lướt nhẹ nhàng.
- **Chế Độ 2: Lật Trang Máy Đọc Sách (Paginated / Flip Page Mode):**
  - Chuyển sang cơ chế chia trang mô phỏng e-reader thực thụ:
  - Thanh header mockup hiển thị: `[◀ Trang Trước] [Trang X / N (xx%)] [Trang Sau ▶]`.
  - Hỗ trợ phím mũi tên bàn phím (`←` / `→`), click mép màn hình, hoặc vuốt touch để lật trang.

### Phase 04: Tối Ưu Toàn Diện Đa Kịch Bản (Omni-Responsive Layout)
- **Kịch bản Mobile Màn Hình Dọc (Portrait < 768px):**
  - Cố định viewport `100vh`, loại bỏ hoàn toàn scroll trang ngoài.
  - Mục lục trượt ra dạng Drawer từ cạnh trái với nút đóng nhanh.
  - Thêm thanh chuyển đổi 1 chạm trên mobile: `[⚙️ Tùy Chỉnh]` ↔ `[📖 Xem Sách]`.
  - Khung máy đọc sách hiển thị toàn màn hình, tỷ lệ vừa khít với điện thoại.
- **Kịch bản Mobile Màn Hình Ngang (Landscape 568px - 1024px):**
  - Header thu gọn thành dải siêu mỏng (34px).
  - Chia 2 cột tỷ lệ 35% (Cài đặt) - 65% (Khung E-Reader).
  - Chiều cao khung preview bám sát chiều cao ngang (`calc(100vh - 42px)`), lật trang mượt mà không bị tràn màn hình.
- **Kịch bản Desktop / Tablet (> 1024px):**
  - Layout 3 cột tiêu chuẩn: Mục lục (có thể thu gọn bằng phím tắt Ctrl+B) | Bảng điều khiển định dạng 3 Tab | Khung máy đọc sách E-Reader viền bo cao cấp.
  - Cả 3 khối đều cuộn và điều hướng độc lập.

### Phase 05: Kiểm Thử Tự Động & Đóng Gói Bộ Nhớ Trinity
- Viết test suite `test_ui_compact_and_isolated_scroll.py`:
  - Kiểm tra các thuộc tính CSS `overscroll-behavior: contain` trên TOC và E-Reader.
  - Kiểm tra sự tồn tại của Menu Dropdown `[⚡ Công Cụ ▾]`.
  - Kiểm tra bộ chọn tỷ lệ thiết bị và 2 chế độ (Cuộn / Lật Trang).
  - Đảm bảo toàn bộ 109 test hiện tại tiếp tục PASS 100%.
- Cập nhật `project_progress.json`, `.brain/session.json`.

---

## 4. Xác Nhận Bắt Đầu

Theo **TRINITY PROTOCOL**, toàn bộ kế hoạch trên đã sẵn sàng để chuyển sang **PHASE 2: EXECUTION (`/code`)** ngay khi bạn xác nhận duyệt plan!
