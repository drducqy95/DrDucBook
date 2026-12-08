# Phase 06: Tối Ưu Hóa 60 FPS, Unit Test Suite & Kiểm Thử Khói

## Mục tiêu
Kiểm thử tự động toàn diện thuật toán sinh thế giới, vòng đời 200 NPC, cơ chế báo thù Vendetta, chuyển thế luân hồi, đảm bảo game hoạt động ổn định 60 FPS trên Compose Android, không giật lag, bộ nhớ ổn định, và kiểm thử khói thành công trên LDPlayer 9.

## Công việc chi tiết
1. **Bộ Unit Test Suite Toàn Diện (JVM Local):**
   - `WorldGeneratorTest`:
     - Kiểm thử sinh bản đồ Jittered Grid (1000x1000, 40-60 nodes), không trùng tên, đồ thị liên thông 100%.
     - Kiểm thử thuật toán A* tìm đường ngắn nhất giữa các thành trì.
   - `NpcAutonomousEngineTest`:
     - Mô phỏng 100 năm liên tục (1.000+ ticks): Xác nhận 200 NPC tự động tu luyện, đột phá, thọ tận tọa hóa để lại động phủ di tích, không bị crash hay tràn mảng.
   - `VendettaTrackingTest`:
     - Giả lập Player tiêu diệt 1 NPC, kiểm tra người thân trong `Relationships` tự động bật cờ báo thù và di chuyển từng node chính xác về phía Player.
   - `ReincarnationAndEpitaphTest`:
     - Kiểm thử ghép văn bia tổng kết cuộc đời, quy đổi điểm luân hồi và mang theo buff thiên phú sang kiếp sau.
   - `RoomMigrationV114Test`:
     - Kiểm thử nạp/lưu 5 bảng dữ liệu SQLite qua `GameSaveDao`.
2. **Tối Ưu Hóa Hiệu Năng & Bộ Nhớ (60 FPS Mobile):**
   - Áp dụng `@Stable` và `ImmutableList` cho toàn bộ `GameUiState`.
   - Sử dụng `drawWithCache` cho `WatercolorMapCanvas` để vẽ lại bản đồ và icon mà không tạo rác bộ nhớ (Zero Allocation trong Render Loop).
   - Đảm bảo việc duyệt 200 NPC chạy trên coroutine `Dispatchers.Default`, không gây giật lag luồng UI chính (Main Thread).
3. **Kiểm Thử Khói Trực Tiếp Trên LDPlayer 9 (`127.0.0.1:5555`):**
   - Biên dịch debug APK: `./gradlew.bat assembleAppDebug`.
   - Cài đặt lên LDPlayer 9:
     - Mở Game Hub -> Sinh thế giới mới -> Trải nghiệm bố cục 30% Nhật ký / 60% Bản đồ.
     - Di chuyển giữa các thành, vào thành mở bảng tương tác 7 lựa chọn.
     - Tu luyện bế quan, thử đột phá cảnh giới, bị kẻ thù truy sát.
     - Chết già thọ tận -> Hiện màn hình Luân Hồi với ấn đỏ Đạo (道) -> Mua thiên phú kiếp sau -> Bấm [Luân Hồi] bắt đầu kiếp 2 thành công.
