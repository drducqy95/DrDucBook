# Plan: Hệ Thống Lục Đạo Luân Hồi, Tu Luyện Tự Do & Đồng Tu Đa Phân Nhánh (Phase P95)

Created: 2026-10-20T13:45:00+07:00
Status: 🟡 In Progress
Module: Game Engine - Multiverse Legado MD3

## 1. Tổng Quan Kiến Trúc (Executive Overview)
Hệ thống nâng cấp toàn diện cơ chế sinh mệnh và tu chân theo triết lý Đông Phương sâu sắc:
1. **Chu Kỳ Luân Hồi Nghiêm Ngặt (Strict Death-Only Samsara):**
   - Loại bỏ hoàn toàn nút tự ý luân hồi khi nhân vật còn sống.
   - Nhân vật chỉ luân hồi khi **Tử Vong**: Hết thọ nguyên (đại hạn hóa đạo), tử trận trong đấu pháp, kiếp nạn dọc đường, hoặc bị hủy diệt (chặt/đốt đối với cây cỏ dưới 1000 năm, tu sĩ tầm bảo/thiên tai lớn đối với cây cổ thụ trên 1000 năm, săn bắt đối với dã thú).
2. **Kế Thừa Túc Mệnh & Đạo Quả (Karma & Dynasty Stat Inheritance):**
   - Kiếp đầu tiên: Khởi sinh ngẫu nhiên 100% về chỉ số, căn cốt, thể chất, tiềm năng, khí vận.
   - Kiếp sau: Tích lũy công đức / nghiệp lực, điểm Luân Hồi, kế thừa một phần tinh hoa chân linh kiếp trước kết hợp với Đạo Quả được trang bị.
3. **Mở Rộng Hệ Thống Tu Luyện Mở & Đồng Tu Đa Phân Nhánh (Free Multi-Branch Cultivation):**
   - Không khóa cứng phân nhánh. Nhân vật có thể **Đồng Tu Nhiều Hệ Thống** (Kiếm Tu + Thể Tu, Nho Tiên Đồng Tu, Phật Võ Kim Cang...).
   - Không bắt buộc mọi hệ thống phải luyện đến đỉnh phong.
   - Bổ sung các hệ thống tu luyện mới:
     - 📜 **Nho Đạo (Hạo Nhiên Khí Tu)**: Tu dưỡng hạo nhiên chính khí, khẩu tru bút phạt, trấn áp yêu tà.
     - 📿 **Phật Đạo (Thiền Tông & Kim Cang Tu)**: Bồ Đề tâm, Kim Cang Bất Hoại Thể, Lục Thần Thông, khắc chế tuyệt đối tâm ma.
     - 🗡️ **Kiếm Đạo (Thuần Thúy Kiếm Tu)**: Một kiếm phá vạn pháp, kiếm ý vô song, sát thương bạo kích cực hạn.
     - 🐾 **Yêu Tu (Huyết Mạch Thao Thiết & 50 Chủng Tộc Thiên Phú)**: Dành cho chuyển sinh Súc Sinh Đạo, luyện hóa hoành cốt, thức tỉnh **Thiên Phú Thần Thông** gắn với 50 chủng tộc phổ biến (Hổ, Lang, Ưng, Quy, Long, Hầu, Hồ, Kiếm Thảo, Cổ Tùng...).
     - ⚔️ **Sát Đạo Tu La**: Dành cho A Tu La Đạo, hấp thu chiến ý sát khí, bạo kích cực hạn.
     - 👻 **Quỷ Đạo Thôn Phệ**: Dành cho Ngạ Quỷ Đạo, kháng vật lý, hấp thu âm khí mộ địa.
     - 🌋 **Minh Đạo U Hồn**: Dành cho Địa Ngục Đạo, rèn giũa chân linh trong hỏa hàn ngục, đánh thẳng hồn phách.
   - Chỉ số thể chất và thọ nguyên tính toán động theo tiềm năng, công pháp đồng tu và biến cố thương tật.
