# Phase 04: Dual-Format Mobile Export (MNN OpenCL + GGUF Q4_K_M)

Status: ⬜ Pending
Dependencies: Phase 03

## 1. Objective
Chuyển đổi trọng số sau merge của Spark-X2.6-1.7B sang 2 định dạng runtime di động tối ưu nhất:
1. **MNN INT4 Block-64 (hỗ trợ OpenCL GPU):** Tối ưu cho thiết bị chạy MNN backend trên Legado.
2. **GGUF Q4_K_M (hỗ trợ llama.cpp):** Tối ưu cho thiết bị chạy GGUF local runtime với khả năng offload GPU layer mượt mà.

## 2. Technical Details
- Với MNN: Viết mapper cho `spark2_5` để hỗ trợ `gelu`, `q_k_v_proj`, và `g_proj`.
- Áp dụng Fused Linear: `--transformerFuseC4=1`.
- Đóng gói ZIP deliverable gồm `llm.mnn`, `llm.mnn.weight`, `tokenizer.mtok`, `config.json`.
- Với GGUF: Sử dụng `convert_hf_to_gguf.py` xuất bản `spark-1.7b-story-v3-q4_k_m.gguf`.
