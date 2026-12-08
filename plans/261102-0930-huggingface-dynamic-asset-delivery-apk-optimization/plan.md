# Kế Hoạch: Tối Ưu Kích Thước APK & Dynamic Asset Delivery Từ Hugging Face Hub (Milestone P157)
*Kiến Trúc Micro-Kernel Chuẩn Vbook: Nạp On-Demand Dữ Liệu Nặng (ASR, VieNeu TTS, QuickTranslator, OCR), Đưa APK Từ 931 MB Xuống < 50 MB*

---

## 1. Bối Cảnh & Động Lực (Từ Nghiên Cứu Nhị Phân Vbook vs Legado-MD3)

### 1.1. Hiện trạng đo đạc thực tế dung lượng APK
- Bản build hiện tại: `app-app-arm64-v8a-debug.apk` có dung lượng lên tới **931.69 MB**.
- Qua phân tích trực tiếp cấu trúc nhị phân của tệp APK và thư mục `app/src/main/assets`:
  - **Tổng dung lượng `assets/`**: **699.54 MB** (chiếm hơn 75% kích thước APK chưa nén):
    1. `offline/asr/sensevoice-small-q8.gguf`: **242.43 MB** (Mô hình nhận dạng giọng nói ASR).
    2. `tts_models/vieneu_nano/`: **371.02 MB** (Các model ONNX & từ điển âm vị G2P của VieNeu TTS: `vector_estimator.onnx` 148MB, `codec_decoder.onnx` 95MB, `sea_g2p.bin` 60MB, `speaker_encoder.onnx` 27MB, `text_encoder.onnx` 25MB, `reference_encoder.onnx` 10MB, `voices_v3_nano.json` 5MB).
    3. `offline/qt2025/` & `offline/qt2020/`: **~98.78 MB** (Từ điển QuickTranslator: `qt2025-terms.qtdict` 39.2MB, `qt2020-terms.qtdict` 32.5MB, `VietPhrase.txt` 27MB).
    4. `offline/ocr/`: **~10 MB** (`ppocr-default.zip` 6.3MB, `ppocr-korean.zip` 3.7MB).
    5. `espeak-ng-data`: **17.16 MB**.
  - **Cấu hình `app/build.gradle.kts`**:
    `noCompress += listOf("onnx", "qtdict", "npz")` khiến các tệp ONNX và QTDict bị lưu trữ trực tiếp dưới dạng raw uncompressed trong APK, làm phình to file cài đặt một cách cực đoan.

### 1.2. Bài học kiến trúc từ Vbook
- So sánh với Vbook:
  - `vBook_1.0.9-arm64-v8a.apk`: chỉ **21.34 MB**.
  - `vBook_1.1.5.apk`: chỉ **44.55 MB**.
- **Bí quyết của Vbook**: Áp dụng triệt để kiến trúc **Micro-Kernel**:
  - Không bao giờ đóng gói các mô hình AI weights nặng hoặc từ điển khổng lồ vào bên trong APK.
  - Toàn bộ models ASR, TTS, OCR, Dictionaries được lưu trữ trên kho lưu trữ đám mây (Cloud Asset Hub).
  - Ứng dụng chỉ tải về đúng gói tài nguyên người dùng cần khi kích hoạt tính năng đó (On-Demand Loading), có hỗ trợ resume download, xác thực checksum SHA-256 và giải nén vào thư mục `context.filesDir`.

### 1.3. Lợi thế từ hệ thống lưu trữ Hugging Face Dataset có sẵn của người dùng
- Người dùng đã có sẵn hệ thống lưu trữ Dataset trên **Hugging Face Hub**.
- Hugging Face Datasets cung cấp hạ tầng phân phối dữ liệu lý tưởng:
  - Băng thông cao, mạng lưới CDN phân tán toàn cầu.
  - Hỗ trợ tải trực tiếp qua HTTP REST endpoint: `https://huggingface.co/datasets/{owner}/{repo}/resolve/main/{filepath}`.
  - Hỗ trợ HTTP header `Range: bytes=X-` phục vụ tải ngắt quãng (resumable chunked streaming).
  - Hỗ trợ cả kho công khai (public) lẫn kho riêng tư (private) thông qua HTTP Bearer Token (`hf_...`).
  - Hỗ trợ Git LFS và SHA-256 checksum kiểm tra tính toàn vẹn tuyệt đối.

