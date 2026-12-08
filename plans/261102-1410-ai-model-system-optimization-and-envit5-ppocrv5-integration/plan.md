# Kế Hoạch: Tối Ưu Hóa & Hợp Nhất Hệ Thống AI Toàn Diện Cho Drducbook (Milestone P158)
*Kích Hoạt Hy-MT2 1.8B GGUF Sẵn Có, Bổ Sung VieNeu V3 Turbo & MNN Voice Cloning, Đại Tu Ngữ Pháp Quick Translator (Chuẩn Vbook 15.719 Luật), Tích Hợp EnViT5 ONNX INT8 & PP-OCRv5 FP16 MNN*

---

## 1. Bối Cảnh & Phân Tích Hiện Trạng Codebase

### 1.1. Local AI: Mô hình Hy-MT2 1.8B GGUF
- **Tệp GGUF ĐÃ CÓ SẴN trên Hugging Face Hub (`Drduc/Legadofork`)**:
  - `models/local-ai/hy-mt2/Hy-MT2-1.8B-1.25bit-v2.gguf` (`461,860,800` bytes, SHA-256: `13a33fc4f72d5c92c439a65fd343696de4ccd0485bca84de2712bc0d8cc4e773`).
- **Engine Native C++**:
  - `liblegado_local_ai.so` (llama.cpp) đã tích hợp sẵn trong APK.
  - `LocalAiTranslationRepository.kt` đã có cơ chế tự động quét nạp `.gguf` tại `asset_delivery/local_ai/`.
- **Vấn đề cần giải quyết**:
  - Chưa được khai báo trong `huggingface_manifest.json` và giao diện Cài đặt tải on-demand, khiến người dùng chưa thể 1-click tải về sử dụng.

### 1.2. Phân Hệ TTS: Thiếu VieNeu V3 Turbo & MNN Voice Cloning
- **Tài nguyên có sẵn trong workspace**:
  - Thư mục `tools/Vbook/vieneu-v3-turbo/`:
    - `vieneu-v3-turbo.gguf` (`187,917,664` bytes ~ `179.2 MB`)
    - `config.json` + `voices/` (19 thư mục giọng đọc chuẩn Vbook).
  - Thư mục `tools/Vbook/vieneu-clone/`:
    - `codec_encoder.mnn` (`14.29 MB`)
    - `reference_encoder.mnn` (`2.88 MB`)
    - `speaker_encoder.mnn` (`7.88 MB`)
    - `config.json` + `latent.txt`.
- **Vấn đề trong Codebase**:
  - `VieNeuVoiceCloner.kt` hiện tại đang cố nạp `speaker_encoder.onnx` (thiếu file) thay vì sử dụng bộ 3 model **MNN Voice Cloner** siêu nhẹ (`speaker_encoder.mnn` 7.88 MB).
  - Chưa có gói `vieneu_v3_turbo.zip` và `vieneu_cloner_mnn.zip` trên Hugging Face dataset.

### 1.3. Quick Translator (QT): Phân Tích Lỗi Ngữ Pháp & Đối Chiếu Với Vbook
- **Nguyên nhân gốc rễ gây lỗi ngữ pháp trong Drducbook**:
  1. **Bỏ sót Luật Mẫu (Template Grammar)**: Trong `QuickTranslationRepository.kt` (dòng 5821), khi `qt2025Runtime != null`, lệnh `if (qt2025Runtime == null)` đã **bỏ qua hoàn toàn việc nạp `QT2020_TEMPLATE_ASSET`**.
  2. **Tập luật quá nhỏ**: Gói `qt2025_pack.zip` hiện tại chỉ chứa `LuatNhan.txt` với **286 dòng**, trong khi Vbook sở hữu `LuatNhan.dic` với **15.719 luật cấu trúc câu**!
  3. **Lạm dụng "của" và thiếu cơ chế Đảo Ngữ Cụm Danh Từ (Noun Phrase Inversion)**:
     - Tiếng Trung luôn đặt định ngữ trước trung tâm ngữ: `[Định ngữ / Tính từ / Mệnh đề] + 的/之 + [Danh từ trung tâm]`.
     - Drducbook dịch tuần tự từ trái sang phải: `[Định ngữ] + "của" + [Danh từ]`.
     - Ví dụ lỗi điển hình:
       - `冷冽的目光` $\rightarrow$ dịch lỗi thành *"lạnh lẽo của ánh mắt"* (đúng phải là: *"ánh mắt lạnh lẽo"*).
       - `体内的真气` $\rightarrow$ dịch lỗi thành *"bên trong cơ thể của chân khí"* (đúng phải là: *"chân khí trong cơ thể"*).
       - `保护的人` $\rightarrow$ dịch lỗi thành *"bảo hộ của người"* (đúng phải là: *"người được bảo vệ"*).
       - `双目之中` $\rightarrow$ dịch lỗi thành *"hai mắt của giữa"* (đúng phải là: *"trong đôi mắt"*).
     - Drducbook hiện chỉ vá víu bằng 15 regex thô sơ trong `INVERTED_CONVERT_PATTERNS`, không thể giải quyết hàng triệu câu văn thực tế.
  4. **Cấu trúc Vbook vượt trội**:
     - Vbook tổ chức pipeline biên dịch nghiêm ngặt trong `t9d.java` + `gzd.java`:
       - **Bước 1**: Nhận diện & chuẩn hóa tiêu đề chương (`q` & `r` regex cho 第...章/Hồi/Tiết).
       - **Bước 2**: Chạy **LuatNhan rules engine (`B` với `gzd.f`) TRƯỚC TIÊN** để bắt các cấu trúc cụm từ phức, đảo ngữ định ngữ, trợ từ kết cấu.
       - **Bước 3**: Khớp Tên riêng (Names) và Đại từ nhân xưng (Pronouns) qua Trie.
       - **Bước 4**: Khớp cụm từ điển VietPhrase tham lam (Greedy Longest Match) và fallback từ đơn Hán-Việt.
       - **Bước 5**: Định dạng khoảng trắng, viết hoa sau dấu câu theo ngữ pháp tiếng Việt tự nhiên (`i(List list, boolean z)`).

