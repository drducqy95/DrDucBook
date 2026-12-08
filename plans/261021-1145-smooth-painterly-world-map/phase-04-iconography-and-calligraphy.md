# Phase 04: Phân Cấp Biểu Tượng Kiến Trúc & Thư Pháp Rực Rỡ

Status: ⬜ Pending  
Dependencies: Phase 03  

## Objective
Nâng cấp toàn bộ icon cứ điểm và kiểu chữ địa danh theo chuẩn phân cấp thị giác chuyên nghiệp của Quỷ Cốc Bát Hoang và Võ Lâm Kiếm Hiệp:
- Tông môn / Tiên phái: Nổi bật với sơn môn, chữ xanh thiên thanh viền trắng.
- Tiên thành / Vương đô: Uy nghiêm với thành quách lầu các, chữ đen/vàng kim viền sáng.
- Thôn trấn: Mái ngói ấm cúng, chữ thanh tú tao nhã.
- Hiểm địa / Yêu sào: Khí tức âm u, chữ đỏ son / tím ma mị.

## Requirements
### Functional
- [ ] **Icon Kiến Trúc Đặc Thù (Architectural Landmark Icons):**
  - Tông môn: Biểu tượng Cổng Tam Quan sơn môn tiên hiệp có mái ngói vút cong.
  - Tiên thành: Biểu tượng Tường thành cổ và Vọng Lâu nguy nga.
  - Thôn trấn: Biểu tượng Quán trọ / Thôn đình cổ kính.
  - Hiểm địa / Yêu sào: Biểu tượng Miệng hang đá / Cổ thụ quấn gai.
- [ ] **Thư Pháp Sắc Nét Chống Lóa (High-Contrast Calligraphy Text):**
  - Thiết kế `TextPaint` chuyên dụng có viền sáng (Outline stroke) hoặc bóng đổ đậm (Deep Shadow) để chữ luôn hiển thị rõ ràng 100% trên cả nền núi sẫm màu, nền biển xanh hay nền sa mạc vàng.
  - Màu sắc phân cấp rõ nét:
    - **Tông Môn:** Màu Lam Ngọc Thiên Thanh (`#00E5FF` / `#38BDF8`).
    - **Tiên Thành:** Màu Vàng Kim Hoàng Triều (`#FFD700`).
    - **Hiểm Địa:** Màu Đỏ Chu Sa / Cam Hỏa (`#F87171` / `#FB923C`).
    - **Thôn Trấn:** Màu Trắng Bạc Xuyến Chỉ (`#F1F5F9`).
- [ ] **Sương Mù Cuộn Mây Thần Thức (Rolling Cloud Fog of War):**
  - Thay thế các đốm mờ tròn lẻ tẻ bằng các dải mây trắng bồng bềnh cuộn trôi, che kín các vùng chưa mở, hé mở tự nhiên khi thần thức người chơi vươn tới.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/game/asset/GameAssetManager.kt` - Đảm bảo mapping icon kiến trúc chuẩn xác.
- `app/src/main/java/io/legado/app/ui/game/EasternWorldMapScreen.kt` - Render icon kiến trúc và hệ thống thư pháp phân màu.

## Test Criteria
- [ ] Nhìn vào bản đồ thấy ngay sự phân biệt rạch ròi giữa Tông môn, Thành trì, Thôn xóm và Hiểm địa.
- [ ] Chữ địa danh không bị chìm vào nền đất đá hay sông suối, đọc rõ ràng như trên ảnh mẫu.
