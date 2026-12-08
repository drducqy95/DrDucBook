# Phase 04: Kaggle Dual-Track Training & Pipeline Orchestration

Status: ⬜ Pending
Dependencies: Phase 03

## Objective
Triển khai huấn luyện Dual-Track trên Kaggle GPU Tesla T4:
- Track A (Qwen 2.5 0.5B): Tối ưu hóa siêu nhẹ cho thiết bị Android phổ thông (ngân sách RAM ~350 MB).
- Track B (Qwen 2.5 1.5B): Tối ưu hóa văn học chất lượng cao cho thiết bị Android tầm trung/cao (ngân sách RAM ~850 MB).

## Requirements

### Functional
- [ ] Xây dựng orchestrator `run_pipeline_v3.py`:
  - Step 1: Kiểm tra tính sẵn sàng của tokenizer pruned 132,385 tokens và dataset v3.
  - Step 2: Huấn luyện SFT LoRA với tham số chống overfit.
  - Step 3: Tự động gộp trọng số LoRA (`merge_and_unload`) vào base model.
  - Step 4: Xuất bản và lượng tử hóa sang định dạng Alibaba MNN INT4 Block-64.
  - Step 5: Tự động chạy truy vấn sanity check trước khi nén file zip.
- [ ] Hạn mức GPU Kaggle:
  - Tài khoản `drducqy` hiện còn >18.2 giờ hàng tuần (reset ngày 14/11).
  - Track 0.5B: Dự kiến chạy ~40 - 50 phút với 15,000 mẫu thật.
  - Track 1.5B: Dự kiến chạy ~1h 10m trên GPU Tesla T4.
- [ ] Cơ chế giám sát Heartbeat:
  - Tự động duy trì chu kỳ báo cáo tiến độ 15 phút một lần cho user qua hệ thống reactive wakeup.

## Implementation Steps
1. Soạn thảo `tools/finetune_qwen_kaggle/src/run_pipeline_v3.py`.
2. Đóng gói code nhẹ và upload dataset v3 lên Kaggle dataset.
3. Kích hoạt job huấn luyện Track 0.5B v3 via `krun run`.
4. Theo dõi đường cong loss và tải artifact về máy cục bộ khi hoàn tất.

## Files to Create/Modify
- `tools/finetune_qwen_kaggle/src/run_pipeline_v3.py` - Orchestrator phiên bản v3.
- `tools/finetune_qwen_kaggle/src/merge_and_export_mnn_v3.py` - Script gộp và xuất MNN v3.

## Test Criteria
- [ ] Job Kaggle đạt trạng thái `COMPLETE`.
- [ ] Artifact `qwen2.5-story-v3-0.5b-mnn-int4.zip` được tải về đầy đủ và kiểm tra tính toàn vẹn đạt 100%.

---
Next Phase: [phase-05-mnn-export-and-chapter-benchmark.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261108-1045-qwen-story-finetune-v3-pipeline-hardening/phase-05-mnn-export-and-chapter-benchmark.md)
