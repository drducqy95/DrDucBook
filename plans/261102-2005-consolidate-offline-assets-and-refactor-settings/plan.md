# Kế Hoạch Milestone P161: Hợp Nhất Toàn Bộ Luồng Tải Model (AI, TTS, NMT, ML Kit, OCR) Về Gói Dữ Liệu Ngoại Tuyến & Rà Soát Lọc Bỏ Trùng Lặp Danh Mục Voice

- **Thời gian khởi tạo:** 2026-11-02T20:25:00+07:00
- **Trạng thái:** PLANNING (Chờ User Duyệt)
- **Mã Milestone:** `P161`
- **Mục tiêu cốt lõi:**
  1. Dồn **toàn bộ** luồng tải các gói dữ liệu và mô hình ngoại tuyến (AI TTS, Piper, ZeroTTS, VieNeu, Local AI GGUF, NMT ONNX, Google ML Kit, QuickTranslator dictionaries, PaddleOCR, SenseVoice ASR) đang nằm rải rác ở các màn hình con về **một đầu mối duy nhất**: **"Gói dữ liệu ngoại tuyến (Hugging Face Hub)"** (`MainRouteSettingsHuggingFaceAssets`).
  2. **Rà soát & thanh lọc toàn bộ danh mục Voice/TTS**, loại bỏ triệt để các phần trùng lặp, các phiên bản cũ, các giọng test không hợp lệ (như `ngochuyen` vs `ngochuyennew`, `mytam2` vs `mytam2794`, `taian2` vs `taian4`, `mattheo`, `indo_goreng`, `john`, `maichi` addon trùng với base).
  3. Các màn hình cài đặt chuyên môn (`Cài đặt TTS`, `Cài đặt AI`, `Cài đặt dịch`):
     - **Chỉ giữ lại việc cài đặt các thông số** (chọn model đã cài, điều chỉnh tốc độ, cao độ, âm lượng, ngắt nghỉ câu, nhạc nền, prompt, temperature, top_p, ngôn ngữ nguồn/đích, v.v.).
     - **Loại bỏ triệt để các danh sách tải model rải rác** (như Section 5 "Kho Tải Về Ngoại Tuyến" trong `TtsModelManagerScreen`, các nút tải NLP/GGUF/AssetDelivery trong `TranslationConfigScreen`, màn hình `MlKitModelsScreen` riêng lẻ).
     - **Bổ sung lối tắt điều hướng 1-chạm thanh lịch**: `"Tải thêm tại Gói dữ liệu ngoại tuyến ➜"` dẫn thẳng tới Hugging Face Hub kèm bộ lọc chuyên mục tương ứng.
  4. **Đảm bảo luồng hoạt động xuyên suốt (Operational Flow Guaranteed)**:
     - Gói tải từ Hub được giải nén chính xác vào các thư mục runtime (`tts_models`, `local_ai`, `nmt_models`, `qt_dicts`, `ocr`).
     - Tự động làm mới danh sách model đã cài đặt khi quay lại màn hình cấu hình thông số (Auto-Refresh trên Resume).
     - Guard an toàn: Khi người dùng chọn một engine mà model chưa tải, hiển thị Dialog hướng dẫn kèm nút chuyển hướng nhanh sang Hub để tải.

---

## 1. Rà Soát Chi Tiết & Kế Hoạch Loại Bỏ Trùng Lặp Danh Mục Voice (Voice Deduplication Matrix)

### A. Phân tích danh mục Piper Voices (`ttsPiperVoiceAssets`):
Hiện tại `ttsPiperVoiceAssets` trong `ExternalAssetCatalog.kt` có **29 mục**, trong đó có rất nhiều mục trùng lặp phiên bản và giọng rác/test:

| Giọng Piper | Đánh giá hiện trạng | Quyết định xử lý | Lý do |
|---|---|---|---|
| `ngochuyen` | Phiên bản cũ (58.4 MB) | ❌ **LOẠI BỎ** | Bị trùng lặp và kém chất lượng hơn `ngochuyennew` |
| `ngochuyennew` | Phiên bản mới chất lượng cao | ✅ **GIỮ LẠI** | Chuẩn hóa tên: "Piper TTS - Ngọc Huyền (Mới)" |
| `ngocngan3701` | Giọng chuẩn đã kiểm định | ✅ **GIỮ LẠI** | Chuẩn hóa tên: "Piper TTS - Ngọc Ngạn" |
| `adam1` | Giọng chuẩn nam miền Nam | ✅ **GIỮ LẠI** | Chuẩn hóa tên: "Piper TTS - Adam" |
| `mytam2` | Phiên bản cũ | ❌ **LOẠI BỎ** | Bị trùng lặp với `mytam2794` |
| `mytam2794` | Phiên bản mới đã tinh chỉnh | ✅ **GIỮ LẠI** | Chuẩn hóa tên: "Piper TTS - Mỹ Tâm" |
| `taian2` | Phiên bản cũ | ❌ **LOẠI BỎ** | Bị trùng lặp với `taian4` |
| `taian4` | Phiên bản mới âm sắc trong hơn | ✅ **GIỮ LẠI** | Chuẩn hóa tên: "Piper TTS - Tài An" |
| `mattheo` | Giọng test chưa qua kiểm định | ❌ **LOẠI BỎ** | Đang bị gắn cờ `releaseEligible = false`, không đạt chuẩn |
| `mattheo1` | Giọng test thử nghiệm | ❌ **LOẠI BỎ** | Đang bị gắn cờ `releaseEligible = false`, không đạt chuẩn |
| `indo_goreng` | Giọng tiếng Indonesia | ❌ **LOẠI BỎ** | Không phải tiếng Việt, không phù hợp danh mục đọc truyện |
| `john` | Giọng tiếng Anh thử nghiệm | ❌ **LOẠI BỎ** | Không phải tiếng Việt |
| 17 giọng Piper đơn khác (`banmai`, `calmwoman3688`, `chieuthanh`, `deepman3909`, `duyoryx3175`, `lacphi`, `maiphuong`, `manhdung`, `minhkhang`, `minhquang`, `minhthu`, `phuongtrang`, `thanhphuong2`, `thientam`, `tranthanh3870`, `vietthao3886`, `yannew`) | Các giọng đọc tiếng Việt riêng biệt, chất lượng ổn định | ✅ **GIỮ LẠI** | Chuẩn hóa tên hiển thị tiếng Việt có dấu rõ ràng |

👉 **Kết quả:** Giảm từ **29 giọng** xuống còn **21 giọng Piper chuẩn**, loại bỏ hoàn toàn 8 mục rác và trùng lặp.

---

### B. Phân tích danh mục ZeroTTS Voices (`ttsZeroTtsVoiceAssets`):
- `ttsZeroTtsBaseAssetId`: "ZeroTTS Vietnamese (Base + Mai Chi)" (443 MB) -> Đã tích hợp sẵn giọng đọc mặc định **Mai Chi**.
- Trong danh sách giọng addon `ttsZeroTtsVoiceAssets`:
  * Mục `maichi` ("Mai Chi (Nữ, kể chuyện)", 30 KB) -> ❌ **LOẠI BỎ vì TRÙNG LẶP** với giọng có sẵn trong Base model.
  * 7 giọng addon còn lại: `baotrang`, `kimoanh`, `giahuy`, `huuduc`, `quangminh`, `tiendat`, `hamy`.
- Thay vì để người dùng tải lắt nhắt 7 lần mỗi file 30 KB, ta gom 7 giọng bổ sung này thành một gói duy nhất:
  * `tts_zerotts_voices_pack` (Gói 7 Giọng Đọc Bổ Sung ZeroTTS - ~210 KB).

---

### C. Phân tích danh mục VieNeu TTS (Turbo & Nano):
- `tts_vieneu_turbo` (179 MB GGUF):
  * Chứa 25 giọng diễn cảm đỉnh cao (`minh_quan_pro`, `truc_ly`, `quynh_anh`, `adam`, `adam_bua`, `manh_dung`...).
  * Khuyên dùng làm giọng đọc chính chất lượng cao nhất của app.