---

## 2. Mục Tiêu Kỹ Thuật Của Milestone P157

1. **Giảm kích thước APK từ 931.69 MB xuống dưới 35 - 50 MB**:
   - Loại bỏ toàn bộ các tệp AI model weights (`.gguf`, `.onnx`, `sea_g2p.bin`) và bộ từ điển lớn (`.qtdict`, `VietPhrase.txt`) ra khỏi tệp APK cài đặt gốc.
2. **Xây dựng Hệ thống Dynamic Asset Delivery Tích Hợp Hugging Face Hub**:
   - Đặc tả chuẩn `huggingface_manifest.json`: Quản lý danh mục gói tài nguyên, phiên bản, URL, dung lượng nén/giải nén, SHA-256 checksum.
   - Trình tải đa luồng có Resume (Resumable Streaming Downloader): Dùng OkHttp với `Range` header, theo dõi tốc độ tải, % tiến trình và thời gian dự kiến (ETA) qua Kotlin Coroutines Flow.
   - Giải nén an toàn & Tráo đổi nguyên tử (Safe Atomic Extractor): Kiểm tra SHA-256 trước/sau khi tải, chống lỗ hổng Zip-Slip, giải nén vào thư mục staging trước khi kích hoạt.
   - Kiểm tra bộ nhớ trống (Storage Pre-flight Check): Ngăn ngừa lỗi tràn bộ nhớ thiết bị (`ENOSPC`).
3. **Bộ Điều Hướng Nạp Động Không Gián Đoạn (Seamless Dynamic Asset Resolver)**:
   - Các Gateway/Repository (`OfflineSubtitleModelManager`, `LocalTtsModelRegistry`, `QuickTranslationRepository`, `MangaOcrRepository`) tra cứu tài nguyên theo thứ tự ưu tiên:
     1. `context.filesDir/external_assets/{module}/` (Thư mục tài nguyên nạp động mới).
     2. Thư mục cục bộ cũ (`filesDir/offline_subtitle_models/`, `filesDir/local_tts_models/`, `filesDir/quick_dict_packs/`) $\rightarrow$ Giữ nguyên dữ liệu cho người dùng đã cài trước đây, không bắt tải lại.
     3. `context.assets` (Dự phòng nếu chạy trên bản dev/debug có sẵn asset).
4. **Trải Nghiệm Người Dùng On-Demand 1-Click (1-Click UI Prompt)**:
   - Khi người dùng bật một tính năng chưa có tài nguyên (ví dụ bật giọng đọc VieNeu Nano, bấm mic nhập liệu giọng nói, quét OCR truyện tranh tiếng Hàn), tự động xuất hiện BottomSheet thân thiện:
     *"Tính năng này cần gói tài nguyên [Tên gói] (~X MB) từ Hugging Face Hub để hoạt động. Bắt đầu tải ngay?"*
   - Tải nền, hiển thị tiến trình mượt mà, sau khi tải xong lập tức khởi chạy tính năng không cần khởi động lại app.
5. **Trung Tâm Quản Lý Tài Nguyên Hugging Face (Asset Management Hub)**:
   - Một màn hình Compose trong Cài Đặt cho phép người dùng:
     - Xem danh sách toàn bộ các gói, trạng thái (Đã tải / Chưa tải / Có cập nhật).
     - Tải về hoặc Xóa từng gói để giải phóng bộ nhớ máy.
     - Cấu hình tùy chỉnh URL Hugging Face Dataset Repo và Token (cho phép dùng repo cá nhân của user).
