# Phase 03: Cơ chế Smart Skip & Tạo lại với giọng khác (Overwrite)

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

## Objective
Xử lý chính xác cơ chế bỏ qua khi file âm thanh đã tồn tại (Smart Skip) và hỗ trợ tạo lại file sách nói với giọng đọc khác, tự động xóa file cũ và ghi đè file mới vào manifest và playlist.

## Requirements
### Functional
1. **Smart Skip (Nhảy cóc thông minh):**
   - Khi chạy tác vụ tạo sách nói (đơn lẻ hoặc hàng loạt):
     - Kiểm tra `AudiobookStorage.isChapterCached(bookName, chapterIndex, modelId, voiceId)`.
     - Nếu file âm thanh tồn tại, kích thước hợp lệ (> 1024 bytes) và khớp chính xác `modelId` cùng `voiceId` đang chọn:
       - Bỏ qua tổng hợp trong 1ms, tăng biến đếm `skippedChapters`, chuyển sang chương kế tiếp.
2. **Tạo lại với giọng khác (Regenerate with different voice):**
   - Cho phép người dùng chọn tạo lại 1 chương hoặc một dải chương với giọng đọc mới:
   - Nếu `voiceId` hoặc `modelId` khác với file hiện tại:
     - Tiến hành tổng hợp file âm thanh mới với giọng mới.
     - Sau khi file âm thanh mới được tạo thành công: `AudiobookStorage.saveChapterAudio` tự động xóa file mang giọng cũ khỏi đĩa, ghi file mới và cập nhật lại `audiobook_manifest.json` cùng `playlist.m3u`.
   - Cung cấp tùy chọn "Ghi đè cưỡng bức" (Force Overwrite) kể cả khi cùng giọng đọc (trong trường hợp muốn cập nhật bản dịch mới sửa).

### Non-Functional
- Thao tác xóa và ghi file nguyên tử (atomic), không để xảy ra trường hợp mất file cũ nhưng file mới chưa tạo xong.

## Implementation Steps
1. [ ] Cập nhật `AudiobookStorage.kt`:
   - Xác nhận hàm `saveChapterAudio` dọn dẹp file cũ khi đổi giọng đọc hoặc ghi đè.
   - Thêm phương thức `getChapterAudioInfo(bookName, chapterIndex): AudiobookChapterInfo?` để UI truy vấn nhanh metadata giọng của từng chương.
2. [ ] Cập nhật `AudiobookExportCoordinator.kt`:
   - Bổ sung cờ `forceRegenerate: Boolean = false`.
   - Nếu `forceRegenerate == true`, bỏ qua Smart Skip và tổng hợp lại.
3. [ ] Cập nhật UI Studio:
   - Thêm nút "Tạo lại với giọng đang chọn" trên từng chương và trên toàn bộ sách.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookStorage.kt`
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookExportCoordinator.kt`
- `app/src/main/java/io/legado/app/ui/audiobook/studio/AudiobookStudioScreen.kt`

## Test Criteria
- Chương 1 đã tạo giọng Trúc Ly: Khi chạy lại với giọng Trúc Ly -> Smart Skip trong 1ms.
- Đổi sang giọng Nam Minh và bấm Tạo lại -> Tổng hợp giọng Nam Minh, file cũ Trúc Ly bị xóa, manifest cập nhật giọng Nam Minh.