- `tts_vieneu_nano` (318 MB ONNX):
  * Chứa 25 giọng tương ứng (`DEFAULT_VIENEU_NANO_BASE_VOICES`).
  * Chuẩn hóa danh sách tên tiếng Việt có dấu đồng bộ với Turbo.
- `tts_vieneu_cloner_mnn` (22.3 MB MNN):
  * Công cụ trích xuất embedding để clone giọng tùy biến từ tệp audio 5 giây.

---

### D. Loại bỏ phân mảnh danh mục giữa các màn hình:
1. **Xóa bỏ Section 5 ("Kho Tải Về Ngoại Tuyến (1-Click Download)") trong `TtsModelManagerScreen.kt`**:
   - Hiện tại Section 5 đang liệt kê một danh sách tĩnh 8 model với tên gọi không đồng bộ (`tts-piper-adam` vs `adam1`, v.v.).
   - Loại bỏ hoàn toàn Section 5 khỏi UI và ViewModel.
2. **`ReadAloudConfigSheet.kt`**:
   - Nút xem kho giọng đọc chuyển hướng trực tiếp sang `MainRouteSettingsHuggingFaceAssets(initialCategory = "TTS")` thay vì mở dialog tĩnh cũ.

---

## 2. Thiết Kế Kiến Trúc Sau Tái Cấu Trúc (Target Architecture)

```mermaid
flowchart TD
    subgraph ConfigScreens["MÀN HÌNH CÀI ĐẶT THÔNG SỐ (Chỉ cấu hình & chọn)"]
        TTS["Cài đặt TTS\n(Tốc độ, Cao độ, Ngắt nghỉ, BGM,\nChọn giọng đã cài, Nghe thử, Clone)"]
        TRANS["Cài đặt dịch\n(Engine dịch, QT Pronoun, Batch size,\nPrompt, Cặp ngôn ngữ ML Kit)"]
        AI["Cài đặt AI\n(Router, API Keys, Context window,\nTemperature, Local GGUF selector)"]
    end

    subgraph HubScreen["TRUNG TÂM DỮ LIỆU NGOẠI TUYẾN DUY NHẤT (Single Hub)"]
        HUB["Gói dữ liệu ngoại tuyến (Hugging Face Hub)\n• Tab Tất cả (All)\n• Tab Giọng đọc TTS (Đã lọc sạch trùng lặp)\n• Tab Dịch máy & Từ điển (NMT, QT2025, UIE)\n• Tab Local AI (Hy-MT2 1.8B, Qwen 2.5 GGUF)\n• Tab Google ML Kit (Tải gói ngôn ngữ Play Services)\n• Tab Thị giác OCR & ASR (PaddleOCR, SenseVoice)"]
    end

    subgraph StorageEngine["ĐỘNG CƠ LƯU TRỮ & RUNTIME RESOLVER"]
        EXT_ASSETS["external_assets/\n├── tts_models/ (VieNeu, Piper, ZeroTTS, Valtec)\n├── local_ai/ (Hy-MT2, Qwen GGUF)\n├── nmt_models/ (EnViT5, Hachimi ONNX)\n├── qt_dicts/ (qt2025 terms, luat nhan, phien am)\n└── ocr/ (ppocr default, korean)"]
        MLKIT_ENGINE["Google ML Kit Model Manager\n(Chuyên trách các model dịch trên thiết bị)"]
    end

    TTS -->|"Shortcut: Tải thêm giọng đọc (Filter=TTS) ➜"| HUB
    TRANS -->|"Shortcut: Kho dữ liệu & mô hình (Filter=TRANSLATION) ➜"| HUB
    TRANS -->|"Shortcut: Quản lý gói ML Kit (Filter=ML_KIT) ➜"| HUB
    AI -->|"Shortcut: Tải thêm GGUF (Filter=LOCAL_AI) ➜"| HUB

    HUB -->|"Download & SafeAssetExtractor"| EXT_ASSETS
    HUB -->|"MlKitTranslationGateway.downloadLanguage"| MLKIT_ENGINE

    EXT_ASSETS -.->|"Auto-Refresh on Resume"| TTS
    EXT_ASSETS -.->|"Auto-Refresh on Resume"| TRANS
    EXT_ASSETS -.->|"Auto-Refresh on Resume"| AI
```

