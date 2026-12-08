# Plan: Khắc Phục Lỗi Nạp & Mở Sách Cục Bộ Trên Thiết Bị Huawei / Android 14

Created: 2026-11-06T00:52:00+07:00
Status: 🟢 Completed
Target Device: Huawei Nova 12 SE (HBN-LX9, Android 14 / HarmonyOS 4.2)
Package: `com.drducbook.app.debug` (Application ID: `io.legato.kazusa.debug`)

## Overview
Qua kiểm tra phân tích logcat thực tế và trích xuất cơ sở dữ liệu `legado.db` từ thiết bị Huawei Nova 12 SE, hệ thống phát hiện nguyên nhân gốc rễ khiến ứng dụng debug không thể nạp và mở được sách (báo lỗi `Không thể mở sách cục bộ: ... 文件不存在` và `open failed: EACCES (Permission denied)`):
1. **Lỗi Hijack URI trong `BookExtensions.kt:183-191`**: Sách nạp qua SAF (`content://...`) bị ép chuyển đổi mù quáng sang đường dẫn tuyệt đối `file:///storage/emulated/0/...` chỉ qua điều kiện `directFile.exists()`. Trên Android 11+ (Target SDK 37), `exists()` trả về `true` nhưng tiến trình app bị hệ điều hành chặn quyền đọc (`EACCES`).
2. **Bỏ qua bộ đệm nội bộ trong `BookHelp.kt:218-238`**: Khi URI bị đổi thành `file://`, `uri.isContentScheme()` thành `false`, khiến `BookHelp.getEpubFile()` bỏ qua hoàn toàn cơ chế sao chép vào thư mục cache nội bộ của app (`filesDir/epub_cache`), dẫn đến `ZipFile` và `ParcelFileDescriptor` vấp phải `EACCES`.
3. **Thiếu cơ chế yêu cầu quyền `MANAGE_EXTERNAL_STORAGE`**: App có khai báo trong `AndroidManifest.xml` nhưng không có màn hình/dialog nào kích hoạt xin quyền khi người dùng nạp hoặc mở sách từ bộ nhớ máy.

## Tech Stack
- Frontend/UI: Jetpack Compose Material 3, `ImportBookScreen.kt`, `BookshelfScreen.kt`, `ReadBookActivity.kt`
- Engine: `BookExtensions.kt`, `BookHelp.kt`, `LocalBook.kt`, `UriExtensions.kt`, `EpubFile.kt`, `TextFile.kt`
- Quyền hệ thống: Android SAF (Storage Access Framework), `DocumentsContract`, `MANAGE_EXTERNAL_STORAGE` (`PermissionActivity.kt`)
- Cơ sở dữ liệu: Android Room `legado.db` (Bảng `books`, `chapters`)

## Phases

| Phase | Tên Giai Đoạn | Trạng Thái | Tiến Độ |
|---|---|---|---|
| 01 | Sửa Cơ Chế Phân Giải URI & Chặn Hijack SAF (`BookExtensions`, `UriExtensions`, `BookHelp`) | ✅ Completed | 100% |
| 02 | Luồng Yêu Cầu Quyền `MANAGE_EXTERNAL_STORAGE` Thông Minh Trên Android 11+ / Huawei | ✅ Completed | 100% |
| 03 | Nạp Mục Lục & Cập Nhật Tiến Độ Sách Tức Thì Khi Import (`LocalBook`, `ReadBookViewModel`) | ✅ Completed | 100% |
| 04 | Unit Tests, Build APK Debug & Xác Thực Runtime Trên Huawei Nova 12 SE | ✅ Completed | 100% |

## Quick Commands
- Bắt đầu Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ: `/save-brain`
