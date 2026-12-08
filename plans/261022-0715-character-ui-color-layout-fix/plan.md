# Plan: Tối Ưu Bảng Nhân Vật Bát Hoang - Thu Gọn Icon, Block Nhỏ, Hạn Chế Cuộn & Fix Lỗi Màu

Created: 2026-10-22T07:25:00+07:00
Status: 🟡 Planning / In Progress
Milestone: P107

## 1. Overview & Mục Tiêu Thiết Kế Mới

Theo yêu cầu mới nhất của người dùng:
> **"cần thu gọn hiển thị bằng icon, dùng các block nhỏ, tối ưu hiển thị, hạn chế tối đa việc cuộn"**

### Các Vấn Đề Cần Giải Quyết:
1. **Lỗi Màu:** Triệt tiêu hoàn toàn chữ đen chìm trên nền tối do `AppText` fallback về `LegadoTheme.colorScheme.onSurface` trong Light Mode. Gán màu tường minh cho toàn bộ 100% text và buttons.
2. **Loại Bỏ Lãng Phí Không Gian (Zero-Scroll First):**
   - Hiện tại: Avatar khổng lồ (110dp), các card xếp dọc cồng kềnh với padding 14dp, danh sách văn bản dài dòng khiến chiều cao vượt quá 1000dp $\rightarrow$ phải cuộn nhiều trang mệt mỏi.
   - Giải pháp mới: Chuyển toàn bộ sang **Kiến trúc Bảng Điều Khiển Cổ Phong (Xianxia Compact HUD Dashboard)**:
     - Biểu tượng hóa tối đa (Icon-First).
     - Gom nhóm theo Block nhỏ / Micro-Tiles / Chip lưới.
     - Tab Ngoại Hình: 100% vừa vặn trong 1 màn hình duy nhất, **HOÀN TOÀN KHÔNG CUỘN (Zero-Scroll)**.
     - Tab Thuộc Tính: Cô đọng toàn bộ 19 chỉ số, 6 võ học, 6 linh căn, 6 kỹ nghệ vào các hàng icon 6-cột, giảm 70% chiều cao, người chơi nhìn thấy trọn vẹn mọi chỉ số cốt lõi trong một ánh nhìn.

---

## 2. Chi Tiết Kiến Trúc Bố Cục Thu Gọn Mới

### 🎭 TAB NGOẠI HÌNH (Zero-Scroll - Khung Cố Định 1 Màn Hình)
- **Cụm Header Ngang (Horizontal Avatar & Identity):**
  - Avatar thu gọn còn `68.dp`, bo viền hào quang cảnh giới, đặt ở bên trái.
  - Cột bên phải:
    - Hàng 1: Tên đạo hữu `Lục Mộng` (Font to, chữ trắng sáng) + Chip Cảnh giới nhỏ + Icon tính cách.
    - Hàng 2: Chip Đạo hiệu `[🏷️ Phàm Thai]` + Chip Mị Lực `[✨ Xuất Chúng 620]`.
    - Hàng 3: Thọ nguyên dạng thanh đo nhỏ `[⏳ 64 / 80 năm]` (chữ vàng lam dễ đọc).
- **Lưới Căn Cơ Thân Phận (2x2 Micro-Tiles):**
  - Không dùng card 6 dòng dài dòng. Chuyển thành lưới 4 ô nhỏ gọn:
    - Ô 1: `🌌 Cõi` $\rightarrow$ **Nhân Đạo**
    - Ô 2: `🧬 Tộc` $\rightarrow$ **Nhân Tộc**
    - Ô 3: `⭐ Khí Vận` $\rightarrow$ **Phàm Nhân**
    - Ô 4: `📜 Xuất Thân` $\rightarrow$ **Ngoại Môn Đệ Tử**
- **Thanh Công Cụ Tác Vụ Tiên Gia (1 Hàng 3 Nút Ngang):**
  - Đặt 3 nút bấm nằm ngang cạnh nhau trên 1 hàng duy nhất:
    - `[🌟 Khí Chất]` (Viền vàng kim, chữ vàng kim sáng `Color(0xFFFFD700)`)
    - `[🏷️ Đạo Hiệu]` (Viền lam ngọc, chữ lam ngọc sáng `Color(0xFF38BDF8)`)
    - `[📜 Luân Hồi Ký]` (Viền tử khí, chữ tím sáng `Color(0xFFA855F7)`)
- **Kết quả:** Toàn bộ Tab Ngoại Hình hiển thị hoàn hảo trong chiều cao ~380dp $\rightarrow$ **100% Không Cần Cuộn**.

---

### 📊 TAB THUỘC TÍNH (Compact Icon-Driven HUD - Hạn Chế Tối Đa Việc Cuộn)
1. **Thanh Thao Tác Nhanh & Điểm Tiềm Năng (Quick Action Row - Cao 36dp):**
   - Đặt trên cùng:
     - Nút cộng điểm: `[➕ 15 Điểm]` (nền vàng kim pulsing, chữ đen đậm, chỉ hiện khi có điểm)
     - Nút `[🔄 Tẩy Tủy]` (chữ lam sáng trên nền thẫm)
     - Nút `[📖 Đạo Cảnh]` (chữ tím sáng trên nền thẫm)
     - Mép phải: Huy hiệu chiến lực `⚡ 180`
