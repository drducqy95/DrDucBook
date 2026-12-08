# Phase 02: Hoàn Thiện Tính Năng Phụ Đề Video, Nhận Dạng Giọng Nói (STT) & Dịch Tự Động

**Kế hoạch chi tiết:** Trinity Logic Architect v1.0  
**Ngày cập nhật:** 2026-10-27T20:45:00+07:00  
**Trạng thái:** ✅ Hoàn Thành (Done)  
**Milestone ID:** P139  
**Task ID:** TASK_P139_02  
**Dependencies:** Phase 01 (✅ Đã Hoàn Thành)  

---

## 1. TỔNG QUAN & MỤC TIÊU (OVERVIEW & OBJECTIVES)

Nâng cấp trình phát đa phương tiện `MediaPlayerScreen` (ExoPlayer / Media3) của DrDucBook thành một trung tâm giải trí video thông minh hoàn chỉnh, hỗ trợ toàn diện các tính năng phụ đề cao cấp tương đương hoặc vượt trội so với Vbook v1.0.9:

1. **Nạp & Đồng bộ phụ đề rời:** Cho phép người dùng nạp tệp phụ đề rời (`.srt`, `.vtt`) từ bộ nhớ trong/thẻ nhớ qua hệ thống chọn file của Android, hoặc nạp qua đường dẫn URL trực tiếp; tự động nhận diện các track phụ đề nhúng trong luồng video (HLS/MKV/MP4).
2. **🎙️ Tự động tạo phụ đề bằng STT (Speech-to-Text / ASR):** Với các video, phim ngắn hoặc tập phim chưa có sẵn phụ đề, hệ thống cung cấp tính năng 1-Click tự động trích xuất âm thanh và nhận dạng lời thoại thành phụ đề có mốc thời gian chuẩn xác:
   - **Tầng Cloud / Hybrid:** Sử dụng AI Router (Gemini 1.5 Flash / Whisper Cloud) xuất trực tiếp cấu trúc câu thoại và timestamp WebVTT siêu nhanh.
   - **Tầng Ngoại Tuyến (Offline):** Hỗ trợ `sherpa-onnx` (`OfflineRecognizer` với SenseVoice/Whisper/Moonshine đã tích hợp trong app) và thư viện native Vbook ASR (`libspeechasr.so` kết hợp mô hình `sensevoice-small-q8.gguf` + `silero_vad_16k.safetensors`).
3. **🌐 Tự động dịch phụ đề sang tiếng Việt (Auto-Translation):**
   - Phân lô thông minh (Batching 15-20 câu thoại) để dịch hàng loạt.
   - Tối ưu hóa siêu tốc cho tiếng Trung với `QuickTranslationGateway` (từ điển mmap trie ngoại tuyến, $< 50$ms).
   - Đa ngôn ngữ (Anh, Nhật, Hàn, Pháp,...) qua `TranslateChapterUseCase` / `MlKitTranslationGateway`.
   - Bộ đệm vĩnh viễn theo mã băm SHA-256 (`cacheDir/subtitles/cache/`).
4. **Hiển thị Song ngữ & Chỉnh độ lệch thời gian (Sync Offset):**
   - 3 chế độ hiển thị: **Chỉ Tiếng Việt**, **Song ngữ (Gốc + Dịch)**, và **Chỉ tiếng gốc**.
   - Bộ điều khiển độ trễ $\pm 100$ms đến $\pm 10$s trực tiếp trên thanh điều khiển với phản hồi tức thì.
   - Hiển thị mượt mà trên giao diện chính, toàn màn hình và chế độ thu nhỏ Picture-in-Picture (PiP).

---

