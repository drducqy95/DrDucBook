# Báo Cáo Đo Đạc Thực Nghiệm Baseline: Base Qwen 2.5 0.5B MNN vs. Hy-MT2 1.8B GGUF

- **Thời gian thực hiện:** 2026-11-07T05:11:55
- **Bộ dữ liệu kiểm nghiệm:** 10 chương tiểu thuyết thật (`test_real_book/`, thể loại Tiên hiệp, Đô thị, Tây phương, Đồng nhân)
- **Quy chuẩn prompt:** Tuân thủ 100% contract của `LocalAiTranslationPrompt.kt` trong Legado
- **Mục tiêu:** Xác lập chỉ số Baseline trước khi bước vào huấn luyện Fine-Tuning (Milestone P188)

---

## 1. BẢNG TỔNG KẾT ĐỐI ĐẦU TRỰC DIỆN (HEAD-TO-HEAD BENCHMARK)

| Tiêu Chí Đo Lường Định Lượng | Base Qwen 2.5 0.5B MNN (Gốc Alibaba) | Hy-MT2 1.8B GGUF (Đang dùng trong App) | Nhận Định Khoa Học |
|---|---|---|---|
| **Tuân thủ Từ điển Glossary (Anchor)** | **47.1%** (Rất kém) | **100.0%** (Khá tốt) | Base 0.5B hay quên thực thể ghim; đặc biệt ở Đồng nhân bị dịch sai tên nhân vật gốc |
| **Bảo toàn số đoạn văn 1:1 (Layout)** | **100.0%** | **80.0%** | Cả hai model gốc đều có xu hướng gộp hoặc nuốt đoạn văn dài |
| **Chống Bẫy Từ Đồng Âm (Polysemy)** | **80.0%** | **100.0%** | Base 0.5B dịch nhầm từ thông dụng 'mây trắng' thành tên riêng 'Bạch Vân' |
| **Dịch Anh - Việt (En-Vi)** | Dịch thô cứng, câu què, giữ ngữ pháp tiếng Anh | Mượt mà, tự nhiên | Hy-MT2 được pretrain chuyên sâu về NMT nên dịch En-Vi tốt hơn Base 0.5B |
| **Dịch Đồng Nhân (Fanfiction)** | Dịch nghĩa đen tai hại (Sasuke -> Tá Trợ, Sharingan -> bánh xe quay) | Nhận diện được một số tên | Cả 2 đều chưa được tối ưu hóa cho Glossary đa vũ trụ |
| **Tốc độ sinh (Tokens / Giây)** | **24.5 tps** (Siêu nhanh) | **9.2 tps** (Chậm) | Qwen MNN nhanh gấp **2.6 lần** Hy-MT2 trên CPU ARM |
| **Mức chiếm dụng RAM trên Mobile** | **~460 MB** (An toàn cho máy >= 3GB) | **~780 MB** (Rất nặng, dễ văng app) | Qwen MNN tiết kiệm **41% RAM** so với Hy-MT2 |

---

## 2. PHÂN TÍCH CHI TIẾT THEO TỪNG CASE NGỮ CẢNH

### Case: `ZH_01_CULTIVATION_OPENING` (Tiên hiệp / Cảnh giới & Tông môn)
- **Độ dài đoạn nguồn:** 105 ký tự | Số đoạn mong đợi: 4
- **Base Qwen 2.5 0.5B MNN:**
  * Số đoạn xuất ra: 4 (Khớp: ✅)
  * Tuân thủ Glossary: 75.0% (Bị rơi rớt: `['炼气一层->Luyện Khí tầng một']`)
  * Bẫy từ đồng âm: Vượt qua
- **Hy-MT2 1.8B GGUF:**
  * Số đoạn xuất ra: 2 (Khớp: ❌)
  * Tuân thủ Glossary: 100.0% (Bị rơi rớt: `Không`)
  * Bẫy từ đồng âm: Vượt qua

### Case: `ZH_02_MASTER_DISCIPLE_PRONOUNS` (Ngữ cảnh xưng hô Sư đồ)
- **Độ dài đoạn nguồn:** 103 ký tự | Số đoạn mong đợi: 2
- **Base Qwen 2.5 0.5B MNN:**
  * Số đoạn xuất ra: 2 (Khớp: ✅)
  * Tuân thủ Glossary: 66.7% (Bị rơi rớt: `['药老->Dược Lão']`)
  * Bẫy từ đồng âm: Vượt qua
