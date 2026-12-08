# Phase 01: Đại Tu Toạ Độ Vẽ & RenderNode Cho Cover/Endpaper

Status: ⬜ Pending
Dependencies: None

## Objective
Sửa triệt để lỗi không hiển thị được Bìa sách (`cover.xhtml`) và Tờ gác (`endpaper.xhtml`) trong truyện Hàng Xóm Của Tôi Là Yêu Quái.

## Requirements
### Functional
- [ ] Bìa sách (trang 1) hiển thị ảnh bìa đầy đủ, sắc nét, căn giữa trang.
- [ ] Tờ gác (trang 2) hiển thị ảnh tờ gác đầy đủ, sắc nét, căn giữa trang.
- [ ] Các ảnh trong chương nội dung (như lồng đèn `dingbat_001.png` ở Chương 1) tiếp tục hiển thị chuẩn xác, không bị ảnh hưởng.

### Technical & Non-Functional
- [ ] Chuẩn hoá toạ độ tuyệt đối `startX` và `startY` trong `TextChapterLayout.setTypeImage()` khớp 100% với `visibleRect` của `ContentTextView`.
- [ ] Bỏ qua RenderNode lồng nhau đối với trang đơn ảnh (`TextLine(isImage=true)`) trong `TextLine.draw()` để tránh drop display list trên Android 14/15.
- [ ] Fallback tức thì đọc từ `book.coverUrl` đối với ảnh bìa trong `ImageProvider.getImage()`.

## Files to Modify
- `app/src/main/java/io/legado/app/ui/book/read/page/provider/TextChapterLayout.kt`
- `app/src/main/java/io/legado/app/ui/book/read/page/entities/TextLine.kt`
- `app/src/main/java/io/legado/app/model/ImageProvider.kt`
- `app/src/main/java/io/legado/app/model/localBook/EpubFile.kt`

## Test Criteria
- [ ] Compile debug Kotlin thành công.
- [ ] Mở trang bìa và tờ gác trên thiết bị thật Huawei, không còn màn hình đen.
