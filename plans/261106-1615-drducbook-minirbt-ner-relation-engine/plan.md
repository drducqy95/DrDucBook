# Plan: DrDucBook MiniRBT-h288 NER & Relationship Honorific Graph Engine

Created: 2026-11-06T16:15:00+07:00
Status: 🟡 In Progress
Milestone: P185

## Overview
Dự án phân tích toàn diện model và thuật toán NER của Vbook, kế thừa ưu điểm siêu nhẹ (3.88 MB MNN, 6 layer transformer) nhưng khắc phục triệt để các hạn chế (chỉ có 4 nhãn thô sơ, không có quan hệ và không có đồ thị xưng hô).
Từ đó, xây dựng quy trình huấn luyện và triển khai mô hình NER & Quan hệ xưng hô chuyên biệt của DrDucBook dựa trên foundation model `hfl/minirbt-h288` (12.3M params):
1. **Quét & Phân loại NER 9 danh mục chuyên sâu của DrDucBook (`EntityCategory`)**: Nhân vật (PERSON), Tên ngoại (FOREIGN_NAME), Thế lực (FACTION), Địa danh (LOCATION), Cảnh giới (REALM), Công pháp (SKILL), Pháp bảo (WEAPON_ARTIFACT), Vật phẩm (ITEM_RESOURCE), Thuật ngữ chung (GENERAL_TERM).
2. **Trích xuất quan hệ & Graph xưng hô đa tầng (`StoryRelationshipCatalog`)**: Phân tích cặp quan hệ (13 loại: Sư đồ, Đạo lữ, Huynh đệ, Tỷ muội, Phụ tử, Mẫu tử, Tổ tôn, Tiền bối, Kẻ thù, Tông môn, Bạn bè, Chủ tớ...), tự động gán cặp xưng hô đối ứng (Appellations/Honorifics), xây dựng đồ thị tương tác nhân vật (`StoryWikiCharacterGraph`) và cập nhật liên tục sau mỗi giai đoạn/chương truyện.
3. **Triển khai siêu tốc & siêu nhẹ trên Android**: Lượng tử hóa INT8 ONNX/MNN, tích hợp trực tiếp vào ONNX Runtime Android 1.27.0 và Clean Architecture của DrDucBook, độ trễ < 5ms/câu, hoạt động 100% offline không cần GPU đám mây.

## Tech Stack & Runtime
- **Foundation Model**: `hfl/minirbt-h288` (Hugging Face, 6 layers, hidden_size=288, vocab_size=21,128)
- **Training Framework**: PyTorch 2.x, Hugging Face Transformers, Datasets, Accelerate, Optimum
- **Distillation Source**: LLM Silver Label Pipeline (Gemini 2.5 / DeepSeek V3 / Qwen 2.5) trên 50,000 trích đoạn tiểu thuyết
- **Mobile Inference**: `ai.onnxruntime:onnxruntime-android:1.27.0` (INT8 Quantized, ARM NEON/NNAPI) và MNN runtime native fallback
- **Domain & Database**: Room DB 114 (`AiTranslationStoryEntity`, `AiTranslationStoryRelationship`, `StoryWikiCharacterGraph`, `EntityCategory`, `StoryRelationshipCatalog`)

## Phases

| Phase | Name | Focus | Status | Progress |
|---|---|---|---|---|
| 01 | Vbook NER Decompilation & Algorithmic Audit | Phân tích chi tiết model MNN, binary `libmnnner.so`, JNI bridge và thuật toán phân loại Vbook | ⬜ Pending | 0% |
| 02 | Dataset & Silver-Label Distillation Pipeline | Xây dựng pipeline gán nhãn 50k mẫu tiểu thuyết: 19 BIO labels + 13 loại quan hệ & xưng hô | ⬜ Pending | 0% |
| 03 | MiniRBT 9-Category NER Model Training | Huấn luyện `minirbt-h288` phân loại 9 danh mục DrDucBook, đánh giá F1-score & Confusion Matrix | ⬜ Pending | 0% |
| 04 | Relation Extraction & Honorific Graph Engine | Xây dựng engine trích xuất quan hệ nhân vật, suy diễn xưng hô và cập nhật đồ thị sau mỗi chương | ⬜ Pending | 0% |
| 05 | ONNX INT8 Quantization & Android Mobile Integration | Xuất ONNX INT8, tối ưu JNI/C++ wrapper, tích hợp vào `AnalyzeDownloadedEntitiesUseCase` | ⬜ Pending | 0% |
| 06 | Verification, Benchmark & Runtime Testing | Đo đạc độ trễ (<5ms), mức tiêu thụ RAM (<30MB), kiểm thử live trên LDPlayer & thiết bị thực tế | ⬜ Pending | 0% |

## Quick Commands
- Start Phase 1: `/code phase-01`
- Check progress: `/next`
- Save brain: `/save-brain`
