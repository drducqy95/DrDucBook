# Phase 01: Core Multi-Cosmos Engine & 6-Realm Samsara Infrastructure

## Mục tiêu
Xây dựng Bộ Tứ Thuật Toán Lõi Dùng Chung (Core Generic Simulation Engines) và hạ tầng dữ liệu đa vũ trụ (6 cõi luân hồi), cơ chế quản lý Chân Linh vĩnh cửu (`TrueSoulVector`), cấu trúc Room Database v114 đa vũ trụ, đảm bảo vận hành 100% bằng thuật toán toán học và đồ thị rời rạc trước khi đi vào hiện thực hóa từng thế giới quan cụ thể.

## Công việc chi tiết
1. **Mô Hình Dữ Liệu Chân Linh Vĩnh Cửu (`TrueSoulVector`):**
   - Lưu trữ qua các kiếp: `soul_id`, `reincarnation_count`, `karma_points`, `dao_fruits`, `unlocked_perks`, `current_universe_id`.
   - Luật chuyển sinh:
     - Kiếp 1: Cho phép người chơi tự chọn trong 3 vũ trụ ban đầu (`EASTERN_ANCIENT`, `WESTERN_ANCIENT`, `SCIFI_SPACE`).
     - Kiếp 2+: Tự động chuyển sinh ngẫu nhiên vào 1 trong 6 vũ trụ (`EASTERN_ANCIENT`, `WESTERN_ANCIENT`, `SCIFI_SPACE`, `PRIMORDIAL_HONG_HOANG`, `CTHULHU_HORROR`, `WARHAMMER_DARK`).
2. **Hạ Tầng SQLite Room Database Schema v114:**
   - 5 Bảng dữ liệu có trường phân biệt `universe_id`:
     - `world_meta`: Lưu trữ năm hiện tại, số kiếp, điểm luân hồi, seed của từng vũ trụ.
     - `map_nodes`: Lưu 40-60 địa danh, tọa độ x, y, loại hình (thành trì/sơn môn/pháo đài/trạm không gian), danger_level, state, danh sách neighbor_ids.
     - `entities`: Lưu trữ người chơi và 200 NPC của vũ trụ hiện tại.
     - `relationships`: Quan hệ xã hội (sư đồ, đạo lữ, cừu nhân, kẻ báo thù).
     - `world_events`: Sự kiện thế giới đang đếm ngược thời gian và các hạt giống nhân quả `causal_seeds`.
