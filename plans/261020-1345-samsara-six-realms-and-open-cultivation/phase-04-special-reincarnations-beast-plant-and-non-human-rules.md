# Phase 04: Chuyển Sinh Đặc Biệt: Súc Sinh Đạo (Dã Thú & Cây Cỏ) & 50 Chủng Tộc Yêu Tu

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03

## 1. Mục Tiêu (Objective)
- Hiện thực hóa cơ chế độc nhất vô nhị của **Súc Sinh Đạo**: Người chơi chuyển sinh thành **Dã Thú** hoặc **Cây Cỏ / Thảo Mộc**.
- Xây dựng **50 Chủng Tộc Yêu Tu Phổ Biến** với **Thiên Phú Thần Thông (Innate Bloodline Talents)** gắn chặt với từng chủng tộc bên cạnh các kĩ năng học được.
- Xây dựng cơ chế Gameplay riêng biệt cho từng hình thái:
  - **Dã Thú:** Săn mồi, trốn tránh thợ săn, tìm linh thảo để hóa hoành cốt mở khóa **Yêu Tu**, thi triển thiên phú chủng tộc.
  - **Cây Cỏ:** Cắm rễ bất động, không có giới hạn trần thọ nguyên, kiếp nạn phàm tục chỉ có ở $< 1000$ năm tuổi, vượt 1000 năm vẫn đối mặt kiếp nạn siêu phàm (tu sĩ dư ba, thiên tai lớn, thu hoạch tầm bảo). Đắc đạo 15% tại 1000 năm và +10%/100 năm.

---

## 2. Requirements

### 2.1. Phân Tầng Hình Thái Giáng Sinh
- [ ] Bổ sung trường `incarnationType: IncarnationType` vào nhân vật:
  - `HUMAN` (Nhân loại)
  - `BEAST` (Dã thú / Linh thú / Thủy tộc / Phi cầm / Côn trùng)
  - `PLANT` (Thảo mộc / Cổ thụ / Linh chi / Tiên thảo)
  - `ASURA` / `DEVA` (Thiên Nhân / A Tu La)
- [ ] Quy tắc chuyển sinh vào Súc Sinh Đạo (`SixRealms.ANIMAL_PLANT`):
  - 60% giáng sinh thành Dã Thú (trong 40 chủng tộc thú/cầm/thủy/trùng).
  - 40% giáng sinh thành Cây Cỏ (trong 10 chủng tộc thảo mộc cổ thụ).

---

### 2.2. Hệ Thống 50 Chủng Tộc Yêu Tu & Thiên Phú Thần Thông Bẩm Sinh

Mỗi chủng tộc sở hữu **Thiên Phú Thần Thông** độc nhất, khắc sâu trong căn nguyên huyết mạch (tồn tại song song với các công pháp học được sau này):

#### Nhóm 1: Mãnh Thú & Linh Thú Sơn Lâm (10 Chủng Tộc)
1. **Xích Viêm Hổ:** Thiên phú *[Hổ Khiếu Sơn Hà]* - Gầm vang làm suy yếu 25% công kích của kẻ địch, đòn đánh kế tiếp thiêu đốt hỏa diễm.
2. **U Minh Lang:** Thiên phú *[Nguyệt Ảnh Quỷ Độn]* - Khi chiến đấu ban đêm hoặc trong rừng, tăng 35% né tránh và sát thương chí mạng.
3. **Kim Cang Bạo Hùng:** Thiên phú *[Bất Hoại Thần Lực]* - Giảm 30% sát thương vật lý gánh chịu, cuồng bạo tăng 40% sức mạnh khi dưới 30% HP.
4. **Cửu Mệnh Linh Miêu:** Thiên phú *[Chân Linh Cửu Mệnh]* - Có 1 lần miễn nhiễm tử vong mỗi kiếp (được Chân Linh bảo hộ hồi phục 50% HP).
5. **Lục Nhĩ Linh Hầu:** Thiên phú *[Lắng Nghe Vạn Vật]* - Cảm ứng thiên địa, phát hiện bí cảnh và kỳ ngộ cách xa 2 cứ điểm.
6. **Cửu Vĩ Yêu Hồ:** Thiên phú *[Huyễn Mộng Mị Hoặc]* - Tinh thần mị hoặc, khiến kẻ địch có 30% tỷ lệ tự tấn công bản thân hoặc đứng im trong 1 hiệp.
7. **Bích Nhãn Kim Tình Thú:** Thiên phú *[Phá Vọng Thần Đồng]* - Nhìn thấu điểm yếu của đối thủ, bỏ qua 40% phòng ngự hộ thể.
8. **Thao Thiết Cự Thú:** Thiên phú *[Thôn Thiên Phệ Địa]* - Hấp thu 20% sát thương gây ra chuyển hóa thành sinh mệnh và thể lực.
9. **Thiết Bối Thương Lang:** Thiên phú *[Bầy Đàn Chiến Ý]* - Càng giao chiến lâu sát thương càng tăng (+5% mỗi hiệp đấu pháp).
10. **Đạp Tuyết Tầm Mai Lộc:** Thiên phú *[Tuyết Bộ Vô Ngân]* - Tốc độ lữ hành tăng 50%, giảm 40% thể lực tiêu hao khi băng qua vùng băng tuyết.

