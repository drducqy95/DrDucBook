# Plan: Spark-X2.6-1.7B Story Fine-Tune & Android Runtime Speed Optimization

Created: 2026-11-08T17:05:00+07:00
Status: 🟡 In Review
Milestone: P191
Plan Path: plans/261108-1705-spark-17b-finetune-and-mobile-optimization/plan.md

## 1. Overview & Problem Statement
- **Vấn đề thực tế của người dùng:** Các mô hình 1B, 1.5B (như Qwen 1.5B) khi chạy trên điện thoại Android bị rất chậm (chỉ đạt ~3-6 token/s), dù thiết bị vẫn còn dư rất nhiều RAM trống (4GB - 8GB free RAM).
- **Nguyên nhân kỹ thuật cốt lõi:**
  1. **Memory-Bandwidth Bound (Nghẽn băng thông đọc LPDDR):** Sinh từ (Autoregressive Generation) bắt buộc CPU phải đọc 100% trọng số của mô hình từ RAM vào Cache trên từng token. Model 1.5B INT4 (~1.0 GB) ngốn gấp 3.5 lần băng thông so với 0.5B (~280 MB), vượt qua ngưỡng trần bus LPDDR và L3 Cache di động.
  2. **CPU Thermal Throttling:** Chạy 28 transformer layers liên tục trên CPU làm chip nóng quá 42°C, hệ điều hành Android tự động hạ xung nhịp CPU từ 2.8GHz xuống 1.2GHz.
- **Mục tiêu của Plan này:**
  1. Phân tích và cấu hình giải pháp tối ưu hóa tốc độ cho Android (MNN OpenCL GPU Backend + INT4 Block-64 + Fused Projections + Paragraph Chunking).
  2. Thích ứng và hoàn thiện toàn bộ pipeline fine-tune cho **Spark-X2.6-1.7B** (`XHToken/Spark-X2.6-1.7B`) sử dụng tập dữ liệu song ngữ văn học chất lượng cao 20k mẫu đã kiểm định.
  3. Đảm bảo mô hình Spark giải quyết trọn vẹn điểm yếu ngữ nghĩa của bản 0.5B mà vẫn duy trì tốc độ chấp nhận được trên thiết bị di động.

## 2. Tech Stack & Model Specs
- **Model đích:** `XHToken/Spark-X2.6-1.7B`
  * Architecture: `spark2_5` (28 layers, hidden_size 2048, 8 heads, 2 KV heads, intermediate_size 6656, hidden_act: `gelu`).
  * Native Fused QKV: `q_k_v_proj` (giảm 1 nửa overhead giao tiếp bộ nhớ).
  * Feature: Hỗ trợ tắt thinking channel (`enable_thinking=false`) để dịch trực tiếp tức thì.
- **Dataset:** 20.000 mẫu song ngữ thực tế (`train_story_sft_v3_20k.jsonl`) trên Kaggle `drducqy/legado-story-sft-50k-v2`.
- **Training Engine:** Kaggle GPU Tesla T4 (LoRA $r=32, \alpha=64$, 2 Epochs, lr $2\times 10^{-5}$, unpruned tokenizer 131.072 tokens).
- **Export & Runtime:**
  * Option A: MNN INT4 Block-64 với OpenCL GPU Acceleration.
  * Option B: GGUF Q4_K_M (Legado Local AI engine qua llama.cpp runtime).

## 3. Phases Breakdown

| Phase | Name | Focus | Status |
|:---|:---|:---|:---:|
| **01** | Mobile Performance Profiling & Root Cause Audit | Phân tích cơ chế nghẽn băng thông RAM vs Dung lượng RAM; Lập bản đồ cấu hình OpenCL GPU MNN trên Android. | 🟡 In Progress |
| **02** | Spark-X2.6-1.7B Architecture & Dataset Adaptation | Xây dựng custom training loader cho `spark2_5` (GELU, `q_k_v_proj`, `g_proj`), chuẩn hóa ChatML template và token dừng `<｜end▁of▁sentence｜>`. | ⬜ Pending |
| **03** | Kaggle Training Pipeline Hardening | Huấn luyện Spark-X2.6-1.7B trên Kaggle T4, LoRA $r=32, \alpha=64$, 2 Epochs, giám sát đường cong hội tụ loss. | ⬜ Pending |
| **04** | Dual-Format Mobile Export (MNN OpenCL + GGUF) | Viết exporter chuyển đổi trọng số sang MNN INT4 Block-64 và GGUF Q4_K_M, tối ưu hóa Fused Linear. | ⬜ Pending |
| **05** | Real Novel Benchmark & Legado Integration | Kiểm tra đối đầu trên 8 đoạn văn thật từ 3 bộ truyện (*Chủ Thần*, *Tử Thần*, *Thái Nhất*), đo tốc độ token/s và chất lượng dịch. | ⬜ Pending |

## 4. Quick Commands
- Chạy Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ Trinity: `/save-brain`
