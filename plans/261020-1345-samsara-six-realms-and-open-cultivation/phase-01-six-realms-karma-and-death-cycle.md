# Phase 01: Khắc Phục Chu Kỳ Tử Vong, Lục Đạo Luân Hồi & Ma Trận Tương Khắc

Status: ⬜ Pending
Dependencies: None

## 1. Mục Tiêu (Objective)
- Chấm dứt khả năng người chơi "tự ý luân hồi" bất cứ lúc nào khi còn sống khỏe mạnh.
- Xây dựng hệ thống tính toán **Công Đức (Merit)** vs **Nghiệp Lực (Karma/Sin)** xuyên suốt một kiếp sống.
- Thiết lập cơ chế phán xét **Lục Đạo Luân Hồi** khi nhân vật lâm chung:
  1. 👑 **Thiên Nhân Đạo (Deva):** Chuyển sinh làm con cái của NPC Tier 6+ (Tiên nhân, Chân thần), thức tỉnh tiềm năng cực đại.
  2. 👤 **Nhân Đạo (Human):** Chuyển sinh làm người bình thường, tiềm năng ngẫu nhiên, tự do tầm đạo.
  3. 🐾 **Súc Sinh Đạo (Animal & Plant):** Chuyển sinh thành Dã Thú (40 tộc) hoặc Cây Cỏ (10 tộc).
  4. ⚔️ **A Tu La Đạo (Asura):** Chuyển sinh thành Tula chiến binh hiếu chiến, sát thương cuồng bạo, tu Sát Đạo Tu La.
  5. 👻 **Ngạ Quỷ Đạo (Preta):** Chuyển sinh thành Ngạ Quỷ đói khát, kháng vật lý, tu Quỷ Đạo thôn phệ âm khí.
  6. 🌋 **Địa Ngục Đạo (Naraka):** Chuyển sinh thành U Hồn khổ tu trong hỏa hàn ngục, miễn nhiễm vật lý, đánh thẳng linh hồn.
- Xây dựng **Hệ Thống Tương Sinh Tương Khắc (Cosmic Counter Matrix)** giữa các cõi.

---

## 2. Requirements

### 2.1. Functional Requirements
- [ ] Gỡ bỏ nút "Luân Hồi" chủ động trên `WorldTopHeader` trong `EasternWorldMapScreen.kt`. Thay thế bằng thẻ hiển thị **Công Đức / Nghiệp Lực**.
- [ ] Bắt trọn 3 nguồn tử vong trong `DeathTriggerEngine.kt`:
  - *Đại hạn thọ tận:* Thọ nguyên cạn kiệt trong lữ hành hoặc tĩnh tọa.
  - *Tử trận thảo dã:* HP chạm 0 trong đấu pháp với ma tu, yêu thú hoặc thiên kiếp phản phệ.
  - *Kiếp nạn ngoại cảnh:* Bị sét đánh, cháy rừng, đốn hạ (đối với thảo mộc), bị săn bẫy (đối với thú hoang).
- [ ] Tự động chuyển sang màn hình `Luân Hồi Điện` ngay khi xảy ra tử vong.

---

### 2.2. Chi Tiết Đặc Thù 6 Cõi Luân Hồi (Six Realms Manifestation)

1. 👑 **Thiên Nhân Đạo (Deva Realm):**
   - **Điều kiện:** Công đức cực lớn, nghiệp lực tối thiểu ($(\text{Merit} - \text{KarmaDebt}) \ge 500$).
   - **Giáng sinh:** Được đầu thai làm **Con cái của NPC Tier 6 trở lên** (Tiên Nhân, Chân Thần, Tông Chủ Thánh Địa).
   - **Thuộc tính:** Tiềm năng cực mạnh! Căn cốt và Ngộ tính bẩm sinh $\ge 85 - 95$. Khí vận Kim Sắc. Thể chất Tiên Thiên Linh Thể.
   - **Khởi đầu:** Thọ nguyên phàm thai ban đầu $\ge 200$ năm, linh thạch gia truyền dồi dào, sở hữu hộ thân bảo vật.