---

## 2. Kiến Trúc Mục Tiêu Sau Milestone P158

```mermaid
flowchart TD
    subgraph HF["Hugging Face Hub (Drduc/Legadofork) - On-Demand Dynamic Assets"]
        HF_HYMT2["Hy-MT2 1.8B GGUF (461 MB)<br/>[Đã có sẵn trên Hub]"]
        HF_TURBO["VieNeu V3 Turbo GGUF + Voices (179 MB)<br/>[Đóng gói từ Vbook]"]
        HF_CLONE["VieNeu MNN Voice Cloner (25 MB)<br/>[3 models MNN + latent]"]
        HF_QT_PACK["QT 2025 Pack v2 (22 MB)<br/>[15.719 Luật Nhân + VietPhrase Trie]"]
        HF_ENVIT5["EnViT5 ONNX INT8 (308 MB)<br/>[Dịch Anh-Việt offline]"]
        HF_PPOCR["PP-OCRv5 FP16 MNN (18 MB)<br/>[Bóc tách thoại Manga/Video]"]
    end

    subgraph NativeCore["Runtime C++ / JNI Engines trong App"]
        LLAMA_CPP["liblegado_local_ai.so (llama.cpp)"]
        AUDIOCPP["libaudiocpp.so (VieNeu GGUF Engine)"]
        MNN_CORE["libMNN.so (MNN Runtime Engine)"]
        ORT_CORE["libonnxruntime.so (ONNX Runtime)"]
        QT_ENGINE["QuickTranslationRepository<br/>(LuatNhan AST + Trie Matcher)"]
    end

    subgraph Features["Trải Nghiệm Đỉnh Cao Cho Người Dùng"]
        FEAT_LOCAL_AI["Local AI: Dịch Tiểu Thuyết Trung-Việt Chuyên Sâu, Không Cần Mạng"]
        FEAT_TTS["TTS: Giọng Đọc Turbo Siêu Tốc & Clone Giọng Tùy Biến 1-Click"]
        FEAT_QT["Dịch QT: Ngữ Pháp Mượt Mà, Không Lỗi 'Của', Đạt 100% Chuẩn Vbook"]
        FEAT_MANGA_TRANS["Manga Scanlation: Dịch Manga Tiếng Anh & Nhật Ngoại Tuyến"]
        FEAT_OCR["OCR: Bóc Tách Bóng Thoại Manga & Phụ Đề Video Thời Gian Thực"]
    end

    HF_HYMT2 --> LLAMA_CPP --> FEAT_LOCAL_AI
    HF_TURBO --> AUDIOCPP --> FEAT_TTS
    HF_CLONE --> MNN_CORE --> FEAT_TTS
    HF_QT_PACK --> QT_ENGINE --> FEAT_QT
    HF_ENVIT5 --> ORT_CORE --> FEAT_MANGA_TRANS
    HF_PPOCR --> MNN_CORE --> FEAT_OCR
```

---

## 3. Kế Hoạch Triển Khai Chi Tiết (6 Phase)

