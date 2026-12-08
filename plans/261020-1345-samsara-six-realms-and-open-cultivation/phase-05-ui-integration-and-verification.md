# Phase 05: Tích Hợp UI M3, Cân Bằng Gameplay & Kiểm Thử Emulator

Status: ⬜ Pending
Dependencies: Phase 01, Phase 02, Phase 03, Phase 04

## 1. Mục Tiêu (Objective)
- Tích hợp toàn diện các hệ thống mới vào giao diện Jetpack Compose Material 3 Expressive của `EasternWorldMapScreen.kt`.
- Hoàn thiện trải nghiệm người dùng mượt mà, không giật lag, trực quan sinh động:
  - Thanh header hiển thị Chân Linh, Công Đức / Nghiệp Lực, Hình thái giáng sinh.
  - BottomSheet Luân Hồi Điện trang nhã cổ phong.
  - BottomSheet Cơ Duyên Tầm Đạo (cho phép chọn / đồng tu phân nhánh).
- Kiểm thử thực tế trên Android Emulator `emulator-5554`.

## 2. Requirements

### 2.1. Functional Requirements
- [ ] Xóa bỏ nút Luân Hồi chủ động trên Header.
- [ ] Thêm Composable `SamsaraTempleSheet`:
  - Trình bày 3 phần: Kiếp Thư Vắn Tắt, Huân Chương Thành Tựu, Đạo Quả Các.
  - Nút bấm lớn: **"Nhập Luân Hồi • Chuyển Sinh Kiếp Sau"** thực hiện chuyển sinh tự động và mở thẳng bản đồ vũ trụ tương ứng không hỏi gì thêm.
- [ ] Thêm Composable `EncounterDestinySheet`:
  - Hiển thị danh sách các phân nhánh tu luyện (Tiên, Võ, Thần, Nho, Phật, Kiếm, Yêu).
  - Cho phép người chơi lĩnh ngộ và đồng tu.
- [ ] Điều chỉnh linh hoạt thanh 5 nút MUD ở đáy màn hình theo hình thái nhân vật:
  - Nhân loại: `[Cơ Duyên / Đột Phá] [Thành Trấn] [Đồng Đạo] [Đấu Pháp] [Tĩnh Tọa]`
  - Cây cỏ: `[Thổ Nạp Quang Hợp] [Cắm Rễ Luyện Thể] [Cảm Ứng Địa Khí] [Kháng Kiếp Nạn] [Ngủ Say]`
  - Dã thú: `[Săn Mồi Huyết Khí] [Luyện Hoành Cốt] [Gầm Vang Sơn Lâm] [Khai Chiến] [Thổ Nạp]`

### 2.2. Non-Functional Requirements
- [ ] Biên dịch Kotlin và Dex 100% không lỗi (`:app:compileAppDebugKotlin`).
- [ ] Giao diện tương thích chuẩn màn hình 900x1600 và các tỉ lệ phổ biến.
- [ ] Sử dụng triệt để project widgets: `AppText`, `NormalCard`, `AppScaffold`, `GlassMediumFlexibleTopAppBar`.

## 3. Implementation Steps
1. Triển khai `SamsaraTempleSheet.kt` và `EncounterDestinySheet.kt`.
2. Gắn kết Contract Intents và State trong `EasternWorldMapScreen.kt`.
3. Cập nhật `GameViewModel.kt` điều phối toàn bộ StateFlow và SharedFlow.
4. Chạy Gradle build debug.
5. Cài đặt APK lên `emulator-5554` qua adb.
6. Chụp màn hình xác thực các kịch bản:
   - Tử vong mở Luân Hồi Điện
   - Mua Đạo Quả và xem thành tựu
   - Chuyển sinh tự động
   - Cơ duyên đồng tu nhiều hệ thống
   - Trải nghiệm sinh tồn cây cỏ / dã thú.

## 4. Files to Create / Modify
- `app/src/main/java/io/legado/app/ui/game/sheet/SamsaraTempleSheet.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/ui/game/sheet/EncounterDestinySheet.kt` (Tạo mới)
- `app/src/main/java/io/legado/app/ui/game/EasternWorldMapScreen.kt` (Cập nhật)
- `app/src/main/java/io/legado/app/ui/game/GameContract.kt` (Cập nhật)
- `app/src/main/java/io/legado/app/ui/game/GameViewModel.kt` (Cập nhật)

## 5. Test Criteria
- [ ] Toàn bộ test suite và compile Kotlin thành công.
- [ ] Người chơi trải nghiệm mượt mà không có bất kỳ crash hoặc ANR nào trên emulator.
