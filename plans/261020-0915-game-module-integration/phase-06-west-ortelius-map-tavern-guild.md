# Phase 06: Tây Phương Cổ Đại - Địa Đồ Ortelius, Lâu Đài & Tavern Adventurer Guild

## Mục tiêu
Hoàn thiện bản đồ vẽ tay phong cách Ortelius 1570, danh sách địa danh Âu cổ, và hộp thoại tương tác Thành trì 7 lựa chọn chuẩn Medieval RPG cho vũ trụ Tây phương cổ đại.

## Công việc chi tiết
1. **Từ Điển Tên Người & Địa Danh Âu Cổ (`dict_locations_west.json`, `dict_names_west.json`):**
   - Tên người: *Arthur, Roland, Valerius, Morgana, Elric, Beatrice, Galahad, Yvaine, Alistair...*
   - Họ tộc: *Von Eisenburg, Silvergard, Ravenscroft, Blackwood, Montclair, Winterfell...*
   - Địa danh: Tiền tố (*Silver, Iron, Raven, Dragon, Holy, Shadow, Frost...*) + Hậu tố (*burg, ford, hold, dale, gard, port, spire, keep, haven...*).
2. **Bản Đồ Phong Cách Giấy Da Cừu Ortelius & Rải Địa Hình Tây Phương:**
   - 40-60 Node bản đồ Tây phương theo 4 cấp nguy hiểm:
     - 14 Lâu đài Lãnh chúa & Thành phố pháo đài tường đá kiên cố (Cấp 1 - An toàn).
     - 12 Tu đạo viện cô tịch & Thị trấn mỏ khoáng/Làng nghề (Cấp 2 - Ngoại vi).
     - 18 Rừng rậm hắc ám, Đầm lầy phù thủy, Hầm ngục cổ xưa (Cấp 3 - Hiểm địa).
     - 10 Hang ổ rồng lửa, Cấm địa Huyết tộc, Tháp Ma vương (Cấp 4 - Cực hiểm).
   - Lớp sương mù sương độc (Miasma Fog of War) bao phủ các vùng chưa thám hiểm.
   - **Tiến hóa tuyến tính địa hình Tây Phương theo thời gian:**
     - *Xung đột thái ấp quý tộc:* Sau các năm chiến tranh phong kiến, các lãnh chúa có thể chiếm đóng lẫn nhau, chuyển giao chủ quyền lâu đài hoặc thiêu hủy thành quách thành tàn tích hoang tàn (`RUINS`).
     - *Dịch hạch & Lời nguyền:* Một thị trấn có thể bị dịch bệnh bùng phát biến thành "Thành phố ma" bị Tòa thánh phong tỏa cách ly trong 5-10 năm.
     - *Rồng thức tỉnh:* Hang rồng sau chu kỳ 50 năm ngủ say sẽ thức tỉnh, thiêu rụi các khu rừng và làng mạc trong bán kính 3 nodes lân cận.
3. **Cơ Chế Di Chuyển Double-Click & Lộ Trình Hành Quân Tây Phương:**
   - Single click: Hiển thị đường A* màu bạc hiệp sĩ, tính toán số ngày đường cưỡi ngựa, tiêu hao thể lực và khẩu phần lương khô (Rations).
   - Double click: Khởi hành phi ngựa! Nhân vật di chuyển tuần tự từng node.
   - Dừng ngắt khẩn cấp khi: Cạn thọ nguyên (già yếu tử trận), cạn kiệt thể lực/bị thương nặng, bị phục kích bởi sơn tặc/quái thú rừng rậm, hoặc cầu bắc qua sông bị phá hủy.
4. **Hộp Thoại Tương Tác Thành Lũy 7 Lựa Chọn (`TownWestSheet`):**
   - **1. Tửu quán (Tavern / Inn):** Uống bia ale, nghe người hát rong ngâm thơ, nghe lỏm tin tức bí mật, thuê phòng nghỉ.
   - **2. Hiệp Hội Thám Hiểm (Adventurer Guild):** Nhận nhiệm vụ săn quái vật, giải cứu thôn trang, thăng hạng đồng/bạc/vàng.
   - **3. Thánh Đường (Cathedral / Church):** Cầu nguyện nhận thánh ân, giải lời nguyền ma thuật, chữa trị ám thương.
   - **4. Khu Chợ Phiên (Market Bazaar - 4 Tabs):**
     - *Mua hàng*: Mua dược tễ, cuộn giấy phép (Scrolls), bánh mì lương khô.
     - *Bán ra*: Thanh lý nanh vuốt quái vật, giáp rách.
     - *Đấu giá*: Đấu giá tạo tác ma pháp cổ vật (Relics).
     - *Ký gửi*: Giao thương buôn bán với người chơi/NPC khác.
   - **5. Lò Rèn (Blacksmith Forge):** Sửa chữa độ bền giáp trụ, rèn đúc vũ khí mới, khảm nạm đá ma thuật.
   - **6. Phủ Lãnh Chúa (Castle Keep):** Tiếp kiến quý tộc, yết kiến nhà vua, nhận tước vị hiệp sĩ.
   - **7. Đấu Trường Giác Đấu (Gladiator Arena):** Tỷ thí kiếm thuật, đặt cược kiếm kim tệ.
