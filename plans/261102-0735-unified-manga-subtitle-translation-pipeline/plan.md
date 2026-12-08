# Kế Hoạch: Hoàn Thiện Hợp Nhất Luồng Dịch Truyện Tranh & Phụ Đề Video (Milestone P156)
*Unified Multi-Provider Pipeline: NMT, Local AI, AI Cloud, Model & Prompt Selection Tương Tự Truyện Chữ*

---

## 1. Bối Cảnh & Vấn Đề Thực Tế (Từ Phân Tích Hình Ảnh & Codebase)

### 1.1. Hiện trạng qua 5 ảnh thực tế người dùng cung cấp
1. **Ảnh 5 (`media_1793555065408_258612dc.png`) - Khung thông báo bảng trạng thái Game Manhwa bị bỏ qua (100% tiếng Anh)**:
   - Nội dung:
     ```text
     [BLESSING OF THE ARCHANGEL]
     IRANK-LEGENDARY MEQUP
     LVE SO+ WHEN FATIGUE
     HITS DNO, HALF OF IT IS
     INSTANTLY RESTORED.
     #USE(S) LEFT: 1
     ```
   - **Nguyên nhân cốt lõi**: Khung thoại mang tính chất Game UI / System Window với thuật ngữ chuyên biệt và ký tự đặc biệt (`[...]`, `#`, `+`). Khi chạy qua Google Translate web thông thường hoặc bộ dịch truyện chữ chung, nó thiếu Prompt hướng dẫn bối cảnh Game/RPG và bị lỗi timeout hoặc nuốt kết quả. Thiếu khả năng chọn Model AI Cloud (Claude/GPT-4o/Gemini) hoặc Local AI cùng Custom Prompt chuyên biệt cho System Window khiến ô này không thể dịch chuẩn xác.

2. **Ảnh 1 & 4 (`media_1793571838395_54679a03.png`, `media_1793555074052_6080cfdd.png`) - Bong bóng tiếng Anh bị sót, chữ đè viền, rác OCR lề tranh**:
   - Một số bóng thoại tiếng Anh dịch được, nhưng nhiều bóng thoại liền kề (*"BECAUSE YOUR DAD'S A DRAGON"*, *"YOU'RE HALF HUMAN..."*, *"HAR HAR..."*, *"AND I'M NOT JOKING..."*) vẫn giữ nguyên tiếng Anh.
   - Xuất hiện rác OCR ở lề mép tranh (*"n không hỏi về từ tiếng Anh."*, *"SỮA"*, *"MILI"* do OCR nhận nhầm hiệu ứng âm thanh/chữ dọc ngoài panel tranh).
   - Chữ dịch bị chồng chéo (*"Hắn nghĩ... Chúng là sừng. Vậy, các hắn có ý kiến gì không?"*, *"Ý tôi là, đầu óc có vấn đề gì... CÓ THỂ QUA ĐƯỢC BẠN gì vậy?"* đè lên nhau giữa hai bóng thoại gần kề).
   - **Nguyên nhân**:
     - `MangaTextTranslationRepository` trong `translateBatch` không truyền `aiModelId` và không hỗ trợ prompt chuyên biệt cho hội thoại truyện tranh ngắn.
     - Lựa chọn Provider của truyện tranh chỉ có 4 mục (`Quick Translator`, `Hán Việt`, `Google`, `AI Cloud`). Thiếu hoàn toàn `NMT Offline`, `Local AI`, `Google ML Kit`.

3. **Ảnh 2 & 3 (`media_1793555089063_4440a9b7.png`, `media_1793555081893_97cddbef.png`) - Khung credit và độ co giãn chữ**:
   - Chữ bị tràn viền hoặc ngắt dòng lộn xộn khi câu dịch dài hơn diện tích bóng elip nếu không có Prompt yêu cầu AI cô đọng nội dung vừa vặn với bóng thoại.

### 1.2. Khoảng cách (Gaps) giữa Truyện Chữ vs Truyện Tranh & Phụ Đề Video