### Phase P158-01: Kích Hoạt & Định Tuyến Local AI Hy-MT2 1.8B GGUF Sẵn Có
- **Mục tiêu**: Nối luồng Hy-MT2 từ Hugging Face Hub dataset vào giao diện nạp Dynamic Asset Delivery của Drducbook.
- **Các bước thực hiện**:
  1. Thêm gói `local_ai_hy_mt2` vào `huggingface_manifest.json`:
     - Package ID: `local_ai_hy_mt2`
     - Remote Path: `models/local-ai/hy-mt2/Hy-MT2-1.8B-1.25bit-v2.gguf`
     - File Size: `461,860,800` bytes, SHA-256: `13a33fc4f72d5c92c439a65fd343696de4ccd0485bca84de2712bc0d8cc4e773`
     - Install Target: `asset_delivery/local_ai/Hy-MT2-1.8B-1.25bit-v2.gguf` (`is_archive: false`).
  2. Bổ sung `HY_MT2_18B_ID` vào `NlpModelRegistry.kt`.
  3. Cập nhật `TranslationConfigScreen.kt` hiển thị thẻ "Mô hình Dịch Cục bộ Hy-MT2 1.8B GGUF" kèm nút tải 1-click và trạng thái cài đặt.
  4. Xác nhận `LocalAiTranslationRepository.kt` tìm thấy model và nạp thành công qua `liblegado_local_ai.so`.

### Phase P158-02: Bổ Sung Phân Hệ TTS VieNeu V3 Turbo & MNN Voice Cloning
- **Mục tiêu**: Đưa model VieNeu Turbo và hệ thống Clone giọng MNN từ thư mục `tools/Vbook/` lên dataset Hub và tích hợp trơn tru vào app.
- **Các bước thực hiện**:
  1. **Đóng gói VieNeu V3 Turbo**:
     - Nén `tools/Vbook/vieneu-v3-turbo/` thành `dist/huggingface_dataset/tts/vieneu_v3_turbo.zip` (chứa `vieneu-v3-turbo.gguf`, 19 voices, `tts-model.json`).
  2. **Đóng gói VieNeu Voice Cloner MNN**:
     - Nén `tools/Vbook/vieneu-clone/` thành `dist/huggingface_dataset/tts/vieneu_cloner_mnn.zip` (chứa `codec_encoder.mnn`, `reference_encoder.mnn`, `speaker_encoder.mnn`, `config.json`, `latent.txt`).
  3. **Cập nhật Engine Cloner trong Codebase**:
     - Cập nhật `VieNeuVoiceCloner.kt` hỗ trợ trích xuất speaker embedding trực tiếp từ `speaker_encoder.mnn` (7.88 MB) thông qua `libMNN.so` hoặc `AudioFeatureExtractor.kt`.
     - Cập nhật `VieNeuAudioCppTtsEngine.kt` nạp model turbo khi ID mô hình là `TURBO_MODEL_ID` (`7669656e65752d747572626f`).
  4. Đăng ký 2 package mới vào `huggingface_manifest.json` (`tts_vieneu_v3_turbo` và `tts_vieneu_cloner_mnn`).

### Phase P158-03: Đại Tu Toàn Diện Ngữ Pháp Quick Translator (Đạt Chuẩn Vbook)
- **Mục tiêu**: Khắc phục triệt để lỗi ngữ pháp QT trong Drducbook, đưa chất lượng dịch QT ngang bằng và vượt trội Vbook.
- **Các bước thực hiện**:
  1. **Chuyển đổi & Nâng cấp Tập Luật 15.719 Quy Tắc**:
     - Viết script Python trích xuất toàn bộ 15.719 luật từ `tools/Vbook/.../LuatNhan.dic` thành định dạng `LuatNhan.txt` chuẩn cho `qt2025_pack.zip`.
     - Đóng gói lại `qt2025_pack.zip` và upload lên Hugging Face Hub dataset.
  2. **Sửa Lỗi Bỏ Qua Template Grammar**:
     - Trong `QuickTranslationRepository.kt`, loại bỏ điều kiện `if (qt2025Runtime == null)` chặn nạp `SourceTemplate`. Cho phép hệ thống nạp đồng thời cả `Qt2025Runtime` và `SourceTemplate` (hoặc tích hợp `LuatNhan` trực tiếp vào AST).
  3. **Triển Khai Đảo Ngữ Cụm Danh Từ (Noun Phrase Inversion Engine)**:
     - Xây dựng thuật toán nhận diện cụm `[Modifier] + 的/之 + [Head Noun]` trong Trie token matching.
     - Khi gặp cấu trúc định ngữ, tự động đảo danh từ trung tâm lên trước định ngữ theo ngữ pháp tiếng Việt tự nhiên (loại bỏ từ "của" thừa thãi).
  4. **Triển Khai Luật Câu Chữ 把 (Xử trí) & 被 (Bị động) & Trợ Từ Thời Thể**:
     - Xử lý câu chữ 把: `把 + Tân ngữ + Động từ` $\rightarrow$ chuyển thành `Động từ + Tân ngữ`.
     - Xử lý câu bị động 被: `被 + Chủ ngữ + Động từ` $\rightarrow$ chuyển thành `Bị/Được + Chủ ngữ + Động từ`.
     - Xử lý các bổ ngữ xu hướng (`起来`, `下去`, `过来`, `过去`) và vị trí (`之内`, `之外`, `之中`, `之上`, `之下`).
  5. **Tối Ưu Hóa Bộ Lọc Định Dạng Chuỗi (Post-Processor Spacing)**:
     - Tích hợp chuẩn định dạng `i(List list, boolean z)` của Vbook: xử lý khoảng cách giữa các từ, không chèn space thừa trước dấu chấm/phẩy/ngoặc, tự động viết hoa đầu câu sau các dấu kết thúc mệnh đề (`.`, `!`, `?`, `…`, `\n`).

