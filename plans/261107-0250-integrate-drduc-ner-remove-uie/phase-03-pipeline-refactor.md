# Phase 03: End-to-End NER Pipeline & Aggregator Refactoring

Status: ✅ Completed
Dependencies: Phase 01, Phase 02

## Objective
Tái cấu trúc toàn diện pipeline phân tích trong `AnalyzeDownloadedEntitiesUseCase.kt`:
1. Chuyển đổi hoàn toàn từ logic UIE cũ sang kiến trúc DrDuc MiniRBT NER chuẩn mực:
   - Đổi tên `UieEntityCandidateAccumulator` thành `NerEntityCandidateAccumulator`.
   - Cập nhật các trường trong `RankedEntityCandidate`: `nerCategory`, `nerCategoryConfidence`, `nerConfidence`, `detectionSources = setOf("minirbt_ner")`.
   - Loại bỏ các hằng số prefix UIE (`UIE_MIN_CANDIDATE_CONFIDENCE`, `UIE_SINGLE_CHAPTER_CONFIDENCE`, `UIE_MIN_CATEGORY_CONFIDENCE`) thành `NER_*`.
2. Hợp nhất trích xuất quan hệ:
   - Loại bỏ hàm heuristic regex thô sơ `extractHeuristicRelationships(...)`.
   - Kết nối trực tiếp `StoryRelationshipExtractor` để trích xuất quan hệ đồ thị với Bounded Sentence Window và 24 thể loại quan hệ xưng hô.
3. Liên kết chuẩn hóa đa nguồn gốc:
   - Tích hợp `MultiOriginNameReconstructionEngine` để chuẩn hóa tên Hán Việt, Tây phương, Nhật Bản.
4. Cập nhật persistence:
   - Xuất dữ liệu thẳng vào `AiTranslationStoryMemory` và cơ sở dữ liệu `StoryWiki`.

## Implementation Steps
1. [x] **Step 1 - Refactor Accumulator & Candidate Data Classes**:
   - Định nghĩa `NerEntityCandidateAccumulator` với thuật toán gom cụm tần suất và độ tin cậy.
   - Refactor `RankedEntityCandidate` và `CandidateEntity`.
2. [x] **Step 2 - Stream Chapter Processing**:
   - Gọi duy nhất `drducNerEngine.extractEntities(content, chapterIndex = chapter.index)` cho mỗi chương tải về.
   - Nạp thực thể vào `nerCandidates`.
   - Gọi `storyRelationshipExtractor.extractRelationships(content, entities, chapter.index)` để lấy danh sách quan hệ xưng hô chuẩn mực.
3. [x] **Step 3 - Prune Duplicate Relationships**:
   - Xóa bỏ `extractHeuristicRelationships` khỏi `AnalyzeDownloadedEntitiesUseCase.kt`.
   - Gom cụm quan hệ theo `"${it.source}\u0000${it.target}\u0000${it.relationship}".lowercase()`.
4. [x] **Step 4 - Update Classify Logic**:
   - Tham số hóa `nerType: String? = null` trong `classify(...)`.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/usecase/AnalyzeDownloadedEntitiesUseCase.kt` (Modify)
- `app/src/test/java/io/legado/app/domain/usecase/AnalyzeDownloadedEntitiesUseCaseTest.kt` (Modify)

## Test Criteria
- [x] Pipeline bóc tách thực thể và quan hệ trên các chương mẫu hoàn thành trơn tru, không có lỗi runtime.
- [x] Không còn rò rỉ quan hệ sai lệch giữa các câu không liên quan.