| Tính năng | Truyện Chữ (Novel) | Truyện Tranh (Manga) | Phụ Đề Video (Subtitles) |
| :--- | :--- | :--- | :--- |
| **Providers hỗ trợ** | Đầy đủ 7: QT, Hán Việt, NMT, Local AI, ML Kit, Google, AI Cloud | Thiếu: NMT, Local AI, ML Kit | Có trong sheet nhưng luồng engine gọi sai và thiếu tham số |
| **Chọn Model AI** | Đầy đủ: Hỗ trợ `customAiModelId`, mở `AiComboModelPickerSheet` | Rất sơ sài: Chỉ có một hàng chip nhỏ, không mở được Combo Picker | Hoàn toàn chưa có bộ chọn Model |
| **Hệ thống Prompt** | Đầy đủ: Có Preset theo thể loại + Tùy biến Prompt theo từng truyện | **0%**: Hoàn toàn không có Prompt Preset hay Custom Prompt | **0%**: Dùng chung Prompt dịch chương truyện chữ dài làm hỏng số thứ tự phụ đề |
| **Chuyển tiếp tham số** | Đầy đủ: `executeSuggestion` nhận đầy đủ ngữ cảnh | Thiếu: `translateBatch` không truyền `aiModelId`, không truyền `customPrompt` | Thiếu: `VideoSubtitleTranslator` không truyền `aiModelId` và `customPrompt` |

---

## 2. Mục Tiêu Kỹ Thuật Của Milestone P156

1. **Hợp nhất Domain & Data Gateway**:
   - Mở rộng `MangaBookTranslationConfig` và `MediaPlayerConfig` để hỗ trợ `customPrompt`, `promptPresetId`, `aiModelId`.
   - Nâng cấp `MangaTextTranslationGateway` và `MangaTextTranslationRepository` hỗ trợ đầy đủ 7 Provider: `Quick Translator`, `Hán Việt`, `NMT (Marian)`, `Local AI (ONNX/GGUF)`, `Google ML Kit`, `Google Translate`, `AI Cloud (AI Router)`.
   - Bổ sung tham số `customPrompt: String? = null` vào `TranslateChapterUseCase.executeSuggestion`.
2. **Xây dựng Prompt Chuyên Biệt cho Manga & Phụ Đề Video**:
   - **Manga Prompt Presets**:
     - *Hội thoại chuẩn (Standard Dialogue)*: Câu thoại tự nhiên, ngắn gọn, súc tích để vừa khít bóng thoại.
     - *Khung hệ thống Game/Manhwa (Game System Window)*: Dành riêng cho bảng thông số, kỹ năng, vật phẩm, giải quyết dứt điểm lỗi như `[BLESSING OF THE ARCHANGEL]`.
     - *Hành động/Shonen*: Hô chiêu thức hào sảng, lời thoại dứt khoát.
     - *Đời thường/Hài hước*: Ngôn ngữ dí dỏm, phong cách Manga trẻ trung.
   - **Subtitle Prompt (Phụ đề Video)**:
     - Giữ nguyên định dạng đánh số dòng `1. ...\n2. ...\n3. ...`, dịch chuẩn văn phong hội thoại phim, tuyệt đối không gộp đoạn văn như truyện chữ.
3. **Hoàn thiện Giao diện Người dùng (UI Sheets)**:
   - Đại tu `MangaTranslationOptionsSheet`: Thêm 7 provider chips, tích hợp bộ chọn Model AI chuyên sâu (`AiComboModelPickerSheet`), tích hợp chọn Prompt Preset và ô nhập Custom Prompt cho từng bộ truyện tranh.
   - Đại tu `SubtitleTranslationSheet` trong `MediaPlayerScreen`: Bổ sung bộ chọn Model AI Cloud/Local AI và ô chọn/nhập Prompt cho phụ đề video.
4. **Kiểm thử & Đóng gói**:
   - Viết Unit Tests kiểm tra định tuyến provider, model ID và custom prompt cho cả Manga và Subtitle.
   - Biên dịch APK Debug và kiểm thử thực tế trên Huawei Nova HBN-LX9.

---

## 3. Kế Hoạch Triển Khai Chi Tiết (5 Phase)

