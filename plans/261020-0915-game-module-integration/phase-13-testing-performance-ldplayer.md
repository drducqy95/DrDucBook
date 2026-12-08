# Phase 13: Test Suite Toàn Diện 100 Năm, Tối Ưu 60 FPS & Kiểm Thử LDPlayer 9

## Mục tiêu
Kiểm thử tự động toàn diện mô phỏng 100 năm liên tục cho cả 3 vũ trụ ban đầu, kiểm tra chuỗi luân hồi ngẫu nhiên qua các kiếp, tối ưu hóa hiệu năng render 60 FPS, và tiến hành kiểm thử khói (smoke test) thực tế trên trình giả lập LDPlayer 9.

## Công việc chi tiết
1. **Bộ Unit Test Suite Toàn Diện (JVM Local):**
   - `CoreQuadEngineTest`:
     - `OrganicTerrainEngineTest`: Rải 50 nodes Poisson Disc bảo đảm khoảng cách tối thiểu $\ge 65$ units, Gabriel Graph liên thông $100\%$, Catmull-Rom spline nội suy mượt mà không góc gấp.
     - `TemporalNpcLifeEngineTest`: Chạy 1.200 ticks rời rạc (100 năm), xác minh 2-Tier LOD vận hành chuẩn xác (Active NPC chạy Utility AI chi tiết, Dormant NPC cập nhật thống kê vĩ mô, RAM tiêu thụ $\le 80$ MB).
     - `TieredCausalEngineTest`: Phân loại 5 Tiers event pool; gieo mầm `CausalSeed` ở năm $T$ với độ trễ 15 năm, xác nhận đúng năm $T+15$ sự kiện hệ quả phát tác vào nhật ký thế giới.
     - `CultivationMathEngineTest`: Đột phá 1.000 lần thử nghiệm bám sát xác suất $P_{success}$; kiểm tra khấu trừ thọ nguyên khi thất bại và kích hoạt Tọa hóa khi thọ nguyên $\le 0$.
   - `CrossRealmAlignmentAndEpochTest`:
     - Kiểm thử phân cấp chiến lực UCPT Tier 0–8: Xác nhận thực thể Tier 1 (Luyện Khí) thắng phàm nhân Tier 0 với tỷ lệ $\ge 98\%$; kiểm tra Tiên Nhân / Chân Thần (Tier 6–8) sở hữu thọ nguyên vạn niên và Thần Quốc.
     - Kiểm thử dao động Kỷ nguyên: Kích hoạt Mạt Pháp (`QI_DROUGHT`) xác nhận Tiên Đạo suy giảm 70% tốc độ tu luyện trong khi Võ Đạo và Thần Đạo ít bị ảnh hưởng; kích hoạt Bão Từ Trường xác nhận Mech bị tê liệt.
   - `MovementAndHaltTest`:
     - Kiểm thử Double-Click tìm đường A*, khấu trừ thể lực và thọ nguyên theo từng bước, xác nhận dừng ngắt khẩn cấp ngay khi gặp 4 điều kiện (Hết thọ nguyên, Kiệt sức, Gặp biến cố/Vendetta, Bị phong tỏa).
   - `MultiverseProgressionTest`:
     - Kiểm thử logic tăng trưởng, đột phá và thọ nguyên của cả 3 vũ trụ: Tiên hiệp (Đông phương), Kỵ sĩ/Ma pháp (Tây phương), Cơ giáp/Dị năng (Hiện đại tinh tế).
   - `SimulationCenturyTest (Mô phỏng 100 năm)`:
     - Chạy mô phỏng 100 năm (1.200 lượt tháng) không đồ họa cho cả 3 vũ trụ:
     - Xác nhận 200 NPC trong mỗi vũ trụ tự động tu luyện, đột phá, tọa hóa / tử trận, không bị rò rỉ bộ nhớ hoặc lỗi null.
   - `VendettaPathfindingTest`:
     - Kiểm thử cơ chế truy sát của Kẻ báo thù: Đảm bảo kẻ thù luôn tìm đúng đường đi ngắn nhất (A*) và áp sát người chơi chính xác qua các Node đồ thị.
   - `SamsaraRandomizationTest`:
     - Kiểm thử 1.000 lượt chuyển thế luân hồi từ kiếp 2 trở đi: Xác nhận thuật toán phân bổ ngẫu nhiên đúng xác suất vào 6 vũ trụ (*Đông phương, Tây phương, Tinh tế, Hồng Hoang, Cthulhu, Warhammer*).
   - `RoomMultiUniverseMigrationTest`:
     - Kiểm thử ghi và đọc trạng thái thế giới của nhiều vũ trụ trên Room Database schema v114.
2. **Tối Ưu Hóa Hiệu Năng & Bộ Nhớ (Mobile 60 FPS):**
   - Kiểm soát Recomposition trong Compose: Sử dụng `@Stable`, `@Immutable`, và `ImmutableList`.
   - Sử dụng `drawWithCache` cho toàn bộ các Canvas bản đồ, không cấp phát bộ nhớ mới trong từng frame vẽ.
   - Tải tài nguyên hình ảnh (Icon, Sprite) qua Coil `ImageLoader` với chính sách LRU cache bộ nhớ nghiêm ngặt.
3. **Kiểm Thử Khói Thực Tế Trên LDPlayer 9 (`127.0.0.1:5555`):**
   - Biên dịch debug APK: `./gradlew.bat assembleAppDebug`.
   - Cài đặt lên LDPlayer 9:
     - Tạo nhân vật kiếp 1 ở vũ trụ Đông Phương: Thử di chuyển, vào thành trấn, tu luyện bế quan, đột phá Thiên Đạo.
     - Sau khi chết thọ tận: Kiểm tra màn hình Luân Hồi với ấn đỏ Đạo (道), đổi Điểm Luân Hồi lấy buff.
     - Bấm [Luân Hồi]: Xác nhận hệ thống tự động bốc thăm ngẫu nhiên đưa Chân Linh sang kiếp mới (Ví dụ: Tây Phương hoặc Tinh Tế hoặc Hồng Hoang/Cthulhu/Warhammer).
     - Kiểm tra độ mượt của UI (60 FPS, không có hiện tượng giật khung hình hay ANR).
