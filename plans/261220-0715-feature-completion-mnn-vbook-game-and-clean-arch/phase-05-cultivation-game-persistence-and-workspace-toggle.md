# Phase 05: Lưu Trữ Bền Vững Module Game Tu Tiên (Room v116, Auto-Save, Multi-Slot & Toggle)

- **Trạng thái:** ⬜ Pending
- **Phụ thuộc:** Phase 04

## 1. Mục Tiêu (Objective)
Chuyển đổi Module Game Tu Tiên (>15.000 dòng mã mô phỏng thế giới, Lục Đạo Luân Hồi, Tông Môn, Bách Nghệ, Sương Mù Bản Đồ) từ trạng thái lưu tạm trên RAM sang hệ thống **Lưu trữ Bền vững Đa Slot + Auto-Save trên Room Database (`v115 -> v116`)**, đồng thời mở khóa `ENABLE_GAME_MODULE = true` kèm công tắc **Bật/Ẩn Module Tu Tiên trong Cài đặt** để người dùng toàn quyền kiểm soát không gian Workspace.

## 2. Yêu Cầu Kỹ Thuật (Requirements)

### Functional
- [ ] **Room Schema `v115 -> v116` (`GameSaveSlotEntity` + `GameSaveDao`):**
  - Lưu trữ đa slot (`slot_autosave`, `slot_1`, `slot_2`, `slot_3`) gồm các cột metadata nhẹ (`slotId`, `title`, `characterName`, `daoTitle`, `realmName`, `branchName`, `universeType`, `turnYear`, `turnMonth`, `combatPower`, `seed`, `isAutoSave`, `updatedAt`) và cột trạng thái chi tiết `payloadJson`.
  - **Bắt buộc có DTO projection `GameSaveSlotSummary`** (không chứa `payloadJson`) cho mọi truy vấn danh sách slot để không bao giờ gây tràn `CursorWindow` 2 MB.
- [ ] **Snapshot Toàn Vẹn Thế Giới (`GameWorldSaveSnapshot` `@Serializable`):**
  - Tuần tự hóa đầy đủ: `currentSeed`, `worldGeography`, `rawMapNodes`, `worldNpcEntities`, `visitedNodeIds`, `revealedNodeIds`, `playerProfile`, toàn bộ trạng thái nhân vật (`CharacterState` / hành trang / công pháp / linh điền / động phủ thuê / buff tửu quán / điểm thuộc tính / niên biểu sự kiện `LifeChronicle`), bộ đếm kiếp này (`nodesExploredCount`, `battlesWonCount`, `breakthroughsAchievedCount`, `accumulatedSpiritStones`) và **Đạo Quả tích lũy qua các kiếp Luân Hồi (`unlockedDaoFruits`)**.
- [ ] **Auto-Save & UI Quản Lý Lưu Trữ:**
  - Tự động lưu nền có debounce (`Dispatchers.IO`, ~1.5s) sau các mốc quan trọng: qua tháng/năm, đột phá cảnh giới, chiến đấu xong, giao dịch/luyện đan/vẽ phù, chuyển vùng bản đồ, Luân Hồi chuyển kiếp, và khi thoát màn hình.
  - Khi mở `GameHubScreen`: nếu có bản lưu gần nhất, cho phép **Tiếp Tục Hành Trình** ngay hoặc chọn **Quản Lý Hồ Sơ Lưu (3 Slot thủ công + 1 Slot tự động / Khởi tạo thế giới mới / Xóa slot)**.
- [ ] **Mở khóa `ENABLE_GAME_MODULE = true` + Công tắc Cài đặt Người dùng:**
  - Bật `ENABLE_GAME_MODULE = true` mặc định cho cả `debug`, `noR8` và `release` trong `app/build.gradle.kts`.
  - Thêm tùy chọn `PreferKey.showWorkspaceGameModule` (mặc định `true`, đọc qua `SharedPrefDataStoreHub`) trong Cài đặt Khác / Tùy biến Workspace để người dùng chỉ đọc sách có thể tắt hiển thị thẻ Game trên `WorkspaceScreen` bất cứ lúc nào.

### Non-Functional
- [ ] Xuất đầy đủ tệp schema Room `app/schemas/io.legado.app.data.AppDatabase/116.json` và cập nhật `DatabaseMigrationIntegrityTest` kiểm chứng `migration_115_116`.
- [ ] Tích hợp bảng `game_save_slots` vào luồng Sao lưu & Khôi phục (`Backup.kt` / `Restore.kt`) để đồng bộ qua WebDAV / Google Drive không mất nhân vật khi đổi máy.

