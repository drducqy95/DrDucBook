# Kế Hoạch Kỹ Thuật: Kiểm Tra & Đại Tu Hoàn Thiện Hệ Thống Asset và UI Game (Milestone P97)

**Mã Kế Hoạch:** `261021-0640-game-asset-ui-overhaul`  
**Ngày lập:** 2026-10-21 06:40:00 +07:00  
**Trạng thái:** 🟢 Đã hoàn thành (Milestone P97 - 100%)  
**Tiêu chuẩn kiến trúc:** Jetpack Compose Material 3, Clean Architecture, Coil Compose, Canvas 60 FPS, Zero-Allocation Render Loop  

---

## 1. Hiện Trạng & Phân Tích Nguyên Nhân "UI Game Rất Đơn Sơ"

Qua rà soát chi tiết mã nguồn game tại `io.legado.app.ui.game` (`EasternWorldMapScreen.kt`, `MultiverseMandalaScreen.kt`, các BottomSheet):

1. **Chưa tích hợp Asset vào Android App:**
   - Trong thư mục công cụ `tools/Game/extracted_game_data/assets` đang sở hữu kho đồ họa khổng lồ chuẩn studio (**hơn 3.300 files**): 56 Avatar nhân vật, 1.210 Icon vật phẩm, 665 Icon kỹ năng/chiêu thức, 493 Kiến trúc bản đồ/sơn môn/thành trì, 318 Pháp bảo thần binh, 130 Bí tịch công pháp, cùng bản đồ cổ Ortelius 1570 và Cyberpunk Neon.
   - **Tuy nhiên, trong `app/src/main/assets/` và `app/src/main/res/` hoàn toàn chưa có bất kỳ asset game nào!**
2. **Bản đồ vẽ bằng hình học nguyên thủy (Primitive Canvas):**
   - Nền bản đồ chỉ là gradient tròn phẳng (`Brush.radialGradient` giữa 2 màu xanh đen).
   - 50 Cứ điểm hiển thị bằng các hình tròn màu trơn `drawCircle()` phân theo nguy hiểm, không có icon sơn môn, đình đài, phường thị hay động phủ.
   - Lộ tuyến kết nối là các đoạn thẳng mảnh `drawLine()` cứng nhắc.
3. **Thanh Trạng Thái (HUD Header) thiếu linh hồn:**
   - Nhân vật chỉ hiển thị tên bằng Text thuần, không có ảnh chân dung Avatar hay khung viền cảnh giới (Luyện Khí, Trúc Cơ, Kim Đan...).
4. **Giao diện Cứ Điểm & Phường Thị (Town Sheet) sơ sài:**
   - 7 Lựa chọn công trình hiển thị bằng một icon `Icons.Default.Storefront` chung, thiếu banner công trình và icon vật phẩm phân loại phẩm cấp (Phàm, Linh, Bảo, Tiên phẩm).
5. **Đấu Pháp Sinh Tử (Combat Duel Sheet) đơn điệu:**
   - 4 Nút kỹ năng (Phi Kiếm, Lôi Quyền, Hộ Thể, Tịch Diệt) là các nút xám/xanh chữ thuần, không có icon chiêu thức, không có chân dung đối đầu giữa 2 bên, thiếu hiệu ứng chiến đấu.
6. **Màn hình Luân Hồi Mandala & Đa Vũ Trụ:**
   - Chỉ có các vòng tròn vẽ tay trên Canvas, chưa tích hợp kết cấu hoa văn tinh đồ, sương mù nghệ thuật hay bản sắc 3 vũ trụ (Thủy Mặc, Giấy Da Cừu Gothic, Neon HUD).

---

## 2. Giải Pháp Toàn Diện: Trực Quan Hóa Siêu Cấp 60 FPS

- **Asset Pipeline Tối Ưu Hóa (WebP Curated Bundle):**
  - Tuyển chọn bộ Asset tinh hoa (~200 tài nguyên đại diện cho 3 vũ trụ).
  - Chuyển đổi toàn bộ sang chuẩn **WebP Lossless / 90% Quality** (kích thước mỗi icon chỉ ~3-6 KB, toàn bộ bundle chỉ ~3.5 MB, không làm phình to file APK).
  - Đặt tại `app/src/main/assets/game/` và tải siêu tốc qua `GameAssetManager` kết hợp Coil ImageLoader có sẵn.
