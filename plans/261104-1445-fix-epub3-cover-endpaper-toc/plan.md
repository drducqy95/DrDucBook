# Kế hoạch Trinity (Milestone P175): Nâng cấp Engine Bố cục Xuất bản EPUB 3 (Bìa, Tờ gác, Mục lục Dóng hàng, Opener Đầu chương & Chú thích Chân trang)

> **Mã kế hoạch:** `261104-1445-fix-epub3-cover-endpaper-toc`  
> **Dự án:** `legado-with-MD3-main`  
> **Thiết bị kiểm chứng thực tế:** Huawei Nova 12 SE (`HBN-LX9`, Serial: `2FK0224429001286`)  
> **Sách mục tiêu:** *Hàng Xóm Của Tôi Là Yêu Quái — Toàn Tập* (Thiên Hạ Bá Xướng) - `/sdcard/Download/vBook/Old/Chủ Thần Đại Đạo/CN/Hàng Xóm Của Tôi Là Yêu Quái - Thiên Hạ Bá Xướng - Dành cho kindle đời cũ.epub`  
> **Tiêu chuẩn tham chiếu:** Bố cục sách in cao cấp theo 5 ảnh mẫu do người dùng cung cấp (`media_1793778493608`, `media_1793778512604`, `media_1793778526781`, `media_1793778539414`, `media_1793781444138`)

---

## I. Mục tiêu Tối ưu hóa Toàn diện theo Ảnh mẫu

| Thành phần | Hiện trạng lỗi trên Huawei | Mục tiêu tối ưu đạt chuẩn Nhà xuất bản |
|---|---|---|
| **1. Bìa sách (`cover.xhtml`)** | Màn hình đen kịt + chữ `cover.xhtml`. | Ảnh bìa màu gốc (`images/cover.jpg`) tràn viền sắc nét, tỷ lệ chuẩn, **ẩn hoàn toàn tiêu đề văn bản**. |
| **2. Tờ gác (`endpaper.xhtml`)** | Màn hình đen kịt + chữ `endpaper.xhtml`. | Ảnh tờ gác gốc (`images/endpaper.jpg`) cờ bùa, hoa sen sắc nét, **ẩn hoàn toàn tiêu đề văn bản**. |
| **3. Mục lục (`toc.xhtml`)** | Vỡ nát, lộ thẻ HTML `<ol>`, `data-legado-align`, `i><a href=...`. | Tiêu đề **MỤC LỤC** căn giữa; các dòng chương có **dấu chấm dóng hàng (Dotted Leaders)** sang mép phải, không lộ thẻ HTML, click chuyển chương mượt mà. |
| **4. Bố cục Đầu chương 1 (`chapter-01.xhtml`)** | Tiêu đề lặp 2 lần; tranh đèn lồng chiếm quá lớn đẩy thân bài sang trang 2; Drop Cap bị mất. | **Bố cục Mở Chương trọn vẹn trên Trang 1:**<br>• Không lặp tiêu đề đỉnh.<br>• `CHƯƠNG MỘT` căn giữa chữ hoa thanh thoát.<br>• `CHUYỆN NẠN SÓI Ở BẮC ĐẠI HOANG` căn giữa đậm lớn.<br>• Ảnh đèn lồng dingbat căn giữa, khống chế chiều cao vừa vặn.<br>• Tiểu mục `1. Đống củi biến mất` căn trái in đậm.<br>• **Drop Cap `N`** cao đúng 3 dòng chữ, lùi lề dòng 1-3 ôm sát.<br>• **Chú thích Chân trang In-Page:** Đường kẻ ngang phân cách ở đáy trang, dưới là nội dung giải nghĩa chú thích 1 cỡ nhỏ. |

---

## II. Phân tích Kỹ thuật & Giải pháp Tối ưu

### 1. Triệt tiêu Trùng lặp Tiêu đề & Không gian Thở (Breathing Room) Đầu chương
- **Vấn đề:** Legado theo cơ chế cũ luôn tự động chèn `finalTitle` vào đỉnh nội dung. Việc này chiếm mất 150-200px chiều cao đỉnh trang, đồng thời gây trùng lặp tiêu đề với thẻ `h1`/`h2` sẵn có trong EPUB.
- **Giải pháp tối ưu:**
  - Trong `ContentProcessor` & `TextChapterLayout`: Phát hiện nếu chương bắt đầu bằng khối mở đầu giàu ngữ nghĩa (`chapter-opener-head` hoặc chứa `h1`/`h2` đồng bộ tên chương) -> **Suppress (bỏ qua) việc chèn tiêu đề tự sinh `finalTitle`**.
  - Thiết lập lề trên (Top padding): 36dp - 48dp tạo không gian trang nhã.
  - Phân cấp chuẩn:
    - `h2.chapter-label`: Căn giữa, cỡ ~1.15x thân bài, letter-spacing giãn nhẹ, chữ hoa.
    - `h1.chapter-title`: Căn giữa, in đậm, cỡ ~1.5x - 1.6x thân bài.

