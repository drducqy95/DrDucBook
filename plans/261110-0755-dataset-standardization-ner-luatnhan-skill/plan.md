# Plan: Chuẩn Hóa Toàn Diện Dataset 270 Chương, Hoàn Thiện LuatNhan, Khắc Phục NER & Tên Riêng Ngoại Lai, Xây Dựng Skill Story-Dataset-Engineer

- **Mã kế hoạch:** `261110-0755-dataset-standardization-ner-luatnhan-skill`
- **Milestone:** P197
- **Thời gian khởi tạo:** 2026-11-10T07:55:00+07:00
- **Trạng thái:** 🟢 Completed (100% Verified)
- **Kiến trúc:** Antigravity Trinity Protocol v1.0 (Governance - Infrastructure - Knowledge)

---

## 1. Bối Cảnh & Vấn Đề Cốt Lõi (Problem Statement)

Qua đánh giá kiểm định thực tế và phản hồi của người dùng, chất lượng dataset 270 chương hiện tại vẫn còn các lỗi nghiêm trọng sau:

1. **Hơn một nửa số chương thiếu hoàn toàn bảng NER và Quan hệ xưng hô (REL):**
   - Hiện chỉ có 125/270 chương có NER/REL.
   - **145 chương hoàn toàn thiếu NER & REL**, gồm:
     - `04_gen_dai_thoi_dai`: thiếu 30/30 chương (100%).
     - `05_hanh_trinh_vu_su`: thiếu 30/30 chương (100%).
     - `06_ta_te_bao_nguc_giam`: thiếu 30/30 chương (100%).
     - `07_dia_nguc_rap_chieu_phim`: thiếu 30/30 chương (100%).
     - `08_theo_tu_than_bat_dau`: thiếu 14/30 chương (47%).
     - `03_chu_than_dai_dao`: thiếu 10/30 chương (33%).
     - `02_van_yeu_chi_to`: thiếu 1/30 chương.

2. **Cú pháp NER sai lệch so với quy chuẩn huấn luyện:**
   - Nhiều chương lồng ghép chú thích dài dòng vào ô dịch (ví dụ: `Nam, nhân vật chính, 17 tuổi, xưng hô 'ta / hắn'`).
   - Gom nhóm nhiều bí danh bằng dấu gạch chéo `//` hoặc `/` (ví dụ: `A / B = C / D // chú thích...`).
   - **Quy chuẩn bắt buộc:** Cú pháp NER phải tuyệt đối là `raw=dịch` (nguyên tác tiếng Trung = bản dịch tiếng Việt chuẩn). Mỗi thực thể 1 dòng riêng, không gom nhóm `//`, không chú thích rác làm bẩn token vocabulary khi huấn luyện mô hình.

3. **Tên riêng nước ngoài, Nhật, Hàn chưa được chuyển ngữ chuẩn xác:**
   - Các bộ truyện mang yếu tố phương Tây, Nhật Bản, Anime/Cthulhu:
     - `04_gen_dai_thoi_dai` (Khoa huyễn viễn tưởng: Richard, Anja, Miller...).
     - `05_hanh_trinh_vu_su` (Phù thủy phương Tây: Glenn, Ange, Norris, Alice, Black Isotta...).
     - `06_ta_te_bao_nguc_giam` (Cthulhu / Steampunk: Cass, Sophia, Demps, Mia, Han Dong...).
     - `07_dia_nguc_rap_chieu_phim` (Phim kinh dị Nhật / Thế giới: Sadako, Kayako, Saeki, Toshio, Sato...).
     - `08_theo_tu_than_bat_dau` (Bleach thế giới Anime: Kurosaki Ichigo, Kuchiki Rukia, Aizen Sousuke, Zaraki Kenpachi, Trảm Hồn Đao...).
   - Hiện nhiều tên bị để dạng Hán Việt thô thiển ("Cách Lâm", "Tạp Tư", "Hắc Kỳ Nhất Hộ", "Hủ Mộc Lộ Kỳ Á") hoặc sót Hán tự gốc, làm giảm nghiêm trọng tính tự nhiên và chuẩn mực dịch thuật.

4. **Hệ thống QuickTranslator thiếu LuatNhan chuyển đổi ngữ pháp hoàn chỉnh:**
   - Bản convert QT còn sót nhiều cấu trúc ngược ngữ pháp tiếng Trung: `Định ngữ + đích + Danh từ`, giới từ `ở... trên/dưới`, sở hữu cách `của`, các từ đệm `đích`, `địa`, `đắc`.
   - Chưa có một **Skill chuyên sâu chuẩn Trinity** đóng gói toàn bộ quy trình, công cụ và quy tắc tạo dataset cho Agent.

---

## 2. Mục Tiêu Kỹ Thuật (Verifiable Goals)

