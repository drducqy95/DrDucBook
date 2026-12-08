# Phase 03: MiniRBT 9-Category NER Model Training

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Tiến hành huấn luyện mô hình bóc tách thực thể chuyên biệt của DrDucBook từ checkpoint nền tảng `hfl/minirbt-h288`:
1. Fine-tune kiến trúc `BertForTokenClassification` với 19 nhãn BIO tương ứng 9 danh mục thực thể của DrDucBook.
2. Xử lý mất cân bằng nhãn (Class Imbalance) giữa nhãn `O` (chiếm đa số) và các nhãn thực thể hiếm (`FOREIGN_NAME`, `REALM`).
3. Đánh giá chi tiết hiệu năng mô hình: Micro/Macro F1-score, Precision, Recall trên từng phân loại.

## Requirements

### Functional
- [ ] Load checkpoint `hfl/minirbt-h288` và khởi tạo classification head 19 classes:
  - Hidden size: 288, Number of layers: 6, Attention heads: 6, Max length: 192.
- [ ] Loss Function tối ưu:
  - Weighted Cross Entropy hoặc Focal Loss để phạt nặng các lỗi bỏ sót thực thể (False Negatives).
- [ ] Huấn luyện bằng AdamW optimizer:
  - Learning rate: $3 \times 10^{-5}$ đến $5 \times 10^{-5}$
  - Warmup ratio: 0.1, Linear learning rate decay
  - Batch size: 32 hoặc 64 (FP16 mixed precision)
  - Epochs: 5 - 8 epochs với Early Stopping dựa trên Validation F1.
- [ ] Checkpoint saving & logging:
  - Lưu checkpoint tốt nhất theo metric `eval_f1`.
  - Xuất bảng chi tiết Precision / Recall / F1 cho từng danh mục: `PERSON`, `FOREIGN_NAME`, `FACTION`, `LOCATION`, `REALM`, `SKILL`, `WEAPON_ARTIFACT`, `ITEM_RESOURCE`, `GENERAL_TERM`.

### Non-Functional
- [ ] Macro F1-Score tổng thể: $\ge 88\%$.
- [ ] F1-Score trên `PERSON` và `FACTION`: $\ge 92\%$.
- [ ] Thời gian huấn luyện: $\le 3$ giờ trên 1 GPU phổ thông (RTX 3060/4060/4090).

## Implementation Steps
1. [ ] Xây dựng script `train_minirbt_ner.py` sử dụng Hugging Face `Trainer` hoặc PyTorch Lightning.
2. [ ] Thiết lập bộ metrics đánh giá chuẩn seqeval (Entity-level evaluation: Strict & Partial match).
3. [ ] Chạy huấn luyện thử nghiệm với subset 1,000 mẫu để kiểm tra overfitting và loss convergence.
4. [ ] Chạy full training trên toàn bộ 50,000 mẫu và lưu checkpoint `drduc_minirbt_ner_v1`.
5. [ ] Phân tích ma trận nhầm lẫn (Confusion Matrix) giữa các thực thể liên quan (ví dụ: `SKILL` vs `REALM`, `FACTION` vs `LOCATION`).

## Files to Create/Modify
- `scripts/ai/ner/train_minirbt_ner.py` - Script huấn luyện chính.
- `scripts/ai/ner/evaluate_ner.py` - Script đánh giá seqeval và xuất báo cáo.
- `scripts/ai/ner/config/training_config.yaml` - File cấu hình siêu tham số (hyperparameters).

## Test Criteria
- [ ] Quá trình training hội tụ ổn định, validation loss giảm đều.
- [ ] Đạt Macro F1 $\ge 88\%$ trên tập test độc lập 5,000 mẫu.
- [ ] Lưu trữ thành công checkpoint PyTorch `drduc_minirbt_ner_v1/`.

---
Next Phase: [Phase 04 - Relation Extraction & Honorific Graph Engine](phase-04-relation-extraction-and-honorific-graph-engine.md)
