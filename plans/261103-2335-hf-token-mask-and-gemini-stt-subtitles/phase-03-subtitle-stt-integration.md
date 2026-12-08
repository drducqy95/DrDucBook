# Phase 03: Tích Hợp Tạo Phụ Đề Tự Động Media Player Qua Gemini STT

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Tối ưu hóa quy trình trích xuất âm thanh từ video, phân đoạn và gửi tới Gemini STT (`gemini-3.5-transcribe` / `gemini-3.8-flash`) để tự động tạo phụ đề WebVTT/SRT chuẩn xác trên Trình phát Media.

## Requirements

### Functional
- [ ] Trong `VideoSpeechToTextGenerator.kt`:
  - [ ] Khi sử dụng model Gemini STT (như `gemini-3.5-transcribe`), tinh chỉnh system prompt yêu cầu định dạng WebVTT với mốc thời gian chuẩn xác (`00:00:00.000 --> 00:00:00.000`).
  - [ ] Đảm bảo WAV header và sample rate (16kHz, mono) tương thích tối đa với bộ giải mã audio của Gemini.
  - [ ] Xử lý phân đoạn (audio chunking 30s-60s) mượt mà kèm thanh tiến trình trực quan.
- [ ] Trong `MediaPlayerViewModel.kt` & `MediaPlayerScreen.kt`:
  - [ ] Đưa `gemini-3.5-transcribe` vào danh sách ưu tiên hiển thị đầu tiên khi người dùng chọn chế độ AI Router / STT Cloud.
  - [ ] Thêm nhãn gợi ý: "Khuyên dùng: Gemini 3.5 Transcribe để nhận dạng giọng nói tạo phụ đề nhanh nhất".
  - [ ] Tích hợp mượt mà vào luồng Dịch phụ đề tự động (`VideoSubtitleTranslator`).

## Files to Create/Modify
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoSpeechToTextGenerator.kt` - Tinh chỉnh audio payload & prompt cho Gemini STT
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerViewModel.kt` - Đưa Gemini STT lên ưu tiên
- `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerScreen.kt` - Cải thiện UI chọn model STT

## Test Criteria
- [ ] Mở video trong Trình phát Media -> Chọn "Tạo phụ đề tự động" -> Chọn model "Gemini 3.5 Transcribe":
  - Trích xuất âm thanh, gửi lên Gemini API.
  - Nhận phụ đề WebVTT và hiển thị khớp với lời thoại video.
