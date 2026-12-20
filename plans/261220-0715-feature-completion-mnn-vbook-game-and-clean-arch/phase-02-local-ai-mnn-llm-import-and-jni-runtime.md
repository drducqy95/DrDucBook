# Phase 02: Khép Kín Local AI MNN-LLM (Import/Registry + C++ JNI Runtime 16KB)

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** Phase 01

## 1. Mục Tiêu (Objective)
Khôi phục và hoàn thiện trọn vẹn đường ống **Alibaba MNN Transformer LLM** cho 2 mô hình cốt lõi đã phát hành trong danh mục ứng dụng (`Qwen2.5-0.5B Story MNN INT4` và `Spark-1.7B Story MNN INT4`): từ tải về → giải nén/xác thực cấu trúc gói `.zip` không bị văng lỗi GGUF → nạp động cơ C++ JNI MNN-LLM đạt chuẩn căn chỉnh 16 KB ELF → suy luận streaming và dịch chương ngoại tuyến trong `LocalAiEngineRepository` & `LocalAiTranslationRepository`.

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional
- [ ] `AssetDeliveryImportRepository` định tuyến cả `llmQwen2505bStoryMnnAssetId` (`llm-qwen25-05b-story-mnn`) và `llmSpark17bStoryMnnAssetId` (`llm-spark-1.7b-story-mnn`) vào `NlpModelImporter` (và cập nhật đường dẫn model MNN hoạt động cho Local AI) thay vì đẩy sang `requireGguf()`.
- [ ] `NlpModelRegistry` đăng ký đầy đủ `SPARK_17B_STORY_MNN_ID` với bộ tệp bắt buộc `listOf("llm.mnn", "llm.mnn.weight", "config.json", "tokenizer.mtok")`; `NlpModelImporter.detectModelId` ưu tiên kiểm tra sự hiện diện của `llm.mnn` + `tokenizer.mtok` / `tokenizer.json` trong thư mục giải nén trước khi đối chiếu chuỗi tên tệp để không bao giờ nhận nhầm gói MNN thành gói ONNX.
- [ ] Bổ sung C++ JNI bridge `MnnLlmNativeBridge` (`libmnn_llm_jni.so`, liên kết với MNN Transformer LLM engine cho `arm64-v8a` và `x86_64`) hỗ trợ `nativeLoad(configJsonPath)`, `nativeGenerateStream(handle, prompt, maxTokens, temperature, topP, topK, repetitionPenalty, callback)`, `nativeCancel(handle)` và `nativeFree(handle)`.
- [ ] Hợp nhất quản lý đa backend trong `LocalAiEngineRepository` và `LocalAiTranslationRepository`: liệt kê, kiểm tra, chọn làm model hoạt động và chạy sinh văn bản / dịch chương mượt mà cho cả **GGUF (`llama.cpp`)**, **MNN-LLM (`llm.mnn`)** và **ONNX**.

### Non-Functional
- [ ] **Chuẩn Android 15–17 16 KB Page Size:** `libmnn_llm_jni.so` (và mọi `.so` phụ trợ nếu build từ nguồn `alibaba/MNN` pinned commit trong `scripts/setup-native-runtimes.sh`) bắt buộc biên dịch với `-Wl,-z,max-page-size=16384` trên cả `arm64-v8a` và `x86_64`, vượt qua `verify-apk-16kb-alignment.py` với `0` lỗi mới.
- [ ] **Quản lý RAM & Thread-safety:** Sử dụng chung cơ chế khóa `Mutex` + tự động giải phóng sau 10 phút nhàn rỗi (`scheduleIdleUnload`), hủy sinh token tức thì khi coroutine bị cancel.

## 3. Các Bước Triển Khai (Implementation Steps)
1. [ ] Cập nhật `NlpModelRegistry.kt`:
   - Thêm hằng `SPARK_17B_STORY_MNN_ID = ExternalAssetCatalog.llmSpark17bStoryMnnAssetId` và `NlpModelDescriptor` tương ứng (`requiredFiles = listOf("llm.mnn", "llm.mnn.weight", "config.json", "tokenizer.mtok")`, `minRamRequiredMb = 1200`, `recommendedRamMb = 2200`).
2. [ ] Sửa `NlpModelImporter.kt`:
   - Trong `extractZipSafely`, bảo toàn cấu trúc tệp chuẩn và kiểm tra giới hạn kích thước giải nén chống Zip Bomb.
   - Trong `detectModelId(staging, uri)`, kiểm tra tệp thực tế trong `staging` trước tiên: nếu có `llm.mnn` + `tokenizer.mtok` → `SPARK_17B_STORY_MNN_ID`; nếu có `llm.mnn` + `tokenizer.json` → `QWEN25_05B_STORY_MNN_ID`; sau đó mới xét URI/ONNX/GGUF.
3. [ ] Sửa `AssetDeliveryImportRepository.kt`:
   - Đưa `ExternalAssetCatalog.llmQwen2505bStoryMnnAssetId` và `ExternalAssetCatalog.llmSpark17bStoryMnnAssetId` vào nhánh `NlpModelImporter`, đồng thời ghi nhận đường dẫn `config.json` của thư mục vừa cài vào cấu hình Local AI đang chọn nếu người dùng chưa chọn model GGUF khác.