## 2. KIẾN TRÚC KỸ THUẬT & LUỒNG XỬ LÝ (ARCHITECTURE)

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng
    participant UI as MediaPlayerScreen (Compose)
    participant VM as MediaPlayerViewModel
    participant Extractor as VideoAudioExtractor
    participant ASR as VideoSpeechToTextGenerator
    participant Parser as VideoSubtitleParser
    participant Translator as VideoSubtitleTranslator
    participant Exo as ExoPlayer / SubtitleView

    alt Trường hợp 1: Người dùng nạp tệp phụ đề ngoài (.srt / .vtt)
        User->>UI: Chọn tệp .srt / .vtt từ bộ nhớ máy
        UI->>VM: Intent: LoadCustomSubtitle(uri)
        VM->>Parser: parse(uri.content)
        Parser-->>VM: List<SubtitleCue>
    else Trường hợp 2: Tạo phụ đề tự động từ âm thanh video (STT)
        User->>UI: Bấm "Tạo phụ đề tự động (STT)"
        UI->>VM: Intent: StartSttGeneration(engine, lang, autoTranslate)
        VM->>Extractor: extractAudio(videoUri, 16000Hz, Mono, 16-bit PCM)
        Extractor-->>VM: AudioBuffer (float[] / WAV)
        VM->>ASR: generateSubtitles(audioBuffer, engine, lang)
        ASR-->>VM: List<SubtitleCue> (có timestamps)
    end

    opt Yêu cầu dịch sang tiếng Việt
        VM->>Translator: translateCues(cues, sourceLang, targetLang="vi")
        Translator->>Translator: Kiểm tra cache SHA-256 (hit -> 0ms)
        Translator->>Translator: Gom nhóm 15-20 câu / batch
        Translator-->>VM: Cues đã gắn translatedText
    end

    VM->>Parser: toWebVttString(cues, displayMode, offsetMs)
    Parser-->>VM: Chuỗi WebVTT chuẩn Media3
    VM->>VM: Ghi file tạm: cacheDir/subtitles/active_sub.vtt
    VM->>Exo: prepare(subtitleConfiguration = active_sub.vtt)
    Exo-->>UI: Hiển thị phụ đề trên màn hình video (kể cả PiP)
```

---

## 3. THIẾT KẾ CÁC THÀNH PHẦN (COMPONENT SPECIFICATIONS)

### 3.1. Mô Hình Dữ Liệu (`SubtitleModels.kt`)
Đường dẫn: `app/src/main/java/io/legado/app/help/media/subtitle/SubtitleModels.kt`

```kotlin
package io.legado.app.help.media.subtitle

import androidx.compose.runtime.Stable

@Stable
data class SubtitleCue(
    val index: Int,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val originalText: String,
    val translatedText: String? = null,
) {
    fun withOffset(offsetMs: Long): SubtitleCue = copy(
        startTimeMs = (startTimeMs + offsetMs).coerceAtLeast(0L),
        endTimeMs = (endTimeMs + offsetMs).coerceAtLeast(0L)
    )

    fun displayText(mode: SubtitleDisplayMode): String = when (mode) {
        SubtitleDisplayMode.VIETNAMESE_ONLY -> translatedText?.ifBlank { originalText } ?: originalText
        SubtitleDisplayMode.BILINGUAL -> {
            val trans = translatedText?.takeIf { it.isNotBlank() }
            if (trans != null && trans != originalText) {
                "$originalText\n$trans"
            } else {
                originalText
            }
        }
        SubtitleDisplayMode.ORIGINAL_ONLY -> originalText
    }
}

enum class SubtitleDisplayMode(val label: String) {
    VIETNAMESE_ONLY("Tiếng Việt"),
    BILINGUAL("Song ngữ"),
    ORIGINAL_ONLY("Tiếng gốc"),
}

enum class SubtitleFormat {
    SRT,
    WEBVTT,
    AUTO,
}

enum class SttEngineMode(val label: String, val description: String) {
    AUTO("Tự động", "Ưu tiên AI Cloud khi có mạng, ngoại tuyến khi mất mạng"),
    AI_ROUTER("AI Cloud (Gemini / Whisper)", "Nhận dạng phụ đề siêu tốc 1-2 giây qua AI Router"),
    OFFLINE_SHERPA("Sherpa-ONNX (Ngoại tuyến)", "Sử dụng engine sherpa-onnx có sẵn trong app"),
    OFFLINE_SENSEVOICE("Vbook SenseVoice GGUF", "Sử dụng model SenseVoice GGUF + Silero VAD của Vbook"),
}