2. **Khối Sinh Tồn & 4 Chỉ Số Thực Chiến (Compact Combat HUD - Cao ~90dp):**
   - 3 Thanh sinh tồn thu gọn dạng mini progress bar 1 hàng 3 cột hoặc 3 dòng siêu mỏng:
     - `❤️ HP: 1000/1000` | `⚡ MP: 0/50` | `🔮 Niệm: 100/100`
   - 4 Ô chỉ số thực chiến (1 hàng 4 ô bằng nhau `weight(1f)`):
     - `[⚔️ Công: 150]` | `[🛡️ Thủ: 100]` | `[💥 Bạo: 5%]` | `[🔰 Kháng: 5%]`
3. **Nội Tại Căn Cốt & Đạo Vận (Lưới 2x2 Micro-Tiles - Cao ~70dp):**
   - Ô 1: `🦴 Căn Cốt: 23` `(18+0)`
   - Ô 2: `🧠 Ngộ Tính: 14` `(20+0)`
   - Ô 3: `🍀 Khí Vận: 17`
   - Ô 4: `☯️ Đạo Tâm: 64/7%`
4. **Ma Trận Icon 6-Cột: Võ Học & Linh Căn (Icon-First Matrix - Cao ~110dp):**
   - Gom 6 võ học thành 1 hàng 6 icon compact:
     - `🗡️ 25` | `🔪 15` | `🔱 10` | `👊 0` | `✋ 0` | `👉 0`
   - Gom 6 ngũ hành linh căn thành 1 hàng 6 icon compact:
     - `🪙 25` | `🪵 12` | `💧 18` | `🔥 10` | `⛰️ 15` | `⚡ 20`
   - Mỗi icon hiển thị dạng huy hiệu tròn nhỏ 28dp kèm số điểm tư chất ngay phía dưới.
5. **Bát Hoang Kỹ Nghệ (Hàng 6 Icon/Pill Compact - Cao ~50dp):**
   - 6 kỹ nghệ trên 1 dòng compact:
     - `🧪 15` | `⚒️ 10` | `🧭 5` | `📜 8` | `🌿 12` | `⛏️ 7`
     (Có tooltip hoặc tên viết tắt khi chạm vào)
6. **Công Pháp Đang Tu Luyện (Compact Chip List):**
   - Các dòng chip nhỏ hiển thị tên công pháp + tags đặc tính hỗ trợ mở khóa:
     `[✓ Thái Hư Quyết • MP, HP]` `[✓ Kim Chung Tráo • Thủ, HP, Căn Cốt]`
- **Kết quả:** Tổng chiều cao toàn bộ Tab Thuộc Tính chỉ còn khoảng ~500dp. Người chơi nhìn thấy 90-100% nội dung ngay trên 1 màn hình; nếu có cuộn thì chỉ cần lướt nhẹ một chút là thấy trọn vẹn danh sách công pháp!

---

## 3. Các Phases Triển Khai

| Phase | Trọng Tâm | Chi Tiết Kỹ Thuật |
|-------|-----------|-------------------|
| **01** | **Fix màu tường minh & Khung Provider** | Gán màu sáng tường minh (`Color.White`, `Color(0xFFFFD700)`, `Color(0xFF38BDF8)`, `Color(0xFFA855F7)`) cho 100% `AppText` trong `CharacterProfileSheet` & 6 Dialogs |
| **02** | **Tái cấu trúc Tab Ngoại Hình (Zero-Scroll)** | Header ngang (Avatar 68dp + Thông tin), lưới 4 micro-blocks thân phận, thanh 3 nút thao tác ngang |
| **03** | **Tái cấu trúc Tab Thuộc Tính (Icon Matrix HUD)** | Quick action bar, combat HUD mini, lưới 4 căn cốt, 3 hàng icon 6-cột (Võ học, Linh căn, Kỹ nghệ), chip công pháp |
| **04** | **Kiểm thử, Build APK & Báo cáo** | Chạy compile check, unit tests, đóng gói APK Debug, upload Google Drive và dispatch Telegram Release Card |

---

## 4. Tiêu Chí Nghiệm Thu (Verification Criteria)
- [ ] Không còn bất kỳ chữ đen chìm trên nền tối nào trong cả Light Mode lẫn Dark Mode.
- [ ] Tab Ngoại hình nằm gọn trong 1 màn hình, không cần cuộn.
- [ ] Tab Thuộc tính hiển thị đầy đủ 19 chỉ số, 6 võ học, 6 linh căn, 6 kỹ nghệ bằng các block nhỏ và icon trực quan.
- [ ] Thao tác cuộn được hạn chế tối đa, các nút bấm nhô cao an toàn không bị phím nổi che lấp.
- [ ] Toàn bộ unit tests pass 100%, biên dịch APK thành công.
