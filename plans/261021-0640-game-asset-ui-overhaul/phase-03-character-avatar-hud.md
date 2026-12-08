# Phase 03: HUD Nhân Vật & Hệ Thống Avatar Cảnh Giới

Trạng thái: ⬜ Pending  
Phụ thuộc: Phase 01, Phase 02  

## 1. Mục Tiêu (Objective)
Đại tu thanh trạng thái đầu màn hình (`WorldTopHeader`) trong `EasternWorldMapScreen.kt` thành một bảng điều khiển nhân vật cao cấp mang đậm phong cách Tu Tiên Thủy Mặc, kết hợp ảnh chân dung Avatar chân thực từ Quỷ Cốc Bát Hoang, khung viền pháp tướng theo đại cảnh giới, các thanh chỉ số sinh mệnh trực quan và thẻ định danh cõi giới.

## 2. Yêu Cầu Thiết Kế Mỹ Thuật

### 2.1. Khung Chân Dung Avatar Nhân Vật (Character Portrait & Frame):
- Bổ sung ô Avatar kích thước 54x54 dp tại góc trái HUD:
  - Hiển thị chân dung tu sĩ tương ứng với giới tính, phong thái (Chính đạo, Ma tu, Yêu tu, Tán tu, Thảo mộc/Dã thú).
  - Tải ảnh qua Coil `AsyncImage` kèm bo góc tròn mềm mại.
  - Khung viền viền kim loại / ngọc bích bao quanh avatar (Realm Avatar Frame) biến đổi theo cảnh giới:
    - *Luyện Khí:* Viền gỗ mộc thanh nhã (Wooden Vine Frame).
    - *Trúc Cơ:* Viền thanh đồng cổ kính (Bronze Antique Frame).
    - *Kim Đan:* Viền vàng hoàng kim lấp lánh (Golden Dragon Frame).
    - *Nguyên Anh:* Viền ngọc tím lôi quang cuộn trào (Purple Thunder Frame).
    - *Hóa Thần:* Khung bát quái thần quang chói lọi (Celestial Halo Frame).

### 2.2. Khối Thông Tin Danh Tính & Đạo Hiệu:
- Tên nhân vật hiển thị với font chữ nghệ thuật phong cách cổ phong, kèm danh hiệu tiền tố (VD: `[Thanh Phong Chân Nhân] Diệp Phàm`).
- Cảnh giới hiện tại hiển thị bằng huy hiệu thẻ bài gỗ/ngọc có khắc ấn triện đỏ.
- Hiển thị tuổi thọ / thọ nguyên dưới dạng số năm và biểu tượng đồng hồ cát linh khí.

### 2.3. Bảng Chỉ Số Sinh Mệnh (Dynamic Vital Gauges):
- Thay thế các thanh `LinearProgressIndicator` đơn sơ bằng thanh trạng thái có hiệu ứng thẩm mỹ:
  - **Khí Lực / Thể Lực (Stamina):** Thanh năng lượng vàng hổ phách có vân mây chuyển động nhẹ.
  - **Chân Nguyên / Linh Lực (Qi/Mana):** Thanh lam ngọc trong vắt tỏa ánh sáng xanh.
  - **Chiến Lực (Combat Power):** Huy hiệu thanh kiếm hoàng kim kèm con số chiến lực tổng quy đổi.
  - **Túi Linh Thạch (Spirit Stones):** Icon khối linh thạch phát quang kèm con số định dạng nghìn phẩy (VD: `1,250 💎`).

### 2.4. Trạng Thái Dị Thường / Ám Thương (Status Buffs/Debuffs):
- Hiển thị các icon nhỏ phía dưới avatar nếu nhân vật đang có trạng thái đặc biệt:
  - 💔 *Ám thương kinh mạch* (Tổn thương sau độ kiếp).
  - ⚡ *Thiên kiếp áp đỉnh* (Sắp đến ngày đột phá).
  - 🍃 *Bất động cắm rễ* (Dành cho bản thể Cây Cỏ trong Súc Sinh Đạo).
  - 🐾 *Cuồng bạo săn mồi* (Dành cho bản thể Dã Thú).

## 3. Các Bước Triển Khai (Implementation Steps)
1. Bổ sung trường `avatarUrl: String` và `realmFrameRes: String` vào `CharacterUi` trong `GameContract.kt`.
2. Trong `GameViewModel.kt`, ánh xạ tự động chân dung và khung viền khi khởi tạo nhân vật hoặc thăng đại cảnh giới.
3. Tái cấu trúc hàm `WorldTopHeader`:
   - Dùng bố cục `Row` hiện đại, đặt `Box` chứa `AsyncImage` avatar + `Image` frame lên hàng đầu.
   - Bố trí các thanh chỉ số theo lưới cân đối, bổ sung tooltip hoặc thao tác chạm vào avatar để mở trang chi tiết nhân vật toàn diện.

## 4. Tiêu Chí Nghiệm Thu (Test Criteria)
- [ ] Avatar nhân vật tải mượt mà, khung viền hiển thị tương thích hoàn hảo theo từng cảnh giới.
- [ ] Các thanh chỉ số sinh mệnh hiển thị chính xác, màu sắc hài hòa với tone nền tối (Dark MD3).
- [ ] Không bị tràn màn hình (overflow) trên các tỷ lệ màn hình điện thoại khác nhau.
