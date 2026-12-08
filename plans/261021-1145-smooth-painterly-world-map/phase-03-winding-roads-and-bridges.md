# Phase 03: Mạng Lưới Quan Đạo Uốn Lượn & Cầu Đá Vượt Sông

Status: ⬜ Pending  
Dependencies: Phase 02  

## Objective
Thay thế các đoạn thẳng vector cứng nhắc bằng mạng lưới đường bộ cổ phong (sơn đạo, quan đạo, dịch đạo) uốn lượn men theo thung lũng và rặng núi, tích hợp cầu đá tự nhiên khi vượt qua các dòng sông.

## Requirements
### Functional
- [ ] **Sơn Đạo Uốn Lượn (Spline Road Paths):**
  - Giữa 2 cứ điểm có liên kết Gabriel Graph, không nối đường thẳng tắp mà sử dụng Catmull-Rom spline tạo độ võng uốn lượn tự nhiên men theo địa hình.
  - Kiểu đường: Màu hoàng thổ / đất nung cổ (`Color(0xFFC4A47C)` hoặc `Color(0xFF8D6E63)`), nét đứt đôi phong cách bản đồ địa lý cổ trang.
- [ ] **Cầu Đá Vượt Sông (Stone Bridges & Ferries):**
  - Thuật toán kiểm tra giao cắt giữa đường bộ và dòng sông/hồ nước.
  - Khi một con đường cắt ngang sông, tự động vẽ biểu tượng Cầu Đá (Stone Bridge icon) hoặc Bến Đò (Ferry Dock mark) thay vì đường đâm thẳng xuống nước.
- [ ] **Lộ trình di chuyển (Active Movement Path):**
  - Hiệu ứng ánh hào quang vàng rực uốn lượn theo đúng đường cong sơn đạo khi người chơi chọn điểm đến.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/domain/game/core/algorithm/OrganicTerrainEngine.kt` - Tính toán Spline đường đi và điểm giao cắt sông cầu đá.
- `app/src/main/java/io/legado/app/ui/game/EasternWorldMapScreen.kt` - Render quan đạo và biểu tượng cầu đá trên Canvas.

## Test Criteria
- [ ] Các tuyến đường nối giữa các thành trấn uốn lượn mềm mại như đường mòn trên ảnh mẫu.
- [ ] Tại điểm đường cắt sông có biểu tượng cầu đá hoặc bến đò rõ ràng.
