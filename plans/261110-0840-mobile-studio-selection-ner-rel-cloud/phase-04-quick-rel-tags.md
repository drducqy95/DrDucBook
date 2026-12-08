# Phase 04: Gán Quan Hệ Nhanh Từ Tag Sẵn Có (Quick-REL Tag Cloud & Auto-Address)

Status: ✅ DONE
Dependencies: Phase 03

## 1. Mục Tiêu (Objective)
Thực thi trọn vẹn yêu cầu:
**"Hoàn thiện tính năng gán relationship giữa các thực thể bằng cách chọn nhanh từ tag sẵn"**

Loại bỏ hoàn toàn việc phải gõ phím thủ công phức tạp khi tạo quan hệ xưng hô: Người dùng chỉ cần chạm chọn Nhân vật A, chạm chọn Nhân vật B từ các tag có sẵn, sau đó chạm vào tag vai vế để hệ thống tự động điền cách xưng hô hai chiều (A -> B và B -> A).

## 2. Các Thành Phần Giao Diện & Logic

### 2.1. Đám Mây Nhân Vật (Character Tag Cloud)
- Liệt kê toàn bộ các nhân vật (`PER`) có trong chương hiện tại và trong `novel_knowledge_base.json`.
- Người dùng chạm vào nhân vật thứ nhất ➔ Tự động gán vào **Nhân Vật A**.
- Người dùng chạm vào nhân vật thứ hai ➔ Tự động gán vào **Nhân Vật B**.
- Có nút đảo chiều nhanh (`🔄 Đảo Chiều A ↔ B`).

### 2.2. Bộ Tag Vai Vế Quan Hệ 1-Chạm (Preset Role Tags)
Người dùng chỉ cần chạm 1 trong các thẻ vai vế sau:
1. `👨‍🏫 Sư Đồ (Thầy - Trò)`:
   - Vai vế: `Sư đồ`
   - Chiều A -> B: `sư phụ / lão sư`
   - Chiều B -> A: `đồ nhi / nghịch đồ`
2. `⚔️ Huynh Đệ / Tỷ Muội`:
   - Vai vế: `Huynh đệ`
   - Chiều A -> B: `huynh / đại ca`
   - Chiều B -> A: `đệ / nhị đệ`
3. `🏫 Đồng Môn / Bạn Cùng Lớp`:
   - Vai vế: `Đồng môn`
   - Chiều A -> B: `sư huynh / các hạ`
   - Chiều B -> A: `sư đệ`
4. `💀 Tử Địch / Kẻ Thù`:
   - Vai vế: `Tử địch`
   - Chiều A -> B: `ngươi / nghiệt súc`
   - Chiều B -> A: `ngươi / cẩu tặc`
5. `👑 Chủ Tớ / Thượng Cấp`:
   - Vai vế: `Chủ tớ`
   - Chiều A -> B: `thuộc hạ / tiểu nhân`
   - Chiều B -> A: `chủ thượng / đại nhân`
6. `❤️ Tình Lữ / Vợ Chồng`:
   - Vai vế: `Phu thê / Tình lữ`
   - Chiều A -> B: `chàng / phu quân`
   - Chiều B -> A: `nàng / nương tử`
7. `📜 Tiền Bối - Hậu Bối`:
   - Vai vế: `Tiền bối - Vãn bối`
   - Chiều A -> B: `tiền bối / lão nhân gia`
   - Chiều B -> A: `tiểu tử / vãn bối`

### 2.3. Cho Phép Tùy Biến Nhanh
- Sau khi chọn tag mẫu, các ô xưng hô được tự động điền sẵn, người dùng vẫn có thể sửa nhanh vài chữ nếu muốn trước khi bấm **Lưu Quan Hệ**.
- Khi lưu:
  - Tự động bổ sung vào Bảng Quan Hệ (REL) của chương hiện tại.
  - Tự động đồng bộ vào `novel_knowledge_base.json`.

## 3. Tiêu Chí Kiểm Thử
- [ ] Chạm vào 2 tag nhân vật điền chính xác vào ô Nhân vật A và B.
- [ ] Chạm vào tag vai vế tự động điền chính xác cả 2 chiều A -> B và B -> A.
- [ ] Dữ liệu quan hệ lưu thành công và hiển thị ngay trên bảng REL.