```mermaid
flowchart TD
    subgraph Phase1["Phase 1: Domain & Data Contracts"]
        P1_1["MangaBookTranslationConfig<br/>+ customPrompt, promptPresetId"]
        P1_2["MediaPlayerConfig / SubtitleConfig<br/>+ aiModelId, customPrompt, promptPresetId"]
        P1_3["MangaTextTranslationGateway & UseCase<br/>truyền customPrompt & aiModelId"]
        P1_4["TranslateChapterUseCase.executeSuggestion<br/>nhận customPrompt"]
    end

    subgraph Phase2["Phase 2: Subtitle Engine & Dedicated Prompt"]
        P2_1["TranslationConstants.DEFAULT_SUBTITLE_PROMPT<br/>Bảo toàn đánh số 1. 2. 3."]
        P2_2["VideoSubtitleTranslator.tryTranslateText<br/>truyền aiModelId & subtitle prompt"]
        P2_3["Hỗ trợ Local AI & NMT cho phụ đề video"]
    end

    subgraph Phase3["Phase 3: Manga Engine & Comic Presets"]
        P3_1["Manga Prompt Presets<br/>(Standard, Game System, Action, Comedy)"]
        P3_2["MangaTextTranslationRepository<br/>Full 7 Providers Routing"]
        P3_3["Bảo vệ Bảng Trạng Thái Manhwa<br/>[BLESSING OF THE ARCHANGEL]"]
    end

    subgraph Phase4["Phase 4: UI & ViewModel Unification"]
        P4_1["MangaTranslationOptionsSheet<br/>7 Providers + Model Picker + Prompt Presets"]
        P4_2["MediaPlayerScreen Subtitle Sheet<br/>Provider + Model Picker + Prompt Presets"]
        P4_3["ReadMangaActivity & MediaPlayerViewModel<br/>State sync & SharedPreferences"]
    end

    subgraph Phase5["Phase 5: Test, Build & Deploy"]
        P5_1["Unit Tests: MangaTextTranslationRepositoryTest"]
        P5_2["Unit Tests: VideoSubtitleTranslatorTest"]
        P5_3["Compile Check & assembleAppDebug"]
        P5_4["Cài đặt Huawei Nova & Xác minh trực quan"]
    end

    Phase1 --> Phase2
    Phase1 --> Phase3
    Phase2 --> Phase4
    Phase3 --> Phase4
    Phase4 --> Phase5
```

---

### Phase 1: Chuẩn Hóa Domain Model, Gateway & Forwarding Layer
- **Mục tiêu**: Bổ sung các trường cấu hình `customPrompt`, `promptPresetId`, `aiModelId` vào tất cả các model, gateway và use case liên quan.
- **Tập tin tác động**:
  1. `app/src/main/java/io/legado/app/domain/manga/MangaBookTranslationConfig.kt`:
     - Bổ sung:
       ```kotlin
       val promptPresetId: String? = null,
       val customPrompt: String? = null,
       val temperature: Float? = null,
       ```
  2. `app/src/main/java/io/legado/app/domain/gateway/MangaTranslationGateways.kt`:
     - Cập nhật `MangaTextTranslationGateway`:
       ```kotlin
       suspend fun translate(
           text: String,
           provider: String,
           targetLanguage: String,
           book: Book? = null,
           aiModelId: String? = null,
           customPrompt: String? = null,
       ): String

       suspend fun translateBatch(
           texts: List<String>,
           provider: String,
           targetLanguage: String,
           book: Book? = null,
           aiModelId: String? = null,
           customPrompt: String? = null,
       ): List<String>
       ```
  3. `app/src/main/java/io/legado/app/domain/model/MangaTranslationModels.kt`:
     - Bổ sung `customPrompt: String? = null`, `promptPresetId: String? = null` vào `MangaTranslationRequest`.
  4. `app/src/main/java/io/legado/app/domain/usecase/TranslateMangaPageUseCase.kt`:
     - Chuyển tiếp `request.customPrompt` vào lời gọi `translationGateway.translate(...)`.
  5. `app/src/main/java/io/legado/app/domain/usecase/TranslateChapterUseCase.kt`:
     - Cập nhật `executeSuggestion`:
       ```kotlin
       suspend fun executeSuggestion(
           text: String,
           provider: String,
           book: Book? = null,
           previousContext: String = "",
           nextContext: String = "",
           targetLanguage: String = TranslationConstants.TARGET_VIETNAMESE,
           sourceLanguage: String? = null,
           customAiModelId: String? = null,
           customPrompt: String? = null,
       ): Result<String>
       ```
     - Khi `customPrompt` có giá trị, cập nhật `preset = preset.copy(promptTemplate = customPrompt)`.
     - Với `PROVIDER_LOCAL_AI`, dùng `configuredPrompt = customPrompt ?: TranslationConfig.localAiPrompt`.

---

