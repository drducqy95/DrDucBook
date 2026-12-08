# Phase 04: Dataset Quality Scanner & Anomaly Fixer

- **Trạng thái:** ⬜ Pending
- **Mục tiêu:** Quét toàn bộ 270 chương để phát hiện và khắc phục các lỗi lệch ngữ nghĩa do thuật toán Dynamic Programming (DP) tự động trước đây gây ra (ví dụ: gán nhầm câu Hán dài vào `BONG!!`, `RẦM!!`, `TÍT TÍT!!`, nhân vật gọi tên cộc lốc).

---

## 1. Yêu Cầu Kỹ Thuật

### 1.1. Công Cụ Quét Dị Thường (Dataset Quality Auditor)
- Xây dựng `tools/dataset_quality_auditor.py` với các bộ lọc quy chuẩn:
  1. **Rule Anomaly-1 (Severe Length Ratio):**
     - Đánh dấu các đoạn có `len(ZH) > 25` nhưng `len(VI) < 15` (tỷ lệ dưới 0.20x).
     - Đánh dấu các đoạn có `len(VI) / len(ZH) > 4.0x`.
  2. **Rule Anomaly-2 (Placeholder & Noise Words):**
     - Phát hiện các từ tượng thanh vô nghĩa hoặc cảm thán cộc lốc được gán cho câu văn miêu tả dài: `BONG`, `RẦM`, `TÍT`, `OÀNH`, `ĐÙNG`, `BÀNH`, `Tình cờ?`, `Đi dạo sao?`, `Nhà!`, `Không dễ dàng.`,...
  3. **Rule Anomaly-3 (Dialogue Quote Mismatch):**
     - Câu Hán có dấu ngoặc kép `“...”` nhưng câu Việt hoàn toàn không có dấu hội thoại và ngược lại.
  4. **Rule Anomaly-4 (Placeholder Text):**
     - Phát hiện các đoạn chứa `(Bản dịch chuẩn đang đồng bộ)` hoặc để trống.

### 1.2. Công Cụ Vá & Tái Căn Chỉnh (Dataset Anomaly Repair)
- Xây dựng `tools/dataset_anomaly_repair.py`:
  - **Tự động tìm kiếm nguồn dịch thật:**
    - Nếu bộ truyện có file EPUB chuẩn trong `tools/Dataset/`, đọc lại ngữ cảnh xung quanh đoạn lệch để tìm câu dịch tương ứng bị bỏ sót hoặc gộp nhầm.
  - **Fallback Hiệu Chuẩn Chất Lượng:**
    - Với những câu miêu tả bị gán nhầm vào `BONG!!` hay `RẦM!!`:
      - Sử dụng bản Convert QT2025 đã được thế NER chuẩn xác kết hợp quy tắc văn phong để sinh câu dịch tạm thời hoàn chỉnh, thay thế từ rác.
      - Đánh dấu trạng thái đoạn này cần người dùng rà soát trên giao diện Studio.

---

## 2. Các Bước Thực Hiện

1. Tạo `tools/dataset_quality_auditor.py` và xuất báo cáo `anomaly_report.json`.
2. Phân loại mức độ nghiêm trọng (Critical: Rác/Hư hỏng ngữ nghĩa vs Warning: Tỷ lệ lệch nhẹ do hội thoại ngắn).
3. Tạo `tools/dataset_anomaly_repair.py` để xử lý triệt để toàn bộ các trường hợp Critical.
4. Chạy lại audit để đảm bảo 0% lỗi rác tồn đọng.
