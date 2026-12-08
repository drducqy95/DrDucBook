# Phase 05: Real Novel Benchmark & Legado Integration

Status: ⬜ Pending
Dependencies: Phase 04

## 1. Objective
Kiểm định đối đầu chất lượng dịch thuật giữa bản **Qwen 2.5 0.5B v3 (hiện tại)** và **Spark-X2.6-1.7B v3 (mới)** trên cùng bộ 8 đoạn trích thực tế từ 3 tiểu thuyết:
1. *Chủ Thần Đại Đạo* (Tiên hiệp/Huyền huyễn - kiểm tra xem `水滴` có còn bị dịch thành "nước bọt" không, `量子智能副脑` có tuân thủ Glossary không).
2. *Tử Thần Vô Hạn* (Anime/Manga - kiểm tra xem `天锁斩月` có còn bị thành "Tên trời lệnh Tên" không, có giữ được `Tensa Zangetsu` không).
3. *Thái Nhất Đạo Quả* (Tu chân huyền môn - kiểm tra xem `九品道果` có còn bị dịch thành "cấp bảy" không, chữ Hán có bị sót không).

## 2. Acceptance Criteria
- [ ] Tỷ lệ sót chữ Hán = 0%.
- [ ] Tuân thủ Glossary 100%.
- [ ] Không có ảo giác từ vựng kỳ dị (loại bỏ hoàn toàn các lỗi như "nhúc nharded", "nước bọt").
- [ ] Tốc độ suy luận trên Android đạt $\ge 12 - 20\text{ token/s}$ (với GPU OpenCL) hoặc $\ge 7 - 10\text{ token/s}$ (với CPU nhiều luồng).
