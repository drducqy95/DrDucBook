# Phase 05: Build Release APK, Upload Google Drive via Rclone & Telegram Report

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 04

---

## 1. Objective
Đóng gói bản build hoàn chỉnh (Universal APK & split APKs), upload lên Google Drive thông qua Rclone, và gửi báo cáo tiến độ chi tiết kèm link tải về nhóm Telegram qua bot @Drduc_bot (topic MyApps).

---

## 2. Execution Steps

### 2.1 Clean & Build Release
```bash
.\gradlew.bat assembleAppRelease
```

### 2.2 Upload Google Drive via Rclone
- Remote: `gdrive:`
- Đường dẫn đích: `gdrive:DrDucBook/Releases/`
- Lấy 1-click direct link chia sẻ.

### 2.3 Báo Cáo Telegram
- Gửi thông báo đến bot `@Drduc_bot` topic `MyApps` kèm theo:
  - Bản tóm tắt khắc phục: Đã chuẩn hóa toàn bộ engine ngữ âm VieNeu theo Sea-G2P gốc, giải quyết triệt để lỗi mất chữ "mắt" và sụp thời lượng (duration collapse) ở các từ dấu sắc nhập thanh.
  - Link tải trực tiếp từ Google Drive.
