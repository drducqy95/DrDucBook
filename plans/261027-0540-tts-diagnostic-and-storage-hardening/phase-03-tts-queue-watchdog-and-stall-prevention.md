# Phase 03: TTS Queue Watchdog & Stall Prevention

## 1. Mục tiêu
Bảo đảm luồng đọc `LocalTtsReadAloudService` không bị gián đoạn hay treo tiến trình khi xảy ra lỗi đột xuất từ tầng I/O hoặc model.

## 2. Giải pháp Kỹ thuật
1. **Robust Error Handling trong `LocalTtsReadAloudService`:**
   - Trong `playNextRequest`, nếu một câu bị lỗi tổng hợp, ghi nhận log cảnh báo và tự động thử lại 1 lần với chế độ internal cache sạch.
   - Nếu vẫn thất bại, chuyển mượt sang câu tiếp theo mà không làm crash coroutine hoặc treo giao diện người dùng.
2. **Pre-fetch Timeout Grace Period:**
   - Đảm bảo timeout pre-fetch không block UI thread và có cơ chế giải phóng tài nguyên kịp thời.
