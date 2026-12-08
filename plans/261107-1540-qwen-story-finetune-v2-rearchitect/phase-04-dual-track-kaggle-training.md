# Phase 04: Dual-Track Kaggle Training Engine Architecture

Status: ⬜ Pending  
Dependencies: Phase 01, Phase 02, Phase 03

---

## 1. Objective

Triển khai quy trình huấn luyện tự động **Dual-Track (Track A: 0.5B và Track B: 1.5B)** trên nền tảng Kaggle GPU Tesla T4 (16GB VRAM, Free Tier). Tự động hoá từ giai đoạn nạp dữ liệu, huấn luyện Q-LoRA, merge trọng số và xuất khẩu trực tiếp sang mô hình **MNN INT4 Block-64**.

---

## 2. So Sánh Hai Track Huấn Luyện

| Tiêu chí | Track A (Qwen 2.5 0.5B Story) | Track B (Qwen 2.5 1.5B Story) |
|---|:---:|:---:|
| **Base Model** | `Qwen/Qwen2.5-0.5B-Instruct` | `Qwen/Qwen2.5-1.5B-Instruct` |
| **Số lượng tham số** | 490 Triệu (354M non-embed) | 1.54 Tỷ tham số |
| **Dung lượng MNN INT4** | **~265 MB** | **~850 MB** |
| **RAM tiêu thụ khi chạy** | **~380 MB** (Cực nhẹ) | **~700 MB** (Tầm trung) |
| **Tốc độ sinh (CPU)** | **12 - 16 TPS** | **7 - 10 TPS** |
| **Khả năng ngữ pháp** | Tốt trên câu chuẩn, cần neo | **Tuyệt vời, không thể sụp đổ** |
| **Thiết bị hướng tới** | Android 3GB - 4GB RAM, máy yếu | Android 6GB - 12GB RAM, PC/Laptop |

---

## 3. Cấu Hình Huấn Luyện Trên Kaggle Tesla T4 (16GB VRAM)

```mermaid
flowchart LR
    Dataset["50k Pure 5-Lang Corpus"] --> SFT["SFTTrainer + Completion Masking"]
    subgraph KaggleT4["Kaggle GPU Tesla T4 (16GB)"]
        SFT --> TrackA["Track A: 0.5B (VRAM 5.5GB)"]
        SFT --> TrackB["Track B: 1.5B (VRAM 9.5GB)"]
    end
    TrackA --> MNN_A["MNN INT4 0.5B (265MB)"]
    TrackB --> MNN_B["MNN INT4 1.5B (850MB)"]
```

### 3.1. Thiết Lập VRAM & Batching
- **Track A (0.5B):**
  - `per_device_train_batch_size = 4`
  - `gradient_accumulation_steps = 4` (Effective batch size = 16)
  - `max_seq_length = 1024`
  - Ước tính VRAM đỉnh: ~5.5 GB / 16 GB.
  - Thời gian huấn luyện (1 epoch ~50k mẫu): ~2.5 - 3.0 giờ.
- **Track B (1.5B):**
  - `per_device_train_batch_size = 2`
  - `gradient_accumulation_steps = 8` (Effective batch size = 16)
  - `max_seq_length = 1024`
  - Ước tính VRAM đỉnh: ~9.5 GB / 16 GB.
  - Thời gian huấn luyện (1 epoch ~50k mẫu): ~4.0 - 5.0 giờ (vừa vặn trong giới hạn 9 giờ liên tục của Kaggle Free).

---

## 4. Pipeline Script: `train_v2.py`

Script huấn luyện mới giải quyết triệt để các lỗi của v1:
1. **Dynamic Collator:** Sử dụng `DataCollatorForCompletionOnlyLM(response_template="<|im_start|>assistant\n")`.
2. **Strict SFTConfig Init:** Khắc phục lỗi `warmup_ratio` và `dataset_text_field` cũ bằng cách tách biệt tham số huấn luyện chuẩn.
3. **Automated Export Chain:**
   - Sau khi kết thúc training, tự động gọi `peft_model.merge_and_unload()`.
   - Lưu model FP16 ra thư mục `merged_model/`.
   - Gọi `llmexport` của MNN để chuyển đổi trực tiếp sang `llm.mnn` và `llm.mnn.weight` (INT4, Block 64).
   - Tự động đóng gói ZIP kèm `mnn_config.json` chỉ định `tokenizer_file: tokenizer.mtok` (loại bỏ lỗi thiếu file tokenizer.txt cũ).

---

## 5. Test Criteria & Acceptance
- [ ] Script `train_v2.py` chạy trơn tru cả 2 chế độ `--model_size 0.5b` và `--model_size 1.5b`.
- [ ] VRAM tiêu thụ không vượt quá 12 GB trên Kaggle T4.
- [ ] File ZIP MNN xuất xưởng hoàn chỉnh, tải về giải nén và nạp trực tiếp được trên MNN C++ runtime mà không phát sinh lỗi.
