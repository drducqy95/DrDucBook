# Phase 03: LoRA & Hyperparameter Tuning (Anti-Collapse & Stability)

Status: ⬜ Pending
Dependencies: Phase 02

## Objective
Hiệu chỉnh siêu tham số huấn luyện LoRA và cơ chế điều khiển gradient nhằm bảo toàn không gian biểu diễn ngôn ngữ của mô hình nền, ngăn chặn hiện tượng phá hủy tri thức pre-trained.

## Requirements

### Functional
- [ ] Cân chỉnh LoRA Configuration:
  - Giảm rank từ $r=32$ xuống $r=16$.
  - Tỷ lệ $\alpha=32$ ($\alpha/r = 2.0$, giữ độ phóng đại ổn định).
  - LoRA dropout = 0.05.
  - Phủ 7 modules: `q_proj, k_proj, v_proj, o_proj, gate_proj, up_proj, down_proj`.
- [ ] Tối ưu hóa Training Arguments:
  - `learning_rate: 2.0e-5` (thay vì $5\times 10^{-5}$ hoặc $1\times 10^{-4}$).
  - `lr_scheduler_type: cosine` với `warmup_ratio: 0.06`.
  - `weight_decay: 0.05` để kiểm soát độ lệch trọng số.
  - `max_grad_norm: 1.0` để chống nổ gradient.
  - `gradient_accumulation_steps: 4`, `per_device_train_batch_size: 4` (effective batch size: 16).
  - `num_train_epochs: 1`.
- [ ] Tích hợp Early Stopping Callback:
  - Theo dõi `eval_loss`. Nếu loss huấn luyện giảm xuống dưới mức bất thường ($< 0.65$), kích hoạt cảnh báo overfit và checkpoint tối ưu.

## Implementation Steps
1. Soạn thảo file cấu hình `configs/qwen_05b_story_v3.yaml`.
2. Soạn thảo file cấu hình `configs/qwen_15b_story_v3.yaml`.
3. Tích hợp `EarlyStoppingCallback` và `LoggingCallback` trong `train_v3.py`.

## Files to Create/Modify
- `tools/finetune_qwen_kaggle/configs/qwen_05b_story_v3.yaml` - Cấu hình v3 cho 0.5B.
- `tools/finetune_qwen_kaggle/configs/qwen_15b_story_v3.yaml` - Cấu hình v3 cho 1.5B.

## Test Criteria
- [ ] Đường cong Loss duy trì trong khoảng tự nhiên $1.2 \rightarrow 1.8$ ở giai đoạn đầu và $0.8 \rightarrow 1.1$ ở giai đoạn hội tụ, tuyệt đối không sụp đổ về mức $0.0001$.

---
Next Phase: [phase-04-kaggle-dual-track-training.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261108-1045-qwen-story-finetune-v3-pipeline-hardening/phase-04-kaggle-dual-track-training.md)
