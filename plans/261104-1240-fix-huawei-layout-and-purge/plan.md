# Kế Hoạch Hoàn Thiện Hiển Thị CSS EPUB Gốc & Bộ Lọc Tinh Chỉnh Nội Dung

> **Milestone:** P174  
> **Path:** `plans/261104-1240-fix-huawei-layout-and-purge/plan.md`  
> **Target Device:** Huawei Nova 12 SE (`HBN-LX9`, Serial: `2FK0224429001286`, Package: `com.drducbook.app.debug`)  
> **Tài liệu tham chiếu:** File EPUB gốc `Co Chan Nhan - Co Chan Nhan.epub` & database [`tools/huawei_legado.db`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/tools/huawei_legado.db)  
> **Trạng thái:** DRAFT - Chờ phê duyệt từ User (`/code` hoặc "ok")  

---

## 1. MỤC TIÊU TỔNG THỂ (ARCHITECTURAL GOALS)

Hệ thống cần đạt được sự cân bằng hoàn hảo giữa **2 trụ cột đối lập**:
1. **Trụ cột 1 - Hiển thị trung thực CSS gốc của sách (High-Fidelity CSS Rendering):**
   - Tôn trọng 100% ý đồ nghệ thuật của người tạo sách EPUB: Thụt đầu dòng (`text-indent`), căn lề (`text-align`), in đậm (`font-weight`), in nghiêng (`font-style`), cỡ chữ tương đối (`font-size`), màu sắc (`color`), thơ và trích dẫn (`blockquote`, `poem`).
2. **Trụ cột 2 - Tinh chỉnh linh hoạt & Lọc rác (DOM-Aware Content Purging & Customization):**
   - Cho phép người đọc áp dụng quy tắc Lọc rác (Replace Rules), quy trình tiền xử lý (`BookContentProcess`), sửa đổi nội dung và tùy biến giao diện đọc (cỡ chữ, font, lề trang, chế độ ngày/đêm) mà **không làm phá vỡ cấu trúc CSS/HTML** và **không làm mất tính năng lọc rác**.

---

## 2. PHÂN TÍCH NGUYÊN NHÂN GỐC TỪ THỰC TẾ HUAWEI

Từ việc bóc tách trực tiếp file cache `00003-92558071e84595a0.nb` và file `stylesheet.css` trên thiết bị Huawei:

| Vấn đề quan sát | Nguyên nhân trong file gốc | Nguyên nhân trong mã nguồn App |
|---|---|---|
| **Đầu dòng không thụt lề** | File CSS gốc có `p { text-indent: 20pt; }` rất chuẩn. | [`EpubReaderContentFormatter.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/model/localBook/EpubReaderContentFormatter.kt) bỏ qua `text-indent`; Android `HtmlCompat` không hỗ trợ CSS indent; [`TextChapterLayout.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/ui/book/read/page/provider/TextChapterLayout.kt) dựng `StaticLayout` với `indents = null`. |
| **Lọc rác không chạy (`Dịch: lamlamyu17`)** | File gốc chứa dòng watermark `<p>Dịch: lamlamyu17</p>`. | [`Book.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/data/entities/Book.kt#L233) ép `useReplaceRule = false` cho mọi sách EPUB; [`ContentProcessor.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/help/book/ContentProcessor.kt#L178) giấu tiệt toàn bộ thẻ `<usehtml>` thành placeholder tiếng Trung mù khiến replace rules không quét được. |
| **Tiêu đề lặp 2-3 lần** | File gốc chứa cả `<h1>Tiêu đề</h1>`, `<p>Quyển 1...</p>` và `<p>Tiêu đề</p>`. | [`ContentProcessor.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/help/book/ContentProcessor.kt#L114) dùng regex `^...` bị chặn bởi tag `<usehtml>` và chỉ kiểm tra dòng 1, bỏ qua dòng lặp thứ 3 sau dòng Quyển. |
| **Chữ bị kéo dãn khoảng cách** | File CSS gốc có `p { text-align: justify; }`. | App bọc `<legado-align-justify>` quanh mọi đoạn văn; hàm `justifyHtmlLine()` trong `TextChapterLayout.kt` ép căn đều 2 bên lên cả dòng tiêu đề/phụ đề ngắn. |

---

## 3. KIẾN TRÚC GIẢI PHÁP CHI TIẾT (ARCHITECTURE DESIGN)

```mermaid
flowchart TD
    subgraph S1["1. CSS Extraction & Preservation"]
        A["EPUB XHTML + stylesheet.css"] --> B["EpubReaderContentFormatter.kt"]
        B -->|Parse CSS| C["Bóc tách: text-indent, text-align, font-weight, font-style, color, size"]
        C -->|Đóng gói thẻ| D["HTML Nodes với data-legado-* & thẻ chuẩn b, i, u"]
    end

    subgraph S2["2. DOM-Aware Purging & Fine-Tuning"]
        D --> E["ContentProcessor.kt"]
        E -->|Quét Text Nodes| F["Áp dụng Replace Rules & BookContentProcess"]
        F -->|Bảo vệ Tag| G["Thẻ tag & thuộc tính CSS được giữ nguyên 100%"]
        F -->|Dọn rác rỗng| H["Loại bỏ thẻ rỗng <p></p> sau khi xóa watermark"]
        E -->|Khử trùng tiêu đề| I["Loại bỏ tiêu đề lặp sau Quyển..."]
    end

    subgraph S3["3. High-Fidelity Canvas Rendering"]
        G --> J["TextChapterLayout.kt & DropCapHtmlSupport.kt"]
        H --> J
        I --> J
        J -->|LeadingMarginSpan| K["Thụt đầu dòng chuẩn xác theo CSS / ReadBookConfig"]
        J -->|Chống giãn dòng ngắn| L["Chỉ justify khi dòng >= 70% độ rộng"]
        J -->|TextHtmlColumn| M["Hiển thị Canvas: Bold, Italic, Color, Underline trung thực"]
    end
```

---

## 4. KẾ HOẠCH TRIỂN KHAI THEO 4 PHASES

### Phase 01: Nâng Cấp Engine Bóc Tách & Bảo Toàn CSS Gốc EPUB
- **Task 174.1.1: Trích xuất và áp dụng đầy đủ CSS Stylesheet (`EpubReaderContentFormatter.kt`)**
  - Mở rộng hàm `cssRules`: Bóc tách không chỉ `text-align`, mà cả:
    - `text-indent`: Nhận diện các giá trị `20pt`, `2em`, `1.5em`, hoặc `0` (gán thuộc tính `data-legado-indent`).
    - `font-weight: bold / 700`: Bọc thẻ `<b>` hoặc gán thuộc tính in đậm cho text node tương ứng.
    - `font-style: italic`: Bọc thẻ `<i>` hoặc gán thuộc tính in nghiêng (cho thơ, lời dẫn, ghi chú).
    - `font-size`: Chuyển đổi cỡ chữ tương đối thành thẻ `<h1>`..`<h6>`, `<big>`, `<small>`.
    - `color`: Lưu mã màu chữ hex/rgb để hiển thị điểm nhấn văn bản.
  - Đảm bảo cascade: Stylesheet CSS $\rightarrow$ Inline style attribute $\rightarrow$ Inherited styles.
- **Task 174.1.2: Chuẩn hóa khối HTML `<usehtml>`**
  - Đảm bảo các khối nội dung mang phong cách CSS đặc thù được đóng gói vào `<usehtml>` an toàn, không bị mất tag khi lưu cache chương.

---

### Phase 02: Tinh Chỉnh Nội Dung, Lọc Rác Xuyên Thấu & Khử Trùng Tiêu Đề
- **Task 174.2.1: Kích hoạt Lọc Rác EPUB theo cấu hình toàn cục (`Book.kt`)**
  - Trong [`Book.getUseReplaceRule()`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/data/entities/Book.kt#L227): Tôn trọng `AppConfig.replaceEnableDefault` cho sách EPUB thay vì ép buộc tắt.
- **Task 174.2.2: Lọc rác trên Text Nodes bên trong HTML (`ContentProcessor.kt`)**
  - Thay vì giấu toàn bộ `<usehtml>` thành chuỗi placeholder mù:
    - Bóc tách nội dung HTML bên trong từng khối.
    - Áp dụng Replace Rules và `BookContentProcess` lên **Text Nodes** (phần chữ hiển thị), bảo vệ tuyệt đối các tag HTML và thuộc tính CSS.
    - Tự động dọn sạch các đoạn văn rỗng sau khi xóa watermark (ví dụ `<p></p>`).
- **Task 174.2.3: Bộ lọc rác watermark tiếng Việt mặc định thông minh**
  - Tích hợp bộ regex chuẩn: `^(Dịch|Biên dịch|Chuyển ngữ|Nguồn|Biên tập|Edit|Converter|Nguồn truyện|Đăng bởi|Website)\s*[:：].*$`.
- **Task 174.2.4: Khử trùng lặp tiêu đề chương đa dòng**
  - So khớp tiêu đề không phân biệt tag HTML ở 3-5 dòng đầu chương.
  - Tự động nhận diện và loại bỏ tiêu đề lặp lại sau dòng `Quyển 1: Ma Tính Không Đổi`.

---

### Phase 03: Hiển Thị Trực Quan (Layout & Canvas Typography Renderer)
- **Task 174.3.1: Cơ chế Thụt Đầu Dòng Đoạn Văn HTML (`DropCapHtmlSupport.kt` & `TextChapterLayout.kt`)**
  - Gán `LeadingMarginSpan.Standard` cho các đoạn văn `<p>` thông thường (bao gồm cả các đoạn đối thoại `"..."`).
  - Khoảng thụt lề: Tính theo CSS `text-indent` (nếu có) hoặc theo `ReadBookConfig.paragraphIndent.length * indentCharWidth` của người đọc.
  - Bỏ qua thụt lề đối với tiêu đề `h1..h6`, dòng căn giữa (`legado-align-center`), và đoạn văn đã có DropCap.
- **Task 174.3.2: Chống Giãn Khoảng Cách Chữ Dòng Ngắn (`TextChapterLayout.kt`)**
  - Chỉ cho phép `justifyHtmlLine` khi độ dài dòng $\ge 70\%$ chiều rộng màn hình.
  - Các dòng ngắn, tiêu đề và dòng kết thúc đoạn được căn lề tự nhiên, không bị kéo dãn khoảng cách chữ.
- **Task 174.3.3: Nâng cấp `TextHtmlColumn.kt` hỗ trợ In Đậm (Bold) & Màu Sắc**
  - Cập nhật `TextHtmlColumn` nhận diện `StyleSpan(Typeface.BOLD)` để vẽ chữ in đậm trung thực trên Canvas.
  - Đồng bộ màu chữ và in nghiêng với theme đọc (ngày/đêm).

---

### Phase 04: Unit Test, Build Verification & Kiểm Chứng Runtime Trên Huawei
- **Task 174.4.1: Viết Unit Test Tự Động**
  - Thêm test trong [`ContentProcessorEpubTest.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/test/java/io/legado/app/help/book/ContentProcessorEpubTest.kt) và [`DropCapHtmlSupportTest.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/test/java/io/legado/app/ui/book/read/page/provider/DropCapHtmlSupportTest.kt):
    1. Kiểm tra trích xuất CSS `text-indent` và gán `LeadingMarginSpan` thụt đầu dòng.
    2. Kiểm tra Replace Rules xóa watermark `Dịch: lamlamyu17` xuyên qua thẻ HTML mà không phá vỡ tag.
    3. Kiểm tra khử trùng lặp tiêu đề sau dòng `Quyển 1...`.
    4. Kiểm tra chữ in đậm (`<b>`), in nghiêng (`<i>`) và chống giãn dòng ngắn.
- **Task 174.4.2: Biên dịch & Cài đặt lên thiết bị Huawei**
  - Chạy `compileAppDebugKotlin` và build APK Debug.
  - Cài đặt bản debug mới lên Huawei Nova 12 SE (`adb install -r`).
  - Xóa cache chương cũ trên thiết bị, mở sách kiểm chứng: hiển thị chuẩn CSS gốc (thụt lề, căn giữa, in đậm), sạch 100% watermark, không lặp tiêu đề.

---

## 5. RỦI RO & BIỆN PHÁP KIỂM SOÁT

| Rủi ro tiềm ẩn | Mức độ | Biện pháp kiểm soát kiến trúc |
|---|---|---|
| CSS của EPUB chứa mã màu xung đột với chế độ đọc ban đêm (Dark Mode) | Trung bình | Kiểm tra `textColor` trong `TextHtmlColumn`: nếu ở Night Theme và màu CSS có độ tương phản quá thấp so với nền tối, tự động điều chỉnh độ sáng (luminance) đảm bảo đọc rõ. |
| Replace Rules dùng regex quá rộng làm hỏng tag HTML | Cao | Chỉ áp dụng regex trên Text Nodes (phần văn bản hiển thị) thông qua DOM Jsoup; các thuộc tính tag và CSS selector được bảo vệ tách biệt. |
| Hiệu năng parse CSS làm chậm tốc độ mở chương | Thấp | CSS chỉ parse 1 lần khi bóc tách chương vào cache `.nb`; khi đọc từ cache không cần parse lại CSS. |

---

## 6. QUY TRÌNH TIẾP THEO (TRINITY PROTOCOL)

Agent tuân thủ nghiêm ngặt **Prime Directive** (Workflow Governance):
- **⛔ BLOCKER:** KHÔNG viết code implementation cho đến khi người dùng duyệt plan.

Vui lòng xác nhận **"ok"** hoặc gõ **`/code`** để bắt đầu triển khai Phase 01!