---

## 3. Các Giai Đoạn Triển Khai Chi Tiết (5 Phases)

### Phase 1: Mở Rộng Manifest & Làm Sạch Danh Mục Voice Trong Hugging Face Hub
- **Tập tin liên quan:**
  * `app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt`
  * `app/src/main/java/io/legado/app/domain/model/asset/HuggingFaceAssetModels.kt`
  * `app/src/main/java/io/legado/app/data/repository/HuggingFaceAssetRepository.kt`
  * `app/src/main/java/io/legado/app/ui/main/MainNavKey.kt`
  * `app/src/main/java/io/legado/app/ui/main/MainNavGraph.kt`
- **Nội dung công việc:**
  1. **Làm sạch `ttsPiperVoiceAssets` và `ttsZeroTtsVoiceAssets`** trong `ExternalAssetCatalog.kt`:
     - Xóa bỏ 8 mục trùng lặp/rác: `ngochuyen`, `mytam2`, `taian2`, `mattheo`, `mattheo1`, `indo_goreng`, `john`, `maichi` addon.
     - Chuẩn hóa ID, tên hiển thị có dấu rõ ràng cho 21 giọng Piper còn lại.
  2. Bổ sung toàn bộ tài nguyên vào manifest fallback của `HuggingFaceAssetRepository.kt`:
     * **TTS (Đã lọc sạch trùng lặp)**:
       - `tts_vieneu_turbo` (179 MB GGUF - Khuyên dùng)
       - `tts_vieneu_cloner_mnn` (22.3 MB MNN)
       - `tts_vieneu_nano` (318 MB ONNX)
       - `tts_piper_top_voices` / Gói Piper tuyển chọn (Ngọc Ngạn, Ngọc Huyền mới, Adam, 25hours, Vivos)
       - `tts_zerotts_base` (Base Model + Mai Chi)
       - `tts_zerotts_voices_pack` (Gói 7 giọng addon)
       - `tts_valtec_vi` (Valtec TTS)
     * **LOCAL_AI**:
       - `local_ai_hy_mt2_1_8b_gguf` (1.25 GB GGUF Q4_K_M)
       - `local_ai_qwen2_5_1_5b_instruct` (980 MB GGUF Q4_K_M)
     * **NMT (Dịch máy offline)**:
       - `nmt_envit5_int8` (302 MB ONNX INT8)
       - `nmt_hachimi_onnx` (138 MB ONNX)
       - `nmt_hachimi_qt_onnx` (168 MB ONNX)
       - `nlp_uie_micro_onnx` (45 MB ONNX)
     * **TRANSLATION_DICT (Từ điển)**:
       - `dict_qt2025` (17.9 MB)
     * **OCR & ASR**:
       - `ocr_ppocr_default` (6.6 MB MNN)
       - `ocr_ppocr_korean` (3.8 MB MNN)
       - `asr_sensevoice_q8` (244 MB GGUF)
  3. Cập nhật `MainRouteSettingsHuggingFaceAssets(val initialCategory: String? = null)` hỗ trợ deep-link tab lọc tương ứng.

### Phase 2: Tích Hợp Quản Lý Gói Ngôn Ngữ Google ML Kit Trực Tiếp Vào Hub
- **Tập tin liên quan:**
  * `app/src/main/java/io/legado/app/ui/assetdelivery/hf/HuggingFaceAssetManagerScreen.kt`
  * `app/src/main/java/io/legado/app/ui/assetdelivery/hf/HuggingFaceAssetViewModel.kt`
