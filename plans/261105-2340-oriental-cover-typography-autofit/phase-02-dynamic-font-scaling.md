# Phase 02: 2D Proportional Auto-Fit & Dynamic Vertical Step Spacing

Status: ⬜ Pending
Dependencies: Phase 01

## Objective
Cài đặt thuật toán tính toán tỷ lệ cỡ chữ và bước nhảy dọc (`stepY`) cân đối hoàn hảo: không quá to làm phình viền, không quá nhỏ làm cụm chữ lọt thỏm giữa ô.

## Requirements

### Functional
- [ ] Phân loại chiến lược bố cục theo số lượng từ:
  - $\le 4$ từ: Bố cục 1 cột đơn, cỡ chữ mục tiêu lớn ($\approx 38 - 48$px), chiếm $65\% - 78\%$ bề rộng ô.
  - $> 4$ từ: Bố cục 2 cột (phải sang trái), cỡ chữ mục tiêu vừa ($\approx 18 - 22$px), chiếm $65\% - 78\%$ bề rộng mỗi cột.
- [ ] Đo đạc bề rộng thực tế từng từ bằng `paint.measureText(token)`.
- [ ] Tính bước nhảy dọc `stepY` phân bổ đều khối chữ theo tỷ lệ vàng ($60\% - 75\%$ chiều cao ô).
- [ ] Căn giữa độc lập từng cột theo trục hoành và căn giữa toàn khối theo trục tung.
- [ ] Áp dụng tương tự cho Ô nhỏ (Tác giả): cỡ chữ $\approx 15 - 18$px, bước nhảy dọc trải đều $60\% - 70\%$ chiều cao ô nhỏ.

### Non-Functional
- [ ] Hiệu năng: $< 0.1$ms cho mỗi lần vẽ bìa sách.
- [ ] Không phụ thuộc vào kích thước màn hình hiển thị.

## Implementation Steps
1. [ ] Viết hàm tính toán `calculateBalancedLayout` trong `OrientalCoverRenderer.kt`.
2. [ ] Tích hợp vào `drawTitleInBigBox` và `drawAuthorInSmallBox`.
3. [ ] Đảm bảo chữ Hán CJK và tiếng Việt Latin đều được tính toán chuẩn xác.
