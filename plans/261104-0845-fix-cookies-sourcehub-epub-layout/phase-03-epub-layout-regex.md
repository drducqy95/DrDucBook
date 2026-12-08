# Phase 03: Khắc Phục Lỗi Regex Bố Cục Chương & Bảo Toàn Chuẩn Bố Cục Sách EPUB

## 1. Phân Tích Nguyên Nhân Gốc (Root Cause)

### Vấn Đề 1: Thiếu Regex Mục Lục Tiếng Việt Khi Nhập Sách TXT / Ngoài
- Trong `app/src/main/assets/defaultData/txtTocRule.json`:
  - 100% quy tắc phân tách chương là tiếng Trung (`第...章`, `...回`, `...节`) hoặc tiếng Anh (`Chapter ...`).
  - Hoàn toàn KHÔNG CÓ quy tắc nhận diện chương tiếng Việt (`Chương 1`, `Hồi 1`, `Quyển 1`, `Phần 1`, `Tiết 1`, `Ngoại truyện`, `Mở đầu`, `Lời nói đầu`, `Vĩ thanh`, `Hậu ký`...).
  - **Hậu quả nghiêm trọng:** Khi người dùng nhập file truyện TXT tiếng Việt hoặc tài liệu rời ngoài:
    - `getTocRule(blockContent)` không khớp được quy tắc nào.
    - Ứng dụng rơi vào cơ chế cứu cánh `analyze()` không quy tắc: **cắt văn bản thành các khối 10KB cố định** và đặt tên chương tiếng Trung `第1章(1)`, `第1章(2)`, làm xé nát giữa chừng câu chữ và phá hủy hoàn toàn bố cục chương truyện!

### Vấn Đề 2: Tự Động Thụt Đầu Dòng (`\u3000\u3000`) Làm Hỏng Thẻ `<usehtml>` Của EPUB
- Trong `EpubReaderContentFormatter.kt`:
  - Khi phân tích thẻ EPUB có CSS đặc biệt (như Drop Cap chữ to đầu dòng, căn giữa thơ ca, căn phải chữ ký tác giả, bảng biểu):
  - Nội dung được đóng gói vào khối: `<usehtml><legado-align-...>...</legado-align-...></usehtml>`.
- Trong `ContentProcessor.kt` dòng 260:
  ```kotlin
  contents.add("${ReadBookConfig.paragraphIndent}$paragraph")
  ```
  - `ContentProcessor` vô tình chèn thụt lề `paragraphIndent` (`\u3000\u3000` - 2 khoảng trắng toàn phần của chữ Hán) vào đằng trước TẤT CẢ các đoạn, bao gồm cả các đoạn `<usehtml>`!
- Trong `TextChapterLayout.kt` dòng 368:
  ```kotlin
  val text = content.trim()
  ...
  else if (text.startsWith("<usehtml>")) {
      setTypeHtml(...)
  }
  ```
  - Hàm `trim()` chuẩn của Java/Kotlin chỉ loại bỏ các ký tự ASCII `<= ' '` (mã code <= 32).
  - Khoảng trắng toàn phần `\u3000` có mã Unicode là 12288 (`0x3000`) nên **hoàn toàn KHÔNG bị cắt đi** bởi `content.trim()`!
  - Kết quả: `text` bắt đầu bằng `\u3000\u3000<usehtml>`, khiến điều kiện `text.startsWith("<usehtml>")` trả về **FALSE**!
  - **Hậu quả thảm họa:** Khối HTML không được đưa vào bộ dựng giao diện giàu HTML (`setTypeHtml`), mà bị rơi xuống bộ dựng văn bản thô (Plain Text), in ra nguyên văn chuỗi thẻ HTML `<usehtml><p class="dropcap">...` trên màn hình người đọc, hoặc làm vỡ nát toàn bộ căn lề, font chữ và hình ảnh gốc của người đóng gói EPUB!