2. 👤 **Nhân Đạo (Human Realm):**
   - **Điều kiện:** Nghiệp lực và công đức cân bằng, tâm tính trung hòa.
   - **Giáng sinh:** Người bình thường (Phàm Nhân Tự Do - Tier 0).
   - **Thuộc tính:** Tiềm năng ngẫu nhiên (Căn cốt, ngộ tính, khí vận gieo xúc xắc tự nhiên).
   - **Lối chơi:** Đốn ngộ linh hoạt nhất, tự do chu du thiên hạ tìm kiếm cơ duyên bái nhập Tiên - Võ - Thần - Nho - Phật - Kiếm, có thể đồng tu nhiều hệ thống.

3. 🐾 **Súc Sinh Đạo (Animal & Plant Realm):**
   - **Điều kiện:** Nghiệp si mê, sát sinh vô độ hoặc thiếu đạo tâm khai ngộ.
   - **Giáng sinh:** 60% thành Dã Thú (trong 40 chủng tộc thú/cầm/thủy/trùng), 40% thành Cây Cỏ (trong 10 chủng tộc thảo mộc cổ thụ).
   - **Quy tắc:** Dã thú săn mồi luyện hoành cốt thành Yêu Tu; Cây cỏ cắm rễ bất động, không trần thọ nguyên, kiếp nạn phàm tục chỉ có $<1000$ năm, sống $\ge 1000$ năm thức tỉnh 15% + 10%/100 năm.

4. ⚔️ **A Tu La Đạo (Asura Realm):**
   - **Điều kiện:** Sát nghiệp nặng nề nhưng có đạo tâm cương trực, hiếu chiến cuồng nhiệt.
   - **Giáng sinh:** **Tula (Chiến Binh Tu La Ma Tộc)** sinh ra giữa chiến trường huyết sát.
   - **Thuộc tính:** +50% Sát thương vật lý và bạo kích, khởi đầu có chiến kỹ *[Huyết Sát Trảm]*.
   - **Hệ thống tu luyện:** **Sát Đạo Tu La** - Hấp thu chiến ý và huyết sát từ các trận đấu để thăng tiến cảnh giới.
   - **Điểm yếu:** Tâm ma luôn ở mức cao ($\ge 40\%$), cuồng sát dễ làm tổn hao thọ nguyên nếu không thắng trận.

5. 👻 **Ngạ Quỷ Đạo (Preta Realm):**
   - **Điều kiện:** Nghiệp tham lam, vơ vét của cải, bủn xỉn kiếp trước.
   - **Giáng sinh:** **Ngạ Quỷ (Dạ Xoa / Quỷ Đói)** thân hình khô quắt, vĩnh viễn bị dày vò bởi cơn đói khát chân nguyên.
   - **Thuộc tính:** Khí lực giảm dần theo thời gian, bắt buộc phải di chuyển tới các bãi tha ma, chiến trường cổ để thôn phệ âm khí.
   - **Hệ thống tu luyện:** **Quỷ Đạo (Thôn Phệ Hồn Phách)**.
   - **Ưu thế:** Kháng 50% sát thương vật lý phàm trần, khả năng xuyên địa hình hiểm trở.

6. 🌋 **Địa Ngục Đạo (Naraka Realm):**
   - **Điều kiện:** Đại tội nghiệt ác, tàn sát vô tội kiếp trước.
   - **Giáng sinh:** **U Hồn (Minh Giới U Hồn)** chịu đày ải trong các tầng ngục hỏa hàn để tiêu trừ tội chướng.
   - **Hệ thống tu luyện:** **Minh Đạo / U Hồn Khổ Tu** - Rèn giũa chân linh trong hỏa ngục, ngưng tụ Minh Hỏa.
   - **Ưu thế:** Không có thể xác huyết nhục, miễn nhiễm 100% độc tố và đòn đánh vật lý thông thường; sát thương đánh thẳng vào linh hồn đối phương.

---

### 2.3. Ma Trận Tương Sinh Tương Khắc Giữa Các Cõi (Cosmic Counter Matrix)

