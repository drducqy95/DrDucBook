# Phase 05: Đại Tu Đấu Pháp Sinh Tử (Combat Arena)

Trạng thái: ⬜ Pending  
Phụ thuộc: Phase 01, Phase 04  

## 1. Mục Tiêu (Objective)
Đại tu màn hình `CombatDuelBottomSheet.kt` thành một võ đài Đấu Pháp Sinh Tử kịch tính và sống động mang phong cách Turn-based Roguelike RPG: hiển thị song phương đối đầu với ảnh đại diện quy mô lớn, thanh HP/Shield hai lớp phát sáng, 4 ô kỹ năng có icon chiêu thức huyền ảo, nhật ký giao tranh có thẻ màu phong phú và hiệu ứng rung chấn màn hình khi trúng đòn.

## 2. Yêu Cầu Thiết Kế Mỹ Thuật

### 2.1. Đấu Trường Song Phương (Versus Face-Off Banner):
- Bố cục đối đầu 2 bên:
  - **Bên Trái (Bản Thân):** Avatar tu sĩ khổ lớn (72x72 dp) có khung viền cảnh giới, tên nhân vật, môn phái và cảnh giới.
  - **Ở Giữa:** Biểu tượng hai thanh kiếm giao nhau tóe lửa (⚔️ Crossed Swords Emblem) hoặc ấn triện "QUYẾT ĐẤU".
  - **Bên Phải (Đối Thủ):** Avatar kẻ địch (Ma tu, Yêu thú hung tợn, hoặc Kỵ sĩ hắc ám), tên đỏ cảnh báo nguy hiểm.
- **Thanh Máu & Giáp 2 Lớp (Dual-Layer HP & Qi Shield Bar):**
  - Lớp 1: Thanh Chân Nguyên Hộ Thể (Qi Shield - Màu xanh lơ phát sáng). Kẻ địch phải phá vỡ lớp này trước khi gây sát thương vào máu.
  - Lớp 2: Thanh Khí Huyết (HP - Màu đỏ tươi hoặc xanh lục sinh mệnh).
  - Hiệu ứng rút máu mượt mà (Damage Ghost Bar trượt lùi từ từ khi trúng chiêu).

### 2.2. 4 Slot Kỹ Năng Đấu Pháp Huyền Ảo (4-Slot Spell Hotbar):
- Thay thế 4 nút chữ đơn điệu hiện tại bằng **Thẻ Kỹ Năng Nghệ Thuật (Skill Action Cards)**:
  1. 🗡️ **Slot 1 - Phi Kiếm Thuật (Công kích tầm xa):** Icon kiếm quang rực lửa.
  2. ⚡ **Slot 2 - Cửu Thiên Lôi Quyền (Đột phá giáp):** Icon nắm đấm sấm sét lam lôi.
  3. 🛡️ **Slot 3 - Huyền Quy Kim Chung Hộ Thể (Phòng thủ & Hồi chân nguyên):** Icon chuông vàng cổ đại.
  4. 🔮 **Slot 4 - Tịch Diệt Tuyệt Kỹ (Chiêu thức tối thượng):** Icon luồng sáng hư không tím thẫm.
- Mỗi ô kỹ năng hiển thị:
  - Icon chiêu thức tròn 48x48 dp.
  - Tên chiêu thức, lượng Linh lực/Thể lực tiêu hao (VD: `-25 Qi`).
  - Lớp phủ thời gian hồi chiêu (Cooldown Overlay) nếu đang trong lượt chờ.
  - Chạm vào kỹ năng có hiệu ứng sóng xung kích lan tỏa (Ripple Pulse).

### 2.3. Nhật Ký Giao Tranh Có Thẻ Màu (Combat Narrative Log):
- Nhật ký chiêu thức phân định màu sắc rõ nét:
  - 💥 *Sát thương bạo kích:* Chữ vàng kim đậm kèm icon nổ lửa.
  - 🛡️ *Hóa giải / Đỡ đòn:* Chữ xanh ngọc kèm icon khiên chắn.
  - 🩸 *Trúng đòn / Trọng thương:* Chữ đỏ thẫm.
  - ⚡ *Tẩu hỏa / Phản phệ:* Chữ tím huyền bí.

### 2.4. Hiệu Ứng Rung Chấn Đòn Đánh (Screen Shake & Flash):
- Khi một bên tung chiêu chí mạng hoặc chịu sát thương lớn:
  - Camera BottomSheet rung lắc nhẹ trong 150ms.
  - Nền chớp sáng màu đỏ hoặc vàng cam tăng cảm giác xung lực vật lý chân thực.

## 3. Các Bước Triển Khai (Implementation Steps)
1. Cấu trúc lại `CombatDuelBottomSheet.kt` theo bố cục 3 tầng:
   - Tầng 1: Đấu trường đối đầu (Versus Arena).
   - Tầng 2: Nhật ký giao chiến cuộn tự động (Auto-scroll Combat Chronicle).
   - Tầng 3: Thanh 4 kỹ năng chủ động (Active Hotbar Deck).
2. Tạo component `CombatSkillButton` với ảnh icon, hiệu ứng phát sáng khi đủ điều kiện thi triển và làm mờ khi thiếu chân nguyên.
3. Thêm animation chớp viền đỏ khi bị tổn thương khí huyết.

## 4. Tiêu Chí Nghiệm Thu (Test Criteria)
- [ ] Màn hình đấu pháp mang phong thái game nhập vai đối kháng chân thực.
- [ ] 4 Slot kỹ năng có icon đẹp mắt, phản hồi xúc giác (haptic/animation) khi chạm.
- [ ] Nhật ký trận đấu hiển thị mượt mà, tự động cuộn xuống dòng mới nhất.
