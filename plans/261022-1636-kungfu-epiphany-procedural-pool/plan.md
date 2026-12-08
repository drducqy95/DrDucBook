# KẾ HOẠCH MILESTONE P114: HỆ THỐNG CÔNG PHÁP KHỞI ĐẦU PHÀM NHÂN, CƠ CHẾ LĨNH NGỘ ĐỐN NGỘ THEO NGỘ TÍNH & PROCEDURAL POOL CHO KIẾN TRÚC THẾ TỤC (KHÔNG HARDCODE)

> **Mã kế hoạch:** `P114-KUNGFU-EPIPHANY-PROCEDURAL-POOLS`  
> **Tham chiếu triết lý:** Khởi đầu Phàm Nhân Tu Tiên & Quỷ Cốc Bát Hoang (Tale of Immortal) - *Khởi đầu hai bàn tay trắng, công pháp cầu đạo từ Tông Môn, Duyên Ngộ Thần Bí hoặc Đốn Ngộ Thiên Địa*.  
> **Nguyên tắc kỹ thuật:** Loại bỏ 100% hardcode chuỗi ký tự/dữ liệu tĩnh trong code logic, chuyển sang **Procedural Combinatorial Pool Engine (Bộ sinh tổ hợp từ vựng & ma trận quy luật ngẫu nhiên)**.

---

## 1. PHÂN TÍCH YÊU CẦU & THIẾT KẾ TRIẾT LÝ GAME

### 1. Khởi đầu Phàm Nhân Giáng Sinh (Zero Kungfu Baseline)
* **Hiện trạng cũ:** Nhân vật mới tạo được cấp sẵn 3 công pháp (`createDefaultKungfuList()`). Điều này làm mất đi cảm giác bỡ ngỡ, phấn đấu của một phàm nhân mới bước chân vào tu chân giới.
* **Quy chuẩn mới:** Khi giáng sinh, `character.cultivatedPaths = persistentListOf()`, `character.kungfuList = persistentListOf()`.
  * Nhân vật chỉ là một phàm nhân bình thường với tư chất căn cốt, ngộ tính, phúc duyên ban đầu.
  * Phải tự tìm kiếm cơ duyên, gia nhập Tông Môn hoặc đốn ngộ để có được bộ công pháp đầu tiên trong đời tu tiên.

---

### 2. Ba Con Đường Tiếp Nhận Công Pháp & Kỹ Năng
```mermaid
flowchart LR
    Origin["Phàm Nhân Giáng Sinh\n(Không có công pháp)"] --> SectPath["1. Tông Môn (Tàng Kinh Các)\nĐổi bằng Điểm Cống Hiến\nTheo cấp đệ tử"]
    Origin --> FatePath["2. Kỳ Ngộ Cơ Duyên\nThám hiểm Cổ Động, Di Tích\nTiên Duyên kỳ ngộ"]
    Origin --> EpiphanyPath["3. Đốn Ngộ Hoạt Động (Epiphany)\nTương tác Động Phủ, Tửu Quán,\nThanh Lâu, Thần Binh Các\nKhi Ngộ Tính >= Yêu Cầu"]
    
    SectPath --> KungfuSystem["Kho Tàng Công Pháp Nhân Vật\n(Tâm Pháp, Võ Kỹ, Thân Pháp, Thần Thông)"]
    FatePath --> KungfuSystem
    EpiphanyPath --> KungfuSystem
```

1. **Con Đường 1: Tông Môn Đạo Thống (Tàng Kinh Các - `SECT_SCRIPTURE`):**
   * Đệ tử ngoại môn: Đổi các công pháp cơ bản (Hoàng Phẩm).
   * Đệ tử nội môn: Đổi công pháp trung cấp (Huyền Phẩm).
   * Đệ tử chân truyền / Trưởng lão: Đổi trấn phái thần công (Địa Phẩm, Thiên Phẩm).
   * Tiêu hao Điểm Cống Hiến Môn Phái (`sectContribution`).
2. **Con Đường 2: Kỳ Ngộ Cơ Duyên Thần Bí (Fortuitous Encounters):**
   * Di chuyển trên bản đồ Đông Vực gặp Cổ Tiên Di Chỉ, rơi xuống sơn nhai gặp động phủ tiền bối, thám hiểm Cổ Tu Động Phủ (`WILD_CAVE`).
