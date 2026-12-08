# Phase 05: Re-Cataloging, Quality Gate & E2E Verification

- **Trạng thái:** ⬜ Pending
- **Mục tiêu:** Cập nhật lại chỉ số thực tế trong `audit_catalog.json` (xóa bỏ 100% ảo); kiểm thử E2E giao diện Studio Kệ Sách và trình soạn thảo mở rộng; chạy kiểm thử đảm bảo nguyên tắc Zero-Pollution cho huấn luyện mô hình.

---

## 1. Yêu Cầu Kỹ Thuật

### 1.1. Chuẩn Hóa Lại Trạng Thái Catalog Thực Tế
- Thay vì gắn mác toàn bộ 270 chương là `100% Hoàn Thành`, hệ thống sẽ chấm điểm từng chương:
  - `🟢 Đã checkin`: 100% các đoạn không có lỗi tỷ lệ cực đoan, không có từ rác, đã được người dùng hoặc engine hiệu chuẩn xác nhận.
  - `🟡 Đang làm`: Đang trong quá trình rà soát (có các đoạn nghi vấn vừa được sửa lỗi hoặc cần duyệt).
  - `⚪ Chưa làm`: Chương mới nạp hoặc còn nhiều đoạn cần đối soát.
- Cập nhật số liệu thực tế lên giao diện Kệ Sách (ví dụ: `45 / 270 Chương Đã Hiệu Chuẩn Tuyệt Đối`).

### 1.2. Kiểm Thử Giao Diện & Trải Nghiệm Người Dùng (E2E Test)
- Viết test `tests/test_ui_compact_and_editor_expanded.py`:
  - Kiểm tra Kệ Sách render gọn gàng, không bị tràn màn hình.
  - Kiểm tra nút Toggle Mục Lục mở rộng diện tích soạn thảo thành công.
  - Kiểm tra tính năng Auto-resize textarea khi gõ hoặc tải trang.
  - Kiểm tra nút Ẩn/Hiện cột QT.

### 1.3. Kiểm Thử Zero-Pollution & Chất Lượng Xuất Dataset
- Chạy `tests/test_dataset_quality_guarantee.py`:
  - Xuất thử dataset ChatML / Alpaca từ các chương đã checkin.
  - Khẳng định 100% không còn câu nào chứa `BONG!!`, `RẦM!!`, `TÍT TÍT!!`, hoặc lẫn từ ngữ thô của Convert QT vào bản dịch tiếng Việt mục tiêu.

---

## 2. Các Bước Thực Hiện

1. Chạy cập nhật lại `data/audit_dataset_readable/audit_catalog.json`.
2. Tạo và thực thi test suite: `python -m unittest tests/test_ui_compact_and_editor_expanded.py` và `tests/test_dataset_quality_guarantee.py`.
3. Kiểm tra thực tế trên trình duyệt tại `http://127.0.0.1:8765`.
4. Tổng kết báo cáo và cập nhật Trinity State.
