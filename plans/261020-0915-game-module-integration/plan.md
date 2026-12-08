# Kế Hoạch Kỹ Thuật Đa Vũ Trụ: Module Game Tu Tiên Thế Giới Mở & Luân Hồi 6 Cõi (Milestone P94)

**Thời gian cập nhật:** 2026-10-20 09:25:00 +07:00  
**Đặc tả:** Text-based Roguelike Multiverse Simulation (0% AI, 100% Thuật toán & Template Engine, 6 Cõi Luân Hồi, Chuẩn Jetpack Compose M3)

---

## 1. Hệ Thống 6 Loại Vũ Trụ & Luật Luân Hồi Chân Linh

### 1.1. Phân Loại 6 Vũ Trụ

| STT | Tên Vũ Trụ | Thể Loại / Thế Giới Quan | Phân Cấp Khởi Đầu | Phong Cách Nghệ Thuật & Theme UI |
| :---: | :--- | :--- | :---: | :--- |
| **01** | **Đông Phương Cổ Đại** | Tiên Hiệp, Tu Chân, Cổ Phong, Võ Hiệp | **Vũ trụ ban đầu (Starter)** | Mực tàu thủy mặc, vân giấy trúc, ấn triện đỏ, nhạc cổ cầm |
| **02** | **Tây Phương Cổ Đại** | Kiếm & Ma Pháp, Kỵ Sĩ, Tu Đạo Viện, Thần Điện | **Vũ trụ ban đầu (Starter)** | Giấy da cừu (Parchment), phù văn Gothic, khiên giáp sắt thép |
| **03** | **Hiện Đại Tinh Tế** | Khoa Huyễn, Cơ Giáp, Dị Năng, Cyberpunk, Tinh Hệ | **Vũ trụ ban đầu (Starter)** | Màn hình HUD Neon, mạch vi điện tử, hologram lượng tử xanh dương |
| **04** | **Hồng Hoang Khai Thiên** | Bàn Cổ, Vu Yêu, Hỗn Độn, Hồng Hoang Đại Lục, Thánh Nhân | *Vũ trụ cấp cao (Chuyển sinh ngẫu nhiên)* | Khí hỗn độn xám tím, huyền hoàng chi khí, phù văn thiên địa sơ khai |
| **05** | **Cthulhu** | Kinh Dị Cổ Xưa, Cổ Thần, Ô Nhiễm Tinh Thần, Điểm Sanity | *Vũ trụ cấp cao (Chuyển sinh ngẫu nhiên)* | Giấy mục rữa rêu phong, xúc tu u tối, ký tự cấm kỵ méo mó |
| **06** | **Warhammer** | Hỗn Mang, Chiến Tranh U Tối 40K, Không Gian Warp, Dị Giáo | *Vũ trụ cấp cao (Chuyển sinh ngẫu nhiên)* | Sắt thép gỉ sét, sọ người Baroque, biểu tượng chim ưng hai đầu |

### 1.2. Quy Tắc Luân Hồi Chân Linh (Samsara Law)
1. **Lần tạo Chân Linh đầu tiên (Kiếp thứ 1):**
   - Người chơi **chỉ được chọn 1 trong 3 vũ trụ ban đầu**: *Đông phương cổ đại*, *Tây phương cổ đại*, hoặc *Hiện đại tinh tế*.
   - Khởi tạo xuất thân, tư chất và phân bổ điểm Tiên Thiên Khí Vận đầu tiên.
2. **Từ kiếp thứ 2 trở đi (Sau khi Tọa hóa / Tử trận):**
   - Người chơi **KHÔNG ĐƯỢC CHỌN VŨ TRỤ NỮA**.
   - Hệ thống tự động kích hoạt **Thuật toán Chuyển Sinh Ngẫu Nhiên** đưa Chân Linh luân hồi vào 1 trong toàn bộ 6 vũ trụ (*Đông phương cổ đại, Tây phương cổ đại, Hiện đại tinh tế, Hồng Hoang, Cthulhu, Warhammer*).
   - Tỷ lệ rơi vào các vũ trụ cấp cao (Hồng Hoang, Cthulhu, Warhammer) phụ thuộc vào:
     - Số điểm Đạo Quả và Điểm Luân Hồi tích lũy từ các kiếp trước.
     - Cấp độ ô nhiễm tâm ma / nghiệp lực / công đức của Chân Linh vĩnh cửu.

### 1.3. Giao Diện Bản Đồ Đa Vũ Trụ Khởi Nguyên (Multiverse Mandala Canvas)

Khi người chơi khởi động game lần đầu tiên (Kiếp thứ 1 - chưa tạo Chân Linh), giao diện hiển thị **Bản Đồ Đa Vũ Trụ Vòng Tròn (Cosmic Mandala Astrolabe)**:

```
                  [HỒNG HOANG KHAI THIÊN]
                    (Sương trắng che phủ)
                             ▲
                             │
     [ĐÔNG PHƯƠNG CỔ ĐẠI]   ───┼───   [WARHAMMER HẮC ÁM]
       (Sơn thủy hữu tình)   │ │      (Sương trắng che phủ)
                            ┌┴─┴┐
                            │ ☯ │  <-- Tâm Luân Hồi Thái Cực
                            └┬─┬┘      (Kim La Bàn Chỉ Hướng)
     [TÂY PHƯƠNG CỔ ĐẠI]    ───┼───   [HIỆN ĐẠI TINH TẾ]
       (Gothic & Lâu đài)   │ │       (Cyberpunk Neon)
                             │
                             ▼
                     [CTHULHU & VỰC THẲM]
                    (Sương trắng che phủ)
```

- **Cấu trúc hình học:** 
  - Toàn bộ 6 vũ trụ được bố trí đối xứng trên một vòng tròn Mandala chiêm tinh / trận pháp Bát Quái cổ xưa.
  - Trung tâm là **Trục Luân Hồi Thái Cực (Yin-Yang Samsara Compass)** với kim chỉ hướng xoay tròn và các luồng khí xoay vần.
  - Từng vùng vũ trụ là các đại lục/cõi giới **tách rời nhau**, được nối liền và bao bọc bởi các **dải mây mù tinh vân (Nebular Mist Streams)** uốn lượn huyền ảo.
- **Che phủ sương trắng bí ẩn (Fog of Mystery):**
  - 3 Vũ trụ cấp cao (*Hồng Hoang Khai Thiên, Cthulhu, Warhammer*) bị **che phủ hoàn toàn bằng lớp sương mù trắng dày đặc**, không để lộ thông tin chi tiết hay chỉ số.
  - Ở tâm vùng sương trắng chỉ hiện một cổ ấn phong ấn mờ ảo và dòng trạng thái: `[Vũ Trụ Chưa Khả Tri - Cần Luân Hồi Mở Khóa]`.
  - 3 Vũ trụ ban đầu (*Đông Phương Cổ Đại, Tây Phương Cổ Đại, Hiện Đại Tinh Tế*) hiển thị rõ nét cảnh quan, kiến trúc và màu sắc nghệ thuật đặc trưng.
- **Quy tắc Tương tác & Chọn Vũ trụ:**
  - **Single Click / Tap:** Focus vào vùng vũ trụ, tâm la bàn Thái Cực quay kim về hướng đó, viền vùng phát sáng ánh hào quang tương ứng, hiển thị Thẻ Thông Tin Tóm Tắt (Universe Lore Card) ở đáy màn hình.
  - **Double Click (Nhấp đúp - Thao tác Quyết định):** Xác nhận chọn vũ trụ giáng sinh cho Kiếp thứ 1! Kích hoạt hiệu ứng mây mù rẽ lối, camera Canvas zoom sâu vào tâm cảnh quan vũ trụ đó và chuyển tiếp vào màn hình Thiết lập Căn Cốt & Xuất Thân.
