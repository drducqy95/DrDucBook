# Phase 04: Unit Test & Verification & Release Build

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03

## Objective
Kiểm thử toàn diện các tính năng mới bổ sung, đảm bảo không có hồi quy, chạy test suite và build kiểm tra.

## Requirements
- [ ] Unit Test `HuggingFaceAssetViewModelTest`:
  - Xác minh token được lưu trữ an toàn.
  - Xác minh UI state chỉ phát ra thông tin đã che giấu (masked).
- [ ] Unit Test `GeminiHandlerTest`:
  - Xác minh `gemini-3.5-transcribe` và `gemini-3.8-flash-tts` không bị loại bỏ khi `fetchModels`.
  - Xác minh `buildGeminiRequestBody` sinh đúng cấu trúc `inlineData` cho audio attachment.
- [ ] Unit Test `VideoSpeechToTextGeneratorTest`:
  - Kiểm tra việc tạo request audio attachment và phân đoạn thời gian.
- [ ] Chạy lệnh kiểm tra biên dịch `:app:compileAppDebugKotlin`.
- [ ] Chạy unit test `:app:testAppDebugUnitTest`.
- [ ] Đóng gói `assembleAppRelease` (nếu cần nghiệm thu).

## Files to Create/Modify
- `app/src/test/java/io/legado/app/data/repository/ai/GeminiHandlerTest.kt`
- `app/src/test/java/io/legado/app/ui/assetdelivery/hf/HuggingFaceAssetViewModelTest.kt`

## Test Criteria
- [ ] 100% Unit tests pass thành công.
- [ ] Không có lỗi biên dịch Kotlin/Java hay xung đột tài nguyên.
