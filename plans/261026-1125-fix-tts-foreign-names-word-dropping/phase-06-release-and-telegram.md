# Phase 06: Release Build, Rclone Upload & Telegram Dispatch

Status: 🟡 Planned
Owner: DevOps & Telegram Dispatcher
Dependencies: Phase 05

## 1. Mục tiêu
1. Chuẩn bị file upload debug: `DrDucBook_v1.0_P132_Debug_arm64.apk`.
2. Tự động upload lên Google Drive qua Rclone để lấy link tải trực tiếp 1-click tốc độ cao.
3. Gửi Release Card thông báo hoàn thành kèm ảnh chụp màn hình kiểm thử vào nhóm Telegram `databasedrduc`, topic `MyApps` (Topic ID 4).
4. Cập nhật trạng thái Milestone P132 trong `project_progress.json` thành `DONE` (100%).

## 2. Các bước Thực hiện
1. Tạo script Python `tools/upload_p132_debug.py` sử dụng thư viện `telegram_bot.py` và `rclone` theo chuẩn Trinity.
2. Thực thi script:
   - Upload file APK lên Google Drive thư mục `Legado_Releases/`.
   - Lấy `webContentLink` hoặc `webViewLink`.
   - Gửi ảnh screenshot + tin nhắn Markdown định dạng thẻ phát hành (Release Card) đến chat_id `-1002283084323`, message_thread_id `4`.
3. Cập nhật `project_progress.json` ghi nhận hoàn thành P132.

## 3. Tiêu chí Hoàn thành
- Bot Telegram trả về `Message ID` thành công.
- Link Google Drive truy cập tải APK bình thường.
- `project_progress.json` hợp lệ và cập nhật 100%.