6. **Công Cụ Tự Động Đóng Gói & Đồng Bộ Hugging Face (Tooling Script)**:
   - Cung cấp script tự động nén các thư mục asset hiện tại thành các file `.zip`, sinh `huggingface_manifest.json` kèm mã băm SHA-256 chuẩn xác, sẵn sàng đẩy lên Hugging Face Dataset của người dùng.

---

## 3. Kiến Trúc Chi Tiết Hệ Thống

```
+-----------------------------------------------------------------------------------+
|                           HUGGING FACE HUB DATASET                                |
|   https://huggingface.co/datasets/{owner}/{repo}/resolve/main/                    |
|   ├── huggingface_manifest.json (Metadata, versions, sizes, SHA-256 hashes)      |
|   ├── asr/sensevoice-small-q8.zip (~190 MB compressed)                           |
|   ├── tts/vieneu_nano.zip (~315 MB compressed)                                    |
|   ├── dict/qt2025_pack.zip (~45 MB compressed)                                    |
|   ├── ocr/ppocr-default.zip (6.3 MB)                                              |
|   └── ocr/ppocr-korean.zip (3.7 MB)                                               |
+----------------------------------------+------------------------------------------+
                                         | HTTP / HTTPS (Range: bytes=X-)
                                         v
+-----------------------------------------------------------------------------------+
|                        LEGADO-MD3 MICRO-KERNEL RUNTIME                            |
|                                                                                   |
|  [HuggingFaceAssetManagerScreen] <---> [HuggingFaceAssetViewModel]                |
|  [AssetDownloadPromptSheet] (1-Click on Demand Dialog)                            |
|                                                                                   |
|  +-----------------------------------------------------------------------------+  |
|  |                 AssetDeliveryGateway / AssetDeliveryRepository              |  |
|  |  - fetchManifest(): StateFlow<AssetManifest>                                |  |
|  |  - downloadPackage(id): Flow<DownloadProgress> (bytes, speed, ETA)           |  |
|  |  - verifyChecksum(file, sha256): Boolean                                    |  |
|  |  - extractPackage(zipFile, targetDir): Boolean (ZipSlip protected)          |  |
|  |  - deletePackage(id): Boolean                                               |  |
|  +-----------------------------------------------------------------------------+  |
|                                         |                                         |
|                                         v                                         |
|  +-----------------------------------------------------------------------------+  |
|  |                           ExternalAssetResolver                             |  |
|  |  - resolveAsrModel()      ---> filesDir/external_assets/asr/                |  |
|  |  - resolveTtsModelDir()   ---> filesDir/external_assets/tts_models/         |  |
|  |  - resolveQtDictDir()     ---> filesDir/external_assets/qt_dicts/           |  |
|  |  - resolveOcrModelDir()   ---> filesDir/external_assets/ocr/                |  |
|  +-----------------------------------------------------------------------------+  |
|          |                         |                        |                     |
|          v                         v                        v                     v
| [OfflineSubtitleModelMgr]  [LocalTtsModelRegistry]  [QuickTranslationRepo]  [MangaOcrRepo]
+-----------------------------------------------------------------------------------+
```

---

## 4. Kế Hoạch Triển Khai Chi Tiết (5 Phase Tuân Thủ Trinity Protocol)

