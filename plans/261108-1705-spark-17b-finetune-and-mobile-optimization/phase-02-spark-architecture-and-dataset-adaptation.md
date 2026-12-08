# Phase 02: Spark-X2.6-1.7B Architecture & Dataset Adaptation

Status: ⬜ Pending
Dependencies: Phase 01

## 1. Objective
Thích ứng kiến trúc mạng nơ-ron của `XHToken/Spark-X2.6-1.7B` vào pipeline huấn luyện SFT v3, xử lý các đặc thù:
- Hàm kích hoạt `hidden_act: gelu` (khác với `silu` của LLaMA/Qwen).
- Ma trận chiếu $QKV$ hợp nhất: `q_k_v_proj`.
- Output gating: `headwise_attn_output_gate` và ma trận `g_proj`.
- Tokenizer: 131.072 tokens, bảo tồn token dừng `<｜end▁of▁sentence｜>`.

## 2. Requirements & LoRA Configuration

### 2.1. LoRA Target Modules
Để mô hình Spark 1.7B học sâu sắc ngữ nghĩa văn học mà không bị nghẽn như 0.5B:
- Nâng rank LoRA: $r = 32$, $\alpha = 64$, dropout $0.05$.
- Modules mục tiêu:
  ```yaml
  target_modules:
    - "q_k_v_proj"
    - "out_proj"
    - "g_proj"
    - "gate_proj"
    - "up_proj"
    - "down_proj"
  ```

### 2.2. Training Hyperparameters
- Epochs: **2 Epochs** (đảm bảo mô hình được cập nhật 2 lượt trên 18.000 mẫu thật).
- Learning Rate: $2.0 \times 10^{-5}$ (cosine scheduler với 5% warmup).
- Effective Batch Size: $2 \times 8 = 16$.
- Max Sequence Length: 1.024 tokens.
- Tokenizer: Unpruned (`prune_vocab: false`), giữ nguyên 131.072 tokens.

## 3. Files to Create/Modify
- `tools/finetune_qwen_kaggle/configs/spark_17b_story_v3.yaml` - Cập nhật $r=32$, 2 Epochs.
- `tools/finetune_qwen_kaggle/src/train_spark_v3.py` - Script huấn luyện chuyên biệt cho Spark-X2.6.
