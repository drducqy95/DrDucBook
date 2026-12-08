# Decision: Qwen Story v3 Real Parallel Data Mining & Unmasked EOS Architecture

- **Date:** 2026-11-08T10:46:00+07:00
- **Status:** APPROVED (In Planning Phase)
- **Milestone:** P190

## Context
Phiên fine-tune v2 cho Qwen 2.5 0.5B trên Kaggle GPU (Job `20261108-001227-1cff44`) hoàn tất xuất MNN INT4 Block-64, nhưng khi kiểm thử thực tế trên trích đoạn tiểu thuyết *Chủ Thần Đại Đạo*, mô hình bị suy thoái chất lượng nặng nề: chêm tiếng Anh rác, lặp từ vô hạn và không ngắt câu tới trần 1536 tokens.
Kiểm tra nguyên nhân phát hiện:
1. `CustomDataCollatorForCompletionOnlyLM` gán `-100` nhầm lên `eos_token_id` (`132365`), khiến mô hình không học được cách dừng câu.
2. `build_pure_5lang_story_sft_v2.py` sinh 47,500 mẫu chỉ từ 12 mẫu câu cứng, khiến loss sụp đổ về `0.00015` (overfit nhân tạo cực đoan).

## Decision
1. **Bãi bỏ toàn bộ 12 template cứng:** Chuyển sang trích xuất trực tiếp 12,000 - 15,000 đoạn văn tiểu thuyết tiếng Trung từ kho 9 bộ truyện thực tế (>110MB trong `tools/Test model/`), ghép cặp dịch văn học đối chiếu chuẩn Hán-Việt để đảm bảo 100% ngữ cảnh tự nhiên.
2. **Sửa dứt điểm Collator:** Tách biệt hoàn toàn `pad_token_id` khỏi `eos_token_id`, bảo tồn nhãn `<|im_end|>` (ID: 132365) trong CrossEntropy Loss.
3. **Cân chỉnh LoRA:** Giảm rank xuống $r=16, \alpha=32$, $lr=2\times 10^{-5}$, bổ sung 15% Anchor Replay để chống quên tri thức nền.
4. **Triển khai Dual-Track:** Huấn luyện song song bản 0.5B (RAM ~350MB) và bản 1.5B (RAM ~850MB) cho Android MNN INT4 Block-64.

## Consequences
- Mô hình học cách dừng câu dứt khoát tại `<|im_end|>`, không còn bị cắt cụt do chạm trần 1536 tokens.
- Câu văn dịch tự nhiên, giàu sắc thái Hán-Việt, bám sát văn phong tiểu thuyết tiên hiệp/huyền huyễn, triệt tiêu tiếng Anh rác.
- Tận dụng tối đa kho tiểu thuyết 110MB có sẵn trong workspace.
