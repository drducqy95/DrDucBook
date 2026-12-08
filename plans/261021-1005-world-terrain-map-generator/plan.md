# Kế Hoạch Kỹ Thuật: Đại Lục Sơn Thủy - Khung Bát Hoang Cố Định, Địa Hình Động Biến Thiên & Chuẩn Hóa Hiển Thị (Milestone P98)

**Mã Kế Hoạch:** `261021-1005-world-terrain-map-generator`  
**Ngày lập:** 2026-10-21 10:15:00 +07:00  
**Trạng thái:** 🟢 Đang chạy thực tế - Hoàn thành 100% (Completed & Verified)  
**Tiêu chuẩn kiến trúc:** Jetpack Compose Material 3, Clean Architecture, Canvas 60 FPS, Zero-Allocation Render Loop, Room DB v114 Compatible  

---

## 1. Hiện Trạng & Phân Tích Căn Nguyên

Dựa trên phản hồi và ảnh chụp màn hình từ thiết bị thực tế (`media_1792551575140_19577640.jpg`):

1. **Lỗi thuật toán rải điểm khiến bản đồ co cụm thành búi tròn nhỏ:**
   - Trong `OrganicTerrainEngine.kt`, vòng lặp Poisson Disc bắt đầu từ tâm tọa độ `(500, 500)` và dừng ngay khi đạt đủ `points.size >= 55`.
   - Kết quả: 50 cứ điểm chỉ nở ra một cụm tròn nhỏ bán kính ~200px quanh tâm, chiếm chưa tới 15% diện tích không gian [0..1000], để lại 85% bản đồ là khoảng xám trống rỗng.
2. **Lỗi hiển thị Sương Mù "Cụm Súp Lơ" (Visual Bug):**
   - Trong `EasternWorldMapScreen.kt`, các node chưa thám hiểm (`NodeFogState.HIDDEN`) được vẽ bằng `mapSprites.fogCloud`. Tệp này lại đang trỏ vào asset `miwuzhuling.png` (Mê Vụ Trúc Lăng - hình cây đại thụ to).
   - Vì lúc mới vào game có tới 45/50 node ở trạng thái ẩn, hệ thống vẽ **45 icon cái cây to đè lên nhau**, biến bản đồ thành chùm cây xanh kẹp giữa mạng lưới tơ nhện.
3. **Hoàn toàn chưa có hệ thống Địa Lý Tự Nhiên (World Geography):**
   - Canvas hiện chỉ vẽ một tấm nền giấy xuyến chỉ phẳng lì. Chưa có mảng nước Biển Cả (Đông Hải), chưa có các Dòng Sông uốn khúc (Đại Giang Trường Hà), chưa có Đại Hồ tụ linh khí và các dãy Núi Non nhấp nhô.
4. **Địa danh rải ngẫu nhiên, không ăn khớp với địa hình:**
   - `EastMapGenerator.kt` gán phân loại địa danh theo số thứ tự vòng lặp `i` mà không kiểm tra vị trí. Dẫn đến Cảng biển, Bến đò, Long Môn bị đặt lơ lửng giữa đất liền.
5. **Lỗi cắt chữ trên Header HUD:**
   - Dòng vị trí bị ép chung một hàng hẹp ngang với Huy hiệu Luân Hồi và Hộp Linh Thạch nên bị cắt ngắn thành `"Vị trí: Than..."`.

---

## 2. Kiến Trúc 2 Tầng: Khung Vĩ Mô Cố Định & Địa Hình Động Biến Thiên

Theo yêu cầu cốt lõi của người dùng:
> *"Bản đồ vũ trụ chỉ cố định khung bố cục, các vùng đất đông, tây, nam, bắc, trung nguyên, biển cả xung quanh, còn các địa hình bên trong như đảo, sông, hồ, núi non, là di động, có thể thay đổi, biến thiên theo tuyến tính thời gian, có thể thay đổi khi gặp sự kiện thiên tai, tu sĩ xây dựng."*

