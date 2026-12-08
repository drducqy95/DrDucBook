# Phase 04: LDPlayer Verification & Continuous Reading Test

## 1. Mục tiêu
Kiểm chứng thực tế trên thiết bị giả lập LDPlayer `emulator-5554`:
1. Chạy đọc liên tục nhiều đoạn văn bản liên tiếp trong truyện *"Ta Tại Võng Du Bên Trong Làm Npc"*.
2. Theo dõi logcat thời gian thực, đảm bảo không có bất kỳ dòng log `EACCES` hay `Lỗi tổng hợp giọng đọc local` nào xuất hiện.
3. Đo đạc các file WAV sinh ra, xác nhận âm thanh phát đầy đủ 100%, không nuốt từ, không giật cục.
