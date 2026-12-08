# Phase 04: Unit Tests, Build APK Debug & Xác Thực Runtime Trên Huawei Nova 12 SE

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03

## Objective
Kiểm thử toàn diện, biên dịch mã nguồn Kotlin, đóng gói APK debug, cài đặt trực tiếp lên thiết bị Huawei Nova 12 SE và kiểm chứng người dùng nạp - mở sách thành công 100%.

## Requirements

### Functional
- [ ] Unit test:
  - Test case kiểm tra `Book.getLocalUri()` khi có và không có `MANAGE_EXTERNAL_STORAGE`.
  - Test case kiểm tra `UriExtensions.inputStream()` với ContentResolver fallback.
- [ ] Compile check:
  - Chạy `.\gradlew.bat :app:compileAppDebugKotlin` không có lỗi.
- [ ] Đóng gói & Cài đặt:
  - Đóng gói APK debug `.\gradlew.bat assembleAppDebug`.
  - Cài đặt lên thiết bị Huawei Nova 12 SE bằng lệnh ADB (`adb -s 2FK0224429001286 install -r ...`).
- [ ] Xác thực Runtime trực tiếp trên máy Huawei Nova 12 SE:
  - Trường hợp 1: Chưa cấp `MANAGE_EXTERNAL_STORAGE` (quyền mặc định sau khi cài) -> Mở app -> Vào Giá sách hoặc Nhập sách -> Nạp sách EPUB/TXT qua SAF -> Mở đọc bình thường (nhờ ContentResolver + Internal Cache) mà không bị lỗi `EACCES`.
  - Trường hợp 2: Bấm cấp quyền `MANAGE_EXTERNAL_STORAGE` qua banner/dialog -> Chuyển sang đọc trực tiếp siêu tốc.
  - Kiểm tra mục lục hiển thị đầy đủ chương, bìa sách, chữ trang đầu mượt mà.

## Files to Create/Modify
- `app/src/test/java/io/legado/app/model/localBook/LocalBookUriResolverTest.kt` (New)
- `all_global_errors.jsonl` (Cập nhật ghi nhận fix ERR_0117)
- `project_progress.json` (Cập nhật tiến độ Milestone P180 hoàn tất)

## Test Criteria
- [ ] `compileAppDebugKotlin` và Unit test PASS 100%.
- [ ] Thiết bị Huawei Nova 12 SE mở được cả `Co Chan Nhan - Co Chan Nhan.epub` và `Hàng Xóm Của Tôi Là Yêu Quái...epub`.
