# Phase 02: Động Cơ Vẽ Địa Hình Sơn Thủy Hữu Tình (Painterly Procedural Terrain)

Status: ⬜ Pending  
Dependencies: Phase 01  

## Objective
Thay thế toàn bộ các hình khối hình học phẳng (tam giác xám đen thô thiển, vòng tròn xanh phẳng) bằng thuật toán vẽ địa hình sơn thủy thủy mặc nghệ thuật tương đương hình mẫu Kiếm Hiệp và Quỷ Cốc Bát Hoang.

## Requirements
### Functional
- [ ] **Rặng Núi Đa Đỉnh (Multi-peak Mountain Ridges):**
  - Không vẽ tam giác đơn độc. Thay vào đó vẽ rặng núi gồm nhiều đỉnh núi nhấp nhô đan xen (3-5 đỉnh núi liên hoàn).
  - Áp dụng shading đổ bóng thủy mặc: sườn đón ánh sáng (sáng hơn), sườn đổ bóng (màu mực đậm), đỉnh núi phủ tuyết trắng hoặc sương khói mờ.
  - Phù Không Sơn: Dãy núi bay lơ lửng có đám mây cuộn tròn nâng đỡ phía dưới.
- [ ] **Đông Hải & Duyên Hải Trữ Tình (Turquoise Oceans & Coastal Beaches):**
  - Nước biển xanh ngọc bích viền duyên hải với chuyển sắc gradient tự nhiên.
  - Vẽ dải bãi cát vàng nhạt mềm mại ngăn cách giữa đất liền và mặt nước biển.
  - Bọt sóng vỗ bờ (Wave surf ripples) uốn lượn nhấp nhô theo hình dáng bờ biển.
- [ ] **Đại Giang & Hồ Nước (Organic Meandering Rivers & Lakes):**
  - Dòng sông có độ rộng nở dần từ thượng nguồn (khe núi) ra hạ lưu (cửa biển).
  - Mặt hồ có sắc lam ngọc sâu thẳm, bờ hồ có bãi lau sậy và gợn sóng đồng tâm.
- [ ] **Vùng Đất Sa Mạc & Hoang Mạc Tây Côn Lôn:**
  - Vùng Tây Bắc có dải cát vàng nhạt phong cách sa mạc mê cung, chuyển tiếp êm dịu vào bình nguyên xanh.

### Non-Functional
- [ ] Tất cả các đường cong Path (núi, sông, bờ biển) được cache hoặc tính toán trước, tránh alloc trong Canvas draw loop.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/game/core/algorithm/OrganicTerrainEngine.kt` - Thuật toán sinh đường nét dãy núi đa đỉnh và bờ biển.
- `app/src/main/java/io/legado/app/domain/game/core/model/WorldGeography.kt` - Bổ sung thông tin rặng núi đa đỉnh `ridgePoints`, bờ cát `beachPolygons`.
- `app/src/main/java/io/legado/app/ui/game/EasternWorldMapScreen.kt` - Render lớp địa hình sơn thủy.

## Test Criteria
- [ ] Núi non hiện lên như tranh thủy mặc với đỉnh cao thấp và vân núi đổ bóng, không còn hình tam giác phẳng.
- [ ] Biển cả có bờ cát và bọt sóng mềm mại, sông ngòi uốn lượn tự nhiên.
