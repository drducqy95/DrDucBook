# Phase 05: Tây Phương Cổ Đại - Kỵ Sĩ Lộ Tuyến, Học Viện Ma Pháp & Tín Ngưỡng Thánh Điện

## Mục tiêu
Hoàn thiện hệ thống tiến giai kép (Kỵ Sĩ & Pháp Sư), ba nguồn năng lượng (Mana, Đấu khí, Tín ngưỡng), các nghề nghiệp thời trung cổ và xuất thân nhân vật cho vũ trụ Tây phương cổ đại.

## Công việc chi tiết
1. **Hệ Thống Thăng Cấp Song Hành Chuẩn Hóa UCPT Tier 0–8 (`realms_config_west.json`):**
   - **Kỵ Sĩ Lộ Tuyến (Đấu Khí, Thể Chất & Chiến Trận):**
     - *Tier 0: Dân quân phàm trần*: Lính canh cầm giáo, nông nô chưa có đấu khí (Thọ nguyên: 60 tuổi).
     - *Tier 1: Kỵ sĩ Tập sự (Squire)*: Đấu khí sơ giai, phá giáp, đao kiếm phàm tục khó tổn hại (Thọ nguyên: 100 tuổi).
     - *Tier 2: Đại Hiệp Sĩ (Knight Commander)*: Đấu khí hóa giáp, kiếm khí chém nứt tường thành (Thọ nguyên: 200 tuổi).
     - *Tier 3: Thánh Kỵ Sĩ (Paladin)*: Đấu khí thánh quang bất hoại, chém ma thú khổng lồ (Thọ nguyên: 500 tuổi).
     - *Tier 4: Hiệp Sĩ Rồng Hoàng Gia (Dragon Knight)*: Ngự Cự Long cổ đại, càn quét vương quốc (Thọ nguyên: 1.000 tuổi).
     - *Tier 5: Bán Thần Chiến Tranh (War Demigod)*: Thân thể kim cương bất hoại, chạm tới quy tắc thần tính (Thọ nguyên: 2.500 tuổi).
   - **Pháp Sư Lộ Tuyến (Mana, Thần Chú & Quy Tắc Nguyên Tố):**
     - *Tier 1: Học đồ Ma pháp (Apprentice)*: Học tập cổ ngữ, tiểu hỏa cầu, khiên gió (Thọ nguyên: 100 tuổi).
     - *Tier 2: Ma Pháp Sư Trung Cấp (Mage)*: Thao túng băng hỏa lôi phong, khống chế khôi lỗi (Thọ nguyên: 200 tuổi).
     - *Tier 3: Đại Pháp Sư (Archmage)*: Tháp ma pháp riêng, cấm chú bão tuyết/động đất tiểu đoàn (Thọ nguyên: 500 tuổi).
     - *Tier 4: Pháp Thần (Grand Magus)*: Cấm chú chiến lược thiêu rụi một vương quốc (Thọ nguyên: 1.200 tuổi).
   - **Giai Tầng Cấp Cao Tây Phương (Tier 6 ➔ Tier 8 - Ascension & Gods):**
     - *Tier 6: Chân Thần Sơ Cấp / Hạ Vị Thần (True Deity)*: Hoàn tất *Nghi Lễ Phong Thần (Apotheosis)*, đốt cháy Thần Hỏa, đúc Thần Cách, xây dựng Thần Quốc trong Hư Không (Bất tử theo tín ngưỡng Thần Quốc).
     - *Tier 7: Thượng Vị Thần / Chủ Thần (Arch-Deity)*: Chưởng quản Đại Bản Nguyên Thần Tắc (Quang Minh, Chiến Tranh, Tử Vong, Hỗn Mang), cai quản cụm tinh vực tín đồ (Thọ Kỷ Nguyên).
     - *Tier 8: Sáng Thế Thần / Thần Vương Tối Cao (Omni-Deity)*: Sáng tạo và thiết lập quy luật cho toàn bộ hệ thống thế giới trung cổ (Bất hủ vĩnh hằng).
2. **Cơ Chế Nghi Lễ Phong Thần (Apotheosis Tribulation):**
   - Đạt đỉnh phong Tier 5 (Bán Thần / Pháp Thần) $\implies$ Kích hoạt nhiệm vụ Phong Thần:
     - Tích lũy 1.000.000 điểm Đức Tin (Faith Points) từ tín đồ khắp các vương quốc.
     - Vượt qua Thần Kiếp (Chiến đấu với Ác Ma Thâm Uyên hoặc Thần Địch dòm ngó).
     - Đúc thành Thần Cách: Mở khóa giao diện quản lý Thần Quốc, phong tước cho các Thánh Đồ.
3. **Hệ Thống Năng Lượng Đa Nguyên & Tương Khắc:**
   - **Mana (Pháp lực):** Tiêu hao khi phóng phép, hồi phục qua thiền định hoặc bình Mana Potion. Bị suy giảm khi rơi vào Kỷ nguyên Mạt Pháp.
   - **Aura / Stamina (Đấu khí):** Tiêu hao khi vung trọng kiếm, chém phá giáp, khiên phản đòn (Shield Parry). Khắc chế Pháp sư khi áp sát cự ly gần; ít bị ảnh hưởng bởi Mạt Pháp.
   - **Faith (Tín ngưỡng / Ân sủng):** Ban phát từ Tòa thánh, **khắc chế tuyệt đối hệ Tà Ma / Hắc Ám / Huyết Tộc** (+100% sát thương lên Ma tu, Oan hồn, Vampires).
4. **Nghề Nghiệp Trung Cổ:**
   - *Rèn đúc thần binh (Blacksmith)*: Đúc giáp tấm, kiếm bản rộng, nung chảy quặng Mithril/Adamantine.
   - *Giả kim thuật (Alchemy)*: Pha chế độc dược, thuốc hồi phục, biến chì thành vàng (Triết gia chi thạch).
   - *Khắc ấn ma văn (Enchanting)*: Khắc phù văn nguyên tố lên vũ khí và áo giáp.
   - *Thuần hóa ma thú (Beast Taming)*: Bắt và huấn luyện chim ưng Griffon, rồng Wyvern.
5. **Xuất Thân Nhân Vật:**
   - Quý tộc sa sút (Mang theo gia huy và thanh bảo kiếm thừa kế).
   - Nông dân khởi nghĩa (Kháng cự bóc lột, sức bền dẻo dai).
   - Tu đạo viện cô nhi (Nhận ân sủng ánh sáng ban đầu).
   - Lính đánh thuê tự do (Kinh nghiệm sinh tồn dày dạn).