3. **Con Đường 3: Đốn Ngộ Tự Thân Qua Hoạt Động (Comprehension-based Epiphany):**
   * Khi người chơi tương tác với thế giới:
     * *Thính vũ thưởng nhạc tại Tiên Lạc Phường:* Nghe tiếng đàn cầm, nếu `comprehension >= 30` $\to$ Đốn ngộ thân pháp *Huyễn Âm Mê Tung Bộ*.
     * *Bế quan tụ linh trận tại Lạc Ấp Động Thiên:* Quan sát linh khí lưu chuyển, nếu `comprehension >= 35` $\to$ Đốn ngộ tâm pháp *Thiên Địa Quy Nguyên Quyết*.
     * *Cắt đá đổ thạch tại Kim Lục Hào:* Cảm ứng khoáng mạch vân thạch, nếu `comprehension >= 40` $\to$ Đốn ngộ đồng thuật *Càn Khôn Thấu Thị Nhãn*.
     * *Rèn đúc tại Thần Binh Các:* Ngắm nhìn lửa lò tôi thép, nếu `comprehension >= 30` $\to$ Đốn ngộ kiếm kỹ *Liệt Diễm Đoán Binh Quyết*.

---

### 3. Tái Cấu Trúc Procedural Pool (Xóa Bỏ Toàn Bộ Hardcode)
* **Vấn đề hiện tại:** Một số hàm trong `FacilityEncountersEngine.kt` đang hardcode danh sách tên NPC ("Tô Mạn Dao", "Bạch Lạc Tuyết"...), câu thoại, giá cả.
* **Giải pháp chuẩn Quỷ Cốc Bát Hoang:**
  * **Họ & Tên & Danh Hiệu (Procedural Name Matrix):**
    * Pool Họ: Tiêu, Cố, Lâm, Sở, Mộ Dung, Thẩm, Liễu, Nam Cung, Diệp, Khương, Bạch, Vũ...
    * Pool Tên Nữ: Tuyết, Nguyệt, Nhiễm, Dao, Sương, Linh, Tâm, Vi, Hàm, Nhược, Yên, Tịch...
    * Pool Tên Nam: Trần, Phong, Tiêu, Dực, Hàn, Lạc, Dạ, Thiên, Hạo, Vân, Viêm, Khang...
    * Pool Danh Hiệu / Phong Cách: Nhã Cơ, Diệu Âm, Tiên Lạc, Mị Hồ, Thanh Liên, U Lan, Lãnh Diễm...
  * **Lời Thoại & Tính Cách (Dialogue & Quote Generators):**
    * Sinh câu thoại dựa trên Tính cách (Ôn nhu, Lạnh lùng, Kiêu kỳ, Mị hoặc, U sầu).
  * **Bảng Giá & Phần Thưởng Tính Theo Ma Trận Động (Dynamic Formula):**
    * $Price = BasePrice \times RankMultiplier \times TownProsperityFactor \pm RandomVariation$
    * Tuyệt đối không hardcode con số cố định.

---

## 2. LỘ TRÌNH THỰC HIỆN 6 PHASES

### Phase 01: Thiết Lập Khởi Đầu Phàm Nhân Không Công Pháp
- Cập nhật `createDefaultKungfuList()` thành danh sách rỗng `persistentListOf()` cho nhân vật mới giáng sinh.
- Đảm bảo các chỉ số chiến lực (`combatPower`) và thuộc tính phụ thuộc được tính toán đúng đắn khi chưa có công pháp hỗ trợ.
- Thêm trường `learnedSkills: ImmutableList<SkillUi>` vào `CharacterUi`.

### Phase 02: Xây Dựng Hệ Thống Dữ Liệu Catalog Công Pháp & Kỹ Năng (`KungfuCatalog`)
- Tạo gói `io.legado.app.domain.game.core.catalog` với:
  - `KungfuSystemCatalog.kt`: Kho tàng hơn 40 môn Công pháp & Kỹ năng chia theo 5 Phẩm Cấp (Hoàng, Huyền, Địa, Thiên, Thần) và 6 Hệ Phái (Kiếm Đạo, Đao Đạo, Hỏa Hệ, Hàn Băng, Lôi Đình, Phong Thân Pháp).
  - Tích hợp tài nguyên hình ảnh trực quan: Map đầy đủ các icon từ `assets/game/skills/` (`skill_fly_sword.webp`, `skill_fire_palm.webp`, `skill_ice_needle.webp`, `skill_thunder_fist.webp`, `skill_wind_step.webp`, `skill_golden_shield.webp`, `skill_healing_light.webp`, `skill_void_oblivion.webp`).
  - Mỗi công pháp chứa rõ: Yêu cầu Cảnh giới, Yêu cầu Ngộ tính tối thiểu, Điểm cống hiến cần thiết, Thuộc tính gia tăng.

