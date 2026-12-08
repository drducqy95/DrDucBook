# Phase 03: Kaggle Training Pipeline Hardening (Spark 1.7B)

Status: ⬜ Pending
Dependencies: Phase 02

## 1. Objective
Thực thi phiên huấn luyện Spark-X2.6-1.7B trên Kaggle GPU Tesla T4 (hoặc P100) với giám sát độ hội tụ entropy loss theo Trinity Protocol, ngăn chặn triệt để overfitting và model collapse.

## 2. Implementation Steps
1. [ ] Kiểm tra dataset trên Kaggle `drducqy/legado-story-sft-50k-v2` (`train_story_sft_v3_20k.jsonl`).
2. [ ] Thiết lập kernel Kaggle SFT cho Spark với single-GPU flag (`CUDA_VISIBLE_DEVICES="0"`).
3. [ ] Chạy huấn luyện 2 Epochs (~2.250 optimization steps).
4. [ ] Theo dõi validation loss trên 2.000 mẫu val độc lập (mục tiêu loss < 1.35).
5. [ ] Tải về trọng số LoRA adapter và merge model thành Standalone FP16 weights.