@Stable
data class SttLanguageOption(
    val code: String,
    val label: String,
)
```

### 3.2. Bộ Bóc Tách & Tuần Tự Hóa Phụ Đề (`VideoSubtitleParser.kt`)
Đường dẫn: `app/src/main/java/io/legado/app/help/media/subtitle/VideoSubtitleParser.kt`

- **Trách nhiệm:**
  - Nhận diện định dạng tệp (SRT hoặc WebVTT) dựa theo nội dung hoặc phần mở rộng.
  - Phân tích timestamp SRT (`00:01:23,456 --> 00:01:25,789`) và WebVTT (`00:01:23.456 --> 00:01:25.789` hoặc `01:23.456 --> 01:25.789`).
  - Làm sạch các thẻ định dạng HTML/CSS: `<i>`, `</i>`, `<b>`, `</b>`, `<font ...>`, `</font>`, `<c.color>`, `<v Voice>`.
  - Hàm `toWebVttString(cues, mode, offsetMs)`: Sinh mã nguồn WebVTT chuẩn RFC 8216 / W3C cho ExoPlayer, hỗ trợ tự động căn thời gian theo `offsetMs` và định dạng hiển thị đơn ngữ hoặc song ngữ.
- **Phương thức chính:**
  ```kotlin
  object VideoSubtitleParser {
      fun parse(content: String, format: SubtitleFormat = SubtitleFormat.AUTO): List<SubtitleCue>
      fun parseFromStream(inputStream: InputStream, format: SubtitleFormat = SubtitleFormat.AUTO): List<SubtitleCue>
      fun toWebVttString(cues: List<SubtitleCue>, mode: SubtitleDisplayMode = SubtitleDisplayMode.VIETNAMESE_ONLY, offsetMs: Long = 0L): String
      fun formatTimestampVtt(timeMs: Long): String
      fun parseTimestamp(timeStr: String): Long
  }
  ```

### 3.3. Bộ Trích Xuất Âm Thanh Từ Video (`VideoAudioExtractor.kt`)
Đường dẫn: `app/src/main/java/io/legado/app/help/media/subtitle/VideoAudioExtractor.kt`

- **Trách nhiệm:**
  - Sử dụng `android.media.MediaExtractor` để quét track âm thanh (`audio/*`) từ video file hoặc URL HTTP.
  - Sử dụng `android.media.MediaCodec` decode các định dạng âm thanh (AAC, MP3, Opus, Vorbis, AC3) sang 16-bit PCM thô.
  - Tự động downmix đa kênh (Stereo / 5.1) về **1 kênh Mono**.
  - Tự động resample về tần số lấy mẫu chuẩn **16,000 Hz** (chuẩn đầu vào của Whisper, SenseVoice, Gemini, Sherpa-ONNX).
  - Hỗ trợ xuất ra:
    - `float[]` buffer (dải giá trị $[-1.0f, 1.0f]$) cho Sherpa-ONNX / SenseVoice GGUF.
    - File `WAV` 16kHz mono nhẹ trong `cacheDir/subtitles/temp_audio.wav` để gửi lên AI Router.
- **Phương thức chính:**
  ```kotlin
  class VideoAudioExtractor(private val context: Context) {
      suspend fun extractPcmSamples(
          videoUri: Uri,
          headers: Map<String, String> = emptyMap(),
          maxDurationMs: Long? = null,
          onProgress: (Float) -> Unit = {},
      ): FloatArray

      suspend fun extractToWavFile(
          videoUri: Uri,
          outputFile: File,
          headers: Map<String, String> = emptyMap(),
          maxDurationMs: Long? = null,
          onProgress: (Float) -> Unit = {},
      ): File
  }
  ```

### 3.4. Bộ Nhận Dạng Giọng Nói Tạo Phụ Đề STT (`VideoSpeechToTextGenerator.kt`)
Đường dẫn: `app/src/main/java/io/legado/app/help/media/subtitle/VideoSpeechToTextGenerator.kt`

- **Trách nhiệm:**
  - Quản lý 3 tầng engine STT:
    1. **AI Router Engine:** Gửi audio lên Gemini 1.5 Flash hoặc Whisper API với prompt yêu cầu:
       `"Transcribe the audio dialogue and return clean WebVTT format with start and end timestamps."`
       Phản hồi WebVTT được nạp thẳng qua `VideoSubtitleParser.parse()`.
    2. **Sherpa-ONNX Engine:** Nạp `OfflineRecognizer` từ thư viện `sherpa-onnx-static-link-onnxruntime-1.13.4.aar` có sẵn trong app, nạp PCM float array qua `acceptWaveform(samples, 16000)` và lấy danh sách token timestamps để ghép thành câu.
    3. **Native SenseVoice GGUF Engine (nếu có model):** Tải `libspeechasr.so` và `sensevoice-small-q8.gguf` + `silero_vad_16k.safetensors` từ `tools/Vbook/`.
- **Phương thức chính:**
  ```kotlin
  class VideoSpeechToTextGenerator(
      private val context: Context,
      private val aiTextGateway: AiTextGateway,
      private val audioExtractor: VideoAudioExtractor,
  ) {
      suspend fun generate(
          videoUri: Uri,
          engine: SttEngineMode = SttEngineMode.AUTO,
          sourceLanguage: String = "auto",
          onStatusUpdate: (String, Float) -> Unit = { _, _ -> },
      ): List<SubtitleCue>
  }
  ```

### 3.5. Bộ Dịch Phụ Đề Tự Động & Bộ Đệm Caching (`VideoSubtitleTranslator.kt`)
Đường dẫn: `app/src/main/java/io/legado/app/help/media/subtitle/VideoSubtitleTranslator.kt`

- **Trách nhiệm:**
  - **Nhận diện ngôn ngữ & chọn bộ dịch:**
    - Nếu câu thoại chứa ký tự chữ Hán (CJK) $\to$ ưu tiên `QuickTranslationGateway` (dịch ngoại tuyến $< 50$ms cho cả tập phim).
    - Các ngôn ngữ khác $\to$ phân lô (chunks 15–20 câu) và gọi qua `TranslateChapterUseCase.executeSuggestion(...)` hoặc `MlKitTranslationGateway`.
  - **Gom lô thông minh (Batch Chunking):**
    - Ghép các câu với tiền tố số thứ tự: `"1. Hello\n2. Good morning"` để dịch một lần, sau đó tách kết quả gán lại cho từng `SubtitleCue`.
  - **Bộ đệm vĩnh viễn (SHA-256 Cache):**
    - Khóa: `sha256(all_original_cues_text + targetLanguage)`.
    - Tệp cache: `cacheDir/subtitles/cache/${hash}.json`.
    - Lần mở sau: nạp kết quả trong $0$ms.
- **Phương thức chính:**
  ```kotlin
  class VideoSubtitleTranslator(
      private val context: Context,
      private val quickTranslationGateway: QuickTranslationGateway,
      private val translateChapterUseCase: TranslateChapterUseCase,
  ) {
      suspend fun translate(
          cues: List<SubtitleCue>,
          sourceLanguage: String = "auto",
          targetLanguage: String = "vi",
          onProgress: (Float) -> Unit = {},
      ): List<SubtitleCue>

      fun getCachedTranslation(cues: List<SubtitleCue>, targetLanguage: String = "vi"): List<SubtitleCue>?
      fun saveTranslationToCache(cues: List<SubtitleCue>, targetLanguage: String = "vi")
  }
  ```

---

## 4. TÍCH HỢP MVI, VIEWMODEL VÀ GIAO DIỆN (UI/UX INTEGRATION)

### 4.1. Cập Nhật MVI Contract (`MediaPlayerContract.kt`)
- **Mở rộng `MediaPlayerUiState`:**
  ```kotlin
  val isGeneratingStt: Boolean = false,
  val sttStatusMessage: String? = null,
  val isTranslatingSubtitles: Boolean = false,
  val subtitleTranslationProgress: Float = 0f,
  val subtitleDisplayMode: SubtitleDisplayMode = SubtitleDisplayMode.VIETNAMESE_ONLY,
  val subtitleSyncOffsetMs: Long = 0L,
  val activeSubtitleCues: ImmutableList<SubtitleCue> = persistentListOf(),
  val showSttOptionsSheet: Boolean = false,
  val selectedSttEngine: SttEngineMode = SttEngineMode.AUTO,
  val selectedSttLanguage: String = "auto",
  val customSubtitleLabel: String? = null,
  ```
- **Mở rộng `MediaPlayerIntent`:**
  ```kotlin
  data class LoadCustomSubtitle(val uri: Uri) : MediaPlayerIntent
  data class ShowSttOptionsSheet(val show: Boolean) : MediaPlayerIntent
  data class SelectSttEngine(val engine: SttEngineMode) : MediaPlayerIntent
  data class SelectSttLanguage(val langCode: String) : MediaPlayerIntent
  data class StartSttGeneration(val autoTranslate: Boolean) : MediaPlayerIntent
  data object CancelSttGeneration : MediaPlayerIntent
  data object TranslateCurrentSubtitle : MediaPlayerIntent
  data class SetSubtitleDisplayMode(val mode: SubtitleDisplayMode) : MediaPlayerIntent
  data class AdjustSubtitleSyncOffset(val deltaMs: Long) : MediaPlayerIntent
  data object ResetSubtitleSyncOffset : MediaPlayerIntent
  ```
- **Mở rộng `MediaPlayerEffect`:**
  ```kotlin
  data object PickSubtitleFile : MediaPlayerEffect
  ```

### 4.2. Cập Nhật ViewModel (`MediaPlayerViewModel.kt`)
- Điều phối toàn bộ vòng đời của phụ đề:
  1. Khi nhận `PickSubtitleFile` $\to$ emit effect cho Activity mở file picker.
  2. Khi nhận `LoadCustomSubtitle(uri)` $\to$ đọc nội dung, parse ra cues, tự động kiểm tra cache dịch tiếng Việt, sinh tệp VTT và gọi `reloadActiveSubtitle()`.
  3. Khi nhận `StartSttGeneration` $\to$ bật trạng thái `isGeneratingStt`, kích hoạt coroutine trên `Dispatchers.IO` gọi `VideoSpeechToTextGenerator`, cập nhật tiến độ liên tục lên UI, dịch tự động nếu có yêu cầu, nạp phụ đề mới tạo vào danh sách track của video.
  4. Khi nhận `AdjustSubtitleSyncOffset(deltaMs)` $\to$ cập nhật `subtitleSyncOffsetMs`, tái tạo tệp WebVTT với offset mới và cập nhật tức thì vào ExoPlayer mà **không làm nhảy lại từ đầu video** (bảo lưu `currentPosition`).

### 4.3. Cập Nhật Màn Hình Giao Diện (`MediaPlayerScreen.kt` & `MediaPlayerRouteScreen.kt`)
- **Trong `MediaPlayerRouteScreen.kt`:**
  - Đăng ký:
    ```kotlin
    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.onIntent(MediaPlayerIntent.LoadCustomSubtitle(it)) }
    }
    ```
- **Trong `MediaPlayerScreen.kt` (Sheet Cài đặt phụ đề):**
  - **Thẻ 1: Nguồn phụ đề:**
    - Nút `[ 📁 Nạp tệp phụ đề (.srt / .vtt) ]`
    - Nút `[ 🎙️ Tạo phụ đề tự động bằng STT ]`
  - **Thẻ 2: Bản dịch tiếng Việt:**
    - Nút `[ 🌐 Dịch phụ đề sang Tiếng Việt ]` kèm thanh tiến trình phần trăm nếu đang dịch.
    - Bộ chọn chế độ hiển thị: `[ Chỉ Tiếng Việt ]` | `[ Song ngữ ]` | `[ Tiếng gốc ]`.
  - **Thẻ 3: Đồng bộ độ trễ (Sync Offset):**
    - Hàng nút bấm: `[-1s]` `[-250ms]` `[ +0.0s ]` `[+250ms]` `[+1s]` kèm nút `[Đặt lại]`.
  - **Sheet tùy chọn STT (SttOptionsSheet):**
    - Chọn ngôn ngữ âm thanh video: Tự động | Tiếng Trung | Tiếng Anh | Tiếng Nhật | Tiếng Hàn | Tiếng Việt.
    - Chọn công cụ: AI Cloud (Nhanh) | Ngoại tuyến (Sherpa-ONNX).
    - Công tắc: `[x] Tự động dịch sang tiếng Việt sau khi nhận dạng xong`.
    - Nút `[ Bắt đầu tạo phụ đề ]`.

---

## 5. DANH SÁCH TỆP TIN TẠO MỚI & SỬA ĐỔI (FILE MANIFEST)

| STT | Tệp tin | Thao tác | Mô tả trách nhiệm |
|---|---|---|---|
| 1 | `app/src/main/java/io/legado/app/help/media/subtitle/SubtitleModels.kt` | **Tạo mới** | Định nghĩa data class: `SubtitleCue`, `SubtitleDisplayMode`, `SttEngineMode`. |
| 2 | `app/src/main/java/io/legado/app/help/media/subtitle/VideoSubtitleParser.kt` | **Tạo mới** | Parser SRT/VTT, strip HTML, tính toán timestamp, xuất WebVTT chuẩn. |
| 3 | `app/src/main/java/io/legado/app/help/media/subtitle/VideoAudioExtractor.kt` | **Tạo mới** | Giải mã audio từ video file/URL ra PCM 16kHz mono (MediaExtractor + MediaCodec). |
| 4 | `app/src/main/java/io/legado/app/help/media/subtitle/VideoSpeechToTextGenerator.kt` | **Tạo mới** | Bộ tạo phụ đề STT bằng AI Router (Gemini/Whisper) và Sherpa-ONNX. |
| 5 | `app/src/main/java/io/legado/app/help/media/subtitle/VideoSubtitleTranslator.kt` | **Tạo mới** | Bộ dịch phụ đề theo lô, lưu cache SHA-256, tích hợp QuickTranslation/MlKit. |
| 6 | `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerContract.kt` | **Chỉnh sửa** | Bổ sung UiState, Intent, Effect cho phụ đề ngoài, STT, dịch và sync offset. |
| 7 | `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerViewModel.kt` | **Chỉnh sửa** | Xử lý logic nạp file, chạy dịch nền, STT, lưu cache và kích hoạt ExoPlayer. |
| 8 | `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerRouteScreen.kt` | **Chỉnh sửa** | Đăng ký `ActivityResultLauncher` mở file picker chọn SRT/VTT. |
| 9 | `app/src/main/java/io/legado/app/ui/media/player/MediaPlayerScreen.kt` | **Chỉnh sửa** | Thiết kế UI điều khiển phụ đề: Nạp file, Nút STT, Nút Dịch, Song ngữ, Sync Offset. |
| 10 | `app/src/main/java/io/legado/app/di/appModule.kt` | **Chỉnh sửa** | Đăng ký `VideoAudioExtractor`, `VideoSpeechToTextGenerator`, `VideoSubtitleTranslator`. |
| 11 | `app/src/test/java/io/legado/app/help/media/subtitle/VideoSubtitleParserTest.kt` | **Tạo mới** | Unit test parse SRT, WebVTT, xử lý bù trừ offset, xuất song ngữ. |
| 12 | `app/src/test/java/io/legado/app/help/media/subtitle/VideoAudioExtractorTest.kt` | **Tạo mới** | Unit test kiểm tra format âm thanh 16kHz mono và cấu trúc WAV header. |
| 13 | `app/src/test/java/io/legado/app/help/media/subtitle/VideoSubtitleTranslatorTest.kt` | **Tạo mới** | Unit test gom nhóm câu thoại, tách kết quả, kiểm tra cache SHA-256 hit/miss. |

---

## 6. KẾ HOẠCH TRIỂN KHAI THEO CÁC BƯỚC (STEP-BY-STEP IMPLEMENTATION)

- [x] **Bước 1: Nền tảng dữ liệu & Bóc tách phụ đề (`SubtitleModels.kt` & `VideoSubtitleParser.kt`)**
  - Định nghĩa `SubtitleCue`, `SubtitleDisplayMode`, `SttEngineMode`.
  - Triển khai `VideoSubtitleParser` với thuật toán bóc tách regex timestamp chuẩn xác cho cả SRT và WebVTT.
  - Viết hàm `toWebVttString` hỗ trợ xuất file WebVTT đơn ngữ và song ngữ kèm `offsetMs`.
- [x] **Bước 2: Bộ trích xuất âm thanh chuẩn 16kHz (`VideoAudioExtractor.kt`)**
  - Viết `VideoAudioExtractor` sử dụng `MediaExtractor` và `MediaCodec` giải mã audio sang 16kHz mono PCM.
  - Hỗ trợ xuất mảng `FloatArray` và xuất file `WAV` 16kHz chuẩn.
- [x] **Bước 3: Bộ nhận dạng giọng nói tạo phụ đề STT (`VideoSpeechToTextGenerator.kt`)**
  - Tích hợp AI Router: gửi file âm thanh trích xuất và nhận cấu trúc WebVTT có timestamp.
  - Tích hợp Sherpa-ONNX: nạp `OfflineRecognizer` và decode trực tiếp mảng float PCM 16kHz.
- [x] **Bước 4: Bộ dịch phụ đề tự động & Lưu đệm (`VideoSubtitleTranslator.kt`)**
  - Tích hợp `QuickTranslationGateway` (tiếng Trung) và `TranslateChapterUseCase` / `MlKitTranslationGateway` (đa ngôn ngữ).
  - Triển khai cơ chế phân lô (batching) 15-20 câu/lô kèm tiến trình % callback.
  - Lưu và đọc bộ đệm cache SHA-256.
- [x] **Bước 5: Đăng ký Dependency Injection (`di/appModule.kt`)**
  - Khai báo singleton cho `VideoAudioExtractor`, `VideoSpeechToTextGenerator`, `VideoSubtitleTranslator`.
  - Inject vào `MediaPlayerViewModel`.
- [x] **Bước 6: Nâng cấp MVI Contract & ViewModel (`MediaPlayerContract.kt` & `MediaPlayerViewModel.kt`)**
  - Bổ sung state, intents, effects.
  - Xử lý các luồng tương tác: nạp tệp, chạy STT, dịch, đổi chế độ hiển thị, tăng giảm độ lệch thời gian.
  - Tự động ghi file VTT tạm thời vào `cacheDir/subtitles/` và nạp vào ExoPlayer.
- [x] **Bước 7: Nâng cấp giao diện người dùng (`MediaPlayerRouteScreen.kt` & `MediaPlayerScreen.kt`)**
  - Thêm ActivityResultLauncher chọn tệp phụ đề.
  - Thiết kế các khối điều khiển phụ đề trực quan, hiện đại theo Material 3 Expressive trong Sheet cài đặt.
  - Thiết kế Sheet tùy chọn STT.
- [x] **Bước 8: Viết & Chạy Unit Tests Toàn Diện**
  - Viết `VideoSubtitleParserTest`, `VideoAudioExtractorTest`, `VideoSubtitleTranslatorTest`.
  - Chạy `.\gradlew.bat testAppDebugUnitTest --tests "io.legado.app.help.media.subtitle.*"` đảm bảo 100% tests pass.
- [x] **Bước 9: Đóng gói và Kiểm thử thực tế trên LDPlayer emulator-5554**
  - Biên dịch và cài đặt `app-app-x86_64-debug.apk`.
  - Khởi chạy MainActivity trên emulator-5554 kiểm tra tương thích runtime.

---

## 7. TIÊU CHÍ NGHIỆM THU (ACCEPTANCE CRITERIA)

1. **Khả năng đọc phụ đề rời:** Đọc chính xác 100% các tệp `.srt` và `.vtt` phổ biến trên mạng (bao gồm các tệp chứa thẻ font màu, in nghiêng, in đậm).
2. **Khả năng tạo phụ đề STT:** Nhận dạng được lời thoại từ video không có phụ đề, sinh danh sách câu thoại có mốc thời gian bắt đầu và kết thúc khớp với người nói trong video.
3. **Chất lượng dịch:** Phụ đề được dịch chuẩn ngữ cảnh tiếng Việt, không bị tràn bộ nhớ hay nghẽn mạng nhờ cơ chế batching 15-20 câu.
4. **Hiệu năng & Cache:** Lần thứ 2 mở lại video/phụ đề đã dịch hiển thị ngay lập tức trong $0$ms.
5. **Hiển thị Song ngữ:** Dòng tiếng gốc và dòng tiếng Việt hiển thị rõ ràng, tách bạch, không bị chồng đè chữ.
6. **Độ nhạy Sync Offset:** Thay đổi độ trễ $\pm 500$ms có tác dụng ngay lập tức mà không làm dừng hoặc khởi động lại luồng phát video.
7. **Tương thích PiP:** Phụ đề vẫn hiển thị chính xác khi thu nhỏ ra ngoài màn hình chính Android.
