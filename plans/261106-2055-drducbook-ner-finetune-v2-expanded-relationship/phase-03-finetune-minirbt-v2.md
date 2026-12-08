# Phase 03: MiniRBT-h288 NER Fine-Tune v2

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Tiến hành Fine-tune mô hình MiniRBT-h288 trên bộ dữ liệu mở rộng v2, áp dụng kỹ thuật tối ưu hóa tiên tiến (Label Smoothing, Learning Rate Warmup, Weighted Cross-Entropy Loss) để đạt độ chính xác cao trên cả 9 danh mục thực thể.

## Requirements
### Functional
1. **Chiến lược Huấn luyện (Training Strategy)**:
   - Tiếp tục Fine-tune từ checkpoint tốt nhất `models/drduc_minirbt_ner_v1` (hoặc khởi tạo với warmup từ base).
   - Epochs: 4 - 5 epochs với early stopping nếu validation F1 hội tụ.
   - Batch size: 32 hoặc 64.
   - Optimizer: AdamW, learning rate $3 \times 10^{-5}$ với Linear Scheduler warmup 10%.
   - Loss function: CrossEntropyLoss với `ignore_index=-100` và Label Smoothing = 0.05.
2. **Tiêu chuẩn Hội tụ**:
   - Validation F1 trên toàn bộ 9 danh mục $\ge 95\%$.
   - F1 riêng của các danh mục khó (`FAC`, `ITM`, `SKI`, `ART`) $\ge 90\%$.

## Implementation Steps
1. Nâng cấp script huấn luyện `scripts/ai/ner/train_minirbt_ner.py`.
2. Huấn luyện mô hình và lưu checkpoint tốt nhất vào `models/drduc_minirbt_ner_v2/`.
3. Đánh giá Confusion Matrix và Classification Report chi tiết qua seqeval.

## Files to Create/Modify
- `scripts/ai/ner/train_minirbt_ner.py` - Script huấn luyện PyTorch
- `models/drduc_minirbt_ner_v2/model.safetensors` - Trọng số mô hình sau Fine-tune
- `models/drduc_minirbt_ner_v2/config.json` - Cấu hình mô hình

## Test Criteria
- [ ] Huấn luyện thành công không có lỗi OOM hoặc gradient explosion.
- [ ] Macro F1 $\ge 95\%$ trên tập kiểm thử validation.
