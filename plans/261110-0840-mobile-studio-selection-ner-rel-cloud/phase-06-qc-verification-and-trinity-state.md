# Phase 06: Kiểm Định Toàn Diện, Test Suite Mock & Cập Nhật Trinity State

Status: ✅ DONE
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04, Phase 05

## 1. Mục Tiêu (Objective)
Tiến hành kiểm thử tự động toàn diện:
1. Xác thực phân quyền Chủ/Khách, kiểm tra cơ chế Zero Pollution cho Khách.
2. Kiểm tra giao diện Mobile responsive và Drawer mục lục.
3. Kiểm tra các luồng API AI LLM và FLUX.1 (với mock service dự phòng khi không có mạng ngoài).
4. Kiểm tra việc đóng gói file EPUB 3 hợp lệ (mở giải nén kiểm tra MIME, OPF, NAV, CSS, Cover, Dramatis Personae).
5. Cập nhật trạng thái tiến độ vào `project_progress.json` (Milestone P198).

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

### 2.3. Test 3: Kiểm Tra Bộ Đóng Gói EPUB 3 Chuẩn
- Chạy `tools/epub_builder.py` đóng gói thử 1 bộ truyện mẫu.
- Kiểm tra file `.epub` tạo ra:
  - `mimetype` đúng vị trí offset 0 và không nén.
  - File `content.opf` đầy đủ manifest và spine.
  - Có file bìa `cover.xhtml` và trang `dramatis_personae.xhtml`.
  - Toàn bộ các chương được đóng gói đầy đủ.

### 2.4. Test 4: Kiểm Tra API AI Dataset & FLUX.1 Image Service
- Kiểm tra khởi tạo và tạo prompt chuẩn của `tools/hf_ai_service.py`.
- Kiểm tra mock phản hồi LLM định dạng chuẩn `raw=dịch` (0 lỗi `//`, 0 chú thích).
- Kiểm tra cấu hình và endpoint FLUX.1-schnell.

---

## 3. Cập Nhật Hồ Sơ Trinity
- Cập nhật `project_progress.json` với Milestone P198 đạt `DONE 100%`.
- Cập nhật `.brain/session.json` và lưu Trinity Memory.
