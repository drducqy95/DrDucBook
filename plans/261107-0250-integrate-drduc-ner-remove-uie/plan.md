# Plan: Complete DrDuc MiniRBT NER Model Integration & UIE-Micro Deprecation

Created: 2026-11-07T02:50:00+07:00
Status: 🟢 Completed (Phase 3: Reflection)
Milestone: P187
Related Milestones: P185 (Foundation NER & INT8 Model), P186 (Multi-Genre Fine-Tune v2 & 24 Relationship Engine)

## 1. Overview & Comprehensive Scope
Hoàn thiện tích hợp toàn diện mô hình **DrDucBook MiniRBT-h288 NER v2** (INT8 ONNX, 11.89 MB, F1 = 97.60%) vào ứng dụng Android, thay thế và loại bỏ triệt để mô hình cồng kềnh lỗi thời **UIE-Micro** (118 MB):
1. **Loại bỏ hoàn toàn UIE-Micro (Deprecate & Prune)**:
   - Xóa bỏ `UieMicroOnnxEngine.kt` và làm sạch các logic phụ thuộc legacy.
   - Refactor `UieMicroTokenizer.kt` thành `BertWordPieceTokenizer.kt` chuẩn mực, không phụ thuộc hardcode UIE.
   - Xóa bỏ ID `nlpUieMicroAssetId` (118.7 MB) khỏi `ExternalAssetCatalog.kt`, `ExternalAssetResolver.kt`, `NlpModelRegistry.kt`, `AssetDeliveryImportRepository.kt`.
2. **Tích hợp Core Extractor duy nhất - DrDuc MiniRBT-h288 NER**:
   - Sử dụng `DrDucNerOnnxEngine.kt` làm engine deep semantic extraction chính thức cho toàn bộ ứng dụng.
   - Thiết lập cấu hình ONNX Runtime tối ưu di động (INT8, 2 intra-threads, `OrtSession.SessionOptions.OptLevel.ALL_OPT`, độ trễ $\le 5$ ms/chunk).
   - Bóc tách 9 danh mục thực thể tiểu thuyết với 19 nhãn BIO: `PERSON`, `FACTION`, `LOCATION`, `REALM`, `SKILL`, `WEAPON_ARTIFACT`, `ITEM_RESOURCE`, `FOREIGN_NAME`, `GENERAL_TERM`.
3. **Hoàn thiện Toàn diện Pipeline Phân Tích NER (End-to-End Pipeline)**:
   - **Đầu vào (Input)**: Nội dung văn bản các chương tiểu thuyết đã tải xuống (hoặc theo phạm vi quét tùy chọn).
   - **Tách đoạn & Suy luận (Sliding Window & Inference)**: Cửa sổ trượt 160 ký tự, bước nhảy 130 ký tự, overlap 30 ký tự tránh cắt đôi tên riêng.
   - **Tích lũy & Lọc ngữ nghĩa (NerEntityCandidateAccumulator)**: Gom cụm theo tần suất xuất hiện, lọc stopwords tiếng Trung, áp dụng ngưỡng xác suất thích ứng ($0.70$ cho tên nhân vật/thế lực, $0.50$ cho bí tịch/công pháp/cảnh giới/vật phẩm).
   - **Chuẩn hóa Đa nguồn gốc (Multi-Origin Name Normalization)**: Kết hợp engine Hán Việt, phiên âm Tây phương và Katakana Nhật Bản để sinh tên mục tiêu chuẩn xác.
   - **Trích xuất Đồ thị Quan hệ & Xưng hô (StoryRelationshipExtractor)**: Chạy trực tiếp trên thực thể đã bóc tách với thuật toán Bounded Sentence Context và Third-party Entity Collision Prevention (24 quan hệ xưng hô đa thể loại).
   - **Lưu trữ & Đồng bộ Bộ nhớ (Persistence)**: Tự động cập nhật vào `AiTranslationStoryMemory` và Room Database `StoryWiki`.
