# Phase 11: Màn Hình Luân Hồi 6 Cõi, Chọn Kiếp Đầu & Chuyển Sinh Ngẫu Nhiên

## Mục tiêu
Xây dựng giao diện tạo Chân Linh kiếp đầu tiên với quyền tự chọn 1 trong 3 vũ trụ ban đầu, màn hình Văn bia Tọa hóa tổng kết cuộc đời, cơ chế tính Điểm Luân Hồi, cửa hàng Thiên Phú Đầu Thai, và thuật toán Chuyển Sinh Ngẫu Nhiên vào cả 6 vũ trụ từ kiếp thứ 2 trở đi.

## Công việc chi tiết
1. **Giao Diện Bản Đồ Đa Vũ Trụ Khởi Đầu (`MultiverseMandalaCanvas` & `GenesisScreen`):**
   - Chỉ xuất hiện khi người chơi tạo save game mới (Kiếp thứ 1).
   - Hiển thị Bản đồ Vòng tròn Đa Vũ Trụ Mandala (6 cõi tách rời, kết nối bằng dải mây mù tinh vân):
     - 3 Vũ trụ ban đầu hiển thị rõ nét:
       - 🏯 **Đông Phương Cổ Đại** (Sơn thủy hữu tình, mây trắng thủy mặc, đỉnh núi tiên môn)
       - 🏰 **Tây Phương Cổ Đại** (Lâu đài Gothic sừng sững, giáo đường đá trung cổ)
       - 🚀 **Hiện Đại Tinh Tế** (Thành phố Cyberpunk thẳng đứng, đèn Neon rực rỡ, bệ phóng cơ giáp)
     - 3 Vũ trụ cấp cao bị **che phủ hoàn toàn bằng lớp sương mù trắng xóa dày đặc (White Fog of Mystery)**:
       - 🌌 **Hồng Hoang Khai Thiên** (Bị sương trắng phủ kín, không thông tin)
       - 🐙 **Cthulhu & Vực Thẳm** (Bị sương trắng phủ kín, không thông tin)
       - ⚔️ **Warhammer Hắc Ám** (Bị sương trắng phủ kín, không thông tin)
   - **Cơ chế tương tác:**
     - *Single click / Tap:* Focus vũ trụ, quay kim Thái Cực ở tâm về phía vùng đó, phát sáng viền hào quang, mở Thẻ Tóm Tắt (Universe Lore Card) ở đáy. Nhấp vào vùng sương mù trắng sẽ hiện thông báo phù văn phong ấn: "Chưa mở khóa - Cần luân hồi kiếp sau".
     - *Double click / Double tap:* **Xác nhận chọn vũ trụ khởi sinh cho Kiếp thứ 1!** Kích hoạt hoạt ảnh mây mù tinh vân rẽ đôi, camera zoom sâu vào trung tâm cảnh quan vũ trụ đó, chuyển sang màn hình phân bổ 10 điểm Tiên Thiên Khí Vận & chọn xuất thân căn cốt.
2. **Màn Hình Luân Hồi & Văn Bia Tọa Hóa (`ReincarnationScreen.kt`):**
   - Thiết kế trang nghiêm toàn màn hình:
     - Biểu tượng con dấu đỏ **Đạo (道)** ở đỉnh trang.
     - Khung văn bia tổng kết cuộc đời ghép từ `lifeLogs` (năm sinh, năm mất, số năm tu hành, cảnh giới tối cao đạt được, chiến tích lẫy lừng, nguyên nhân tử vong).
     - Quy đổi toàn bộ thành tựu kiếp này ra **Điểm Luân Hồi (Karma Points)**.
3. **Cửa Hàng Thiên Phú Đầu Thai (Samsara Perk Shop):**
   - Cho phép người chơi dùng Điểm Luân Hồi mua các đặc quyền:
     - *Buff vĩnh viễn cho Chân Linh*: Giữ lại 1 phần ký ức công pháp, tăng 10% tốc độ tu luyện mọi kiếp, tăng tỷ lệ ngộ đạo.
     - *Buff cho kiếp kế tiếp*: Mang theo 1 báu vật gia truyền, sinh ra trong gia tộc hào môn quyền quý, miễn nhiễm 1 lần tẩu hỏa nhập ma.
     - *Đặc quyền Tiên Thiên Cấp Cao*: Nếu kiếp trước đạt cấp Tiên Nhân / Chân Thần (Tier 6 trở lên), có thể đổi Đạo Quả lấy Tiên Cốt bẩm sinh, Thần Hỏa hộ thể hoặc Khung xương Cơ giáp cổ xưa.
4. **Thuật Toán Luân Hồi Ngẫu Nhiên & Mở Khóa Cõi Cao Cấp (Kiếp 2+):**
   - Khi người chơi bấm nút **[Luân Hồi Chuyển Thế]**:
     - Thế giới cũ tự động chạy ngầm 30 năm (lịch sử tiếp diễn, NPC tưởng niệm hoặc chia cắt di sản).
     - Hệ thống **tự động bốc thăm ngẫu nhiên** đưa Chân Linh vào 1 trong toàn bộ 6 vũ trụ:
       - 1. Đông Phương Cổ Đại
       - 2. Tây Phương Cổ Đại
       - 3. Hiện Đại Tinh Tế
       - 4. **Hồng Hoang Khai Thiên** (Vũ trụ thần thoại sơ khai, Tiên Ma đại chiến)
       - 5. **Cthulhu** (Vũ trụ kinh dị cổ xưa, điểm Sanity, Cổ Thần)
       - 6. **Warhammer** (Vũ trụ chiến tranh tàn khốc, không gian Warp)
     - **Tỷ lệ phá giải sương trắng cõi cao cấp:** Gia tăng mạnh theo số kiếp luân hồi, tổng điểm Luân Hồi và cấp cảnh giới đạt được ở kiếp trước (Đạt Tier 5 Hóa Thần hoặc Tier 6 Chân Tiên/Chân Thần sẽ mở khóa vĩnh viễn quyền chuyển sinh vào Hồng Hoang / Cthulhu / Warhammer).
     - **Chân Linh Đại La Bất Diệt (Tier 8):** Người chơi đạt cấp bậc Thánh Nhân/Đại La sẽ tự do chọn lựa cõi chuyển sinh mà không cần quay số ngẫu nhiên.