### Phase P157-01: Kiến Trúc Schema Manifest, Hugging Face Hub Config & Script Đóng Gói Dataset
- **Mục tiêu**: Thiết kế schema manifest, mở rộng cấu hình lưu trữ trong app và tạo script nén/sinh manifest cho Hugging Face.
- **Nhiệm vụ cụ thể**:
  1. Xây dựng Data Models (`io.legado.app.domain.model.asset.*`):
     - `AssetPackage`: `id`, `name`, `category` (`ASR`, `TTS`, `TRANSLATION_DICT`, `OCR`), `version`, `compressedSizeBytes`, `uncompressedSizeBytes`, `sha256`, `downloadRelativeUrl`, `extractRelativePath`, `isArchive`.
     - `AssetManifest`: `version`, `updatedAt`, `packages: List<AssetPackage>`.
     - `AssetPackageStatus`: `NOT_DOWNLOADED`, `DOWNLOADING(percent, speed)`, `EXTRACTING`, `INSTALLED`, `UPDATE_AVAILABLE`, `ERROR(message)`.
  2. Bổ sung Preference Keys (`PreferKey.kt`):
     - `hf_dataset_repo`: URL repo Hugging Face (mặc định cho phép người dùng nhập `username/repo`).
     - `hf_dataset_token`: Token Hugging Face cá nhân nếu kho ở chế độ Private.
     - `hf_auto_download_on_wifi`: Tùy chọn chỉ tự động tải khi có Wi-Fi.
  3. Viết Python packaging script (`tools/package_huggingface_dataset.py`):
     - Quét các thư mục nặng trong `app/src/main/assets/`.
     - Nén thành các file zip tối ưu (Deflate level 9).
     - Tự động tính hash SHA-256 từng file.
     - Sinh tệp `huggingface_manifest.json` chuẩn chỉnh.

### Phase P157-02: Bộ Máy Tải Resumable & Giải Nén An Toàn (Downloader & Safe Extractor)
- **Mục tiêu**: Xây dựng engine tải dữ liệu streaming từ Hugging Face có khả năng tiếp tục khi mất mạng, xác thực mã băm và giải nén bảo mật.
- **Nhiệm vụ cụ thể**:
  1. Xây dựng `HuggingFaceClient.kt`:
     - Xây dựng HTTP request tới endpoint `resolve/main/` của Hugging Face.
     - Thêm header `Authorization: Bearer <token>` nếu có token.
     - Thêm header `Range: bytes={currentBytes}-` nếu tệp tạm đã tồn tại một phần.
     - Tải `huggingface_manifest.json` qua `raw/main/` với ETag caching.
  2. Xây dựng `AssetDownloadService.kt` / `AssetDownloadWorker.kt`:
     - Quản lý tải nền sử dụng OkHttp streaming qua Kotlin `Flow<DownloadProgress>`.
     - Lưu trữ tệp tải về trong thư mục tạm `context.cacheDir/asset_downloads/{id}.tmp`.
     - Tính toán tốc độ tải (KB/s, MB/s) và % tiến trình thực tế.
     - Hỗ trợ hủy / tạm dừng / tiếp tục tải mượt mà.
  3. Xây dựng `SafeAssetExtractor.kt`:
     - Kiểm tra SHA-256 của file tải về so với manifest trước khi giải nén.
     - Kiểm tra dung lượng đĩa trống (`context.filesDir.usableSpace`) tối thiểu phải gấp 1.5 lần dung lượng giải nén.
     - Giải nén zip an toàn: Kiểm tra đường dẫn canonical của từng entry chống tấn công Path Traversal / Zip-Slip (`entryFile.canonicalPath.startsWith(targetDir.canonicalPath)`).
     - Cơ chế Atomic Swap: Giải nén vào `.staging_{id}`, sau khi thành công 100% mới đổi tên sang đích cuối cùng (`external_assets/{targetDir}`).