#### Nhóm 2: Phi Cầm & Không Trung Chi Dực (10 Chủng Tộc)
11. **Kim Sí Đại Bằng:** Thiên phú *[Bằng Trình Cửu Vạn Dặm]* - Tốc độ xuất chiêu đòn đầu tiên luôn đi trước, né tránh tuyệt đối 1 lần công kích.
12. **Cửu Thiên Huyền Hạc:** Thiên phú *[Thanh Phong Tẩy Tủy]* - Tự động chữa lành tàn thương, tăng 30 năm thọ nguyên cơ sở.
13. **Huyết Nhãn Ma Điêu:** Thiên phú *[Tỏa Định Nhãn Cương]* - Săn lùng con mồi từ trên không, sát thương chí mạng tăng 50% khi đối thủ dưới 50% HP.
14. **Bích Không Thanh Điểu:** Thiên phú *[Phong Tức Tầm Đạo]* - Tăng 25% tỷ lệ gặp được thiên tài địa bảo gió lốc trên đường bay.
15. **Hắc Diễm Quạ Đen:** Thiên phú *[Minh Hỏa Hộ Thể]* - Khi bị đánh trúng, phản phệ 20% sát thương hắc hỏa thiêu đốt chân nguyên địch.
16. **Lôi Đình Thần Điểu:** Thiên phú *[Thiên Lôi Dẫn Thể]* - Công kích kèm theo tê liệt lôi điện, tăng 35% sát thương hệ lôi.
17. **U Hồn Dạ Oanh:** Thiên phú *[Nhiếp Phách Âm Ba]* - Tiếng hót xuyên thấu thần thức, trực tiếp gây sát thương vào tâm linh địch.
18. **Băng Tinh Khổng Tước:** Thiên phú *[Khổng Tước Khai Bình]* - Tỏa ra hàn khí cực độ đóng băng kẻ địch, giảm 50% tốc độ hành động đối thủ.
19. **Thanh Loan Cổ Điểu:** Thiên phú *[Chân Hỏa Niết Bàn]* - Tái sinh từ ngọn lửa khi hấp thu đủ hỏa linh mạch.
20. **Liệp Phong Thứ Điểu:** Thiên phú *[Phong Nhận Xuyên Vân]* - Bắn ra ngàn vạn lông vũ sắc bén như phi kiếm xuyên giáp.

#### Nhóm 3: Lân Giáp & Thủy Tộc / Đầm Lầy (10 Chủng Tộc)
21. **Thái Cổ Mãng Xà:** Thiên phú *[Cự Mãng Triền Thân]* - Trói chặt đối phương nghiền nát kinh mạch, đối thủ không thể chạy trốn.
22. **Băng Phách Độc Xà:** Thiên phú *[Hàn Băng Xuyên Tâm Độc]* - Nọc độc ngưng tụ hàn băng làm tê liệt hoàn toàn hồi phục của địch.
23. **Hắc Thủy Huyền Quy:** Thiên phú *[Quy Giáp Huyền Thuẫn]* - Phòng ngự cơ bản tăng +150%, miễn nhiễm các đòn bạo kích.
24. **Bích Lân Giao Long:** Thiên phú *[Chân Long Uy Áp]* - Uy áp huyết mạch làm giảm 20% chiến lực của toàn bộ yêu thú cấp thấp hơn.
25. **Cự Ngạc Đầm Lầy:** Thiên phú *[Tử Vong Xoay Tròn]* - Cắn xé gây hiệu ứng chảy máu liên tục trong 3 hiệp.
26. **Thôn Thiên Thiềm Thừ:** Thiên phú *[Kim Thiềm Thổ Bảo]* - Tăng 40% số linh thạch và bảo vật đoạt được sau chiến thắng.
27. **U Minh Cự Kình:** Thiên phú *[Hải Khiếu Kình Thôn]* - Dung tích đan điền / chân nguyên gấp đôi các chủng tộc khác.
28. **Xích Lân Hỏa Lý:** Thiên phú *[Vũ Môn Hóa Long]* - Khi vượt đại cảnh giới có 30% tỷ lệ đột biến huyết mạch thành Giao Long.
29. **Thâm Hải Dạ Xoa Ngư:** Thiên phú *[U Ám Liệt Hồn]* - Tấn công bất ngờ từ vùng nước sâu tăng 60% uy lực đòn đầu.
30. **Kim Lân Thần Quy:** Thiên phú *[Thọ Dữ Thiên Tề]* - Thọ nguyên cơ sở gấp 3 lần bình thường.

