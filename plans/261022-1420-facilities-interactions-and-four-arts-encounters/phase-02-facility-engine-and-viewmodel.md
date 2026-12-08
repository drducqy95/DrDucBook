# Phase 02: Facility Encounters Engine & ViewModel Core

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Xây dựng hạt nhân tính toán cơ duyên (`FacilityEncountersEngine`) và bổ sung toàn bộ xử lý nghiệp vụ cho 6 công trình mới cùng Tứ Đại Bách Nghệ trong `GameViewModel.kt`.

## Requirements
### Functional
1. **Phân bổ ngẫu nhiên công trình mở rộng (`generateFacilitiesForNode`):**
   - Thành trấn (`TOWN`): Bổ sung xác suất xuất hiện Thanh Lâu, Sòng Bạc, Động Phủ Thuê, Luyện Khí Phường, Chế Phù Đường.
   - Tông môn (`SECT`): Bổ sung Luyện Khí Các, Trận Pháp Viện, Tàng Kinh Các.
2. **Cơ Chế Cơ Duyên Ngẫu Nhiên (`FacilityEncountersEngine`):**
   - Xác suất kích hoạt: $P = 15\% + (\text{fortune} \times 0.2\%)$.
   - Sự kiện cơ duyên đa dạng theo ngữ cảnh công trình (ví dụ: Thanh Lâu gặp hoa khôi đốn ngộ song tu; Sòng Bạc gặp đạo tặc gian lận; Động Phủ đào được linh khoáng...).
3. **Logic Nghiệp Vụ Chuyên Sâu:**
   - **Sòng Bạc:** Lắc xí ngầu 3D pseudo-random, thuật toán Đổ Thạch (tỷ lệ ra cực phẩm ngọc dựa trên phẩm chất đá và thần thức người chơi).
   - **Thanh Lâu:** Tiêu tốn linh thạch, giảm tâm ma (-10% đến -30%), tăng khí huyết, nhận mật văn.
   - **Động Phủ:** Trừ tiền thuê theo tháng, bế quan tăng 150%-300% exp tu vi theo phẩm cấp động phủ, tự động trôi tháng.
   - **Tứ Đại Bách Nghệ:** Kiểm tra nguyên liệu kho đồ, tiêu hao chân khí/khí lực, tính toán phẩm cấp vật phẩm tạo ra và cập nhật kho đồ.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/game/GameViewModel.kt`
- `app/src/main/java/io/legado/app/domain/game/core/engine/FacilityEncountersEngine.kt`

## Test Criteria
- Các intent thực thi logic mượt mà, StateFlow phát trạng thái tức thì, không block Main Thread.
