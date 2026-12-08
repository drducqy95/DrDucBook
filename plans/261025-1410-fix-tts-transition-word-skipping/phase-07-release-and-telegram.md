# Phase 07: Release APK, Upload Rclone & Dispatch Telegram MyApps
Status: ⬜ Pending
Dependencies: Phase 06

## Objective
Biên dịch các bản build phát hành (arm64-v8a và Universal), tải lên Google Drive qua Rclone và xuất bản Release Card vào nhóm Telegram `databasedrduc`, topic `MyApps` (Topic ID 4).

## Implementation Steps
1. [ ] Biên dịch `assembleAppDebug`.
2. [ ] Upload `DrDucBook_v1.0_Debug_arm64_VieNeuNano_P131.apk` lên Google Drive (`DrducGdrive:MyApps`).
3. [ ] Upload ảnh minh chứng thực nghiệm lên Telegram topic `MyApps`.
4. [ ] Cập nhật `project_progress.json` đánh dấu Milestone P131 hoàn thành 100%.

## Test Criteria
- Có link tải Google Drive trực tiếp và Release Card hiển thị đầy đủ trong topic `MyApps`.
