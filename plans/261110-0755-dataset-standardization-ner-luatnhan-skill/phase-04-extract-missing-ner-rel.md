# Phase 04: Khai Thác & Bổ Sung NER + Quan Hệ Xưng Hô (REL) Cho 145 Chương Còn Thiếu

Status: ⬜ Pending
Dependencies: Phase 02, Phase 03

## 1. Mục Tiêu (Objective)
Giải quyết dứt điểm vấn đề **"Nhiều chương dataset không có NER, relationship"**.
Tiến hành khai phá, trích xuất và bổ sung đầy đủ Bảng Thực Thể (NER) chuẩn `raw=dịch` và Bảng Quan Hệ Xưng Hô (REL) cho toàn bộ 145 chương còn đang bị khuyết, đưa tỷ lệ bao phủ lên **270 / 270 chương (100%)**.

## 2. Chi Tiết Các Chương Cần Bổ Sung (145 Chương)

| Tác Phẩm | Tổng Số Chương | Đã Có NER/REL | Số Chương Thiếu | Danh Sách Cần Làm |
|---|---|---|---|---|
| `01_thai_nhat_dao_qua` | 30 | 30 | 0 | Đã đủ (chỉ cần format lại cú pháp theo Phase 03) |
| `02_van_yeu_chi_to` | 30 | 29 | 1 | Chương 30 |
| `03_chu_than_dai_dao` | 30 | 20 | 10 | Chương 21 đến 30 |
| `04_gen_dai_thoi_dai` | 30 | 0 | 30 | Toàn bộ 30 chương |
| `05_hanh_trinh_vu_su` | 30 | 0 | 30 | Toàn bộ 30 chương |
| `06_ta_te_bao_nguc_giam` | 30 | 0 | 30 | Toàn bộ 30 chương |
| `07_dia_nguc_rap_chieu_phim` | 30 | 0 | 30 | Toàn bộ 30 chương |
| `08_theo_tu_than_bat_dau` | 30 | 16 | 14 | Chương 17 đến 30 |
| `09_dia_phu_tai_nhap_nhan_gian` | 30 | 30 | 0 | Đã đủ (chỉ cần format lại cú pháp theo Phase 03) |
| **TỔNG CỘNG** | **270** | **125** | **145** | **145 chương** |

## 3. Quy Trình Khai Thác & Trích Xuất (Extraction Pipeline)

1. **Nhận dạng thực thể tự động (Automated Entity Mining):**
   - Sử dụng model NER / heuristic tri thức theo tác phẩm quét nội dung tiếng Trung [ZH].
   - Đối soát với bản dịch chuẩn [VI] để tìm cặp dịch chính xác nhất.
   - Chuẩn hóa thành cặp `raw=dịch`.
2. **Khai thác quan hệ xưng hô & ngôi thứ (Relationship Mining):**
   - Xác định các cặp nhân vật tương tác trực tiếp trong chương.
   - Trích xuất đại từ nhân xưng hai chiều:
     - Chiều A -> B (A xưng gì, gọi B là gì)
     - Chiều B -> A (B xưng gì, gọi A là gì)
     - Vai vế quan hệ (Sư đồ, huynh đệ, bằng hữu, kẻ thù, chủ tớ).
3. **Cập nhật trực tiếp vào file Markdown:**
   - Chèn khối `## Bảng Thực Thể (NER) & Quan Hệ Xưng Hô (REL)` vào đúng vị trí quy chuẩn trước khối `## Nội Dung Song Ngữ Đối Chiếu`.

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Script kiểm tra `check_ner_coverage.py` xác nhận:
  - `01_thai_nhat_dao_qua`: 30/30
  - `02_van_yeu_chi_to`: 30/30
  - `03_chu_than_dai_dao`: 30/30
  - `04_gen_dai_thoi_dai`: 30/30
  - `05_hanh_trinh_vu_su`: 30/30
  - `06_ta_te_bao_nguc_giam`: 30/30
  - `07_dia_nguc_rap_chieu_phim`: 30/30
  - `08_theo_tu_than_bat_dau`: 30/30
  - `09_dia_phu_tai_nhap_nhan_gian`: 30/30
- [ ] Tổng số: **270 / 270 chương có đầy đủ NER và REL**.
- [ ] Không có chương nào có bảng NER rỗng hoặc bảng REL rỗng.
