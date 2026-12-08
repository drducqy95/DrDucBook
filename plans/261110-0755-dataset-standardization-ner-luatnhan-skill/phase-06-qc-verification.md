# Phase 06: Kiểm Định Chất Lượng Toàn Diện (QC Gate) & Cập Nhật Trạng Thái Trinity

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04, Phase 05

## 1. Mục Tiêu (Objective)
Thực hiện thẩm định tự động toàn diện trên toàn bộ 270 chương truyện (9 bộ x 30 chương) để bảo đảm 100% các tiêu chí chất lượng người dùng đặt ra đã được giải quyết trọn vẹn, không còn bất kỳ lỗi tồn đọng nào.
Cập nhật trạng thái dự án trong `project_progress.json` lên Milestone P197 và lưu Trinity Brain.

## 2. Kịch Bản Kiểm Định (Test Matrix)

### 2.1. Test 1: Kiểm Tra Độ Phủ NER & REL
- Đầu vào: Toàn bộ 270 file `.md` trong `data/audit_dataset_readable/`.
- Tiêu chí ĐẠT:
  - 270 / 270 chương đều có khối `### 1. Thực Thể (Named Entities - NER)` chứa ít nhất 5 thực thể.
  - 270 / 270 chương đều có khối `### 2. Quan Hệ Xưng Hô & Ngôi Thứ (REL)` chứa ít nhất 1 quan hệ xưng hô.
  - 0 chương thiếu.

### 2.2. Test 2: Kiểm Tra Cú Pháp NER Chuẩn `raw=dịch`
- Đầu vào: Toàn bộ dòng trong bảng NER của 270 chương.
- Tiêu chí ĐẠT:
  - 0 dòng chứa dấu `//` hoặc dấu `/` trong ô tên nguyên tác hay bản dịch.
  - 0 dòng chứa chú thích ngữ cảnh / tiểu sử nhân vật trong ô bản dịch.
  - Mỗi dòng tuân thủ tuyệt đối định dạng cặp đơn `nguyên_tác=bản_dịch`.

### 2.3. Test 3: Kiểm Tra Tên Riêng Quốc Tế (Âu Mỹ, Nhật Bản)
- Đầu vào: Các chương thuộc các bộ `04_gen_dai_thoi_dai`, `05_hanh_trinh_vu_su`, `06_ta_te_bao_nguc_giam`, `07_dia_nguc_rap_chieu_phim`, `08_theo_tu_than_bat_dau`.
- Tiêu chí ĐẠT:
  - Các tên nổi tiếng (Ichigo, Rukia, Cass, Sophia, Glenn, Ange, Sadako...) xuất hiện với tên quốc tế / Romaji chuẩn.
  - Không còn hiện tượng để nguyên chữ Hán hoặc dịch Hán Việt thô thiển ("Hắc Kỳ Nhất Hộ", "Tạp Tư", "Cách Lâm").

### 2.4. Test 4: Kiểm Tra Chất Lượng Bản Convert QT2025 với LuatNhan Mới
- Đầu vào: Các câu phức tạp có đảo ngữ định ngữ, giới từ kết cấu, sở hữu cách.
- Tiêu chí ĐẠT:
  - Không còn hiện tượng `màu đỏ đích áo`, `tại trong rừng rậm`, `hắn đích kiếm`.
  - Tỷ lệ khử `đích/địa` đạt > 95% trên các ngữ cảnh không phải danh từ.

### 2.5. Test 5: Kiểm Tra Hoạt Động Của Skill `story-dataset-engineer`
- Kiểm tra nạp skill, chạy thử script trích xuất và script kiểm định tự động.

## 3. Cập Nhật Hồ Sơ Trinity State
1. Cập nhật `project_progress.json`:
   - Thêm Milestone `P197: Toàn Diện Chuẩn Hóa Dataset 270 Chương, Hoàn Thiện LuatNhan & Cú Pháp NER, Chuyển Ngữ Tên Ngoại Lai, Xây Dựng Skill Story-Dataset-Engineer`.
   - Đánh dấu trạng thái các task tương ứng.
2. Cập nhật `all_global_errors.jsonl` nếu phát hiện bất kỳ bug nào trong quá trình chạy test.
3. Chạy `python C:\Users\vanki\.gemini\antigravity\scripts\trinity_cli.py` lưu decision page và entity page.

## 4. Tiêu Chí Hoàn Thành (Definition of Done)
- [ ] Tệp test `tests/test_dataset_ner_rel_and_luatnhan_qc.py` chạy qua 100% không có lỗi.
- [ ] Toàn bộ báo cáo kiểm định được xuất ra file JSON/Markdown minh bạch.
