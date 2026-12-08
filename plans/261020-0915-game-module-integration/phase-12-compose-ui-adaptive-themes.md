# Phase 12: Giao Diện Compose Đa Phong Cách (30% Nhật Ký / 60% Bản Đồ) & Canon Bridge

## Mục tiêu
Hoàn thiện giao diện Jetpack Compose Material 3 Expressive cho `GameHubScreen.kt` với khả năng tự động chuyển đổi theme đồ họa tương thích theo từng vũ trụ, bố cục chuẩn 30% Nhật ký / 60% Bản đồ Canvas, thanh 5 Tabs điều hướng, và cầu nối tiểu thuyết `LegadoNovelBridge`.

## Công việc chi tiết
1. **Giao Diện Bản Đồ Đa Vũ Trụ Vòng Tròn (`MultiverseMandalaCanvas.kt`):**
   - Vẽ Custom Canvas đồ họa Mandala với 6 rẻ quạt vũ trụ (Sectors 60°):
     - Tâm La Bàn Thái Cực (Yin-Yang Samsara Compass) quay kim chỉ hướng theo chuyển động mượt mà `Animatable`.
     - Vẽ các dải mây mù tinh vân (Nebular Mist Streams) bằng `Brush.radialGradient`, `Path` cong Bezier và hiệu ứng hạt tinh vân xoay chậm.
     - Vẽ 3 vùng vũ trụ ban đầu với họa tiết biểu trưng (Non nước tiên môn, Lâu đài gothic, Tháp Cyberpunk neon).
     - Vẽ lớp **Sương Mù Trắng Bí Ẩn (`drawFogOfMystery`)** phủ kín 3 vùng vũ trụ cấp cao (Hồng Hoang, Cthulhu, Warhammer) kèm biểu tượng ổ khóa cổ phù văn.
   - Xử lý Gesture với `pointerInput` và `detectTapGestures`:
     - Phân giải tọa độ chạm thành hệ tọa độ cực $(\theta, r)$ để xác định chính xác người dùng đang tương tác với vùng vũ trụ nào ($0^\circ \to 360^\circ$).
     - `onTap`: Chọn/Highlight vùng vũ trụ, kích hoạt animation kim la bàn Thái Cực quay về góc tương ứng.
     - `onDoubleTap`: Xác nhận chọn vũ trụ khởi sinh cho Kiếp 1! Kích hoạt hiệu ứng scale phóng to $(1.0 \to 3.0)$ xuyên qua tầng mây mù tinh vân.
2. **Bộ Giao Diện Thích Ứng Đa Phong Cách (Adaptive Universe Theme):**
   - Tự động thay đổi ColorScheme, Font chữ và Texture nền dựa trên `current_universe_id`:
     - *Đông Phương*: Nền giấy trúc mờ cổ kính, font chữ Khải thư / Minh thể mềm mại, màu chủ đạo vàng kim - xanh ngọc.
     - *Tây Phương*: Nền giấy da cừu (Parchment), font chữ có chân Gothic cổ điển, màu chủ đạo đỏ hoàng gia - bạc sắt thép.
     - *Hiện Đại Tinh Tế*: Màn hình HUD Neon đen xám, viền xanh dạ quang (Cyan/Electric Blue), font chữ Mono hiện đại.
2. **Bố Cục Chuẩn Màn Hình Chính:**
   - **Nửa trên (30% chiều cao màn hình):**
     - Khung cuộn `LazyColumn` nhật ký diễn biến thế giới thời gian thực.
     - Hệ thống thẻ màu phân biệt đối tượng: Tên địa danh, tên NPC, báu vật, Kẻ báo thù.
   - **Nửa dưới (60% chiều cao màn hình):**
     - `MultiverseMapCanvas`: Canvas Pan & Zoom mượt mà.
     - Vẽ các Node địa danh và đường nối theo phong cách đồ họa của vũ trụ hiện tại.
     - Các icon động nổi bật: Cờ vị trí Player, Vòng tròn đỏ chữ X Kẻ báo thù, Chấm than sự kiện.
     - **Cơ chế tương tác di chuyển Double-Click:**
       - *Single Tap trên Node:* Vẽ đường A* phát sáng (Hoàng kim tuyến), hiện Thẻ dự toán hành trình (Khoảng cách, Thể lực tiêu hao, Thời gian tuổi thọ tiêu tốn).
       - *Double Tap trên Node:* Xác nhận di chuyển! Hoạt ảnh quân cờ Player di chuyển tuần tự qua từng node.
       - *Cơ chế Dừng Ngắt Khẩn Cấp:* Nếu gặp biến cố (quái thú, Vendetta phục kích, cạn thể lực, hết thọ nguyên), quân cờ Player dừng lại ngay lập tức tại node hiện tại, camera rung nhẹ (`shakeAnimation`) và mở hộp thoại biến cố.
     - Thanh công cụ nổi đáy map: Tọa độ hiện tại, nút [Vào thành], nút [Bế quan / Nghỉ ngơi], nút [Đột phá / Thăng cấp].
3. **Thanh Điều Hướng 5 Tabs Dưới Đáy:**
   - `[1. Nhân vật]` - `[2. Nhật ký]` - `[3. Thế cục]` - `[4. Nhân mạch]` - `[5. Thêm]`.
4. **Cầu Nối Đọc Sách DrDucBook (`LegadoNovelBridge`):**
   - Hỗ trợ chế độ **Canon Mode (Đọc sách chơi game)**:
     - Tự động phân tích thể loại cuốn sách đang đọc trong DrDucBook:
       - Nếu đọc truyện Tiên hiệp -> Tự động gắn kết với vũ trụ Đông Phương Cổ Đại.
       - Nếu đọc truyện Ma pháp / Kỵ sĩ -> Tự động gắn kết với vũ trụ Tây Phương Cổ Đại.
       - Nếu đọc truyện Khoa huyễn / Cơ giáp -> Tự động gắn kết với vũ trụ Hiện Đại Tinh Tế.
     - Trích xuất tên địa danh, nhân vật, tông môn trong chương đang đọc để gán vào các Node của bản đồ qua `StorySpine`.