4. **Hệ Thống Lục Đạo Luân Hồi & Tương Sinh Tương Khắc (Six Realms & Counter Matrix):**
   - Căn cứ vào chỉ số **Công Đức (Merit)** vs **Nghiệp Lực (Karma/Sin)**:
     - 👑 **Thiên Nhân Đạo**: Chuyển sinh làm **con cái của NPC Tier 6+** (Tiên nhân, Chân thần), thức tỉnh tiềm năng cực đại (Căn cốt/Ngộ tính $\ge 85$), tiên thiên linh thể.
     - 👤 **Nhân Đạo**: Chuyển sinh làm người bình thường (Phàm Nhân Tự Do), tiềm năng ngẫu nhiên, tự do tầm đạo đồng tu.
     - 🐾 **Súc Sinh Đạo**: Chuyển sinh thành Thú Vật (40 tộc) hoặc Cây Cỏ (10 tộc). Thú vật săn mồi luyện hoành cốt; Cây cỏ vô cực thọ mệnh, kiếp nạn phàm tục $<1000$ năm, trên 1000 năm miễn nhiễm phàm tục nhưng chịu kiếp nạn siêu phàm, đắc đạo thức tỉnh 15% tại 1000 năm + 10%/100 năm.
     - ⚔️ **A Tu La Đạo**: Chuyển sinh thành Tula chiến binh huyết sát, sát thương cực cao, tâm ma cao.
     - 👻 **Ngạ Quỷ Đạo**: Chuyển sinh thành Ngạ Quỷ đói khát, kháng 50% vật lý, tu Quỷ Đạo.
     - 🌋 **Địa Ngục Đạo**: Chuyển sinh thành U Hồn khổ tu trong hỏa hàn ngục, miễn nhiễm vật lý, đánh thẳng hồn phách.
   - **Ma trận tương khắc:** Thiên Nhân khắc U Hồn/Ngạ Quỷ; A Tu La khắc Thiên Nhân; U Hồn/Ngạ Quỷ khắc Phàm nhân; Phật Đạo/Nho Đạo khắc tuyệt đối U Hồn/Tu La; Yêu Tu thể phách dồi dào nhưng sợ Lôi kiếp và Chân hỏa.

---

## 2. Tech Stack & Pattern Tuân Thủ
- **Ngôn ngữ:** Kotlin 2.x, JVM JDK 21
- **Kiến trúc:** Clean Architecture (Domain - Data - UI) + MVI / UDF
- **UI Toolkit:** Jetpack Compose Material 3 Expressive, Glassmorphism, Canvas Procedural
- **Collections:** `kotlinx.collections.immutable` (`ImmutableList`, `persistentListOf`)
- **State Management:** `StateFlow`, `SharedFlow`, `koinViewModel`

---

## 3. Danh Sách Các Phases Chi Tiết

| Phase | Tên Giai Đoạn | Trạng Thái | Tiến Độ | Tài Liệu Chi Tiết |
|---|---|---|---|---|
| **01** | Khắc Phục Chu Kỳ Tử Vong, Lục Đạo Luân Hồi & Tương Khắc | ⬜ Pending | 0% | [phase-01-six-realms-karma-and-death-cycle.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261020-1345-samsara-six-realms-and-open-cultivation/phase-01-six-realms-karma-and-death-cycle.md) |
| **02** | Hệ Thống Tu Luyện Mở & Đồng Tu Đa Phân Nhánh | ⬜ Pending | 0% | [phase-02-open-cultivation-and-multi-branch.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261020-1345-samsara-six-realms-and-open-cultivation/phase-02-open-cultivation-and-multi-branch.md) |
| **03** | Luân Hồi Điện, Đạo Quả Các & Kế Thừa Túc Mệnh | ⬜ Pending | 0% | [phase-03-samsara-temple-dao-fruits-and-dynasty-stat-inheritance.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261020-1345-samsara-six-realms-and-open-cultivation/phase-03-samsara-temple-dao-fruits-and-dynasty-stat-inheritance.md) |
| **04** | Chuyển Sinh Đặc Biệt: Súc Sinh Đạo & 50 Chủng Tộc Yêu Tu | ⬜ Pending | 0% | [phase-04-special-reincarnations-beast-plant-and-non-human-rules.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261020-1345-samsara-six-realms-and-open-cultivation/phase-04-special-reincarnations-beast-plant-and-non-human-rules.md) |
| **05** | Tích Hợp UI M3, Cân Bằng Gameplay & Kiểm Thử Emulator | ⬜ Pending | 0% | [phase-05-ui-integration-and-verification.md](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261020-1345-samsara-six-realms-and-open-cultivation/phase-05-ui-integration-and-verification.md) |

---

## 4. Lệnh Điều Khiển Nhanh (Trinity Commands)
- Thực thi Phase 1: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ: `/save-brain`