### Phase 2: Chuyên Biệt Hóa Luồng Dịch Phụ Đề Video (Video Subtitle Pipeline)
- **Mục tiêu**: Khắc phục hiện tượng dịch phụ đề bị mất cấu trúc đánh số và cho phép chọn Model AI + Prompt chuyên biệt cho phụ đề.
- **Tập tin tác động**:
  1. `app/src/main/java/io/legado/app/domain/model/TranslationConstants.kt`:
     - Định nghĩa `DEFAULT_SUBTITLE_PROMPT`:
       ```kotlin
       const val DEFAULT_SUBTITLE_PROMPT = """Bạn là dịch giả phụ đề phim chuyên nghiệp. Dịch danh sách các câu thoại sau từ {sourceLang} sang {targetLang}.
YÊU CẦU BẮT BUỘC:
1. Giữ nguyên định dạng đánh số từng dòng (ví dụ: '1. ...', '2. ...').
2. Dịch tự nhiên, ngắn gọn, súc tích theo ngữ cảnh phim đời thực.
3. TUYỆT ĐỐI KHÔNG gộp dòng, không bỏ sót dòng, không giải thích hoặc chào hỏi."""
       ```
  2. `app/src/main/java/io/legado/app/help/media/subtitle/VideoSubtitleTranslator.kt`:
     - Cập nhật các hàm `translate`, `translateBatch`, `tryTranslateText` nhận thêm `aiModelId: String? = null`, `customPrompt: String? = null`.
     - Trong `tryTranslateText`:
       ```kotlin
       val effectivePrompt = customPrompt ?: TranslationConstants.DEFAULT_SUBTITLE_PROMPT
       val res = translateChapterUseCase.executeSuggestion(
           text = text,
           provider = provider,
           targetLanguage = targetLanguage,
           sourceLanguage = if (sourceLanguage == "auto") null else sourceLanguage,
           customAiModelId = aiModelId,
           customPrompt = effectivePrompt,
       )
       ```
     - Với `PROVIDER_LOCAL_AI` và `PROVIDER_NMT`: Đảm bảo xử lý an toàn từng dòng thoại khi batch số lượng lớn để không bị lệch mốc thời gian phụ đề.
  3. `app/src/main/java/io/legado/app/help/config/MediaPlayerConfig.kt`:
     - Thêm các thuộc tính lưu trữ tùy chọn phụ đề: `subtitleTranslationAiModelId`, `subtitleTranslationCustomPrompt`, `subtitleTranslationPromptPresetId`.

---

### Phase 3: Chuyên Biệt Hóa Luồng Dịch Truyện Tranh (Manga Pipeline & Comic Presets)
- **Mục tiêu**: Kết nối hoàn chỉnh 7 providers cho Manga, bổ sung hệ thống Prompt Presets theo ngữ cảnh truyện tranh (giải quyết triệt để lỗi bỏ qua ô hội thoại game manhwa như `[BLESSING OF THE ARCHANGEL]`).
- **Tập tin tác động**:
  1. `app/src/main/java/io/legado/app/domain/model/TranslationConstants.kt`:
     - Thêm `DEFAULT_MANGA_PROMPT`:
       ```kotlin
       const val DEFAULT_MANGA_PROMPT = """Bạn là dịch giả truyện tranh (Manga / Manhwa / Manhua) chuyên nghiệp. Dịch đoạn văn bản trong khung tranh sau sang {targetLang}:
YÊU CẦU:
1. Lời thoại tự nhiên, biểu cảm, ngắn gọn súc tích để vừa vặn trong bóng thoại (speech bubble).
2. Nếu là thông báo hệ thống game/trạng thái (Status Window), dùng thuật ngữ chuẩn game nhập vai (RPG), dịch chính xác thuộc tính, kỹ năng, cấp bậc.
3. TUYỆT ĐỐI CHỈ trả về bản dịch tiếng Việt, không kèm lời giải thích hay ngoặc kép thừa."""
       ```
     - Thêm các Presets chuyên dụng:
       - `MANGA_PRESET_STANDARD`: Hội thoại chuẩn, ngắn gọn.
       - `MANGA_PRESET_GAME_SYSTEM`: Bảng trạng thái Manhwa, thuộc tính game, hiệu ứng kỹ năng.
       - `MANGA_PRESET_ACTION`: Shonen hành động, hô chiêu thức hào hùng.
       - `MANGA_PRESET_COMEDY`: Hài hước, đời thường, khẩu ngữ tự nhiên.
  2. `app/src/main/java/io/legado/app/data/repository/MangaTextTranslationRepository.kt`:
     - Cập nhật `translate` và `translateBatch` để tiếp nhận `aiModelId` và `customPrompt`.
     - Phục vụ đầy đủ 7 providers:
       - `PROVIDER_QUICK_TRANSLATOR` / `PROVIDER_HAN_VIET` $\rightarrow$ `quickTranslationGateway`
       - `PROVIDER_NMT` $\rightarrow$ `translateChapterUseCase.executeSuggestion` (Provider NMT)
       - `PROVIDER_LOCAL_AI` $\rightarrow$ `translateChapterUseCase.executeSuggestion` (Provider Local AI + `customPrompt`)
       - `PROVIDER_APP_AI` $\rightarrow$ `translateChapterUseCase.executeSuggestion` (AI Cloud + `customAiModelId` + `customPrompt`)
       - `PROVIDER_GOOGLE` $\rightarrow$ `translateChapterUseCase.executeSuggestion`
       - `PROVIDER_ML_KIT` $\rightarrow$ `translateChapterUseCase.executeSuggestion`
     - Khi gọi `executeSuggestion`, nếu `customPrompt` chưa cấu hình, tự động áp dụng `DEFAULT_MANGA_PROMPT`.