#### Nhóm 4: Côn Trùng & Dị Chủng Thảo Dã (10 Chủng Tộc)
31. **Nhân Diện Ma Chu:** Thiên phú *[Hủ Thực Chu Võng]* - Giăng tơ độc trói chân, khiến đối phương giảm 40% tốc độ và trúng độc.
32. **Cửu Khúc Độc Hạt:** Thiên phú *[Thiên Hạt Câu Hồn]* - Ngòi độc đuôi xuyên qua mọi loại khiên chắn hộ thể.
33. **Phệ Hồn Huyết Nghĩ:** Thiên phú *[Vạn Kiến Phệ Thể]* - Tấn công liên hoàn nhiều đòn nhỏ bào mòn sinh mệnh địch.
34. **Kim Tằm Độc Cổ:** Thiên phú *[Cổ Thân Bất Diệt]* - Thân thể nhỏ bé trơn trượt, giảm 50% sát thương diện rộng.
35. **Lục Dực Phong Vương:** Thiên phú *[Bạo Phong Châm]* - Phóng độc châm bạo kích cực cao, bỏ chạy với tốc độ cực nhanh.
36. **Bách Túc Cự Ngô:** Thiên phú *[Thiên Túc Hành Không]* - Khả năng leo trèo vách núi hiểm trở không tốn thể lực.
37. **Thiên Sơn Băng Tàm:** Thiên phú *[Băng Ti Hộ Mệnh]* - Nhả tơ băng dệt thành kén bảo hộ khi hấp hối.
38. **Huyễn Mộng Điệp:** Thiên phú *[Phấn Điệp Mê Hồn]* - Khiến kẻ địch rơi vào ảo cảnh mất phương hướng.
39. **Thiết Giáp Trùng:** Thiên phú *[Cương Giáp Phản Chấn]* - Phản lại 25% sát thương cận chiến cho kẻ tấn công.
40. **Tầm Bảo Thử (Chuột Tầm Bảo):** Thiên phú *[Khứu Giác Linh Vật]* - Tự động phát hiện bảo vật và dược liệu quý ẩn giấu trong bán kính 2 cứ điểm.

#### Nhóm 5: Thảo Mộc & Cổ Thụ Dị Chủng (10 Chủng Tộc)
41. **Vạn Niên Cổ Tùng:** Thiên phú *[Tùng Châm Vạn Tiễn]* - Phóng ra ngàn vạn tùng châm hộ thể, phòng ngự phản kích kẻ xâm hại.
42. **U Hồn Liễu Thụ:** Thiên phú *[Vạn Chi Phược Hồn]* - Cành liễu rủ xuống câu hồn đoạt phách người xâm phạm lãnh địa.
43. **Huyết Sắc Ma Đằng:** Thiên phú *[Huyết Đằng Hấp Tinh]* - Dây leo hút cạn máu thịt sinh linh dẫm lên để nuôi dưỡng gốc rễ.
44. **Cửu Diệp Kiếm Thảo:** Thiên phú *[Nhất Thảo Trảm Tinh Thần]* - Một ngọn cỏ chém rách nhật nguyệt, bẩm sinh mang theo Kiếm Ý tuyệt đỉnh!
45. **Bích Ngọc Trúc:** Thiên phú *[Tiết Thao Bất Khuất]* - Kháng hoàn toàn mọi hiệu ứng khống chế tinh thần và tâm ma xâm nhập.
46. **Thất Thải Huyết Linh Chi:** Thiên phú *[Khởi Tử Hồi Sinh]* - Tiết ra linh dịch hồi phục 10% HP tối đa mỗi hiệp đấu pháp.
47. **Ngộ Đạo Cổ Trà Thụ:** Thiên phú *[Thiên Địa Đốn Ngộ]* - Tăng +30 điểm Ngộ Tính bẩm sinh, học thần thông nhanh gấp đôi.
48. **Thao Thiên Thực Nhân Hoa:** Thiên phú *[Cự Khẩu Hóa Cốt]* - Nuốt chửng con mồi nhỏ hơn trong 1 đòn, hòa tan thành mộc dịch.
49. **Thái Cổ Bồ Đề Thụ:** Thiên phú *[Bồ Đề Phật Quang]* - Tỏa ra phật quang thanh tẩy tà khí, tăng mạnh công đức.
50. **Hóa Hình Tiên Đào:** Thiên phú *[Tiên Đào Duyên Thọ]* - Mỗi 100 năm ngưng kết 1 quả đào tiên tăng thọ cho bản thân hoặc ban tặng kết duyên.

