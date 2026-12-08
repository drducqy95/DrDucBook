# Phase 05: Pre-Export Book Styler & Clean EPUB 3 Publishing Exporter

Status: ✅ Complete
Dependencies: Phase 01, Phase 03

## Objective
Xây dựng phân hệ **Biên Tập Trước Xuất Bản (Pre-Export Book Styler)** toàn diện và đóng gói ebook **EPUB 3.0** chuẩn mực xuất bản. Cho phép người dùng trực tiếp tinh chỉnh bố cục trang sách (căn lề, thụt dòng, khoảng cách đoạn), đính kèm ảnh bìa và tranh minh họa, chọn kiểu chữ cái cách điệu đầu chương (Drop Caps), chèn các biểu tượng icon hoa văn phân cách đoạn nghệ thuật, và xem trước tương tác trên khung mô phỏng máy đọc sách (E-Reader Live Preview Mockup) trước khi tải file `.epub` về máy.

## Requirements

### Functional Requirements

#### 1. Bộ Công Cụ Biên Tập Trước Xuất Bản (Pre-Export Book Styler Modal)
- **A. Quản lý Ảnh & Tranh Minh Họa (Media & Illustrations):**
  - **Ảnh bìa (Cover Image):** Tải lên file ảnh bìa (JPG/PNG/WebP) hoặc chọn từ thư viện có sẵn. Tự động sinh trang bìa chuẩn EPUB 3 (`cover.xhtml` với thuộc tính `properties="cover-image"`).
  - **Ảnh minh họa nội bộ (Inline Illustrations):** Cho phép chèn ảnh vào vị trí đầu chương hoặc giữa các đoạn văn mong muốn kèm khung chú thích (`<figure class="illus-box"><img src="..." /><figcaption>Chú thích tranh</figcaption></figure>`).
  - Tự động nén và tối ưu kích thước ảnh phù hợp với dung lượng máy đọc sách e-ink.
- **B. Hiệu Chỉnh Bố Cục Văn Bản & Căn Lề (Layout & Margins):**
  - Căn lề văn bản: `text-align: justify` (căn đều 2 bên chuẩn sách in) hoặc `left` (căn trái).
  - Thụt đầu dòng đoạn văn (`text-indent`): Tùy chỉnh `0em`, `1.5em`, `2.0em`.
  - Khoảng cách giữa các dòng (`line-height`): `1.5`, `1.65`, `1.8`, `2.0`.
  - Khoảng cách giữa các đoạn (`paragraph-spacing`): `0px` (chuẩn sách giấy truyền thống thụt lề), hoặc `8px` ~ `14px` (chuẩn đọc web/di động hiện đại).
  - Lề trang sách (`page-margin`): Tùy chỉnh lề trái/phải (`10px` ~ `24px`).
- **C. Chữ Cái Cách Điệu Đầu Chương (Drop Caps):**
  - **Preset phong cách đa dạng:**
    - *Cổ Phong / Tiên Hiệp:* Font chữ thư pháp nghệ thuật, màu son đỏ (`#b91c1c`) hoặc vàng đồng cổ (`#b45309`), có đường vân hoa văn.
    - *Cổ Điển Hoàng Gia (Classic Serif):* Chữ cái lớn trang nhã font Noto Serif / Merriweather, chiếm 3 dòng văn bản (`float: left; font-size: 3.2em; line-height: 0.85;`).
    - *Khung Viền Trang Trí (Framed Drop Cap):* Chữ cái nằm trong khung vuông hoặc tròn hoa văn cổ.
    - *Tối Giản Hiện Đại (Modern Sans):* Drop cap font đậm không chân thanh lịch.
    - *Không dùng Drop Cap:* Trở về dạng chữ thường.
  - Tùy chỉnh số dòng drop (2 dòng hoặc 3 dòng), màu sắc chữ, khoảng cách đệm `margin-right`.
- **D. Icon & Hoa Văn Phân Cách Đoạn (Section Ornaments / Fleurons):**
  - Thư viện biểu tượng trang trí chèn vào giữa các cảnh truyện hoặc chuyển phân đoạn:
    - *Tiên hiệp / Kiếm hiệp:* Biểu tượng Thanh Kiếm ⚔️, Hoa Sen 🪷, Đám Mây Cổ Phong ☁️, Âm Dương Bát Quái ☯️.
    - *Cổ điển văn học:* Họa tiết Fleuron uốn lượn ❦, Ba ngôi sao `*  *  *`, Dải sóng hoa văn đối xứng ⸎ ❖ ⸎.
    - Các mẫu SVG vector sắc nét tự co giãn không vỡ hạt trên màn hình 300 PPI Retina.