### Phase P157-03: Tách Assets Khỏi APK Build & Hệ Thống Định Tuyến Tài Nguyên Động (Asset Path Resolvers)
- **Mục tiêu**: Giảm kích thước file APK và cập nhật các lớp xử lý nghiệp vụ để nhận diện tài nguyên ngoại trú.
- **Nhiệm vụ cụ thể**:
  1. Cập nhật `app/build.gradle.kts`:
     - Loại bỏ việc đóng gói các thư mục nặng (`assets/offline/asr/`, `assets/tts_models/vieneu_nano/`, `assets/offline/qt2025/`, `assets/offline/qt2020/`) vào APK build.
     - Tinh chỉnh `androidResources.noCompress` để loại bỏ các rule thừa thãi.
     - Đảm bảo APK chỉ giữ lại các asset cần thiết cho giao diện và hệ thống cốt lõi (~35 MB).
  2. Xây dựng `ExternalAssetResolver.kt`:
     - Lớp trung tâm định tuyến vị trí file cho toàn bộ app:
       - `resolveAsrSenseVoice()`: Tìm file GGUF trong `external_assets/asr/` -> `offline_subtitle_models/asr/` -> assets.
       - `resolveSileroVad()`: Tìm file VAD.
       - `resolveVieNeuNanoDir()`: Tìm thư mục model VieNeu trong `external_assets/tts_models/vieneu_nano/` -> `local_tts_models/` -> assets.
       - `resolveQtDictionaryFile(packId)`: Tìm file `.qtdict` trong `external_assets/qt_dicts/` -> `quick_dict_packs/` -> assets.
       - `resolveOcrDir(script)`: Tìm thư mục OCR models.
  3. Cập nhật các Gateway & Repository hiện tại:
     - `OfflineSubtitleModelManager.kt`: Chuyển sang dùng `ExternalAssetResolver`. Bỏ hàm tự copy asset nội bộ nếu file đã có ở thư mục nạp động.
     - `LocalTtsModelRegistry.kt`: `ensureBundledVieNeuNano()` kiểm tra `ExternalAssetResolver.resolveVieNeuNanoDir()`. Nếu chưa có, đánh dấu model ở trạng thái `REQUIRES_DOWNLOAD` thay vì fail im lặng.
     - `QuickTranslationRepository.kt`: Nạp file `.qtdict` thông qua `MappedTermLookup.openFileOrNull()` từ thư mục nạp động ngoài.
     - `MangaOcrRepository.kt`: Lấy model OCR từ resolver ngoài.

### Phase P157-04: Giao Diện Quản Lý Tài Nguyên Hugging Face & BottomSheet Nạp On-Demand 1-Click
- **Mục tiêu**: Cung cấp giao diện trực quan cho người dùng quản lý và tải tài nguyên tiện lợi.
- **Nhiệm vụ cụ thể**:
  1. Xây dựng màn hình Trung Tâm Tài Nguyên Hugging Face (`HuggingFaceAssetManagerScreen.kt` + `ViewModel` + `Contract`):
     - MVI/UDF architecture tuân thủ quy chuẩn Compose của Legado-MD3.
     - Hiển thị danh mục theo từng nhóm:
       - 🎙️ Nhận Dạng Giọng Nói (SenseVoice Q8 - ~190 MB).
       - 🗣️ Giọng Đọc AI VieNeu Nano (25 giọng - ~315 MB).
       - 📖 Từ Điển QuickTranslator 2025 (~45 MB).
       - 🔍 Bộ Nhận Diện Chữ Truyện Tranh (PaddleOCR - 10 MB).
     - Nút Tải về, Hủy, Xóa để giải phóng bộ nhớ.
     - Ô cấu hình Repo Hugging Face và Access Token.
     - Nút "Kiểm tra phiên bản mới" / "Tải lại manifest".
  2. Xây dựng `AssetDownloadPromptSheet.kt` (On-Demand 1-Click Dialog):
     - Tự động kích hoạt khi người dùng bấm vào một tính năng chưa có model:
       - Bật đọc truyện bằng giọng VieNeu Nano $\rightarrow$ Hiện thông báo giải thích ngắn gọn, nút [Tải Ngay (315 MB)] và thanh tiến trình.
       - Bấm nút Mic nhập giọng nói $\rightarrow$ Hiện thông báo tải gói SenseVoice Q8 (190 MB).
       - Quét OCR tiếng Hàn $\rightarrow$ Hiện thông báo tải gói OCR tiếng Hàn (3.7 MB).
     - Cho phép tiếp tục sử dụng app bình thường trong khi tải nền.

