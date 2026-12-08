# Phase 04: Sự Kiện Thế Giới, Bộ Lọc Nhật Ký & Thành Trấn 7 Lựa Chọn

## Mục tiêu
Xây dựng hệ thống sự kiện ngẫu nhiên có đếm ngược thời gian, bộ lọc thông tin thông minh cho bảng Nhật ký (Log Filter), hộp thoại tương tác Thành trấn 7 lựa chọn chuẩn MUD, và Đấu trường chiến đấu theo lượt 4-slot kỹ năng kèm Ám thương vĩnh viễn.

## Công việc chi tiết
1. **Hệ Thống Sự Kiện Thế Giới (`Active_World_Events`):**
   - Mỗi năm có xác suất xuất hiện sự kiện gắn vào một Node cụ thể kèm bộ đếm ngược `remaining_years`:
     - *Yêu thú triều ở Tuyết Mai Lâm (còn 4.4 năm)*
     - *Huyết nguyệt ma quang ở Cổ Ngư Trại*
     - *Ma tu tàn sát ở Hòa Ấn Huyện*
     - *Thương hội đấu giá trăm năm tại Thái Bình Phủ*
   - `Template_Renderer`: Ghép mẫu câu từ `text_templates.json`, tô màu nổi bật cho tên địa danh, NPC, báu vật.
2. **Bộ Lọc Thông Tin Nhật Ký (`LogFilter`):**
   - Ngăn tràn ngập thông tin từ 200 NPC: Chỉ đẩy vào bảng Nhật ký các tin tức:
     - Biến động thế giới quy mô lớn (Đại biến, Bí cảnh xuất thế).
     - Sự kiện xảy ra tại Node mà Player đang đứng hoặc các Node lân cận kề bên.
     - Tin tức liên quan trực tiếp đến các NPC nằm trong danh bạ **Nhân mạch** của Player (Sư phụ, Đạo lữ, Kẻ báo thù).
3. **Hộp Thoại Tương Tác Thành Trấn 7 Lựa Chọn (`TownInteractionSheet.kt`):**
   - Mở BottomSheet khi người chơi đến Thành trì:
     - 1. Thăm hỏi dân chúng & đệ tử (hỏi thăm phong thổ, kỳ ngộ ẩn).
     - 2. Trà lâu nghe ngóng tin tức (bí cảnh, đấu giá, cừu nhân).
     - 3. Khách điếm nghỉ ngơi (hồi phục thể lực).
     - 4. Miếu chợ (4 Tabs: Thu mua đan dược/phù lục, Bán ra thanh lý, Đấu giá định kỳ, Ký gửi vật phẩm).
     - 5. Sòng bạc thử vận may khí vận.
     - 6. Y quán trị liệu nội thương / ám thương.
     - 7. Bảng treo thưởng trảm yêu trừ ma nhận linh thạch.
4. **Đấu Trường Chiến Đấu Theo Lượt (`CombatArenaSheet.kt`):**
   - 4-Slot Kỹ Năng: Khí Kỹ (cơ bản), Thân Pháp (né tránh), Thần Thông (uy lực lớn), Bí Thuật (bảo mệnh/cấm thuật).
   - Cơ chế **Ám thương vĩnh viễn**: Đòn chí mạng có tỷ lệ gây tàn phế kinh mạch, giảm vĩnh viễn chỉ số nếu không đến Y quán chữa trị.
