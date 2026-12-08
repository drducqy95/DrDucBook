# Phase 02: Tối Ưu Hóa Siêu Tốc Chương Mục Lục Cổ Chân Nhân

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Tăng tốc độ tải và phân trang chương Mục lục (`toc.xhtml` 2.938 liên kết) trong truyện Cổ Chân Nhân, đạt độ mượt mà tương đương engine vBook.

## Requirements
### Functional
- [ ] Mở chương Mục lục hiển thị danh sách chương nhanh chóng, mượt mà.
- [ ] Nhấp vào bất kỳ chương nào trong danh sách vẫn nhảy đến chương tương ứng chính xác.

### Technical & Non-Functional
- [ ] Nhận diện `isTocChapter` trong `EpubReaderContentFormatter.kt` và `TextChapterLayout.kt`.
- [ ] Tăng batch size lên 120 liên kết/khối để giảm số khối layout từ 50 xuống còn ~25 khối.
- [ ] Fast-path Layout: bỏ qua việc phân tích và kiểm tra Drop Cap, tối giản hóa việc tính toán trong `setTypeHtml()`.

## Files to Modify
- `app/src/main/java/io/legado/app/model/localBook/EpubReaderContentFormatter.kt`
- `app/src/main/java/io/legado/app/ui/book/read/page/provider/TextChapterLayout.kt`

## Test Criteria
- [ ] Unit test và compile thành công.
- [ ] Phân trang chương Mục lục hoàn tất trong vòng dưới 300ms trên thiết bị thật.
