# Plan: Mobile NLP Architecture for Story Memory, Relationships, Timeline, World Building & Translation

Created: 2026-10-16T08:15:00+07:00
Updated: 2026-10-16T09:20:00+07:00
Status: 🟡 In Progress
Feature: Mobile Local NLP & LLM Integration (Immediate Out-of-the-box Deployment + Fine-Tuning & Distillation Pipeline)

## Overview
Xây dựng lộ trình 2 giai đoạn chiến lược theo chỉ đạo:
1. **Giai đoạn 1 (Triển khai dùng được ngay):** Kết nối ngay các bộ mô hình có sẵn đã được kiểm chứng hoạt động trực tiếp (Zero-shot / Ready Checkpoints) vào các tác vụ thiết kế:
   - **Quét thực thể (NER):** `PaddleNLP/uie-micro-zh` (ONNX INT8 ~24MB) chạy trực tiếp trên `onnxruntime-android:1.27.0`.
   - **Sinh relationship (Quan hệ trực tiếp):** `PaddleNLP/uie-micro-zh` schema prompt (Sư đồ, Đạo lữ, Tông môn, Thù địch).
   - **Timeline, World Building & Dịch thuật:** `onnx-community/Qwen2.5-0.5B-Instruct` (INT4 ONNX ~320MB) cho máy $\ge 6\text{GB}$ RAM; `RWKV-6-World-0.4B` (Linear RNN $O(1)$ RAM ~240MB) cho máy RAM thấp.
   - Hợp nhất toàn bộ vào `AnalyzeDownloadedEntitiesUseCase`, `TranslationStoryMemoryUseCase`, `LocalAiTranslationGateway`.
2. **Giai đoạn 2 (Huấn luyện chuyên biệt & Tinh chỉnh sâu):** Xây dựng quy trình tự động huấn luyện (Training & Distillation Recipes) nhằm nâng cao chất lượng và tối ưu hóa kích thước siêu nhẹ cho riêng truyện tiên hiệp / kiếm hiệp:
   - **HFL `minirbt-h288` (12.3M params):** Dùng LLM Silver Label Distillation (50k mẫu) huấn luyện thành model bóc tách thực thể & quan hệ siêu nén **~12MB ONNX**, độ trễ 3ms trên mobile.
   - **BAAI `Aquila-135M`:** Mở rộng từ điển tiếng Việt (Tokenizer Extension 49k $\to$ 56k) + Continual Pre-training + Zh-Vi SFT thành model dịch chuyên biệt siêu nhẹ **~85MB ONNX** cho máy 2GB - 3GB RAM.
   - **RWKV-6 LoRA:** Fine-tune 50k cặp câu song ngữ truyện để trau chuốt văn phong tiên hiệp tiếng Việt mà không cần sửa từ điển.

## Tech Stack & Hardware Constraints
- **Inference Runtime:** `ai.onnxruntime:onnxruntime-android:1.27.0` (Native C++, Zero extra footprint, ARM NEON/NNAPI)
- **Domain & Data Layer:**
  - `AiTranslationStoryEntity`, `CharacterProfileDetails`, `AiTranslationStoryRelationship`, `AiTranslationWorldEntry`, `AiTranslationStoryTimeline`, `AiTranslationStoryAnalysis`
  - `AnalyzeDownloadedEntitiesUseCase`, `TranslationStoryMemoryUseCase`, `LocalAiTranslationGateway`
- **Asset Hub:** `ExternalAssetCatalog` & `AssetDeliveryScreen` qua HuggingFace `Drduc/Legadofork`

## Phases

### GIAI ĐOẠN 1: TRIỂN KHAI DÙNG NGAY (IMMEDIATE OUT-OF-THE-BOX DEPLOYMENT)
| Phase | Name | Focus | Status | Progress |
|---|---|---|---|---|
| 01 | Asset Catalog & Runtime Readiness | Đưa các model dùng ngay lên Hub (`uie-micro-zh` ONNX 24MB, `qwen2.5-0.5b` ONNX 320MB, `rwkv-6-world` 240MB), kiểm tra tương thích ONNX Runtime | ⬜ Pending | 0% |
| 02 | Tier 1 Fast Extraction Runtime | Xây dựng `UieMicroOnnxEngine` quét thực thể theo danh mục & quan hệ trực tiếp trong 5-8s/50 chương | ⬜ Pending | 0% |
| 03 | Tier 2 Reasoning & Dual-Use Translation | Triển khai Qwen2.5-0.5B ONNX & RWKV-6 cho Timeline, World Building và Dịch thuật Offline (Pre-cache & Polish) | ⬜ Pending | 0% |
| 04 | Two-Tier UI Integration & Verification | Nâng cấp UI Entity Analyzer, Story Memory Screen, đo đạc RAM/pin và kiểm thử live trên emulator/thiết bị | ⬜ Pending | 0% |

### GIAI ĐOẠN 2: HUẤN LUYỆN CHUYÊN BIỆT & FINE-TUNE (TRAINING & FINE-TUNING PIPELINE)
| Phase | Name | Focus | Status | Progress |
|---|---|---|---|---|
| 05 | HFL MiniRBT Distillation Pipeline | Huấn luyện `minirbt-h288` (12MB ONNX) bóc tách Thực thể & Quan hệ qua LLM Silver Label Distillation 50k mẫu | ⬜ Pending | 0% |
| 06 | BAAI Tokenizer Expansion & RWKV LoRA | Mở rộng Tokenizer Aquila-135M (+7k subwords Việt) + SFT Dịch Trung-Việt (85MB ONNX) và RWKV LoRA 50k mẫu | ⬜ Pending | 0% |

## Quick Commands
- Bắt đầu Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ: `/save-brain`
