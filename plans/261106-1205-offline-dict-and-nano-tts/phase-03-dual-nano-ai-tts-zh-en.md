# Phase 03: Dual Nano AI TTS (Chinese & English) Cho Sách Nói & Hệ Thống

Status: ⬜ Pending
Dependencies: None

## 1. Objective

Mở rộng hệ thống Local AI TTS ([`LocalTtsModelRegistry.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/model/tts/LocalTtsModelRegistry.kt), [`LocalTtsSynthesis.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/model/tts/LocalTtsSynthesis.kt), [`LocalTtsReadAloudService.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt)) để hỗ trợ các model **Nano AI TTS tiếng Trung (`zh`)** và **tiếng Anh (`en`)**, phục vụ cho cả tính năng **Sách Nói (Audiobook)** đọc truyện raw / convert tiếng Trung và tiếng Anh, đồng thời làm nguồn phát âm từ vựng.

## 2. Requirements

### Functional
- [ ] Hỗ trợ nhận diện và nạp model Piper VITS / Sherpa-ONNX / ONNX Micro cho:
  - **Tiếng Trung (`zh`)**: Model Piper VITS tiếng Trung (ví dụ `huayan`, `zhibin`) hoặc Sherpa-ONNX Chinese Nano.
  - **Tiếng Anh (`en`)**: Model Piper VITS tiếng Anh (ví dụ `en_US-lessac`, `adam`, `amy`).
- [ ] Bổ sung trường `language: String` vào model manifest:
  - `language = "zh"` (tiếng Trung)
  - `language = "en"` (tiếng Anh)
  - `language = "vi"` (tiếng Việt)
- [ ] Cập nhật [`TtsModelManagerScreen.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerScreen.kt):
  - Hiển thị badge ngôn ngữ trực quan (🇨🇳 Tiếng Trung, 🇬🇧 Tiếng Anh, 🇻🇳 Tiếng Việt).
  - Nút thử giọng test đọc trực tiếp văn bản mẫu theo ngôn ngữ tương ứng.
- [ ] Tích hợp vào `LocalTtsReadAloudService`:
  - Khi người dùng đọc truyện tiếng Trung (raw chữ Hán), app tự động kích hoạt hoặc cho phép chọn giọng AI TTS tiếng Trung tương ứng.
  - Khi đọc truyện tiếng Anh, kích hoạt giọng AI TTS tiếng Anh.
  - Khi đọc truyện tiếng Việt, sử dụng giọng VieNeu Nano hoặc Piper tiếng Việt.

### Non-Functional
- [ ] Tốc độ tổng hợp âm thanh trên CPU di động (ARM64 / x86_64): Real-time factor (RTF) `< 0.3` (1 giây audio sinh ra trong `< 300ms`).
- [ ] Tiết kiệm pin, không gây nóng máy khi đọc truyện đường dài.

## 3. Implementation Steps

1. [ ] Cập nhật `LocalTtsModelRegistry.kt`: Thêm constant `PIPER_MODEL_ZH_ID`, `PIPER_MODEL_EN_ID`, cấu hình ngôn ngữ `zh`, `en`.
2. [ ] Cập nhật bộ tiền xử lý âm vị (Phonemizer/G2P) hoặc token mapping cho tiếng Trung (Pinyin id map) và tiếng Anh (CMU/eSpeak phoneme map).
3. [ ] Cập nhật `LocalTtsSynthesisEngine.kt` để truyền tham số ngôn ngữ chuẩn vào ONNX runtime.
4. [ ] Cập nhật UI `TtsModelManager` để hiển thị và quản lý model đa ngôn ngữ.

## 4. Files to Modify/Create
- [`app/src/main/java/io/legado/app/model/tts/LocalTtsModelRegistry.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/model/tts/LocalTtsModelRegistry.kt)
- [`app/src/main/java/io/legado/app/model/tts/LocalTtsSynthesisEngine.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/model/tts/LocalTtsSynthesisEngine.kt)
- [`app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerScreen.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerScreen.kt)
- [`app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt)

---
Next Phase: [Phase 04: ReadAloud & Dict TTS APIs (Baidu, Google)](phase-04-readaloud-and-dict-tts-apis.md)