### 2. Định cỡ Chuẩn cho Tranh Trang trí Biểu trưng (Hero Dingbat Ornament)
- **Vấn đề:** Ảnh lồng đèn `images/dingbat_001.png` trong `.hero` bị dàn trang theo kiểu ảnh đơn thông thường, chiếm quá nhiều chiều cao hoặc kích hoạt ngắt trang sớm (`prepareNextPageIfNeed`).
- **Giải pháp tối ưu:**
  - Nhận diện ảnh trong khối `.hero` hoặc ảnh dingbat trang trí chương: Giới hạn chiều cao tối đa không vượt quá **22% chiều cao vùng đọc** (khoảng 140dp - 180dp), giữ nguyên tỷ lệ khung hình (aspect ratio) gốc.
  - Căn giữa tuyệt đối trên trục ngang màn hình đọc.
  - Đảm bảo ảnh cùng với khối tiêu đề và đoạn văn mở đầu nằm gọn gàng trên cùng Trang 1!

### 3. Căn lề Tiểu mục Mở bài (`h3.subheading`)
- **Vấn đề:** File CSS toàn cục của EPUB có rule `h1,h2,h3{text-align:center;}`, ép `h3` phải căn giữa, làm sai lệch thiết kế so với ảnh mẫu (ảnh mẫu `1. Đống củi biến mất` căn lề trái).
- **Giải pháp tối ưu:**
  - Nhận diện class `subheading` hoặc thẻ `h3` mang vai trò đề mục con: Ghi đè căn lề thành **Căn trái (Start-aligned)**, in đậm (`font-weight: bold`), có khoảng đệm dưới 12dp tách biệt với đoạn mở đầu.

### 4. Hoàn thiện Chữ hoa Đầu chương (Drop Cap / Lettrine `N`)
- **Vấn đề:** Thẻ nguồn `<p class="first"><strong class="initial">N</strong>hững học sinh...`. Nếu đoạn văn bị gán thụt đầu dòng 2 khoảng trắng (\u3000\u3000) của sách văn xuôi thông thường, Drop Cap sẽ bị đẩy lệch hoặc vỡ bố cục.
- **Giải pháp tối ưu:**
  - Nhận diện đoạn văn có Drop Cap (`p.first`, class `initial`, hoặc chữ hoa mở đầu): **Tuyệt đối không chèn `\u3000\u3000` thụt đầu dòng** vào dòng 1.
  - Cố định chiều cao Drop Cap `N` chuẩn xác bằng **3 dòng văn bản** (`visualLineCount = 2.4f`, `lineCount = 3`).
  - Dòng 1, dòng 2, dòng 3 thụt lề ôm sát bên phải chữ `N` với khoảng đệm `gap = 0.25em`.
  - Từ dòng 4 trở đi trả về lề trái đầy đủ. Căn đều hai bên (`text-align: justify`) chống giãn dòng ngắn.

### 5. Đột phá: Engine Chú thích Chân trang Ngay Trong Trang (In-page Footnote Engine)
- **Vấn đề:** Khi có tham chiếu `<a epub:type="noteref" href="notes.xhtml#note-CT01">1</a>`, Legado bắt người đọc phải click nhảy sang file `notes.xhtml` xa xôi. Trong khi đó, ảnh mẫu hiển thị chuẩn có **chú thích ngay tại đáy trang**:
  - Đường kẻ ngang mỏng (hairline divider).
  - Nội dung chú thích số 1 được in ngay dưới đường kẻ với cỡ chữ nhỏ hơn (`0.85em`).
- **Giải pháp tối ưu (In-page Footnote Layout Engine):**
  1. **Nạp & Liên kết Chú thích:** Trong `EpubFile` / `ContentProcessor`: Khi nạp chương, quét các thẻ `noteref` trỏ sang `notes.xhtml#id`. Tự động trích xuất nội dung tương ứng từ file chú thích và lưu kèm cấu trúc chương.
  2. **Dành vùng đáy trang:** Khi `TextChapterLayout` dàn các dòng trên một trang:
     - Nếu trang hiện tại chứa ký hiệu tham chiếu chú thích (ví dụ `¹`), tính toán chiều cao khối chú thích ở đáy (đường kẻ phân cách + dòng chữ chú thích).
     - Thu hẹp chiều cao khả dụng của thân bài để đoạn văn dừng lại ngay trên đường kẻ.
     - Vẽ đường kẻ ngang mảnh trang nhã (`divider line`).
     - Vẽ nội dung chú thích phía dưới đường kẻ với cỡ chữ `0.85em`, màu sắc dịu theo theme.

### 6. Tối ưu Trang Mục Lục (TOC Dotted Leaders)
- Bóc tách `<nav epub:type="toc"><ol><li>...</li></ol></nav>` thành các dòng riêng biệt.
- Áp dụng cấu trúc dóng hàng: Tên chương bên trái — Dải dấu chấm nối `....................` — Số trang/link bên phải dóng mép lề.
- Đảm bảo sạch 100% mã HTML, không còn thẻ `<ol>`, `<li>`, `data-legado-align`.

