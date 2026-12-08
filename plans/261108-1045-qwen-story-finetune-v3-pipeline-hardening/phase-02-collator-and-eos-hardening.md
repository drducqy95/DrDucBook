# Phase 02: Collator & EOS Token Hardening (Fix Endless Generation)

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Sửa dứt điểm lỗi che chắn token ngắt câu `<|im_end|>` (ID: 132365) trong `CustomDataCollatorForCompletionOnlyLM`, đảm bảo mô hình luôn học cách dừng sinh câu dứt khoát khi dịch xong, không bao giờ rơi vào vòng lặp vô tận tới trần 1536 tokens.

## Requirements

### Functional
- [ ] Phân ly hoàn toàn `pad_token_id` khỏi `eos_token_id`:
  - Trong ChatML: `eos_token_id = 132365` (`<|im_end|>`).
  - Dùng token padding riêng biệt hoặc pad theo `attention_mask` chuẩn mà không ghi đè `-100` lên `eos_token_id`.
- [ ] Trong `CustomDataCollatorForCompletionOnlyLM`:
  - Chỉ mask `-100` cho các token nằm trước `response_template = "<|im_start|>assistant\n"`.
  - Mọi token từ sau `response_template` tới hết câu (bao gồm cả `<|im_end|>` và `\n`) PHẢI được giữ nguyên nhãn ID để tính CrossEntropy Loss.
  - Kiểm tra điều kiện `if input_ids[pos] == pad_token_id: labels[pos] = -100` CHỈ áp dụng cho các vị trí padding thực sự ở đuôi chuỗi sau token `<|im_end|>`.

### Non-Functional
- [ ] Tương thích 100% với cả PyTorch native Trainer và GPU single-device placement.

## Implementation Steps
1. Cập nhật `tools/finetune_qwen_kaggle/src/train_v2.py` (chuyển sang `train_v3.py`).
2. Viết unit test độc lập `tools/test_collator_v3.py` kiểm tra 100 mẫu batch ngẫu nhiên: xác nhận 100% token `<|im_end|>` có trong `labels` và mang nhãn hợp lệ (`!= -100`).
3. Đồng bộ logic collator sang `dataset_v3.py`.

## Files to Create/Modify
- `tools/finetune_qwen_kaggle/src/train_v3.py` - Script huấn luyện v3 với Collator chuẩn hóa.
- `tools/test_collator_v3.py` - Unit test kiểm tra nhãn `<|im_end|>`.

## Test Criteria
- [ ] `(labels == 132365).sum() > 0` trong mọi batch huấn luyện.
- [ ] Không có bất kỳ token `<|im_end|>` nào trong phần response bị mask `-100`.

---
Next Phase: [phase-03-lora-and-hyperparameter-tuning.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261108-1045-qwen-story-finetune-v3-pipeline-hardening/phase-03-lora-and-hyperparameter-tuning.md)