4. **Cập nhật UI & Gói Dữ Liệu Ngoại Tuyến (UI & Asset Packaging)**:
   - Cập nhật `EntityAnalyzerContract.kt` và `EntityAnalyzerScreen.kt`: Chuyển mode `FAST_UIE` thành `FAST_MINIRBT_NER` ("Quét siêu tốc (DrDuc NER)").
   - Cập nhật `TranslationConfigScreen.kt`: Thay thế mô tả UIE-Micro bằng DrDuc MiniRBT NER (11.9 MB, tiết kiệm 92% dung lượng tải).
   - Đóng gói file phân phối: `drduc_minirbt_ner_int8.onnx` (11.89 MB) + `vocab.txt` (109 KB) thành `legado-nlp-minirbt-h288-onnx.zip` (9.30 MB) với checksum SHA-256 chuẩn.

---

## 2. Tech Stack & Runtime Constraints
- **Language**: Kotlin 2.1 (JVM Toolchain 21)
- **Deep Learning Framework**: ONNX Runtime Android (`ai.onnxruntime:onnxruntime-android`)
- **Model Checkpoint**: MiniRBT-h288 NER v2 INT8 (`models/drduc_minirbt_ner_int8.onnx`, 11.89 MB, budget $\le 12.5$ MB)
- **Vocab**: `tools/Vbook/ner_model/vocab.txt` (21,128 tokens)
- **Architecture**: Clean Architecture (Data - Domain - UI - Help) với MVI / Jetpack Compose Material 3
- **Database**: AndroidX Room version 114

---

## 3. Phases Breakdown

| Phase | Tên Giai Đoạn | Trọng Tâm Kỹ Thuật | Trạng Thái | Tiến Độ |
|:---:|---|---|:---:|:---:|
| **01** | Deprecate & Prune UIE Micro | Loại bỏ `UieMicroOnnxEngine.kt`, refactor tokenizer thành `BertWordPieceTokenizer.kt`, dọn sạch UIE references | ✅ Completed | 100% |
| **02** | Core MiniRBT NER Integration | Tinh chỉnh `DrDucNerOnnxEngine.kt`, tối ưu hóa multi-thread ONNX session, ngưỡng confidence thích ứng | ✅ Completed | 100% |
| **03** | End-to-End Pipeline Refactoring | Refactor `AnalyzeDownloadedEntitiesUseCase.kt`: thay thế `UieEntityCandidateAccumulator` thành `NerEntityCandidateAccumulator`, liên kết trực tiếp `StoryRelationshipExtractor`, xóa bỏ heuristic regex trùng lặp | ✅ Completed | 100% |
| **04** | UI Contract & Screen Polish | Cập nhật `EntityAnalyzerContract.kt`, `EntityAnalyzerScreen.kt`, `TranslationConfigScreen.kt` với nhận diện DrDuc NER | ✅ Completed | 100% |
| **05** | Asset Delivery & Packaging | Đăng ký `nlp-minirbt-h288-onnx` trong `ExternalAssetCatalog.kt`, `ExternalAssetResolver.kt`, `NlpModelRegistry.kt`, cập nhật download URL và SHA-256 | ✅ Completed | 100% |
| **06** | Verification & Unit Tests | Cập nhật và chạy toàn bộ unit tests (`AnalyzeDownloadedEntitiesUseCaseTest`, `AssetDeliveryCatalogResolverTest`, `NlpAssetDeliveryCatalogTest`, `BertWordPieceTokenizerTest`, `DrDucNerEngineTest`, `StoryRelationshipExtractorTest`), compile kiểm tra sạch sẽ | ✅ Completed | 100% |

---

## 4. Verification Results
- **Kotlin Compile**: `:app:compileAppDebugKotlin` BUILD SUCCESSFUL (17m 17s cold compile, 0 compilation errors).
- **Unit Tests**: `testAppDebugUnitTest` BUILD SUCCESSFUL (37/37 tests passed, 100% success rate).
- **Package Reduction**: Giảm từ 118.7 MB (UIE) xuống 9.30 MB (DrDuc MiniRBT NER), tiết kiệm 92.1% dung lượng và băng thông.