- **Nội dung công việc:**
  1. Tích hợp tab **"Google ML Kit"** vào `HuggingFaceAssetManagerScreen`.
  2. Hiển thị danh sách ngôn ngữ Google ML Kit Translate (Tiếng Việt, Tiếng Trung, Tiếng Anh, Tiếng Nhật, Tiếng Hàn...), hỗ trợ tải từng gói, xóa gói, tải tất cả / xóa tất cả.

### Phase 3: Thu Gọn & Đại Tu Màn Hình "Cài Đặt TTS" (`TtsModelManagerScreen.kt`)
- **Tập tin liên quan:**
  * `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerContract.kt`
  * `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerViewModel.kt`
  * `app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerScreen.kt`
  * `app/src/main/java/io/legado/app/ui/book/read/sheet/ReadAloudConfigSheet.kt`
- **Nội dung công việc:**
  1. **Loại bỏ hoàn toàn Section 5 ("Kho Tải Về Ngoại Tuyến (1-Click Download)")** khỏi `TtsModelManagerScreen.kt`.
  2. Gỡ bỏ `TtsDownloadableModelUi`, `downloadableModels`, và `computeDownloadableModels` khỏi ViewModel và Contract.
  3. Bổ sung Card điều hướng thanh lịch:
     ```kotlin
     ClickableSettingItem(
         title = "Tải thêm giọng đọc AI ngoại tuyến",
         description = "Chuyển đến Gói dữ liệu ngoại tuyến để tải VieNeu Turbo, Piper, ZeroTTS, Valtec...",
         icon = Icons.Default.CloudDownload,
         onClick = { onNavigateToAssetDelivery("TTS") }
     )
     ```
  4. Giữ lại thuần túy các thiết lập thông số: Tốc độ, cao độ, ngắt nghỉ câu, BGM nhạc nền, chọn động cơ & giọng đọc mặc định cho các model đã cài, nghe thử, clone giọng MNN.
  5. Thêm `LifecycleResumeEffect` để tự động refresh danh sách model khi quay lại từ Hub.
  6. Sửa dialog mở kho giọng trong `ReadAloudConfigSheet.kt` để chuyển hướng sang Hub (tab TTS).

### Phase 4: Thu Gọn & Đại Tu Màn Hình "Cài Đặt Dịch" & "Cài Đặt AI"
- **Tập tin liên quan:**
  * `app/src/main/java/io/legado/app/ui/config/translation/TranslationConfigScreen.kt`
  * `app/src/main/java/io/legado/app/ui/config/ai/AiConfigScreen.kt`
- **Nội dung công việc:**
  1. Trong `TranslationConfigScreen.kt`:
     - Xóa bỏ 4 liên kết tải rải rác.
     - Thay bằng mục chuẩn: *"📦 Kho dữ liệu & mô hình ngoại tuyến ➜"* dẫn sang Hub (tab Dịch thuật).
     - Thay nút mở màn hình ML Kit con bằng shortcut sang tab ML Kit của Hub.
     - Thay các nút tải GGUF bằng shortcut sang tab Local AI của Hub.
  2. Tích hợp Dialog Guard: hiển thị thông báo và nút chuyển hướng nhanh sang Hub khi người dùng bật động cơ chưa có dữ liệu.

### Phase 5: Kiểm Thử Biên Dịch, Build APK Debug & Nghiệm Thu Trên Emulator
- **Nội dung công việc:**
  1. Kiểm tra biên dịch Kotlin (`compileAppDebugKotlin`).
  2. Chạy toàn bộ unit test (`QuickTranslationGrammarParityTest`, `HuggingFaceAssetRepositoryTest`).
  3. Build APK Debug (`assembleAppDebug`) và cài đặt lên máy ảo `emulator-5554`.
  4. Nghiệm thu trực quan:
     - Danh mục voice đã được lọc sạch, không còn giọng trùng lặp hay giọng test.
     - Giao diện Cài đặt TTS và Cài đặt Dịch chỉ còn các tham số cấu hình.
     - Hub ngoại tuyến đầy đủ các tab, tải và nhận diện tự động mượt mà.
  5. Cập nhật `project_progress.json` đánh dấu hoàn thành Milestone `P161`.
