# Phase 05: Tải Về Các Model Trong Kế Hoạch Huấn Luyện (HFL, BAAI, RWKV)

## 1. Mục Tiêu
- Tải về đầy đủ các trọng số gốc (weights, config, tokenizer) của các mô hình phục vụ cho pipeline huấn luyện & fine-tuning:
  1. **HFL MiniRBT**: `hfl/minirbt-h256` (41.5 MB `pytorch_model.bin` + `config.json` + `vocab.txt`) phục vụ chưng cất tri thức (Knowledge Distillation) sang 12MB ONNX NER/RE cho mobile.
  2. **BAAI Model**: `BAAI/bge-small-zh-v1.5` (95.8 MB `model.safetensors` + config) phục vụ mở rộng tokenizer (+7k subwords tiếng Việt) và fine-tune embedding/translation.
  3. **RWKV-5-World Base Model**: `BlinkDL/rwkv-5-world` (`RWKV-5-World-0.1B-v1-20230803-ctx4096.pth` 385 MB) phục vụ huấn luyện LoRA phong cách dịch tiên hiệp.
- Lưu trữ trong thư mục chuyên trách `tools/training/base_models/`.

---

## 2. Nguồn Tải & Đặc Tả

### 2.1. HFL MiniRBT-h256
- Nguồn: Hugging Face `hfl/minirbt-h256`
- Files tải về:
  - `pytorch_model.bin` (41.5 MB)
  - `config.json`
  - `vocab.txt`
- Thư mục lưu: `tools/training/minirbt/base_weights/`

### 2.2. BAAI bge-small-zh-v1.5
- Nguồn: Hugging Face `BAAI/bge-small-zh-v1.5`
- Files tải về:
  - `model.safetensors` (95.8 MB)
  - `config.json`
  - `tokenizer.json`
  - `vocab.txt`
- Thư mục lưu: `tools/training/baai/base_weights/`

### 2.3. RWKV-5-World-0.1B
- Nguồn: Hugging Face `BlinkDL/rwkv-5-world`
- Files tải về:
  - `RWKV-5-World-0.1B-v1-20230803-ctx4096.pth` (385.6 MB)
- Thư mục lưu: `tools/training/rwkv/base_weights/`

### 2.4. Tự Động Hóa
- Script Python: `tools/training/download_training_base_models.py`
  - Kiểm tra file đã tồn tại hay chưa trước khi tải (tránh tải lại trùng lặp).
  - Streaming download với thanh tiến trình.
  - Kiểm tra kích thước byte để đảm bảo toàn vẹn.

---

## 3. Deliverables
- `tools/training/download_training_base_models.py`
- Các file mô hình gốc trong `tools/training/*/base_weights/`
