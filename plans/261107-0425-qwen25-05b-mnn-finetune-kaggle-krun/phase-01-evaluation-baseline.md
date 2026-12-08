# Phase 01: Baseline Evaluation & Direct Head-to-Head Benchmark vs. Hy-MT2 1.8B

Status: ✅ Complete
Dependencies: None (Đo đạc trên Base Model `taobao-mnn/Qwen2.5-0.5B-Instruct-MNN` và `Hy-MT2 1.8B GGUF` hiện có trong app)

---

## 1. Objective
Thực hiện đánh giá thực nghiệm song song và đối đầu trực tiếp (Head-to-Head Benchmark) giữa **Base Qwen 2.5 0.5B Instruct MNN** và **Hy-MT2 1.8B GGUF** trên dữ liệu tiểu thuyết thật:
1. **Tập dữ liệu Trung - Việt (Zh-Vi):** 10 chương tiểu thuyết tu tiên (`test_real_book/`, ~31.324 ký tự).
2. **Tập dữ liệu Anh - Việt (En-Vi):** 5 chương tiểu thuyết Tây phương / Webnovel tiếng Anh (~15.000 từ).

Đo đạc chi tiết mức độ tuân thủ pipeline dịch thuật chuẩn của app (`LocalAiTranslationPrompt.kt`), khả năng giữ entity, xưng hô và mức tiêu tốn tài nguyên trên thiết bị.

---

## 2. Ma Trận Chỉ Số Đo Đạc (Evaluation Matrix)

| Chỉ Số Đánh Giá | Ý Nghĩa Kỹ Thuật | Phương Pháp Đo Đạc |
|---|---|---|
| **Sino-Vietnamese Accuracy (Zh-Vi)** | Độ chuẩn xác của thuật ngữ Hán Việt, danh từ riêng tu tiên | Tỷ lệ thuật ngữ tu tiên khớp với từ điển chuẩn |
| **English Phrasing & Naturalness (En-Vi)** | Độ trôi chảy câu văn, tránh dịch cứng/word-by-word | Điểm đánh giá độ trôi chảy ngữ pháp tiếng Việt |
| **Anchor Entity Retention Rate** | Tỷ lệ tuân thủ 100% danh mục ghim trong `Glossary:` | $\frac{\text{Số thực thể giữ đúng}}{\text{Tổng số thực thể chỉ định trong Glossary}} \times 100\%$ |
| **Pronoun Consistency** | Tính nhất quán của đại từ nhân xưng theo vai vế ngữ cảnh | Đo tỷ lệ trôi dạt xưng hô qua các đoạn đối thoại |
| **Paragraph Count Integrity** | Tuân thủ số đoạn văn (Rule: `Keep EXACT paragraph count`) | So sánh số đoạn của Output so với Input |
| **Inference Speed & RAM Footprint** | Tốc độ sinh token (tokens/s) và dung lượng RAM tiêu thụ | Đo lường trên CPU ARM64 / x86-64 |

---

## 3. Implementation Steps

1. **Chuẩn Bị Tập Dữ Liệu Benchmark:**
   - Dữ liệu Zh-Vi: Trích xuất 20 phân đoạn đại diện (đối thoại, chiến đấu, mô tả cảnh giới, danh sách pháp bảo) từ `test_real_book/`.
   - Dữ liệu En-Vi: Trích xuất 20 phân đoạn đại diện từ tiểu thuyết tiếng Anh phương Tây (đối thoại quý tộc, giải thích hệ thống ma pháp).
2. **Thiết Lập Kịch Bản So Sánh Song Song:**
   - Xây dựng script `scripts/ai/qwen/evaluate_qwen_vs_hymt_benchmark.py`.
   - Sử dụng đúng 100% định dạng prompt từ `LocalAiTranslationPrompt.buildSystemPrompt()` và `LocalAiTranslationPrompt.buildUserPrompt()`.
3. **Thực Thi Đo Đạc & Ghi Nhận Số Liệu:**
   - Chạy inference trên Base Qwen 2.5 0.5B MNN (qua thư viện Python MNN).
   - Chạy inference trên Hy-MT2 1.8B GGUF (qua llama-cpp-python).
   - Xuất bảng so sánh đối đầu chi tiết.
4. **Lập Báo Cáo Nghiệm Thu Baseline:**
   - Lưu báo cáo tại `docs/reports/qwen_vs_hymt_real_book_baseline.md`.

---

## 4. Files to Create/Modify
- `scripts/ai/qwen/evaluate_qwen_vs_hymt_benchmark.py` - Kịch bản chạy benchmark đối đầu
- `docs/reports/qwen_vs_hymt_real_book_baseline.md` - Báo cáo số liệu chi tiết

---

## 5. Test Criteria
- [ ] Hoàn thành 100% các lượt test trên cả 2 hướng ngôn ngữ Zh-Vi và En-Vi.
- [ ] Có số liệu đối chiếu cụ thể về: Tỷ lệ tuân thủ Glossary, tính toàn vẹn số đoạn văn, và độ trôi chảy văn phong.
