# Plan: Tích Hợp PaddleOCR MNN Siêu Tốc & Hoàn Thiện Phụ Đề AI Realtime (Chuẩn Vbook 1.1.5)

Created: 2026-11-01T07:34:00+07:00
Status: 🟢 Completed (100%)
Target Milestone: P148

## Overview
Dựa trên phân tích dịch ngược chi tiết từ `vBook_1.1.5.apk`, tài nguyên `vbook-settings-ai-ocr`, và video demo thực tế `video_2026-11-01_07-06-47.mp4`, kế hoạch này giải quyết triệt để 2 tính năng trọng yếu:
1. **Dịch truyện tranh realtime đạt tốc độ <150ms/trang**: Thay thế Google ML Kit chậm chạp (1.5s - 3s) bằng **Alibaba MNN + PaddleOCR PP-OCRv6** (6.6MB) bản địa, thuật toán gom cụm bóng thoại (`bubble clustering`) và thứ tự đọc truyện chuẩn xác như `e2d.java` của Vbook.
2. **Tạo phụ đề AI đồng bộ thời gian thực cho Video/Shorts**: Sửa lỗi bóc tách timestamp của **SenseVoice Small ASR** trong `VideoSpeechToTextGenerator.kt`, nâng cấp bóc tách phụ đề cứng video sang PaddleOCR MNN, và tích hợp thanh hiển thị phụ đề nổi (`FloatingSubtitleOverlay`) mượt mà trên trình phát video như trong video demo Vbook.

## Tech Stack & Architecture
- **Inference Engine**: Alibaba MNN (`libMNN.so`) + PaddleOCR C++ (`libpaddleocr.so`) + SenseVoice ASR (`libspeechasr.so`, `libaudiocpp.so`)
- **Models**:
  - OCR: `ppocr-default.zip` (PP-OCRv6: `det.mnn` 2.6MB, `rec.mnn` 5.6MB, `keys.txt` 74KB)
  - ASR: `sensevoice-small-q8.zip` (255MB GGUF/ONNX) + `silero_vad_16k.safetensors`
  - Translation: QuickTranslator (tức thì <5ms) + AI Router (Gemini/OpenAI/Claude)
- **UI & Presentation**: Jetpack Compose Material 3 (`MediaPlayerScreen`, `MangaTranslationOverlay`)

---

## Phases Overview

| Phase | Tên Phase | Trọng tâm | Trạng thái | Tiến độ |
|---|---|---|---|---|
| **01** | **Native Engine & Asset Pipeline** | Cập nhật `.so` (MNN, paddleocr, speechasr) & JNI bridge `PaddleOcrNative` | ✅ Completed | 100% |
| **02** | **Realtime Manga OCR & Clustering** | Thay ML Kit bằng MNN OCR trong `MangaOcrRepository`, gom bóng thoại `e2d` | ✅ Completed | 100% |
| **03** | **SenseVoice AI Subtitles Engine Fix** | Bóc tách đúng `long[]` timestamps trong `VideoSpeechToTextGenerator` | ✅ Completed | 100% |
| **04** | **Video Subtitle Overlay UI** | Thêm nút `[=]`, đồng bộ phụ đề thời gian thực trên `MediaPlayerScreen` | ✅ Completed | 100% |
| **05** | **Testing & Performance Benchmark** | Unit tests, compile check Kotlin, đo lường độ trễ <150ms | ✅ Completed | 100% |

---

## Chi tiết các Phases

- Chi tiết Phase 1: [phase-01-native-engine-and-assets.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-0730-vbook-realtime-ocr-ai-subtitles/phase-01-native-engine-and-assets.md)
- Chi tiết Phase 2: [phase-02-realtime-manga-ocr.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-0730-vbook-realtime-ocr-ai-subtitles/phase-02-realtime-manga-ocr.md)
- Chi tiết Phase 3: [phase-03-ai-subtitles-sensevoice-fix.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-0730-vbook-realtime-ocr-ai-subtitles/phase-03-ai-subtitles-sensevoice-fix.md)
- Chi tiết Phase 4: [phase-04-media-player-subtitle-overlay.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-0730-vbook-realtime-ocr-ai-subtitles/phase-04-media-player-subtitle-overlay.md)
- Chi tiết Phase 5: [phase-05-testing-and-benchmark.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261101-0730-vbook-realtime-ocr-ai-subtitles/phase-05-testing-and-benchmark.md)
