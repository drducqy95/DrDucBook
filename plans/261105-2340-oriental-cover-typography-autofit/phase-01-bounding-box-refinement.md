# Phase 01: Bounding Box Refinement & Safe Inset Definition

Status: ⬜ Pending
Dependencies: None

## Objective
Xác định chính xác vùng an toàn khả dụng (Inner Safe Bounds) bên trong ô to (Tên sách) và ô nhỏ (Tác giả), triệt tiêu hoàn toàn nguy cơ chữ đè lên hoặc phình qua đường viền đôi đen-trắng của khung vẽ tay.

## Requirements

### Functional
- [ ] Xác định tọa độ viền trong (Inner Bounding Box) cho Ô To ($X_{\min}=402$, $X_{\max}=550$, $Y_{\min}=100$, $Y_{\max}=624$).
- [ ] Xác định tọa độ viền trong cho Ô Nhỏ ($X_{\min}=565$, $X_{\max}=628$, $Y_{\min}=534$, $Y_{\max}=828$).
- [ ] Thiết lập lề đệm an toàn (`safeInsetX` $\approx 8-12$px, `safeInsetY` $\approx 14-16$px trên ảnh gốc 659x1024, chuẩn hóa theo tỷ lệ `ratio`).

### Non-Functional
- [ ] Đảm bảo tính toán độc lập với độ phân giải màn hình hoặc kích thước canvas (`viewWidth`, `viewHeight`).

## Implementation Steps
1. [ ] Cập nhật các hằng số tỷ lệ inner bounds trong `OrientalCoverRenderer.kt`.
2. [ ] Tạo struct/data class `SafeBoxBounds` chứa tọa độ `(left, top, right, bottom, width, height)` sau khi đã trừ padding.

## Files to Modify
- `app/src/main/java/io/legado/app/ui/widget/image/OrientalCoverRenderer.kt`
