# Plan: Oriental Calligraphic Cover Typography & Balanced Optical Proportions

Created: 2026-11-06T00:05:00+07:00
Status: ✅ Complete
Milestone: P179

## Overview
Giải quyết triệt để yêu cầu của người dùng:
**"Cỡ chữ cần vừa với kích thước ô, chứ không to hay nhỏ quá"**

Cụ thể:
1. **Không bị to quá (Không phình/tràn viền):**
   - Lùi lề an toàn (`safeInsetX` = 10-14px, `safeInsetY` = 14-18px) khỏi khung viền đôi đen-trắng của ô vẽ tay.
   - Luôn đo chính xác bề rộng thực tế từng từ bằng `paint.measureText(token)` và giới hạn bề rộng từ tối đa $\le 78\%$ độ rộng cột khả dụng.
2. **Không bị nhỏ quá (Không bị co rúm thành một cụm bé tí ở giữa ô):**
   - Với tựa sách ngắn (1-4 từ: "Cổ Chân Nhân", "Mục Thần Ký", "Toàn Chức Cao Thủ"), giữ ở 1 cột đơn, cho phép cỡ chữ to rõ ràng ($\approx 38 - 48$px) chiếm $65\% - 75\%$ bề rộng ô.
   - Phân bố khoảng cách bước nhảy dọc (`stepY`) cân đối giữa các từ theo tỷ lệ vàng (chiếm $60\% - 75\%$ chiều cao ô), thay vì dồn sát vào nhau theo khoảng cách dòng nhỏ thông thường.
   - Tên dài (> 4 từ) tự động chia 2 cột từ phải sang trái, cỡ chữ $\approx 18 - 22$px, vừa vặn cân xứng trong từng nửa ô.
3. **Ô nhỏ (Tác giả):**
   - Cỡ chữ vừa vặn ($\approx 15 - 18$px) chiếm $\approx 70\%$ bề rộng ô nhỏ.
   - Các từ của tên tác giả được phân bổ trải đều dọc theo $60\% - 70\%$ chiều cao ô nhỏ, căn giữa ngay ngắn.

## Tech Stack
- Android Canvas, Paint, TextPaint, Typeface (`OrientalCoverRenderer.kt`)
- Calligraphy Fonts: `Charm-Bold.ttf` (Latin / Việt), `MaShanZheng-Regular.ttf` (Hán tự)
- Unit Testing: `OrientalCoverAndDictTest.kt`

## Phases

| Phase | Name | Status | Progress |
|---|---|---|---|
| 01 | Bounding Box Refinement & Safe Inset Margins | ✅ Complete | 100% |
| 02 | 2D Proportional Auto-Fit & Dynamic Vertical Step Spacing | ✅ Complete | 100% |
| 03 | Unit Testing, Visual Regression & APK Rebuild | ✅ Complete | 100% |

## Implementation Summary
- Đã cài đặt hoàn chỉnh `OrientalCoverRenderer.kt` với thuật toán co giãn 2 chiều và bước nhảy dọc tự thích ứng.
- Đã bổ sung Unit Test trong `OrientalCoverAndDictTest.kt` kiểm tra các tỷ lệ inner bounds và phân giải tên hiển thị.
- Đã biên dịch thành công APK Debug: `app-app-arm64-v8a-debug.apk` (178 MB).