- **Tái sử dụng cho Luân Hồi Kiếp 2+:** 
  - Vòng tròn Mandala này đồng thời là bàn xoay Luân Hồi ở Phase 11. Khi Chân Linh tử vong ở kiếp trước, kim Thái Cực ở tâm sẽ quay tít và chỉ ngẫu nhiên vào 1 trong 6 vùng vũ trụ để chuyển sinh.

### 1.4. Bản Đồ Khung Đa Vũ Trụ, Rải Địa Hình & Tiến Hóa Tuyến Tính Theo Thời Gian

Bản đồ mỗi vũ trụ không phải là một bức tranh tĩnh, mà là một thực thể **tiến hóa tuyến tính theo thời gian** (Dynamic Temporal Evolution):

* **Thuật toán sinh bản đồ khung (Procedural Generation Engine):**
  - Dựa trên thuật toán **Jittered Grid (1000x1000)** rải từ 40 đến 60 nodes đại diện cho các địa danh.
  - Khoảng cách giữa các node được ràng buộc bởi bán kính đệm $R_{min} = 65$ nhằm chống hiện tượng đè lấn icon trên Canvas.
  - **Phân tầng vùng hiểm trở (Danger Zones):**
    - *Cấp 1 - An toàn (Thanh quang):* Thành trấn, trạm không gian trung lập, thánh địa (Tỷ lệ ~30%).
    - *Cấp 2 - Ngoại vi (Lục quang):* Rừng thưa, quặng mỏ sơ cấp, thung lũng, trạm tiếp liệu (Tỷ lệ ~25%).
    - *Cấp 3 - Hiểm địa (Hoàng quang):* Rừng sâu cổ thụ, đầm lầy độc, cấm địa yêu thú, vành đai phóng xạ (Tỷ lệ ~30%).
    - *Cấp 4 - Cực hiểm (Hồng quang):* Sào huyệt Ma tôn/Trùm thế giới, bí cảnh thượng cổ, vết nứt không gian Warp (Tỷ lệ ~15%).
* **Tính thay đổi tuyến tính theo thời gian (Linear Temporal Evolution):**
  - Mỗi khi thời gian thế giới tiến bước qua `TimeTickController` (tính theo tháng/năm):
    - **Khoáng mạch & Linh địa:** Các mỏ tài nguyên bị khai thác sẽ giảm dần trữ lượng (từ `RICH` $\to$ `NORMAL` $\to$ `DEPLETED`). Ngược lại, những sự kiện bộc phát địa mạch có thể sinh ra mỏ mới.
    - **Thành trì Hưng - Phế:** Một thành trấn nếu có giao thương phồn vinh và người chơi/NPC bảo vệ sẽ thăng cấp quy mô (`PROSPEROUS`); nếu liên tục bị chiến tranh hoặc ma triều tàn phá sẽ suy sụp thành tàn tích hoang phế (`RUINED`).
    - **Chuyển giao quyền kiểm soát cứ điểm:** Các phe phái NPC có thể mở chiến tranh đánh chiếm lẫn nhau, làm thay đổi thế lực chủ quản (`owner_faction_id`) của từng node.
    - **Khuếch trương biên giới nguy hiểm:** Sào huyệt yêu thú hoặc quân đoàn Trùng tộc nếu không bị tiêu diệt sẽ mở rộng lãnh địa sang các node lân cận sau mỗi chu kỳ 10 năm.

### 1.5. Cơ Chế Di Chuyển Double-Click & Bộ Tiêu Chí Ngắt Hành Trình (Halt Conditions)

Cơ chế điều khiển và di chuyển nhân vật trên đồ thị liên thông được thiết kế tối ưu cho trải nghiệm mobile:

* **Thao tác tương tác:**
  - **Single Click vào Node đích:** Focus vào địa danh, vẽ đường dẫn A* phát sáng (Hoàng kim tuyến) nối từ vị trí hiện tại đến đích, đồng thời mở bảng **Dự toán hành trình (Route Estimate Card)**:
    - Số chặng di chuyển ($N$ nodes trung gian).
    - Tổng khoảng cách Euclid quy đổi.
    - Ước tính tiêu hao Thể lực/Khí lực ($\Delta Stamina$).
    - Ước tính Thời gian di chuyển ($\Delta Time$ - tính bằng tháng hoặc năm tuổi thọ).
    - Tỷ lệ rủi ro chạm trán biến cố dọc đường ($RiskRate$).
  - **Double Click vào Node đích:** **Xác nhận khởi hành!** Nhân vật bước vào trạng thái hành trình, di chuyển tuần tự từng bước (tick-by-tick) dọc theo đường dẫn A*.
* **Tiêu hao chỉ số trên từng chặng:**
  - *Thể lực / Khí lực:* Mỗi bước di chuyển giữa 2 node tiêu hao: $Cost_{stamina} = Distance \times (1 + DangerLevel \times 0.2)$.
  - *Thời gian & Thọ nguyên:* Mỗi chặng tiêu tốn thời gian thực của thế giới (0.1 ~ 0.5 năm tùy độ hiểm trở), làm nhân vật tăng thêm tuổi và thọ nguyên còn lại giảm xuống.
  - *Tài nguyên hành trang:* Tiêu hao lương thực, đan dược hồi khí hoặc tinh thể năng lượng.
* **Bộ Tiêu Chí Dừng Ngắt Hành Trình (Early Interruption / Halt Conditions):**
  Nhân vật **ngay lập tức dừng lại ở node gần nhất** khi vi phạm một trong các điều kiện sau:
  1. ⏳ **Hết Thọ Nguyên ($Age \ge MaxLifespan$):** Nhân vật cạn thọ nguyên giữa đường $\implies$ Ngắt hành trình khẩn cấp, kích hoạt cảnh báo suy kiệt hoặc màn hình Tọa Hóa / Luân Hồi.
  2. ⚡ **Cạn Kiệt Khí Lực / Thể Lực ($Stamina \le 0$):** Nhân vật rơi vào trạng thái kiệt sức $\implies$ Buộc phải dừng chân dựng trại nghỉ ngơi hoặc sử dụng đan dược/thuốc hồi sức.
  3. ⚠️ **Gặp Biến Cố Dọc Đường (Random Encounter Trigger):** Mỗi bước di chuyển qua một cạnh đồ thị có xác suất kích hoạt sự kiện:
     - Bị yêu thú / thổ phỉ / ma thú phục kích.
     - Chạm mặt **Kẻ Báo Thù (Vendetta NPC)** đang truy sát trên cùng lộ trình.
     - Dị tượng thời tiết cực đoan (Bão tuyết, bão linh khí, bão cát ma giới, bão từ trường không gian).
     - Kỳ ngộ bất ngờ (Gặp di thể tu sĩ tiền bối, thương buôn phiêu bạt cần cứu trợ).
     $\implies$ **Hành trình lập tức bị hủy (`MOVEMENT_INTERRUPTED`)**, màn hình rung nhẹ và mở ngay giao diện xử lý biến cố!
  4. 🚧 **Tuyến Đường Đột Ngột Bị Phong Tỏa:** Node kế tiếp bị sập đường hầm, cầu đứt, hoặc bị phong tỏa quân sự do chiến tranh nổ ra.

### 1.6. Bể Sự Kiện Đa Tầng & Chuỗi Nhân Quả (Causal Ripple Chain)

Để thế giới có chiều sâu và trí nhớ dài hạn, game tích hợp mô hình **Chuỗi Nhân Quả (Gieo Nhân - Ủ Mầm - Gặt Quả)**:

