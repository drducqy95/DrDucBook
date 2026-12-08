# Phase 01: Nâng Cấp LuatNhan & Cú Pháp Ngữ Pháp QT2025

Status: ⬜ Pending
Dependencies: None

## 1. Mục Tiêu (Objective)
Hoàn thiện tệp luật nhân `LuatNhan.txt` và engine `qt2025_engine.py` để hệ thống chuyển đổi QuickTranslator tạo ra các câu văn tiếng Việt đúng ngữ pháp tự nhiên, đảo ngữ chính xác cấu trúc định ngữ, loại bỏ triệt để từ thừa ngữ pháp tiếng Hán (`đích`, `địa`, `đắc`).

## 2. Yêu Cầu Chi Tiết (Requirements)

### 2.1. Cấu Trúc Ngữ Pháp Cần Xử Lý Trong LuatNhan
- **Đảo ngữ Định ngữ - Danh từ (`Định ngữ + đích + Danh từ` -> `Danh từ + Định ngữ`):**
  - Màu sắc + danh từ: `màu đen đích áo choàng` -> `áo choàng màu đen`
  - Tính từ chỉ kích thước/quy mô: `khổng lồ đích bàn tay` -> `bàn tay khổng lồ`
  - Âm thanh/khí thế: `kinh thiên động địa đích tiếng gầm` -> `tiếng gầm kinh thiên động địa`
  - Môi trường/cảnh quan: `nguyên thủy đích rừng rậm` -> `rừng rậm nguyên thủy`
- **Cấu trúc Giới từ Khung (Framed Prepositions):**
  - `tại... bên trong / trung` -> `trong...`
  - `tại... thượng / trên` -> `trên...`
  - `tại... hạ / dưới` -> `dưới...`
  - `tại... tiền / trước` -> `trước...`
- **Cấu trúc Sở Hữu Cách:**
  - `[Đại từ / Danh từ] đích [Vật phẩm / Đặc tính]` -> `[Vật phẩm] của [Đại từ]`
  - Ví dụ: `hắn đích phụ thân` -> `phụ thân của hắn / cha hắn`, `ta đích phi kiếm` -> `phi kiếm của ta`.
- **Cấu trúc Câu Chữ Ba (把) và Bị (被):**
  - `đem... bắt lấy` -> `bắt lấy...`
  - `bị... đánh bại` -> `bị... đánh bại`
- **Khử triệt để tàn dư từ đệm:**
  - Loại bỏ các từ `đích`, `địa`, `đắc` đứng vô nghĩa sau trạng từ, phó từ, hoặc cuối vế câu trước dấu chấm phẩy.

### 2.2. Nâng Cấp Engine `qt2025_engine.py`
- Tích hợp parser nạp động các mẫu regex từ `LuatNhan.txt`.
- Hỗ trợ biến thay thế ngữ pháp: `{n}` (danh từ/thực thể), `{v}` (động từ), `{a}` (tính từ), `{s}` (số từ).
- Thực thi tối ưu tốc độ < 25ms / chương (đảm bảo batch convert mượt mà).

## 3. Tệp Tin Tác Động (Files to Modify)
- `dist/assets_raw_backup/offline/qt2025/LuatNhan.txt`
- `tools/qt2025_engine.py`
- `tools/test_luatnhan_grammar.py`

## 4. Tiêu Chí Kiểm Thử (Test Criteria)
- [ ] Các câu chứa `đích` đảo ngữ chính xác sang cấu trúc thuần Việt (không còn `màu trắng đích kiếm`).
- [ ] Không xuất hiện lỗi cú pháp hoặc crash khi parse hàng trăm nghìn ký tự.
- [ ] Kết quả kiểm thử benchmark trên 50 câu mẫu đạt 100% ngữ pháp tự nhiên.
