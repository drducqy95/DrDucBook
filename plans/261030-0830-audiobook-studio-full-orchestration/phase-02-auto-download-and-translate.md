# Phase 02: Pipeline Tự động tải cache & Tự động dịch cascade (AI -> Local AI -> NMT -> QT)

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Xây dựng pipeline chuẩn bị nội dung hoàn chỉnh cho từng chương trước khi đưa vào bộ tổng hợp TTS: Nếu chưa tải về thì tự động tải cache; nếu chưa dịch thì tự động dịch theo thứ tự ưu tiên (AI -> Local AI -> NMT -> QT) và lưu cache dùng chung.

## Requirements
### Functional
1. **Tự động tải cache văn bản:**
   - Nếu `BookHelp.hasContent(book, ch) == false` hoặc nội dung rỗng:
   - Tự động gọi `WebBook.getContentAwait(bookSource, book, ch, needSave = true)` để tải nội dung từ nguồn sách trực tuyến.
   - Báo trạng thái lên UI: `Đang tải nội dung: [Tên chương]`.
2. **Tự động phát hiện và dịch thuật:**
   - Kiểm tra nếu văn bản gốc chứa ký tự tiếng Trung / CJK hoặc thuộc nguồn cần dịch:
   - Kiểm tra cache dịch: `TranslationManager.getCachedTranslation` hoặc `getPreferredCachedTranslation`.
   - Nếu chưa có bản dịch: Kích hoạt cascade dịch tự động theo thứ tự ưu tiên:
     1. **AI (Cloud / Web AI):** Kiểm tra `AiProfileGateway.getTaskPreset(AiTaskType.TRANSLATE_CHAPTER)` hoặc `TranslationConfig.llmProvider`. Nếu khả dụng, dịch qua AI.
     2. **Local AI:** Nếu AI không khả dụng hoặc lỗi, gọi `LocalAiTranslationGateway` (Gemma / Qwen on-device).
     3. **NMT / ML Kit:** Nếu Local AI không có, dùng `NmtTranslationGateway` hoặc Google ML Kit Translator.
     4. **QT (Quick Translator / Vietphrase):** `QuickTranslationGateway.translate(...)` đảm bảo 100% offline và luôn có kết quả tiếng Việt.
   - Bản dịch sau khi hoàn tất được lưu vào `TranslationCacheGateway` để Reader đọc và TTS đều dùng chung một nguồn duy nhất.
3. **Cung cấp văn bản chuẩn:**
   - Chuyển văn bản tiếng Việt đã dịch và chuẩn hóa sang bước tổng hợp TTS.

### Non-Functional
- Báo cáo tiến độ chi tiết từng giai đoạn (`Đang tải text`, `Đang dịch (AI/QT)`, `Đang tổng hợp TTS đoạn x/y`).

## Implementation Steps
1. [ ] Cập nhật `AudiobookExportCoordinator.kt`:
   - Bổ sung hàm tiền xử lý `resolveSpeakableContent(book, chapter)` tích hợp tải cache và dịch tự động.
   - Thêm logging và thông báo trạng thái `AudiobookExportState` tương ứng.
2. [ ] Kết nối `TranslateChapterUseCase`:
   - Xây dựng fallback cascade gọn gàng, tự động chuyển tầng dịch khi tầng trên gặp lỗi mạng/quota.
3. [ ] Cập nhật `LocalTtsSynthesis.kt`:
   - Thêm callback `onProgress: (currentChunk: Int, totalChunks: Int) -> Unit` để cập nhật tiến độ câu theo thời gian thực.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/model/audiobook/AudiobookExportCoordinator.kt`
- `app/src/main/java/io/legado/app/model/tts/LocalTtsSynthesis.kt`

## Test Criteria
- Chọn tạo sách nói cho 1 chương chưa tải về và chưa dịch:
  - Hệ thống tự tải nội dung từ nguồn web.
  - Hệ thống tự động dịch sang tiếng Việt bằng AI/QT.
  - Hệ thống tổng hợp âm thanh tiếng Việt và lưu file MP3 thành công.
