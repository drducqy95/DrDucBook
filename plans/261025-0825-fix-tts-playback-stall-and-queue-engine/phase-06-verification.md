# Phase 06: End-to-End Verification on LDPlayer

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04, Phase 05

## 1. Objective
Kiểm thử toàn diện tính năng Reader TTS trên máy ảo LDPlayer `emulator-5554`, xác nhận việc đọc liên tục không ngắt quãng, không treo tại đoạn 2 hay đoạn 3.

## 2. Test Cases
1. **Cold Start Test**: Mở một truyện mới chưa cache -> Nhấn Đọc to -> Kiểm tra quá trình warm-up và bắt đầu phát mượt mà.
2. **Continuous Playback Test**: Để trình đọc tự động phát liên tục qua ít nhất 10 đoạn văn mà không cần người dùng chạm vào màn hình.
3. **Queue Refill Test**: Kiểm tra xem khi phát đoạn 2, đoạn 3 và 4 đã có sẵn trong hàng đợi và chuyển tiếp liền mạch.
4. **Pause / Resume Test**: Nhấn Tạm dừng -> Nhấn Phát tiếp -> Âm thanh phát ngay lập tức từ vị trí dừng.
5. **Seek / Jump Test**: Tua nhanh tới đoạn 20 hoặc nhấn "Câu sau" / "Câu trước" -> Hệ thống thích ứng và phát lại mượt mà.

## 3. Evidence Collection
- Dump UI XML xác nhận vị trí đoạn văn đang đọc.
- Chụp ảnh màn hình Reader lúc đang đọc và bôi sáng chữ.
- Trích xuất Logcat xác nhận không còn bất kỳ lỗi `PlayerError` hay treo luồng nào.
