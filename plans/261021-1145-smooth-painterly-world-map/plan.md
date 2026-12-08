# Kế Hoạch Kỹ Thuật: Bản Đồ Sơn Thủy Bát Hoang Nghệ Thuật - Tái Hiện Đẳng Cấp Quỷ Cốc Bát Hoang (Milestone P99)

**Mã Kế Hoạch:** `261021-1145-smooth-painterly-world-map`  
**Ngày lập:** 2026-10-21 11:45:00 +07:00  
**Trạng thái:** 🟡 Đang chờ duyệt (Phase 1: Planning)  
**Tiêu chuẩn kiến trúc:** Jetpack Compose Canvas 60 FPS, Painterly Procedural Rendering, Zero-Allocation Path Pool, Tale of Immortal (Quỷ Cốc Bát Hoang) Aesthetics  

---

## 1. Phân Tích Căn Nguyên & So Sánh Đối Chiếu

### 1.1. Hiện trạng ảnh chụp thực tế từ điện thoại (`media_1792557224444_870338ea.jpg`)
1. **Lỗi "Bản đồ lọt thỏm" (Floating Box in Grey Void):**
   - Toàn bộ đại lục bị gói trong một hình chữ nhật nhỏ xíu đen xì giữa một màn hình xám xịt khổng lồ khi zoom ở mức 45%.
   - Căn nguyên: Nền giấy xuyến chỉ và kích thước vẽ bị phụ thuộc cứng vào `size.width` của màn hình và thu nhỏ cả vùng hiển thị bằng `withTransform`, để lộ phần nền trống trải xám xịt xung quanh.
2. **Hình khối hình học thô sơ (Primitive CAD Shapes):**
   - Núi non đang vẽ bằng các hình tam giác xám đen cứng nhắc (`▲`), trông như hình vẽ hình học lớp 7, hoàn toàn không có dáng dấp của rặng núi tiên hiệp hay tranh sơn thủy.
   - Hải đảo đang vẽ bằng các vòng tròn xanh phẳng lì (`drawCircle`).
   - Dòng sông là nét vẽ mảnh đơn điệu, bờ sông bị cắt cụt đột ngột.
3. **Mạng lưới đường đi thẳng đuỗn (Straight Vector Lines):**
   - Các tuyến đường nối node là đường thẳng tắp xuyên qua núi và mặt biển, không có độ cong mềm mại, không có cầu đá, không giống sơn đạo hay quan đạo cổ phong.
4. **Sương mù phân mảnh (Spotted Fog Blobs):**
   - Các vòng tròn sương mù mờ ảo rải rác từng đốm riêng lẻ, không tạo thành một màn mây cuộn trôi bao phủ tự nhiên như Quỷ Cốc Bát Hoang.

---

### 1.2. Đối chiếu với Kiệt tác Thủy Mặc Quỷ Cốc Bát Hoang & Ảnh Mẫu Kiếm Hiệp (`media_1792557300706_db9c53f3.webp`)

| Tiêu Chí | Hiện Trạng Cũ (Ảnh 1) | Chuẩn Quỷ Cốc Bát Hoang & Võ Lâm (Ảnh 2) | Giải Pháp Kiến Trúc Mới |
| :--- | :--- | :--- | :--- |
| **Không Gian Nền** | Khối chữ nhật đen lọt thỏm giữa khoảng xám | Vô cực, tràn viền màn hình (Edge-to-Edge), vân giấy cổ hoặc khung viền họa tiết hoa văn cổ điển | Nền cuộn vô tận, lớp Texture sơn thủy phủ kín toàn bộ Viewport, không bao giờ lộ viền xám |
| **Núi Non (Mountains)** | Tam giác đơn sắc phẳng (`▲`) | Rặng núi sơn thủy tầng tầng lớp lớp (Layered Ridges), có sườn đón sáng, sườn đổ bóng, vân đá, đỉnh tuyết mờ ảo | Vẽ dãy núi bằng thuật toán đa đỉnh uốn lượn (Multi-peak Ridge Silhouette), tô dải màu thủy mặc đậm nhạt |
| **Biển Cả & Bờ Biển** | Mảng màu xanh cắt thẳng | Nước biển xanh ngọc lam (Turquoise), có bãi cát vàng nhạt, dải bọt sóng trắng viền theo bờ cát | Gradient biển duyên hải mềm mại + bãi bồi ven bờ + sóng vỗ động |
| **Dòng Sông (Rivers)** | Nét kẻ đơn | Sông uốn khúc tự nhiên, thượng nguồn hẹp từ khe núi, hạ lưu nở rộng đổ ra biển | Catmull-Rom spline độ rộng động (Tapered Riverbed), bờ sông phủ sắc lục thảo |
| **Sơn Đạo (Roads)** | Đoạn thẳng cứng | Quan đạo uốn lượn men theo thung lũng, tránh vách núi, có cầu đá bắc qua sông | Đường cong uốn lượn nét đứt cổ phong màu hoàng thổ, cầu đá tại điểm giao cắt sông |
| **Hệ Thống Biểu Tượng (Landmarks)** | Icon tròn đơn sắc | Phân cấp kiến trúc rõ rệt: Tông môn (Cổng sơn môn), Đại thành (Thành quách), Trấn nhỏ (Quán trọ) | Render Icon kiến trúc cổ phong đặc thù + Font chữ thư pháp có viền phát quang rõ nét |
| **Sương Mù (Fog)** | Đốm tròn mờ lẻ tẻ | Dải mây trắng bồng bềnh cuộn trôi, che kín các vùng chưa mở, hé lộ theo tầm nhìn thần thức | Cloud Perlin Noise mây trôi liên tục, phủ kín lục địa, tan biến mượt mà quanh nhân vật |

