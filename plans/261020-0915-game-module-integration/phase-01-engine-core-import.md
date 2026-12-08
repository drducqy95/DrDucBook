# Phase 01: Lõi Tu Luyện & Luân Hồi Nhân Vật (Character & Samsara Core)

## Mục tiêu
Xây dựng nền tảng dữ liệu tĩnh và lớp thực thể (`Entity`) cho người chơi và NPC, thiết lập công thức tính thọ nguyên, tỷ lệ đột phá 5 đại cảnh giới, bộ ghi chép mốc đời (`MilestoneLogger`), hàm sinh văn bia tổng kết (`generate_epitaph`) và chuyển đổi thành tựu thành Điểm Luân Hồi. Đồng thời nhập toàn bộ 33 file domain từ `tools/Game/engine-kotlin/` vào `io.legado.app.domain.game`.

## Công việc chi tiết
1. **Thiết lập Bộ Từ Điển Tĩnh (Static JSON Assets):**
   - Vị trí: `app/src/main/assets/game/data/`
   - `dict_names.json`: Họ, đệm, tên, danh hiệu cổ phong.
   - `dict_locations.json`: Tiền tố và hậu tố địa danh.
   - `realms_config.json`: 5 Cảnh giới (*Luyện Khí -> Trúc Cơ -> Kết Đan -> Nguyên Anh -> Hóa Thần*) với công thức tính:
     - `max_exp`, `base_lifespan` (Luyện Khí: 100 tuổi, Trúc Cơ: 200 tuổi, Kết Đan: 500 tuổi, Nguyên Anh: 1000 tuổi, Hóa Thần: 3000 tuổi).
     - `breakthrough_chance`, danh hiệu phân tầng (*Hạ phẩm / Trung phẩm / Thượng phẩm / Cực phẩm đạo cơ*).
   - `text_templates.json`: Mẫu câu gắn biến `{year}`, `{actor}`, `{target}`, `{location}` cho nhật ký thế giới và văn bia.
2. **Cấu trúc Class Thực Thể (`Entity`):**
   - Dùng chung cho cả Người chơi và NPC:
     - Thuộc tính cơ bản: `id`, `name`, `gender`, `origin`, `age`, `maxLifespan`, `hp`, `maxHp`.
     - Cảnh giới: `realmIdx`, `subRealmTitle`, `exp`, `aptitude`.
     - Tính cách: `greed`, `honor`, `wrath`, `cunning`.
     - Vị trí & Tổ chức: `currentNodeId`, `caveNodeId`, `sectId`.
   - Các phương thức hành động:
     - `cultivate(years)`: Tăng exp, tăng tuổi, kiểm tra cạn thọ nguyên.
     - `attemptBreakthrough()`: Roll xúc xắc tỷ lệ thành công, tính toán phẩm cấp đạo cơ hoặc tẩu hỏa nhập ma.
3. **Milestone Logger & Văn Bia Tọa Hóa:**
   - Mỗi mốc quan trọng (16 tuổi xuất sơn, bái sư, mở động phủ, đột phá, đoạt bảo, kích sát cừu nhân) tự động ghi vào `lifeLogs`.
   - Hàm `generateEpitaph()`: Khi `age >= maxLifespan` hoặc `hp <= 0`, tổng hợp `lifeLogs` thành bài điếu văn cổ phong, tính toán **Điểm Luân Hồi (Karma Points)** và tăng số kiếp `reincarnationCount + 1`.
4. **Nhập & Đóng Gói Domain Engine:**
   - Đưa các gói từ `tools/Game/engine-kotlin/src/main/kotlin/com/vankiep/engine/` vào `io.legado.app.domain.game.*`.
   - Biên dịch kiểm tra với Gradle JVM 21: `./gradlew.bat :app:compileAppDebugKotlin`.
