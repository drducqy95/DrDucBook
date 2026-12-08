# Phase 01: Multi-Genre Golden Benchmark Set Creation

Status: ⬜ Pending
Dependencies: None

## Objective
Xây dựng một bộ dữ liệu kiểm chuẩn vàng (Golden Benchmark Dataset) độc lập và chính xác 100% bao trùm cả 3 đại bối cảnh: **Cổ đại / Tiên hiệp**, **Hiện đại / Đô thị / Khoa huyễn**, và **Tây phương / Ma pháp / Huyền ảo**.

## Requirements
### Functional
1. **Golden NER Dataset (`data/ner/golden_benchmark_ner.json`)**:
   - Tối thiểu 150 đoạn văn mẫu phân bổ đồng đều qua 3 bối cảnh (50 Cổ đại, 50 Hiện đại, 50 Tây phương).
   - Chú thích thủ công chính xác từng span và 9 danh mục: `PER`, `FOR`, `FAC`, `LOC`, `RLM`, `SKI`, `ART`, `ITM`, `TRM`.
   - Đảm bảo đầy đủ các thực thể hiện đại (Tập đoàn, Bệnh viện, Súng đạn, Dị năng) và thực thể tây phương (Tên phiên âm Tây phương `FOR`, Giáo hội, Ma pháp, Thánh kiếm, Ma trượng, Ma tinh).
2. **Golden Relationship Dataset (`data/ner/golden_benchmark_relations.json`)**:
   - Tối thiểu 75 cặp hội thoại / tương tác nhân vật chuẩn thuộc 3 bối cảnh:
     - **Cổ đại (25 cặp)**: Sư đồ, Tông môn, Huynh đệ, Cung đình (Hoàng đế/Vi thần, Nương nương/Thần thiếp, Thái tử).
     - **Hiện đại (25 cặp)**: Sếp/Nhân viên, Tổng tài/Thư ký, Bác sĩ/Bệnh nhân, Thầy/Trò, Vợ/Chồng, Bạn bè công sở.
     - **Tây phương (25 cặp)**: Quý tộc/Kỵ sĩ (Bệ hạ/Điện hạ/Bá tước/Thị tùng), Giáo hội (Giáo hoàng/Thần phụ/Tín đồ), Ma pháp sư/Học đồ, Chủ nhân/Ma sủng.
   - Chú thích rõ: `source_char`, `target_char`, `genre` (ANCIENT / MODERN / WESTERN), `relation_type`, `honorific_pair`.

## Implementation Steps
1. Soạn thảo file cấu trúc dữ liệu `data/ner/golden_benchmark_ner.json` với định dạng spans `[start, end, label]`.
2. Soạn thảo file quan hệ chuẩn `data/ner/golden_benchmark_relations.json`.
3. Viết script đánh giá tự động `scripts/ai/ner/evaluate_golden_benchmark.py` tính Precision, Recall, F1 theo từng nhãn, theo từng bối cảnh thể loại và Accuracy của cặp quan hệ xưng hô.

## Files to Create/Modify
- `data/ner/golden_benchmark_ner.json` - File ground-truth NER đa thể loại
- `data/ner/golden_benchmark_relations.json` - File ground-truth quan hệ & xưng hô 3 bối cảnh
- `scripts/ai/ner/evaluate_golden_benchmark.py` - Script đánh giá định lượng tự động

## Test Criteria
- [ ] Chạy script `evaluate_golden_benchmark.py` trên checkpoint hiện tại (v1) để lấy Baseline Metrics cho cả 3 bối cảnh.
