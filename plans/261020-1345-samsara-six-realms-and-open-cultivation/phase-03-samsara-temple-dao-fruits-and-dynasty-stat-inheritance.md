# Phase 03: Luân Hồi Điện, Đạo Quả Các & Kế Thừa Túc Mệnh

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

## 1. Mục Tiêu (Objective)
- Xây dựng trải nghiệm **Luân Hồi Điện (Samsara Temple)** linh thiêng khi nhân vật kết thúc sinh mệnh.
- Hiển thị **Nhật Ký Vắn Tắt Kiếp Này (Life Chronicle)** và **Kỷ Lục Thành Tựu**.
- Tính toán minh bạch **Điểm Luân Hồi (Karma Points)** và mở ra **Đạo Quả Các (Dao Fruit Shop)**.
- Triển khai thuật toán **Kế Thừa Túc Mệnh (Dynasty Stat Inheritance)**: Tinh hoa kiếp trước + Đạo quả bổ trợ cho kiếp sau.
- Tự động chuyển sinh khi người chơi nhấn nút chuyển kiếp, mở thẳng bản đồ thế giới mà không cần hỏi thêm.

## 2. Requirements

### 2.1. Functional Requirements
- [ ] Tạo `EastSamsaraModels.kt`:
  - `DaoFruit`: Danh mục thiên phú vĩnh cửu và tạm thời (Tiên Thiên Đạo Thể, Thất Khiếu Linh Lung, Khí Vận Chi Tử, Bàn Thạch Đạo Tâm, Trường Sinh Chi Căn, Bách Kiếp Bất Diệt...).
  - `LifeChronicle`: Bảng tổng kết kiếp sống (Hưởng thọ, nguyên nhân tử vong, chiến công, thành tựu, các nhánh đồng tu).
  - `SamsaraAchievement`: Hệ thống huân chương thành tựu.
- [ ] Tạo `EastSamsaraEngine.kt`:
  - Đánh giá thành tựu và quy đổi thành Karma Points.
  - Quản lý kho điểm Luân Hồi tích lũy của Chân Linh qua nhiều đời kiếp.
- [ ] Nâng cấp `EastCharacterGenerator.kt`:
  - **Kiếp 1:** Sinh ngẫu nhiên 100% thuộc tính.
  - **Kiếp 2+:** Áp dụng công thức cộng dồn:
    `NextStat = RolledBase + (PreviousStat * 0.15f) + DaoFruitBonuses`
  - Giữ lại dấu ấn Chân Linh (ví dụ: tiền kiếp từng là Kiếm Tiên thì kiếp sau sinh ra bẩm sinh có Kiếm Cốt).
- [ ] Cơ chế tự động chuyển sinh: Khi bấm "Chuyển Sinh", khởi tạo thế giới mới và mở thẳng `GameScreenMode.EASTERN_WORLD_MAP`.

### 2.2. Non-Functional Requirements
- [ ] Giao diện Luân Hồi Điện trang trọng, kỳ ảo, hiệu ứng chuyển cảnh mượt mà giữa kiếp sống cũ và kiếp sống mới.

## 3. Implementation Steps
1. Định nghĩa models trong `EastSamsaraModels.kt`.
2. Viết engine tính toán thành tựu và điểm luân hồi trong `EastSamsaraEngine.kt`.
3. Tích hợp kế thừa túc mệnh vào `EastCharacterGenerator.kt`.
4. Cập nhật `GameViewModel.kt`: Lưu trữ lịch sử Chân Linh qua các kiếp, quản lý điểm và Đạo Quả.
5. Tạo composable `SamsaraTempleSheet.kt` trong UI.

## 4. Files to Create / Modify
- `app/src/main/java/io/legado/app/domain/game/east/model/EastSamsaraModels.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/engine/EastSamsaraEngine.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/engine/EastCharacterGenerator.kt` (Cập nhật)
- `app/src/main/java/io/legado/app/ui/game/GameContract.kt` (Cập nhật)
- `app/src/main/java/io/legado/app/ui/game/GameViewModel.kt` (Cập nhật)
- `app/src/main/java/io/legado/app/ui/game/sheet/SamsaraTempleSheet.kt` (Tạo mới)

## 5. Test Criteria
- [ ] Tử vong kiếp 1 -> Mở Luân Hồi Điện -> Hiển thị đúng nhật ký kiếp sống, thành tựu và điểm Luân Hồi.
- [ ] Dùng điểm mua Đạo Quả "Tiên Thiên Đạo Thể" (+12 Căn Cốt).
- [ ] Bấm Chuyển Sinh -> Nhân vật kiếp 2 sinh ra với Căn Cốt cao hơn hẳn kiếp 1 nhờ kế thừa và Đạo Quả.
