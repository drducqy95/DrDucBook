# Phase 01: Domain Models & Contracts Expansion

Status: ⬜ Pending
Dependencies: Milestone P110

## Objective
Mở rộng hệ thống Domain Models và Contracts trong `GameContract.kt` để hỗ trợ 6 loại công trình mới, cơ chế giá dao động hiển thị upfront, cơ chế ẩn phần thưởng trước tương tác và lộ diện sau tương tác.

## Requirements
### Functional
1. **Bổ sung 6 `FacilityType`:**
   - `PLEASURE_PAVILION`: Tiên Lạc Phường / Thúy Hồng Lâu
   - `GAMBLING_DEN`: Kim Lục Hào / Tiên Gia Đổ Phường
   - `RENTAL_CAVE_DWELLING`: Lạc Ấp Động Thiên / Động Phủ Cho Thuê
   - `FORGE_SMITHY`: Thần Binh Các / Luyện Khí Phường
   - `TALISMAN_HALL`: Vạn Phù Đường / Chế Phù Điện
   - `ARRAY_SANCTUM`: Thiên Cơ Viện / Trận Pháp Đường
2. **Khai báo Models nghiệp vụ mới:**
   - `PleasureCompanionRank` (ORDINARY, TALENTED, HUA_KUI_HOA_KHOI) & `PleasureCompanionUi` (chứa giá tính sẵn hiển thị upfront, chân dung, danh hiệu)
   - `StoneOreGrade` (COMMON_ROUGH, CRYSTAL_JADE, CELESTIAL_METEORITE) & `StoneOreUi` (chứa giá mua hiển thị upfront, gợi ý thần thức, phần thưởng ẩn)
   - `CaveDwellingTier` (YELLOW, MYSTIC, EARTH, HEAVEN) & `RentalCaveUi` (giá thuê/tháng hiển thị upfront)
   - `ForgingRecipeUi`, `TalismanRecipeUi`, `ArrayFormationUi`
   - `HiddenRewardHintUi`: Chứa nhãn bí ẩn (ví dụ: `??? (Cơ duyên linh căn)` hoặc `??? (Biến số tâm ma)`)
   - `InteractionResultUi`: Chứa thông tin lộ diện chi tiết sau tương tác (Linh thạch nhận/mất, exp tu vi, điểm thuộc tính, đan dược, pháp bảo, kỳ ngộ đốn ngộ)
3. **Mở rộng `GameDialog`:**
   - `PleasurePavilion`, `GamblingDen`, `RentalCaveDwelling`, `ForgeSmithy`, `TalismanHall`, `ArraySanctum`, `InteractionResult` (Hộp thoại công bố kết quả lộ diện phần thưởng).
4. **Mở rộng `GameIntent`:**
   - Các hành động tương ứng với từng công trình.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/game/GameContract.kt`

## Test Criteria
- Toàn bộ models biên dịch sạch, tuân thủ `@Stable` và `ImmutableList`.