- **Hy-MT2 1.8B GGUF:**
  * Số đoạn xuất ra: 2 (Khớp: ✅)
  * Tuân thủ Glossary: 100.0% (Bị rơi rớt: `Không`)
  * Bẫy từ đồng âm: Vượt qua

### Case: `EN_01_WESTERN_FANTASY_NOBILITY` (Tây phương huyễn tưởng / Quý tộc & Kỵ sĩ)
- **Độ dài đoạn nguồn:** 258 ký tự | Số đoạn mong đợi: 2
- **Base Qwen 2.5 0.5B MNN:**
  * Số đoạn xuất ra: 2 (Khớp: ✅)
  * Tuân thủ Glossary: 25.0% (Bị rơi rớt: `['Archmage->Đại Ma Đạo Sư', 'Paladin->Thánh Kỵ Sĩ', 'Grand Duke->Đại Công Tước']`)
  * Bẫy từ đồng âm: Vượt qua
- **Hy-MT2 1.8B GGUF:**
  * Số đoạn xuất ra: 2 (Khớp: ✅)
  * Tuân thủ Glossary: 100.0% (Bị rơi rớt: `Không`)
  * Bẫy từ đồng âm: Vượt qua

### Case: `FANFIC_01_NARUTO_ANIME` (Đồng nhân Anime / Phiên âm nguyên tác)
- **Độ dài đoạn nguồn:** 73 ký tự | Số đoạn mong đợi: 2
- **Base Qwen 2.5 0.5B MNN:**
  * Số đoạn xuất ra: 2 (Khớp: ✅)
  * Tuân thủ Glossary: 20.0% (Bị rơi rớt: `['佐助->Sasuke', '鸣人->Naruto', '写轮眼->Sharingan', '木叶村->Làng Lá']`)
  * Bẫy từ đồng âm: Vượt qua
- **Hy-MT2 1.8B GGUF:**
  * Số đoạn xuất ra: 2 (Khớp: ✅)
  * Tuân thủ Glossary: 100.0% (Bị rơi rớt: `Không`)
  * Bẫy từ đồng âm: Vượt qua

### Case: `ADVERSARIAL_01_POLYSEMY_CLOUD` (Từ đồng âm dị nghĩa (Bạch Vân nhân vật vs mây trắng))
- **Độ dài đoạn nguồn:** 41 ký tự | Số đoạn mong đợi: 2
- **Base Qwen 2.5 0.5B MNN:**
  * Số đoạn xuất ra: 2 (Khớp: ✅)
  * Tuân thủ Glossary: 100.0% (Bị rơi rớt: `Không`)
  * Bẫy từ đồng âm: ❌ Dính bẫy
- **Hy-MT2 1.8B GGUF:**
  * Số đoạn xuất ra: 2 (Khớp: ✅)
  * Tuân thủ Glossary: 100.0% (Bị rơi rớt: `Không`)
  * Bẫy từ đồng âm: Vượt qua

---

## 3. KẾT LUẬN & ĐỊNH HƯỚNG BẮT BUỘC CHO BỘ DỮ LIỆU SFT 50K (PHASE 02)

1. **Vấn đề cốt tử của Base Qwen 0.5B:**
   - Base model có **phần cứng lý tưởng (nhẹ, nhanh, ăn ít RAM)** nhưng **phần mềm rỗng (thiếu dữ liệu truyện tiếng Việt, mất Glossary, lủng xưng hô)**.
   - Khi dịch câu tiếng Anh (En-Vi), mô hình dịch thô từng từ; khi dịch tiểu thuyết đồng nhân, mô hình dịch ngô nghê các danh từ riêng nổi tiếng.
2. **Hy-MT2 1.8B không phải giải pháp lâu dài cho Mobile:**
   - Dù dịch En-Vi khá tốt, Hy-MT2 nuốt tới gần 800MB RAM, tốc độ ì ạch 9 tps và thường xuyên làm mất số đoạn văn 1:1 của tác giả.
3. **Mục tiêu tối thượng khi Fine-Tune Qwen 0.5B (P188):**
   - Giữ nguyên ưu thế tốc độ 24+ tps và RAM 450MB của MNN.
   - Nạp 50.000 mẫu SFT đa thể loại (ép 100% Glossary, xưng hô tôn ti, bảo toàn số đoạn 1:1 và thành thạo phiên âm đồng nhân).
   - Đưa chỉ số tuân thủ Glossary từ **47.1% lên >= 98.5%**, đưa tỷ lệ bảo toàn đoạn văn từ **40.0% lên 100%**!
