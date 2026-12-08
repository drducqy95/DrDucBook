# Phase 01: Sửa Lỗi Engine Song Ngữ Liên Dòng

Status: ✅ Complete
Dependencies: None

## Objective
Sửa triệt để lỗi sinh mã HTML của `BilingualContentHelper` khiến vỡ bố cục hoặc mất trắng nội dung chương khi bật chế độ đọc Song ngữ; bảo đảm tương thích hoàn toàn với `ContentProcessor` và `TextChapterLayout`.

## Requirements

### Functional
1. `BilingualContentHelper.buildInterlinearBilingualHtml()` phải luôn đóng thẻ `</usehtml>` hợp lệ ở cuối chuỗi kết quả.
2. Xử lý chuẩn xác khi văn bản gốc hoặc văn bản dịch là HTML/EPUB XHTML (loại bỏ hoặc bảo vệ thẻ HTML lồng nhau, không để thẻ `<p>` bị biến dạng).
3. Đảm bảo thuật toán căn dòng liên dòng (câu gốc nhỏ màu ghi phía trên, câu dịch phía dưới) xử lý tốt cả trường hợp số lượng câu/đoạn lệch nhau giữa bản gốc và bản dịch.
4. Đảm bảo màu sắc câu gốc hiển thị rõ ràng trên cả Dark Theme và Light Theme (hoặc theo theme reader).

### Non-Functional
- Render mượt mà, không giật lag khi phân trang chương dài (> 50.000 ký tự).
- Giữ nguyên cơ chế cache layout và pagination của `TextChapterLayout`.

## Implementation Steps
1. Mở `app/src/main/java/io/legado/app/help/book/BilingualContentHelper.kt`:
   - Thêm `sb.append("</usehtml>")` trước khi trả về chuỗi.
   - Làm sạch thẻ HTML thừa từ `originalContent` (dùng regex hoặc `stripHtmlTags`) trước khi tách câu để tránh chèn thẻ HTML hỏng vào bên trong `<font>` và `<small>`.
   - Cải tiến `SENTENCE_SPLIT_REGEX` để hỗ trợ cả dấu câu tiếng Việt và tiếng Trung (`.`, `!`, `?`, `。`, `！`, `？`, `\n`).
2. Kiểm tra `ContentProcessor.kt` và `TextChapterLayout.kt`:
   - Đảm bảo `AppPattern.useHtmlRegex` khớp chính xác khối HTML song ngữ mới sinh ra.
   - Đảm bảo `TextChapterLayout.setTypeHtml` phân trang và vẽ đúng các dòng song ngữ.
3. Cập nhật unit test `OrientalCoverAndDictTest.kt` kiểm tra `html.endsWith("</usehtml>")` và xác thực cấu trúc DOM song ngữ.

## Files to Modify
- `app/src/main/java/io/legado/app/help/book/BilingualContentHelper.kt`
- `app/src/main/java/io/legado/app/ui/book/read/page/provider/TextChapterLayout.kt`
- `app/src/test/java/io/legado/app/help/dict/OrientalCoverAndDictTest.kt`

## Test Criteria
- [ ] `buildInterlinearBilingualHtml` luôn bắt đầu bằng `<usehtml>` và kết thúc bằng `</usehtml>`.
- [ ] Thử nghiệm bật Song ngữ trên chương truyện: các câu gốc hiển thị màu xám/muted phía trên, câu dịch tiếng Việt hiển thị phía dưới, không bị mất đoạn hay văng lỗi.

---
Next Phase: [phase-02-dict-rules-and-vietnamese-lookup.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261106-0550-fix-dictionary-and-bilingual-mode/phase-02-dict-rules-and-vietnamese-lookup.md)
