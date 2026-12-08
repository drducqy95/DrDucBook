# Phase 06: Xuất file riêng lẻ từng chương & Xuất toàn bộ thư mục SAF

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Hỗ trợ tính năng xuất file sách nói theo 2 cấp độ: Cho phép người dùng xuất riêng lẻ từng chương qua SAF (`CreateDocument`) hoặc nút Chia sẻ hệ thống qua FileProvider, và xuất toàn bộ cuốn sách ra thư mục ngoài qua SAF (`OpenDocumentTree`).

## Requirements
### Functional
1. **Xuất riêng lẻ từng chương (Single Chapter Export):**
   - Trên mỗi chương trong danh mục chương:
     - Nút **"Xuất file" (Save file SAF)**:
       - Kích hoạt `ActivityResultContracts.CreateDocument("audio/mpeg")` với tên file mặc định là tên chương (ví dụ `Chương 001 - Chương 1_ Công pháp khó tu.mp3`).
       - Người dùng chọn vị trí lưu tùy ý trên máy (Download, Music, Thẻ nhớ SD...).
       - Hệ thống sao chép dữ liệu âm thanh trực tiếp sang Uri được cấp phép qua `AudiobookExporter.exportSingleFile`.
     - Nút **"Chia sẻ file" (System ShareSheet)**:
       - Lấy FileProvider URI của file âm thanh: `FileProvider.getUriForFile(context, AppConst.authority, file)`.
       - Mở Sharesheet hệ thống của Android (`Intent.ACTION_SEND` với type `audio/*`) để gửi nhanh sang Zalo, Telegram, Google Drive, Bluetooth...
2. **Xuất toàn bộ sách dạng thư mục (Folder Tree Export):**
   - Nút nổi bật ở đầu trang danh mục chương: **"Xuất toàn bộ sách vào thư mục"**.
   - Kích hoạt `ActivityResultContracts.OpenDocumentTree()`.
   - Hệ thống tự động tạo thư mục mang tên sách tại vị trí người dùng đã chọn, và sao chép toàn bộ các file MP3, playlist M3U (`playlist.m3u`) và manifest JSON (`audiobook_manifest.json`) vào thư mục đó.
   - Hiển thị Toast thông báo số lượng file đã xuất thành công.

### Non-Functional
- Tương thích 100% với Scoped Storage trên Android 11, 12, 13, 14, 15+ (không cần xin quyền nguy hiểm `MANAGE_EXTERNAL_STORAGE`).

## Implementation Steps
1. [ ] Cập nhật `AudiobookExporter.kt`:
   - Thêm phương thức `exportSingleFile(context: Context, bookName: String, fileName: String, destinationFileUri: Uri): Result<Unit>`.
2. [ ] Cập nhật `AudiobookStudioContract.kt` & `AudiobookStudioViewModel.kt`:
   - Bổ sung Intent và Effect xử lý `ExportSingleChapterSaf` và `ShareChapterAudio`.
3. [ ] Cập nhật `AudiobookStudioScreen.kt`:
   - Đăng ký `rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/mpeg"))`.
   - Gắn nút Xuất file và nút Chia sẻ trên từng item chương trong bottom sheet.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookExporter.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioContract.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioViewModel.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`

## Test Criteria
- Bấm nút Xuất riêng Chương 1 -> Chọn lưu vào thư mục Download -> File MP3 được tạo đúng tên và nghe bình thường.
- Bấm Chia sẻ -> Menu chia sẻ của hệ thống hiện lên với tùy chọn Zalo, Telegram,...
- Bấm Xuất toàn bộ sách -> Chọn thư mục -> Toàn bộ các file chương và playlist được sao chép đầy đủ.
