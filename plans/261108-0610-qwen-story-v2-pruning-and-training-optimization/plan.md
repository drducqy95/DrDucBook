# Plan: Qwen Story Fine-Tune v2 Optimization (BPE Ancestor Closure & Anti-Collapse)

Created: 2026-11-08T06:10:00+07:00  
Status: 🟡 In Progress (Phase 1: Planning)  
Milestone: P189  
Author: Trinity Logic Architect & System Engineer  

---

## 1. Overview & Problem Diagnosis

Phân tích nhị phân và kiểm thử chi tiết trên cấu trúc BPE Tokenizer và MNN C++ runtime đã xác định 4 nguyên nhân gốc rễ gây sụp đổ chất lượng mô hình và lỗi `UnicodeDecodeError`:

1. **Đứt gãy BPE Merge chuỗi do loại bỏ tiền tố UTF-8 trung gian:**
   - Script cắt tỉa cũ dùng `errors="replace"` (`\ufffd`), vô tình loại bỏ 1,329 token byte trung gian (tiêu biểu như `\xe1\xbb` - tiền tố bắt buộc của toàn bộ các nguyên âm tiếng Việt có dấu nhóm Latin Extended Additional: `ở, ệ, ự, ộ, ặ, ẫ, ắ, ậ, ổ, ớ, ử, ỷ, ữ, ỡ`).
   - Mặc dù từ nguyên khối như `ởi` vẫn có mặt trong vocab, nhưng BPE tokenizer không thể tạo ra nó do thiếu mắt xích cha `\xe1\xbb`. Câu tiếng Việt bị vỡ vụn thành các byte đơn lẻ (câu 6 chữ từ 9 tokens nát thành 21 tokens byte).
2. **Tràn chỉ số Token dừng (`eos_token_id` out-of-bounds):**
   - File `config.json` vẫn giữ `eos_token_id: 151645` (ngoài dải vocab sau cắt tỉa 131545). Engine không dừng và sinh liên tục tới khi chạm trần `max_new_tokens: 512`.
3. **Ngoại lệ `UnicodeDecodeError` trên MNN Runtime:**
   - Tại token thứ 512, mô hình bị ngắt đột ngột ngay giữa 1 ký tự đa byte (byte `0xC4`), làm buffer `std::string` của C++ kết thúc bằng byte cụt, gây ném ngoại lệ khi giải mã UTF-8.
4. **Quá khớp (Overfitting) nghiêm trọng:**
   - 2 epochs với lr=1e-4 làm loss mô hình 0.5B tụt xuống `8.681e-06`, mô hình học vẹt toàn bộ dataset thay vì khái quát hóa ngữ pháp dịch.

---

## 2. The 4-Pillar Optimization Solution

1. **BPE Transitive Ancestor Closure Algorithm:**
   - Lọc token của 5 ngôn ngữ lõi (Anh, Trung, Việt, Nhật, Hàn) + Byte fallback + Special tokens.
   - Truy vết ngược toàn bộ cây BPE Merges: Mọi node tổ tiên `(p1, p2)` sinh ra token mục tiêu đều được giữ lại 100%.
   - Cắt bỏ hoàn toàn 19,280 token ngoại ngữ thừa (Nga, Ả Rập, Thái, Hebrew, Ấn Độ, v.v.).
   - Giữ lại 132,363 tokens sạch + 22 special tokens = **132,385 tokens**.
   - Câu tiếng Việt "Chương 1: Khởi đầu mới" mã hóa đúng **9 tokens nguyên khối**, 0 token byte rác!
2. **Special Tokens & Config Boundary Alignment:**
   - Gán ID mới: `<|endoftext|>` = 132363, `<|im_start|>` = 132364, `<|im_end|>` = 132365.
   - Đồng bộ `vocab_size: 132385`, `bos_token_id: 132364`, `eos_token_id: 132365`, `pad_token_id: 132365`.
   - Cập nhật MNN `stop_words: ["<|im_end|>", "<|endoftext|>", "\n\n\n"]`.
3. **Anti-Overfit Training Hyperparameters & 1024-1280 Context Extension:**
   - `num_train_epochs: 1` (khoảng 2,969 steps).
   - `max_seq_length: 1280` trong training (bao trọn 100% các mẫu văn đoạn dài của dataset v2 vốn có độ dài trung bình 900.5 tokens; T4 16GB chỉ tốn ~4.6 GB VRAM).
   - `max_new_tokens: 1024` trong MNN inference (tăng từ 512, nhờ kiến trúc GQA 2 KV heads chỉ tốn thêm đúng 6.2 MB RAM trên điện thoại, tổng RAM ~310 MB < 380 MB budget).
   - `learning_rate: 5.0e-5` kèm Cosine Annealing decay về `5.0e-6`.
   - `weight_decay: 0.01` (chống học vẹt).
   - `lora_r: 32`, `lora_alpha: 32` (scaling factor = 1.0).
   - Loss mục tiêu hội tụ lành mạnh: 0.65 - 0.85.
4. **MNN Export & Verification Gate:**
   - Kiểm tra roundtrip 100 câu dịch tiếng Việt và CJK trước khi đóng gói release.

---

## 3. Workflow Steps

- **B1:** Tái cấu trúc script Pruning với BPE Ancestor Closure (`scripts/ai/qwen/analyze_and_prune_tokenizer.py`), tạo bộ tokenizer sạch 132,385 tokens.
- **B2:** Cập nhật config `qwen_05b_story_v2.yaml` (prune_vocab: true, epochs=1, lr=5e-5).
- **B3:** Đóng gói tokenizer vào dataset/pipeline Kaggle.
- **B4:** Kích hoạt huấn luyện KRun GPU T4 và duy trì heartbeat 15 phút.
- **B5:** Tải MNN INT4 mới về và chạy test kiểm chứng.