### Vấn Đề 3: Các Bộ Lọc Cưỡng Bức (`reSegment` & Xóa Thẻ Heading)
- `reSegment` áp dụng quy tắc gộp dòng văn bản thuần của TXT lên EPUB, làm mất các đoạn ngắt dòng có chủ đích của tác giả trong thơ, kịch, hội thoại.
- `EpubFile.kt` và `ContentProcessor.kt` xóa tiêu đề gốc trong body rồi chèn lại tiêu đề dạng thô mất sạch CSS.

---

## 2. Kế Hoạch Triển Khai Chi Tiết

### Bước 1: Bổ Sung Toàn Diện Regex Mục Lục Tiếng Việt Vào `txtTocRule.json`
Thêm các quy tắc tiếng Việt với độ ưu tiên cao:
1. **Chương Tiếng Việt Chuẩn (Số Ả Rập & Chữ Hán-Việt):**
   - Pattern: `^[ \t　]{0,4}(?:Chương|Hồi|Quyển|Phần|Tiết|Tập|Mục)\s{0,4}[\dIVXLCDMivxlcdm一-龥零一二三四五六七八九十百千万]+(?:[.:\-— ]{1,3}.{0,50})?$`
2. **Các Phần Đặc Biệt (Mở Đầu, Lời Tựa, Ngoại Truyện, Hậu Ký):**
   - Pattern: `^[ \t　]{0,4}(?:Mở đầu|Lời mở đầu|Lời nói đầu|Lời tựa|Dẫn nhập|Tiết tử|Vĩ thanh|Hậu ký|Kết thúc|Ngoại truyện|Phiên ngoại|Đặc biệt)(?:[.:\-— ]{1,3}.{0,50})?$`
3. Đảm bảo nạp tự động vào Room Database khi khởi chạy ứng dụng hoặc nâng cấp cơ sở dữ liệu quy tắc mục lục.

### Bước 2: Bảo Vệ Khối `<usehtml>` Trong `ContentProcessor.kt`
- Không được chèn thụt lề `paragraphIndent` vào các đoạn đã là mã định dạng HTML hoặc lệnh ngắt trang:
  ```kotlin
  val isHtmlOrSpecial = paragraph.startsWith("<usehtml>") ||
      paragraph.startsWith("</usehtml>") ||
      paragraph == "[newpage]" ||
      (book.isEpub && paragraph.startsWith("<"))

  if (isHtmlOrSpecial) {
      contents.add(paragraph) // Giữ nguyên 100%, tuyệt đối không chèn thụt lề
  } else {
      contents.add("${ReadBookConfig.paragraphIndent}$paragraph")
  }
  ```

### Bước 3: Sửa Lỗi Nhận Diện `<usehtml>` Trong `TextChapterLayout.kt`
- Cắt sạch cả khoảng trắng toàn phần `\u3000` trước khi so sánh thẻ:
  ```kotlin
  val trimmedText = content.trim { it <= ' ' || it == '　' }
  if (trimmedText == "[newpage]") {
      prepareNextPageIfNeed()
      return@forEachIndexed
  } else if (trimmedText.startsWith("<usehtml>")) {
      val innerHtml = trimmedText.removePrefix("<usehtml>").removeSuffix("</usehtml>")
      setTypeHtml(imageStyle, book, innerHtml)
      return@forEachIndexed
  }
  ```

### Bước 4: Bảo Toàn Tối Ưu Bố Cục Cho File EPUB
- **Tắt `reSegment` cho sách EPUB:** Trong `ContentProcessor.kt`, nếu `book.isEpub`, bỏ qua `reSegment` để giữ nguyên ngắt dòng HTML gốc.
- **Bảo toàn CSS căn lề (Left, Right, Center, Justify):** Đảm bảo `EpubReaderContentFormatter` trích xuất chính xác `text-align` từ class CSS hoặc style inline và chuyển vào thuộc tính để `DropCapHtmlSupport` / `StaticLayout` hiển thị chuẩn xác.
- **Giữ nguyên Drop Cap nghệ thuật:** Bảo đảm chữ cái đầu đoạn dropcap hiển thị mượt mà không bị đẩy lùi bởi indent giả.
