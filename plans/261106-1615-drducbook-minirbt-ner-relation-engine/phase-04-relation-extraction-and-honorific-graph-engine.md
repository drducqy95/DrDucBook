# Phase 04: Relation Extraction & Honorific Graph Engine

Status: ⬜ Pending
Dependencies: Phase 03

## Objective
Xây dựng engine trích xuất quan hệ nhân vật và tự động gán đồ thị xưng hô đối ứng (Appellations / Honorifics Graph) đồng bộ với tiến trình đọc sách của DrDucBook:
1. Xác định mối quan hệ giữa các nhân vật xuất hiện đồng thời trong cùng một ngữ cảnh (Co-occurrence Contextual Window) dựa trên 13 loại quan hệ chuẩn của `StoryRelationshipCatalog`.
2. Tự động suy diễn và gán cặp xưng hô đối ứng (Appellations: Sư tôn ↔ Đồ nhi, Huynh ↔ Đệ, Phu quân ↔ Nương tử, Tiền bối ↔ Vãn bối, Ngươi ↔ Hắn,...).
3. Xây dựng đồ thị thực thể nhân vật (`StoryWikiCharacterGraph`: Nodes + Directed Edges mang quan hệ & xưng hô).
4. Cơ chế cập nhật động (Progressive State Update): cập nhật đồ thị sau mỗi chương/giai đoạn (`AiTranslationStoryTimeline`, `StoryChroniclePeriod`), lưu vết chương xuất hiện đầu tiên (`firstChapterIndex`) và chương mới nhất (`lastChapterIndex`).

## Requirements

### Functional
- [ ] Pipeline trích xuất quan hệ kết hợp 2 tầng (Two-tier Relation Extractor):
  - **Tầng 1 - Semantic Trigger Matcher**: Quét từ khóa quan hệ tiếng Hán / Hán Việt theo `StoryRelationshipCatalog.rawKeywords` trong bán kính $N$ token quanh 2 nhân vật (Sư đồ, Đạo lữ, Huynh đệ, Cừu địch,...).
  - **Tầng 2 - MiniRBT Context Embedding Cosine / Scoring**: Sử dụng vector đặc trưng tầng ẩn cuối (Last Hidden State) của MiniRBT để phân loại các quan hệ tiềm ẩn trong câu thoại hoặc đoạn văn miêu tả.
- [ ] Engine gán xưng hô tự động (`HonorificResolver`):
  - Ánh xạ mã quan hệ -> Cặp xưng hô chuẩn mực qua `StoryRelationshipCatalog.resolveRelationAndAppellation()`.
  - Phân tích ngữ cảnh xưng hô hai chiều: Chiều xuôi ($A \to B$) và Chiều ngược ($B \to A$).
- [ ] Đồng bộ hóa Graph vào Room Database:
  - Bảng `AiTranslationStoryRelationship` (Source, Target, Relationship, Appellation, ChapterIndex).
  - Xuất ra `StoryWikiCharacterGraph` với danh sách Nodes (nhân vật, ảnh đại diện, danh mục) và Edges (quan hệ, xưng hô, chương phát hiện).
- [ ] Quản lý dòng thời gian (Chronicle Periods):
  - Tự động phát hiện sự thay đổi quan hệ theo thời gian (ví dụ: Bạn bè $\to$ Kẻ thù, Đệ tử $\to$ Chưởng môn).

### Non-Functional
- [ ] Thời gian xử lý trích xuất quan hệ: $\le 10$ms cho một cặp thực thể trong chương.
- [ ] Không sinh chu trình rác hoặc cạnh trùng lặp trong Graph: Tự động deduplicate theo `(source, target, relation)`.

## Implementation Steps
1. [ ] Xây dựng class `StoryRelationshipExtractor` trong domain layer kết nối giữa đầu ra NER và `StoryRelationshipCatalog`.
2. [ ] Thiết kế thuật toán phân tích câu thoại và hành động để xác định chủ ngữ - tân ngữ trong quan hệ.
3. [ ] Cài đặt hàm `buildCharacterGraph(entities, relationships)` xuất ra cấu trúc `StoryWikiCharacterGraph`.
4. [ ] Viết Use Case `UpdateStoryMemoryGraphUseCase` cập nhật kết quả vào Room database sau mỗi chương đọc hoặc sau khi quét batch.
5. [ ] Viết Unit Tests kiểm tra độ chính xác của việc suy luận quan hệ trên các trích đoạn kinh điển (ví dụ: Tiêu Viêm - Dược Lão $\to$ Sư đồ / Sư tôn ↔ Đồ nhi).

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/usecase/StoryRelationshipExtractor.kt` - Engine bóc tách quan hệ và xưng hô.
- `app/src/main/java/io/legado/app/domain/usecase/UpdateStoryMemoryGraphUseCase.kt` - UseCase cập nhật đồ thị Story Memory.
- `app/src/test/java/io/legado/app/domain/usecase/StoryRelationshipExtractorTest.kt` - Bộ Unit Tests toàn diện.

## Test Criteria
- [ ] Trích xuất chính xác 13/13 loại quan hệ trong tập mẫu kiểm thử.
- [ ] Tự động gán đúng 100% cặp xưng hô đối ứng tương ứng với quan hệ tìm thấy.
- [ ] Đồ thị `StoryWikiCharacterGraph` kết xuất đầy đủ nodes và edges không bị lỗi cyclic/duplicate.

---
Next Phase: [Phase 05 - ONNX INT8 Quantization & Android Mobile Integration](phase-05-onnx-quantization-and-mobile-runtime-integration.md)
