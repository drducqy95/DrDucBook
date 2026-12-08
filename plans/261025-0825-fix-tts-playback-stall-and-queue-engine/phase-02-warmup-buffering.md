# Phase 02: Cold-Start Warm-up Buffering Engine

Status: ⬜ Pending
Dependencies: Phase 01

## 1. Objective
Ngăn chặn hiện tượng cạn kiệt hàng đợi âm thanh (queue starvation) ngay khi mở đầu chương mới, đảm bảo phát mượt mà liên tục không ngắt quãng.

## 2. Requirements
### Functional
- Khi bắt đầu phiên đọc to mới (`newReadAloud` hoặc khi chuyển chương `nextChapter`):
  - Kiểm tra xem đoạn đầu tiên (`nowSpeak`) và ít nhất 1 đoạn kế tiếp (`nowSpeak + 1`) đã có sẵn trong cache WAV chưa.
  - Nếu chưa có: Tiến hành pre-fill buffer (tổng hợp đoạn đầu và đoạn thứ hai đồng thời/tuần tự trước khi ra lệnh `player.play()`).
  - Trong thời gian pre-fill (khoảng 3-5 giây đầu tiên): Gửi broadcast `aloud_state = Status.WAITING` hoặc hiển thị thông báo Toast ngắn/trạng thái chuẩn bị, giúp người dùng biết hệ thống đang chuẩn bị âm thanh AI thay vì phát một đoạn 0.8s rồi im lặng.
- Tích hợp cờ `isWarmingUp` để ngăn chặn việc kích hoạt audio playback sớm khi hàng đợi chưa đạt ngưỡng an toàn (ít nhất 2 đoạn văn hoặc >= 4 giây âm thanh).

### Non-Functional
- Giữ độ trễ khởi động lần đầu trong mức chấp nhận được (< 5-7 giây trên mobile/LDPlayer).
- Các lần đọc tiếp theo nếu đã có cache từ Audiobook Studio thì phát ngay lập tức (0ms delay).

## 3. Files to Modify
- `app/src/main/java/io/legado/app/service/LocalTtsReadAloudService.kt`
- `app/src/main/java/io/legado/app/receiver/LocalTtsBridgeReceiver.kt`

## 4. Test Criteria
- Mở một chương mới chưa từng được cache âm thanh.
- Nhấn "Đọc to": Hệ thống nạp trước đủ 2 đoạn văn, sau đó bắt đầu phát liên tục từ đoạn 0 sang đoạn 1 sang đoạn 2 mà không có bất kỳ khoảng lặng chết nào.
