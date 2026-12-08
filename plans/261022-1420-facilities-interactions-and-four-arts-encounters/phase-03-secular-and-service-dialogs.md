# Phase 03: UI Dialogs Thế Tục & Dịch Vụ Tu Chân (Thanh Lâu, Sòng Bạc, Động Phủ Thuê)

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

## Objective
Xây dựng 3 giao diện Dialog chuyên biệt cho các hoạt động giải trí và dịch vụ tu tiên đậm chất thế tục tiên hiệp.

## Requirements
### Functional
1. **`PleasurePavilionDialog.kt` (Thanh Lâu / Tiên Lạc Phường):**
   - Theme màu đỏ son / hồng đào cổ phong (`Color(0xFF5A1E2A)`, `Color(0xFFFFB3BA)`).
   - Danh sách mỹ nhân / cầm cơ với tranh vẽ và tài nghệ.
   - Các hành động: Nghe Đàn Ngâm Thơ (50 Linh thạch), Phẩm Trà Thưởng Vũ (100 Linh thạch), Song Tu Chỉ Điểm (300 Linh thạch), Nghe Lén Mật Tin Tông Môn (150 Linh thạch).
2. **`GamblingDenDialog.kt` (Kim Lục Hào / Đổ Phường):**
   - Theme vàng kim / súc sắc ngọc bích (`Color(0xFFD4AF37)`, `Color(0xFF1E3A2F)`).
   - Tab 1: Đạo Lục Cửu (Lắc 3 xí ngầu, chọn Tài/Xỉu/Bộ Ba, nút "Lắc Bát" với animation xoay xúc xắc).
   - Tab 2: Tiên Gia Đổ Thạch (Mua quặng thô, soi thần thức, nút "Giải Thạch/Cắt Đá" hồi hộp mở phần thưởng).
3. **`RentalCaveDwellingDialog.kt` (Lạc Ấp Động Phủ):**
   - Theme lam ngọc / động thiên tĩnh mịch (`Color(0xFF1E2F38)`, `Color(0xFF64B5F6)`).
   - Chọn loại động phủ: Hoàng Cấp (Tụ Linh x1.2), Huyền Cấp (x1.5), Địa Cấp (x2.0), Thiên Cấp (x3.0).
   - Nút "Thuê Động Phủ", "Bế Quan Tu Luyện" (chọn số tháng), "Chăm Sóc Linh Điền".

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/game/dialog/PleasurePavilionDialog.kt`
- `app/src/main/java/io/legado/app/ui/game/dialog/GamblingDenDialog.kt`
- `app/src/main/java/io/legado/app/ui/game/dialog/RentalCaveDwellingDialog.kt`

## Test Criteria
- Dialog hiển thị đúng phong cách Material 3 Expressive, không tràn màn hình, hỗ trợ Dark Mode.
