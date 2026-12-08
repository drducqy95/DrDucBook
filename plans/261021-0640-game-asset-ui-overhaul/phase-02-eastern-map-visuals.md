# Phase 02: Đại Tu Canvas Bản Đồ Sơn Thủy (Map Visuals)

Trạng thái: ⬜ Pending  
Phụ thuộc: Phase 01  

## 1. Mục Tiêu (Objective)
Nâng cấp toàn bộ trải nghiệm thị giác của `EasternMapCanvas` trong `EasternWorldMapScreen.kt` từ hình học phẳng (Flat Circles/Lines) thành một bức tranh cổ phong Thủy Mặc Sơn Thủy sống động, có kết cấu bề mặt, biểu tượng công trình rõ nét, đường đi cổ kính và hiệu ứng sương mù ma mị mà vẫn giữ vững hiệu năng 60 FPS.

## 2. Yêu Cầu Thiết Kế Mỹ Thuật

### 2.1. Nền Bản Đồ (Map Background):
- Thay thế nền đen đơn điệu bằng kết cấu xuyến chỉ cổ đại (Parchment Paper Texture).
- Vẽ các lớp mực loang (ink mist washes) tạo cảm giác núi non mờ ảo phía xa theo phong cách hội họa Tống triều.

### 2.2. Lộ Tuyến Kết Nối (Paths & Splines):
- Các tuyến đường kết nối không còn là đường thẳng đơn sơ:
  - Thêm hiệu ứng nét cọ thư pháp (Calligraphy Stroke / Dashed Ink).
  - Lộ trình người chơi đang di chuyển (Movement Path) phát sáng ánh vàng chân nguyên (Golden Qi Glow) với đường cong uốn lượn mượt mà.

### 2.3. Cứ Điểm Sơn Môn & Thành Trấn (Node Sprites):
- Không còn chỉ là các vòng tròn màu trơn!
- Mỗi cứ điểm được vẽ bằng **Sprite Icon đặc trưng**:
  - **Tông Môn Cổ Phái (Sect):** Ngôi đình tiên hiệp, mái ngói cong cổ kính với cờ phướn tung bay.
  - **Tiên Thành Phồn Hoa (City/Town):** Cổng thành sừng sững, lầu gác nguy nga.
  - **Động Phủ / Linh Thạch Quặng (Cave/Mine):** Hang đá phát sáng linh quang.
  - **Cấm Địa / Yêu Thú Sào Huyệt (Forbidden Zone):** Đầu lâu hắc ám hoặc xoáy lốc huyết lôi.
- Vòng viền cấp bậc hiểm họa (Danger Ring) bằng ánh sáng dạ quang tương ứng (Lam/Lục/Hoàng/Hồng quang).

### 2.4. Điểm Đánh Dấu Người Chơi (Player Pawn & Aura):
- Vị trí hiện tại của người chơi có biểu tượng **Chân Linh Phi Kiếm** hoặc **Hình tượng Tu Sĩ Tọa Thiền** thu nhỏ với vòng hào quang Thái Cực xoay nhẹ.
- Hiệu ứng nhấp nháy êm dịu (Breathing Aura Glow) giúp người chơi nhận biết vị trí lập tức.

### 2.5. Tối Ưu Hiệu Năng Vòng Lặp Vẽ (Zero Allocations):
- Tải trước (Pre-decode) các Bitmap một lần duy nhất khi khởi tạo Canvas bằng `remember`.
- Không tạo mới đối tượng `Paint`, `Path`, `Offset` bên trong `DrawScope`. Sử dụng `drawWithCache` và `drawImage` có tỉ lệ chuẩn.

## 3. Các Bước Triển Khai (Implementation Steps)
1. Trong `EasternWorldMapScreen.kt`, nâng cấp hàm `EasternMapCanvas`:
   - Nạp bitmap `bg_eastern_parchment` và các node sprite từ `GameAssetManager`.
   - Cập nhật nhánh vẽ `NodeFogState`:
     - `HIDDEN`: Đám mây sương mù bao phủ cuồn cuộn với ký tự phong ấn mờ.
     - `REVEALED`: Node mờ mờ với icon dấu chấm hỏi hoặc bóng mờ công trình.
     - `VISITED`: Vẽ trọn vẹn icon công trình, huy hiệu thế lực và tên cứ điểm bằng chữ Hán-Việt sắc nét.
2. Nâng cấp các nút điều khiển thu phóng (Zoom & Pan Controls):
   - Thay thế các nút hình tròn xám hiện tại bằng con dấu ấn triện đỏ (Red Seal Stamp) hoặc la bàn đồng cổ.

## 4. Tiêu Chí Nghiệm Thu (Test Criteria)
- [ ] Bản đồ hiển thị nền giấy xuyến chỉ phong nhã, các cứ điểm có icon tông môn / thành trì rõ nét.
- [ ] Thao tác Pan (kéo) và Pinch Zoom (thu phóng) đạt 60 FPS mượt mà trên thiết bị và giả lập.
- [ ] Không có giật lag hay crash do tràn bộ nhớ (OOM).
