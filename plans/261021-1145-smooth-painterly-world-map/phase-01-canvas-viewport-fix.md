# Phase 01: Khắc Phục Toàn Diện Viewport & Nền Giấy Vô Tận

Status: ⬜ Pending  
Dependencies: None  

## Objective
Xóa bỏ hoàn toàn lỗi "bản đồ lọt thỏm" thành một hình chữ nhật nhỏ xíu đen xì giữa một màn hình xám xịt khi zoom out. Biến Viewport thành một không gian bản đồ thế giới sơn thủy vô tận (Infinite Seamless Canvas), lấp đầy 100% diện tích màn hình.

## Requirements
### Functional
- [ ] Nền giấy xuyến chỉ / giấy Tuyên (Parchment) vẽ lấp đầy toàn bộ Viewport vô tận, không bị co rút thành hộp chữ nhật.
- [ ] Hệ tọa độ thế giới ảo Virtual World Space được xác định rõ ràng: `WORLD_WIDTH = 2500f`, `WORLD_HEIGHT = 2500f`.
- [ ] Khi camera zoom hoặc pan, hệ thống tính toán ma trận viewport đảm bảo người chơi có thể lướt mượt mà tới mọi góc của Bát Hoang Đại Lục mà không thấy viền đen hay viền xám rách nát.
- [ ] Giới hạn Pan Clamping thông minh: Giữ cho đại lục luôn nằm trong tầm nhìn, có lực đàn hồi nhẹ (soft clamping).

### Non-Functional
- [ ] 60 FPS gesture tracking với `detectTransformGestures`.
- [ ] Không cấp phát `Paint` hoặc `Offset` mới trong từng khung hình render.

## Files to Create/Modify
- `app/src/main/java/io/legado/app/ui/game/EasternWorldMapScreen.kt` - Cấu trúc lại `EasternMapCanvas`, phân tách layer nền vô tận và layer thế giới biến đổi.

## Test Criteria
- [ ] Khi zoom out xuống 40%-50%, toàn bộ màn hình vẫn được phủ kín bởi họa tiết giấy cổ và đại dương vô tận, không xuất hiện hộp đen trôi nổi.
