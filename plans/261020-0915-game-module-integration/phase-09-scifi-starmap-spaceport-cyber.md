# Phase 09: Hiện Đại Tinh Tế - Tinh Đồ Vũ Trụ, Trạm Không Gian & Cảng Cyberport 7 Lựa Chọn

## Mục tiêu
Hoàn thiện bản đồ tinh đồ vũ trụ liên hành tinh, danh sách các trạm không gian và đô thị Cyberpunk, cùng hộp thoại tương tác Cảng Vũ Trụ 7 lựa chọn chuẩn Sci-Fi RPG.

## Công việc chi tiết
1. **Từ Điển Địa Danh & Tên Gọi Tinh Tế (`dict_locations_scifi.json`, `dict_names_scifi.json`):**
   - Tên người: *Nova, Jax, Vex, Cipher, Raven-07, Elena, Thorne, Kaelen, Lyra, Deckard...*
   - Tên cơ giáp / Chiến hạm: *Gungnir-X, Hyperion, Void Stalker, Aegis Titan, Eclipse Zero, Dreadnought...*
   - Địa danh: Tiền tố (*Neo, Cyber, Quantum, Astro, Titan, Void, Helix, Solar...*) + Hậu tố (*Station, Port, City, Colony, Nexus, Sector, Outpost, Hub...*).
     - *Trạm Không Gian Tân Eden (New Eden Station)*
     - *Cảng Tinh Vân Orion (Orion Nebula Port)*
     - *Đô Thị Cyberpunk Neon District*
     - *Pháo Đài Tiểu Hành Tinh Titan (Titan Outpost)*
     - *Vành Đai Quặng Sao Chổi Kuiper*
2. **Bản Đồ Tinh Đồ Vũ Trụ Jittered Grid & Rải Địa Hình Tinh Tế:**
   - 40-60 Node tinh hệ phân bổ theo 4 cấp nguy hiểm:
     - 14 Trạm Không Gian Liên Bang & Đô Thị Cyberpunk an toàn (Cấp 1 - An toàn).
     - 12 Vành đai khai khoáng tiểu hành tinh, trạm chuyển tiếp nhiên liệu (Cấp 2 - Ngoại vi).
     - 18 Không gian sâu không trọng lực, vành đai phóng xạ, nghĩa địa chiến hạm (Cấp 3 - Hiểm địa).
     - 10 Tinh cầu mẹ Trùng Tộc, hố đen siêu khối lượng, tàn tích nền văn minh Cổ xưa (Cấp 4 - Cực hiểm).
   - Màn sương bão từ trường (Cosmic Magnetic Storm Fog of War) che phủ các vùng không gian chưa lập bản đồ.
   - **Tiến hóa tuyến tính địa hình Tinh Tế theo thời gian:**
     - *Cạn kiệt mỏ khoáng Plasma:* Vành đai quặng tiểu hành tinh sau các chu kỳ khai thác công nghiệp sẽ cạn kiệt, biến thành trạm bỏ hoang (`ABANDONED_STATION`).
     - *Chiến tranh Tập đoàn & Sụp đổ cảng:* Các Mega-Corp tranh giành thuộc địa có thể ném bom nguyên tử / pháo hạt nhân hủy diệt một trạm không gian thành đống sắt vụn trôi dạt.
     - *Trùng tộc mở rộng tổ kén:* Nếu sào huyệt Trùng tộc không bị quét sạch, sau mỗi 10 năm sẽ phóng kén bào tử sang lây nhiễm và phong tỏa các trạm không gian lân cận.
3. **Cơ Chế Di Chuyển Double-Click & Bước Nhảy Hyperlane:**
   - Single click: Hiển thị tuyến đường Hyperlane màu xanh Neon Cyberpunk, tính toán số ngày bay, tiêu hao năng lượng Plasma và dưỡng khí.
   - Double click: Khởi động động cơ bước nhảy FTL! Mech/Chiến hạm di chuyển theo lộ trình A*.
   - Dừng ngắt khẩn cấp khi: Cạn năng lượng plasma (trôi dạt vô định), cạn thọ nguyên do đột biến gen quá tải, gặp bão bức xạ mặt trời hoặc bị hạm đội hải tặc phục kích.
4. **Hộp Thoại Tương Tác Cảng Vũ Trụ 7 Lựa Chọn (`TownSciFiSheet`):**
   - **1. Trạm Nạp & Sửa Chữa (Mech Dock / Repair Bay):** Nạp đầy bình plasma, sửa chữa vỏ giáp hư hại, hạ nhiệt động cơ.
   - **2. Chợ Đen Cyberware (Black Market - 4 Tabs):**
     - *Mua linh kiện*: Mua chip não, súng plasma, bình ức chế đột biến gen.
     - *Bán phế liệu*: Thanh lý lõi máy móc của hải tặc không gian, quặng thô.
     - *Đấu giá*: Đấu giá bản vẽ Mech cổ đại (Precursor Blueprints).
     - *Ký gửi*: Giao dịch công nghệ với các phi hành đoàn khác.
   - **3. Quầy Tuyển Dụng Lính Đánh Thuê (Mercenary Hub):** Thuê phi công yểm trợ, lập hạm đội khai hoang.
   - **4. Bệnh Viện Cấy Ghép Sinh Học (Cybernetic Clinic):** Cấy ghép chip thần kinh, trị liệu suy thoái gen, sửa chi thể hỏng.
   - **5. Sàn Giác Đấu Mech Ngầm (Underground Mech Arena):** Đưa Mech lên lôi đài tỷ thí, đặt cược tín dụng (Credits).
   - **6. Văn Phòng Tập Đoàn / Liên Bang (Corporate HQ):** Nhận tài trợ công nghệ, thăng cấp hàm sĩ quan quân đội.
   - **7. Bảng Tiền Thưởng Thợ Săn Tinh Tú (Bounty Board):** Nhận lệnh truy nã hải tặc không gian, tiêu diệt mẫu vật Trùng Tộc đột biến.
