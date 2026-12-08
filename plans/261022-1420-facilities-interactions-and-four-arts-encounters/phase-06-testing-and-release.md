# Phase 06: Unit Tests, Verification & Release Dispatch

Status: ⬜ Pending
Dependencies: Phase 05

## Objective
Viết bộ Unit Test tự động kiểm chứng toàn bộ các cơ chế mới (Sòng bạc, Động phủ, Bách nghệ, Cơ duyên) và phát hành bản build APK Debug.

## Requirements
### Functional
1. **Viết Unit Test `FacilityEncountersAndCraftingEngineTest.kt`:**
   - Test 1: Xúc xắc & Đổ Thạch tại Sòng Bạc (tỷ lệ thắng, sinh tài nguyên).
   - Test 2: Thuê Động Phủ & Bế Quan nhân đôi Exp theo phẩm cấp.
   - Test 3: Tứ Đại Bách Nghệ (tiêu hao nguyên liệu, tạo vật phẩm vào kho).
   - Test 4: Cơ Chế Cơ Duyên (tính toán xác suất theo Khí Vận `fortune`).
2. **Biên dịch & Chạy Test:**
   - `./gradlew.bat testAppDebugUnitTest --tests "io.legado.app.ui.game.FacilityEncountersAndCraftingEngineTest"`
3. **Đóng gói APK & Dispatch:**
   - `./gradlew.bat assembleAppDebug`
   - Dùng script `notify.py` upload lên Google Drive và gửi thông báo Release Card vào Telegram nhóm `databasedrduc` (Topic `MyApps`, Thread ID 4).

## Files to Create/Modify
- `app/src/test/java/io/legado/app/ui/game/FacilityEncountersAndCraftingEngineTest.kt`
- `project_progress.json`

## Test Criteria
- 100% Unit Tests Passed.
- Bản APK được đóng gói và upload thành công.
