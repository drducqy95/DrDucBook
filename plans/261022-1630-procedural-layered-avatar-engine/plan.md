# KẾ HOẠCH MILESTONE P113: ENGINE GHÉP AVATAR PHÂN LỚP (MODULAR LAYERED AVATAR) & PROCEDURAL AVATAR DNA CHUẨN QUỶ CỐC BÁT HOANG

> **Mã kế hoạch:** `P113-PROCEDURAL-LAYERED-AVATAR-ENGINE`  
> **Tham chiếu kỹ thuật:** Engine Tạo Hình Nhân Vật & NPC Modular Paperdoll của *Quỷ Cốc Bát Hoang (Tale of Immortal - 鬼谷八荒)*.  
> **Mục tiêu:** Xóa bỏ hoàn toàn tình trạng dùng ảnh tĩnh lặp lại, xây dựng engine ghép avatar từ các layer độc lập (Thân, Tóc trước/sau, Mắt, Mày, Miệng, Mũi, Dị tượng trán, Đạo bào, Mũ miện, Hào quang kiếm trận), hỗ trợ tạo ngẫu nhiên hàng triệu NPC độc nhất, tính điểm Mị Lực (Charm) và nhất quán 100% qua chuỗi mã gen `AvatarDna`.

---

## 1. PHÂN TÍCH CHUYÊN SÂU ENGINE QUỶ CỐC BÁT HOANG (TALE OF IMMORTAL)

Trong *Quỷ Cốc Bát Hoang*, một avatar không bao giờ là một bức tranh vẽ sẵn, mà là một **Hệ Thống Đồ Họa Phân Lớp (2D Modular Layered Composite)** được cấu thành từ 14 lớp Z-Index:

```
[Z-Index 13]  Layer 13: Phi Kiếm / Bảo Vật Huyền Phù (Floating Artifact / Pet)
[Z-Index 12]  Layer 12: Mũ Miện / Đạo Quan / Trâm Cài Phượng Hoàng (Headwear / Hairpin)
[Z-Index 11]  Layer 11: Tóc Mái Trước & Tóc Mai Bay Trong Gió (Front Hair / Bangs)
[Z-Index 10]  Layer 10: Tiên Y / Đạo Bào / Chiến Giáp Mặt Trước (Costume Front)
[Z-Index 09]  Layer 09: Dị Tượng / Chu Sa Chí / Đạo Văn Trán / Vết Sẹo (Facial Mark)
[Z-Index 08]  Layer 08: Miệng / Khóe Môi / Râu Dài Lão Đạo (Mouth & Beard)
[Z-Index 07]  Layer 07: Sống Mũi (Nose)
[Z-Index 06]  Layer 06: Lông Mày Kiếm Mi / Liễu Diệp Mi (Eyebrows)
[Z-Index 05]  Layer 05: Đôi Mắt / Thần Thái Ánh Nhìn (Eyes / Pupils)
[Z-Index 04]  Layer 04: Khuôn Mặt / Cằm Vline / Nếp Nhăn Tuổi Tác (Face Shape)
[Z-Index 03]  Layer 03: Cổ Áo & Cổ Giáp Phía Sau (Costume Collar Back)
[Z-Index 02]  Layer 02: Thân Mình & Da Cổ / Vai (Body / Skin Base)
[Z-Index 01]  Layer 01: Tóc Sau Lưng / Tóc Dài Xõa / Đuôi Ngựa (Back Hair)
[Z-Index 00]  Layer 00: Bối Cảnh / Hào Quang Chân Nguyên / Kiếm Trận (Aura / Back Halo)
```

---

## 2. THIẾT KẾ KIẾN TRÚC MODULAR LAYER COMPOSITE CHO ANDROID JETPACK COMPOSE