3. **Thuật Toán Lõi 1: Rải Địa Hình Tự Nhiên & Biome Phi Lưới (`OrganicTerrainEngine`):**
   - *Poisson Disc Sampling (Bridson's Algorithm):* Rải 40–60 nodes phi lưới trong không gian $[0, 1000] \times [0, 1000]$, bán kính đệm $R_{min} = 65$, triệt tiêu hoàn toàn sự khô cứng của lưới ô vuông.
   - *Delaunay & Gabriel Graph:* Xây dựng đồ thị liên thông tự nhiên, lọc bỏ cạnh chéo thừa, đảm bảo mỗi node có 2–4 liên kết uốn lượn.
   - *2D Simplex Noise (fBm):* Tạo ma trận Độ cao ($Elevation$) và Độ ẩm ($Moisture$) để sinh 8 loại Biome tự nhiên (Rừng già, thung lũng, sa mạc, đầm lầy, núi tuyết...).
   - *Catmull-Rom Spline:* Nội suy đường cong mềm mại cho các tuyến đường nối và sông ngòi trên Canvas.
4. **Thuật Toán Lõi 2: Phân Bổ Sự Kiện & Tương Tác NPC Tuyến Tính Thời Gian (`TemporalEventNpcEngine`):**
   - Động cơ thời gian rời rạc: $1\text{ Tick} = 1\text{ Tháng}$ ($12\text{ Ticks} = 1\text{ Năm}$).
   - Mô phỏng 200 NPC theo kiến trúc **2-Tier LOD**:
     - *Active Tier (NPC gần/có quan hệ):* Chạy Utility AI chi tiết (Dã tâm, Chính đạo, Cẩn trọng, Tình cảm).
     - *Dormant Tier (NPC ở xa):* Chạy mô phỏng thống kê vĩ mô (tỷ lệ thọ tận, đột phá, di chuyển) để giữ vững 60 FPS.
   - Cơ chế truy sát Vendetta: Cừu nhân sử dụng thuật toán A* bước từng node tiếp cận Player theo thời gian.
   - Tần suất sự kiện thế giới: Phân phối Poisson ngẫu nhiên ($\lambda = 1.2$ sự kiện/năm).
5. **Thuật Toán Lõi 3: Bể Sự Kiện Phân Tầng & Chuỗi Nhân Quả Đa Nhóm (`TieredCausalEventEngine`):**
   - *Bể sự kiện phân tầng 5 Tiers:*
     - Tier 1: Sơ cấp (Phàm nhân / Luyện khí).
     - Tier 2: Trung cấp (Trúc Cơ / Hiệp sĩ).
     - Tier 3: Cao cấp (Kim Đan / Pháp sư / Hạm đội).
     - Tier 4: Đỉnh cấp (Nguyên Anh / Đại Hiệp sĩ / Mega-Corp).
     - Tier 5: Thần thoại (Hóa Thần / Thánh Nhân / Cổ xưa).
   - *Phân loại 5 nhóm sự kiện:* `SECT_AND_POWER`, `EXPLORATION_AND_RUINS`, `SOCIAL_AND_DESTINY`, `DISASTER_AND_WAR`, `ECONOMY_AND_TRADE`.
   - *Đồ thị Nhân quả DAG:* Quản lý các hạt giống `CausalSeed` (Gieo mầm $\to$ Ủ mầm 5–30 năm $\to$ Trổ quả phát tán biến cố).
6. **Thuật Toán Lõi 4: Toán Học Tu Luyện, Xác Suất Vượt Ải & Thọ Nguyên (`CultivationMathEngine`):**
   - Phân cấp cảnh giới đa tầng từ Phàm Giới ($R \in [0, 4]$) đến Tiên Giới / Thần Giới ($R \in [5, 8]$).
   - *Hàm thọ nguyên cấp số mũ & Thần Thể Bất Tử:*
     - Phàm giới ($R \le 4$): $MaxLifespan(R) = Lifespan_{base} \times (1.8)^R$.
     - Giai tầng Tiên Nhân / Chân Thần ($R \ge 5$): Thọ nguyên tính bằng Vạn Niên ($10.000 \sim 50.000$ tuổi) hoặc Bất Tử Bất Diệt theo Thần Quốc / Vô Lượng Kiếp.
   - *Hàm xác suất đột phá & Đại Kiếp Phi Thăng:*
     $$P_{success} = \text{Clamp}\Big(P_{base}(R) + w_a \cdot Aptitude + w_p \cdot PillGrade + w_d \cdot DaoCore - w_m \cdot InnerDemon - w_i \cdot InjuryLevel, \, 0.05, \, 0.95\Big)$$
   - *Độ Kiếp Phi Thăng ($R = 4 \to 5$):* Đạt đỉnh phong Hóa Thần / Bán Thần kích hoạt Cửu Trọng Lôi Kiếp hoặc Lễ Phong Thần để tiến hóa thành Tiên Nhân / Chân Thần.
   - *3 Kết quả đột phá:* Đại Thành (thăng cấp, $+100\%$ thọ nguyên, chỉ số $\times 2.5$), Tiểu Thành (thăng cấp, $+70\%$ thọ nguyên, chỉ số $\times 1.8$), Thất Bại (trừ Exp, rạn nứt kinh mạch, trừ $10 \sim 30$ năm thọ nguyên, nếu thọ nguyên $\le 0 \implies$ Tọa hóa tử vong).
   - *Hàm chỉ số chiến lực:* $Stat(R, sub) = BaseStat \times (2.2)^R \times (1 + sub \times 0.3) \times \left(1 + \frac{RootBone}{20}\right)$.
7. **Động Cơ Điều Khiển Di Chuyển & Tiêu Chí Dừng Ngắt (`MovementExecutionEngine`):**
   - Nhận lệnh Double-Click từ Canvas $\to$ Tính toán lộ trình A*.
   - Khấu trừ Thể lực và Thọ nguyên theo từng bước di chuyển.
   - Tự động ngắt khẩn cấp (`HaltCondition`): Hết thọ nguyên, Kiệt sức, Gặp biến cố/quái thú/Vendetta phục kích, Tuyến đường bị phong tỏa.
8. **Động Cơ Đối Chiếu Chiến Lực Đa Hệ Thống (`CrossRealmPowerAlignmentEngine`):**
   - Chuẩn hóa mức chiến lực UCPT từ Tier 0 (Phàm nhân) đến Tier 8 (Đại La / Thánh Nhân / Sáng Thế Thần):
     - Tier 0: Dân thường, phàm nhân không tu vi (tuổi thọ 50-80).
     - Tier 1: Luyện Khí Kỳ / Kỵ sĩ tập sự / Pilot Mech hạng E-D / Dị năng F-E (Một địch trăm phàm nhân).
     - Tier 2: Trúc Cơ / Đại Hiệp Sĩ / Pilot Mech C-B.
     - Tier 3: Kim Đan / Thánh Kỵ Sĩ / Ace Pilot Mech A.
     - Tier 4: Nguyên Anh / Bán Thần / Chỉ huy hạm đội S.
     - Tier 5: Hóa Thần / Bán Thần Đỉnh Phong / Mech Titan SS (Đỉnh cao phàm giới).
     - **Tier 6: Tiên Nhân / Chân Thần Sơ Cấp / Thực Thể Năng Lượng / Cthulhu Phục Sinh** (Thần quốc riêng, thoát ly sinh tử phàm tục, thọ vạn niên).
     - **Tier 7: Kim Tiên / Thượng Vị Thần / Chúa Tể Tinh Vực (Văn minh Cấp IV)** (Kim tính bất hủ, bất tử bất diệt cục bộ, thọ kỷ nguyên).
     - **Tier 8: Đại La Kim Tiên / Chuẩn Thánh / Thánh Nhân / Sáng Thế Thần / Outer God (Azathoth)** (Nhảy ra khỏi thời gian, ý niệm sáng thế, vô lượng kiếp).
   - Ma trận tương khắc: Đấu khí áp sát khắc Ma pháp, Thánh quang diệt Tà ma, Hỏa lực Mech tầm xa áp đảo nhưng buồng lái dễ bị Thần thức công kích.
9. **Động Cơ Dao Động Kỷ Nguyên Tuyến Tính (`EpochCycleEngine`):**
   - Mô phỏng chu kỳ biến đổi môi trường thế giới kéo dài 60–120 năm:
     - `QI_DROUGHT` (Thời kỳ Mạt Pháp): Nồng độ linh khí giảm 80% $\implies$ Tiên đạo giảm 70% tốc độ tu luyện, khó đột phá; Võ đạo (luyện thể) và Thần đạo (hương hỏa) ít bị ảnh hưởng, vươn lên thống trị.
     - `MANA_SURGE` (Linh Bộc / Ma Triều): Nồng độ linh khí tăng 300% $\implies$ Tiên đạo và Ma pháp đột phá ầm ầm, kèm theo đại họa Yêu thú bạo loạn.
     - `COSMIC_EMP` (Bão Từ Trường): Vô hiệu hóa vi mạch Mech Tinh Tế $\implies$ Dị năng và Võ đạo/Tiên đạo áp đảo.
