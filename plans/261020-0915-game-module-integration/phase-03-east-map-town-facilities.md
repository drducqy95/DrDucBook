# Phase 03: Đông Phương Cổ Đại - Bản Đồ Thủy Mặc & Thành Trấn 7 Lựa Chọn

## Mục tiêu
Hoàn thiện bản đồ địa hình thủy mặc cổ phong 40-60 địa danh, lớp sương mù trắng thần thức (Fog of War), và hộp thoại tương tác Thành trấn 7 lựa chọn chuẩn MUD cho vũ trụ Đông phương cổ đại.

## Công việc chi tiết
1. **Từ Điển Địa Danh & NPC Hán-Việt (`dict_locations_east.json`, `dict_names_east.json`):**
   - Tiền tố: *Tuyết, Ngân, Tử Liễu, Cổ Ngư, Thanh Mao, Vạn Kiếm, Cửu U, Thái Bình, Huyền Không...*
   - Hậu tố: *Thành, Trấn, Trại, Phủ, Đô, Cốc, Lâm, Phong, Tông, Sơn, Môn, Động, Uyển...*
   - Danh sách 500 họ tên cổ phong, đạo hiệu, phong hào đại năng.
2. **Bản Đồ Thủy Mặc Jittered Grid & Rải Địa Hình Tiên Hiệp:**
   - 40-60 Node phân bổ tự nhiên theo 4 cấp nguy hiểm:
     - 15 Thành trì phàm trần / Phường thị tu chân (Trung tâm giao thương, an toàn).
     - 12 Sơn môn tông phái (Chính đạo thanh tu, Ma đạo u ám).
     - 18 Hiểm địa rừng sâu / Bãi tha ma cổ / Đầm lầy yêu thú / Mỏ linh thạch.
     - 10 Động phủ vô chủ / Di tích bí cảnh thượng cổ.
   - Sương mù trắng thần thức (Fog of War): Ô chưa khám phá bị mây mù che phủ, tu sĩ bước đến đâu thần thức mở rộng đến đó.
   - **Tiến hóa tuyến tính địa hình Đông Phương theo thời gian:**
     - *Linh mạch thăng trầm:* Mỏ linh thạch sau khi bị người chơi và NPC khai thác sẽ cạn kiệt thành mỏ hoang; sau mỗi 60 năm chu kỳ Giáp Tý có xác xuất bộc phát địa mạch sinh ra mỏ cực phẩm mới.
     - *Tông môn thịnh suy:* Tông môn có đệ tử tử trận nhiều sẽ suy vong thành hoang phế, bị Ma tu tràn vào chiếm cứ hoặc đổi chủ quản.
     - *Yêu triều khuếch trương:* Nếu yêu thú tại Đầm lầy không bị tiễu trừ, sau 15 năm sẽ tràn sang chiếm các thôn trấn lân cận.
3. **Cơ Chế Di Chuyển Double-Click & Điều Khiển Đồ Thị Đông Phương:**
   - Single click: Hiện đường hoàng kim A*, tính toán số dặm ngự kiếm phi hành, số tháng tiêu tốn, và lượng Linh khí/Đan dược cần dùng.
   - Double click: Ngự kiếm/Độn hành di chuyển! Tiêu hao thể lực và thọ nguyên theo từng trạm.
   - Dừng ngắt khẩn cấp khi: Cạn thọ nguyên (sắp đại hạn), cạn thể lực, gặp yêu thú chặn đường hoặc Kẻ Báo Thù phục kích.
4. **Hộp Thoại Tương Tác Thành Trấn 7 Lựa Chọn (`TownEastSheet`):**
   - **1. Thăm hỏi dân chúng:** Gặp gỡ phàm nhân, đệ tử du hành, nghe phong thổ, kích hoạt kỳ ngộ ẩn.
   - **2. Trà lâu:** Uống trà ngóng tin tức giang hồ, tin đấu giá hội, bí cảnh di tích xuất thế.
   - **3. Khách điếm:** Thuê phòng nghỉ ngơi (tiêu hao ngân lượng, hồi 100% thể lực).
   - **4. Miếu chợ / Phường thị (4 Tabs):**
     - *Thu mua*: Mua đan dược (Trúc Cơ Đan, Hồi Khí Đan), bùa định thân, dược liệu.
     - *Bán ra*: Thanh lý chiến lợi phẩm, khoáng thạch.
     - *Đấu giá*: Đấu giá linh bảo quý hiếm định kỳ mỗi 3 năm.
     - *Ký gửi*: Ký gửi vật phẩm để NPC mua lại.
   - **5. Sòng bạc / Đấu trường cược:** Thử vận may tiên thiên khí vận lấy linh thạch.
   - **6. Y quán:** Trị liệu các loại nội thương, gãy kinh mạch, trúng độc yêu thú.
   - **7. Bảng treo thưởng:** Nhận nhiệm vụ diệt yêu, thu thập linh thảo nhận linh thạch và công đức.
