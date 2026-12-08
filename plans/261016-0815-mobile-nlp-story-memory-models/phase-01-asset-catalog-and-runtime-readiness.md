# Phase 01: Asset Catalog & Runtime Readiness (Immediate Models)

Status: ✅ Completed
Dependencies: None

## Objective
Khai báo, chuẩn hóa và đóng gói các mô hình có thể dùng được ngay (Out-of-the-box / Zero-shot ONNX) vào hệ thống Asset Delivery Hub của Legado, kiểm tra tính tương thích với `ai.onnxruntime:onnxruntime-android:1.27.0` đã có sẵn trong ứng dụng.

## Models to Package & Deploy Immediately
1. **Tier 1 Extractor:** `PaddleNLP/uie-micro-zh` nén ONNX INT8 (~24MB), bao gồm `model.onnx` và `vocab.txt` (30.522 tokens).
2. **Tier 2 High-End LLM:** `onnx-community/Qwen2.5-0.5B-Instruct` nén ONNX INT4 (~320MB), bao gồm `model_int4.onnx`, `tokenizer.json`, `genai_config.json`.
3. **Tier 2 Constant-Memory RNN:** `RWKV/rwkv-6-world-0.4B` nén INT4 (~240MB) với vocab `rwkv_vocab_v20230424` (65.536 tokens).

## Requirements

### Functional
- [x] Cập nhật `ExternalAssetCatalog.kt` bổ sung các Asset Package:
  - `nlp-uie-micro-zh-onnx` (Category: `nlp`, ~24MB)
  - `llm-qwen25-05b-onnx` (Category: `llm`, ~320MB, yêu cầu RAM $\ge 6\text{GB}$)
  - `llm-rwkv6-04b-onnx` (Category: `llm`, ~240MB, hỗ trợ máy RAM $\le 4\text{GB}$)
- [x] Xây dựng script kiểm tra ONNX Runtime Android: Xác nhận các toán tử (Operators) của UIE và Qwen2.5 tương thích 100% với phiên bản runtime 1.27.0 trên cả 2 kiến trúc CPU `arm64-v8a` và `x86_64`.
- [x] Viết script tải trực tiếp từ Hugging Face Hub và đóng gói thành tệp zip chuẩn có SHA-256 checksum phục vụ phân phối.

### Non-Functional
- [x] Quá trình tải và giải nén model vào bộ nhớ trong máy không gây nghẽn UI, hỗ trợ resume khi đứt mạng.
- [x] Toàn bộ pipeline suy luận sử dụng chung `ai.onnxruntime:onnxruntime-android:1.27.0`, không phát sinh thêm thư viện native C++ nào khác.

## Implementation Steps
1. [x] Viết script `tools/nlp/package_ready_models.py` tải các model từ Hugging Face, lượng hóa INT8/INT4 và đóng gói zip.
2. [x] Khai báo các hằng số Asset ID và URI tương ứng trong `app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt`.
3. [x] Viết Unit Test `NlpAssetDeliveryCatalogTest` kiểm tra cấu trúc tệp sau giải nén.

## Files to Create/Modify
- `tools/nlp/package_ready_models.py`
- `app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt`
- `app/src/test/java/io/legado/app/domain/model/NlpAssetDeliveryCatalogTest.kt`