### Phase P158-04: Tích Hợp Mô Hình Dịch Anh - Việt EnViT5 ONNX INT8 & Nâng Cấp Manga OCR PP-OCRv5 FP16 MNN
- **Mục tiêu**: Bổ sung năng lực dịch tiếng Anh offline chất lượng cao cho truyện chữ & manga, đồng thời nâng cấp OCR manga lên bản v5 FP16 siêu nhẹ.
- **Các bước thực hiện**:
  1. **Tải và Đóng Gói EnViT5 ONNX INT8**:
     - Nguồn: `Chi-Thang/envit5-translation-onnx-int8` (encoder 118 MB, decoder 182 MB, spiece.model 1.05 MB).
     - Đóng gói thành `dist/huggingface_dataset/translation/envit5_en_vi.zip`.
     - Tạo `EnViT5OnnxTranslator.kt` kết nối vào `NmtTranslationGateway` chạy trên `libonnxruntime.so` có sẵn.
  2. **Nâng Cấp PP-OCRv5 FP16 MNN**:
     - Nguồn: `qefro/pp-OCRv5-mnn` (`PP-OCRv5_mobile_det_fp16.mnn` 2.33 MB, `PP-OCRv5_mobile_rec_fp16.mnn` 7.98 MB, bản tiếng Hàn & Anh).
     - Đóng gói thành `dist/huggingface_dataset/ocr/ppocr-default.zip` v5 và `ocr/ppocr-korean.zip` v5.
     - Cập nhật `MangaOcrRepository.kt` và `OfflineSubtitleModelManager.kt`.

### Phase P158-05: Cập Nhật Dynamic Asset Manifest & Upload Toàn Bộ Lên Hugging Face Hub
- **Mục tiêu**: Đưa toàn bộ 9 gói tài nguyên hoàn chỉnh lên dataset repo `Drduc/Legadofork` và đồng bộ manifest.
- **Danh mục 9 gói tài nguyên sau cập nhật**:
  1. `local_ai_hy_mt2`: `models/local-ai/hy-mt2/Hy-MT2-1.8B-1.25bit-v2.gguf` (461.8 MB - Đã có sẵn trên Hub)
  2. `tts_vieneu_v3_turbo`: `tts/vieneu_v3_turbo.zip` (~180 MB - Mới từ Vbook)
  3. `tts_vieneu_cloner_mnn`: `tts/vieneu_cloner_mnn.zip` (~25 MB - Mới từ Vbook)
  4. `tts_vieneu_nano`: `tts/vieneu_nano.zip` (318.2 MB - Đã có sẵn trên Hub)
  5. `dict_qt2025`: `dict/qt2025_pack.zip` (~22 MB - Nâng cấp 15.719 luật nhân Vbook)
  6. `nmt_envit5_int8`: `translation/envit5_en_vi.zip` (~300 MB - Mới cho dịch tiếng Anh)
  7. `ocr_ppocr_v5_default`: `ocr/ppocr-default.zip` (~10 MB - Nâng cấp PP-OCRv5 FP16)
  8. `ocr_ppocr_v5_korean`: `ocr/ppocr-korean.zip` (~6.5 MB - Nâng cấp PP-OCRv5 Korean)
  9. `asr_sensevoice_q8`: `asr/sensevoice-small-q8.zip` (244.8 MB - Đã có sẵn trên Hub)
