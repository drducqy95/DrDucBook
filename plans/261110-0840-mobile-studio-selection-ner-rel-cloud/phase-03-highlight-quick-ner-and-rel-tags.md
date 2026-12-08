# Phase 03: Highlight Quick-NER & Quick-REL Tag Cloud (1-Chạm Trên Mobile & Desktop)

Status: ✅ DONE
Dependencies: Phase 02

## 1. Mục Tiêu (Objective)
Cung cấp bộ công cụ biên tập thực thể và quan hệ siêu tốc, loại bỏ việc gõ phím thủ công:
1. Bôi đen cụm chữ Hán hoặc tiếng Việt ➔ Hiển thị nút nổi `🏷️ +NER`, tự động gợi ý Hán Việt và bản dịch, khóa cứng chuẩn `raw=dịch`.
2. Gán quan hệ xưng hô qua Đám mây nhân vật và Tag vai vế mẫu 1-chạm, tự động điền đại từ xưng hô 2 chiều A↔B.

---

## 2. Thiết Kế Kỹ Thuật

### 2.1. Selection Listener & Quick-NER Popover
- Lắng nghe cả `touchend` (trên mobile) và `mouseup` / `selectionchange` (trên desktop).
- Tính toán tọa độ hiển thị nút nổi `🏷️ +NER` cách đỉnh vùng chọn 10px để không che văn bản.
- Gọi API `/api/suggest_entity?text=...&novel=...`:
  - Tra cứu âm Hán Việt từ `hanviet_dict.json`.
  - Tra cứu bản dịch từ động cơ ngữ pháp QT2025 và từ điển tên riêng quốc tế `international_ner_dictionary.py`.
  - Hiển thị xem trước định dạng chuẩn `raw=dịch`.
  - Dải nút chọn nhanh phân loại: `PER`, `ORG`, `LOC`, `ITEM`, `SKILL`, `REALM`.
  - 1-click lưu vào dữ liệu chương và `novel_knowledge_base.json`.

### 2.2. Quick-REL Tag Cloud
- Render danh sách nhân vật (`PER`) hiện diện trong chương thành đám mây thẻ bấm.
- Người dùng chạm Nhân vật A, chạm Nhân vật B. Có nút `🔄 Đảo Chiều`.
- Dải Tag vai vế mẫu 1-chạm: `[Sư Đồ]`, `[Huynh Đệ]`, `[Đồng Môn]`, `[Tử Địch]`, `[Chủ Tớ]`, `[Tình Lữ]`, `[Tiền Bối - Hậu Bối]`.
- Tự động điền cách xưng hô 2 chiều (`A -> B` và `B -> A`).
- 1-chạm lưu trực tiếp vào bảng quan hệ.
