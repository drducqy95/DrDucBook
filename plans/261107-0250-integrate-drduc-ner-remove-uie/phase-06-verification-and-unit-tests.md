# Phase 06: Verification, Unit Testing & Compile Check

Status: ✅ Completed
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04, Phase 05

## Objective
Kiểm thử toàn diện, đảm bảo tính ổn định, độ bao phủ test và khả năng biên dịch hoàn toàn sạch sẽ của ứng dụng:
1. Cập nhật và chạy thành công tất cả unit tests:
   - `AnalyzeDownloadedEntitiesUseCaseTest.kt`: Kiểm thử trích xuất thực thể và gom cụm bằng `NerEntityCandidateAccumulator`.
   - `AssetDeliveryCatalogResolverTest.kt`: Kiểm thử catalog ID và URL của MiniRBT NER.
   - `NlpAssetDeliveryCatalogTest.kt`: Kiểm thử catalog ID và resolution cho MiniRBT NER và các LLM.
   - `DrDucNerEngineTest.kt`: Kiểm thử suy luận mô hình và chuyển đổi sang `AiTranslationStoryEntity`.
   - `BertWordPieceTokenizerTest.kt`: Kiểm thử tokenization và phục hồi span thực thể.
   - `StoryRelationshipExtractorTest.kt`: Kiểm thử trích xuất 24 thể loại quan hệ xưng hô với Bounded Sentence Context.
2. Biên dịch Kotlin dự án:
   - Chạy `.\gradlew.bat :app:compileAppDebugKotlin` xác nhận 0 lỗi biên dịch (BUILD SUCCESSFUL).
3. Đồng bộ trạng thái:
   - Cập nhật `project_progress.json` đánh dấu hoàn thành Milestone P187.
   - Cập nhật `.brain/session.json`.

## Implementation Steps
1. [x] **Step 1 - Update Existing Unit Tests**:
   - Chuyển đổi các bài test từ `UieEntityCandidateAccumulator` sang `NerEntityCandidateAccumulator`.
   - Đảm bảo các assertion về nguồn gốc nhận diện (`detectionSources`) khớp với `"minirbt_ner"`.
   - Xóa bỏ `UieMicroOnnxEngineTest.kt`, tạo mới `BertWordPieceTokenizerTest.kt`.
2. [x] **Step 2 - Run Unit Tests**:
   - Chạy các test suite liên quan bằng gradle test command (`testAppDebugUnitTest`). 37/37 tests passed (100% success rate).
3. [x] **Step 3 - Compile App Kotlin Check**:
   - Chạy compile Kotlin (`:app:compileAppDebugKotlin`) xác nhận không có class nào bị gãy import hay thiếu tham số (BUILD SUCCESSFUL).
4. [x] **Step 4 - Trinity State Synchronization**:
   - Cập nhật tiến độ 100% trong `project_progress.json` và lưu phiên làm việc.

## Files to Create/Modify
- `app/src/test/java/io/legado/app/domain/usecase/AnalyzeDownloadedEntitiesUseCaseTest.kt` (Modify)
- `app/src/test/java/io/legado/app/domain/model/AssetDeliveryCatalogResolverTest.kt` (Modify)
- `app/src/test/java/io/legado/app/domain/model/NlpAssetDeliveryCatalogTest.kt` (Modify)
- `app/src/test/java/io/legado/app/model/nlp/BertWordPieceTokenizerTest.kt` (Create)
- `app/src/test/java/io/legado/app/model/nlp/UieMicroOnnxEngineTest.kt` (Delete)
- `app/src/test/java/io/legado/app/model/nlp/DrDucNerEngineTest.kt` (Modify)
- `app/src/main/java/io/legado/app/domain/usecase/StoryRelationshipExtractor.kt` (Modify)
- `project_progress.json` (Modify)
- `.brain/session.json` (Modify)

## Test Criteria
- [x] 100% unit tests của domain NLP và NER pass (37/37 tests).
- [x] Lệnh `:app:compileAppDebugKotlin` hoàn thành thành công (BUILD SUCCESSFUL).
