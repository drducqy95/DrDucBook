# Phase 05: Runtime MNN Hardening & End-to-End Verification

Status: ⬜ Pending  
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04

---

## 1. Objective

Tối ưu hoá triệt để runtime suy luận C++ MNN Native trên cả máy tính (x86_64 AVX2) và thiết bị Android (ARM64 NEON). Thực hiện bài test tái thẩm định toàn diện trên 10 chương tiểu thuyết thật để chứng minh 4 căn bệnh sụp đổ cũ đã được loại trừ 100%.

---

## 2. Các Biện Pháp Tối Ưu Hóa Runtime MNN (Inference Hardening)

### 2.1. Cấu Hình Stop Tokens & Repetition Penalty Tường Minh
- Bổ sung cấu hình chuẩn vào `mnn_config.json`:
  ```json
  {
    "llm_model": "llm.mnn",
    "llm_weight": "llm.mnn.weight",
    "tokenizer_file": "tokenizer.mtok",
    "stop_words": ["<|im_end|>", "<|endoftext|>", "\n\n\n"],
    "max_new_tokens": 512,
    "temperature": 0.3,
    "top_p": 0.85,
    "repetition_penalty": 1.15
  }
  ```
- **Tác dụng:**
  - `stop_words`: Ép mô hình dừng sinh ngay khi gặp `<|im_end|>`, không bao giờ sinh lan man sang các đoạn âm thanh lạ (`qiang qiang`, `ioniugiugi`).
  - `repetition_penalty = 1.15`: Phạt các token lặp lại để ngăn chặn vòng lặp vô hạn khi dịch danh xưng khó.

### 2.2. Cơ Chế Sliding Context Window (Trượt Ngữ Cảnh Xưng Hô)
- Khi dịch một đoạn văn thoại, đưa 1 đoạn văn ngay trước đó vào prompt làm ngữ cảnh tham chiếu:
  ```text
  Ngữ cảnh đoạn trước: [Văn bản đoạn trước]
  Đoạn cần dịch: [Văn bản đoạn hiện tại]
  ```
- Giúp mô hình nhận biết ai đang nói với ai, từ đó chọn đại từ nhân xưng chuẩn xác (huynh/muội, bệ hạ/thần, ta/ngươi).

---

## 3. Ma Trận Đánh Giá Tái Thẩm Định (Verification Benchmark)

Thực hiện dịch lại toàn bộ 10 chương `Chủ Thần Đại Đạo` và đối chiếu với kết quả v1:

| Chỉ số / Tiêu chí | Kết quả Cũ (v1) | Mục Tiêu Chuẩn (v2) | Phương Pháp Đo Đạc |
|---|:---:|:---:|---|
| **Tỷ lệ lai tạp tiếng Anh** | Rất cao (~40% câu có từ En) | **0.0% (Tuyệt đối không có)** | Quét regex ký tự Latin ngoài bảng chữ cái tiếng Việt |
| **Nhại lại Prompt / Glossary** | Thường xuyên (`Tề Tĩnh => TP`) | **0.0% (Triệt tiêu 100%)** | Tìm kiếm cú pháp `=>` và từ khóa `翻译为` |
| **Sót chữ Hán khi câu dài** | Thường xuyên (`nhưng真实 có chút`) | **< 1.0%** | Quét ký tự `\u4e00-\u9fff` trong bản dịch đầu ra |
| **Tỷ lệ giữ đúng bố cục 1:1** | 33.8% (Quá thấp) | **$\ge 90.0\%$** | So khớp số đoạn input và output từng lát cắt |
| **Tốc độ sinh (TPS)** | 12.1 TPS (0.5B) | **12 - 15 TPS (0.5B) / 8-10 TPS (1.5B)** | Đo thời gian sinh token / giây |
| **Đọc hiểu & Trích xuất** | Bị lỗi | **Chính xác $\ge 95\%$** | 20 câu hỏi đọc hiểu cốt truyện 10 chương |
| **Tóm tắt chương (Summarize)** | Không thể tóm tắt | **3 - 5 gạch đầu dòng chuẩn** | Thử nghiệm tóm tắt từng chương |

---

## 4. Test Criteria & Acceptance
- [ ] Hoàn thành dịch trọn vẹn 10 chương không lỗi.
- [ ] 10/10 chương không phát hiện từ tiếng Anh ngẫu nhiên hoặc cú pháp prompt nhại lại.
- [ ] Tỷ lệ bảo toàn bố cục 1:1 vượt $\ge 90\%$.
- [ ] Hoàn tất tài liệu hướng dẫn tích hợp MNN vào Legado Android Engine.
