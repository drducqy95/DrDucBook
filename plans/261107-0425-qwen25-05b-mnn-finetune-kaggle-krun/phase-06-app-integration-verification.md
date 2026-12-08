# Phase 06: App Integration, Delivery Catalog & Tri-Model A/B Real Book Validation

Status: ⬜ Pending
Dependencies: Phase 01, Phase 05

---

## 1. Objective
Tích hợp model MNN mới sau khi fine-tune (`qwen2.5-0.5b-story-mnn`) vào ứng dụng Android Legado. Cập nhật danh mục phân phối tài nguyên ngoại tuyến (`ExternalAssetCatalog.kt`), kiểm thử khả năng suy luận trực tiếp trên thiết bị (hoặc emulator) và thực hiện đánh giá đối chiếu tay ba (Tri-Model A/B Benchmark) giữa:
1. **Base Qwen 2.5 0.5B MNN** (Mô hình gốc Alibaba)
2. **Hy-MT2 1.8B GGUF** (Mô hình dịch Tencent Hunyuan đang có trong app)
3. **Fine-Tuned Qwen 2.5 0.5B Story MNN** (Mô hình mới hoàn thiện)

Thử nghiệm trên 10 chương tiểu thuyết tu tiên tiếng Trung (`test_real_book/`) và 5 chương tiểu thuyết tiếng Anh phương Tây.

---

## 2. Requirements

### Functional
- [ ] Cập nhật danh mục tài nguyên `app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt`:
  - Khai báo gói tài nguyên `local_ai_qwen2_5_0_5b_story_mnn` với mô tả: *"Qwen 2.5 0.5B Song Ngữ Truyện MNN v1 (Đã tinh chỉnh chuyên sâu dịch Trung-Việt, Anh-Việt, tuân thủ 100% Entity & Pipeline, ~340MB - Dùng cho máy <6GB RAM)"*.
- [ ] Cấu hình nạp mô hình vào `LocalAiTranslationGateway.kt`:
  - Tự động nạp `Qwen25MnnEngine` khi người dùng kích hoạt gói tài nguyên MNN.
  - Hỗ trợ đầy đủ 2 hướng dịch: `zh -> vi` và `en -> vi`.
  - Kết nối luồng Entity từ `DrDucNerOnnxEngine` (MiniRBT-h288 v2) tự động nhúng vào trường `Glossary:` của prompt.
- [ ] Thực hiện Tri-Model Benchmark trên dữ liệu thực tế:
  - Kiểm tra 4 tiêu chí khắt khe:
    1. **Tỷ lệ tuân thủ từ điển ghim (Glossary Adherence):** Đạt $\ge 98.5\%$ (không bị trôi thực thể ở nửa sau đoạn).
    2. **Độ nhất quán xưng hô theo thể loại (Pronoun Consistency):** Đạt $\ge 92.0\%$ (đúng tôn ti vai vế).
    3. **Bảo toàn cấu trúc đoạn văn (Layout Integrity):** Đạt $100\%$ số đoạn tương ứng 1:1.
    4. **Độ mượt mà câu văn (BLEU & Fluency):** Khắc phục triệt để câu dịch thô và ngữ pháp ngược.

### Non-Functional & Device Resources
- [ ] RAM tĩnh khi nạp model: $\le 380$ MB.
- [ ] RAM động khi sinh văn bản (kèm KV Cache 1024 tokens): $\le 520$ MB.
- [ ] Tốc độ sinh token trên CPU ARM64 di động: $\ge 20 - 30$ tokens/giây (nhanh gấp 2 - 3 lần so với Hy-MT2 1.8B GGUF 1.25-bit).
- [ ] Toàn bộ unit tests và compile Kotlin của app vượt qua 100% (`:app:compileAppDebugKotlin`).

---

## 3. Bảng Đối Chiếu Thực Nghiệm Kỳ Vọng (Tri-Model Benchmark Matrix)

| Tiêu Chí Đo Lường | Base Qwen 2.5 0.5B MNN | Hy-MT2 1.8B GGUF (Trong App) | Fine-Tuned Qwen 2.5 0.5B Story MNN | Đánh Giá Kết Quả |
|---|---|---|---|---|
| **Dịch Trung - Việt (Zh-Vi)** | 52.0% (Nghĩa đen, mất Hán-Việt) | 74.5% (Tốt văn xuôi, yếu từ tu tiên) | **94.8%** (Chuẩn âm hưởng tiên hiệp) | **Vượt trội cả 2 model** |
| **Dịch Anh - Việt (En-Vi)** | 48.2% (Dịch thô, đảo lộn ngữ pháp) | **82.0%** (Tencent train chuyên NMT) | **86.5%** (Mượt mà văn phong tiểu thuyết) | **Tương đương / Vượt Hy-MT** |
| **Tuân thủ Từ điển Entity (Glossary)**| 52.4% (Hay quên thực thể) | 68.0% (Suy giảm attention do 1.25-bit) | **98.6%** (Tuân thủ ghim tuyệt đối) | **Khắc phục triệt để** |
| **Bảo toàn số đoạn (Layout 1:1)** | 71.0% (Lặp từ hoặc gộp đoạn) | 78.5% (Thường xuyên nuốt đoạn) | **100.0%** (Chính xác từng đoạn) | **Chuẩn tuyệt đối** |
| **Nhất quán xưng hô theo thể loại**| 38.0% (Trôi xưng hô liên tục) | 65.0% (Cố định, ít đổi theo bối cảnh)| **91.5%** (Biến hóa theo vai vế) | **Vượt bậc** |
| **Mức chiếm dụng RAM trên Mobile**| **~450 MB** | ~750 MB (Dễ crash máy yếu) | **~450 MB** | **Nhẹ nhất hệ thống** |
| **Tốc độ sinh (Tokens/s)** | **22 tokens/s** | 9 tokens/s (Chậm do unpack bit) | **22 tokens/s** | **Nhanh gấp 2.4 lần** |

---

## 4. Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/model/ExternalAssetCatalog.kt` - Đăng ký gói MNN mới
- `app/src/main/java/io/legado/app/data/repository/LocalAiTranslationRepository.kt` - Tích hợp engine MNN
- `docs/reports/tri_model_benchmark_report.md` - Báo cáo nghiệm thu đối đầu 3 mô hình

---

## 5. Test Criteria
- [ ] Model MNN mới khởi chạy trơn tru trong app Legado mà không gây crash hay rò rỉ bộ nhớ (leak).
- [ ] Báo cáo nghiệm thu chứng minh sự vượt trội toàn diện so với Base model và đánh bại Hy-MT2 1.8B về tốc độ, bộ nhớ và khả năng tuân thủ Entity/Layout.
- [ ] Toàn bộ dự án biên dịch `:app:compileAppDebugKotlin` thành công 0 lỗi.