---

## 2. Kiến Trúc Giải Pháp: Đồ Họa Sơn Thủy Đỉnh Cao (Painterly Procedural Canvas)

```
┌────────────────────────────────────────────────────────────────────────┐
│                   EDGE-TO-EDGE PAINTERLY VIEWPORT                      │
│                                                                        │
│   [LỚP 1: BẢN NỀN VÔ TẬN] Giấy Tuyên Chỉ & Thủy Mặc Toàn Màn Hình      │
│   [LỚP 2: ĐỊA HÌNH SƠN THỦY TỰ NHIÊN]                                  │
│     - Sa Mạc Vàng Tây Bắc (Dunes & Canyon Washes)                      │
│     - Rặng Tuyết Sơn Bắc Minh (Layered Snow Peaks)                     │
│     - Thảo Nguyên & Bình Nguyên Trung Thần Châu (Jade Gradients)       │
│     - Biển Sâu Lam Ngọc & Tiên Đảo Đông Hải (Beaches & Wave Foams)     │
│     - Rừng Già & Đầm Lầy Nam Hoang (Deep Moss & Swamp Mist)            │
│   [LỚP 3: MẠNG LƯỚI QUAN ĐẠO & CẦU ĐÁ]                                 │
│     - Sơn đạo uốn lượn men thung lũng (Spline Curve Roads)             │
│     - Cầu đá (Stone Bridges) tại các điểm vượt sông                    │
│   [LỚP 4: KIẾN TRÚC ĐỊA DANH PHÂN CẤP CHUẨN THỦY MẶC]                 │
│     - Tông Môn: Sơn môn mái ngói lam/đỏ + Chữ Lam Thiên Thanh          │
│     - Đại Thành: Thành trì cổ quách + Chữ Đen Viền Vàng Kim            │
│     - Thôn Trấn: Trấn kỳ, tửu quán + Chữ Trắng Tinh Tế                │
│   [LỚP 5: MÂY SƯƠNG THẦN THỨC CUỘN BỔNG (FOG OF WAR)]                  │
│     - Mây trắng phủ kín vùng chưa thám hiểm, tan mờ theo tầm nhìn      │
│   [LỚP 6: CAMERA ĐIỀU HƯỚNG MƯỢT MÀ (SMOOTH PAN/ZOOM CLAMPING)]        │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Lộ Trình 5 Giai Đoạn Thực Hiện

| Phase | Tên Giai Đoạn | File Trọng Tâm | Mô Tả Chi Tiết |
| :---: | :--- | :--- | :--- |
| **01** | **Khắc Phục Toàn Diện Viewport & Nền Giấy Vô Tận** | `EasternWorldMapScreen.kt` | Loại bỏ hoàn toàn khối hộp xám lọt thỏm. Đưa hệ tọa độ World về chuẩn Virtual World Bounds [0..3000f, 0..3000f], nền Canvas tràn viền 100% màn hình, hỗ trợ Infinite Parchment Background. |
| **02** | **Động Cơ Vẽ Địa Hình Sơn Thủy Hữu Tình (Painterly Terrain)** | `OrganicTerrainEngine.kt`, `WorldGeography.kt`, `EasternWorldMapScreen.kt` | Thay thế các tam giác/vòng tròn phẳng bằng thuật toán vẽ Dãy Núi Đa Đỉnh (Layered Mountain Ridges with Ink Wash Shading), Sông lượn có bờ bãi, Biển ngọc có bờ cát vàng và bọt sóng trắng viền biển. |
| **03** | **Mạng Lưới Quan Đạo Uốn Lượn & Cầu Đá Vượt Sông** | `OrganicTerrainEngine.kt`, `EasternWorldMapScreen.kt` | Các tuyến đường kết nối không còn đi thẳng tắp mà uốn lượn theo thung lũng tự nhiên bằng Catmull-Rom Spline; tự động phát hiện giao cắt sông để vẽ Cầu Đá (Stone Bridges). |
| **04** | **Phân Cấp Biểu Tượng Kiến Trúc & Thư Pháp Rực Rỡ** | `GameAssetManager.kt`, `EasternWorldMapScreen.kt`, `EastNameGenerator.kt` | Thiết kế icon đặc thù cho Tông Môn (Sơn môn tiên hiệp), Đại Thành (Tường thành uy nghiêm), Thôn Trấn (Mái ngói bình yên), Hiểm Địa (Yêu động phát sáng); font chữ có viền tương phản cao dễ đọc trên mọi địa hình. |
| **05** | **Kiểm Thử Hiệu Năng 60 FPS, Unit Test & Đóng Gói APK Mới** | `WorldTerrainMapTest.kt`, Gradle Build | Đảm bảo 60 FPS mượt mà không cấp phát đối tượng rác trong Render Loop, Unit test xác thực thuật toán, build APK và upload Telegram. |

---

## 4. Kế Hoạch Xác Minh (Verification Plan)

1. **Kiểm tra trực quan (Visual UX):**
   - Bản đồ mở ra tràn kín màn hình, không còn khối hộp đen lơ lửng giữa màn hình xám.
   - Núi non trập trùng như tranh thủy mặc, sông biển mượt mà, đường đi quanh co uốn khúc.
   - Chữ địa danh đọc rõ ràng, sắc nét tương tự hình mẫu Võ Lâm Truyền Kỳ và Quỷ Cốc Bát Hoang.
2. **Kiểm tra hiệu năng:**
   - 60 FPS mượt mà khi zoom và pan trên thiết bị Android thực tế.
3. **Kiểm tra unit test:**
   - Mọi unit test địa hình và đồ thị kết nối đều đạt 100%.