### Phase P157-05: Unit Tests, Build APK Siêu Nhẹ (< 50MB) & Kiểm Thử Tải Thực Tế
- **Mục tiêu**: Xác minh toàn diện tính đúng đắn của engine tải, kiểm tra mã băm, giải nén an toàn và đo lường kích thước APK sau tối ưu.
- **Nhiệm vụ cụ thể**:
  1. Viết Unit Tests:
     - `HuggingFaceManifestTest.kt`: Kiểm tra parse manifest JSON, xử lý fallback khi mất mạng hoặc manifest lỗi cú pháp.
     - `HuggingFaceUrlResolverTest.kt`: Kiểm tra phân giải URL chính xác từ repo Hugging Face (`resolve/main/` vs `raw/main/`).
     - `SafeAssetExtractorTest.kt`: Kiểm tra thuật toán SHA-256 verification và cơ chế chống Zip-Slip path traversal.
     - `ExternalAssetResolverTest.kt`: Kiểm tra chuỗi ưu tiên đường dẫn nạp động và khả năng tương thích ngược.
  2. Biên dịch APK mới:
     - Chạy `.\gradlew.bat :app:compileAppDebugKotlin`.
     - Chạy đóng gói APK: `.\gradlew.bat assembleAppDebug`.
     - Đo lường kích thước tệp APK mới: Mục tiêu giảm từ **931.69 MB** xuống **< 50 MB**.
  3. Kiểm thử thực tế:
     - Cài đặt APK siêu nhẹ lên thiết bị thật / máy ảo.
     - Kiểm thử tải gói từ Hugging Face Hub, kiểm tra thanh tiến trình, giải nén và kích hoạt tính năng đọc giọng AI và nhận dạng giọng nói.

---

## 5. Bảng So Sánh Kích Thước Trước & Sau Khi Tối Ưu

| Thành phần | Trước tối ưu (Bundled APK) | Sau tối ưu (Micro-Kernel APK) | Lưu trữ sau khi tải |
| :--- | :--- | :--- | :--- |
| **SenseVoice ASR GGUF** | 242.43 MB (nhúng trong APK) | **0 MB** (tải on-demand từ HF) | `external_assets/asr/` |
| **VieNeu Nano TTS ONNX** | 371.02 MB (nhúng trong APK) | **0 MB** (tải on-demand từ HF) | `external_assets/tts_models/` |
| **Từ Điển QuickTranslator** | 98.78 MB (nhúng trong APK) | **0 MB** (tải on-demand từ HF) | `external_assets/qt_dicts/` |
| **PaddleOCR MNN Models** | 10.47 MB (nhúng trong APK) | **0 MB** (tải on-demand từ HF) | `external_assets/ocr/` |
| **Core App + DEX + Native Libs** | ~208 MB (chưa nén) | **~35 - 45 MB** (APK nén chuẩn) | Bộ nhớ cài đặt app |
| **TỔNG KÍCH THƯỚC FILE APK** | **931.69 MB** ❌ | **~35 - 45 MB** ✅ | Tiết kiệm **~95%** dung lượng tải ban đầu! |

---

## 6. Cam Kết & Giới Hạn Nghiêm Ngặt (Trinity Protocol)

- **⛔ BLOCKER**: Tuân thủ tuyệt đối quy định Phase 1: **KHÔNG viết code implementation cho đến khi user duyệt plan**.
- **Tính Tương Thích Ngược 100%**: Thiết bị đã có sẵn các model từ phiên bản trước sẽ tiếp tục hoạt động trơn tru mà không yêu cầu tải lại.
- **Hoạt Động Offline Hoàn Toàn**: Sau khi tải gói tài nguyên thành công, toàn bộ các tính năng TTS, ASR, OCR, QuickTranslator hoạt động 100% ngoại tuyến không phụ thuộc Internet.