* **Cấu trúc Hạt Giống Nhân Quả (`CausalSeed`):**
  Mỗi quyết định quan trọng của người chơi không chỉ giải quyết tức thời mà sẽ gieo một "mầm nhân quả" vào thế giới:
  - `seed_id`: Định danh hạt giống.
  - `cause_action`: Hành vi đã thực hiện (Ví dụ: *Cứu mạng thiếu niên, Giết chưởng môn cướp bảo vật, Khai thác kiệt quệ mỏ quặng, Tha bổng ma tu*).
  - `plant_year`: Năm gieo mầm.
  - `incubation_years`: Thời gian ủ mầm (VD: 5 năm, 15 năm, 30 năm).
  - `resolved_year`: Năm trổ quả ($PlantYear + IncubationYears$).
  - `ripple_events`: Danh sách các biến cố hệ quả phân nhánh theo xác suất hoặc đạo đức/nghiệp lực.
* **Quy luật Nhân Quả theo từng vũ trụ:**
  - *Đông Phương:* Giúp đỡ một đệ tử nghèo $\implies$ 20 năm sau hắn thành tựu Kim Đan mang pháp bảo đến tạ ơn; hoặc Giết người đoạt bảo $\implies$ Gia tộc đối phương thuê sát thủ truy sát vạn dặm.
  - *Tây Phương:* Tha thứ cho một hiệp sĩ sa ngã $\implies$ 10 năm sau hắn trở lại hỗ trợ phòng thủ thành trì; hoặc Đốt phá thánh điện $\implies$ Tòa thánh phát lệnh Thập tự chinh trừng phạt.
  - *Tinh Tế:* Cứu hộ một phi thuyền bị hỏng $\implies$ Tập đoàn công nghệ ký hợp đồng bảo hộ và cung cấp vũ khí tối tân độc quyền; hoặc Bán bí mật công nghệ cho chợ đen $\implies$ Bị hạm đội cảnh sát tinh hệ truy nã toàn vũ trụ.

---

## 2. Bộ Tứ Thuật Toán Lõi Dùng Chung (Core Generic Simulation Engines)

Trước khi đi vào xây dựng các thế giới quan và kịch bản chi tiết, hệ thống game cần một **Bộ Tứ Thuật Toán Lõi Dùng Chung (Core Quad-Engine)** hoàn toàn độc lập với Android UI, vận hành 100% bằng thuật toán rời rạc và mô hình toán học thuần túy:

### 2.1. Thuật Toán Rải Địa Hình Tự Nhiên & Biome Phi Lưới (Organic Terrain & Spline Generator)
* **Vấn đề triệt tiêu tính khô cứng:** Nếu chỉ dùng Jittered Grid đơn thuần, bản đồ vẫn lộ các trục tọa độ song song và các đường nối thẳng tắp như bàn cờ điện tử.
* **Quy trình sinh địa hình tự nhiên 4 bước:**
  1. **Poisson Disc Sampling (Bridson's Algorithm in $O(N)$):**
     - Sinh tập hợp $M$ điểm địa danh ($40 \le M \le 60$) trong không gian $[0, 1000] \times [0, 1000]$ với khoảng cách tối thiểu $r_{min} = 65$ units và hằng số thử nghiệm $k = 30$.
     - Triệt tiêu hoàn toàn sự gò bó của lưới ô vuông, tạo ra phân bố cụm địa danh tự nhiên như các điểm tụ cư ngoài đời thực.
  2. **Delaunay Triangulation & Bộ Lọc Gabriel Graph:**
     - Thiết lập mạng lưới tam giác Delaunay, sau đó áp dụng điều kiện lọc Gabriel Graph:
       $$\text{Cạnh } (u, v) \text{ tồn tại} \iff \forall w \neq u, v: \, d(u, v)^2 \le d(u, w)^2 + d(v, w)^2$$
     - Loại bỏ các đường chéo đan chéo thừa, chỉ giữ lại các cung đường tự nhiên (mỗi node liên kết với 2–4 node lân cận, tạo mạng lưới đồ thị liên thông không có chu trình cô lập).
  3. **Ma Trận Độ Cao ($Elevation$) & Độ Ẩm ($Moisture$) Bằng Simplex Noise Đa Tầng (fBm):**
     - $E(x,y) = \sum_{i=0}^{3} \frac{1}{2^i} \text{Noise}(2^i \cdot f_e \cdot x, 2^i \cdot f_e \cdot y)$
     - $M(x,y) = \sum_{i=0}^{2} \frac{1}{2^i} \text{Noise}(2^i \cdot f_m \cdot x + 500, 2^i \cdot f_m \cdot y + 500)$
     - Phân định Biome tự nhiên dạng Whittaker: Rừng mưa nhiệt đới, Rừng già nguyên sinh, Thung lũng ngọc thạch, Thảo nguyên, Hoang mạc cát, Đầm lầy độc, Dãy núi tuyết, Vực thẳm không gian.
  4. **Nội Suy Đường Cong Tự Nhiên (Catmull-Rom Spline Interpolation):**
     - Các cung đường nối giữa các địa danh không vẽ bằng đường thẳng mà được làm mềm bằng đường cong Catmull-Rom Spline với độ căng $\tau = 0.5$, mô phỏng chân thực đường mòn xuyên rừng, sông ngòi uốn khúc hoặc dòng chảy Hyperlane không gian.

### 2.2. Thuật Toán Phân Bổ Sự Kiện & Tương Tác NPC Theo Tuyến Tính Thời Gian (Temporal Event & NPC Life-Engine)
* **Động cơ thời gian tuyến tính (`TimeTickEngine`):**
  - Đơn vị cơ bản: $1\text{ Tick} = 1\text{ Tháng}$ ($12\text{ Ticks} = 1\text{ Năm}$).
  - Mỗi tick kích hoạt một vòng lặp cập nhật toàn cầu (Global Update Cycle):
    1. Cập nhật Player (tuổi, thọ nguyên, thể lực, tu vi, tiêu hao đan dược/linh thạch).
    2. Cập nhật quần thể 200 NPC theo kiến trúc **Mô Phỏng 2 Tầng (LOD - Level of Detail)**:
       - *Active Tier (NPC ở cùng node hoặc có quan hệ ân oán/đạo lữ với Player):* Chạy đầy đủ Utility AI và hành vi chi tiết từng bước.
       - *Dormant Tier (NPC ở xa):* Chạy mô phỏng thống kê vĩ môn (Macro Statistical Simulation) để bảo toàn hiệu năng 60 FPS và không hao pin thiết bị.
* **Hệ thống Utility AI & Động Cơ Tương Tác Xã Hội NPC:**
  - Mỗi NPC sở hữu 4 chỉ số nhân cách: $\text{Ambition}$ (Dã tâm), $\text{Morality}$ (Chính đạo/Tà đạo), $\text{Caution}$ (Cẩn trọng), $\text{Sociability}$ (Tình cảm).
  - Động cơ Utility AI tính toán điểm ưu tiên mỗi quý:
    $$U(\text{Cultivate}) = (1 - \text{Caution}) \times \frac{Exp_{current}}{Exp_{target}} + \text{Ambition} \times 0.5$$
    $$U(\text{Vengeance}) = \text{VendettaWeight} \times (1 - \text{Morality}) \times 2.0$$
    $$U(\text{Socialize}) = \text{Sociability} \times (1 - \text{Ambition})$$
    $$U(\text{Explore}) = \text{Ambition} \times \text{Caution} \times \text{ResourceNeed}$$
  - NPC chọn hành vi có điểm $U$ cao nhất: Bế quan tu luyện, Săn lùng cừu nhân theo A*, Thám hiểm di tích, Tìm kiếm đạo lữ/giao dịch.
* **Phân bổ sự kiện theo thời gian:**
  - Tần suất phát sinh biến cố thế giới tuân theo phân phối Poisson $\lambda = 1.2$ sự kiện/năm: Chiến tranh phe phái, di tích xuất thế, thiên tai dị tượng, thương hội trăm năm.

### 2.3. Bể Sự Kiện Phân Tầng & Chuỗi Nhân Quả Theo Nhóm Sự Kiện (Tiered Event & Causal Graph)
* **Bể Sự Kiện Phân Tầng 5 Cấp Độ (5 Tiers Hierarchy):**
  - **Tier 1 (Sơ Cấp - Luyện Khí / Tập Sự / Dân Sự):** Sơn tặc chặn đường, nhặt cỏ thuốc ven đường, xích mích thế gia phàm trần, bài thi nhập môn.
  - **Tier 2 (Trung Cấp - Trúc Cơ / Kỵ Sĩ / Sĩ Quan):** Yêu thú quấy nhiễu thành trấn, bí cảnh tông môn sơ cấp mở cửa, ân oán gia tộc, thương hội đấu giá cấp quận.
  - **Tier 3 (Cao Cấp - Kim Đan / Pháp Sư Đoàn / Hạm Đội):** Yêu triều đại quy mô, di tích cổ mộ xuất thế, chiến tranh giữa hai đại phái, thiên thạch rơi mang kim loại quý.
  - **Tier 4 (Đỉnh Cấp - Nguyên Anh / Đại Hiệp Sĩ / Mega-Corp):** Ma đạo huyết tế vạn dặm, phong ấn cổ ma lung lay, rồng lửa thức tỉnh, hạm đội Trùng tộc xâm lăng.
  - **Tier 5 (Thần Thoại - Hóa Thần / Thánh Nhân / Cổ Xưa):** Thiên đạo biến động, đại kiếp luân hồi, hư không sụp đổ, trật tự thế giới tái thiết.
* **Phân Nhóm Sự Kiện (5 Event Categories):**
  1. `SECT_AND_POWER`: Tranh chấp môn phái, tấn phong chức vị, nội bộ thanh trừng, chiến tranh giành mỏ tài nguyên.
  2. `EXPLORATION_AND_RUINS`: Khám phá di tích cổ, mở khóa phong ấn động phủ, đoạt bảo bí cảnh thượng cổ.
  3. `SOCIAL_AND_DESTINY`: Đạo lữ tương phùng, sư đồ truyền thừa, kết nghĩa kim lan, huyết hải thù thâm (Vendetta).
  4. `DISASTER_AND_WAR`: Ma triều xâm lăng, dịch bệnh lây lan, bão tuyết đóng băng, dị tượng thiên địa.
  5. `ECONOMY_AND_TRADE`: Đấu giá hội trăm năm, thị trường chợ đen, đầu cơ khoáng thạch, khan hiếm đan dược.
* **Chuỗi Nhân Quả Đa Nhóm (Causal Ripple Machine):**
  - Mô hình đồ thị có hướng (DAG): $\text{Action} \to \text{CausalSeed} \xrightarrow{\Delta t} \text{RippleEvent} \to \text{CascadingEffects}$.
  - Mỗi quyết định tạo ra một hạt giống nhân quả ủ mầm từ 5 đến 30 năm, phân nhánh theo nghiệp lực và công đức của người chơi.

### 2.4. Phân Tầng Hệ Thống Tu Luyện & Thuật Toán Đột Phá, Thọ Nguyên, Chỉ Số (Universal Cultivation Math Engine)
* **Mô Hình Phân Tầng Tu Luyện Tổng Quát (Generic Progression Hierarchy):**
  - Cảnh giới $R \in [0, N]$ ($N=4$: Luyện Khí $\to$ Trúc Cơ $\to$ Kim Đan $\to$ Nguyên Anh $\to$ Hóa Thần).
  - Mỗi cảnh giới chia thành 4 tiểu cảnh giới: Sơ Kỳ ($0.25$), Trung Kỳ ($0.50$), Hậu Kỳ ($0.75$), Viên Mãn ($1.00$).
* **Hàm Tích Lũy Tu Vi & Thọ Nguyên:**
  - Tích lũy kinh nghiệm mỗi tick tu luyện:
    $$\Delta Exp = BaseExp(R) \times \left(1 + \frac{Aptitude}{10}\right) \times Density_{node} \times Modifier_{pill}$$
  - Thọ nguyên tối đa của mỗi cảnh giới mở rộng theo cấp số mũ:
    $$MaxLifespan(R) = Lifespan_{base} \times (1.8)^R + \sum BonusLifespan$$
* **Thuật Toán Xác Suất Vượt Ải / Đột Phá (Breakthrough Formula):**
  - Điều kiện cần: $Exp \ge Exp_{threshold}(R)$.
  - Công thức tính xác suất thành công:
    $$P_{success} = \text{Clamp}\Big(P_{base}(R) + w_a \cdot Aptitude + w_p \cdot PillGrade + w_d \cdot DaoCore - w_m \cdot InnerDemon - w_i \cdot InjuryLevel, \, 0.05, \, 0.95\Big)$$
    - $P_{base}(R)$: Xác suất cơ bản giảm dần theo cảnh giới cao ($80\% \to 60\% \to 40\% \to 25\% \to 10\%$).
    - $PillGrade$: Đan dược trợ lực phá quan ($+15\% \sim +40\%$).
    - $DaoCore$: Phẩm cấp đạo cơ tích lũy ($+5\% \sim +20\%$).
    - $InnerDemon$: Trừ điểm tâm ma / nghiệp lực ($-10\% \sim -50\%$).
    - $InjuryLevel$: Trừ điểm ám thương kinh mạch ($-5\% \sim -30\%$).
* **3 Kịch Bản Kết Quả Đột Phá:**
  1. **Đại Thành (Thành Công Mỹ Mãn):**
     - Cảnh giới $+1$, nhận $100\%$ mức tăng thọ nguyên tối đa.
     - Khai mở Đạo Cơ Cực Phẩm, chỉ số thuộc tính tăng vọt $\times 2.5$.
  2. **Tiểu Thành (Thành Công Khiếm Khuyết):**
     - Cảnh giới $+1$, nhận $70\%$ mức tăng thọ nguyên tối đa.
     - Khai mở Đạo Cơ Hạ/Trung phẩm, chỉ số thuộc tính tăng $\times 1.8$.
  3. **Thất Bại (Độ Kiếp Thất Bại):**
     - Giữ nguyên cảnh giới, khấu trừ $30\% \sim 50\%$ Exp tích lũy.
     - Tổn thương kinh mạch: Xuất hiện Ám thương cấp độ nặng (`BrokenMeridians`).
     - Tổn hao thọ nguyên vĩnh viễn: Khấu trừ $10 \sim 30$ năm thọ nguyên tối đa do tẩu hỏa nhập ma.
     - **Tử vong do kiệt hạn:** Nếu thọ nguyên còn lại sau khi khấu trừ $\le 0 \implies$ Tọa hóa / Tử trận ngay tại chỗ $\to$ Kích hoạt Văn bia Luân hồi!
* **Hệ Thống Tính Toán Chỉ Số Chiến Lực (Stat Scaling Engine):**
  - Thuộc tính cơ bản: Công kích ($ATK$), Phòng ngự ($DEF$), Thân pháp ($SPD$), Chân nguyên/Năng lượng ($QI$), Thể lực ($STA$).
  - Công thức tính theo cảnh giới và tiểu cảnh giới:
    $$Stat(R, sub) = BaseStat \times (2.2)^R \times (1 + sub \times 0.3) \times \left(1 + \frac{RootBone}{20}\right)$$
  - Chênh lệch 1 đại cảnh giới mang lại khoảng cách sức mạnh gấp $\sim 2.5$ lần, phản ánh chân thực quy luật "dưới Kim Đan đều là kiến cỏ".

### 2.5. Hệ Thống Đối Chiếu Chiến Lực Đa Vũ Trụ, Ma Trận Khắc Chế & Dao Động Kỷ Nguyên

Hệ thống tu luyện giữa các vũ trụ được thiết kế đối chiếu chuẩn hóa theo **Mức Chiến Lực Đẳng Cấp (Universal Combat Power Tier - UCPT)**, nhưng **tuyệt đối không đánh đồng cơ học hay làm mất đi bản sắc riêng**:

#### 1. Bảng Đối Chiếu Chiến Lực Chuẩn Hóa Toàn Diện (UCPT Tier 0 đến Tier 8)
Luyện Khí Kỳ tuyệt đối không thể ngang bằng với dân thường. Dân thường là bậc 0 (Mortal), trong khi Luyện Khí Kỳ đã chính thức bước chân vào Siêu Phàm (Bậc 1). Đồng thời, hệ thống mở rộng trọn vẹn lên **Giai Tầng Cấp Cao: Tiên Nhân, Chân Thần, Kim Tiên, Thánh Nhân**:

| Cấp Chiến Lực (UCPT) | Đông Phương Cổ Đại | Tây Phương Cổ Đại | Hiện Đại Tinh Tế | Hồng Hoang / Cthulhu / Warhammer | Năng Lực Quy Đổi Chuẩn | Thọ Nguyên Ước Tính |
| :---: | :--- | :--- | :--- | :--- | :--- | :---: |
| **Tier 0: Phàm Trần** | Dân chài, thợ săn, phàm nhân bình thường, quyền cước chưa nhập lưu | Nông nô, thợ rèn thô, lính cầm giáo phàm trần | Dân cư ngầm Cyberpunk, công nhân mỏ chưa cấy ghép | Tín đồ cuồng tín, lính nghĩa vụ Imperium, dân làng Innsmouth | Sức người hữu hạn, dễ bị thương vong bởi vũ khí thô sơ | 50 – 80 tuổi |
| **Tier 1: Siêu Phàm Sơ Nhập** | **Luyện Khí Kỳ** (Linh lực hộ thể, phi kiếm xuất vỏ, bùa chú sơ cấp) / **Võ Đạo Hậu Thiên** | **Kỵ Sĩ Tập Sự** (Đấu khí sơ giai, khiên giáp chém nứt đá) / **Học Đồ Ma Pháp** | **Pilot Cơ Giáp Hạng Nhẹ (E-D)** (Exo-suit, súng xung điện) / **Dị Năng Cấp F-E** | Tu sĩ hỗn mang sơ cấp, quái vật ghoul, lính giáp tăng cường | **Một địch trăm phàm nhân**, da thịt cứng cỏi, đao kiếm phàm tục khó tổn hại | 100 – 130 tuổi |
| **Tier 2: Thoát Tục Trung Cấp** | **Trúc Cơ Kỳ** (Chân hỏa, ngự kiếm phi hành, thần thức quét 1 dặm) / **Võ Đạo Tiên Thiên / Tông Sư** | **Đại Hiệp Sĩ** (Đấu khí hóa giáp, kiếm khí nứt tường đá) / **Ma Pháp Sư Trung Cấp** | **Pilot Cơ Giáp Hạng Nặng (C-B)** (Pháo plasma, khiên năng lượng) / **Dị Năng Cấp D-C** | Dị giáo tế tư, Space Marine trinh sát, Deep One lai | **Một địch ngàn quân**, bắt đầu thoát khỏi ràng buộc trọng lực, hộ thuẫn kiên cố | 200 – 280 tuổi |
| **Tier 3: Trấn Phái Cao Cấp** | **Kim Đan Kỳ** (Đan điền kết kim đan, pháp bảo bản mệnh, một kích san bằng đỉnh đồi) / **Võ Vương / Thành Hoàng** | **Thánh Kỵ Sĩ** (Đấu khí thánh quang bất hoại, chém rồng ma) / **Đại Ma Pháp Sư** (Cấm chú tiểu đoàn) | **Ace Pilot Hạng A** (Mech phản lực FTL nội khí quyển, chùm laser viễn chinh) / **Dị Năng Cấp B-A** | Chaos Champion, Space Marine Terminator, Shoggoth | **Sức mạnh san bằng chiến trường**, tuổi thọ tăng vọt, pháp bảo/trang bị đồng bộ linh hồn | 450 – 550 tuổi |
| **Tier 4: Cự Đầu Tông Phái / Hạm Đội** | **Nguyên Anh Kỳ** (Nguyên anh xuất khiếu, đoạt xá trùng sinh, dời non lấp biển) / **Võ Hoàng / Sơn Thần Hà Bá** | **Bán Thần / Hiệp Sĩ Rồng Hoàng Gia** (Ngự cự long cổ đại) / **Pháp Thần** (Cấm chú chiến lược thiêu rụi vương quốc) | **Chỉ Huy Chiến Hạm Tuần Dương Hạng S** (Pháo hạt nhân, Mech biến hình không gian) / **Dị Năng S** | Daemon Prince, Chapter Master, Đại Tế Tư Cthulhu | **Một kích diệt thành phá quốc**, linh hồn bất tử khó diệt, vũ khí hủy diệt diện rộng | 1000 – 1500 tuổi |
| **Tier 5: Đỉnh Phong Phàm Giới / Phi Thăng Giới Hạn** | **Hóa Thần Kỳ** (Hóa thân thiên địa, chưởng khống quy tắc tiểu thế giới) / **Võ Tông / Thần Quân** | **Bán Thần Đỉnh Phong / Thần Binh Tòa Thánh** (Lĩnh ngộ thần tính sơ khai) | **Hạm Đội Trưởng Tàu Mẹ Titan Siêu Cấp SS** (Vũ khí bẻ cong không gian) / **Dị Năng Omega** | Greater Daemon, Primarch, Cổ Thần Avatar | **Đỉnh cao của phàm tục**, đạt giới hạn trần thế, chuẩn bị độ kiếp phi thăng | 2500 – 3000 tuổi |
| **Tier 6: Tiên Nhân / Chân Thần Sơ Giai (Ascended Deity)** | **Chân Tiên / Địa Tiên** (Độ kiếp phi thăng, đúc Tiên Thể, tiên khí dồi dào, thọ vạn niên) / **Võ Thần** | **Hạ Vị Thần / Chân Thần Sơ Cấp** (Đốt cháy thần hỏa, ngưng tụ Thần Cách, lập Thần Quốc riêng) | **Thực Thể Thuần Năng Lượng / Văn Minh Cấp II-III** (Làm chủ quả cầu Dyson Sphere, số hóa ý thức vào mạng lượng tử) | Cthulhu phục sinh, Thần linh sơ khai Bàn Cổ, Greater Daemon giải phóng | **Thoát ly sinh lão bệnh tử phàm tục**, thao túng quy tắc tự nhiên, sở hữu lãnh địa/thần quốc riêng | 10.000 – 50.000 tuổi (hoặc bất tử theo Thần Quốc) |
| **Tier 7: Kim Tiên / Thượng Vị Thần / Chúa Tể Tinh Vực** | **Kim Tiên / Thái Ất Kim Tiên** (Kim tính bất hủ, vạn kiếp bất ma, tam hoa tụ đỉnh, ngũ khí triều nguyên) | **Thượng Vị Thần / Chủ Thần (Arch-Deity)** (Chưởng quản Đại Bản Nguyên Thần Tắc: Quang Minh, Chiến Tranh, Tử Vong) | **Văn Minh Cấp IV / Tinh Hệ Chúa Tể (Galactic Overlord)** (Bẻ cong thời-không, súng xóa sổ dòng thời gian, điều khiển hố đen) | Daemon Primarch thượng đỉnh, Nyarlathotep, Cổ Ma Hồng Hoang | **Bất tử bất diệt ở cấp độ tinh hệ**, thân xác bất hoại, miễn nhiễm mọi đòn tấn công vật lý thông thường | Vài chục vạn năm ➔ 1 Kỷ Nguyên (Epoch) |
| **Tier 8: Đại La / Thánh Nhân / Sáng Thế Thần / Vô Thượng Chi Cảnh** | **Đại La Kim Tiên / Chuẩn Thánh / Thánh Nhân (Hỗn Nguyên Đại La)** (Nhảy ra khỏi dòng sông thời gian, vạn kiếp bất diệt, ý niệm sáng thế) | **Thần Vương Tối Cao / Sáng Thế Thần (Omni-Deity)** (Sáng tạo và hủy diệt toàn bộ hệ thống thế giới, định hình quy luật vạn vật) | **Văn Minh Cấp V / Thực Thể Đa Chiều (Multiverse Entity)** (Kiểm soát hằng số vật lý của vũ trụ, bẻ cong thực tại đa vũ trụ) | Azathoth (Giấc Mộng Hư Vô), Yog-Sothoth (Nhất Thể Vạn Vật), Tứ Đại Thần Hỗn Mang (Chaos Gods) | **Ý niệm tức là quy tắc**, bất tử bất diệt siêu việt thời gian, mọi chuỗi nhân quả không dính thân | **Vô lượng kiếp (Bất hủ vĩnh hằng)** |

#### 2. Cơ Chế Độ Kiếp Phi Thăng Lên Giai Tầng Cấp Cao (Ascension Mechanics)
Khi nhân vật đạt đỉnh phong Tier 5 (Hóa Thần Viên Mãn / Bán Thần Đỉnh Phong / Mech Titan SS), quy tắc phàm giới không còn chứa nổi thực thể, kích hoạt sự kiện **Đại Kiếp Phi Thăng**:
* **Đông Phương Cổ Đại:** Kích hoạt *Cửu Trọng Thiên Kiếp* (Lôi kiếp ngũ hành, Huyết ma kiếp, Tâm ma kiếp). Vượt qua thành công sẽ phá toái hư không, Tiên thể đúc thành, phi thăng Tiên Giới / Hồng Hoang (chính thức bước vào Tier 6: Chân Tiên).
* **Tây Phương Cổ Đại:** Kích hoạt *Nghi Lễ Phong Thần (Apotheosis)*. Thu thập đủ 1 triệu điểm đức tin, nhóm lên Thần Hỏa, đúc thành Thần Cách và khai mở Thần Quốc trong Hư Không (chính thức bước vào Tier 6: Chân Thần).
* **Hiện Đại Tinh Tế:** Kích hoạt *Kỳ Điểm Thăng Hoa (Technological Singularity)*. Tách rời thân thể sinh học phàm tục, chuyển đổi toàn bộ ý thức thành cấu trúc năng lượng lượng tử thuần khiết (Energy Being).

#### 3. Bản Chất Tu Luyện Giai Tầng Cấp Cao (Tier 6 ➔ 8)
Ở các giai tầng cấp cao, hệ thống không còn dùng thanh kinh nghiệm phàm tục ($Exp$) mà vận hành theo 3 trụ cột vĩ mô:
1. **Đại Đạo Pháp Tắc (Cosmic Dao Laws):** Tỷ lệ lĩnh ngộ và chưởng khống quy tắc đại đạo (Không Gian, Thời Gian, Sinh Tử, Ngũ Hành, Hỗn Độn, Nhân Quả) từ $0.01\% \to 100\%$.
2. **Thần Quốc & Bản Nguyên Thế Giới (Divine Realm & Domain):** Mở rộng thể tích Thần quốc / Động thiên phúc địa / Vùng kiểm soát tinh vực, thu nạp hàng ức sinh linh cung phụng đức tin và tài nguyên.
3. **Nhân Quả Bất Nhiễm & Chân Linh Bất Diệt:** Ở cấp Tier 8 (Đại La / Thánh Nhân), nhân vật nhảy ra khỏi dòng sông thời gian, mọi chuỗi nhân quả phàm trần không thể trói buộc, khi luân hồi Chân Linh giữ nguyên $100\%$ Đạo Quả vĩnh hằng.

#### 2. Ma Trận Khắc Chế & Ưu Thế Động (System Traits & Asymmetries)
Các hệ thống không triệt tiêu nhau máy móc mà tương khắc theo đặc tính:
* **Đông Phương (Tiên Đạo vs Võ Đạo vs Thần Đạo):**
  - *Tiên Đạo (Khí Tu):* Phạm vi thần thông cực rộng, phi hành siêu tốc, thọ nguyên dài nhất, nhưng cận chiến thân thể tương đối giòn (glass cannon), phụ thuộc nặng vào nồng độ linh khí.
  - *Võ Đạo (Thể Tu):* Huyết khí ngập trời như lò lửa nung nấu, áp chế áp đảo ở cự ly gần, **KHÔNG CẦN LINH KHÍ TRỜI ĐẤT** (rèn luyện gân cốt bằng ẩm thực và đòn đánh). Khắc chế Tiên đạo khi áp sát.
  - *Thần Đạo (Hương Hỏa):* Sức mạnh thần thông mượn từ tín đồ cúng tế, bất tử tại đền miếu bản thổ, nhưng bị trói buộc địa hạt, mất dân chúng hương hỏa sẽ suy tàn.
* **Tây Phương (Đấu Khí Kỵ Sĩ vs Ma Pháp Nguyên Tố vs Thánh Điện Tín Ngưỡng):**
  - *Kỵ Sĩ (Đấu Khí):* Phòng thủ giáp thép siêu dày, cận chiến bộc phá, kháng sát thương phép thuật tốt. Khắc chế ma pháp sư khi rút ngắn cự ly.
  - *Ma Pháp Sư:* Sát thương bùng nổ đa nguyên tố, khống chế khôi lỗi diện rộng, nhưng cần thời gian ngâm xướng niệm chú.
  - *Thánh Điện Tín Ngưỡng:* **Khắc chế tuyệt đối hệ Tà Ma / Hắc Ám / Huyết Tộc** (+100% sát thương lên Ma tu, Oan hồn, Vampires).
* **Hiện Đại Tinh Tế (Cơ Giáp Công Nghệ vs Dị Năng Gen vs Thể Phách Cyber):**
  - *Cơ Giáp Tinh Tế:* Tầm bắn siêu cự ly ngoài tầm mắt, radar quét vô hình, hỏa lực đạn đạo dồn dập. Khắc chế tu sĩ tầm xa; nhưng buồng lái kim loại dễ bị sóng tinh thần/thần thức của Tu Tiên hoặc Ma Pháp xâm nhập nếu thiếu lá chắn lượng tử.
  - *Dị Năng Gen:* Xuất chiêu tức thời không cần chân nguyên hay thần chú, biến dị cơ thể khó lường.
  - *Cybernetic Body:* Miễn nhiễm tâm ma, không có kinh mạch để bị ám thương, hư hỏng thay linh kiện tức thì.

#### 3. Dao Động Kỷ Nguyên Tuyến Tính Theo Thời Gian (Linear Epoch Shifts)
Thế giới quan không đóng băng ở trạng thái vĩnh cửu mà biến chuyển qua các **Đại Thời Kỳ / Kỷ Nguyên (Epoch Cycles)** kéo dài 60–120 năm, làm dịch chuyển hoàn toàn cán cân quyền lực:
* **Thời Kỳ Mạt Pháp (Linh Khí Khô Kiệt - Qi Drought Epoch):**
  - Nồng độ linh khí giảm $80\%$:
    - *Tiên Đạo (Khí Tu) suy sụp:* Tốc độ tu luyện giảm $70\%$, tỷ lệ đột phá giảm phân nửa, thần thông tiêu hao gấp đôi chân nguyên, đan dược quý khan hiếm.
    - *Võ Đạo & Thần Đạo Lên Ngôi:* Võ đạo tôi luyện cơ nhục không dùng linh khí và Thần đạo hương hỏa của bá tánh **hoàn toàn không bị ảnh hưởng**, trở thành bá chủ giang hồ thay thế Tiên môn!
    - *Cơ Giới & Khoa Học bùng nổ:* Do linh khí suy kiệt, con người chuyển hướng nghiên cứu hỏa khí, cơ quan thuật và máy móc hơi nước.
* **Thời Kỳ Linh Khí Triều Tịch (Linh Bộc / Ma Triều / Mana Surge Epoch):**
  - Nồng độ linh khí trời đất đậm đặc gấp $300\%$:
    - *Tiên Đạo & Ma Pháp bùng nổ:* Tu sĩ đột phá ầm ầm, linh thảo ngàn năm mọc đầy đồng cỏ, kỳ trân dị bảo thi nhau xuất thế.
    - *Tai ương kèm theo:* Yêu thú hóa hình điên cuồng mở Yêu triều, vết nứt ma giới mở rộng, chiến tranh cướp đoạt tài nguyên bùng phát khắp nơi.
* **Thời Kỳ Bão Từ Trường Lượng Tử (Cosmic EMP Tempest Epoch):**
  - Tinh đồ vũ trụ bị bão bức xạ bao phủ: Hệ thống vi mạch và radar Mech bị đoản mạch tê liệt; ngược lại các chiến binh biến dị Gen và tu sĩ có linh thể tự nhiên nắm giữ thế thượng phong!

---

## 3. Chiến Lược Triển Khai: Ưu Tiên 3 Vũ Trụ Ban Đầu (Mỗi Vũ Trụ 3 Phase)

Để đảm bảo chất lượng sâu sắc, hoàn thiện toàn diện cơ chế thế giới, địa hình, nghề nghiệp, bể sự kiện, chuỗi nhân quả và hệ thống tu luyện, **3 vũ trụ ban đầu được phân bổ mỗi vũ trụ đúng 3 Phase độc lập, chi tiết**:

```mermaid
flowchart TD
    subgraph Core_Base["KHỐI I: NỀN TẢNG CỐT LÕI"]
        P01["Phase 01: Core Multi-Cosmos Engine & 6-Realm Samsara Infrastructure"]
    end

    subgraph Realm_East["KHỐI II: VŨ TRỤ 1 — ĐÔNG PHƯƠNG CỔ ĐẠI (3 PHASES)"]
        P02["Phase 02: Tu Tiên, Cảnh Giới 5 Đại Tầng & Bàn Cờ Kinh Mạch"]
        P03["Phase 03: Bản Đồ Jittered Grid Thủy Mặc & Thành Trấn 7 Lựa Chọn"]
        P04["Phase 04: Bể Sự Kiện Cổ Phong, Vendetta Truy Sát & Đấu Pháp Ám Thương"]
    end

    subgraph Realm_West["KHỐI III: VŨ TRỤ 2 — TÂY PHƯƠNG CỔ ĐẠI (3 PHASES)"]
        P05["Phase 05: Kỵ Sĩ Lộ Tuyến, Học Viện Ma Pháp & Tín Ngưỡng Thánh Điện"]
        P06["Phase 06: Địa Đồ Ortelius Trung Cổ, Lâu Đài & Tavern Adventurer Guild"]
        P07["Phase 07: Huyết Tộc Đêm Trăng, Vendetta Quý Tộc & Tác Chiến Ma Kiếm"]
    end

    subgraph Realm_SciFi["KHỐI IV: VŨ TRỤ 3 — HIỆN ĐẠI TINH TẾ (3 PHASES)"]
        P08["Phase 08: Phi Hành Gia Cơ Giáp, Dị Năng Gen & Đồng Bộ Lượng Tử"]
        P09["Phase 09: Tinh Đồ Vũ Trụ, Trạm Không Gian & Cảng Cyberport 7 Lựa Chọn"]
        P10["Phase 10: Xâm Lăng Trùng Tộc, Săn Đuổi Tập Đoàn & Không Chiến Mech"]
    end

    subgraph UI_Integration["KHỐI V: GIAO DIỆN, LUÂN HỒI & KIỂM THỬ"]
        P11["Phase 11: Màn Hình Luân Hồi 6 Cõi, Chọn Kiếp Đầu & Chuyển Sinh Ngẫu Nhiên"]
        P12["Phase 12: Giao Diện M3 Đa Phong Cách (30% Nhật Ký / 60% Bản Đồ) & Canon Bridge"]
        P13["Phase 13: Test Suite Toàn Diện 100 Năm, Tối Ưu 60 FPS & Kiểm Thử LDPlayer 9"]
    end

    Core_Base --> Realm_East
    Realm_East --> Realm_West
    Realm_West --> Realm_SciFi
    Realm_SciFi --> UI_Integration
```

---

## 4. Danh Mục 13 Giai Đoạn Chi Tiết (Milestone P94)

| Giai Đoạn | Tên Phase & Nội Dung Trọng Tâm | Phân Loại | Trạng Thái |
| :---: | :--- | :---: | :---: |
| **Phase 01** | **Core Multi-Cosmos Engine & 6-Realm Samsara Infrastructure**<br>- Cấu trúc dữ liệu Chân Linh vĩnh cửu (`TrueSoulVector`).<br>- Schema Room Database v114 (5 bảng hỗ trợ phân vùng `universe_id`).<br>- Thuật toán Jittered Grid 1000x1000 và A* Pathfinding dùng chung cho mọi vũ trụ.<br>- Logic chọn vũ trụ kiếp 1 và chuyển sinh ngẫu nhiên kiếp 2+. | Nền Tảng | ⬜ Chờ duyệt |
| **Phase 02** | **Đông Phương Cổ Đại - Tu Tiên, Cảnh Giới & Bàn Cờ Kinh Mạch**<br>- 5 Cảnh giới: Luyện Khí -> Trúc Cơ -> Kết Đan -> Nguyên Anh -> Hóa Thần.<br>- Đột phá 3 cấp: Thiên Đạo, Địa Đạo, Nhân Đạo Trúc Cơ.<br>- Bàn cờ huyệt vị kinh mạch (12 chính kinh & kỳ kinh bát mạch).<br>- 9 Nghề nghiệp phụ trợ: Luyện đan, luyện khí, trận pháp, phù lục, ngự thú... | Vũ Trụ 1 | ⬜ Chờ duyệt |
| **Phase 03** | **Đông Phương Cổ Đại - Bản Đồ Thủy Mặc & Thành Trấn 7 Lựa Chọn**<br>- Bộ từ điển tên gọi Hán-Việt cổ phong (`dict_names_east`, `dict_locations_east`).<br>- Bản đồ thủy mặc Jittered Grid 40-60 địa danh, sương mù trắng thần thức.<br>- Tương tác Thành trấn 7 lựa chọn (Dịch trạm, Phường thị 4 tabs, Y quán, Bảng treo thưởng...). | Vũ Trụ 1 | ⬜ Chờ duyệt |
| **Phase 04** | **Đông Phương Cổ Đại - Bể Sự Kiện, Vendetta Truy Sát & Đấu Pháp Ám Thương**<br>- Bể sự kiện: Yêu thú triều, Thiên địa dị tượng, Bí cảnh xuất thế, Đấu giá trăm năm.<br>- Chuỗi nhân quả & Vendetta cừu hận thân nhân truy sát theo A* từng node.<br>- Đấu trường theo lượt 4-slot (Khí kỹ, Thân pháp, Thần thông, Bí thuật) & Ám thương vĩnh viễn. | Vũ Trụ 1 | ⬜ Chờ duyệt |
| **Phase 05** | **Tây Phương Cổ Đại - Kỵ Sĩ Lộ Tuyến, Học Viện Ma Pháp & Thánh Điện**<br>- Song hệ thống thăng tiến: Kỵ Sĩ (Sắt -> Bạc -> Vàng -> Thánh kỵ sĩ) & Pháp Sư (Học đồ -> Cấp 1-3 -> Đại pháp sư -> Thánh ma đạo sư).<br>- Thanh năng lượng: Mana, Đấu khí (Aura), Tín ngưỡng (Faith).<br>- Nghề nghiệp: Rèn đúc thần binh, Giả kim thuật, Khắc ấn ma văn, Thuần hóa ma thú. | Vũ Trụ 2 | ⬜ Chờ duyệt |
| **Phase 06** | **Tây Phương Cổ Đại - Địa Đồ Ortelius, Lâu Đài & Tavern Adventurer Guild**<br>- Bản đồ phong cách giấy da cừu cổ Ortelius 1570, rừng Darkwood, hẻm Wyrm Canyon.<br>- Bộ từ điển địa danh Âu cổ (*Silvergard, Ravenhold, Valenor, Eisenburg...*).<br>- Tương tác Thành lũy 7 lựa chọn: Tavern (tin tức), Adventurer Guild (nhiệm vụ), Cathedral (giải nguyền/chữa trị), Market Bazaar, Blacksmith Forge, Lãnh chúa, Đấu trường cược. | Vũ Trụ 2 | ⬜ Chờ duyệt |
| **Phase 07** | **Tây Phương Cổ Đại - Huyết Tộc Đêm Trăng, Vendetta Quý Tộc & Ma Kiếm**<br>- Bể sự kiện: Huyết tộc săn đêm, Thập tự chinh viễn chinh, Thảm họa dịch hạch đen, Dị giáo triệu hồi ác ma.<br>- Chuỗi nhân quả & Vendetta: Đắc tội Lãnh chúa -> Hiệp sĩ đoàn truy nã; Bội tín Hội Thợ Săn -> Bị sát thủ bóng đêm ám sát.<br>- Đấu pháp 4-Slot: Chém kiếm nặng, Khiên hộ thể, Phép nguyên tố, Bí thuật thánh quang/huyết khế. | Vũ Trụ 2 | ⬜ Chờ duyệt |
| **Phase 08** | **Hiện Đại Tinh Tế - Phi Hành Gia Cơ Giáp, Dị Năng Gen & Sóng Não Lượng Tử**<br>- Song hệ thống thăng tiến: Pilot Cơ Giáp (Hạng D -> C -> B -> A -> S -> Thần cấp) & Dị Năng Giả (Gen F -> E -> D -> C -> B -> A -> Omega).<br>- Năng lượng: Lõi Plasma, Tỷ lệ đồng bộ sóng não (Neural Sync %), Tải nhiệt cơ giáp.<br>- Nghề nghiệp: Kỹ sư cơ giáp, Netrunner, Bác sĩ cấy ghép cyberware, Khai thác quặng tiểu hành tinh. | Vũ Trụ 3 | ⬜ Chờ duyệt |
| **Phase 09** | **Hiện Đại Tinh Tế - Tinh Đồ Vũ Trụ, Trạm Không Gian & Cảng Cyberport**<br>- Bản đồ tinh đồ vũ trụ liên hành tinh, vành đai tiểu hành tinh, đô thị Cyberpunk rực rỡ neon.<br>- Bộ từ điển địa danh tương lai (*Trạm Không Gian Tân Eden, Cảng Tinh Vân Orion, Căn Cứ Titan...*).<br>- Tương tác Cảng Vũ Trụ 7 lựa chọn: Sửa chữa Mech, Chợ đen Cyberware, Bệnh viện cấy ghép sinh học, Quầy lính đánh thuê, Sàn giác đấu Mech ngầm, Bảng săn tiền thưởng. | Vũ Trụ 3 | ⬜ Chờ duyệt |
| **Phase 10** | **Hiện Đại Tinh Tế - Xâm Lăng Trùng Tộc, Săn Đuổi Tập Đoàn & Không Chiến Mech**<br>- Bể sự kiện: Hạm đội Trùng Tộc xâm lăng, Bão bức xạ mặt trời, Khởi nghĩa AI, Tranh đoạt Antimatter.<br>- Chuỗi nhân quả & Vendetta: Đánh cắp công nghệ tập đoàn -> Bị đội đặc nhiệm cơ giáp vô ảnh truy sát qua bước nhảy không gian.<br>- Đấu pháp 4-Slot: Pháo plasma/Beam saber, Khiên deflection shield, Động cơ phản lực né tránh, Quá tải lò phản ứng. | Vũ Trụ 3 | ⬜ Chờ duyệt |
| **Phase 11** | **Màn Hình Luân Hồi 6 Cõi, Chọn Kiếp Đầu & Chuyển Sinh Ngẫu Nhiên**<br>- Giao diện tạo Chân Linh kiếp đầu: Chọn 1 trong 3 vũ trụ ban đầu.<br>- Màn hình Văn bia Tọa hóa (Ấn đỏ Đạo 道), tổng kết cuộc đời, quy đổi Điểm Luân Hồi.<br>- Cửa hàng Thiên Phú Đầu Thai: Mua buff vĩnh viễn và buff kiếp sau.<br>- Thuật toán Luân Hồi Ngẫu Nhiên từ kiếp 2 vào cả 6 vũ trụ (*Đông phương, Tây phương, Tinh tế, Hồng Hoang, Cthulhu, Warhammer*). | Tích Hợp | ⬜ Chờ duyệt |
| **Phase 12** | **Giao Diện Compose Đa Phong Cách (30% Nhật Ký / 60% Bản Đồ) & Canon Bridge**<br>- Tự động chuyển đổi Theme đồ họa (Giấy trúc thủy mặc / Giấy da cừu cổ / Màn hình HUD Cyber).<br>- Bố cục chuẩn: 30% Nhật ký có thẻ màu + 60% Canvas Bản đồ Pan & Zoom.<br>- Bottom Navigation Bar 5 tabs.<br>- `LegadoNovelBridge`: Tùy chọn nạp bối cảnh theo thể loại truyện đang đọc trong app. | Giao Diện | ⬜ Chờ duyệt |
| **Phase 13** | **Test Suite Toàn Diện 100 Năm, Tối Ưu 60 FPS & Kiểm Thử LDPlayer 9**<br>- Unit tests mô phỏng 100 năm liên tục cho cả 3 vũ trụ không crash.<br>- Kiểm thử thuật toán A* và cơ chế Vendetta trên cả 3 loại địa đồ.<br>- Tối ưu Compose `drawWithCache` (Zero Memory Allocation trong render loop).<br>- Kiểm thử khói thực tế trên giả lập LDPlayer 9 (`127.0.0.1:5555`). | Kiểm Thử | ⬜ Chờ duyệt |