- **Thực thi**:
  - Dùng `huggingface-cli` upload các archive mới/cập nhật lên repo `Drduc/Legadofork`.
  - Cập nhật `huggingface_manifest.json` trong `app/src/main/assets/dynamic_assets/` và upload lên root của dataset.

### Phase P158-06: Viết Unit Tests & Xác Minh Biên Dịch Toàn Dự Án
- **Mục tiêu**: Đảm bảo 100% tính ổn định, không lỗi hồi quy, kiểm tra ngữ pháp QT trước và sau khi nâng cấp.
- **Các bước thực hiện**:
  1. Viết test `QuickTranslationGrammarParityTest.kt`:
     - Test đối chiếu 20 câu văn mẫu tiếng Trung phức tạp: kiểm tra việc đảo ngữ định ngữ, loại bỏ từ "của" vô lý, xử lý câu chữ 把 và 被.
  2. Viết test `DynamicAssetManifestIntegrationTest.kt`:
     - Kiểm tra tính toàn vẹn của Manifest, SHA-256, URL tải về của 9 gói tài nguyên.
  3. Chạy lệnh kiểm tra biên dịch:
     - `.\gradlew.bat :app:compileAppDebugKotlin`
  4. Cập nhật `project_progress.json` đánh dấu hoàn thành Milestone P158.

---

## 4. Bảng So Sánh Ngữ Pháp Quick Translator: Trước vs Sau Cải Tiến

| Câu Tiếng Trung Gốc | Drducbook Hiện Tại (Lỗi) | Drducbook Sau Cải Tiến (Chuẩn Vbook) | Nguyên Nhân Sửa Đổi |
| :--- | :--- | :--- | :--- |
| `冷冽的目光` | *Lạnh lẽo của ánh mắt* | **Ánh mắt lạnh lẽo** | Đảo ngữ định ngữ: Tính từ + 的 + Danh từ $\rightarrow$ Danh từ + Tính từ |
| `体内的真气` | *Bên trong cơ thể của chân khí* | **Chân khí trong cơ thể** | Cấu trúc `{0}体内`: Danh từ trung tâm đặt trước bổ ngữ vị trí |
| `保护的人` | *Bảo hộ của người* | **Người được bảo vệ** | Động từ làm định ngữ + 的 + 人 $\rightarrow$ Người được [Động từ] |
| `双目之中` | *Hai mắt của giữa / bên trong* | **Trong đôi mắt / Trong hai mắt** | Cấu trúc phương vị từ `{0}之中` $\rightarrow$ Trong {0} |
| `他把门打开了` | *Hắn bả cửa mở ra liễu* | **Hắn mở cửa ra rồi** | Cấu trúc chữ 把: Đưa động từ "mở ra" lên trước tân ngữ "cửa" |
| `被敌人打伤` | *Bị địch nhân đánh tổn thương* | **Bị kẻ địch đánh trọng thương** | Cấu trúc câu bị động 被 + VietPhrase chuẩn |
| `站起身来` | *Đứng dậy thân tới* | **Đứng dậy / Đứng dậy lên** | Bổ ngữ xu hướng phức `起来` kết hợp động từ ly hợp `站...起...` |

---

## 5. Rủi Ro & Biện Pháp Kiểm Soát (Immunity & Governance)

| Rủi Ro | Xác Suất | Mức Độ | Biện Pháp Kiểm Soát |
| :--- | :---: | :---: | :--- |
| Tăng kích thước APK nếu nạp nhầm model | Thấp | Nghiêm trọng | **Tuyệt đối tuân thủ Dynamic Delivery**: Tất cả model đều ở dạng on-demand tải từ Hugging Face Hub, APK Release giữ nguyên $\le 98$ MB. |
| Xung đột luật LuatNhan làm chậm tốc độ dịch QT | Trung bình | Vừa | Sử dụng cấu trúc Trie và bảng băm `LeadingSlotTemplateIndex` tối ưu $O(N)$ tương tự Vbook `gzd.java`. |
| Thiếu RAM khi tải đồng thời Hy-MT2 và VieNeu Turbo | Thấp | Vừa | Quản lý vòng đời bộ nhớ: giải phóng context LLM khi không dùng, giới hạn `threads` từ 2 đến 4. |

---

## 6. Lộ Trình Phê Duyệt
- **Trạng thái hiện tại**: `PLANNING` (Master Rule Blocker: Dừng chờ User phê duyệt).
- **Lệnh kích hoạt thực thi**: Khi Người dùng duyệt (`Ok` hoặc `/code`), hệ thống sẽ lần lượt triển khai tuần tự từ Phase P158-01 đến Phase P158-06.