---

### 2.3. Quy Tắc Sinh Tử & Tiến Hóa
- **Cây Cỏ (Chủng tộc 41-50):**
  - Không có trần thọ nguyên (`∞`). Bất động cắm rễ.
  - Dưới 1000 năm: Nguy cơ bị tiều phu đốn hạ, cháy rừng phàm hỏa, dược sư đào rễ.
  - Từ 1000 năm trở lên: **Miễn nhiễm hoàn toàn kiếp nạn phàm tục**.
  - **Vẫn đối mặt kiếp nạn siêu phàm:** Tu sĩ cấp cao đại chiến kiếm khí lan tới, thiên tai lôi kiếp cỡ lớn, tu sĩ tầm bảo thu hoạch lấy mộc tâm/linh dược.
  - Thức tỉnh linh trí: 15% tại mốc 1000 năm, +10%/100 năm tiếp theo.
- **Dã Thú (Chủng tộc 1-40):**
  - Di chuyển tự do trên bản đồ sơn dã, bị cấm vào đại thành nhân loại.
  - Săn mồi tích lũy huyết khí, tìm linh thảo luyện hóa hoành cốt.
  - Khi luyện hóa hoành cốt thành công: Chính thức mở khóa **Yêu Tu (`MONSTER_DAO`)**, bắt đầu sử dụng thiên phú thần thông và tu luyện yêu thuật.

---

## 3. Implementation Steps
1. Tạo model `MonsterRace.kt` và `InnateTalent.kt`:
   - `data class InnateTalent(val id: String, val name: String, val description: String, val isPassive: Boolean, val effectType: TalentEffectType)`
   - `data class MonsterRace(val id: String, val name: String, val category: MonsterCategory, val talent: InnateTalent, val defaultLifespan: Int, val description: String)`
2. Tạo `MonsterRaceCatalog.kt` chứa toàn bộ định nghĩa 50 chủng tộc và 50 thiên phú thần thông.
3. Cập nhật `EastCharacterGenerator.kt`: Khi nhân vật sinh vào Súc Sinh Đạo, bốc ngẫu nhiên 1 trong 50 chủng tộc và gán `innateTalent`.
4. Cập nhật `EastCombatEngine.kt`: Kích hoạt hiệu ứng của `innateTalent` trong giao tranh đấu pháp.
5. Cập nhật `EasternWorldMapScreen.kt`: Hiển thị huy hiệu chủng tộc và tên Thiên Phú Thần Thông trên giao diện nhân vật.

## 4. Files to Create / Modify
- `app/src/main/java/io/legado/app/domain/game/east/model/InnateTalent.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/model/MonsterRace.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/model/MonsterRaceCatalog.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/engine/PlantLifeCycleEngine.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/engine/BeastLifeCycleEngine.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/domain/game/east/engine/EastCharacterGenerator.kt` (Cập nhật)

## 5. Test Criteria
- [ ] Chuyển sinh vào Súc Sinh Đạo: 100% bốc trúng 1 trong 50 chủng tộc với đầy đủ tên chủng tộc và Thiên Phú Thần Thông.
- [ ] Nhân vật Cửu Vĩ Yêu Hồ kích hoạt thiên phú *Huyễn Mộng Mị Hoặc* trong giao chiến.
- [ ] Nhân vật Cửu Diệp Kiếm Thảo sở hữu thiên phú *Nhất Thảo Trảm Tinh Thần* bộc phát kiếm ý vượt trội.