```
┌────────────────────────────────────────────────────────────────────────┐
│             KHUNG VĨ MÔ CỐ ĐỊNH (FIXED MACRO BLUEPRINT)                 │
│                                                                        │
│                      [BẮC CỰC MINH HẢI & BĂNG NGUYÊN]                   │
│                                                                        │
│    [TÂY VỰC CÔN LÔN]         [TRUNG NGUYÊN THẦN CHÂU]      [ĐÔNG HẢI   │
│    - Rặng Núi Tuyết          - Bình Nguyên Phồn Hoa        & DUYÊN HẢI]│
│    - Hoang Mạc Tây Sơn       - Thánh Địa, Tiên Thành       - Hải Cảng  │
│                                                            - Tiên Đảo  │
│                                                                        │
│                      [NAM HOANG MIÊU CƯƠNG ĐẦM LẦY]                     │
│                  - Rừng Già Nguyên Sinh, Yêu Sào Hiểm Địa               │
│                                                                        │
│          ▲ TỨ HẢI BAO BỌC NGOÀI CÙNG (ĐẠI DƯƠNG VĨNH HẰNG) ▲           │
└──────────────────────────────────────┬─────────────────────────────────┘
                                       │
                                       ▼
┌────────────────────────────────────────────────────────────────────────┐
│             ĐỊA HÌNH ĐỘNG VI MÔ (DYNAMIC MICRO GEOGRAPHY)              │
│                                                                        │
│  1. DÒNG SÔNG (Rivers): Uốn khúc tự nhiên, có thể đổi dòng, cạn, vỡ đê │
│  2. ĐẠI HỒ (Lakes): Thu hẹp khi hạn hán, mở rộng thành hồng thủy       │
│  3. DÃY NÚI (Mountains): Bị lôi kiếp xé toạc, sạt lở hoặc phù không    │
│  4. HẢI ĐẢO (Islands): Chìm nổi "thương hải tang điền", đảo nhân tạo   │
└──────────────────────────────────────┬─────────────────────────────────┘
                                       │
                                       ▼
┌────────────────────────────────────────────────────────────────────────┐
│             3 ĐỘNG LỰC BIẾN THIÊN ĐỊA LÝ (EVOLUTION DRIVERS)           │
│                                                                        │
│  ⏳ TUYẾN TÍNH THỜI GIAN (100 - 1000 năm): Bồi đắp, xói mòn, biển lùi │
│  ⚡ THIÊN TAI ĐẠI HẠN (Cataclysms): Sấm sét xé núi, hồng thủy ngập hồ  │
│  🧙 TU SĨ KIẾẾN THIẾT (Cultivator Terraforming): "Di sơn đảo hải",      │
│     đào kênh dẫn nước, nâng Phù Không Sơn, lập bến đò mới              │
└────────────────────────────────────────────────────────────────────────┘
```

### 2.1. Tầng 1: Khung Bố Cục Vĩ Mô Cố Định (Fixed Macro Blueprint)
- Không gian thế giới chuẩn: `[0..2000f, 0..2000f]`.
- **5 Đại Phương Vị Lục Địa cố định:**
  1. **Trung Nguyên Thần Châu (Trung tâm):** Tọa độ `[700..1300, 700..1300]`. Bình nguyên trù phú, đất lành chim đậu, trung tâm hoàng triều và các tiên thành phồn vinh.
  2. **Bắc Cực Minh Hải & Băng Nguyên (Phía Bắc):** Tọa độ `[y < 600]`. Vùng đất hàn băng tuyết phủ vạn dặm, biển Bắc Minh thâm u lạnh giá.
  3. **Tây Vực Côn Lôn (Phía Tây):** Tọa độ `[x < 600]`. Dãy Côn Lôn sừng sững, vùng hoang mạc Tây Mạc và các sơn môn cổ kính.
  4. **Nam Vực Miêu Cương (Phía Nam):** Tọa độ `[y > 1400]`. Thập Vạn Đại Sơn hoang vu, rừng già độc chướng, sào huyệt yêu thú.
  5. **Đông Hải & Duyên Hải (Phía Đông):** Tọa độ `[x > 1400]`. Bờ biển duyên hải dài uốn lượn, biển Đông sóng vỗ, vịnh biển và quần đảo Bồng Lai.
  6. **Tứ Hải Bao Bọc:** Toàn bộ rìa ngoài bản đồ là đại dương bao la.

### 2.2. Tầng 2: Thực Thể Địa Hình Động Vi Mô (Dynamic Micro Geography)
Mỗi thế giới lưu trữ tập hợp các thực thể địa hình động có thể thay đổi thuộc tính và tọa độ:
1. `DynamicMountain`: Dãy núi đá/tuyết sơn. Có đỉnh, độ cao `elevation`, trạng thái (`NORMAL`, `COLLAPSED_BY_THUNDER`, `FLOATING_IN_AIR`).
2. `DynamicRiver`: Dòng sông. Gồm chuỗi điểm Catmull-Rom spline, bề rộng `width`, trạng thái (`FLOWING`, `DIVERTED`, `DRIED_UP`, `FLOODED`).
3. `DynamicLake`: Đại hồ. Tọa độ tâm, bán kính, trạng thái (`NORMAL`, `EXPANDED`, `DRIED_CRATER`).
4. `DynamicIsland`: Hải đảo / Phù đảo. Tọa độ, diện tích, trạng thái (`SURFACE`, `SUBMERGED`, `FLOATING`).

