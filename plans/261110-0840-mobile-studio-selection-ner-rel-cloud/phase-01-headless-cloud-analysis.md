# Phase 01: Đóng Gói Hugging Face Space & Cơ Chế Phân Quyền Chủ/Khách (Owner/Guest Auth & HF Dataset Sync)

Status: ✅ DONE
Dependencies: None

## 1. Mục Tiêu (Objective)
Đóng gói hoàn chỉnh ứng dụng Studio thành container Docker tối ưu để triển khai trực tiếp lên **Hugging Face Spaces**, tích hợp cơ chế bảo mật và phân quyền Chủ/Khách:
- **Khách (Guest):** Trải nghiệm đầy đủ tính năng, sửa đổi được lưu trong session/trình duyệt, cho phép tải file đã sửa về máy; tuyệt đối KHÔNG làm ô nhiễm/ghi đè lên dữ liệu gốc của Space.
- **Chủ (Owner):** Nhập mã bảo mật (`STUDIO_OWNER_CODE`), xác thực và nhận `session_token`. Mọi file tạo ra được ghi vĩnh viễn vào Space và tự động đồng bộ (commit) lên Hugging Face Dataset repository thông qua `huggingface_hub`.

---

## 2. Thiết Kế Kỹ Thuật Chi Tiết

### 2.1. Đóng Gói Hugging Face Space (Docker SDK)
- **Port:** Hugging Face Spaces yêu cầu lắng nghe tại cổng `7860`.
- **Dockerfile:**
  - Base image: `python:3.11-slim`.
  - Cài đặt các thư viện cần thiết: `huggingface_hub`, `requests`, `aiohttp` (nếu có).
  - Copy toàn bộ source code, từ điển `dist/assets_raw_backup/`, công cụ `tools/`, giao diện `data/audit_dataset_readable/`.
  - Phân quyền user `user:1000` (chuẩn Hugging Face Spaces non-root requirement).
  - CMD: `python tools/serve_audit_dashboard.py --port 7860 --host 0.0.0.0`
- **README.md (HF Space Metadata):**
  ```yaml
  ---
  title: Legado Story Dataset Studio
  emoji: 📚
  colorFrom: indigo
  colorTo: blue
  sdk: docker
  app_port: 7860
  pinned: false
  ---
  ```

### 2.2. Cơ Chế Xác Thực & Phân Quyền Mã Bí Mật (`STUDIO_OWNER_CODE`)
- **Biến Môi Trường (Secret):** `STUDIO_OWNER_CODE` (cấu hình trong Hugging Face Space Secrets). Mặc định nếu chạy local không set thì có thể dùng fallback hoặc chế độ dev.
- **API Endpoints:**
  - `POST /api/auth/verify_passcode`:
    - Body: `{"passcode": "..."}`
    - Kiểm tra: So khớp với `os.environ.get("STUDIO_OWNER_CODE", "admin123")`.
    - Phản hồi: Nếu đúng, sinh `session_token` (UUID v4 hoặc HMAC ký bí mật) lưu trong bộ nhớ server kèm hạn sử dụng (ví dụ: 7 ngày), trả về `{"status": "ok", "role": "owner", "token": "..."}`.
    - Nếu sai: Trả về `401 Unauthorized` kèm `{"status": "error", "message": "Mã xác thực không chính xác"}`.
  - `GET /api/auth/status`:
    - Header: `Authorization: Bearer <token>`
    - Trả về: `{"role": "owner"}` hoặc `{"role": "guest"}`.

### 2.3. Cách Ly Dữ Liệu Khách vs Ghi Vĩnh Viễn Của Chủ
- **Khi Khách lưu (`POST /api/save_chapter` hoặc `/api/save_ner`):**
  - Server kiểm tra token: Không có token hoặc token không hợp lệ ➔ Chế độ Guest.
  - Phản hồi dữ liệu đã được xử lý (chuẩn hóa format, tính toán Hán Việt, gán nhãn) kèm cờ `persisted: false, session_only: true`.
  - Client lưu vào `localStorage`/`sessionStorage` của trình duyệt.
  - Nút **"Tải File Về"** cho phép Khách tải trực tiếp nội dung sửa đổi dạng `.md`, `.json`, `.jsonl` hoặc đóng gói `.epub`.
  - Master dataset trên Space giữ nguyên 100%.
- **Khi Chủ lưu:**
  - Server kiểm tra token hợp lệ ➔ Chế độ Owner.
  - Ghi đè file vật lý vào thư mục Space (`data/audit_dataset_readable/chapters/`, `data/vietnamese_dataset_standardized/`, `novel_knowledge_base.json`).
  - Kích hoạt thread chạy nền gọi `tools/hf_space_sync.py` để commit các file thay đổi lên Hugging Face Dataset repository (nếu có cấu hình `HF_TOKEN` và `HF_DATASET_REPO`).

---

## 3. Sản Phẩm Đầu Ra Của Phase 01
1. `Dockerfile` hoàn chỉnh cho Hugging Face Spaces (Port 7860).
2. `README.md` với header YAML Hugging Face Spaces.
3. `tools/hf_space_sync.py` hỗ trợ commit tự động lên Hugging Face Dataset qua `huggingface_hub`.
4. Middleware xác thực và phân quyền trong `tools/serve_audit_dashboard.py`.
