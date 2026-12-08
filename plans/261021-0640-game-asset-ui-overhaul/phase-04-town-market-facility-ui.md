# Phase 04: Nâng Cấp Giao Diện Cứ Điểm & Phường Thị

Trạng thái: ⬜ Pending  
Phụ thuộc: Phase 01, Phase 03  

## 1. Mục Tiêu (Objective)
Đại tu giao diện tương tác Cứ Điểm / Thành Trấn (`TownInteractionBottomSheet.kt`) và Danh Sách Đồng Đạo Tu Sĩ (`NpcListBottomSheet.kt`), chuyển đổi từ danh sách nút đơn sơ thành một trung tâm đô thành tiên hiệp sống động với banner kiến trúc tráng lệ, gian hàng phường thị với icon vật phẩm phân loại phẩm cấp và chân dung NPC tu sĩ.

## 2. Yêu Cầu Thiết Kế Mỹ Thuật

### 2.1. Banner Kiến Trúc Thành Trấn (Facility Panoramic Banner):
- Đỉnh của BottomSheet hiển thị một banner toàn cảnh minh họa thành trì cổ phong hoặc sơn môn sừng sững trong sương mây.
- Tên thành trấn (VD: *Thái Diễn Tiên Thành*, *Thanh Vân Sơn Môn*) hiển thị theo phong cách thư pháp kèm quy mô thành thị (`Phồn Hoa Cực Thịnh`, `Bình Thường`, `Tàn Tích`).

### 2.2. Lưới 7 Công Trình Cứ Điểm (7 Facility Cards):
- Thay vì một danh sách dọc thô sơ với icon cửa hàng chung, chuyển sang lưới thẻ bài tương tác 2 cột:
  1. 🏮 **Dịch Trạm Thần Hành:** Xe ngựa bay / phi chu đón gió, chuyển phát phi phù.
  2. 🏪 **Vạn Bảo Phường Thị:** Các gian hàng bày bán đan dược, bảo vật, khoáng thạch.
  3. 🌿 **Linh Dược Y Quán:** Lò luyện đan tỏa khói thơm, nơi chữa trị ám thương kinh mạch.
  4. 📜 **Thiên Cơ Bảng Treo Thưởng:** Cuộn trục giấy da cừu ghi danh nhiệm vụ săn yêu thú, trừ ma vệ đạo.
  5. ⚔️ **Diễn Võ Thao Trường:** Nơi luận bàn đạo pháp, khiêu chiến NPC đồng đạo.
  6. 🍵 **Lạc Hà Trà Lâu:** Nơi nghe ngóng thiên hạ bí văn, tin tức tông môn dị bảo xuất thế.
  7. 🏰 **Thành Chủ Phủ:** Nơi giao hảo với thế lực cai quản cứ điểm.

### 2.3. Gian Hàng Phường Thị & Icon Vật Phẩm Phân Cấp (Marketplace Inventory):
- Khi chọn vào Vạn Bảo Phường Thị:
  - Mở danh mục vật phẩm dạng lưới 4 cột (Grid) với các ô vuông 64x64 dp.
  - Mỗi vật phẩm hiển thị icon chuẩn từ kho 1.210 items:
    - Bình đan dược ngọc bích, gốc nhân sâm vạn năm, thanh đoản kiếm hàn băng, ngọc bội hộ mệnh.
  - **Khung viền phẩm cấp vật phẩm (Item Rarity Borders):**
    - *Phàm phẩm:* Viền xám tro.
    - *Linh phẩm:* Viền xanh lục thanh ngọc.
    - *Bảo phẩm:* Viền lam ngọc phát sáng.
    - *Địa phẩm / Cổ bảo:* Viền tử kim quý phái.
    - *Thiên phẩm / Thần khí:* Viền hoàng kim rực rỡ kèm hiệu ứng lấp lánh (Shimmer).
  - Chạm vào vật phẩm mở hộp thoại thông tin (Tooltip / Dialog): Tên, phẩm cấp, công dụng, giá linh thạch, nút Mua / Bán.

### 2.4. Danh Sách Đồng Đạo Tu Sĩ (Npc List Sheet):
- Mỗi NPC tu sĩ tại cứ điểm có:
  - Avatar chân dung riêng biệt (Nam/Nữ tu sĩ, đạo sĩ, ma tu).
  - Tên đạo hiệu, Tông môn chủ quản, Cảnh giới tu vi và Mức độ thiện cảm/cừu hận (Tim đỏ thiện cảm hoặc Lửa đỏ Vendetta).
  - Nút tương tác nhanh: **Đàm Đạo**, **Tặng Quà**, **Mời Luận Bàn**, **Đồ Sát Đoạt Bảo**.

## 3. Các Bước Triển Khai (Implementation Steps)
1. Tạo component `FacilityCard` với banner hình ảnh, tiêu đề và mô tả ngắn.
2. Tạo component `ItemSlotView` tái sử dụng trong túi đồ nhân vật và cửa hàng phường thị.
3. Nâng cấp `TownInteractionBottomSheet.kt` hỗ trợ chuyển đổi mượt mà giữa Menu Công Trình và Màn Hình Chi Tiết Phường Thị.
4. Cập nhật `NpcListBottomSheet.kt` với danh thiếp tu sĩ trực quan.

## 4. Tiêu Chí Nghiệm Thu (Test Criteria)
- [ ] Các công trình thành trấn hiển thị bắt mắt, phân biệt rõ nét từng loại dịch vụ.
- [ ] Vật phẩm phường thị hiển thị icon sắc nét, khung phẩm cấp màu chuẩn mực.
- [ ] Danh sách NPC hiển thị avatar và huy hiệu tông môn chân thực.
