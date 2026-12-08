# Plan: Bảo Mật Hugging Face Token & Tích Hợp Gemini STT/TTS Tạo Phụ Đề Tự Động

Created: 2026-11-03T23:35:00+07:00
Milestone: P171
Status: ✅ Complete

## Overview
1. **Bảo mật Hugging Face Hub User Access Token**:
   - Ẩn toàn bộ Access Token của người dùng sau khi nhập, chỉ hiển thị dạng `****`.
   - Cơ chế chống copy (Anti-Copy): Khi bôi đen hoặc sao chép từ ô cấu hình, clipboard chỉ nhận được chuỗi masked `****`, ngăn chặn hoàn toàn việc rò rỉ token nhạy cảm.
2. **Kích hoạt & Tích hợp Model Gemini STT / TTS Tạo Phụ Đề Tự Động**:
   - Khảo sát và tích hợp chính xác các model từ Google Gemini API:
     - `gemini-3.5-transcribe` (Model STT chuyên dụng nhận diện giọng nói & tạo phụ đề timestamp WebVTT).
     - `gemini-3.8-flash-tts` / `gemini-3.8-flash-lite-tts` (Dòng model Text-to-Speech chính thức của Gemini).
     - `gemini-3.8-flash` / `gemini-3.5-flash` (Multimodal Audio Transcription).
   - Khắc phục cơ chế gửi audio payload `inlineData` trong `GeminiHandler.kt`.
   - Bổ sung bộ chọn model STT chuyên biệt trong Trình phát Media (`MediaPlayerScreen` & `VideoSpeechToTextGenerator`).

## Tech Stack
- Frontend: Jetpack Compose Material 3, PasswordVisualTransformation, LocalClipboardManager Anti-Copy
- Backend / Audio: OkHttp, Base64 Audio Chunking, Google Generative Language API v1beta
- Subtitle Engine: WebVTT Parser, VideoSpeechToTextGenerator, VideoSubtitleTranslator
- Architecture: Clean Architecture MVI/UDF

## Phases

| Phase | Tên Phase | Trạng thái | Tiến độ |
|-------|-----------|------------|---------|
| 01 | Bảo Mật HF Token & Chống Copy | ✅ Complete | 100% |
| 02 | Mở Rộng Gemini STT / TTS Model Catalog | ✅ Complete | 100% |
| 03 | Tích Hợp Tạo Phụ Đề Tự Động Media Player | ✅ Complete | 100% |
| 04 | Unit Test & Verification | ✅ Complete | 100% |

## Verification
- Unit test `HuggingFaceAssetDeliveryTest`: PASSED
- Unit test `GeminiHandlerTest`: PASSED
- Unit test `VideoSubtitleParserTest`: PASSED
- Tổng kiểm thử `:app:testAppDebugUnitTest`: 100% SUCCESS