- **Canvas Nâng Cấp Nghệ Thuật (High-Fidelity Ink Wash Canvas):**
  - Tải Bitmap nền bản đồ sơn thủy thủy mặc có vân giấy xuyến chỉ cổ kính.
  - Vẽ Sprite/Icon chuyên biệt cho từng loại cứ điểm: Tông Môn Cổ Kính, Tiên Thành Phồn Vinh, Bí Cảnh Hoang Phế, Yêu Sào Hiểm Địa.
  - Avatar nhân vật hiển thị tại HUD với khung viền rồng phượng / kim văn theo đại cảnh giới.
- **Giao Diện Đấu Pháp & Phường Thị Chuẩn Roguelike Cao Cấp:**
  - Card đối kháng 2 bên với avatar to, thanh máu gradient phát sáng.
  - 4 Slot chiêu thức có icon phép thuật lung linh, hiển thị tiêu hao Linh lực & thời gian hồi chiêu.

---

## 3. Lộ Trình Triển Khai (Phases)

| Phase | Tên Giai Đoạn | Mục Tiêu Chính | File / Module Trọng Tâm |
| :---: | :--- | :--- | :--- |
| **01** | **Asset Pipeline & Curated WebP Bundle** | Tuyển chọn, nén WebP ~200 assets (Items, Skills, Map nodes, Avatars, Backgrounds), cấu trúc `app/src/main/assets/game/` & xây dựng `GameAssetManager.kt`. | `tools/Game/`, `app/src/main/assets/game/`, `GameAssetManager.kt` |
| **02** | **Đại Tu Canvas Bản Đồ Sơn Thủy (Map Visuals)** | Vẽ nền bản đồ cổ xuyến chỉ, hiển thị Sprite Icon cho từng loại địa danh (Tông môn, Thành trấn, Động quật), vệt sương mù mờ ảo, vầng hào quang chân linh. | `EasternWorldMapScreen.kt` (EasternMapCanvas) |
| **03** | **HUD Nhân Vật & Hệ Thống Avatar Cảnh Giới** | Tích hợp Avatar chân thực từ Quỷ Cốc Bát Hoang, khung viền cảnh giới (Trúc Cơ, Kim Đan, Nguyên Anh), thanh thọ nguyên/khí lực mỹ thuật cao. | `EasternWorldMapScreen.kt` (WorldTopHeader), `GameContract.kt` |
| **04** | **Nâng Cấp Giao Diện Cứ Điểm & Phường Thị** | Thiết kế lại `TownInteractionBottomSheet` & `NpcListBottomSheet`: Banner công trình, Icon vật phẩm theo phẩm cấp (Linh thạch, đan dược, pháp bảo), chân dung đồng đạo tu sĩ. | `TownInteractionBottomSheet.kt`, `NpcListBottomSheet.kt` |
| **05** | **Đại Tu Đấu Pháp Sinh Tử (Combat Arena)** | Thiết kế lại `CombatDuelBottomSheet`: Card đối kháng 2 bên (Avatar người chơi vs Quái vật/Ma tu), 4 Slot kỹ năng có Icon huyền ảo, hiệu ứng rung lắc sát thương. | `CombatDuelBottomSheet.kt` |
| **06** | **Mandala Đa Vũ Trụ & Tích Hợp Audio Cổ Phong** | Bản đồ Mandala với hoa văn Bát Quái / Tinh Đồ, giao diện chuyển đổi Theme 3 vũ trụ (Đông Phương / Tây Phương / Sci-Fi), âm thanh nền Cổ Cầm BGM và hiệu ứng chạm nút. | `MultiverseMandalaScreen.kt`, `GameAudioManager.kt` |
| **07** | **Tối Ưu Hiệu Năng 60 FPS & Kiểm Thử Giả Lập** | Kiểm tra rò rỉ bộ nhớ, zero allocation trong vòng lặp Canvas Draw, kiểm thử mượt mà trên LDPlayer 9 (`127.0.0.1:5555`). | `GameMapPerformanceTest.kt`, LDPlayer verification |

---

## 4. Lệnh Thao Tác Nhanh

- **Bắt đầu Phase 1:** `/code phase-01`
- **Xem tiến độ:** `/next`
- **Lưu bộ nhớ:** `/save-brain`
