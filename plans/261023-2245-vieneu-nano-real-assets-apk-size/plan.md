# Plan: VieNeu TTS v3 Nano Real Asset Packaging, APK Size Expansion, 0.0 MiB Purge & Device Extraction

Created: 2026-10-23T22:45:00+07:00  
Status: 🟡 Planned & Ready for User Review (`/trinity-plan`)  
Milestone: P127  
Architect: Trinity Master Agent  

---

## 1. Bối Cảnh & Phân Tích Nguyên Nhân Gốc Rễ (Root Cause Analysis)

Người dùng phản ánh:
> *"mô hình nano vẫn báo 0 MiB, đồng thời apk gần như không thay đổi kích cỡ"*

Qua rà soát chuyên sâu hệ thống mã nguồn, quy trình build Gradle và dữ liệu thực tế trên thiết bị LDPlayer (`emulator-5554`), chúng tôi đã xác định chính xác **4 nguyên nhân gốc rễ**:

1. **Nguyên nhân 1 - AAPT bỏ qua thư mục `tts_models` trong build (`app/build.gradle.kts`)**:
   Tại dòng 231-233 của `app/build.gradle.kts`:
   ```kotlin
   ignoreAssetsPattern =
       "!.svn:!.git:!.ds_store:!*.scc:.*:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~:tts_models"
   ```
   Quy tắc `:tts_models` chỉ thị cho trình đóng gói tài nguyên AAPT của Android **loại bỏ hoàn toàn bất kỳ thư mục nào có tên `tts_models`** ra khỏi APK! Do đó, kể cả khi có file trong assets, APK cũng không bao giờ chứa mô hình TTS.

2. **Nguyên nhân 2 - Chưa từng tải & đặt bộ tệp ONNX thật vào mã nguồn project**:
   Trước đây, thư mục `app/src/main/assets/tts_models/vieneu_nano/` chưa hề tồn tại trong kho lưu trữ mã nguồn. Quá trình khởi tạo trước chỉ ghi một file cấu hình giả lập 41 bytes (`config.json`) trực tiếp vào bộ nhớ của ứng dụng tại runtime. Vì không có tệp nhúng trong source assets, kích thước APK khi biên dịch không hề tăng lên.

3. **Nguyên nhân 3 - Cơ chế hiển thị và lưu `sizeBytes` bị kẹt ở 41 bytes (`0.0 MiB`)**:
   - Trong `LocalTtsModelRegistry.kt`, hàm `ensureBundledVieNeuNano()` ghi `sizeBytes` của thư mục lúc chỉ có `config.json` (41 bytes) vào manifest `tts-model.json`.
   - Khi đọc mô hình, `read(directory)` đọc `"sizeBytes": 41`. Phép tính `41 / 1024f / 1024f` trong `formatTtsSize()` cho ra `0.000039 MiB`, làm tròn hiển thị thành chuỗi **`0.0 MiB`**.
   - Hơn nữa, điều kiện kiểm tra `if (File(target, MANIFEST_FILE).isFile && VIENEU_NANO_REQUIRED_FILES.all { File(target, it).isFile }) return` với `VIENEU_NANO_REQUIRED_FILES = setOf("config.json")` khiến hệ thống coi thư mục 41-byte cũ là "đã hợp lệ", bỏ qua hoàn toàn việc cập nhật.

4. **Nguyên nhân 4 - Lệch tên tệp trong động cơ `VieNeuNanoOnnxEngine.kt`**:
   Engine ONNX hiện tại đang tìm các tên file cũ như `model.onnx`, `flow.onnx`, `model_nano.onnx`. Trong khi đó, bộ trọng số thực tế của VieNeu TTS v3 Nano trên Hugging Face (`pnnbao-ump/VieNeu-TTS-v3-Nano`) gồm các đồ thị chuyên biệt:
   - `vector_estimator.onnx` (155 MB - Vector field flow-matching)
   - `codec_decoder.onnx` (99.3 MB - Neural acoustic decoder 24 kHz)
   - `text_encoder.onnx` (26.5 MB - Grapheme/Phoneme text encoder)
   - `duration_predictor.onnx` (728 KB - Predictor)
   - `speaker_encoder.onnx` (28.3 MB - Phục vụ trực tiếp tính năng Clone giọng)
   - `reference_encoder.onnx` (10.8 MB - Phục vụ tính năng Clone giọng)
   - `constants.npz` (53.4 KB) & `config.json` (2.9 KB).

---

## 2. Giải Pháp Toàn Diện

