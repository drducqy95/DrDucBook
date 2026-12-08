# Phase 05: Kiểm Thử Hiệu Năng 60 FPS, Unit Test & Đóng Gói APK Mới

Status: ⬜ Pending  
Dependencies: Phase 04  

## Objective
Kiểm thử toàn diện hiệu năng render Canvas 60 FPS, chạy test suite, biên dịch bản build APK mới và upload lên kênh Telegram `databasedrduc`.

## Requirements
### Functional
- [ ] Mọi unit test trong `WorldTerrainMapTest.kt` và các test liên quan đạt 100% Pass.
- [ ] Biên dịch `:app:compileAppDebugKotlin` và `:app:testAppDebugUnitTest` không phát sinh lỗi hoặc cảnh báo nghiêm trọng.
- [ ] Đóng gói `assembleAppDebug` thành công.
- [ ] Upload bản build mới lên nhóm Telegram `databasedrduc` kèm release card chi tiết và link tải Google Drive.

## Files to Create/Modify
- `app/src/test/java/io/legado/app/ui/game/WorldTerrainMapTest.kt` - Bổ sung test kiểm tra các đường cong uốn lượn và phân cấp biểu tượng.
- `project_progress.json` - Đánh dấu hoàn thành Milestone P99.

## Test Criteria
- [ ] 0 lỗi biên dịch, 0 test fail.
- [ ] File APK mới upload thành công lên Telegram.