### Phase 03: Xây Dựng Cơ Chế Lĩnh Ngộ / Đốn Ngộ Theo Ngộ Tính (`EpiphanyEngine`)
- Tạo `EpiphanyEngine.kt`:
  - Hàm kiểm tra đốn ngộ: `checkActivityEpiphany(activityType, character): EpiphanyResult?`.
  - Tỷ lệ đốn ngộ = $(character.comprehension \times 0.8\% + character.fortune \times 0.2\%)$.
  - Nếu thành công $\to$ Tự động mở hộp thoại **Đại Đạo Đốn Ngộ** và thêm công pháp/tuyệt kỹ mới vào kho tàng của nhân vật!

### Phase 04: Đổi Công Pháp Tại Tông Môn (Tàng Kinh Các `SECT_SCRIPTURE`)
- Tạo giao diện `SectScriptureDialog.kt`:
  - Hiển thị danh mục bí tịch Tông môn có thể học theo cấp bậc đệ tử.
  - Kiểm tra điều kiện: Điểm cống hiến môn phái (`sectContribution`), Cảnh giới, và Căn cốt.
  - Cho phép người chơi lĩnh ngộ và bổ sung vào `character.kungfuList`.

### Phase 05: Tái Cấu Trúc Procedural Pool Cho Hoạt Động & NPC Thanh Lâu (Loại Bỏ Hardcode)
- Tạo `ProceduralVocabularyPools.kt`:
  - Bảng từ vựng tên mỹ nhân, danh hiệu, khí chất, lời thoại theo 5 phong cách (Ôn nhu, Lãnh diễm, Mị hoặc, Thanh nhã, Điển nhã).
  - Bảng từ vựng phôi khoáng thạch, đặc tính vân đá sòng bạc.
  - Bảng từ vựng sự kiện cơ duyên kiến trúc ngẫu nhiên.
- Cập nhật `FacilityEncountersEngine.kt` dùng `ProceduralVocabularyPools` kết hợp `Random(seed)` để sinh dữ liệu hoàn toàn tự nhiên, không còn bất kỳ chuỗi hardcode nào!

### Phase 06: Kiểm Thử Toàn Diện, Unit Tests & Release Dispatch
- Viết `KungfuAndProceduralPoolTest.kt`:
  - Test 1: Khởi đầu nhân vật mới không có công pháp nào.
  - Test 2: Học công pháp tại Tàng Kinh Các trừ đúng điểm cống hiến và thêm công pháp vào danh sách.
  - Test 3: Cơ chế Đốn Ngộ hoạt động chính xác dựa trên Ngộ Tính.
  - Test 4: Procedural Pool sinh tên và danh hiệu không trùng lặp và biến đổi mượt mà theo seed.
- Chạy unit tests đạt 100% PASS, build APK Debug và upload Google Drive + Telegram.

---

## 3. BẢNG PHÂN BỔ NHIỆM VỤ TIẾN ĐỘ (`project_progress.json`)

| Task ID | Nội dung công việc | Trạng thái |
|---|---|---|
| **T114.1** | Phase 01: Thiết lập khởi đầu Phàm nhân không công pháp/kỹ năng (`kungfuList` rỗng) | `TODO` |
| **T114.2** | Phase 02: Xây dựng Catalog 40+ Công Pháp & Kỹ Năng chuẩn tiên hiệp gắn icon assets | `TODO` |
| **T114.3** | Phase 03: Phát triển `EpiphanyEngine` - Cơ chế Lĩnh Ngộ / Đốn Ngộ theo chỉ số Ngộ Tính | `TODO` |
| **T114.4** | Phase 04: Xây dựng `SectScriptureDialog.kt` học công pháp Tông Môn bằng điểm cống hiến | `TODO` |
| **T114.5** | Phase 05: Xây dựng `ProceduralVocabularyPools`, xóa bỏ 100% hardcode trong NPC Thanh Lâu & Hoạt Động | `TODO` |
| **T114.6** | Phase 06: Viết Unit Tests kiểm thử toàn diện, biên dịch APK Debug và upload Drive + Telegram | `TODO` |
