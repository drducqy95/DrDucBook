# Plan: Bản Đồ Chiến Lược: Sương Mù Chiến Tranh, Thu Phóng Zoom/Pan, Pop-up Khu Vực & Tự Động Di Chuyển Double-Click (Phase P96)

Created: 2026-10-20T16:00:00+07:00
Status: 🟡 In Progress / Chờ duyệt Plan
Module: Game Engine - Eastern World Map MD3

## 1. Tổng Quan Kiến Trúc (Executive Overview)
Hệ thống nâng cấp toàn diện trải nghiệm khám phá và tương tác trên bản đồ thế giới tu chân:
1. **Double Click Tự Động Di Chuyển (No-Prompt Instant Travel):**
   - Loại bỏ hoàn toàn hộp thoại hỏi xác nhận (`ConfirmMoveDialog`) khi người chơi nhấp đúp vào một cứ điểm trên bản đồ.
   - Nhân vật tự động tính toán lộ trình A*, tiêu hao thể lực / thọ nguyên và di chuyển trực tiếp tới cứ điểm.
   - Nếu thân thể là Thảo Mộc (`IncarnationType.PLANT`): Giữ nguyên quy tắc cắm rễ bất động, từ chối di chuyển với thông báo phong vị tu chân.
2. **Single Click Hiển Thị Pop-up Thông Tin Khu Vực (Node Info Pop-up):**
   - Khi nhấp một lần (single tap) vào bất kỳ cứ điểm nào, thay vì chỉ hiện Toast đơn giản, hệ thống mở một **Pop-up Card Material 3** chi tiết:
     - Tên cứ điểm, phân loại địa hình (Biome), cấp độ nguy hiểm (Hiểm họa / An toàn / Bí cảnh).
     - Mật độ linh khí (Spiritual Density: 1 - 10 sao), công trình trọng điểm (Dược Các, Tàng Kinh Các, Linh Đan Lô...).
     - Danh sách và số lượng tu sĩ NPC hiện diện nếu đã khám phá.
     - Trạng thái sương mù: Đã đặt chân đến / Có tin tức phong thanh / Vùng đất bí ẩn chưa khai phá.
     - Khoảng cách bước chân và ước tính khí lực tiêu hao từ vị trí hiện tại.
     - Nút hành động trực tiếp: "Khởi Hành Đến Đây" hoặc "Vào Thành Trấn / Phái Môn" (nếu đang ở cứ điểm).
3. **Bản Đồ Phóng To Thu Nhỏ (Zoom & Pan):**
   - Hỗ trợ thao tác cảm ứng đa điểm: **Pinch-to-zoom** (phóng to / thu nhỏ từ `0.8x` đến `3.5x`) và **Drag Pan** (kéo rê bản đồ tự do).
   - Bổ sung bộ nút điều khiển nổi (Floating Map Controls):
     - `[+]`: Phóng to một nấc.
     - `[-]`: Thu nhỏ một nấc.
     - `[⌖] Định Vị`: Tự động căn giữa góc nhìn vào cứ điểm hiện tại của người chơi với hiệu ứng chuyển cảnh mượt mà.
   - Chuyển đổi tọa độ chính xác giữa màn hình cảm ứng và tọa độ ảo `(1000x1000)` của bản đồ, đảm bảo chạm trúng node dù ở bất kỳ tỷ lệ zoom hay vị trí pan nào.
4. **Sương Mù Chiến Tranh (Fog of War) & Vén Sương Thông Tin:**
   - Phân cấp 3 trạng thái sương mù (`NodeFogState`):
     - 👁️ **VISITED (Đã Khai Phá):** Cứ điểm nhân vật đã từng đặt chân đến. Hiển thị sáng rõ 100%, thấy toàn bộ tên, công trình, NPC và lộ tuyến nối.
     - 🌫️ **REVEALED (Có Tin Tức / Phong Thanh):** Các cứ điểm nằm trong bán kính 1 bước tiếp giáp với vùng đã đi qua, hoặc được khai mở nhờ tình báo. Hiển thị bán mờ (alpha 0.5f), tên mờ ảo, biết sơ bộ địa hình nhưng chưa thấy rõ danh sách NPC chi tiết.
     - 🌑 **HIDDEN (Sương Mù Che Phủ):** Chưa từng đi qua và không có tin tức. Phủ kín bởi làn khói sương thủy mặc huyền bí, chỉ hiện đốm mây khói cuộn tròn hoặc biểu tượng dấu hỏi `?`. Đường nối tới cứ điểm ẩn cũng bị che khuất.
   - Cơ chế vén màn sương:
     - Tự động vén sương: Khi nhân vật di chuyển qua các cứ điểm, cứ điểm đó lập tức thành `VISITED`, các cứ điểm lân cận nối trực tiếp tự động chuyển thành `REVEALED`.
     - Vén sương qua Tình Báo / Thành Trấn: Thêm tùy chọn tại Thành Trấn `"Dò Thám Phong Thanh / Mua Ngọc Giản Địa Đồ"`, tiêu tốn Linh Thạch / Bạc để mở sáng ngẫu nhiên 3–5 cứ điểm xa xôi.

---

## 2. Kế Hoạch Triển Khai Chi Tiết (Milestones & Tasks)

### T96.1: Kiến Trúc Domain Sương Mù & Mô Hình Dữ Liệu
- Tạo enum `NodeFogState { VISITED, REVEALED, HIDDEN }` trong domain.
- Cập nhật `MapNodeUi` trong `GameContract.kt`:
  - Thêm `fogState: NodeFogState`.
  - Thêm `npcCount: Int = 0`.
  - Thêm `spiritualDensity: Int = 5`.
  - Thêm `facilityName: String? = null`.
