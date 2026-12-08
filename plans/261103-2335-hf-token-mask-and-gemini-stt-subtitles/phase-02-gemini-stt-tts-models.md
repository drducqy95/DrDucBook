# Phase 02: Mở Rộng Gemini STT / TTS Model Catalog & Fix Audio Transport

Status: ⬜ Pending
Dependencies: None

## Objective
Tích hợp và chuẩn hóa các model STT (Speech-to-Text) và TTS từ Google Gemini API, sửa lỗi định dạng audio payload trong `GeminiHandler.kt`.

## Model Naming & Capabilities
Dựa trên khảo sát trực tiếp từ Google Generative Language API (`/v1beta/models`):
1. **Model STT / Transcribe chuyên dụng**:
   - `gemini-3.5-transcribe` (Display: `Gemini 3.5 Transcribe`): Model chuyên dụng xử lý âm thanh, bóc tách lời thoại và sinh phụ đề WebVTT.
2. **Model TTS chuyên dụng**:
   - `gemini-3.8-flash-tts` (Display: `Gemini 3.8 Flash TTS`): Model tổng hợp giọng đọc từ Gemini.
   - `gemini-3.8-flash-lite-tts` (Display: `Gemini 3.8 Flash Lite TTS`).
3. **Model Multimodal Flash đa năng**:
   - `gemini-3.8-flash`, `gemini-3.5-flash`: Tiếp nhận audio inline qua Base64 và trả về timestamped subtitles.

## Requirements

### Functional
- [ ] Trong `GeminiHandler.kt`:
  - [ ] Bỏ quy tắc lọc bỏ `-transcribe` và `-tts` tại `fetchModelsInternal` để app nhận diện các model âm thanh này.
  - [ ] Chuẩn hóa cấu trúc đính kèm âm thanh trong `buildGeminiRequestBody`: Hỗ trợ chuẩn `inlineData` với `mimeType` và `data` base64 (chính xác theo Google Gemini REST API).
- [ ] Trong `AiProviderCatalog.kt`:
  - [ ] Thêm `gemini-3.5-transcribe` vào danh mục `AiCatalogModel` của provider Gemini với mô tả "Gemini 3.5 Transcribe (STT / Tạo Phụ Đề Video)".
  - [ ] Thêm `gemini-3.8-flash-tts` với mô tả "Gemini 3.8 Flash TTS (Sinh Giọng Đọc AI)".

## Files to Create/Modify
- `app/src/main/java/io/legado/app/data/repository/ai/GeminiHandler.kt` - Gỡ bỏ bộ lọc chặn model audio & sửa định dạng `inlineData`
- `app/src/main/java/io/legado/app/domain/model/AiProviderCatalog.kt` - Thêm model `gemini-3.5-transcribe` và `gemini-3.8-flash-tts`

## Test Criteria
- [ ] Gọi `fetchModels` cho Gemini API: Danh sách trả về bao gồm `gemini-3.5-transcribe` và `gemini-3.8-flash-tts`.
- [ ] Gửi request kèm tệp WAV Base64 tới `gemini-3.5-transcribe`: Nhận phản hồi thành công từ Google server.
