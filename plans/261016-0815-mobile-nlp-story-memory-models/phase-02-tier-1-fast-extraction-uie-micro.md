# Phase 02: Tier 1 Fast Extraction Runtime (UIE-Micro ONNX)

Status: ✅ Completed
Dependencies: Phase 01

## Objective
Xây dựng engine bóc tách thực thể và quan hệ siêu tốc (Tier 1 Extractor) sử dụng mô hình `PaddleNLP/uie-micro-zh` nén ONNX INT8 (~24MB), tích hợp trực tiếp vào Legado qua `ai.onnxruntime:onnxruntime-android:1.27.0`. Đảm bảo quét 50 chương truyện trong 5 - 8 giây, phân loại thực thể theo 6 danh mục và trích xuất quan hệ trực tiếp (Sư đồ, Đạo lữ, Tông môn, Thù địch) mà không cần gọi API đám mây.

## Technical Architecture

### 1. Model Specifications & Schema
- **Base Architecture:** UIE (Universal Information Extraction) dựa trên cấu trúc Pointer Network và Conditional Cross-Entropy.
- **Input Representation:**
  - Tokenizer: WordPiece Tokenizer (Kotlin implementation) với `vocab.txt` (30.522 tokens).
  - Schema Prompt format: `[CLS] Prompt [SEP] Context [SEP]`
    - Ví dụ NER: `[CLS] 人物 [SEP] 萧炎深吸了一口气，看向对面的纳兰嫣然... [SEP]`
    - Ví dụ RE (Relation): `[CLS] 师徒 [SEP] 萧炎深吸了一口气，药老在一旁微笑... [SEP]`
- **Output Heads:**
  - `start_prob`: Vector xác suất vị trí bắt đầu của thực thể / quan hệ.
  - `end_prob`: Vector xác suất vị trí kết thúc của thực thể / quan hệ.
  - Span Decoding: Ghép cặp `(start, end)` với ngưỡng xác suất $\ge 0.5$ và khoảng cách vị trí hợp lệ ($end \ge start$).

### 2. Entity Categories & Schema Mapping
Hệ thống nhận diện 6 danh mục thực thể chuẩn trong truyện:
1. `人物` (Nhân vật - Character) $\to$ `AiStoryEntityType.CHARACTER`
2. `势力` / `宗门` (Thế lực / Tông môn - Faction) $\to$ `AiStoryEntityType.FACTION`
3. `功法` / `秘籍` (Công pháp / Kỹ năng - Technique) $\to$ `AiStoryEntityType.TECHNIQUE`
4. `地名` / `秘境` (Địa danh / Bản đồ - Location) $\to$ `AiStoryEntityType.LOCATION`
5. `丹药` / `法宝` (Đan dược / Pháp bảo - Item/Artifact) $\to$ `AiStoryEntityType.ITEM`
6. `境界` (Cảnh giới tu vi - Cultivation Level) $\to$ `AiStoryEntityType.REALM`

### 3. Direct Relationship Extraction (2-Stage Pointer)
- **Giai đoạn 1:** Trích xuất thực thể chủ thể (Head Entity), ví dụ: `萧炎` (Tiêu Viêm).
- **Giai đoạn 2:** Truy vấn quan hệ phụ thuộc có điều kiện:
  - Prompt: `萧炎的师徒` (Sư đồ của Tiêu Viêm) $\to$ Output: `药老` (Dược Lão) $\implies$ Quan hệ `MASTER_DISCIPLE`.
  - Prompt: `萧炎的伴侣` (Đạo lữ của Tiêu Viêm) $\to$ Output: `萧薰儿` (Tiêu Huân Nhi) $\implies$ Quan hệ `ROMANCE`.
  - Prompt: `萧炎的敌对` (Kẻ thù của Tiêu Viêm) $\to$ Output: `魂殿` (Hồn Điện) $\implies$ Quan hệ `ENEMY`.
  - Prompt: `萧炎的宗门` (Tông môn của Tiêu Viêm) $\to$ Output: `迦南学院` (Già Nam Học Viện) $\implies$ Quan hệ `MEMBER_OF`.

## Requirements

### Functional
- [x] Xây dựng `UieMicroTokenizer.kt`:
  - Đọc `vocab.txt` từ model package trong bộ nhớ máy.
  - Xử lý Unicode CJK, WordPiece subword split, padding, attention mask.
- [x] Xây dựng `UieMicroOnnxEngine.kt`:
  - Khởi tạo ONNX `OrtSession` với `OrtSession.SessionOptions`:
    * `setInterOpNumThreads(2)`, `setIntraOpNumThreads(2)`
    * Bật `OrtSession.SessionOptions.OptLevel.ALL_OPT`
  - Thực thi suy luận nhị phân Pointer Start/End và Span decoding.
  - Batching suy luận các đoạn văn bản (chunk 512 tokens với overlap 64 tokens).
- [x] Mở rộng `AnalyzeDownloadedEntitiesUseCase.kt`:
  - Tích hợp `UieMicroOnnxEngine` vào pipeline phân tích chương tải về.
  - Lưu kết quả bóc tách vào Room Database (`AiTranslationStoryEntity`, `AiTranslationStoryRelationship`).
  - Hỗ trợ khử trùng lặp và tính toán tần suất xuất hiện theo từng chương.

### Non-Functional
- [x] **Tốc độ:** Quét 1 chương truyện (~3.000 chữ Hán) dưới 150ms trên CPU di động (Snapdragon 7/8 series, Dimensity 8000+).
- [x] **Bộ nhớ:** RAM tiêu thụ tối đa của engine $\le 80\text{MB}$, giải phóng session khi không sử dụng.
- [x] **Độ ổn định:** Không làm block UI thread, chạy hoàn toàn trong `Dispatchers.Default` với flow báo cáo tiến độ `%`.

## Implementation Steps
1. [x] Cài đặt `io.legado.app.model.nlp.UieMicroTokenizer` và viết Unit Test xác thực việc mã hóa câu tiếng Trung.
2. [x] Cài đặt `io.legado.app.model.nlp.UieMicroOnnxEngine` và viết test suy luận với mock/fixture ONNX tensor.
3. [x] Cập nhật `AnalyzeDownloadedEntitiesUseCase` để ưu tiên engine UIE cục bộ khi gói model đã tải về.
4. [x] Viết Unit Test `UieMicroOnnxEngineTest` kiểm tra trích xuất mẫu một đoạn chương truyện kinh điển.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/model/nlp/UieMicroTokenizer.kt`
- `app/src/main/java/io/legado/app/model/nlp/UieMicroOnnxEngine.kt`
- `app/src/main/java/io/legado/app/domain/usecase/AnalyzeDownloadedEntitiesUseCase.kt`
- `app/src/test/java/io/legado/app/model/nlp/UieMicroOnnxEngineTest.kt`