- Bổ sung tập hợp theo dõi sương mù trong `GameUiState`:
  - `visitedNodeIds: ImmutableSet<String>` (mặc định chứa cứ điểm xuất phát).
  - `revealedNodeIds: ImmutableSet<String>` (mặc định chứa các cứ điểm kề cận cứ điểm xuất phát).

### T96.2: Tự Động Di Chuyển Double-Click & Vén Sương Thời Gian Thực
- Refactor `doubleClickNode(targetNodeId)` trong `GameViewModel.kt`:
  - Loại bỏ hoàn toàn việc tạo `GameDialog.ConfirmMove`.
  - Kiểm tra điều kiện (nếu là Thảo Mộc cắm rễ -> thông báo từ chối; nếu là cứ điểm hiện tại -> mở Thành Trấn).
  - Tìm đường A* (`MovementExecutionEngine.findPathAStar`). Nếu có đường, thực thi di chuyển trực tiếp (`MovementExecutionEngine.executeMovement`).
  - Cập nhật các cứ điểm đi qua vào `visitedNodeIds`, kích hoạt mở các cứ điểm lân cận vào `revealedNodeIds`.
  - Ghi nhật ký hành trình sinh động, kiểm tra thọ nguyên và biến cố dọc đường.

### T96.3: Pop-up Chi Tiết Khu Vực Khi Single Click
- Thêm `GameDialog.NodeInfo` vào `GameContract.kt`:
  ```kotlin
  @Stable
  data class NodeInfo(
      val nodeId: String,
      val name: String,
      val biomeName: String,
      val dangerLevel: Int,
      val fogState: NodeFogState,
      val spiritualDensity: Int,
      val npcCount: Int,
      val facilityName: String?,
      val isCurrent: Boolean,
      val distanceSteps: Int?,
      val estimatedStamina: Float?,
      val canTravelDirectly: Boolean,
  ) : GameDialog
  ```
- Cập nhật `selectNode(nodeId)` trong `GameViewModel`: mở `GameDialog.NodeInfo`.
- Xây dựng composable `NodeInfoDialog` trong `EasternWorldMapScreen.kt`:
  - Hiển thị pop-up dạng Card viền sáng thủy mặc.
  - Phân nhánh hiển thị theo `fogState`:
    - Nếu `HIDDEN`: Thông báo vùng đất bị sương mù thượng cổ che lấp, khuyên người chơi tầm bảo hoặc thám thính.
    - Nếu `REVEALED`: Hiển thị tin tức phong thanh, cảnh báo nguy hiểm, khoảng cách bước chân.
    - Nếu `VISITED`: Hiển thị trọn vẹn tông môn, NPC, linh khí và nút di chuyển hoặc vào thành.

### T96.4: Hệ Thống Thu Phóng Zoom & Pan Bản Đồ
- Nâng cấp `EasternMapCanvas`:
  - Lưu trữ trạng thái `zoomScale: Float` (từ 0.8f đến 3.5f, mặc định 1.0f).
  - Lưu trữ `panOffset: Offset` (kéo rê x, y).
  - Xử lý cử chỉ cảm ứng kết hợp:
    - Kéo 1 ngón hoặc 2 ngón để di chuyển bản đồ (`pan`).
    - Chụm/mở 2 ngón tay để phóng to/thu nhỏ (`zoom`).
    - Nhấp 1 lần (Tap): chuyển đổi tọa độ thực `(screenOffset - panOffset) / zoomScale` -> xác định đúng cứ điểm để mở Pop-up.
    - Nhấp đúp (Double Tap): xác định đúng cứ điểm để phi thân đi luôn.
  - Bổ sung Floating Control Bar ở góc bản đồ gồm 3 nút:
    - Nút `[+]` Zoom In
    - Nút `[-]` Zoom Out
    - Nút `[⌖]` Căn Giữa Nhân Vật (Reset pan về vị trí người chơi).

### T96.5: Hiệu Ứng Thủy Mặc Canvas Sương Mù & Kiểm Thử Toàn Diện
- Nâng cấp phần render Canvas:
  - Áp dụng ma trận biến đổi `scale` và `translate`.
  - Vẽ hiệu ứng Sương Mù Chiến Tranh:
    - Với các node `HIDDEN`: Vẽ các đám mây sương mù xám khói thủy mặc che phủ, vẽ biểu tượng huyền bí `?`.
    - Ẩn các đường nối lộ tuyến dẫn tới các vùng `HIDDEN`.
    - Với các node `REVEALED`: Vẽ bán trong suốt mờ ảo.
    - Với các node `VISITED`: Vẽ rực sáng theo cấp độ nguy hiểm.
- Bổ sung tùy chọn tại Thành Trấn: `"Mua Bản Đồ Tình Báo / Dò Thám Phong Thanh"` để mở thêm sương mù từ xa.
- Biên dịch và kiểm thử tương tác thực tế trên `emulator-5554`:
  - Kiểm tra Single click mở Pop-up thông tin chi tiết.
  - Kiểm tra Double click phi thân tới điểm đến ngay lập tức mà không hỏi xác nhận.
  - Kiểm tra thao tác Zoom In / Zoom Out và nút Định Vị.
  - Chụp ảnh màn hình lưu vào Artifact xác thực.