```mermaid
flowchart TD
    subgraph CoreEngine["Engine Ghép Avatar Phân Lớp (io.legado.app.ui.game.avatar)"]
        DNA["AvatarDna (Gender, Age, Skin, Face, Eyes, Hair, Outfit, Halo...)"]
        Gen["ProceduralAvatarGenerator (Sinh ngẫu nhiên theo Tuổi, Phái, Cảnh Giới)"]
        Calc["AvatarCharmCalculator (Tính điểm Nhan Trị / Mị Lực từ các Layer)"]
    end

    subgraph LayerLibrary["Thư Viện Vector & Texture Components"]
        L_Halo["Layer 0: Halo / Kiếm Trận Hào Quang"]
        L_BackHair["Layer 1: Tóc Sau (Back Hair)"]
        L_Body["Layer 2: Thân & Tông Màu Da (Skin Tone)"]
        L_Face["Layer 4: Khuôn Mặt & Nếp Nhăn (Face Shape)"]
        L_Eyes["Layer 5: Mắt & Đồng Tử (Eyes / Iris)"]
        L_Brow["Layer 6: Lông Mày (Eyebrows)"]
        L_Mouth["Layer 8: Khóe Môi & Chòm Râu (Mouth / Beard)"]
        L_Outfit["Layer 10: Đạo Bào / Chiến Giáp / Tiên Y (Costume)"]
        L_FrontHair["Layer 11: Mái Tóc Trước (Front Bangs)"]
        L_Headwear["Layer 12: Đạo Quan / Trâm Cài (Hairpin / Crown)"]
    end

    subgraph RenderView["Composable Renderers"]
        CompView["LayeredAvatarCanvas (Jetpack Compose Canvas)"]
        ThumbView["LayeredAvatarThumbnail (Dùng cho Pin Cấp 3, Token Cấp 4, Danh Sách)"]
        FullView["LayeredAvatarShowcase (Dùng cho Character Portrait & NPC Dialog)"]
    end

    DNA --> CompView
    Gen --> DNA
    Calc --> DNA
    LayerLibrary --> CompView
    CompView --> ThumbView
    CompView --> FullView
```

---

## 3. CÁC PHASE THỰC THI CHI TIẾT (6 PHASES)

### Phase 01: Thiết Kế Domain Model `AvatarDna` & Thư Viện Chỉ Số Mị Lực (Charm Table)
- Tạo file `AvatarDna.kt` chứa:
  - `AvatarGender`: `MALE`, `FEMALE`.
  - `AvatarAgeTier`: `YOUTH` (Thiếu niên), `ADULT` (Thanh niên), `MIDDLE_AGE` (Trung niên), `ELDER` (Lão giả).
  - `SkinTone`: Bạch ngọc, Hoàng đạo, Bánh mật, U minh tái nhợt.
  - Các ID bộ phận: `faceShapeId`, `eyeId`, `eyebrowId`, `noseId`, `mouthId`, `beardId`, `frontHairId`, `backHairId`, `outfitId`, `headwearId`, `facialMarkId`, `backHaloId`.
  - Bảng màu tùy biến: `hairColor`, `outfitColor`, `pupilColor`, `haloColor`.
  - Phương thức mã hóa/giải mã chuỗi DNA: `toDnaCode()`, `fromDnaCode(code)`.
- Tạo `AvatarCharmCalculator.kt` tính toán chuẩn xác điểm Mị Lực và danh hiệu nhan trị tương ứng.

### Phase 02: Xây Dựng Thư Viện Vector Layers Chuẩn Tiên Hiệp (Canvas Paths & Shaders)
- Tạo gói `io.legado.app.ui.game.avatar.layers` với các bộ phận vector cel-shaded tiên hiệp vẽ trực tiếp bằng Compose Canvas Path:
  - **Khuôn mặt & Da:** Dáng cằm V-line mỹ nữ, cằm chữ điền nam tử, nếp nhăn pháp lệnh cho lão giả.
  - **Mắt & Thần thái:** Đào hoa nhãn, Kiếm mục lãnh khốc, Mắt hổ trợn tròn ma tu, Đồng tử phát quang.
  - **Lông mày:** Kiếm mi sắc nhọn, Liễu diệp mi uốn cong thanh thoát, Lông mày trắng bạc dài buông lơi.
  - **Miệng & Râu:** Môi son đào, nụ cười ngạo nghễ, chòm râu dê dài tiên đạo, ria mép hiệp khách.
  - **Tóc trước & Tóc sau:** Tóc xõa dài tiên nữ, tóc cột cao kiếm khách, tóc búi đạo quán, tóc bạc phơ cuồng phong.
  - **Đạo bào & Chiến giáp:** Y phục vải thô tán tu, Đạo bào gấm thêu bát quái, Chiến giáp vảy rồng, Tiên y tơ lụa khoét vai mỹ nữ.
  - **Mũ miện & Dị tượng:** Đạo quan ngọc thạch, Trâm phượng đính châu, Chu sa ấn giữa trán, Vết sẹo kiếm chém, Hào quang kiếm trận xoay chuyển sau lưng.

### Phase 03: Thuật Toán Sinh Ngẫu Nhiên Procedural Avatar Cho NPC (`ProceduralAvatarGenerator`)
- Xây dựng `ProceduralAvatarGenerator.kt`:
  - Nhận `seed: Long`, `gender: AvatarGender`, `age: Int`, `powerTier: PowerTier`, `archetype: AiArchetype`.
  - Tự động phối hợp các layer sao cho hài hòa tuyệt đối:
    - NPC Lão giả (tuổi > 70) $\to$ Tóc bạc, có chòm râu dài, nếp nhăn phong trần, ánh mắt sâu thẳm.
    - Mỹ nữ hoa khôi / Ma nữ $\to$ Da trắng ngọc, đào hoa nhãn, yếm lụa quyến rũ, điểm chu sa giữa trán.
    - Kiếm tu chính đạo $\to$ Kiếm mi mắt sáng, đạo bào xanh trắng, kiếm trận xoay sau lưng.
    - Ma tu tà đạo $\to$ Da tái, đồng tử huyết hồng/tử sắc, hắc bào, ma khí lượn lờ.
  - Đảm bảo **1,000,000+ biến thể hoàn toàn khác biệt**, không bao giờ bị trùng lặp!

