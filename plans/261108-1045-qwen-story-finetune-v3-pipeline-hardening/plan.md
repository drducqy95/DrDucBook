# Plan: Qwen & Spark Story Fine-Tune v3 Pipeline Hardening (Real Parallel Data, Anti-Collapse Architecture & Tri-Track Engine)

Created: 2026-11-08T10:45:00+07:00
Updated: 2026-11-08T13:45:00+07:00
Status: 🟡 In Review / Hardening
Milestone: P190

## Overview
Tái thiết lập toàn diện và hoàn thiện dứt điểm pipeline fine-tune cho Qwen Story & Spark-X2.6 phục vụ dịch thuật tiểu thuyết trên ứng dụng đọc sách Legado (Android MNN INT4 Block-64 & GGUF runtime).
Khắc phục triệt để lỗi suy thoái mô hình (Model Collapse / Degeneration), chêm từ tiếng Anh rác, lặp từ vô hạn và không chịu dừng câu (`ERR_192`).
Đảm bảo chất lượng bản dịch tối thượng của dataset bằng cách khai thác trực tiếp kho ngữ liệu song ngữ thực tế (516k mẫu Gemini-distilled parallel data kết hợp 9 bộ tiểu thuyết thực tế >110MB).
Tập trung 100% vào cặp dịch:
1. **Trung -> Việt thuần phong** (Tiên hiệp, Huyền huyễn, Đô thị, Tu chân, Võng du).
2. **Trung văn có xen lẫn tên riêng ngoại lai** (Anime/Manga/Đồng nhân, Western Fantasy, Cthulhu/Lord of the Mysteries, Marvel/DC, Gaming RPG).
*Cặp dịch Anh -> Việt tạm thời gác lại hoàn toàn (0%) theo chỉ thị.*

## Tech Stack & Tri-Track Models
- **Track 1 (Ultra-Lightweight):** `Qwen/Qwen2.5-0.5B-Instruct` (~350MB RAM MNN INT4 Block-64, siêu nhẹ cho máy yếu)
- **Track 2 (General Flagship):** `Qwen/Qwen2.5-1.5B-Instruct` (~950MB RAM MNN INT4 Block-64, 28 layers, cân bằng lý tưởng chất lượng/tốc độ)
- **Track 3 (Edge Reasoning Specialist):** `XHToken/Spark-X2.6-1.7B` (~1.05GB RAM MNN INT4 / GGUF Q4_K_M, kiến trúc Hybrid Sliding-Window Attention, 1M context, hỗ trợ tắt thinking channel `enable_thinking=false` cho dịch thuật trực tiếp cực nhanh)
- **Tokenizer Policy:** Giữ nguyên 100% vocabulary gốc (`prune_vocab: false`) để triệt tiêu vĩnh viễn nguy cơ vỡ chuỗi byte UTF-8 và lệch ma trận embedding (`ERR_191`).
- **Prompt Schema:** Đồng bộ 100% với `LocalAiTranslationPrompt.kt` trong mã nguồn Android Legado.
- **Collator Hardening:** Tách biệt `pad_token_id` và `eos_token_id`, bảo tồn 100% tính loss trên token dừng `<|im_end|>` (Qwen) / `<｜end▁of▁sentence｜>` (Spark).
- **Target Runtimes:** Android Legado MNN LLM Engine & Local AI GGUF Bridge.

## Phases

| Phase | Name | Status | Progress | Focus |
|---|---|---|---|---|
| 01 | Real Parallel Dataset Mining & Quality Assurance | ✅ Complete | 100% | Khai thác 20k mẫu song ngữ thực tế (13k Tiên hiệp, 5k Đồng nhân Anime/Comic, 2k Anchor Replay), chuẩn hóa prompt theo Android runtime, vượt 100% Quality Gate |
| 02 | Collator & EOS Token Hardening | ✅ Complete | 100% | Tách `pad_token_id` khỏi `eos_token_id`, bảo tồn nhãn dừng trong CrossEntropy Loss, test 50/50 samples unmasked 100% |
| 03 | LoRA & Hyperparameter Anti-Collapse | ✅ Complete | 100% | Tinh chỉnh $r=16, \alpha=32$, $lr=2\times 10^{-5}$, weight decay 0.05, cấu hình target modules phù hợp cho Qwen (q/k/v/o/gate/up/down) và Spark (q_k_v_proj/out_proj/g_proj/gate/up/down) |
| 04 | Kaggle Tri-Track Training & Early Stopping | 🟡 In Review | 0% | Chuẩn bị kịch bản huấn luyện 3 Track trên Kaggle T4, giám sát entropy loss trong vùng an toàn ($0.75 - 1.40$), chặn sớm nếu overfit |
| 05 | MNN / GGUF Export & Multi-Genre Benchmark | ⬜ Pending | 0% | Lượng tử hóa MNN INT4 Block-64 & GGUF Q4_K_M, thẩm định trực tiếp trên 10 chương *Chủ Thần Đại Đạo* và chương Đồng nhân Anime *Tử Thần Vô Hạn* |

## Quick Commands
- Start Phase 1: `/code phase-01`
- Check progress: `/next`
- Save context: `/save-brain`
