# Phase 05: ONNX INT8 Export & Multi-Genre Benchmark Comparison

Status: ⬜ Pending
Dependencies: Phase 03, Phase 04

## Objective
Xuất mô hình Fine-tuned v2 sang định dạng ONNX INT8 siêu nhẹ ($\le 12.5$ MB) và tiến hành chạy thực nghiệm benchmark đối chiếu định lượng Before vs After:
1. Đối chiếu trên tập Golden Benchmark Dataset (Ground-truth 3 bối cảnh Cổ đại, Hiện đại, Tây phương).
2. Đối chiếu trên 3 Batch (10 chương, 20 chương, 50 chương) của tiểu thuyết thật 《夜无疆》.

## Requirements
### Functional
1. **Lượng tử hóa INT8**:
   - Xuất ONNX FP32 từ `models/drduc_minirbt_ner_v2`.
   - Áp dụng `quantize_dynamic` sang INT8: Kích thước file $\le 12.5$ MB.
   - Kiểm tra tương thích với ONNX Runtime Android 1.27.0.
2. **Đối chiếu Số liệu Định lượng (Before vs After Comparison Matrix)**:
   - Đo lường Precision, Recall, F1 theo từng nhãn: `PER`, `FOR`, `FAC`, `LOC`, `RLM`, `SKI`, `ART`, `ITM`, `TRM`.
   - Đo lường F1 theo từng bối cảnh thể loại: Cổ đại, Hiện đại, Tây phương.
   - Đo lường số lượng và độ chính xác của các cặp quan hệ xưng hô trong đồ thị (đặc biệt batch nhỏ 10 và 20 chương).
   - Tốc độ suy luận (ms/chunk và ms/chương) trên CPU.

## Implementation Steps
1. Nâng cấp script export `scripts/ai/ner/export_onnx.py`.
2. Chạy `scripts/ai/ner/evaluate_golden_benchmark.py` so sánh checkpoint v1 vs v2.
3. Chạy lại `scripts/ai/ner/run_real_novel_benchmark.py` trên 3 batch và xuất bảng so sánh chi tiết dạng Markdown/JSON.

## Files to Create/Modify
- `models/drduc_minirbt_ner_int8.onnx` - Mô hình INT8 mới
- `docs/specs/benchmark_v1_vs_v2_comparison.json` - Báo cáo số liệu đối chiếu Before vs After
- `docs/specs/benchmark_v1_vs_v2_comparison.md` - Báo cáo định lượng trực quan

## Test Criteria
- [ ] Dung lượng mô hình INT8 $\le 12.5$ MB.
- [ ] Tỷ lệ bóc tách các thực thể hiếm (FAC, FOR, ITM, SKI) tăng trưởng $\ge 50\%$ so với bản v1.
- [ ] Nhận diện chuẩn xác các thực thể hiện đại và tây phương trên Golden Set.
- [ ] Batch 10 chương bóc tách được ít nhất 3-5 cặp quan hệ xưng hô.