### Phase 04: Bộ Điều Phối Composable Renderers (`LayeredAvatarCanvas`)
- Xây dựng Composable `LayeredAvatarCanvas.kt`:
  - Render tuần tự 14 layer với kỹ thuật Canvas Caching / DrawWithCache để đảm bảo tốc độ mượt mà **60 FPS** không tụt frame.
  - Hỗ trợ hoạt ảnh nhẹ (Micro-animations):
    - Tóc mai và tà áo khẽ đung đưa theo nhịp thở `sin(t)`.
    - Hào quang kiếm trận sau lưng xoay tròn từ từ.
    - Mắt thỉnh thoảng chớp (Blink animation) tạo cảm giác nhân vật có linh hồn sống động như trong game Quỷ Cốc Bát Hoang!
- Cung cấp 3 chế độ hiển thị:
  - `AvatarDisplayMode.HEAD_ONLY` (Icon tròn trên bản đồ cấp 3/4).
  - `AvatarDisplayMode.BUST` (Chân dung ngực dùng trong hội thoại NPC Dialog).
  - `AvatarDisplayMode.FULL_PORTRAIT` (Toàn thân dùng trong Character Portrait Showcase).

### Phase 05: Đấu Nối Vào Toàn Bộ Hệ Thống Game (Cấp 3, Cấp 4, Dialogs & Tạo Nhân Vật)
- Mở rộng `CharacterUi` và `NpcUi` với trường `val avatarDna: AvatarDna`.
- Khi khởi tạo nhân vật hoặc chuyển tháng sinh NPC mới trong `GameViewModel.kt`, tự động sinh `AvatarDna` độc nhất cho từng người.
- Cập nhật `LocalFacilityCanvas.kt`:
  - Vẽ Avatar Layered cho nhân vật di chuyển ngự phong trên sân.
  - Vẽ Avatar Layered cho từng NPC đứng quanh các công trình khuôn viên.
- Cập nhật `NpcInteractDialog.kt` và `CharacterPortraitDialog.kt`: Hiển thị Avatar Layered sống động với đầy đủ hiệu ứng cử động.

### Phase 06: Kiểm Thử Toàn Diện, Benchmark Tốc Độ & Release
- Viết `ProceduralAvatarEngineTest.kt`:
  - Kiểm tra tính xác định (Determinism): Cùng 1 seed $\to$ luôn sinh ra đúng 1 bộ AvatarDna duy nhất.
  - Kiểm tra tính đa dạng (Entropy): 10,000 NPC sinh ra không trùng lặp DNA.
  - Kiểm tra tính toán Charm chính xác theo bảng mị lực.
  - Benchmark thời gian render 1 avatar trên Canvas (< 2ms, cực nhanh và nhẹ).
- Chạy toàn bộ Unit Tests, biên dịch APK Debug và upload Drive + Telegram topic `MyApps`.

---

## 4. BẢNG PHÂN BỔ NHIỆM VỤ TIẾN ĐỘ (`project_progress.json`)

| Task ID | Nội dung công việc | Trạng thái |
|---|---|---|
| **T113.1** | Phase 01: Xây dựng Model `AvatarDna`, DNA Code Serializer & Bảng tính Mị Lực `AvatarCharmCalculator` | `TODO` |
| **T113.2** | Phase 02: Xây dựng Thư viện Vector Layer Components tiên hiệp (Mắt, Mày, Tóc, Đạo Bào, Trâm Cài, Hào Quang) | `TODO` |
| **T113.3** | Phase 03: Phát triển thuật toán sinh ngẫu nhiên Procedural Avatar cho NPC theo Tuổi, Cảnh Giới, Môn Phái | `TODO` |
| **T113.4** | Phase 04: Xây dựng Composable `LayeredAvatarCanvas` với hoạt cảnh chớp mắt, tóc bay và xoay kiếm trận | `TODO` |
| **T113.5** | Phase 05: Tích hợp Avatar Layered vào Bản đồ Cấp 3/4, NpcInteractDialog và CharacterPortraitShowcase | `TODO` |
| **T113.6** | Phase 06: Viết Unit Tests kiểm thử sinh Avatar, Benchmark hiệu năng, đóng gói APK và phát hành | `TODO` |
