# Phase 02: Luồng Yêu Cầu Quyền `MANAGE_EXTERNAL_STORAGE` Thông Minh Trên Android 11+ / Huawei

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Xây dựng cơ chế phát hiện và hướng dẫn người dùng cấp quyền `MANAGE_EXTERNAL_STORAGE` (Quyền quản lý tất cả tệp) một cách thanh lịch, giúp người dùng tận dụng tối đa tốc độ đọc file gốc và tránh các rào cản Scoped Storage trên Huawei HarmonyOS / Android 14.

## Requirements

### Functional
- [ ] Bổ sung helper `StoragePermissionUtils.kt`:
  - `hasStoragePermission(): Boolean`: Kiểm tra `Environment.isExternalStorageManager()` trên Android 11+ (API 30+), hoặc `READ_EXTERNAL_STORAGE` trên Android < 11.
  - `requestStoragePermission(context: Activity/Context)`: Gọi `PermissionsCompat.Builder().addPermissions(*Permissions.Group.STORAGE)` hoặc mở trực tiếp `PermissionActivity` với `TYPE_MANAGE_ALL_FILES_ACCESS`.
- [ ] Tích hợp vào `ImportBookScreen.kt` & `ImportBookViewModel.kt`:
  - Khi người dùng vào màn hình "Nhập sách cục bộ" (Import Book), nếu chưa có quyền `MANAGE_EXTERNAL_STORAGE`, hiển thị Banner / Card thông báo thân thiện: "Để đọc và quét toàn bộ sách trên bộ nhớ nhanh nhất, bạn nên cấp quyền Quản lý tệp [Cấp quyền ngay]".
  - Nút "Cấp quyền ngay" kích hoạt 1-click dẫn thẳng vào trang Cài đặt cấp quyền của hệ thống.
- [ ] Tích hợp vào `BookshelfScreen.kt` & `BookshelfViewModel.kt`:
  - Khi có sách cục bộ trong giá sách nhưng chưa có quyền `MANAGE_EXTERNAL_STORAGE`, hiển thị snackbar/banner gợi ý cấp quyền để tối ưu hóa hiệu năng mở sách.

### Non-Functional
- Không gây phiền toái: Banner có thể đóng tạm thời (`Dismiss`), không chặn ép người dùng nếu họ chỉ muốn dùng SAF.
- Phù hợp giao diện Material Design 3 và Miuix theo thiết kế tổng thể của dự án.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/help/permission/StoragePermissionUtils.kt` (New)
- `app/src/main/java/io/legado/app/ui/book/import/local/ImportBookScreen.kt`
- `app/src/main/java/io/legado/app/ui/book/import/local/ImportBookViewModel.kt`
- `app/src/main/java/io/legado/app/ui/main/bookshelf/BookshelfScreen.kt`
- `app/src/main/res/values/strings.xml` & `app/src/main/res/values-vi/strings.xml`

## Test Criteria
- [ ] Màn hình Import Book hiển thị đúng thông báo khi quyền bị thiếu.
- [ ] Bấm nút dẫn đúng vào trang cài đặt quyền trên thiết bị Huawei.
