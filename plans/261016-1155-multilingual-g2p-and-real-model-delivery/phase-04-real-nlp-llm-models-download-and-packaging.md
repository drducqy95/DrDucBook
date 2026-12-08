# Phase 04: Tải Về & Đóng Gói Model Thật NLP UIE-Micro & Qwen2.5/RWKV

## 1. Mục Tiêu
- Thay thế các mock test package bằng **file mô hình thật 100%**:
  1. **UIE-Micro / NER ONNX Model Thật**: Trích xuất thực thể 9 nhóm và quan hệ nhanh chóng trên mobile (CPU 3-5ms/câu).
  2. **Qwen2.5-0.5B-Instruct ONNX CPU INT4 Thật**: Phục vụ suy luận dòng thời gian, thiết lập thế giới và dịch thuật bổ trợ.
  3. **RWKV-6-World ONNX Model Thật**: Mô hình Linear RNN tiết kiệm RAM $O(1)$.
- Đóng gói chuẩn cấu trúc runtime cho `NlpModelRegistry`.

---

## 2. Thiết Kế Chi Tiết

### 2.1. Nguồn Tải Trực Tiếp (Hugging Face Official Repositories)
1. **UIE-Micro / MiniRBT NER Model**:
   - Kho: `Casually/uie-micro` hoặc ONNX converted UIE/MiniRBT.
   - Files: `model.onnx`, `vocab.txt`, `config.json`.
2. **Qwen2.5-0.5B-Instruct ONNX**:
   - Kho: `onnx-community/Qwen2.5-0.5B-Instruct-ONNX`.
   - Files: `onnx/model_q4.onnx` (lượng tử hóa INT4 tối ưu cho CPU mobile), `tokenizer.json`, `config.json`, `generation_config.json`, `vocab.json`.
3. **RWKV-World Model**:
   - Kho: `BlinkDL/rwkv-5-world` hoặc `BlinkDL/rwkv-6-world`.
   - Files: ONNX converted model hoặc GGUF / ONNX INT4 runtime.

### 2.2. Cấu Trúc Gói Tải `.zip`
1. `legado-nlp-uie-micro-zh-onnx.zip`:
   - `model.onnx`
   - `vocab.txt`
   - `manifest.json` (schema 9 nhóm thực thể + 13 quan hệ)
2. `legado-llm-qwen25-05b-onnx.zip`:
   - `model.onnx`
   - `tokenizer.json`
   - `genai_config.json`
   - `manifest.json`
3. `legado-llm-rwkv6-04b-onnx.zip`:
   - `model.onnx`
   - `tokenizer.json`
   - `manifest.json`

### 2.3. Tự Động Hóa Download & Đóng Gói
- Viết script Python `tools/nlp/download_real_nlp_llm_models.py`:
  - Tải tự động các file ONNX thật, tokenizer, config từ Hugging Face.
  - Tính checksum SHA-256 thật và kích thước byte.
  - Đóng gói thành `.zip` đặt tại `build/nlp_packages/`.

---

## 3. Deliverables
- `tools/nlp/download_real_nlp_llm_models.py`
- Các file zip hoàn chỉnh trong `build/nlp_packages/`
- Checksum SHA-256 và sizeBytes thực tế