4. [ ] Mở rộng `scripts/setup-native-runtimes.sh` & `.github/workflows/auto-release.yml` (cập nhật cache key `native-runtimes-*`):
   - Kéo mã nguồn chính thức `alibaba/MNN` ở commit cố định đã kiểm chứng (`MNN_BUILD_LLM=ON`, `MNN_LOW_MEMORY=ON`, `MNN_SUPPORT_TRANSFORMER_FUSE=ON`) hoặc liên kết với headers + thư viện MNN LLM cho `arm64-v8a` & `x86_64` với cờ `-Wl,-z,max-page-size=16384`.
5. [ ] Viết C++ JNI wrapper `app/src/main/cpp/local-ai/mnn_llm_jni.cpp` và cập nhật `app/src/main/cpp/local-ai/CMakeLists.txt`:
   - Triển khai nạp `MNN::Transformer::Llm::createLLM(config_path)`, `llm->load()`, streaming UTF-8 an toàn (gom byte UTF-8 dở dang trước khi tạo `jstring` tránh vỡ dấu tiếng Việt giống bài học `ERR_191`), kiểm tra cờ hủy nguyên tử mỗi bước giải mã, và giải phóng bộ nhớ sạch.
6. [ ] Tạo `@Keep internal object MnnLlmNativeBridge` trong `app/src/main/java/io/legado/app/data/repository/MnnLlmNativeBridge.kt` (có fallback an toàn `isAvailable = false` trên JVM unit test host).
7. [ ] Nâng cấp `LocalAiEngineRepository.kt` và `LocalAiModelMetadata`:
   - Hỗ trợ nhận diện và liệt kê cả tệp `.gguf` lẫn thư mục MNN (`config.json` + `llm.mnn` + `llm.mnn.weight`) từ `models/nlp/` và hỗ trợ nhập thủ công tệp `.zip` MNN qua SAF picker từ màn hình Cài đặt Local AI.
   - Tự động chọn `MnnLlmNativeBridge` khi đường dẫn trỏ tới thư mục/tệp cấu hình MNN và `LocalAiNativeBridge` khi đường dẫn là `.gguf`.
8. [ ] Cập nhật `LocalAiTranslationRepository.kt` và `TranslationStoryMemoryUseCase.kt`:
   - Ưu tiên sử dụng model MNN đã cài (`SPARK_17B_STORY_MNN_ID` / `QWEN25_05B_STORY_MNN_ID`) khi người dùng chọn hoặc khi chưa có GGUF, áp dụng đúng `defaultParams` từ `LocalAiModelCatalog` (temperature `0.25f` cho Spark 1.7B, `0.6f` cho Qwen 2.5 0.5B) và ChatML prompt chuẩn.
9. [ ] Viết bộ unit tests toàn diện cho luồng giải nén, nhận diện ID, định tuyến import và quản lý danh sách model đa định dạng.

## 4. Danh Sách Tệp Tạo Mới / Chỉnh Sửa (Files to Create/Modify)
- `app/src/main/java/io/legado/app/model/nlp/NlpModelRegistry.kt` — Thêm descriptor `SPARK_17B_STORY_MNN_ID`
- `app/src/main/java/io/legado/app/model/nlp/NlpModelImporter.kt` — Sửa `detectModelId` ưu tiên cấu trúc tệp `llm.mnn` + `tokenizer.mtok`/`tokenizer.json`
- `app/src/main/java/io/legado/app/data/repository/AssetDeliveryImportRepository.kt` — Định tuyến 2 gói MNN `.zip` vào `NlpModelImporter`
- `scripts/setup-native-runtimes.sh` & `.github/workflows/auto-release.yml` — Chuẩn bị nguồn/thư viện MNN LLM 64-bit 16 KB
- `app/src/main/cpp/local-ai/CMakeLists.txt` & `app/src/main/cpp/local-ai/mnn_llm_jni.cpp` — C++ JNI bridge cho `MNN::Transformer::Llm`
- `app/src/main/java/io/legado/app/data/repository/MnnLlmNativeBridge.kt` — `@Keep` JNI wrapper
- `app/src/main/java/io/legado/app/data/repository/LocalAiEngineRepository.kt` — Quản lý & suy luận song song GGUF + MNN-LLM + SAF `.zip` import
- `app/src/main/java/io/legado/app/data/repository/LocalAiTranslationRepository.kt` — Nối dịch chương ngoại tuyến qua MNN-LLM
- `app/src/test/java/io/legado/app/model/nlp/MnnModelImportAndRoutingTest.kt` — Unit tests cho cả 2 gói MNN `.zip`

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Tạo 2 gói `.zip` giả lập cấu trúc `qwen2.5-0.5b-story-mnn-v1.zip` (`llm.mnn`, `llm.mnn.weight`, `config.json`, `tokenizer.json`) và `spark-1.7b-story-mnn-int4.zip` (`llm.mnn`, `llm.mnn.weight`, `config.json`, `tokenizer.mtok`): `AssetDeliveryImportRepository.importArtifact(...)` thành công 100%, cài đúng vào `files/models/nlp/<id>/`, và `LocalAiEngineRepository.listInstalledModels()` hiển thị đủ cả 2 model.
- [ ] `CleanArchitectureBoundaryTest` xác nhận `MnnLlmNativeBridge` có `@Keep`.
- [ ] Trên Linux CI: biên dịch C++ NDK 27 thành công cho `arm64-v8a` & `x86_64`, `verify-apk-16kb-alignment.py --allow-known-external` báo `failures=0`.

---
Next Phase: [phase-03-vbook-translator-extension-ecosystem.md](phase-03-vbook-translator-extension-ecosystem.md)