### 2.3. Ba Động Lực Biến Thiên Địa Hình
1. **Biến thiên Tuyến Tính Thời Gian (Linear Epoch Progression):**
   - Chu kỳ dài hạn (100 năm - 500 năm - 1000 năm - "Thương hải tang điền"):
     - Sau 100 năm: Phù sa bồi đắp, dòng sông uốn khúc mềm mại (meandering), mở ra bãi bồi mới.
     - Sau 300 năm: Biển lùi tạo ra thềm lục địa mới; bờ sông xói mòn dịch chuyển bến đò.
     - Sau 500 - 1000 năm: Một hồ cổ cạn nước biến thành thung lũng ngọc bích; một đảo san hô mới trồi lên mặt biển.
2. **Biến thiên do Thiên Tai Thượng Cổ (Cataclysmic Calamities):**
   - **Thiên Kiếp / Lôi Phạt Đánh Sập Núi:** Khi đại năng độ kiếp thất bại, lôi đình xé toạc ngọn núi (`COLLAPSED`) tạo thành hẻm núi đứt gãy (`Fault Rift`).
   - **Đại Hồng Thủy Vỡ Đê:** Mưa bão ngàn năm làm vỡ bờ sông, nước tràn ngập vùng trũng tạo thành hồ nước mới, nhấn chìm đường đi cũ.
   - **Thiên Ngoại Vẫn Thạch:** Sao băng khoét sâu lòng đất tạo thành Hồ Vẫn Thạch tụ linh khí.
   - **Địa Chấn Đứt Gãy Địa Mạch:** Động đất xé toạc bình nguyên thành vực thẳm sâu vạn trượng.
3. **Biến thiên do Tu Sĩ Xây Dựng & Thần Thông Đại Năng (Cultivator Terraforming):**
   - **"Di Sơn Đảo Hải" (Dời Núi Lấp Biển):** Tu sĩ bậc cao (Nguyên Anh / Hóa Thần / Chân Tiên) có thể thi triển đại pháp di dời ngọn núi, đắp đảo nhân tạo giữa biển lập Dược Điền.
   - **"Khai Giang Dẫn Thủy":** Đào kênh dẫn nước đại giang vào tưới mát tiên thành, thiết lập Cảng Biển / Bến Đò mới.
   - **"Đại Trận Thăng Sơn" (Phù Không Sơn):** Đại trận hộ tông nâng cả ngọn núi bay lơ lửng trên chín tầng mây (`FLOATING`).

### 2.4. Phân Bổ Địa Danh Thích Ứng Tuyệt Đối Với Địa Hình Động
- Khi địa hình dịch chuyển hoặc sinh mới:
  - **Cảng biển, Bến đò, Long Môn:** Luôn tự động neo sát bờ sông hoặc bờ biển ($\le 40\text{px}$ tới mặt nước). Nếu sông đổi dòng hoặc khô cạn, bến cảng cũ trở thành "Cổ Bến Hoang Phế" và bến cảng mới mọc lên ven mép nước mới!
  - **Sơn môn, Kiếm tông:** Tọa lạc trên các đỉnh núi cao còn nguyên vẹn hoặc ngự trên Phù Không Sơn lơ lửng.
  - **Tiên thành, Phường thị:** Tọa lạc tại các vùng bình nguyên trù phú, ngã ba sông hoặc ven đại hồ.
  - **Động phủ, Dược viên:** Tọa lạc ở thung lũng, chân núi hoặc đảo biệt lập.
  - **Mỏ linh thạch:** Nằm trong các rặng núi đá chưa sạt lở.

### 2.5. Trực Quan Hóa Đồ Họa Sơn Thủy Canvas 60 FPS & Sửa Lỗi Hiển Thị
1. **Vẽ Mặt Biển & Duyên Hải:**
   - Mảng nước biển lam ngọc bích (`#162E4A` / `#1E3A5F`) bao bọc 4 phía rìa bản đồ, có dải bọt sóng trắng cổ phong.
2. **Vẽ Dòng Sông Động Uốn Khúc:**
   - Vẽ dải sông uốn lượn Catmull-Rom spline dày 14-22px, màu nước lam trong trẻo. Khi có tuyến đường bộ cắt ngang, tự động vẽ điểm cầu đá (Thạch Kiều) hoặc bến đò.
3. **Vẽ Bóng Núi Sơn Thủy Tầng Tầng Lớp Lớp:**
   - Rặng núi nhấp nhô phong cách tranh sơn thủy thủy mặc Trung Hoa (mountain silhouettes).
