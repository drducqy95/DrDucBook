# Phase 04: UI Dialogs Tứ Đại Bách Nghệ & Kỳ Ngộ Kiến Trúc

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02

## Objective
Xây dựng 4 hộp thoại chuyên sâu cho Tứ Đại Bách Nghệ (Luyện Khí, Chế Phù, Trận Pháp) và Popup Cơ Duyên Kiến Trúc ngẫu nhiên.

## Requirements
### Functional
1. **`ForgeSmithyDialog.kt` (Luyện Khí Phường):**
   - Theme hỏa diễm / đồng đen (`Color(0xFF8B2500)`, `Color(0xFFFF8C00)`).
   - Chọn loại pháp bảo chế tác: Phi Kiếm, Giáp Hộ Thể, Linh Giới.
   - Chọn phôi khoáng thạch, nút "Tôi Luyện", thanh tỷ lệ xuất hiện Khí Linh sơ sinh.
2. **`TalismanHallDialog.kt` (Chế Phù Đường):**
   - Theme hoàng chỉ / chu sa đỏ (`Color(0xFFB22222)`, `Color(0xFFDAA520)`).
   - Danh sách phù lục: Phù Tấn Công (Lôi, Hỏa), Phù Phòng Ngự (Kim Cương), Phù Độn Thuật (Thần Hành).
   - Tiêu hao Chu sa, Giấy phù; nút "Hạ Bút Vẽ Phù", tỷ lệ Tiên Thiên Thần Phù.
3. **`ArraySanctumDialog.kt` (Trận Pháp Viện):**
   - Theme đồ hình bát quái / trận văn huyền ảo (`Color(0xFF1C2833)`, `Color(0xFF5DADE2)`).
   - Chế tác Trận Bàn / Trận Kỳ để mang theo dã ngoại.
   - Thử thách "Phá Giải Tàn Trận": mini puzzle đơn giản nhận truyền thừa trận đạo.
4. **`FacilityEncounterDialog.kt` (Kỳ Ngộ Công Trình):**
   - Hộp thoại popup khi kích hoạt cơ duyên ngẫu nhiên.
   - Hiển thị tranh minh họa, đoạn văn cốt truyện tiên hiệp cuốn hút.
   - 2 đến 3 nút lựa chọn phản ứng của đạo hữu kèm theo hệ quả tức thì.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/game/dialog/ForgeSmithyDialog.kt`
- `app/src/main/java/io/legado/app/ui/game/dialog/TalismanHallDialog.kt`
- `app/src/main/java/io/legado/app/ui/game/dialog/ArraySanctumDialog.kt`
- `app/src/main/java/io/legado/app/ui/game/dialog/FacilityEncounterDialog.kt`

## Test Criteria
- Hiển thị tương thích trên cả điện thoại màn hình nhỏ và máy tính bảng / giả lập.
