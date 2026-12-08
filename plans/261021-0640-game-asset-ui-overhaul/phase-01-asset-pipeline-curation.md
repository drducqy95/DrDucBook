# Phase 01: Asset Pipeline & Curated WebP Bundle

Trạng thái: ✅ Complete  
Phụ thuộc: Không có  

## 1. Mục Tiêu (Objective) - ĐÃ HOÀN THÀNH
Đã xây dựng pipeline tự động hóa lọc, nén và nhập khẩu kho tài nguyên tinh hoa từ `tools/Game/extracted_game_data/assets` vào `app/src/main/assets/game/` với 112 file chuẩn WebP siêu nhẹ (tổng 1.60 MB), cùng bộ điều phối `GameAssetManager.kt` phục vụ nạp tài nguyên an toàn cho toàn bộ ứng dụng.

## 2. Yêu Cầu (Requirements)

### 2.1. Danh Mục Tài Nguyên Cần Đóng Gói (~3.5 MB tổng cộng):
1. **Bản đồ & Địa danh (Map & Node Sprites - ~25 files):**
   - 1 Texture nền giấy xuyến chỉ / sơn thủy thủy mặc cổ điển (`bg_eastern_parchment.webp`).
   - 1 Texture giấy da cừu Ortelius cổ đại (`bg_western_ortelius.webp`).
   - 1 Texture lưới không gian Cyberpunk neon (`bg_scifi_cybergrid.webp`).
   - 12 Icon địa danh cứ điểm (Sơn môn, Tiên thành, Dịch trạm, Động phủ, Quáng sơn, Cấm địa hoang phế, Thao trường...).
   - 4 Icon sương mù / phù chú định vị.
2. **Avatar Nhân Vật & NPC (~30 files):**
   - 12 Avatar Chân Linh Đông Phương (Nam/Nữ tu sĩ, Lão giả, Ma tu, Yêu tu, Kiếm hiệp).
   - 8 Avatar Tây Phương & Sci-Fi (Kỵ sĩ, Pháp sư, Pilot Mech, Cyborg).
   - 6 Khung viền cảnh giới (Luyện Khí mộc văn, Trúc Cơ đồng văn, Kim Đan hoàng kim, Nguyên Anh tử lôi, Hóa Thần thần quang).
3. **Kỹ Năng & Chiêu Thức (~40 files):**
   - Kỹ năng Đông Phương: Phi kiếm thuật, Lôi đình quyền, Kim chung hộ thể, Tịch diệt kiếm khí, Băng phách châm, Huyết độn thuật...
   - Kỹ năng Tây Phương: Quả cầu lửa, Trọng kích hiệp sĩ, Khiên thánh quang, Cấm chú bão tuyết...
   - Kỹ năng Sci-Fi: Pháo plasma, Xung kích điện từ, Lá chắn nano, Khiên phản xạ...
4. **Vật Phẩm & Pháp Bảo (~60 files):**
   - Tiền tệ: Hạ/Trung/Thượng phẩm Linh thạch, Kim tệ, Tinh thạch năng lượng.
   - Đan dược: Tụ Khí Đan, Trúc Cơ Đan, Kết Anh Đan, Bổ Huyết Đan.
   - Thảo dược & Khoáng thạch: Ngàn năm Linh chi, Huyền thiết, Tinh kim.
   - Pháp bảo & Thần binh: Thanh Phong Kiếm, Hỗn Độn Chung, Trọng kiếm sắt, Súng xung điện.
5. **Âm Thanh Ngắn (UI Audio - ~5 files):**
   - Click mộc ngư/chuông đồng, tiếng phi kiếm xé gió, tiếng đột phá thiên lôi, tiếng rút kiếm chiến đấu.

### 2.2. Module Điều Phối `GameAssetManager.kt`:
- Quản lý đường dẫn asset chuẩn `file:///android_asset/game/...`.
- Cung cấp hàm ánh xạ thông minh từ Node Type, Item ID, Skill Type sang Asset Path có sẵn.
- Trả về fallback vector an toàn nếu không tìm thấy asset.

## 3. Các Bước Triển Khai (Implementation Steps)
1. Viết script Python `tools/Game/curate_and_compress_android_assets.py` để tự động chọn lọc các icon đẹp nhất từ `extracted_game_data`, chuyển đổi sang định dạng `.webp` chất lượng cao, lưu vào `app/src/main/assets/game/`.
2. Tạo thư mục cấu trúc:
   ```
   app/src/main/assets/game/
   ├── bg/
   ├── nodes/
   ├── avatars/
   ├── frames/
   ├── skills/
   ├── items/
   └── audio/
   ```
3. Tạo file `io.legado.app.ui.game.asset.GameAssetManager.kt` với các helper:
   - `fun getNodeIcon(nodeType: String, dangerLevel: Int): String`
   - `fun getAvatarPath(gender: Int, branch: CultivationBranch, realm: RealmStage): String`
   - `fun getSkillIcon(skillId: Int): String`
   - `fun getItemIcon(itemCategory: String, rarity: Int): String`
   - `fun getMapBackground(universeType: UniverseType): String`

## 4. Tiêu Chí Nghiệm Thu (Test Criteria)
- [ ] Dung lượng toàn bộ thư mục `app/src/main/assets/game/` không vượt quá 5.0 MB.
- [ ] Script Python thực thi không lỗi và tạo đúng cấu trúc thư mục.
- [ ] `GameAssetManager` cung cấp đầy đủ đường dẫn fallback hợp lệ cho mọi loại đối tượng.
