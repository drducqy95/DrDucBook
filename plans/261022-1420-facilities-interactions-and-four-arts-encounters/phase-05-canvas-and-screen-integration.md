# Phase 05: Tích Hợp LocalFacilityCanvas Cấp 4 & Bản Đồ Cấp 3

Status: ⬜ Pending
Dependencies: Phase 03, Phase 04

## Objective
Tích hợp các công trình mới vào không gian 2D của `LocalFacilityCanvas` (Cấp 4) và cập nhật bộ định tuyến tương tác trong `EasternWorldMapScreen.kt`.

## Requirements
### Functional
1. **Mở rộng `LocalFacilityCanvas` (Bản đồ Cấp 4):**
   - Bổ sung biểu tượng đặc trưng, tên công trình và màu sắc biển hiệu cho 6 kiến trúc mới:
     - Thanh Lâu: Đèn lồng đỏ, lụa là đào sắc.
     - Sòng Bạc: Xí ngầu, hũ linh thạch kim sắc.
     - Động Phủ Thuê: Thạch môn phong ấn, linh vụ lượn quanh.
     - Luyện Khí: Lò rèn bốc lửa, đe búa thần binh.
     - Chế Phù: Bút lông thần thức, bùa chú bay bổng.
     - Trận Pháp: Đồ trận Bát Quái xoay chậm.
   - Khi người chơi click vào công trình mới, tu sĩ tiếp tục bay tới đích bằng `Animatable(Offset)` rồi mới mở Dialog.
2. **Định tuyến Dialogs trong `EasternWorldMapScreen.kt`:**
   - Nối toàn bộ 7 Dialogs mới vào khối `when (dialog)`.
   - Kết nối sự kiện cơ duyên ngẫu nhiên (`GameDialog.FacilityEncounter`) để hiển thị mượt mà trên nền game.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/game/LocalFacilityCanvas.kt`
- `app/src/main/java/io/legado/app/ui/game/EasternWorldMapScreen.kt`

## Test Criteria
- Không xảy ra đè giao diện, không giật lag hoạt ảnh khi chuyển cảnh từ di chuyển sang mở dialog.
