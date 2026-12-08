# Phase 04: LDPlayer Continuous Reading Verification

## 1. Mục tiêu
Kiểm chứng thực tế trên LDPlayer `emulator-5554`:
1. Chạy đọc từ Chương 1 sang Chương 2 của cuốn truyện đang phát.
2. Kiểm tra logcat:
   - Chuyển tiếp từ Tiêu đề chương sang Đoạn 1 đạt **0ms gapless** (`reason=1`).
   - Không xuất hiện bất kỳ dòng `state=4` (STATE_ENDED) bất thường nào.
   - Các câu liệt kê dấu phẩy đọc mượt mà, liền mạch, không còn tình trạng ngắt vụn 2–3 từ.
