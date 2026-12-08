# Phase 03: Nạp Mục Lục & Cập Nhật Tiến Độ Sách Tức Thì Khi Import

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

## Objective
Ngăn chặn triệt để tình trạng sách sau khi nạp hiển thị rỗng `0 chương` / `0.0%` / `durChapterTitle: null`, đồng thời phòng vệ luồng mở sách trong `ReadBookViewModel` để không bị kẹt ở hộp thoại chọn thư mục SAF khi gặp lỗi quyền.

## Requirements

### Functional
- [ ] Trong `ImportBookViewModel.kt`:
  - Trong `importPickedBookFiles` và `addSingleToBookshelf`: Sau khi `LocalBook.importFiles(uris)` hoàn tất, chạy một tác vụ ngầm ngắn (`viewModelScope.launch(Dispatchers.IO)`) gọi `LocalBook.getChapterList(book)` để nạp trước danh sách chương và metadata cơ bản cho sách vừa nạp.
  - Cập nhật ngay `book.totalChapterNum`, `book.durChapterTitle`, `book.latestChapterTitle` vào DB.
- [ ] Trong `ReadBookViewModel.kt:3084-3095`:
  - Trong `checkLocalBookFileExist(book)`:
    - Nếu gặp `SecurityException` hoặc `FileNotFoundException` do quyền tệp: Kiểm tra xem app đã có quyền `MANAGE_EXTERNAL_STORAGE` chưa. Nếu chưa có, kích hoạt hiệu ứng / hiển thị thông báo rõ ràng "Ứng dụng cần quyền quản lý tệp để mở sách này [Cấp quyền]" thay vì tự động gọi `requestBooksDirPicker(reloadChapterList = false)` khiến hiện popup SAF DocumentPicker mù mờ gây kẹt UI.
  - Khi `loadChapterListAwait(book)` chạy: Đảm bảo có retry tự động thông qua SAF nếu mở file descriptor thất bại.

### Non-Functional
- Tác vụ nạp mục lục chạy song song trong Dispatchers.IO, không làm đơ giao diện ImportBook.
- Dung sai lỗi cao: Nếu 1 cuốn sách trong danh sách nạp bị hỏng cấu trúc, các cuốn còn lại vẫn tiếp tục được nạp bình thường.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/book/import/local/ImportBookViewModel.kt`
- `app/src/main/java/io/legado/app/ui/book/read/ReadBookViewModel.kt`
- `app/src/main/java/io/legado/app/model/localBook/LocalBook.kt`

## Test Criteria
- [ ] Sách sau khi chọn Thêm vào giá sách hiển thị ngay số chương thực tế (ví dụ: 25 chương hoặc 2934 chương) thay vì 0 chương.
- [ ] Bấm mở sách không còn văng lỗi "文件不存在" hay popup DocumentPicker kỳ lạ.
