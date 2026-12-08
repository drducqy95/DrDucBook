# Phase 05: Kiểm Định Toàn Diện, Test Suite Mock Khách/Chủ & Update Trinity

Status: ✅ DONE
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04

## 1. Mục Tiêu (Objective)
Tiến hành kiểm thử tự động toàn diện các tính năng mới: Phân quyền Chủ/Khách, đóng gói Hugging Face Space Docker, cô lập dữ liệu khách (zero pollution), API gợi ý Quick-NER, Quick-REL tag cloud, và Mobile Responsive; đồng thời cập nhật trạng thái tiến độ vào `project_progress.json` (Milestone P198).

---

## 2. Kịch Bản Kiểm Thử (Test Suite Matrix)

### 2.1. Test 1: Kiểm Tra Phân Quyền Chủ / Khách & Zero Pollution
- Yêu cầu không có token ➔ Mặc định là Guest.
- Guest thực hiện lưu ➔ Không ghi đè file trên disk, dữ liệu trả về phiên làm việc, hỗ trợ tải file.
- Gửi passcode đúng ➔ Nhận token Owner hợp lệ.
- Owner thực hiện lưu ➔ Ghi đè file trên disk và kích hoạt tiến trình đồng bộ HF.

### 2.2. Test 2: Kiểm Tra Responsive Mobile Layout
- Kiểm tra mã CSS `@media (max-width: 768px)` và meta viewport.
- Xác thực các thành phần: Drawer mục lục, Bottom floating action bar, Auto-resize text box, Touch-friendly button sizes (>= 44px).

### 2.3. Test 3: Kiểm Tra API Gợi Ý Thực Thể (`/api/suggest_entity`)
- Kiểm tra gợi ý Hán Việt tự động từ `hanviet_dict.json`.
- Kiểm tra gợi ý tên quốc tế tự động (Ichigo, Rukia, Glenn, Cass).
- Kiểm tra định dạng trả về khóa cứng cú pháp `raw=dịch`.

### 2.4. Test 4: Kiểm Tra Quy Trình Gán Quan Hệ Nhanh (Quick-REL Tag Workflow)
- Kiểm tra tính toàn vẹn của tag cloud nhân vật.
- Kiểm tra các mẫu vai vế điền đúng đại từ xưng hô 2 chiều (Sư đồ, Huynh đệ, Tử địch...).

### 2.5. Test 5: Kiểm Tra Đóng Gói Docker & Hugging Face Space Metadata
- Kiểm tra `Dockerfile` chuẩn non-root user và port 7860.
- Kiểm tra YAML header trong `README.md` (`sdk: docker`, `app_port: 7860`).

---

## 3. Cập Nhật Hồ Sơ Trinity
- Cập nhật `project_progress.json` với Milestone P198 đạt `DONE 100%`.
- Cập nhật `.brain/session.json` và lưu Trinity Memory.