| Hệ Thống / Cõi | Khắc Chế (Ưu Thế +35% ~ +60% Sát Thương) | Bị Khắc Chế (Gánh Chịu Thêm Sát Thương) | Đặc Tính Tương Khắc |
|---|---|---|---|
| **Thiên Nhân (Thần/Tiên)** | **Địa Ngục (U Hồn)** & **Ngạ Quỷ** (+50%) | **A Tu La** (bị ăn mòn tiên quang) | Tiên quang thánh đạo thiêu đốt âm tà quỷ mị; nhưng kiêu ngạo dễ bị sát khí Tu La đâm thủng |
| **A Tu La (Tu La)** | **Thiên Nhân** (+35%) | **Phật Đạo & Nho Đạo** (bị kinh phật thanh tẩy) | Sát khí nghịch thiên phá hủy hộ thể tiên quang; nhưng bị chính khí và từ bi siêu độ khắc chế |
| **Nhân Đạo (Phàm Nhân)** | Đa dạng linh hoạt, có thể tu luyện khắc chế bất kỳ cõi nào | **Ngạ Quỷ & U Hồn** (khi còn là phàm nhân phàm thai) | Khi là người phàm dễ bị âm khí xâm nhập; khi giác ngộ tu chân thì vô hạn tiềm năng |
| **Ngạ Quỷ & U Hồn** | **Nhân Đạo (Phàm Nhân)** (+40% câu hồn) | **Thiên Nhân, Phật Đạo, Nho Đạo** (-50% sinh lực) | Đoạt xá phàm nhân dễ dàng; nhưng gặp phải Lôi kiếp, Phật quang, Hạo nhiên khí thì tan thành tro bụi |
| **Súc Sinh (Yêu Tu)** | Kháng độc, thể phách áp đảo vật lý cận chiến (+30%) | **Thiên Lôi Kiếp & Tam Muội Chân Hỏa** (+40%) | Huyết mạch dồi dào, thân thể cường ngạnh; nhưng thiên kiếp lôi phạt đánh thẳng hoành cốt |

---

## 3. Implementation Steps
1. Mở rộng `SixRealms.kt` chứa đầy đủ 6 cõi, điều kiện nghiệp lực, và thông số khởi sinh tương ứng.
2. Tạo model `CosmicCounterMatrix.kt` định nghĩa logic nhân hệ số sát thương tương sinh tương khắc.
3. Tạo `KarmaJudgmentEngine.kt` tính toán cõi giáng sinh khi tử vong.
4. Cập nhật `EastCharacterGenerator.kt`: Xử lý logic sinh nhân vật theo từng cõi:
   - Thiên nhân: Tìm kiếm hoặc sinh cha/mẹ là NPC Tier 6+ trong thế giới, gán chỉ số bẩm sinh cực cao.
   - A Tu La: Gán phân nhánh Sát Đạo Tu La, buff sát thương.
   - Ngạ Quỷ / U Hồn: Gán thể chất Quỷ thân, kháng vật lý, tu Quỷ Đạo.
5. Cập nhật `EastCombatEngine.kt`: Tích hợp `CosmicCounterMatrix` tính sát thương tương khắc giữa các cõi trong đấu pháp.

## 4. Files to Create / Modify
- `app/src/main/java/io/legado/app/domain/game/east/model/SixRealms.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/model/CosmicCounterMatrix.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/engine/KarmaJudgmentEngine.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/engine/EastCharacterGenerator.kt` (Cập nhật)
- `app/src/main/java/io/legado/app/domain/game/east/engine/EastCombatEngine.kt` (Cập nhật)

## 5. Test Criteria
- [ ] Nhân vật đại công đức: Phán định Thiên Nhân Đạo -> Sinh ra là con cái của NPC Tiên nhân Tier 6, Căn cốt $\ge 85$.
- [ ] Đấu pháp giữa Thiên Nhân vs U Hồn: Thiên Nhân kích hoạt bonus +50% sát thương thần thánh lên U Hồn.
- [ ] Đấu pháp giữa A Tu La vs Thiên Nhân: A Tu La kích hoạt bonus +35% xuyên thấu tiên quang.