- **E. Khung Mô Phỏng E-Reader Trực Quan (Interactive Live Preview Mockup):**
  - Giả lập màn hình đọc sách ngay trong Modal:
    - Chế độ Giấy Vàng Sepia (`#fef3c7` / `#fbf0d9` - êm dịu cho mắt).
    - Chế độ Ban Đêm Dark Mode (`#1e293b` nền tối chữ sáng).
    - Chế độ Trang Trắng Tinh (`#ffffff`).
  - Mọi thao tác đổi Drop Cap, căn lề, đổi font, chèn divider đều phản chiếu ngay lập tức trên màn hình mô phỏng.

#### 2. Đóng Gói EPUB 3.0 Chuẩn Quốc Tế (W3C / IDPF Specification)
- **Cấu trúc kỹ thuật:**
  - Byte đầu tiên `mimetype` (`application/epub+zip`) không nén (`ZIP_STORED`).
  - `META-INF/container.xml` trỏ vào `OEBPS/content.opf`.
  - `content.opf`: Khai báo metadata Dublin Core, UUID tự sinh, Manifest đầy đủ mục ảnh/font/css/xhtml, Spine tuần tự.
  - `toc.xhtml`: Navigation Document chuẩn EPUB 3 (`<nav epub:type="toc">`).
  - `toc.ncx`: Tệp NCX tương thích ngược cho Kindle đời cũ và Kobo cũ.
  - `styles/style.css`: Xuất bộ CSS động theo đúng các tùy biến bố cục mà người dùng vừa chọn ở Pre-Export Styler.
- **Lọc sạch 100%:** Chỉ lấy văn bản tiếng Việt dịch chuẩn, loại bỏ sạch tag `[ZH]`, `[VI]`, `[QT]`, `# Đoạn`.

## Implementation Steps
1. [ ] Tạo module `tools/epub3_publisher.py` chứa class `EPUB3Publisher` và `BookLayoutStyler`.
2. [ ] Thiết kế kho tài nguyên SVG ornaments, divider và preset CSS drop caps trong `tools/templates/epub_assets/`.
3. [ ] Xây dựng Modal **"🎨 Biên Tập & Xuất Sách EPUB 3"** trên giao diện Studio (`data/audit_dataset_readable/index.html`):
   - Thanh công cụ chọn Drop Cap, Căn lề, Indent, Divider, Thêm ảnh.
   - Khung Live Preview Canvas hiển thị trực quan trang sách.
4. [ ] Bổ sung API endpoints:
   - `POST /api/epub/preview_style`: Trả về HTML đã áp dụng style để preview.
   - `POST /api/epub/upload_cover`: Tải ảnh bìa/ảnh minh họa vào thư mục tác phẩm.
   - `POST /api/export_epub`: Đóng gói và streaming tải file `.epub` về máy.
5. [ ] Viết test tự động kiểm tra cú pháp file EPUB sinh ra với các kiểu tùy biến style khác nhau.

## Files to Create/Modify
- `tools/epub3_publisher.py` - Core logic render CSS tùy biến, cấu trúc OEBPS và nén ZIP chuẩn.
- `tools/templates/epub3_style.css` - Template CSS typography tham số hóa.
- `tools/serve_audit_dashboard.py` - API endpoints cho preview style, upload media và download EPUB.
- `data/audit_dataset_readable/index.html` - Giao diện Modal Pre-Export Styler và E-reader Live Mockup.

## Test Criteria
- [ ] Thao tác đổi Drop Cap và căn lề trên Modal phản ánh tức thì trên khung Preview.
- [ ] Ảnh bìa và ảnh minh họa được nhúng chuẩn xác vào EPUB manifest và hiển thị đẹp mắt trên Calibre / Legado.
- [ ] File `.epub` xuất ra mở được trên mọi ứng dụng và thiết bị đọc sách mà không gặp bất kỳ lỗi format nào.

---
Next Phase: [Phase 06: Integration, Verification & Benchmarks](file:///plans/261109-1845-dataset-authoring-studio-suite/phase-06-testing-and-benchmarks.md)
