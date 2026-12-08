# Ma Trận Tiêu Chuẩn Kiểm Định Chất Lượng Dataset (Quality Gates Matrix)

Tất cả các mẫu dữ liệu huấn luyện phải vượt qua các cổng kiểm định sau:

| Tiêu Chí | Ngưỡng Cho Phép | Hành Động Khi Vi Phạm |
|---|---|---|
| **Tỷ Lệ Từ (Word Ratio)** | `0.45 <= vi_words / zh_chars <= 2.2` | Đánh dấu dị thường, yêu cầu căn chỉnh lại DP |
| **Tỷ Lệ Ký Tự (Char Ratio)** | `1.4 <= vi_chars / zh_chars <= 6.8` | Đánh dấu lệch đoạn câu |
| **Độ Dài Tối Thiểu** | `zh_len >= 3` và `vi_len >= 3` | Loại bỏ các câu vụn vô nghĩa |
| **Bảo Toàn Thực Thể** | 100% nhân vật chính trong `[ZH]` có trong `[VI]` | Bổ sung tên nhân vật chuẩn vào bản dịch |
| **Phát Hiện Watermark** | 0% watermark (`truyenfull`, `metruyenchu`,...) | Tự động loại bỏ câu chứa watermark |
| **Zero-Pollution Convert** | 0% ký tự của bản Convert thô trong mẫu train | Chặn xuất dữ liệu, chỉ lấy song ngữ sạch |
| **Độ Phủ NER/REL** | 100% (270 / 270 chương) | Bổ sung bảng NER và REL trước khi đóng gói |
