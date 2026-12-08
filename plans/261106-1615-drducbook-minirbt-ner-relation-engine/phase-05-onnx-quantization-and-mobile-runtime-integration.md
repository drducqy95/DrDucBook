# Phase 05: ONNX INT8 Quantization & Android Mobile Integration

Status: ⬜ Pending
Dependencies: Phase 03, Phase 04

## Objective
Chuyển đổi mô hình PyTorch `drduc_minirbt_ner_v1` sang định dạng ONNX INT8 và MNN tối ưu cho thiết bị di động, tích hợp hoàn chỉnh vào kiến trúc Clean Architecture của DrDucBook:
1. Export PyTorch -> ONNX với dynamic axes (`batch_size`, `seq_len`).
2. Lượng tử hóa INT8 (Dynamic Quantization) giảm kích thước từ ~48MB xuống **~12MB** (hoặc ~3.8MB MNN) với độ suy giảm F1 $< 0.8\%$.
3. Xây dựng `DrDucNerOnnxEngine` chạy trực tiếp trên `ai.onnxruntime:onnxruntime-android:1.27.0` (ARM NEON / NNAPI).
4. Tích hợp trực tiếp vào Use Case bóc tách thực thể `AnalyzeDownloadedEntitiesUseCase`, liên kết với từ điển QuickDictionary và Story Memory Screen.

## Requirements

### Functional
- [ ] Export script:
  - Input: `input_ids` $[B, S]$, `attention_mask` $[B, S]$.
  - Output: `logits` $[B, S, 19]$.
  - ONNX Opset: 17 hoặc 18.
- [ ] Quantization:
  - ONNX Runtime Dynamic Quantization (Uint8/Int8 weights, Float32 activations).
  - Hoặc MNN Converter (`MNNConvert -f ONNX --modelFile drduc_ner.onnx --MNNModel drduc_ner.mnn --bizCode MNN --weightQuantBits 8`).
- [ ] Mobile Engine:
  - `DrDucNerEngine`: Quản lý lifecycle Session của ONNX Runtime (singleton, thread-safe, auto-release).
  - WordPiece Tokenizer trên Android: Sử dụng `vocab.txt` (21,128 tokens) nạp từ `assets/` hoặc storage.
  - Sliding Window: Tự động chia văn bản chương thành các cửa sổ 192 tokens với overlap 16 tokens để không bị đứt đoạn tên thực thể ở biên.
  - Ngưỡng phân loại động: Cho phép người dùng tùy chỉnh `threshold_name` (mặc định 0.7) và `threshold_term` (mặc định 0.5) trong Settings.
- [ ] Tích hợp giao diện:
  - Cập nhật màn hình `EntityAnalysisScreen` hiển thị 9 badges màu tương ứng 9 danh mục của `EntityCategory`.
  - Nút chuyển nhanh thực thể đã quét vào QuickDictionary (`QuickDictionaryType.NAME` hoặc `TERM`) hoặc Story Memory.

### Non-Functional
- [ ] Kích thước model sau đóng gói: $\le 12$ MB (ONNX INT8) hoặc $\le 4$ MB (MNN).
- [ ] Tốc độ suy luận trên CPU điện thoại (ARMv8 Cortex-A55 / A78): $\le 5$ ms / chunk 192 tokens.
- [ ] Mức chiếm RAM khi inference: $\le 35$ MB (không gây OOM ngay cả trên máy 2GB-3GB RAM).

## Implementation Steps
1. [ ] Viết script `export_onnx_and_quantize.py` xuất file `drduc_minirbt_ner_int8.onnx` và `drduc_minirbt_ner.mnn`.
2. [ ] Viết script benchmark so sánh độ chính xác và tốc độ giữa PyTorch FP32, ONNX FP32 và ONNX INT8.
3. [ ] Xây dựng class `DrDucNerOnnxEngine.kt` trong `help/nlp/` sử dụng `OrtEnvironment` và `OrtSession`.
4. [ ] Viết bộ `FastWordPieceTokenizer.kt` tối ưu trên Android cho tiếng Trung.
5. [ ] Kết nối `DrDucNerOnnxEngine` vào `AnalyzeDownloadedEntitiesUseCase.kt` và DI Koin module.

## Files to Create/Modify
- `scripts/ai/ner/export_onnx_and_quantize.py` - Script export & quantization.
- `app/src/main/java/io/legado/app/help/nlp/DrDucNerOnnxEngine.kt` - Runtime engine trên Android.
- `app/src/main/java/io/legado/app/help/nlp/FastWordPieceTokenizer.kt` - Tokenizer WordPiece siêu tốc.
- `app/src/main/java/io/legado/app/domain/usecase/AnalyzeDownloadedEntitiesUseCase.kt` - Cập nhật dùng model mới.
- `app/src/main/java/io/legado/app/di/appModule.kt` - Đăng ký DI cho NER engine.

## Test Criteria
- [ ] ONNX model chạy trơn tru trên `ai.onnxruntime:onnxruntime-android:1.27.0`.
- [ ] Độ trễ đo được trên giả lập LDPlayer / thiết bị thật $\le 6$ ms / câu.
- [ ] Không có memory leak sau 100 lần gọi inference liên tiếp.

---
Next Phase: [Phase 06 - Verification, Benchmark & Runtime Testing](phase-06-testing-benchmarking-and-verification.md)
