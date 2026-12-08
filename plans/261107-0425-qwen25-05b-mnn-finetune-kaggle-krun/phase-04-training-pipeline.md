# Phase 04: LoRA Training & Fine-Tuning Execution Pipeline

Status: ⬜ Pending
Dependencies: Phase 03

---

## 1. Objective
Viết và tối ưu kịch bản huấn luyện **Supervised Fine-Tuning (SFT)** sử dụng kỹ thuật **LoRA (Low-Rank Adaptation)** trên mô hình gốc `Qwen/Qwen2.5-0.5B-Instruct`. Chạy tác vụ huấn luyện trực tiếp trên GPU Tesla T4 (16GB VRAM) của Kaggle thông qua điều phối của KRun CLI, theo dõi đồ thị hàm mất mát (loss) theo thời gian thực tại terminal local.

---

## 2. Thiết Kế Siêu Tham Số (Hyperparameter Blueprint)

| Tham Số | Giá Trị Cấu Hình | Lý Do & Tác Dụng |
|---|---|---|
| **Base Checkpoint** | `Qwen/Qwen2.5-0.5B-Instruct` | Checkpoint gốc PyTorch chính hãng Alibaba |
| **LoRA Rank ($r$)** | `16` | Cân bằng hoàn hảo giữa dung lượng và khả năng học biểu diễn |
| **LoRA Alpha ($\alpha$)** | `32` | Tỉ lệ co giãn $2 \times r$ chuẩn cho độ ổn định gradient |
| **Target Modules** | `q_proj, k_proj, v_proj, o_proj, gate_proj, up_proj, down_proj` | Thích ứng toàn diện trên cả cơ chế Self-Attention và MLP layers |
| **LoRA Dropout** | `0.05` | Chống overfitting trên các thể loại truyện hẹp |
| **Trainable Parameters** | ~7.8M params (~1.5% tổng mô hình) | Cực nhẹ, học nhanh và không làm mất năng lực ngôn ngữ gốc |
| **Max Sequence Length** | `1024` tokens | Đủ bao phủ trọn vẹn 1 đoạn truyện dài + Anchor Dictionary |
| **Per-Device Batch Size** | `8` | Tối ưu dung lượng VRAM (~5.2 GB / 16 GB trên Tesla T4) |
| **Gradient Accumulation** | `4` | Effective Batch Size = $8 \times 4 = 32$ |
| **Learning Rate** | `2e-4` | Mức học chuẩn cho LoRA trên kiến trúc Transformer <1B |
| **LR Scheduler** | `cosine` với 5% warmup steps | Giảm dần tốc độ học mượt mà về cuối chu kỳ |
| **Precision** | `fp16` (hoặc `bf16`) | Tăng tốc tính toán gấp 2.5 lần trên Tensor Cores của Tesla T4 |
| **Optimizer** | `adamw_torch` (hoặc `paged_adamw_8bit`) | Tiết kiệm bộ nhớ trạng thái optimizer |
| **Number of Epochs** | `3` | Đảm bảo mô hình hội tụ tốt mà không bị thoái hóa |
| **Gradient Checkpointing**| `True` | Tiết kiệm bộ nhớ đệm forward pass |

---

## 3. Implementation Steps

1. **Xây dựng `src/dataset.py`:**
   - Đọc dữ liệu JSONL từ thư mục mount `/kaggle/input/legado-story-sft-40k/`.
   - Áp dụng `tokenizer.apply_chat_template()` của Qwen 2.5 với cơ chế đóng gói mask labels (chỉ tính loss trên phần trả lời của Assistant, không tính loss trên System và User prompt).
2. **Xây dựng `src/train.py`:**
   - Nạp mô hình `AutoModelForCausalLM` với `torch_dtype=torch.float16`.
   - Khởi tạo cấu hình `LoraConfig` và bọc mô hình qua `get_peft_model()`.
   - Sử dụng `SFTTrainer` từ thư viện `trl` với các tham số tối ưu hóa nêu trên.
   - Thiết lập `EvaluationCallback` đánh giá validation loss sau mỗi 500 bước.
3. **Quản lý Checkpointing & Early Stopping:**
   - Lưu checkpoint tốt nhất tại `/kaggle/working/checkpoints/best_lora`.
   - Ghi log ra định dạng standard output để KRun bắt và stream trực tiếp về terminal máy phát triển.
4. **Kích hoạt Lệnh Huấn Luyện từ Xa qua KRun:**
   ```bash
   krun run src/train.py --project tools/finetune_qwen_kaggle --gpu T4 --internet
   ```
5. **Theo dõi Tiến Độ:**
   - Đảm bảo training loss giảm đều đặn từ ~2.8 xuống < 1.1 trong suốt 3 epochs.

---

## 4. Files to Create/Modify
- `tools/finetune_qwen_kaggle/src/dataset.py` - Module xử lý dữ liệu và tokenization
- `tools/finetune_qwen_kaggle/src/train.py` - Module huấn luyện chính với SFTTrainer
- `tools/finetune_qwen_kaggle/configs/qwen_05b_lora_story.yaml` - File cấu hình siêu tham số

---

## 5. Test Criteria
- [ ] Script chạy ổn định trên Kaggle GPU mà không xảy ra lỗi CUDA Out-Of-Memory (OOM).
- [ ] Training loss hội tụ rõ rệt sau 3 epochs (< 1.2).
- [ ] LoRA adapter weights được lưu đầy đủ tại thư mục checkpoint (`adapter_model.safetensors`, `adapter_config.json`).
