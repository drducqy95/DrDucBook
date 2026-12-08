# Phase 06: Mandala Đa Vũ Trụ & Tích Hợp Audio Cổ Phong

Trạng thái: ⬜ Pending  
Phụ thuộc: Phase 01, Phase 02  

## 1. Mục Tiêu (Objective)
Nâng cấp giao diện Màn Hình Luân Hồi Mandala (`MultiverseMandalaScreen.kt`), hoàn thiện khả năng chuyển đổi phong cách nghệ thuật đồng bộ cho cả 3 vũ trụ (Đông Phương Thủy Mặc, Tây Phương Giấy Da Cổ, Sci-Fi Neon Cyber) và tích hợp hệ thống phát âm thanh nền cổ phong (BGM) nhẹ nhàng cùng hiệu ứng âm thanh UI (Sound Effects).

## 2. Yêu Cầu Thiết Kế Mỹ Thuật

### 2.1. Nâng Cấp Mandala Vạn Giới (Cosmic Mandala Astrolabe):
- Bổ sung hoa văn vòng tròn hoàng đạo Bát Quái cổ kính ở nền Canvas.
- Hiển thị các dải mây mù sương trắng (Nebular Mist Streams) uốn lượn kết nối 6 cõi giới.
- 3 Vũ trụ ban đầu (*Đông Phương Cổ Đại*, *Tây Phương Cổ Đại*, *Hiện Đại Tinh Tế*) hiển thị ảnh thu nhỏ (Miniature Thumbnail) cảnh quan đặc trưng thay vì chỉ là các chấm tròn vẽ tay.
- 3 Vũ trụ cấp cao (*Hồng Hoang*, *Cthulhu*, *Warhammer*) được phủ lớp sương mù trắng dày đặc và cổ phù xích sắt phong ấn bí ẩn.

### 2.2. Bộ Đổi Theme Đồng Bộ 3 Vũ Trụ (Universe Aesthetic Switcher):
- Giao diện tự động thích ứng hoàn toàn theo vũ trụ mà Chân Linh đang cư ngụ:
  - **Đông Phương Cổ Đại:** Tone nền đen mực tàu, chữ vàng kim / xanh ngọc, vân giấy xuyến chỉ, icon bút lông thư pháp.
  - **Tây Phương Cổ Đại:** Tone nền nâu trầm giấy da cừu (Parchment), viền sắt thép Gothic, chữ vàng đồng cổ.
  - **Hiện Đại Tinh Tế:** Tone nền xanh thẫm vũ trụ, viền Neon lục giác, chữ cyan điện tử, bảng mạch lượng tử.

### 2.3. Tích Hợp Âm Thanh Cổ Phong Nhẹ Nhàng (Ambient BGM & SFX):
- Tích hợp `GameAudioManager.kt` sử dụng `SoundPool` cho âm thanh ngắn và `MediaPlayer` cho nhạc nền:
  - **Nhạc nền BGM (Tùy chọn bật/tắt):** 1 bản nhạc Cổ Cầm / Tiêu êm dịu, âm lượng nhẹ nhàng (Loop Ambient), dung lượng nén siêu nhỏ (~800 KB).
  - **Hiệu ứng SFX:**
    - Tiếng chuông đồng / khánh ngọc khi chạm nút giao diện.
    - Tiếng phi kiếm rít gió khi chọn phi thân đến cứ điểm.
    - Tiếng lôi đình sấm sét khi nhấn độ kiếp phá quan.
    - Tiếng kích kiếm choang choang khi tung chiêu đấu pháp.
  - Tích hợp công tắc Bật/Tắt Âm Thanh ngay tại góc HUD bản đồ để người dùng chủ động điều chỉnh.

## 3. Các Bước Triển Khai (Implementation Steps)
1. Trong `MultiverseMandalaScreen.kt`, vẽ hoa văn Mandala chiêm tinh từ vector/bitmap.
2. Thêm class `GameAudioManager.kt` tại `io.legado.app.ui.game.audio`:
   - Quản lý vòng đời âm thanh theo Activity Lifecycle (Pause khi background, Resume khi quay lại).
   - Đọc cài đặt bật/tắt từ `AppConfig` hoặc State.
3. Bổ sung nút Loa Âm Thanh tại `WorldTopHeader` để bật/tắt BGM tức thì.

## 4. Tiêu Chí Nghiệm Thu (Test Criteria)
- [ ] Vòng xoay Mandala hiển thị tráng lệ, kim chỉ nam Thái Cực quay mượt mà.
- [ ] Nhạc nền BGM và âm thanh thao tác phát êm ái, không giật rè, ngắt tiếng tức thì khi tắt công tắc hoặc thoát màn hình.
