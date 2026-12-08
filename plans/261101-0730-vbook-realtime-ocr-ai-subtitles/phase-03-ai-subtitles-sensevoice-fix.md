# Phase 03: SenseVoice AI Subtitles Engine Fix & Video OCR

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Sửa triệt để lỗi phân tích kết quả `transcribe` của SenseVoice Small ASR trong `VideoSpeechToTextGenerator.kt` để thu được mốc thời gian chính xác từng mili-giây (startMs, endMs) thay vì gán giả lập 3000ms; đồng thời nâng cấp `VideoHardsubOcrExtractor.kt` sang PaddleOCR MNN.

## Requirements

### Functional
- [ ] Sửa đổi việc đọc kết quả trả về từ `SpeechRecognizerNative.transcribe(pcm, lang, maxSegmentMs)`:
  - Cấu trúc native trả về `Array<Any?>`:
    - `results[0]` là `LongArray` chứa `[startMs_0, endMs_0, startMs_1, endMs_1, ...]`.
    - `results[1]` là `Array<*>` chứa các chuỗi `String` văn bản được nhận dạng.
    - `results[2]` là `Array<*>` chứa các nhãn cảm xúc / sự kiện âm thanh (như `<|HAPPY|>`, `<|LAUGHTER|>`).
  - Lặp qua từng đoạn `i`:
    - `startMs = jArr[i * 2]`
    - `endMs = jArr[i * 2 + 1]`
    - `text = objArr[i].toString().trim()`
    - Tạo `SubtitleCue(index = i + 1, startTimeMs = startMs, endTimeMs = endMs, originalText = text)` chính xác 100% khớp với âm thanh thực tế.
- [ ] Nâng cấp `VideoHardsubOcrExtractor.kt`:
  - Thay thế Google ML Kit bằng `PaddleOcrNative` MNN khi bóc tách khung hình video chứa phụ đề cứng.
  - Sử dụng khung thời gian PTS từ `MediaExtractor` kết hợp `nativeDetect` của PaddleOCR.
  - Tối ưu hóa: chỉ quét dải khung hình phụ đề dưới đáy (Adaptive Subtitle Band: 65% - 95% chiều cao video) để thời gian OCR mỗi frame chỉ mất ~10-20ms!
- [ ] Tích hợp dịch phụ đề tự động:
  - Gửi các câu phụ đề đã bóc tách qua `VideoSubtitleTranslator.kt`:
    - Dùng QuickTranslator (offline) nếu là video tiếng Trung để dịch tức thời trong 10ms.
    - Hoặc AI Router (Gemini/OpenAI) nếu người dùng chọn dịch văn phong tự nhiên.

### Non-Functional
- Phụ đề sinh ra khớp chính xác với khẩu hình và âm thanh của video.
- Thời gian trích xuất và tạo toàn bộ phụ đề cho 1 video ngắn (1-2 phút) chỉ mất 2-3 giây.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoSpeechToTextGenerator.kt`
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoHardsubOcrExtractor.kt`
- `app/src/main/java/io/legado/app/help/media/subtitle/VideoSubtitleTranslator.kt`
