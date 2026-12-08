# Master Plan v3.1: Comprehensive Multilingual TTS Engine (Vi-En-Fr-De-It-Ja-Ko), Explore UI Optimization, Form-Driven Dictionary & QT Spacing Fix

**Mã Kế Hoạch:** `261016-0030-tts-abbrev-qt-spacing-translation-hub`  
**Trạng Thái:** 📋 Hoàn Thiện Chi Tiết Toàn Bộ (Trinity Logic Architect - Phase 1)  
**Ngày Cập Nhật:** 16/10/2026  
**Kiến Trúc Sư:** Trinity Agent (AWF + VudoVN + Study8677)

---

## I. TỔNG QUAN CHIẾN LƯỢC & ĐỘT PHÁ CÔNG NGHỆ

Dự án này giải quyết triệt để 5 bài toán cốt lõi của ứng dụng đọc sách thông minh:

1. **Hệ thống Luận âm Đa ngữ Toàn diện (Anh, Pháp, Đức, Ý, Nhật Hepburn, Hàn CJK, Việt) & Pure ONNX Piper Engine:**
   - **Tách ly hoàn toàn `sherpa-onnx` ra khỏi vòng lặp TTS Runtime (Bảo lưu thư viện cho STT/ASR):**
     * Giữ nguyên thư viện `sherpa-onnx-static-link-onnxruntime-1.13.4.aar` trong `app/libs/` nhằm phục vụ cho các tính năng Nhận dạng giọng nói (ASR - Automatic Speech Recognition), Tìm kiếm bằng giọng nói và Điều khiển rảnh tay (STT - Speech-to-Text).
     * Riêng chu trình phát âm TTS: **Tách biệt và không đi qua `OfflineTts` của sherpa-onnx**, loại bỏ sự phụ thuộc vào `espeak-ng-data` và hàm copy đúp vào `context.filesDir` (tiết kiệm ~36 MB disk runtime và giảm độ trễ khởi động).
     * Thay thế bằng **Pure ONNX Piper Engine (`PiperDirectOnnxEngine`)** nạp trực tiếp cặp file `.onnx` và `.onnx.json` thông qua `onnxruntime-android`.
   - **Đột phá "Cầu nối Hòa âm Ngữ âm (Phonetic Harmonization)":** Khắc phục triệt để nhược điểm của model Piper & Valtec hiện tại (vốn là model âm học đơn ngữ tiếng Việt, chỉ hiểu ký hiệu âm vị tiếng Việt). Tầng Harmonizer sẽ thông minh quy đổi âm vị ngoại lai sang tập âm vị tiếng Việt tương thích 100% kèm nhịp ngắt `_`.
2. **Tối ưu Giao diện Màn hình Khám phá (Explore Screen UX) Chuẩn VBook:**
   - Hiển thị Avatar / Icon nguồn sách (VBook icon từ plugin manifest hoặc Web favicon / Letter avatar).
   - Thu gọn Header nguồn sách thanh lịch, loại bỏ hoàn toàn dòng raw URL dài dòng (`vbook://plugin/...`).
   - Xây dựng `BookSourceSelectSheet` với thanh tìm kiếm (Search Bar) và chip lọc nhóm nguồn (Group Chips) cho kho hàng trăm nguồn sách.
   - Tinh gọn TopAppBar actions, sửa triệt để lỗi tiêu đề bị co giật/cắt chữ ("Khám ...").
3. **Từ điển Phát âm & Lọc rác TTS Hướng Form & Gói JSON Ngoại vi:**
   - Xây dựng Form Wizard trực quan 5 nhóm mẫu (Viết tắt tiếng Việt, Viết tắt tiếng Anh đánh vần, Viết tắt tiếng Anh đọc liền, Đơn vị đo lường, Lọc rác / Watermark).
   - Tự động gợi ý âm đọc có đệm nhịp ngắt `_` cho từ viết tắt tiếng Anh (`API` -> `Ây _ Pi _ Ai`).
   - Tách toàn bộ quy tắc mặc định khỏi mã nguồn sang file `assets/tts/default_tts_rules.json`.
   - Bổ sung tính năng Xuất/Nhập JSON (SAF) và khung kiểm tra trực tiếp (Live Test Preview Playground).
   - Bảo toàn 100% highlight văn bản qua `SpeechTextMapping`.
