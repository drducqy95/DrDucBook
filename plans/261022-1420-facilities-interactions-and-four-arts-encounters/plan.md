# Plan: Hệ Thống Công Trình Đa Dạng (Thanh Lâu, Sòng Bạc, Động Phủ Cho Thuê), Tứ Đại Bách Nghệ & Cơ Duyên Quỷ Cốc Bát Hoang (Milestone P111)

Created: 2026-10-22T14:20:00+07:00
Updated: 2026-10-22T15:10:00+07:00
Status: 🟡 In Progress (Awaiting User Proceed)
Current Phase: Phase 01

## 1. Overview & Core Principles
Mở rộng thế giới tu tiên theo chiều sâu mô phỏng thế giới sống của Quỷ Cốc Bát Hoang với 2 nguyên tắc thiết kế trọng yếu:
1. **Giá Cả Dao Động Theo Cấp Bậc & Hiển Thị Ngay Từ Đầu:**
   - Giá không cố định mà dao động tùy cấp bậc NPC (Ví dụ: Hoa khôi vs Kỹ nữ bình thường), phẩm cấp quặng đá, đẳng cấp động phủ.
   - Giá được tính toán và hiển thị rõ ràng trên UI trước khi tương tác.
2. **Cơ Chế Mù Thưởng (Ẩn Chi Tiết Phần Thưởng Trước Khi Tương Tác):**
   - Trước khi thực hiện hành động, toàn bộ chi tiết phần thưởng bị ẩn giấu dưới dạng `??? (Biến số huyền bí)`.
   - Chỉ sau khi hoàn tất tương tác, hộp thoại kết quả (`InteractionResultModalDialog`) mới lộ diện cụ thể toàn bộ phần thưởng, thuộc tính và kỳ ngộ.

## 2. Danh Sách Công Trình & Tứ Đại Bách Nghệ
1. **Kiến Trúc Thế Tục & Dịch Vụ Tu Tiên:**
   - **Thanh Lâu (`PLEASURE_PAVILION`):** Thưởng ca vũ, song tu tẩm bổ, giảm tâm ma, thám thính mật văn môn phái.
   - **Sòng Bạc (`GAMBLING_DEN`):** Xúc xắc Đạo Lục Cửu, Đổ Thạch giám bảo cắt quặng thô hồi hộp.
   - **Động Phủ Cho Thuê (`RENTAL_CAVE_DWELLING`):** Thuê động phủ 4 cấp (Hoàng, Huyền, Địa, Thiên), bế quan an toàn đột phá exp, trồng dược thảo tại tiểu linh điền.
2. **Tứ Đại Bách Nghệ Tu Tiên:**
   - **Luyện Đan Các (`ALCHEMY_FURNACE`):** Nâng cấp hỏa hầu, đan văn cực phẩm, đan lôi, đan linh.
   - **Luyện Khí Phường (`FORGE_SMITHY`):** Rèn pháp bảo (Phi kiếm, giáp, giới chỉ), tôi luyện phôi khoáng thạch, thức tỉnh khí linh.
   - **Chế Phù Đường (`TALISMAN_HALL`):** Chu sa, phù chỉ, vẽ phù chú công kích, phòng hộ, độn thuật; tiên thiên thần phù.
   - **Trận Pháp Viện (`ARRAY_SANCTUM`):** Khắc trận bàn, trận kỳ di động dã ngoại; khảo nghiệm phá giải cổ trận.
3. **Cơ Duyên Kiến Trúc (Fortuitous Encounters Engine):**
   - Xác suất kích hoạt dựa trên chỉ số Khí Vận (`character.fortune`).

## 3. Phases Roadmap

| Phase | Tên Giai Đoạn | Mục Tiêu Chính | Trạng Thái |
|---|---|---|---|
| 01 | **Domain Models & Contracts Expansion** | Khai báo 6 FacilityType, models giá dao động, spec ẩn thưởng, interaction result | ⬜ Pending |
| 02 | **Facility Encounters Engine & ViewModel Core** | Engine tính toán giá động, giải mã thưởng ẩn, xử lý xúc xắc, đổ thạch, bế quan, 4 nghề | ⬜ Pending |
| 03 | **UI Dialogs Thế Tục & Dịch Vụ Tu Chân** | `PleasurePavilionDialog`, `GamblingDenDialog`, `RentalCaveDwellingDialog` (Giá upfront, thưởng ẩn) | ⬜ Pending |
| 04 | **UI Dialogs Tứ Đại Bách Nghệ & Kết Quả Lộ Diện** | `ForgeSmithyDialog`, `TalismanHallDialog`, `ArraySanctumDialog`, `InteractionResultModalDialog` | ⬜ Pending |
| 05 | **Tích Hợp LocalFacilityCanvas Cấp 4 & Cấp 3** | Bổ sung sprite/icon, điều phối tu sĩ di chuyển, kết nối luồng Dialog -> Tương tác -> Kết quả | ⬜ Pending |
| 06 | **Unit Tests, Verification & Release Dispatch** | Viết `FacilityEncountersAndCraftingEngineTest`, test pass 100%, build APK & upload Telegram | ⬜ Pending |

## 4. Quick Commands
- Bắt đầu thực thi: `/code phase-01`
- Kiểm tra tiến độ: `/next`
- Lưu bộ nhớ dài hạn: `/save-brain`