---

### Phase 4: Hoàn Thiện Giao Diện Người Dùng (UI Sheets & ViewModels)
- **Mục tiêu**: Người dùng có thể dễ dàng chọn Provider, Model AI và tùy chỉnh Prompt cho cả Truyện Tranh và Phụ Đề Video tương tự như Truyện Chữ.
- **Tập tin tác động**:
  1. `app/src/main/java/io/legado/app/ui/book/read/manga/MangaTranslationOptionsSheet.kt`:
     - Bổ sung đầy đủ 7 Provider Chips:
       - `Quick Translator (Offline CJK)`
       - `Hán Việt`
       - `NMT Offline (Marian)`
       - `Local AI (ONNX/GGUF)`
       - `Google ML Kit (Offline)`
       - `Google Translate`
       - `AI Cloud (Router AI)`
     - Bổ sung mục chọn Model AI:
       - Hiển thị model hiện tại đang chọn.
       - Nút "Chọn Model khác" mở `AiComboModelPickerSheet` hoặc danh sách Model AI tương tự Truyện chữ.
     - Bổ sung mục chọn Prompt Preset & Tùy chỉnh Prompt:
       - Dropdown / FilterChips chọn Preset: "Hội thoại chuẩn", "Bảng trạng thái Game (Manhwa)", "Hành động / Shonen", "Đời thường".
       - Switch "Tùy biến Prompt cho bộ truyện này".
       - TextField hiển thị và cho phép chỉnh sửa nội dung Prompt.
  2. `app/src/main/java/io/legado/app/ui/book/manga/ReadMangaActivity.kt`:
     - Tải danh sách `availableAiModels` từ `AiProfileGateway`.
     - Lưu cấu hình `MangaBookTranslationConfig` (bao gồm `promptPresetId` và `customPrompt`) vào preferences của truyện.
  3. `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerContract.kt`:
     - Bổ sung vào `MediaPlayerUiState`:
       - `selectedSubtitleAiModelId: String? = null`
       - `selectedSubtitleCustomPrompt: String? = null`
       - `selectedSubtitlePromptPresetId: String? = null`
       - `availableAiModels: ImmutableList<AiModelProfile> = persistentListOf()`
     - Bổ sung Intents:
       - `SelectSubtitleAiModel(val modelId: String?)`
       - `SetSubtitleCustomPrompt(val prompt: String?)`
       - `SelectSubtitlePromptPreset(val presetId: String?)`
  4. `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerScreen.kt`:
     - Trong `SubtitleTranslationSheet`:
       - Khi chọn `AI Provider (Cloud)` hoặc `Local AI`, hiển thị bộ chọn Model AI.
       - Thêm phần chọn Prompt mẫu cho phụ đề và ô nhập Prompt tùy chỉnh.
       - Chuyển tiếp các tùy chọn này vào `TranslateCurrentSubtitleWithOptions`.
  5. `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerViewModel.kt`:
     - Nạp `availableAiModels` từ `aiProfileGateway`.
     - Tiếp nhận `aiModelId` và `customPrompt` trong `translateCurrentSubtitleWithOptions` và chuyển tiếp cho `subtitleTranslator.translate(...)`.

---

