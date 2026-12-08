---
title: P198-Studio-HuggingFace-Space-Owner-Guest-Mobile-QuickNER-QuickREL
type: decision
slug: p198-studio-mobile-cloud-quickner-quickrel
category: decisions
created: 2026-11-10T08:43:34
updated: 2026-11-10T08:53:00
status: active
source: /plan
tags: ["studio", "huggingface", "owner-guest", "auth", "mobile", "ner", "rel", "dataset-sync"]
---

# P198-Studio-HuggingFace-Space-Owner-Guest-Mobile-QuickNER-QuickREL

Bối cảnh: Triển khai Studio lên Hugging Face Space với mô hình phân quyền bảo mật Chủ/Khách thông qua mã bí mật (`STUDIO_OWNER_CODE`), tự động đồng bộ lên Hugging Face Dataset (`huggingface_hub`), tối ưu giao diện Mobile Touch-first, bôi đen tạo NER nhanh có gợi ý Hán Việt/Dịch, và gán quan hệ nhanh bằng Tag Cloud với xưng hô 2 chiều tự động.

Quyết định:
1. **Hugging Face Space & Owner/Guest Auth:**
   - Khách: Mặc định không cần đăng nhập. Toàn quyền biên tập, lưu tạm trong session của trình duyệt, tải file trực tiếp về máy; tuyệt đối không ghi đè dữ liệu gốc của Space (Zero Pollution).
   - Chủ: Nhập mã bảo mật để nhận `session_token`. Toàn quyền lưu vĩnh viễn vào Space và tự động trigger đồng bộ (commit) lên Hugging Face Dataset repository.
2. **Mobile Responsive UX:**
   - Breakpoint 768px, thẻ soạn thảo dọc / tab vuốt chạm, Bottom Floating Action Bar cố định, Drawer mục lục trượt off-canvas, nút bấm chuẩn touch >= 44px.
3. **Highlight Quick-NER & Smart Suggestions:**
   - Lắng nghe sự kiện bôi đen (mouse + touch), hiển thị nút nổi `🏷️ +NER`.
   - API `/api/suggest_entity` trả về gợi ý Hán Việt (hanviet_dict) và dịch chuẩn (QT2025 engine + international names), khóa cứng cú pháp `raw=dịch`.
4. **Quick-REL Tag Cloud & Auto-Address:**
   - Tag cloud nhân vật A/B, tag vai vế 1-chạm (Sư đồ, Huynh đệ, Tử địch, Phu thê...) tự động điền đại từ xưng hô 2 chiều A↔B.
5. **Đóng gói Docker:**
   - Cung cấp `Dockerfile` non-root user và `README.md` metadata chuẩn Hugging Face Spaces (Port 7860).
