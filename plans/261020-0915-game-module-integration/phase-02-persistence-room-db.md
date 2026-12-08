# Phase 02: Bản Đồ Thủ Tục & Đồ Thị Thế Giới (Procedural Graph & Room Persistence)

## Mục tiêu
Hiện thực hóa thuật toán sinh bản đồ thủ tục **Jittered Grid** tạo ra mạng lưới 40 - 60 địa danh phân bố cân đối trên không gian ảo 1000x1000, nối các đỉnh thành đồ thị mạng lưới đường đi bằng khoảng cách Euclid, tích hợp thuật toán tìm đường ngắn nhất **A* / BFS**, và lưu trữ toàn bộ trạng thái thế giới vào Room Database phiên bản v114.

## Công việc chi tiết
1. **Thuật toán Sinh Bản Đồ Jittered Grid:**
   - Chia không gian 1000x1000 thành lưới ô vuông (VD: 8x8 ô = 64 vùng).
   - Mỗi ô rải 1 điểm ngẫu nhiên có độ lệch (Jitter Offset) để không bị cứng nhắc, tạo cảnh quan tự nhiên.
   - Ghép tên địa danh độc nhất từ `dict_locations.json` (VD: *Tuyết Mai Lâm, Cổ Ngư Trại, Hòa Ấn Huyện, Thái Bình Phủ, Vạn Kiếm Tông*).
   - Gán phân loại: Thành trì, Sơn môn tông phái, Hiểm địa rừng sâu, Động phủ di tích.
2. **Xây dựng Đồ Thị Tuyến Đường (Map Graph) & Tìm Đường:**
   - Dùng khoảng cách Euclid nối mỗi địa danh với 2 - 4 địa danh lân cận gần nhất (đảm bảo đồ thị liên thông toàn bộ, không có đảo cô lập).
   - Cài đặt thuật toán tìm đường ngắn nhất **A* / BFS**:
     - Tính toán lộ trình di chuyển giữa 2 điểm bất kỳ.
     - Tính toán chi phí thời gian (năm/tháng) và thể lực khi di chuyển.
3. **Cơ Sở Dữ Liệu Room Database v114:**
   - Định nghĩa các Entity:
     - `WorldMetaEntity`: `currentYear`, `reincarnationCount`, `karmaPoints`, `seed`.
     - `MapNodeEntity`: `nodeId`, `name`, `type`, `x`, `y`, `dangerLevel`, `neighborIdsJson`.
     - `GameEntity` (Player & NPC): Lưu sinh mệnh, cảnh giới, vị trí.
     - `RelationshipEntity`: Lưu đồ thị quan hệ sư đồ, đạo lữ, kẻ báo thù.
     - `WorldEventEntity`: Lưu sự kiện thế giới và bộ đếm ngược năm.
   - Viết `GameSaveDao` và Migration v113 -> v114 cho `AppDatabase`.
   - Cung cấp `GameRepository` hỗ trợ nạp/lưu trạng thái bất đồng bộ.
