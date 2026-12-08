# Phase 02: Hệ Thống Tu Luyện Mở & Đồng Tu Đa Phân Nhánh

Status: ⬜ Pending
Dependencies: Phase 01

## 1. Mục Tiêu (Objective)
- Giải phóng giới hạn đơn nhánh: Người chơi khởi đầu là Phàm Nhân, có thể tự do lĩnh ngộ và **đồng tu nhiều hệ thống tu chân cùng lúc**.
- Mở rộng các hệ thống tu luyện mới: **Nho Đạo, Phật Đạo, Kiếm Đạo, Yêu Tu** bên cạnh Tiên Đạo, Võ Đạo, Thần Đạo.
- Hệ thống hóa các bậc cảnh giới cao cấp (Tiên nhân, Bồ Tát, Kiếm Thần, Yêu Thánh).
- Chỉ số thể chất, thọ nguyên không cố định theo cảnh giới mà biến thiên động dựa trên tổng hòa các hệ thống đồng tu.

## 2. Requirements

### 2.1. Functional Requirements
- [ ] Bổ sung các phân nhánh mới vào `EastBranch.kt`:
  - `CONFUCIAN` (Nho Đạo - Hạo Nhiên Chính Khí)
  - `BUDDHIST` (Phật Đạo - Bồ Đề Kim Cang)
  - `SWORD_DAO` (Kiếm Đạo - Cực Hạn Sát Phạt)
  - `MONSTER_DAO` (Yêu Tu - Huyết Mạch Thao Thiết, chỉ mở khi là Súc Sinh Đạo)
- [ ] Thiết lập hệ thống cảnh giới chi tiết cho các nhánh mới trong `EastRealm.kt` lên đến Tier 6 (Tiên nhân / Chân thánh / Kiếm Tiên).
- [ ] Thiết kế cơ chế **Đồng Tu (Multi-Path Cultivation)**:
  - Cho phép người chơi kích hoạt thêm nhánh tu luyện thứ 2, thứ 3 khi gặp cơ duyên tương ứng.
  - Mỗi nhánh có tiến độ tu vi và cảnh giới riêng (không bắt buộc phải cày lên tier max).
- [ ] Xây dựng thuật toán tính toán thọ nguyên & thể chất động (`DynamicCultivationStatsEngine.kt`):
  - `MaxLifespan = BaseMortalLifespan + Sum(BranchLifespanBonus) * PotentialFactor + DaoFruitBonus`
  - `MaxStamina & HP = BaseMortalStats + Sum(BranchStatBonuses) * RootBoneFactor`
  - Kiếm đạo: +40% Sát thương, nhưng -10% thọ nguyên do kiếm sát tổn thọ.
  - Phật đạo: -50% Tốc độ sinh tâm ma, +30 năm thọ nguyên tường hòa.
  - Võ đạo: +150% Sinh mệnh cơ sở và Thể lực.

### 2.2. Non-Functional Requirements
- [ ] Giao diện hiển thị rõ ràng danh sách các hệ thống nhân vật đang đồng tu, nhánh nào là chủ tu (Primary), nhánh nào là phụ tu (Secondary).

## 3. Implementation Steps
1. Cập nhật `EastBranch.kt` và `EastRealm.kt` với 7 phân nhánh hoàn chỉnh.
2. Tạo model `CultivatedPath.kt` đại diện cho một con đường đang tu luyện.
3. Tạo `DynamicCultivationStatsEngine.kt` tính toán chiến lực, thọ nguyên, HP, MP từ danh sách các nhánh đồng tu.
4. Cập nhật `EastBreakthroughEngine.kt`: Cho phép chọn đột phá cho nhánh cụ thể mà người chơi muốn thăng cấp.
5. Cập nhật `CharacterUi`: Hiển thị danh hiệu kết hợp (ví dụ: *Nho Tiên Đồng Tu*, *Kiếm Thể Song Tu*).

## 4. Files to Create / Modify
- `app/src/main/java/io/legado/app/domain/game/east/model/EastBranch.kt`
- `app/src/main/java/io/legado/app/domain/game/east/model/EastRealm.kt`
- `app/src/main/java/io/legado/app/domain/game/east/model/CultivatedPath.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/engine/DynamicCultivationStatsEngine.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/engine/EastBreakthroughEngine.kt`

## 5. Test Criteria
- [ ] Khởi sinh nhân vật: Bắt đầu ở trạng thái Phàm Nhân (`UNCOMMITTED`).
- [ ] Gặp kỳ ngộ Kiếm đạo: Mở khóa nhánh Kiếm Đạo Tier 1 (`Kiếm Đồ Khai Phong`).
- [ ] Tiếp tục gặp kỳ ngộ Phật gia: Kích hoạt thêm Phật Đạo Tier 1 (`Sa Di Nhập Môn`).
- [ ] Chỉ số thọ nguyên và chiến lực tự động cộng hưởng từ cả hai nhánh tu luyện.
