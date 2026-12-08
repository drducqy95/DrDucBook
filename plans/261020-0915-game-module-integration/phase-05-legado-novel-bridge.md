# Phase 05: Giao Diện Cổ Phong (30% Nhật Ký / 60% Bản Đồ) & Màn Hình Luân Hồi

## Mục tiêu
Hoàn thiện giao diện đồ họa Jetpack Compose Material 3 Expressive cho `GameHubScreen.kt` theo đúng thiết kế mẫu: Nửa trên 30% cuộn Nhật ký nền giấy trúc mờ, Nửa dưới 60% Bản đồ Thế cục tương tác Pan & Zoom, Thanh 5 Tabs dưới đáy, Màn hình Văn bia Tọa hóa & Cửa hàng Luân hồi, cùng Cầu nối tiểu thuyết `LegadoNovelBridge`.

## Công việc chi tiết
1. **Bố Cục Màn Hình Chính (`GameHubScreen.kt`):**
   - **Nửa trên (30% chiều cao màn hình):**
     - Khung cuộn `LazyColumn` hiển thị danh sách Text Log thời gian thực.
     - Nền vân giấy trúc mờ cổ phong, text có màu phân biệt (Địa danh màu vàng hoàng kim, NPC xanh ngọc, Kẻ báo thù đỏ máu, Sự kiện tím ma mị).
   - **Nửa dưới (60% chiều cao màn hình):**
     - `WatercolorMapCanvas`: Hỗ trợ kéo vuốt và phóng to/thu nhỏ (Pan & Zoom đa điểm).
     - Vẽ phông nền địa đồ thủy mặc cổ phong -> Vẽ các Node địa danh tại tọa độ (X, Y) -> Vẽ đường nối giữa các Node lân cận.
     - Vẽ icon trạng thái:
       - 🚩 Cờ cắm: Vị trí hiện tại của Player.
       - ⭕ Chữ X đỏ trong vòng tròn: Kẻ báo thù đang di chuyển tới.
       - ⚠️ Chấm than: Sự kiện thế giới đang đếm ngược.
       - 🏯 Icon thành trì / Tông môn.
   - **Thanh hành động nhanh nổi ở đáy bản đồ:**
     - Hiển thị vị trí hiện tại (*Ví dụ: Đang ở Tuyết Quan - Thành*).
     - Nút **[Vào thành]** mở BottomSheet 7 lựa chọn tương tác.
     - Nút **[Bế quan tu luyện]** và **[Đột phá]**.
2. **Thanh Điều Hướng 5 Tabs Dưới Cùng (Bottom Navigation Bar):**
   - `[1. Nhân vật]` - `[2. Nhật ký]` - `[3. Thế cục]` - `[4. Nhân mạch]` - `[5. Thêm]`
   - Chuyển đổi mượt mà giữa các tab xem chi tiết đồ đạc, công pháp, bạn bè/kẻ thù.
3. **Màn Hình Luân Hồi & Văn Bia Tọa Hóa (`ReincarnationScreen.kt`):**
   - Màn hình cuộn dọc trang nghiêm toàn màn hình với font Serif / Minh thể cổ phong.
   - Con dấu đỏ **Đạo (道)** ở đỉnh trang.
   - Khung văn bia tổng kết cuộc đời ghép từ `lifeLogs` (năm sinh, năm mất, cảnh giới đạt được, công đức/nghiệp lực).
   - Quy đổi thành tựu ra **Điểm Luân Hồi** (Ví dụ: 588 Điểm Luân Hồi).
   - **Cửa hàng Thiên Phú / Khởi đầu Luân Hồi**:
     - Cho phép dùng Điểm Luân Hồi mua buff vĩnh viễn hoặc buff cho kiếp sau (*Thiên Đạo Trúc Cơ, Mang theo pháp bảo kiếp trước, Tăng 20% thọ nguyên, Tiên Thiên Khí Vận*).
     - Nút **[Luân Hồi]** ở đáy: Cho thế giới tự chạy tiếp 30 năm (lịch sử tiếp diễn) rồi sinh nhân vật mới vào chính thế giới đó để chứng kiến di sản của kiếp trước!
4. **Cầu Nối Đọc Sách DrDucBook (`LegadoNovelBridge`):**
   - Cho phép người chơi chọn chế độ:
     - **Sandbox Mode**: Thế giới mở ngẫu nhiên thuần túy.
     - **Canon Mode**: Tự động lấy tên sách, tên chương, tên NPC từ tiểu thuyết đang đọc để ánh xạ vào thế giới game qua `StorySpine`.
