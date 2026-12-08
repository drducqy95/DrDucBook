# Phase 05: LoRA Merge, MNN Quantization & Auto-Packaging Pipeline

Status: ⬜ Pending
Dependencies: Phase 04

---

## 1. Objective
Tự động hóa hoàn toàn quy trình hậu huấn luyện (Post-training Pipeline) ngay trên môi trường Kaggle: Hợp nhất (Merge) trọng số LoRA vào Base Model, lượng hóa 4-bit (4-bit block-wise quantization) bằng công cụ chính thức của Alibaba `MNN-LLM`, xuất ra bộ mô hình MNN tương thích 100% với chuẩn `taobao-mnn/Qwen2.5-0.5B-Instruct-MNN` và đóng gói zip để KRun CLI tự động kéo về máy local.

---

## 2. Quy Trình Chuyển Đổi Kỹ Thuật (Conversion Technical Flow)

```mermaid
flowchart TD
    A["Best LoRA Checkpoint<br/>adapter_model.safetensors"] --> B["Base Model<br/>Qwen2.5-0.5B-Instruct"]
    B --> C["Hugging Face Merge<br/>model.merge_and_unload()"]
    C --> D["Full Precision Merged FP16<br/>/kaggle/working/merged_model/"]
    D --> E["Alibaba MNN-LLM Exporter<br/>python -m mnn_llm.export"]
    E --> F["4-bit Block-Wise Quantization<br/>--quant_bit 4 --quant_block 64"]
    F --> G["MNN LLM Artifacts<br/>model.mnn, llm_config.json, tokenizer"]
    G --> H["Zip Archive<br/>qwen2.5-0.5b-story-mnn-v1.zip"]
    H --> I["KRun Auto-Download<br/>Kéo về máy local lập trình viên"]
```

---

## 3. Chi Tiết Thực Hiện

### 3.1. Kịch Bản Merge LoRA (`src/export_mnn.py`)
- Nạp mô hình gốc và trọng số LoRA:
  ```python
  from peft import PeftModel
  from transformers import AutoModelForCausalLM, AutoTokenizer

  base_model = AutoModelForCausalLM.from_pretrained(
      base_model_path,
      torch_dtype=torch.float16,
      device_map="auto"
  )
  peft_model = PeftModel.from_pretrained(base_model, lora_path)
  merged_model = peft_model.merge_and_unload()
  merged_model.save_pretrained(merged_output_path)
  tokenizer.save_pretrained(merged_output_path)
  ```

### 3.2. Lượng Hóa 4-bit và Xuất MNN Binary
- Sử dụng công cụ `llmexport` chính chủ từ Alibaba:
  ```bash
  python -m mnn_llm.export \
    --model_dir /kaggle/working/merged_model \
    --output_dir /kaggle/working/qwen2.5-0.5b-story-mnn \
    --quant_bit 4 \
    --quant_block 64
  ```
- **Thông số kỹ thuật của Artifact xuất ra:**
  * `model.mnn`: Trọng số Transformer được lượng hóa 4-bit đối xứng theo từng khối (block size = 64), kích thước nén chỉ còn **~330 MB - 350 MB** (so với 1.0 GB của FP16).
  * `llm_config.json`: Cấu hình chuyên biệt cho runtime MNN-LLM C++ (thiết lập cơ chế RoPE, KV cache dynamic allocation, attention scale).
  * `tokenizer.txt` / `tokenizer.json`: Từ điển 151.643 tokens của Qwen 2.5.

### 3.3. Tự Động Đóng Gói và Đồng Bộ Qua KRun
- Trong `src/run_pipeline.py`:
  ```python
  import shutil
  import os

  output_dir = "/kaggle/working/output"
  os.makedirs(output_dir, exist_ok=True)
  zip_path = os.path.join(output_dir, "qwen2.5-0.5b-story-mnn-v1")
  shutil.make_archive(zip_path, 'zip', "/kaggle/working/qwen2.5-0.5b-story-mnn")
  print(f"[EXPORT COMPLETED] Archive saved at: {zip_path}.zip")
  ```
- Khi tiến trình Kaggle kết thúc với mã thoát 0 (exit code 0), KRun CLI ở máy local sẽ tự động nhận diện tệp trong thư mục output và tải về máy tính của lập trình viên mà không cần can thiệp thủ công.

---

## 4. Files to Create/Modify
- `tools/finetune_qwen_kaggle/src/export_mnn.py` - Kịch bản merge và export MNN
- `tools/finetune_qwen_kaggle/src/run_pipeline.py` - Kịch bản liên hoàn (Train $\to$ Merge $\to$ Export $\to$ Zip)

---

## 5. Test Criteria
- [ ] Tệp `model.mnn` sinh ra hoàn chỉnh với dung lượng nằm trong khoảng 320 MB - 360 MB.
- [ ] Tệp `llm_config.json` chứa đầy đủ cấu hình hợp lệ của Qwen 2.5.
- [ ] KRun CLI tự động download thành công tệp `qwen2.5-0.5b-story-mnn-v1.zip` về máy local.
