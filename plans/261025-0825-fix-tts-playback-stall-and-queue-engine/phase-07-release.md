# Phase 07: Release & Distribution

Status: ⬜ Pending
Dependencies: Phase 06

## 1. Objective
Đóng gói bản build Debug hoàn chỉnh, tải lên Google Drive cá nhân qua Rclone và đăng thông báo Release Card tới nhóm Telegram `databasedrduc`.

## 2. Requirements
- Biên dịch APK Debug bằng lệnh: `.\gradlew.bat :app:assembleAppDebug`.
- Tải tệp `DrDucBook_v1.0_P130_Debug_arm64.apk` lên Google Drive folder `MyApps` qua Rclone.
- Lấy đường link chia sẻ công khai (public shareable link).
- Gửi thông báo Release Card tới nhóm Telegram `databasedrduc` tại Topic `MyApps` (`message_thread_id: 4`).
- Cập nhật tiến độ `project_progress.json` sang trạng thái `DONE` (100%).
- Ghi nhận bài học kinh nghiệm vào `all_global_errors.jsonl`.
