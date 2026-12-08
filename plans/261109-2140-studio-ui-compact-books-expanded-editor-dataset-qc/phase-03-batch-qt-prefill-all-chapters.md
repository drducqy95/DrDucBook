# Phase 03: Batch QT2025 Pre-fill Toàn Bộ 270 Chương

- **Trạng thái:** ⬜ Pending
- **Mục tiêu:** Chạy batch convert QT2025 cho toàn bộ 267 chương còn thiếu trong `data/audit_dataset_readable/`, đảm bảo 100% các đoạn đều có bản Convert QT tham khảo chất lượng cao, có ưu tiên thế từ thực thể (NER).

---

## 1. Yêu Cầu Kỹ Thuật

### 1.1. Tự Động Hóa Batch Convert QT2025
- Viết công cụ `tools/batch_prefill_qt2025.py`:
  - Đọc danh sách tất cả các file Markdown trong `data/audit_dataset_readable/*/*.md`.
  - Kiểm tra xem file đã có `> **[QT]**` chưa:
    - Nếu đã có $\rightarrow$ Kiểm tra xem có dòng `(Chưa có bản convert)` không; nếu có thì cập nhật.
    - Nếu chưa có $\rightarrow$ Trích xuất từng đoạn `> **[ZH]**`, nạp từ điển `NovelKnowledgeBaseManager` của bộ truyện đó (ưu tiên NER), sau đó đưa qua `QT2025Engine.convert_paragraph()`.
  - Chèn dòng `> **[QT]** <nội dung convert>` vào giữa `> **[ZH]**` và `> **[VI]**`.
  - Ghi đè an toàn vào file Markdown.

### 1.2. Đảm Bảo Hiệu Năng & Độ Chính Xác
- Sử dụng cơ chế mmap và bộ nhớ RAM của `QT2025Engine` đã được tối ưu hóa ở Milestone P193 (xử lý ~0.78 ms/đoạn).
- Tổng số ~21.700 đoạn văn trong 270 chương sẽ hoàn tất trong vòng dưới 25 giây.
- Sau khi chạy, kiểm tra 100% 270 file:
  - Khẳng định không còn bất kỳ dòng `(Chưa có bản convert)` nào tồn tại.

---

## 2. Các Bước Thực Hiện

1. Tạo file `tools/batch_prefill_qt2025.py`.
2. Chạy thử nghiệm trên 1 chương mẫu của `02_van_yeu_chi_to`.
3. Kiểm tra tính toàn vẹn và định dạng Markdown (bảo toàn cấu trúc bảng NER, REL, và các đoạn [ZH], [QT], [VI]).
4. Chạy toàn diện trên tất cả 270 chương.
5. Viết test kiểm tra khẳng định 270/270 chương đều có `> **[QT]**`.
