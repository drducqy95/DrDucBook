# Phase 04: Đông Phương Cổ Đại - Bể Sự Kiện, Vendetta Truy Sát & Đấu Pháp Ám Thương

## Mục tiêu
Hoàn thiện bể sự kiện thế giới cổ phong đếm ngược thời gian, cơ chế Báo thù (Vendetta) truy sát người chơi theo A*, và đấu trường chiến đấu theo lượt 4-Slot kỹ năng kèm hiệu ứng Ám thương vĩnh viễn.

## Công việc chi tiết
1. **Bể Sự Kiện Đông Phương Cổ Đại (8 Danh Mục):**
   - *Yêu thú triều*: Yêu thú Thập Vạn Đại Sơn tràn ra vây thành, đếm ngược thời gian hỗ trợ phòng thủ.
   - *Thiên địa dị tượng*: Thiên thạch vẫn thạch rơi xuống mang kim loại quý hiếm, sen tuyết ngàn năm nở rộ.
   - *Bí cảnh xuất thế*: Cổ mộ tiên nhân mở ra trong 3 năm, tu sĩ cửu châu đổ xô tranh đoạt.
   - *Đoạt bảo bị truy sát*: Nhặt được chí bảo bị thế gia / tà tu đuổi giết vạn dặm.
   - *Ma đạo huyết tế*: Tà tu đồ sát làng mạc luyện ma khí, người chơi chọn tiêu diệt tà môn hoặc bái nhập ma đạo.
   - *Thương hội đấu giá trăm năm*: Quy tụ linh bảo tại hoàng đô.
   - *Nhân duyên đạo lữ*: Gặp gỡ hồng nhan, tặng lễ vật tăng thiện cảm, kết tóc đạo lữ, song tu phá quan.
   - *Chiến tranh tông môn*: Hai đại tông môn khai chiến tranh đoạt mỏ linh thạch.
2. **Cơ Chế Báo Thù (Vendetta Engine):**
   - Khi Player giết 1 NPC:
     - Quét bảng `Relationships` tìm người thân (Sư phụ, Đạo lữ, Huynh đệ) có `affinity >= 70`.
     - Đổi cờ `vendetta_flag = true`, gán nhãn "Kẻ báo thù" (hiện icon vòng tròn đỏ chữ X trên map).
     - Mỗi bước thời gian, kẻ báo thù dùng A* bước 1 Node về phía Player.
     - Bước vào cùng Node: Kích hoạt đòn phục kích sinh tử.
3. **Đấu Pháp Theo Lượt 4-Slot Kỹ Năng (`CombatEast`):**
   - Slot 1: Khí Kỹ (Tấn công cơ bản tích lũy chân nguyên: Phi kiếm phá không, Chưởng phong).
   - Slot 2: Thân Pháp (Né đòn, tăng tốc độ: Lăng Ba Vi Bộ, Độn Thuật).
   - Slot 3: Thần Thông (Chiêu thức uy lực lớn: Vạn Kiếm Quy Tông, Cửu Thiên Lôi Đình, Huyết Sát Ma Quang).
   - Slot 4: Bí Thuật (Bảo mệnh cấm thuật: Thế Thân Phù, Huyết Độn Pháp hao tổn 30 năm thọ nguyên).
4. **Cơ Chế Ám Thương Vĩnh Viễn:**
   - Đòn chí mạng có xác suất làm đứt kinh mạch (giảm 20% linh lực tối đa), gãy xương (giảm né tránh), mù mắt (giảm chính xác).
   - Bắt buộc phải tìm thần đan tại Miếu chợ hoặc đến Y quán chữa trị dứt điểm.
5. **Chuỗi Nhân Quả Đông Phương (Causal Ripples - Gieo Nhân Gặt Quả):**
   - *Ân nghĩa trường tồn:* Cứu một phàm nhân/tán tu bần hàn $\implies$ Sau 15-20 năm hắn Trúc Cơ/Kim Đan mang linh thảo quý hiếm đến dâng tặng hoặc xả thân đỡ 1 đòn chí mạng cho Player.
   - *Oán thù sâu nặng:* Diệt tông đoạt bảo $\implies$ Sau 25 năm, đệ tử chân truyền trốn thoát thức tỉnh Thiên Linh Căn quay về tập hợp cừu gia vây sát.
   - *Tham lam hủy hoại linh khí:* Khai thác cạn kiệt mỏ linh thạch $\implies$ Sau 5 năm, linh khí vùng đất suy vi khiến yêu thú phát điên mở Yêu triều tràn vào tàn phá.
   - *Từ bi nuôi ma:* Tha mạng cho ma tu đầu hàng $\implies$ Sau 10 năm, hắn thành lập Ma môn chi nhánh và quay lại đồ sát thành trấn nơi người chơi cư ngụ.
6. **Sự Kiện Ngắt Hành Trình Dọc Đường (En-Route Interruption Events):**
   - Độn quang đại năng giao chiến làm sụp đổ thông đạo ngự kiếm.
   - Rơi vào trận pháp ảo ảnh cổ xưa vô danh giữa rừng sâu.
   - Gặp cừu nhân Vendetta đứng chặn đầu trên cầu hẹp.
