# Phase 01: Build & Asset Isolation

Status: ⬜ Pending
Dependencies: None

## Objective
Tách biệt cấu hình build giữa Debug và Release, cô lập tài nguyên game và khai báo cờ `ENABLE_GAME_MODULE`.

## Requirements
### Functional
- [ ] Thêm `buildConfigField("boolean", "ENABLE_GAME_MODULE", "true")` cho debug (hoặc theo biến Gradle).
- [ ] Thêm `buildConfigField("boolean", "ENABLE_GAME_MODULE", "false")` cho release.
- [ ] Cấu hình loại bỏ thư mục `game/**` khỏi `assets` trong Release variant để giảm dung lượng file APK Release.

### Non-Functional
- [ ] Đảm bảo Gradle sync và Kotlin compilation không bị gián đoạn.

## Files to Modify
- `app/build.gradle.kts`