## 3. Các Bước Triển Khai (Implementation Steps)
1. [ ] Định nghĩa `GameSaveSlotEntity`, projection `GameSaveSlotSummary` và `GameSaveDao` trong `app/src/main/java/io/legado/app/data/entities/` và `data/dao/`.
2. [ ] Nâng `AppDatabase` lên `version = 116`, viết `migration_115_116` (`CREATE TABLE IF NOT EXISTS game_save_slots ...` + index trên `updatedAt`), đăng ký `GameSaveDao` vào `di/appDatabaseModule.kt` và xuất schema `116.json`.
3. [ ] Thiết kế bộ model tuần tự hóa `GameWorldSaveSnapshot` (`kotlinx.serialization.Serializable` với `encodeDefaults = true`, `ignoreUnknownKeys = true`, `schemaVersion = 1`) và `GameSaveRepository` / `GameSaveGateway` (đăng ký trong `di/appModule.kt`).
4. [ ] Tiêm `GameSaveGateway` vào `GameViewModel` (`di/appViewModelsModule.kt`):
   - Cài đặt `saveToSlot(slotId, isAutoSave)` và `loadFromSlot(slotId)` khôi phục 100% biến nội bộ (`currentSeed`, `worldGeography`, `rawMapNodes`, `worldNpcEntities`, `visitedNodeIds`, `revealedNodeIds`, `playerProfile`, thống kê kiếp) lẫn `GameUiState`.
   - Gắn `triggerAutoSave()` (chạy bất đồng bộ có debounce trên `Dispatchers.IO`) vào các điểm chuyển trạng thái chính.
5. [ ] Bổ sung giao diện **Hồ Sơ Lưu Trữ (Save / Load Slots Sheet)** trên `GameHubScreen` / `EasternWorldMapScreen` (nút Tiếp tục kiếp trước, Lưu vào Slot 1–3, Nạp Slot, Xóa Slot).
6. [ ] Tích hợp xuất/nhập `game_save_slots.json` trong `help/storage/Backup.kt` và `Restore.kt` (tương thích ngược an toàn với các bản sao lưu cũ chưa có tệp này).
7. [ ] Mở `ENABLE_GAME_MODULE = true` trong `app/build.gradle.kts`, thêm `PreferKey.showWorkspaceGameModule` vào `OtherConfig` + UI Cài đặt, và cập nhật `WorkspaceViewModel` quan sát cờ này để ẩn/hiện `WorkspaceModule.GAME` tức thì.
8. [ ] Cập nhật `WorkspaceStateTest.kt`, `DatabaseMigrationIntegrityTest.kt` và viết mới `GameSaveRoundTripTest.kt`.
9. [ ] Chạy kiểm thử toàn bộ test game (`CultivationMathEngineTest`, `EastBreakthroughEngineTest`, `CharacterTabsEngineTest`, `GameSaveRoundTripTest`) đảm bảo 100% xanh.

## 4. Danh Sách Tệp Tạo Mới / Chỉnh Sửa (Files to Create/Modify)
- `app/src/main/java/io/legado/app/data/entities/GameSaveSlotEntity.kt` — Entity & `GameSaveSlotSummary` projection
- `app/src/main/java/io/legado/app/data/dao/GameSaveDao.kt` — DAO truy vấn nhẹ & lưu/xóa slot
- `app/src/main/java/io/legado/app/data/AppDatabase.kt` & `DatabaseMigrations.kt` — Nâng Room `v116` + `migration_115_116`
- `app/schemas/io.legado.app.data.AppDatabase/116.json` — Tệp schema Room v116
- `app/src/main/java/io/legado/app/domain/game/save/GameWorldSaveSnapshot.kt` & `domain/gateway/GameSaveGateway.kt` — Snapshot & Gateway
- `app/src/main/java/io/legado/app/data/repository/GameSaveRepository.kt` — Triển khai lưu/nạp JSON snapshot
- `app/src/main/java/io/legado/app/ui/game/GameViewModel.kt` & `ui/game/sheet/GameSaveSlotsSheet.kt` — Auto-save + UI quản lý đa slot
- `app/src/main/java/io/legado/app/help/storage/Backup.kt` & `Restore.kt` — Sao lưu/khôi phục dữ liệu tu tiên
- `app/build.gradle.kts`, `ui/workspace/WorkspaceViewModel.kt`, `ui/config/otherConfig/` — Bật `ENABLE_GAME_MODULE` & công tắc bật/ẩn
- `app/src/test/java/io/legado/app/domain/game/save/GameSaveRoundTripTest.kt` — Kiểm thử round-trip 100% trạng thái thế giới & Luân Hồi

## 5. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] `GameSaveRoundTripTest`: khởi tạo thế giới có seed cố định, di chuyển mở sương mù 5 cứ điểm, học 2 công pháp, phân bổ tiềm năng, nhận 1 Đạo Quả → lưu snapshot → tạo `GameViewModel` mới nạp lại snapshot → toàn bộ chỉ số, bản đồ sương mù, NPC, hành trang và Đạo Quả khớp 100%.
- [ ] `DatabaseMigrationIntegrityTest`: xác nhận `@Database(version = 116)` và `migration_115_116` hợp lệ, không trùng lặp.
- [ ] Khi tắt công tắc `showWorkspaceGameModule`, `WorkspaceUiState.modules` ẩn ngay thẻ `GAME` mà không cần khởi động lại ứng dụng.

---
Next Phase: [phase-06-zero-violation-clean-arch-room-projections-and-compose-mvi.md](phase-06-zero-violation-clean-arch-room-projections-and-compose-mvi.md)
