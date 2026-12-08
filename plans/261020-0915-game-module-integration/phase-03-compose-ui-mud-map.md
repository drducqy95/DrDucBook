# Phase 03: Quần Thể 200 NPC Tự Trị & Cơ Chế Báo Thù (Autonomous NPC & Vendetta)

## Mục tiêu
Tạo ra một thế giới tu tiên sống động tự vận hành độc lập ngay cả khi người chơi đứng yên, với quần thể 200 NPC có tính cách riêng, tự tu luyện, đột phá, tọa hóa khi hết thọ nguyên, và cơ chế Báo thù (Vendetta) truy sát người chơi theo đường đi ngắn nhất trên đồ thị bản đồ.

## Công việc chi tiết
1. **Khởi Tạo Quần Thể NPC (`spawn_initial_npcs`):**
   - Sinh 200 NPC rải đều vào các thành trì và môn phái theo tỷ lệ kim tự tháp:
     - Luyện Khí: 65% (130 người)
     - Trúc Cơ: 25% (50 người)
     - Kết Đan: 8% (16 người)
     - Nguyên Anh: 2% (4 người)
   - Tự động sinh mạng lưới quan hệ ban đầu: Sư đồ, Đạo lữ, Huynh đệ đồng môn, Kẻ thù truyền kiếp trong bảng `Relationships`.
2. **Vòng Lặp Mô Phỏng Thế Giới (`world_tick`):**
   - Mỗi khi người chơi tiêu tốn thời gian (Tu luyện 1 năm, Di chuyển mất 2 tháng...):
     - Duyệt qua toàn bộ 200 NPC:
       - Tăng tuổi thọ -> Nếu `age >= maxLifespan`, kích hoạt **NPC Tọa hóa**: NPC chết đi để lại Động phủ vô chủ / Di tích trên bản đồ để người chơi hoặc NPC khác đến khai quật.
       - Tăng Exp -> Đủ điều kiện thì tự roll xúc xắc đột phá cảnh giới mới.
       - Quyết định hành vi theo Tính cách (`Personality`): Bế quan, di chuyển sang Node bên cạnh, giao lưu tặng quà, hoặc tỷ thí võ nghệ.
3. **Cơ Chế Báo Thù (Vendetta Engine):**
   - Khi NPC A bị Player giết trong chiến đấu:
     - Quét bảng `Relationships` tìm tất cả những người có `affinity >= 70` với A (Sư phụ, Đạo lữ, Huynh đệ).
     - Đổi trạng thái quan hệ của họ sang `Kẻ báo thù` (`vendetta_flag = true`), cừu hận đẩy lên mức tối đa `-100`.
     - Mỗi `world_tick`, các Kẻ báo thù này sẽ dùng A* tìm đường ngắn nhất tiến 1 Node về phía tọa độ hiện tại của Player.
     - Khi Kẻ báo thù bước vào cùng Node với Player -> Kích hoạt đòn phục kích / khiêu chiến bất ngờ!
