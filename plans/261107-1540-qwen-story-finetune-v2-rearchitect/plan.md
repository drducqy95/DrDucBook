# Plan: Qwen Story Fine-Tune v2 (Rearchitect, Pure 5-Language Corpus & Anti-Collapse Pipeline)

Created: 2026-11-07T15:40:00+07:00  
Status: 🟡 In Progress  
Milestone: P189  
Author: Trinity Logic Architect  

---

## 1. Overview & Problem Diagnosis

Thực nghiệm dịch 10 chương thực tế tác phẩm *Chủ Thần Đại Đạo* trên mô hình `Qwen 2.5 0.5B Story MNN INT4` (v1) cho thấy mô hình bị **sụp đổ năng lực nghiêm trọng (Model Collapse)**:
1. **Lai tạp tiếng Anh / Code-switching tràn lan:** Câu dịch tiếng Việt bị chêm từ và cụm tiếng Anh do nhiễm chéo tập dữ liệu En-Vi 13k mẫu trong mô hình 0.5B siêu nhỏ.
2. **Nhại lại prompt & Glossary:** Mô hình sinh ra các dòng chỉ thị `Tề Tĩnh => TP Trần Bình`, `翻译为流畅越南语...` do Loss tính trên toàn bộ sequence (không mask prompt).
3. **Sót chữ Hán ở các câu phức dài:** Câu văn dài trên 50 ký tự chỉ thay thế được tên riêng trong Glossary, vị ngữ/trạng từ phía sau giữ nguyên chữ Hán do dataset v1 toàn câu ngắn cụt ngủn 1 dòng.
4. **Mất khả năng sinh câu văn tự nhiên:** Mô hình lặp token khi gặp bế tắc và mất khả năng suy luận cơ bản (Catastrophic Forgetting).

### Mục Tiêu V2:
- **Cắt tỉa ngôn ngữ:** Chỉ hỗ trợ **5 ngôn ngữ trọng tâm**: Anh (En), Trung (Zh), Việt (Vi), Nhật (Ja), Hàn (Ko). Cắt sạch mọi dữ liệu tạp lai.
- **Dataset dài & chuyên sâu:** Xây dựng ngữ liệu đoạn văn dài (80 - 250 ký tự Hán / 50 - 150 từ tiếng Anh) với độ phủ toàn diện cho **Trung - Việt** và **Anh - Việt**, bổ sung cơ bản **Nhật - Việt** và **Hàn - Việt**.
- **Chống sụp đổ năng lực (Anti-Collapse Pipeline):** Triển khai `DataCollatorForCompletionOnlyLM` (mask -100 toàn bộ prompt), giữ neo 10% dữ liệu gốc tổng quát (General Knowledge Anchor), cân bằng LoRA $r=16/32$, $\alpha=32/64$, LR cosine decay.
- **Tập trung 3 tác vụ lõi:** Cắt bỏ hoàn toàn code, math, json schema; chỉ phục vụ **Dịch thuật**, **Đọc hiểu** và **Tóm tắt văn bản**.
- **Hỗ trợ Dual-Track:** Huấn luyện đồng thời bản **0.5B** (siêu nhẹ, RAM 380MB) và **1.5B** (mạnh mẽ, bền bỉ, không thể sụp đổ, RAM 700MB).

---

## 2. Tech Stack & Environment

- **Base Models:**
  - Track A: `Qwen/Qwen2.5-0.5B-Instruct` (354M non-embed params)
  - Track B: `Qwen/Qwen2.5-1.5B-Instruct` (1.54B params)
- **Training Engine:** PyTorch 2.5, HuggingFace Transformers 4.49+, TRL 0.15+, PEFT (LoRA/Q-LoRA).
- **Execution Platform:** Kaggle KRun Automation (NVIDIA Tesla T4 16GB, Free Tier, non-interactive batch script).
- **Inference Runtime:** Native C++ Alibaba MNN LLM Engine (INT4 Block-64, AVX2 x86_64 / ARM64 NEON).
- **Target Deployment:** Legado Android App (DrDuc AI Translation Provider & Offline MNN Engine).

---

## 3. Phases Breakdown

| Phase | Tên Giai Đoạn | Trạng Thái | Tiến Độ | Nhiệm Vụ Trọng Tâm |
|:---:|---|:---:|:---:|---|
| **01** | [Dataset Purge & Long-Context Corpus](phase-01-dataset-purge-and-long-context.md) | 🟡 In Progress | 20% | Cắt tỉa 5 ngôn ngữ, tạo 50k mẫu văn đoạn dài cho En-Vi, Zh-Vi, Ja-Vi, Ko-Vi |
| **02** | [Pipeline Anti-Collapse Architecture](phase-02-pipeline-anti-collapse-architecture.md) | ⬜ Pending | 0% | Completion-Only Masking Loss, Anchor Data Replay, LoRA Hyperparameters cân bằng |
| **03** | [Feature Pruning & Core Task Focus](phase-03-feature-pruning-and-core-task-focus.md) | ⬜ Pending | 0% | Loại bỏ code/math/json; Chuẩn hóa Chat Template cho Dịch - Đọc hiểu - Tóm tắt |
| **04** | [Dual-Track Kaggle Training Engine](phase-04-dual-track-kaggle-training.md) | ⬜ Pending | 0% | Viết script train v2, đóng gói Kaggle KRun và train tự động Track A (0.5B) + Track B (1.5B) |
| **05** | [Runtime MNN Hardening & Verification](phase-05-runtime-mnn-hardening-and-verification.md) | ⬜ Pending | 0% | Stop tokens, repetition penalty 1.15, Sliding Context, tái thẩm định trên 10 chương thực tế |

---

## 4. Quick Commands

- Khởi động Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ: `/save-brain`
