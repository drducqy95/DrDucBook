# Phase 01: Sửa Cơ Chế Phân Giải URI & Chặn Hijack SAF sang Raw File

Status: ⬜ Pending
Dependencies: Không có

## Objective
Khắc phục triệt để lỗi `EACCES (Permission denied)` khi mở sách bằng cách bảo toàn SAF `content://` URI khi app không có quyền đọc raw file, đồng thời đảm bảo cơ chế cache nội bộ (`filesDir/epub_cache`) hoạt động liền mạch cho mọi định dạng sách.

## Requirements

### Functional
- [ ] Trong `BookExtensions.kt:getLocalUri()`: Chỉ chuyển đổi SAF URI sang `fileUri` khi và chỉ khi:
  1. `Environment.isExternalStorageManager()` là `true`, HOẶC
  2. `directFile.exists() && directFile.canRead()` VÀ mở thử `FileInputStream` thành công không ném ngoại lệ bảo mật.
  - Nếu không thỏa mãn: BẢO TOÀN NGUYÊN VẸN `content://` URI ban đầu, không ghi đè `localUriCache` bằng `file://` hỏng.
- [ ] Trong `UriExtensions.kt:inputStream()`:
  - Khi URI là `content://`: Gọi `contentResolver.openInputStream(uri)`. Nếu thành công trả về ngay. Nếu thất bại mới thử fallback qua file path nếu `file.canRead()`.
  - Khi URI là `file://`: Kiểm tra `file.canRead()` trước khi `FileInputStream(file)`. Nếu bắt được `SecurityException` hoặc `EACCES` và URI gốc là SAF được lưu trong database, tự động fallback sang ContentResolver.
- [ ] Trong `BookHelp.kt:getEpubFile()`:
  - Khi `uri.isContentScheme()` HOẶC khi `uri.scheme == "file"` nhưng `!file.canRead()`: Tự động dùng `LocalBook.getBookInputStream(book)` để sao chép nội dung vào thư mục cache nội bộ `appCtx.filesDir/cacheEpubFolderName`.
  - Đảm bảo `ZipFile` mở trên tệp cache nội bộ thành công 100% mà không phụ thuộc vào quyền scoped storage bên ngoài.

### Non-Functional
- Tối ưu hóa I/O: Không thử mở stream lặp đi lặp lại nếu đã xác định được quyền.
- Tương thích ngược: Duy trì tốc độ mở file trực tiếp cực nhanh (0ms copy) cho các máy đã được cấp `MANAGE_EXTERNAL_STORAGE`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/help/book/BookExtensions.kt`
- `app/src/main/java/io/legado/app/utils/UriExtensions.kt`
- `app/src/main/java/io/legado/app/help/book/BookHelp.kt`
- `app/src/main/java/io/legado/app/utils/RealPathUtil.kt`

## Test Criteria
- [ ] Unit test giả lập mở `content://` URI khi không có quyền `MANAGE_EXTERNAL_STORAGE` trả về đúng InputStream từ ContentResolver.
- [ ] Unit test xác nhận `Book.getLocalUri()` không đổi sang `file://` nếu `canRead()` trả về false.