### Phase 5: Unit Tests, Build APK & Kiểm Thử Trên Huawei Nova
- **Mục tiêu**: Xác minh toàn bộ luồng dữ liệu, đảm bảo không có bất kỳ regression nào và kiểm thử trực tiếp trên thiết bị thực tế.
- **Tập tin tác động**:
  1. `app/src/test/java/io/legado/app/domain/manga/MangaTextTranslationRepositoryTest.kt`:
     - Kiểm thử dịch batch với `PROVIDER_NMT`, `PROVIDER_LOCAL_AI`, `PROVIDER_APP_AI`.
     - Kiểm thử việc truyền `customPrompt` và `aiModelId`.
     - Kiểm thử tình huống bảng thông báo game manhwa (`[BLESSING OF THE ARCHANGEL]`) được dịch chuẩn xác khi dùng Manga Game Preset.
  2. `app/src/test/java/io/legado/app/help/media/subtitle/VideoSubtitleTranslatorTest.kt`:
     - Kiểm thử dịch batch các câu phụ đề đánh số (`1. ...\n2. ...`) với prompt phụ đề chuyên dụng.
     - Kiểm tra kết quả trả về khớp 1-1 từng mốc thời gian không bị tráo đổi.
  3. Kiểm tra biên dịch Kotlin:
     `.\gradlew.bat :app:compileAppDebugKotlin`
  4. Biên dịch APK Debug:
     `.\gradlew.bat assembleAppDebug`
  5. Cài đặt APK lên Huawei Nova (`2FK0224429001286`):
     `adb -s 2FK0224429001286 install -r app\build\outputs\apk\app\debug\app-app-arm64-v8a-debug.apk`
  6. Kiểm thử xác minh trên ứng dụng:
     - Mở trang truyện tranh tiếng Anh (Ruri Dragon & Reincarnator's Stream).
     - Kiểm tra sheet cấu hình: Chọn AI Cloud $\rightarrow$ Chọn Model $\rightarrow$ Chọn Preset Game Manhwa $\rightarrow$ Bấm dịch lại.
     - Mở video có phụ đề $\rightarrow$ Kiểm tra sheet dịch phụ đề với các Provider mới.

---

## 4. Rủi Ro & Biện Pháp Phòng Ngừa

| Rủi ro | Mức độ | Biện pháp phòng ngừa |
| :--- | :---: | :--- |
| **Prompt quá dài làm tốn token hoặc chậm tốc độ dịch** | Trung bình | Đặt giới hạn độ dài cho Custom Prompt Manga ($\le 500$ ký tự) và cô đọng các preset mặc định. |
| **Model AI không trả lời đúng số thứ tự dòng phụ đề video** | Trung bình | `VideoSubtitleTranslator` đã có sẵn cơ chế Regex fallback từng dòng riêng lẻ nếu phát hiện AI trả về sai định dạng. |
| **Xung đột cấu hình cũ trong SharedPreferences** | Thấp | Cung cấp giá trị mặc định an toàn (`DEFAULT_MANGA_PROMPT`, `DEFAULT_SUBTITLE_PROMPT`) khi các trường mới là null. |
| **Tương thích ngược với các UseCase truyện chữ hiện có** | Thấp | Tham số `customPrompt` trong `executeSuggestion` có giá trị mặc định là `null`, không làm ảnh hưởng đến bất kỳ nơi gọi cũ nào. |

---

## 5. Tiêu Chuẩn Hoàn Thành (Definition of Done)

- [ ] `MangaBookTranslationConfig` và `MediaPlayerConfig` có đủ các trường `customPrompt`, `promptPresetId`, `aiModelId`.
- [ ] `TranslateChapterUseCase.executeSuggestion` hỗ trợ và áp dụng đúng `customPrompt`.
- [ ] `MangaTextTranslationRepository` hỗ trợ đủ 7 Provider và chuyển tiếp đúng Model ID, Custom Prompt.
- [ ] `VideoSubtitleTranslator` sử dụng Subtitle Prompt chuyên dụng, chuyển tiếp Model ID và Custom Prompt.
- [ ] `MangaTranslationOptionsSheet` hiển thị đủ 7 Provider, bộ chọn Model AI và bộ chọn/nhập Prompt Presets.
- [ ] `SubtitleTranslationSheet` hiển thị bộ chọn Model AI và bộ chọn/nhập Prompt.
- [ ] 100% Unit Tests mới và cũ đều pass.
- [ ] Biên dịch thành công APK Debug và cài đặt trực tiếp lên thiết bị Huawei Nova (`2FK0224429001286`).