4. **Sửa Triệt Để Lỗi Tách Rời Ký Tự Latin Khi Dịch QT:**
   - Khắc phục lỗi `Scour` -> `S c o u r`, `ify` -> `i f y` bằng cơ chế gom cụm chuỗi Latin liên tục (`isLatinOrAsciiRun`) trong `QuickTranslationRepository.kt`.
5. **Hợp Nhất Hub Model Dịch Offline:**
   - Đăng ký Catalog `translation-models` trong Asset Delivery (Hachimi NMT, Hachimi QT, Clean Pack, ML Kit).

---

## II. SƠ ĐỒ KIẾN TRÚC TOÀN HỆ THỐNG

```text
               VĂN BẢN TRUYỆN ĐẦU VÀO (Vi - En - Fr - De - It - Ja - Ko)
                                       │
                                       ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 1. TẦNG TIỀN XỬ LÝ & BẢO TOÀN HIGHLIGHT (TtsWordProcessor + SpeechTextMapping) │
├─────────────────────────────────────────────────────────────────────────────┤
│ • Lọc rác web, watermark, link, ký tự lặp                                   │
│ • Chuẩn hóa số, ngày tháng, đơn vị đo lường (km, kg, MB, GB, °C)            │
│ • Mở rộng từ viết tắt tiếng Việt (TP.HCM -> Thành phố Hồ Chí Minh)          │
│ • Mở rộng từ viết tắt tiếng Anh có đệm nhịp '_' (API -> Ây _ Pi _ Ai)       │
│ • Quy tắc nạp từ: DB Room + default_tts_rules.json (Form-based Presets)    │
│ 🎯 KẾT QUẢ: Highlight trên màn hình đọc giữ nguyên 100% vị trí gốc         │
└──────────────────────────────────────┬──────────────────────────────────────┘
                                       │
                                       ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 2. BỘ ĐIỀU PHỐI ĐA NGỮ THÔNG MINH (CascadingG2pFrontend)                   │
├─────────────────────────────────────────────────────────────────────────────┤
│ Phân tích từng token:                                                       │
│ ├─► Tiếng Việt           ──► VietnamesePhonemizer (Âm đầu + Vần + 6 Thanh) │
│ ├─► Tiếng Anh            ──► EnglishPhonemizer (en_lexicon.json + LTS)     │
│ ├─► Tiếng Pháp           ──► FrenchPhonemizer (Nguyên âm mũi, âm câm cuối) │
│ ├─► Tiếng Đức            ──► GermanPhonemizer (Umlauts ä, ö, ü, ß, sch)     │
│ ├─► Tiếng Ý & Latin      ──► ItalianPhonemizer (c/g trước e/i, gn, gl, zz) │
│ ├─► Tiếng Nhật (Hepburn) ──► JapaneseHepburnPhonemizer (Morae, Sokuon '_') │
│ └─► Tiếng Hàn (CJK)      ──► KoreanPhonemizer (Choseong, Jungseong, Batchim)│
└──────────────────────────────────────┬──────────────────────────────────────┘
                                       │
                                       ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 3. CẦU NỐI HÒA ÂM NGỮ ÂM (Phonetic Harmonizer / Acoustic Bridge)            │
├─────────────────────────────────────────────────────────────────────────────┤
│ 💡 MỤC TIÊU: Làm cho Model Đơn Ngữ Tiếng Việt (Piper & Valtec) phát âm được  │
│ • Ánh xạ âm vị ngoại lai về các âm vị tiếng Việt gần nhất trong model       │
│   (VD: /θ/ -> tʰ, /ʃ/ -> s, /æ/ -> a, /eɪ/ -> e j, /œ̃/ -> ə n)             │
│ • Tự động chèn token ngắt nhịp vi mô '_' (~40-60ms) giữa các âm tiết        │
│ • OOV Safety Guard: Triệt tiêu 100% lỗi UNK (ID 305) và crash ONNX          │
└──────────────────────────────────────┬──────────────────────────────────────┘
                                       │
                                       ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 4. PURE ONNX PIPER ENGINE (Độc lập, Tách ly khỏi Sherpa trong vòng TTS)     │
├─────────────────────────────────────────────────────────────────────────────┤
│ • Parse model.onnx.json: phoneme_id_map, sample_rate, scales               │
│ • Chèn padding bắt buộc: pad_id = 0 ('_'), bos_id = 1 ('^'), eos_id = 2 ('$')│
│ • Đóng gói 3 Tensors: input [1, N], input_lengths [1], scales [3]           │
│ • Chạy trực tiếp qua onnxruntime-android (Basic Optimization, 2-4 threads)   │
│ 🛡️ BẢO LƯU: sherpa-onnx.aar vẫn giữ nguyên trong app/libs/ cho STT/ASR      │
└──────────────────────────────────────┬──────────────────────────────────────┘
                                       │
                                       ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│ 5. HÀNG ĐỢI PHÁT ÂM THANH STREAMING (Producer - Consumer Coroutines)        │
├─────────────────────────────────────────────────────────────────────────────┤
│ • Chia đoạn văn bản câu ngắn (< 200 ký tự) theo dấu câu                     │
│ • Producer: Suy luận ONNX trước 1-2 chunks ngầm                              │
│ • Consumer: Đẩy FloatArray PCM vào AudioTrack (MODE_STREAM) phát liền mạch  │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## III. BẢNG PHÂN CÔNG 5 PHASE TRIỂN KHAI CHI TIẾT

| Phase | Tên Phase | Mô tả công việc chính | Files tác động | Trọng tâm kiểm thử |
|:---:|---|---|---|---|
| **01** | **QT Latin Spacing Fix** | Gom toàn bộ chuỗi Latin liên tục (`isLatinOrAsciiRun`) trong `fallbackCandidate`, sửa triệt để lỗi tách rời ký tự `Scour` $\rightarrow$ `S c o u r`. | `QuickTranslationRepository.kt` | `QuickTranslationLatinSpacingTest.kt` |
| **02** | **Tối Ưu UI Khám Phá** | 1. Avatar/Icon nguồn sách (VBook/Web/Letter).<br>2. Thu gọn header, ẩn raw URL plugin.<br>3. Tạo `BookSourceSelectSheet` có ô tìm kiếm & lọc nhóm.<br>4. Tinh gọn TopAppBar, sửa lỗi tiêu đề co giật. | `ExploreScreen.kt`<br>`BookSourceSelectSheet.kt`<br>`ExploreViewModel.kt` | Kiểm tra render layout, tìm kiếm tức thời trên LDPlayer |
| **03** | **Từ Điển TTS Hướng Form & Gói JSON** | 1. Form Wizard 5 mẫu (Viết tắt VN, Initialism En, Acronym En, Đơn vị đo, Lọc rác).<br>2. Gợi ý âm đọc đệm `_` (`API` $\rightarrow$ `Ây _ Pi _ Ai`).<br>3. Xuất/Nhập JSON (SAF) + Khôi phục từ `default_tts_rules.json`.<br>4. Live Test Preview Playground. | `TtsWordReplaceScreen.kt`<br>`TtsWordReplaceContract.kt`<br>`TtsWordReplaceViewModel.kt`<br>`TtsWordProcessor.kt`<br>`default_tts_rules.json` | `TtsWordReplaceTest.kt`, kiểm tra không lệch highlight |
| **04** | **Pure ONNX Piper & Multilingual G2P** | 1. Tách sherpa-onnx khỏi TTS synthesis loop, bảo lưu .aar cho STT/ASR.<br>2. Bộ luận âm đa ngữ (Anh, Pháp, Đức, Ý, Nhật Hepburn, Hàn CJK, Việt).<br>3. Cầu nối hòa âm (`PiperPhonemeHarmonizer`).<br>4. Pure ONNX engine & AudioStreamer chunking phát mượt qua `AudioTrack`. | `CascadingG2pFrontend.kt`<br>`EnglishLatinPhonemizer.kt`<br>`JapaneseHepburnPhonemizer.kt`<br>`KoreanPhonemizer.kt`<br>`PiperDirectOnnxEngine.kt`<br>`PiperAudioStreamer.kt`<br>4 files JSON assets | `CascadingG2pComprehensiveTest.kt`, `PiperDirectOnnxEngineTest.kt` |
| **05** | **Hub Model Dịch & Live Verification** | 1. Đăng ký catalog `translation-models` trong Asset Delivery.<br>2. Cập nhật UI Cài đặt Dịch.<br>3. Chạy 100% Unit Tests & Live Verification 5 màn hình trên LDPlayer `emulator-5554`. | `ExternalAssetCatalog.kt`<br>`AssetDeliveryModels.kt`<br>`TranslationConfigScreen.kt`<br>LDPlayer | 100% Unit Tests Passed, Chụp ảnh màn hình kiểm chứng |

---

## IV. LỆNH ĐIỀU HÀNH TRINITY

- Bắt đầu thực thi: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ Trinity: `/save-brain`