1. **Phủ kín 100% NER & REL cho toàn bộ 270 chương** (01 đến 09, mỗi bộ 30 chương).
2. **Chuẩn hóa 100% cú pháp NER:** Mỗi dòng là một cặp đơn lập `raw=dịch`, không chú thích, không gom nhóm `//`.
3. **Bản đồ hóa tên riêng ngoại lai (Âu Mỹ, Nhật, Hàn):** Bản dịch Việt hóa chuẩn thói quen đọc (Ví dụ: `Kurosaki Ichigo`, `Kuchiki Rukia`, `Glenn`, `Cass`, `Sadako`).
4. **Nâng cấp toàn diện `LuatNhan.txt` & Engine QT2025:** Tự động đảo ngữ cú pháp, khử `đích/địa`, chuyển ngữ mượt mà.
5. **Xây dựng Skill `story-dataset-engineer`:** Đóng gói toàn bộ kiến thức, quy chuẩn, script trích xuất, QC gate thành một Agent Skill tái sử dụng lâu dài.

---

## 3. Lộ Trình 6 Phases Chi Tiết

| Phase | Tên Giai Đoạn | Mục Tiêu & Sản Phẩm Đầu Ra | Trạng Thái |
|---|---|---|---|
| **Phase 01** | **Nâng Cấp LuatNhan & Cú Pháp Ngữ Pháp QT2025** | Hoàn thiện `LuatNhan.txt` với các luật đảo ngữ cấu trúc `đích`, giới từ, sở hữu cách, câu chữ Ba/Bị; cập nhật `qt2025_engine.py`. | ✅ Complete |
| **Phase 02** | **Xây Dựng Từ Điển Tên Riêng Quốc Tế (Âu Mỹ, Nhật, Hàn)** | Tạo bộ từ điển tên riêng chuyên biệt cho 5 bộ truyện ngoại lai (04, 05, 06, 07, 08); ánh xạ chuẩn Romaji/Tây phương. | ✅ Complete |
| **Phase 03** | **Chuẩn Hóa Cú Pháp NER Toàn Bộ Dataset (`raw=dịch`)** | Quét và định dạng lại toàn bộ NER hiện có; loại bỏ chú thích trong ô dịch; tách rời các nhóm gộp `//` thành từng dòng đơn. | ✅ Complete |
| **Phase 04** | **Trích Xuất & Điền Đầy Đủ NER + REL Cho 145 Chương Còn Lại** | Khai phá thực thể và quan hệ xưng hô cho toàn bộ 145 chương của các bộ 04, 05, 06, 07, 08, 03, 02; đạt 270/270 chương 100%. | ✅ Complete |
| **Phase 05** | **Xây Dựng Chuyên Sâu Skill `story-dataset-engineer`** | Đóng gói Skill đầy đủ `SKILL.md`, `references/`, `scripts/` hỗ trợ tự động trích xuất, validate và export dataset. | ✅ Complete |
| **Phase 06** | **QC Gate Kiểm Định Toàn Diện & Cập Nhật Trinity State** | Chạy automated test suite kiểm tra 270 chương, zero-error cú pháp, cập nhật `project_progress.json` Milestone P197. | ✅ Complete |

---

## 4. Tệp Tin Tác Động Dự Kiến

- `dist/assets_raw_backup/offline/qt2025/LuatNhan.txt`: Bổ sung hàng trăm luật chuyển đổi ngữ pháp cao cấp.
- `tools/qt2025_engine.py`: Tối ưu engine thực thi LuatNhan thời gian thực và reordering.
- `tools/international_ner_dictionary.py`: Từ điển tên riêng Âu Mỹ, Nhật Bản, Anime.
- `tools/ner_rel_extractor_pipeline.py`: Pipeline trích xuất NER/REL tự động chuẩn `raw=dịch`.
- `data/audit_dataset_readable/*/*.md`: Toàn bộ 270 tệp chương được cập nhật bảng NER `raw=dịch` và REL.
- `.agents/skills/story-dataset-engineer/SKILL.md`: Skill Trinity chuyên sâu cho tạo dataset.
- `C:\Users\vanki\.gemini\config\skills/story-dataset-engineer/SKILL.md`: Bản đồng bộ toàn cục.
- `tests/test_dataset_ner_rel_and_luatnhan_qc.py`: Bộ test kiểm tra 100% 270 chương.

---

## 5. Quy Chuẩn Đánh Giá Hoàn Thành (Definition of Done)

1. `python -c "..."` xác nhận 270 / 270 chương (100%) có đầy đủ bảng NER và bảng REL.
2. 0% dòng NER chứa `//` hoặc chú thích dài dòng trong cột dịch; 100% tuân thủ cấu trúc `raw=dịch`.
3. Tên nhân vật trong các bộ Bleach, Cthulhu, Phù thủy phương Tây hiển thị đúng quy chuẩn quốc tế (không để Hán Việt thô thiển hoặc chữ Hán sót).
4. Bản convert QT2025 áp dụng `LuatNhan.txt` mới dịch chuẩn ngữ pháp tiếng Việt, loại bỏ các cụm đảo ngữ bất hợp lý.
5. Skill `story-dataset-engineer` hoạt động độc lập, có tài liệu và script hỗ trợ tự động.