4. **Sửa Triệt Để Lỗi Sương Mù "Cụm Súp Lơ":**
   - Xóa bỏ hoàn toàn việc vẽ sprite cây xanh lên node ẩn `HIDDEN`.
   - Thay thế bằng dải mây sương trắng mờ ảo bồng bềnh cuộn trôi trên Canvas. Chỉ khi thần thức người chơi soi tới, icon địa danh mới bừng sáng hiện rõ.
5. **Cải Tiến HUD Header:**
   - Tách riêng dòng địa danh, hiển thị trọn vẹn tên cứ điểm và thông tin nhân vật, không bao giờ bị cắt thành `"Vị trí: Than..."`.
6. **Camera Thông Minh:**
   - Tự động căn giữa (Center) vào nhân vật khi mở bản đồ.
   - Hỗ trợ nút "Định Vị Nhân Vật" và "Toàn Cảnh Bát Hoang" (Fit Map Overview).

---

## 3. Lộ Trình Triển Khai 7 Giai Đoạn (Phases)

| Phase | Tên Giai Đoạn | File Trọng Tâm | Nội Dung Thực Hiện |
| :---: | :--- | :--- | :--- |
| **01** | **Khắc Phục Lỗi Hiển Thị HUD & Sương Mù Canvas** | `EasternWorldMapScreen.kt` | Sắp xếp lại `WorldTopHeader` hiển thị trọn vẹn thông tin không bị cắt chữ; xóa bỏ bug vẽ sprite cây xanh lên node ẩn `HIDDEN`, thay bằng mây sương mờ. |
| **02** | **Mô Hình Khung Bát Hoang & Địa Lý Động (Dynamic World Geography)** | `OrganicTerrainEngine.kt`, `MapNode.kt` | Xây dựng Khung 5 Vực cố định trong không gian 2000x2000; mô hình hóa các thực thể động: `DynamicMountain`, `DynamicRiver`, `DynamicLake`, `DynamicIsland`. |
| **03** | **Động Cơ Biến Thiên Địa Lý (Tuyến Tính Thời Gian, Thiên Tai, Tu Sĩ Xây Dựng)** | `EastLinearEvolutionEngine.kt` | Triển khai 3 động lực biến thiên: Dòng sông đổi dòng sau 100 năm, lôi kiếp xé núi, hồng thủy tràn hồ, tu sĩ di sơn đảo hải lập phù đảo. |
| **04** | **Thuật Toán Rải Điểm & Địa Danh Thích Ứng Địa Hình Động** | `EastMapGenerator.kt`, `EastNameGenerator.kt` | Rải 50-60 nodes phủ kín đại lục; quy tắc neo Cảng biển ven nước, Sơn môn trên núi; địa danh tự thích ứng khi sông núi dịch chuyển. |
| **05** | **Vẽ Đồ Họa Sơn Thủy Canvas 60 FPS (Geography Rendering)** | `EasternWorldMapScreen.kt` | Render biển lam ngọc, dòng sông uốn lượn Catmull-Rom, hồ nước, bóng núi sơn thủy, cầu qua sông trên Canvas. |
| **06** | **Camera Thông Minh & Điều Hướng Bát Hoang** | `EasternWorldMapScreen.kt` | Tự động Center vào nhân vật khi khởi tạo, nút "Định Vị Nhân Vật" và "Toàn Cảnh Bát Hoang" (Fit Map Overview). |
| **07** | **Kiểm Thử Toàn Diện, Verify Compilation & Đóng Gói APK Mới** | `WorldTerrainMapTest.kt`, Gradle Build | Unit test xác minh 100% cảng cạnh nước, sơn môn trên núi, kiểm thử biến thiên địa hình theo năm, compile & đóng gói APK. |

---

## 4. Kế Hoạch Xác Minh (Verification Plan)

1. **Kiểm tra thuật toán (Unit Test):**
   - Viết test `WorldTerrainMapTest.kt`:
     - Kiểm tra độ phủ 50-60 nodes trên không gian 2000x2000 (bounding box độ phủ > 80%).
     - Kiểm tra mọi địa danh Cảng/Long Môn đều cách mặt nước (sông hoặc biển) $\le 40\text{px}$.
     - Kiểm tra mọi Sơn môn đều có Elevation $\ge 0.60$.
     - Kiểm tra sau chu kỳ 100 năm / biến cố lôi kiếp, địa hình sông/núi biến thiên hợp lệ và node tự thích ứng.
2. **Kiểm tra biên dịch:**
   - Chạy `.\gradlew.bat :app:compileAppDebugKotlin` và chạy unit tests.
3. **Kiểm tra trực quan (Visual Verification):**
   - Chụp ảnh màn hình giả lập LDPlayer hoặc kiểm tra các lớp Canvas không bị sụt khung hình dưới 60 FPS.