1. **Gỡ bỏ `:tts_models` khỏi `ignoreAssetsPattern`** trong `app/build.gradle.kts`, cấu hình `noCompress += listOf("onnx", "qtdict", "npz")` để nhúng nguyên vẹn không nén các tệp lớn, tối ưu hóa zero-copy mmap.
2. **Tải và đóng gói trọn bộ 8 tệp mô hình ONNX thật từ Hugging Face** vào thư mục `app/src/main/assets/tts_models/vieneu_nano/` (Tổng dung lượng ~320.8 MB).
3. **Cập nhật `LocalTtsModelRegistry.kt`**:
   - `VIENEU_NANO_REQUIRED_FILES` yêu cầu đầy đủ các tệp ONNX thật.
   - Thêm bộ kiểm tra toàn vẹn dung lượng: nếu thư mục trên máy người dùng có kích thước `< 200_000_000L` (tức bản lỗi 41 bytes cũ), tự động thanh trừng sạch sẽ và trích xuất lại toàn bộ từ APK assets sang `filesDir`.
   - Manifest `tts-model.json` luôn ghi nhận kích thước thật `~320.8 MB` (hoặc `281.7 MB` nếu chỉ tính bộ tổng hợp), chấm dứt vĩnh viễn hiển thị `0.0 MiB`.
4. **Cập nhật `VieNeuNanoOnnxEngine.kt`**: Trỏ chính xác vào `vector_estimator.onnx`, `codec_decoder.onnx`, `text_encoder.onnx`, `speaker_encoder.onnx`.
5. **Biên dịch lại APK**, xác minh kích thước APK tăng thực tế tương ứng (~320 MB), cài đặt lên LDPlayer `emulator-5554`, chụp ảnh giao diện và kiểm thử âm thanh.

---

## 3. Lộ Trình 6 Phases Thực Hiện Chi Tiết

| Phase | Tên Phase | Trọng Tâm Kỹ Thuật | Files Tác Động |
|---|---|---|---|
| **01** | **Khắc phục Cấu Hình Gradle Asset Packaging** | Xóa bỏ `:tts_models` khỏi `ignoreAssetsPattern`, thêm `npz` vào `noCompress` | `app/build.gradle.kts` |
| **02** | **Tải & Đóng Gói Bộ Trọng Số Thật VieNeu Nano** | Tải trọn bộ 8 file ONNX thật (~320 MB) từ Hugging Face vào `app/src/main/assets/tts_models/vieneu_nano/` | `app/src/main/assets/tts_models/vieneu_nano/*` |
| **03** | **Khắc Phục 0.0 MiB & Bộ Trích Xuất Auto-Purge** | Tự động phát hiện & xóa thư mục dummy 41B cũ, trích xuất streaming từ assets, cập nhật sizeBytes thực tế | `LocalTtsModelRegistry.kt` |
| **04** | **Cập Nhật VieNeuNanoOnnxEngine & Voice Cloning** | Nạp đúng `vector_estimator.onnx`, `codec_decoder.onnx`, `text_encoder.onnx`, `speaker_encoder.onnx` | `VieNeuNanoOnnxEngine.kt` |
| **05** | **Biên Dịch APK & Kiểm Thử Trên LDPlayer** | Đo lường kích thước APK tăng thực tế (~320MB), cài đặt lên emulator-5554, xác minh hiển thị `~320.8 MiB` | Gradle Build, ADB, LDPlayer |
| **06** | **Báo Cáo Tiến Độ & Hoàn Tất Milestone** | Xuất báo cáo, chụp ảnh minh chứng UI không còn `0.0 MiB`, cập nhật `project_progress.json` | `project_progress.json`, Telegram Report |

---

## 4. Quyết Định Cần User Duyệt

1. **Bộ tệp đóng gói vào APK**:
   - **Phương án A (Khuyến nghị - Đầy đủ cả Synthesis + Voice Cloning)**: Đóng gói cả 8 tệp (~320.8 MB: `vector_estimator`, `codec_decoder`, `text_encoder`, `duration_predictor`, `speaker_encoder`, `reference_encoder`, `constants.npz`, `config.json`).
     - *Ưu điểm*: Chức năng tạo giọng / clone giọng hoạt động offline ngay lập tức, không cần tải thêm bất kỳ file nào từ internet.
     - *Kích thước APK tăng*: ~320 MB.
   - **Phương án B (Chỉ đóng gói bộ đọc Text-to-Speech cốt lõi)**: Đóng gói 6 tệp cốt lõi (~281.7 MB), tệp speaker encoder cho clone giọng sẽ tải theo nhu cầu.
     - *Ưu điểm*: APK nhẹ hơn khoảng 39 MB.
     - *Nhược điểm*: Khi người dùng bấm tạo giọng clone mới, máy cần kết nối mạng để tải 2 file encoder.

*Trinity Agent đề xuất thực hiện theo **Phương án A** để đạt tính nhất quán hoàn chỉnh Out-Of-The-Box 100% không phụ thuộc internet.*
