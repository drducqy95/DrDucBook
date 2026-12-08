# Phase 03: Start-Position Paragraph Boundary Preservation
Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Ngăn chặn hiện tượng cắt cụt nửa đầu đoạn văn khi người dùng bấm nút "Đọc to" từ màn hình đọc sách, bảo đảm luôn phát âm trọn vẹn từ đầu câu/đoạn đang đọc.

## Implementation Steps
1. [ ] Trong `ReadAloud.kt`:
   - Kiểm tra logic khởi tạo `pos`: Khi `readAloudByPage` = false (chế độ đọc liên tục mặc định):
     - Không ép `pos = page.chapterPosition - paragraph.chapterPosition`. Nếu điểm bắt đầu rơi vào giữa một đoạn văn nhưng không phải do người dùng chọn bôi đen từ cụ thể, đặt `pos = 0` hoặc căn chỉnh về ranh giới câu gần nhất.
     - Đảm bảo TTS luôn đọc câu hoàn chỉnh thay vì cắt ngang xương giữa chừng một từ hoặc một vế câu.
2. [ ] Trong `LocalTtsReadAloudService.kt`:
   - Nếu `paragraphStartPosition > 0`: Căn chỉnh vị trí bắt đầu lùi về đầu câu gần nhất chứa vị trí đó, tránh trường hợp `source.substring(start)` cắt ngang một từ tiếng Việt.

## Test Criteria
- Khi mở sách ở bất kỳ trang nào (Page 1, Page 2...) và bấm "Đọc to", câu đầu tiên được đọc lên là một câu hoàn chỉnh, không bị mất từ đầu câu.