### 7. Tối ưu Bìa & Tờ Gác Toàn Màn hình
- Bỏ cơ chế hardcode `cover.jpeg`, đọc ảnh gốc `images/cover.jpg` và `images/endpaper.jpg` thông qua bộ phân giải fallback đa tầng.
- Tự động ẩn thanh tiêu đề text `cover.xhtml`, `endpaper.xhtml` trên các trang toàn tranh.

---

## III. Các Phase Thực Thi (Spec-Driven Execution)

```mermaid
flowchart TD
    P1["Phase 01: EPUB 3 Cover, Endpaper & Path Fallback (EpubFile.kt)"] --> P2["Phase 02: Clean TOC & Dotted Leaders (EpubReaderContentFormatter.kt)"]
    P2 --> P3["Phase 03: Opener Layout, Dingbat Sizing & Subheading (TextChapterLayout.kt)"]
    P3 --> P4["Phase 04: Drop Cap Lettrine & In-page Footnote Engine (DropCapHtmlSupport.kt & TextChapterLayout.kt)"]
    P4 --> P5["Phase 05: Build Verification & Kiểm chứng trực tiếp trên Huawei Nova 12 SE"]
```

### Phase 01: Phân giải Bìa, Tờ gác & Ảnh EPUB 3 (`EpubFile.kt`)
- Sửa `getBody()`: Nếu `cover.xhtml` có chứa thẻ `img`/`image`, parse HTML thật thay vì gán cứng `cover.jpeg`.
- Nâng cấp `upBookCover()` hỗ trợ chuẩn `properties="cover-image"` trong `<manifest>`.
- Nâng cấp `getImage()` với thuật toán fallback 4 tầng (đường dẫn chuẩn, bóc tách `OEBPS/`, thêm `OEBPS/`, tìm kiếm theo tên file).

### Phase 02: Phẳng hóa Mục lục & Dóng hàng Dấu chấm (`EpubReaderContentFormatter.kt` & `ContentProcessor.kt`)
- Thêm `nav`, `ol`, `ul`, `dl` vào `containerTags`.
- Phẳng hóa từng thẻ `li` thành block paragraph chứa anchor `<a>`.
- Định dạng dấu chấm dóng hàng số trang (Dotted Leaders).
- Bảo vệ từ khóa "Mục lục" không bị bộ lọc watermark xóa nhầm khi nằm trong thẻ heading.

### Phase 03: Tinh chỉnh Bố cục Mở Chương (`TextChapterLayout.kt` & `ContentProcessor.kt`)
- Suppress tiêu đề tự sinh `finalTitle` khi chương đã có khối Opener Head (`h1` + `h2`).
- Căn giữa và khống chế chiều cao ảnh dingbat đèn lồng trong `.hero` (tối đa 22% chiều cao màn hình đọc).
- Căn trái (`start-align`) cho tiểu mục `h3.subheading` (`1. Đống củi biến mất`).

### Phase 04: Drop Cap & Engine Chú thích Chân trang In-Page
- Tinh chỉnh Drop Cap `N`: Cao chuẩn 3 dòng, không thụt lề `\u3000\u3000`, ôm dòng 1-3 mượt mà.
- Triển khai **In-page Footnote Engine**:
  - Trích xuất chú thích từ `notes.xhtml` theo `epub:type="noteref"`.
  - Tính toán và bố trí khối chú thích tại đáy trang, vẽ đường kẻ ngang hairline divider và dòng chú thích cỡ chữ 0.85em.

### Phase 05: Kiểm chứng & Triển khai Thực tế trên Huawei Nova 12 SE
- Chạy toàn bộ Unit Test suite (`testAppDebugUnitTest`).
- Build và cài đặt debug APK lên Huawei Nova 12 SE.
- Xóa cache sách cũ trên thiết bị.
- Mở sách và chụp ảnh màn hình đối chiếu 1:1 với các ảnh mẫu tham chiếu.

---

## IV. Tiêu chí Nghiệm thu (Definition of Done)

1. ✅ **Bìa sách & Tờ gác:** Hiển thị ảnh nghệ thuật tràn viền sắc nét, 100% không đè tiêu đề text.
2. ✅ **Mục lục:** Căn giữa tiêu đề `MỤC LỤC`, từng dòng có dấu chấm dóng hàng đẹp mắt, không lộ bất kỳ thẻ HTML nào.
3. ✅ **Đầu chương 1:**
   - Không lặp tiêu đề.
   - Nhãn `CHƯƠNG MỘT` và Tiêu đề `CHUYỆN NẠN SÓI Ở BẮC ĐẠI HOANG` căn giữa trang nhã.
   - Đèn lồng dingbat vừa vặn, căn giữa.
   - Tiểu mục `1. Đống củi biến mất` căn trái in đậm.
   - Drop Cap `N` cao 3 dòng, thụt lề bao quanh chuẩn mực.
   - **Chú thích số 1 hiển thị ngay tại chân trang** với đường kẻ ngang phân cách mỏng.
4. ✅ Toàn bộ nội dung Đầu chương 1 và Chú thích nằm vừa vặn, cân đối trên **Trang 1** y hệt ảnh mẫu `media_1793781444138_a16a1f24.jpg`!
