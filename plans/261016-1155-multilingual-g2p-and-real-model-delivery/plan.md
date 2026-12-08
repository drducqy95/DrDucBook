# Plan: Nạp Đầy Đủ Hệ Thống Luận Âm Đa Ngữ (Anh, Nhật, Hàn, Latin) Cho Piper/Valtec/ZeroTTS & Tải Về Đóng Gói Tất Cả Model (Sẵn Sàng & Huấn Luyện)

Created: 2026-10-16T12:05:00+07:00
Status: 🟡 In Progress (Awaiting User Review)

---

## 1. Overview & Phân Tích Yêu Cầu

### Yêu Cầu 1: Hệ thống luận âm đa ngữ (Anh, Nhật, Hàn, Latin)
- **Tiếng Anh**: Từ điển 3.000+ từ thông dụng & thuật ngữ RPG/Fantasy + Bộ giải mã quy tắc Letter-to-Sound (Magic E, tiền tố/hậu tố, nguyên âm/phụ âm ghép).
- **Tiếng Nhật**: Bảng Hepburn mở rộng + Xúc âm (Sokuon) + Trường âm (Chouon) + **Bộ chuyển đổi trực tiếp ký tự gốc Kana (Hiragana & Katakana)** sang IPA.
- **Tiếng Hàn**: **Thuật toán toán học giải mã toàn bộ 11.172 ký tự Hangul Unicode** (`0xAC00`..`0xD7A3`) thành Choseong-Jungseong-Jongseong IPA + Từ điển Revised Romanization thuật ngữ K-novel/Manhwa.
- **Latin Tây Âu**: Bảng biến âm tiếng Pháp, Đức, Ý.

### Yêu Cầu 2: Khả năng áp dụng cho các model TTS có sẵn trong hệ thống
1. **Các model Piper có sẵn (20+ voice: Adam, Ban Mai, John, Lac Phi, Mai Phuong...)**:
   - **HOÀN TOÀN TƯƠNG THÍCH 100%**. Vì toàn bộ voice Piper dùng chung `PiperDirectOnnxEngine` và `PiperPhonemeHarmonizer`, khi nâng cấp `CascadingG2pFrontend`, tất cả các voice có sẵn đều tự động luận âm đa ngữ ngay lập tức mà không cần chỉnh sửa weights.
2. **Model Valtec (`Valtec Vietnamese TTS`)**:
   - **TƯƠNG THÍCH KHI KẾT NỐI G2P**. Valtec VITS dùng bảng ký hiệu IPA tương đương (`symbol_to_id`). Ta chỉ cần đấu nối `CascadingG2pFrontend` + `PiperPhonemeHarmonizer` vào `ValtecOnnxTtsEngine` thay vì `VietnameseG2p` đơn ngữ cũ.
3. **Model ZeroTTS (`ZeroTTS Base + Mai Chi`)**:
   - **TƯƠNG THÍCH THÔNG QUA LỚP PHIÊN ÂM TIỀN XỬ LÝ (Transliteration Layer)**. ZeroTTS nhận BPE Subword Tokens từ chữ viết. Bằng cách chèn lớp tiền xử lý chuyển đổi Kana $\rightarrow$ Romaji/Việt hóa, Hangul $\rightarrow$ Latinh hóa trước khi BPE mã hóa, ZeroTTS sẽ đọc trơn tru tất cả từ ngoại lai mà không bị dính mã `<unk>` (nuốt chữ).

### Yêu Cầu 3: Tải về tất cả model thật (Cả model sẵn sàng & model trong kế hoạch huấn luyện)
1. **Model Piper TTS Tiếng Việt Thật**:
   - `vi_VN-vivos-x_low.onnx` (27.8 MB) + config JSON.
   - `vi_VN-25hours_single-low.onnx` (63.1 MB) + config JSON.
2. **Model NLP & LLM Sẵn Sàng (Ready Production Models)**:
   - UIE-Micro: `Casually/uie-micro` ONNX (trích xuất 9 nhóm thực thể + 13 quan hệ).
   - Qwen2.5-0.5B-Instruct ONNX CPU INT4: `onnx-community/Qwen2.5-0.5B-Instruct-ONNX` (`model_q4.onnx` 786MB) kèm tokenizer/config.
   - RWKV-World: `BlinkDL/rwkv-5-world` 0.1B/0.4B.
3. **Model Trong Kế Hoạch Huấn Luyện (Training Pipeline Models)**:
   - **HFL MiniRBT**: `hfl/minirbt-h256` (41.5 MB `pytorch_model.bin` + `config.json` + `vocab.txt`) để phục vụ chưng cất tri thức (Knowledge Distillation) sang 12MB ONNX NER.
   - **BAAI Model**: `BAAI/bge-small-zh-v1.5` (95.8 MB `model.safetensors` + config) để mở rộng tokenizer +7k subwords tiếng Việt và fine-tune embedding/translation.
   - **RWKV-5-World Base**: `BlinkDL/rwkv-5-world` (385 MB `.pth`) để huấn luyện LoRA văn phong dịch tiên hiệp.

---

## 2. Implementation Phases

| Phase | Tên Giai Đoạn | Trọng Tâm Kỹ Thuật | Trạng Thái |
| :--- | :--- | :--- | :--- |
| **01** | **Mở rộng Từ Điển & Quy Tắc Tiếng Anh & Latin** | 3.000+ từ vựng Anh IPA + Rule-based Letter-to-Sound (LTS) + Latin Digraphs (Pháp/Đức/Ý) | ⬜ Pending |
| **02** | **Native Kana, Hangul Engine & Kết Nối Đa Ngữ Cho Piper/Valtec/ZeroTTS** | Engine 11.172 âm Hangul + Kana sang IPA + Đấu nối CascadingG2p vào Valtec + Transliteration cho ZeroTTS | ⬜ Pending |
| **03** | **Tải Về & Đóng Gói Model Thật Piper TTS Tiếng Việt** | Tải `vi_VN-vivos-x_low.onnx` (27.8MB) & `vi_VN-25hours_single-low.onnx` (63.1MB) + đóng gói ZIP | ⬜ Pending |
| **04** | **Tải Về & Đóng Gói Model NLP UIE-Micro & Qwen2.5 ONNX Thật** | Tải UIE-Micro + Qwen2.5-0.5B INT4 ONNX (`model_q4.onnx`) + đóng gói package chuẩn | ⬜ Pending |
| **05** | **Tải Về Các Model Trong Kế Hoạch Huấn Luyện (HFL, BAAI, RWKV)** | Tải HFL MiniRBT-h256 (41.5MB), BAAI bge-small (95.8MB), RWKV-5-World (385MB) vào `tools/training/` | ⬜ Pending |
| **06** | **Đồng Bộ ExternalAssetCatalog, Direct Mirror & UI Manager** | Cập nhật SHA-256 thật, sizeBytes thật, thiết lập direct mirror HuggingFace, kiểm tra UI | ⬜ Pending |
| **07** | **Kiểm Thử Đơn Vị & Xác Minh Live Toàn Diện** | Unit tests cho Kana, Hangul, English LTS, Valtec/ZeroTTS compatibility, và model loading | ⬜ Pending |
