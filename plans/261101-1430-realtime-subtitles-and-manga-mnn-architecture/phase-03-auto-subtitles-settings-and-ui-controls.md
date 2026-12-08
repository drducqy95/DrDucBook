# Phase 03: Cấu Hình Tự Động & Điều Khiển UI Player / Reader

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Cung cấp tùy chọn bật/tắt "Tự động tạo & dịch phụ đề AI thời gian thực" trong Player và Reader, hiển thị trạng thái động (Badge / Indicator) giúp người dùng kiểm soát hoàn toàn trải nghiệm.

## Implementation Steps
1. [ ] **Thêm cấu hình `autoGenerateSubtitles`**:
   - Thêm preference trong `AppConfig` hoặc `MediaConfig`: `autoGenerateSubtitles` (mặc định = true cho video).
   - Thêm preference trong `ReadMangaConfig`: `mangaOcrEngine` ("MNN" vs "MLKIT", mặc định = "MNN").
2. [ ] **Tự động kích hoạt khi mở video**:
   - Trong `MediaPlayerViewModel.kt`: trong hàm `initialize()` hoặc khi player nạp variant thành công:
     - Nếu `autoGenerateSubtitles == true` và video chưa có track phụ đề có sẵn -> tự động khởi chạy `VideoRealtimeSubtitlePipeliner`.
3. [ ] **Điều khiển UI trên Player**:
   - Thêm nút chuyển đổi nhanh chế độ Tự động phụ đề trong `SttOptionsSheet` và Settings sheet của `MediaPlayerScreen.kt`.
   - Hiển thị badge nhỏ `"AI Realtime"` hoặc `"MNN OCR"` khi đang chạy luồng tự động để người dùng an tâm.
4. [ ] **Điều khiển UI trong Menu Manga Reader**:
   - Trong `MangaTranslationOptionsSheet.kt`: thêm lựa chọn Engine OCR ("PaddleOCR MNN Siêu Tốc" vs "Google ML Kit").

## Files to Create/Modify
- `app/src/main/java/io/legado/app/help/config/AppConfig.kt`
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerContract.kt`
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerViewModel.kt`
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerScreen.kt`
- `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOptionsSheet.kt`

## Test Criteria
- Mở video bất kỳ, phụ đề tự động sinh ra và dịch song song với video mà không cần chạm vào menu.
- Người dùng có thể tắt tính năng tự động này trong Settings nếu muốn.
