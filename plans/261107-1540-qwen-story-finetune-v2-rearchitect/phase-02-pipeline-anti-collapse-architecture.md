# Phase 02: Pipeline Anti-Collapse & Capability Retention Architecture

Status: ⬜ Pending  
Dependencies: Phase 01 (Cần dataset hoàn chỉnh)

---

## 1. Objective

Thiết kế lại toàn bộ luồng huấn luyện Supervised Fine-Tuning (SFT) để ngăn chặn triệt để hiện tượng **sụp đổ năng lực (Catastrophic Forgetting & Model Collapse)**, đảm bảo mô hình giữ vững khả năng ngữ pháp, suy luận ngôn ngữ tự nhiên và triệt tiêu 100% hiện tượng nhại lại prompt/glossary.

---

## 2. Các Trụ Cột Kỹ Thuật Chống Sụp Đổ

### 2.1. Completion-Only Masking Loss (Bắt Buộc)
- **Vấn đề cũ:** Cấu hình cũ huấn luyện chuỗi thô bằng `dataset_text_field="text"`. Hàm loss tính trên toàn bộ prompt (System Prompt, User Prompt, Glossary). Mô hình lầm tưởng prompt là một phần cần sinh ra, dẫn đến việc chép lại `Tề Tĩnh => TP Trần Bình`, `翻译为流畅越南语...`.
- **Giải pháp mới:** Sử dụng `DataCollatorForCompletionOnlyLM` từ thư viện `trl`:
  ```python
  from trl import DataCollatorForCompletionOnlyLM
  
  response_template = "<|im_start|>assistant\n"
  collator = DataCollatorForCompletionOnlyLM(
      response_template=response_template,
      tokenizer=tokenizer,
      mlm=False
  )
  ```
- **Nguyên lý hoạt động:** Mọi token từ đầu sequence cho đến trước `<|im_start|>assistant\n` đều được gán giá trị label là `-100`. PyTorch `CrossEntropyLoss(ignore_index=-100)` sẽ bỏ qua hoàn toàn các token này. Mô hình **CHỈ ĐƯỢC TÍNH LOSS** trên phần câu dịch / câu trả lời tiếng Việt của Assistant.

---

### 2.2. Replay Buffer / Anchor Data (Giữ Neo Năng Lực Cốt Lõi)
- **Vấn đề cũ:** Khi huấn luyện 100% trên một phân phối dữ liệu dịch hẹp, các trọng số transformer bị kéo lệch khỏi không gian ngôn ngữ ban đầu, khiến mô hình 0.5B mất khả năng sinh câu bình thường.
- **Giải pháp mới:** Bổ sung **10% (5.000 mẫu) dữ liệu neo (Anchor Replay Buffer)** gồm:
  - Khả năng đọc hiểu và suy luận logic tiếng Việt (General Vietnamese Instructions).
  - Khả năng tóm tắt và trích xuất ý chính đoạn văn.
  - Khả năng phân biệt sắc thái ngữ nghĩa của từ vựng tiếng Việt.
- Dữ liệu neo đóng vai trò "chiếc mỏ neo" giữ cho latent space của Qwen không bị biến dạng khi tiếp nhận kiến thức dịch thuật chuyên sâu.

---

### 2.3. Cân Bằng Siêu Tham Số LoRA (LoRA Hyperparameter Tuning)
Để thích ứng với việc dịch thuật đoạn dài mà không phá vỡ mô hình nền:

| Tham số | Giá trị Cũ (v1) | Giá trị Mới (v2) | Lý Do Kỹ Thuật |
|---|:---:|:---:|---|
| **LoRA Rank ($r$)** | 16 | **32** | Tăng dung lượng biểu diễn cho các cấu trúc câu phức tạp và xưng hô |
| **LoRA Alpha ($\alpha$)** | 32 | **64** | Giữ tỷ lệ vàng $\alpha / r = 2.0$ để cập nhật trọng số ổn định |
| **Target Modules** | Chỉ Attention | **Full (Attn + MLP)** | `q, k, v, o, gate, up, down` giúp điều chỉnh cả cơ chế gating ngôn ngữ |
| **LoRA Dropout** | 0.05 | **0.05** | Chống overfitting trên tập từ vựng lặp lại |
| **Learning Rate** | $2.0 \times 10^{-4}$ | **$1.0 \times 10^{-4}$** | Giảm một nửa tốc độ học để tránh phá vỡ trọng số gốc |
| **LR Scheduler** | `linear` | **`cosine`** | Hạ dần tốc độ học về 0 ở cuối epoch để hội tụ mềm |
| **Warmup Ratio** | 0.03 | **0.05** | Khởi động mượt mà trong 5% bước đầu tiên |
| **Max Grad Norm** | 0.3 | **1.0** | Hạn chế gradient clipping quá gắt gây méo hướng cập nhật |

---

## 3. Implementation Steps

1. Xây dựng module `data_collator_factory.py` bọc `DataCollatorForCompletionOnlyLM` tương thích với cấu trúc tokenizer ChatML của Qwen 2.5.
2. Kiểm tra trực quan bằng script: In thử 1 batch dữ liệu đã collate, kiểm tra xem nhãn của prompt có đúng là `-100` hay không, và nhãn của assistant có khớp với token ID hay không.
3. Thiết lập hàm tính perplexity (PPL) định kỳ trên tập validation để phát hiện sớm dấu hiệu sụp đổ (Loss giảm bất thường nhưng PPL validation tăng vọt).

---

## 4. Test Criteria & Acceptance
- [ ] 100% token của System Prompt và User Prompt có label = `-100`.
- [ ] Hàm Loss chỉ nhận gradient từ token của Assistant.
- [ ] Quá trình huấn luyện không gặp hiện tượng NaN loss hoặc Gradient Overflow.
- [ ] Validation Loss giảm đều đặn và hội tụ ở mức $\le 1.15$.
