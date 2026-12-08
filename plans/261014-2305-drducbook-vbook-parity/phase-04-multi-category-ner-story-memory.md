# Phase 04: Multi-Category NER & Translation Story Memory Integration (Quét NER Đa Chương, Phân Loại 9 Danh Mục, Tái Tạo Tên Tây - Nhật - Hàn, Chỉnh Sửa, Loại Bỏ Từ Sai & Nạp Hàng Loạt Vào QT + Bộ Nhớ Dịch)

- **Mã phase:** `PHASE-04`
- **Trạng thái:** ⬜ Pending
- **Độ ưu tiên:** Rất cao (Core Feature & Multi-Origin NER Ontology)
- **Quy chuẩn Gatekeeper:** **Sau khi hoàn thành phase này, BẮT BUỘC build file APK debug (`assembleAppDebug`) để User tự cài đặt và nghiệm thu thực tế trên máy thật trước khi chuyển sang Phase mới!**
- **Mục tiêu:** 
  1. Mở rộng công cụ quét NER cho phép **chọn phạm vi số chương quét linh hoạt (mặc định 50 chương)**.
  2. Hoàn thiện hệ thống **phân loại thực thể toàn diện 9 danh mục**: Nhân vật, Thế lực, Địa danh, Cảnh giới, Công pháp, Pháp bảo/Vũ khí, Vật phẩm/Tài nguyên, Tên ngoại quốc, Thuật ngữ chung.
  3. Xây dựng **Hệ thống tái tạo tên ngoại quốc đa nguồn (Multi-Origin Name Reconstruction Engine)**:
     - **Tên Phương Tây / Kỳ ảo hư cấu:** Dựa trên âm vị học Tân Hoa Xã nghịch đảo (Reverse Xinhua Transliteration Table) + khử nguyên âm đệm (`Valstra`, `Klein`, `Medvedev`...).
     - **Tên Nhật Bản (Anime / Manga / Ninja / Light Novel):** Dựa trên cấu trúc Kanji Họ + Tên + Hậu tố Hepburn Romaji (`Naruto`, `Uchiha`, `Sasuke`, `Kakashi`, `Hatake`, `Luffy`, `Zoro`...).
     - **Tên Hàn Quốc (Manhwa / Hunter / K-pop / Hanja):** Dựa trên cấu trúc Họ Hanja + Tên đệm chuyển đổi theo chuẩn Revised Romanization (`Kim Hyun`, `Sung Jin-Woo`, `Park`, `Lee`, `Choi`, `Jung`...).
  4. Giao diện duyệt thực thể: **chỉnh sửa trực tiếp bản dịch**, **nút loại bỏ từ sai/từ rác** và **nút nạp hàng loạt (Batch Import)**.
  5. Cơ chế nạp kép phân định rõ ràng:
     - Nạp vào **Từ điển QT (`Names.txt` / `VietPhrase.txt`)** theo chuẩn text gốc (`Từ_Trung=Từ_Việt`).
     - Nạp vào **BỘ NHỚ DỊCH (Story Memory & World Building Graph)** theo đúng thiết lập bộ nhớ dịch (hồ sơ nhân vật, thiết lập thế giới, cảnh giới, vật phẩm, kế thừa series, `userEdited = true`), **không bị nhầm lẫn với từ điển thô**.

---

## 1. HỆ THỐNG PHÂN LOẠI THỰC THỂ NER TOÀN DIỆN (9 DANH MỤC)

Để đáp ứng trọn vẹn văn học mạng đa thể loại (Tiên hiệp, Huyền huyễn, Tây huyễn, Khoa huyễn, Đồng nhân Anime/Manga, Manhwa Hàn Quốc, Đô thị), hệ thống phân loại NER được chuẩn hóa thành **9 Danh mục Thực thể (`EntityCategory.kt`)**:

```kotlin
enum class EntityCategory(
    val code: String,
    val label: String,
    val badgeColor: Long,
    val defaultTargetDict: DefaultDictTarget,
    val memoryLane: StoryMemoryLane,
) {
    // 1. Tên Nhân vật (Trung / Cổ trang)
    PERSON(
        code = "person",
        label = "Nhân vật",
        badgeColor = 0xFF6750A4, // Tím
        defaultTargetDict = DefaultDictTarget.NAMES,
        memoryLane = StoryMemoryLane.CHARACTER_ENTITY,
    ),
    // 2. Thế lực / Môn phái / Gia tộc / Tổ chức
    FACTION(
        code = "faction",
        label = "Thế lực",
        badgeColor = 0xFF006874, // Xanh mòng két
        defaultTargetDict = DefaultDictTarget.NAMES,
        memoryLane = StoryMemoryLane.WORLD_ORGANIZATION,
    ),
    // 3. Địa danh / Bản đồ / Thế giới / Vị diện
    LOCATION(
        code = "location",
        label = "Địa danh",
        badgeColor = 0xFF7D5260, // Đỏ mận
        defaultTargetDict = DefaultDictTarget.NAMES,
        memoryLane = StoryMemoryLane.WORLD_LOCATION,
    ),
    // 4. Cảnh giới / Cấp bậc tu vi / Nấc thang sức mạnh
    REALM(
        code = "realm",
        label = "Cảnh giới",
        badgeColor = 0xFF9C4146, // Đỏ gạch
        defaultTargetDict = DefaultDictTarget.VIETPHRASE,
        memoryLane = StoryMemoryLane.WORLD_REALM,
    ),
    // 5. Công pháp / Kỹ năng / Chiêu thức / Thần thông
    SKILL(
        code = "skill",
        label = "Công pháp",
        badgeColor = 0xFFB3261E, // Đỏ tươi
        defaultTargetDict = DefaultDictTarget.VIETPHRASE,
        memoryLane = StoryMemoryLane.WORLD_TECHNIQUE,
    ),
    // 6. Pháp bảo / Binh khí / Vũ khí chiến đấu
    WEAPON_ARTIFACT(
        code = "artifact",
        label = "Pháp bảo",
        badgeColor = 0xFFE06D53, // Cam san hô
        defaultTargetDict = DefaultDictTarget.VIETPHRASE,
        memoryLane = StoryMemoryLane.WORLD_ARTIFACT,
    ),
    // 7. Vật phẩm / Đan dược / Linh thảo / Khoáng thạch
    ITEM_RESOURCE(
        code = "item",
        label = "Vật phẩm",
        badgeColor = 0xFFD97706, // Vàng hổ phách
        defaultTargetDict = DefaultDictTarget.VIETPHRASE,
        memoryLane = StoryMemoryLane.WORLD_ITEM,
    ),
    // 8. Tên ngoại quốc (Phương Tây, Nhật Bản, Hàn Quốc)
    FOREIGN_NAME(
        code = "foreign_name",
        label = "Tên Ngoại",
        badgeColor = 0xFF386A20, // Xanh lục đậm
        defaultTargetDict = DefaultDictTarget.NAMES,
        memoryLane = StoryMemoryLane.CHARACTER_ENTITY,
    ),
    // 9. Thuật ngữ chung / Khái niệm thế giới quan / Chủng tộc
    GENERAL_TERM(
        code = "general_term",
        label = "Thuật ngữ",
        badgeColor = 0xFF4A6572, // Xám lam
        defaultTargetDict = DefaultDictTarget.VIETPHRASE,
        memoryLane = StoryMemoryLane.WORLD_TERM,
    );
}
```

---

## 2. HỆ THỐNG TÁI TẠO TÊN NGOẠI QUỐC ĐA NGUỒN (TÂY - NHẬT - HÀN)

Khi gặp danh từ riêng ngoại quốc chưa có trong từ điển `Names.txt` / Story Memory, hệ thống kích hoạt **Multi-Origin Name Reconstruction Engine**:

### 2.1. Tên Nhật Bản (Hepburn Romaji / Anime / Manga / Đồng nhân)
- **Tập danh sách Họ Kanji mở rộng (`JP_KANJI_SURNAMES` 150+ họ):**
  `宇智波` $\rightarrow$ `Uchiha`, `漩涡` $\rightarrow$ `Uzumaki`, `旗木` $\rightarrow$ `Hatake`, `春野` $\rightarrow$ `Haruno`, `日向` $\rightarrow$ `Hyūga`, `波风` $\rightarrow$ `Namikaze`, `千手` $\rightarrow$ `Senju`, `黑崎` $\rightarrow$ `Kurosaki`, `五条` $\rightarrow$ `Gojō`, `桐谷` $\rightarrow$ `Kirigaya`, `结城` $\rightarrow$ `Yūki`, `佐藤` $\rightarrow$ `Satō`, `田中` $\rightarrow$ `Tanaka`...
- **Tập Tên Kanji/Kana phổ biến (`JP_GIVEN_NAME_KANJI`):**
  `鸣人` $\rightarrow$ `Naruto`, `佐助` $\rightarrow$ `Sasuke`, `卡卡西` $\rightarrow$ `Kakashi`, `鼬` $\rightarrow$ `Itachi`, `樱` $\rightarrow$ `Sakura`, `雏田` $\rightarrow$ `Hinata`, `水门` $\rightarrow$ `Minato`, `柱间` $\rightarrow$ `Hashirama`, `一护` $\rightarrow$ `Ichigo`, `悟` $\rightarrow$ `Satoru`, `路飞` $\rightarrow$ `Luffy`, `索隆` $\rightarrow$ `Zoro`...
- **Thuật toán ghép họ + tên Nhật:**
  - Nếu gặp `宇智波佐助` $\rightarrow$ Tách `宇智波` (Uchiha) + `佐助` (Sasuke) $\rightarrow$ Gợi ý: `Uchiha Sasuke`.
  - Nếu gặp `旗木卡卡西` $\rightarrow$ Tách `旗木` (Hatake) + `卡卡西` (Kakashi) $\rightarrow$ Gợi ý: `Hatake Kakashi`.
  - Hậu tố danh xưng Nhật: `大人` $\rightarrow$ `sama / đại nhân`, `君` $\rightarrow$ `kun`, `酱` $\rightarrow$ `chan`, `老师` $\rightarrow$ `sensei`.

### 2.2. Tên Hàn Quốc (Revised Romanization of Korean - RRK / Manhwa / Hunter)
- **Cấu trúc Họ Hanja chuẩn (`KR_HANJA_SURNAMES` 44 họ):**
  `金` $\rightarrow$ `Kim`, `朴` $\rightarrow$ `Park`, `李` $\rightarrow$ `Lee`, `崔` $\rightarrow$ `Choi`, `郑` $\rightarrow$ `Jung`, `姜` $\rightarrow$ `Kang`, `赵` $\rightarrow$ `Cho`, `尹` $\rightarrow$ `Yoon`, `张` $\rightarrow$ `Jang`, `成` $\rightarrow$ `Sung`, `车` $\rightarrow$ `Cha`, `柳` $\rightarrow$ `Ryu`, `白` $\rightarrow$ `Baek`...
- **Bộ âm vị Tên Hanja ghép (`KR_GIVEN_NAME_HANJA`):**
  `铉 / 贤` $\rightarrow$ `Hyun`, `振宇 / 真宇` $\rightarrow$ `Jin-Woo`, `泰亨` $\rightarrow$ `Tae-Hyung`, `俊赫` $\rightarrow$ `Jun-Hyuk`, `敏赫` $\rightarrow$ `Min-Hyuk`, `志勋` $\rightarrow$ `Ji-Hoon`, `秀智` $\rightarrow$ `Su-Ji`, `然竣` $\rightarrow$ `Yeon-Jun`, `达也` $\rightarrow$ `Tatsuya`...
- **Thuật toán ghép tên Hàn:**
  - Nhận diện cấu trúc 3 âm tiết (Họ 1 chữ + Tên 2 chữ):
    - `金铉` $\rightarrow$ `Kim Hyun`.
    - `成振宇` $\rightarrow$ `Sung Jin-Woo`.
    - `金泰亨` $\rightarrow$ `Kim Tae-Hyung`.

### 2.3. Tên Phương Tây & Từ Hư Cấu (Tân Hoa Xã Nghịch Đảo)
- Bóc tách theo dấu chấm giữa `·` (First / Middle / Last Name).
- Bóc tách tước hiệu phương Tây: `公爵` (công tước), `侯爵` (hầu tước), `大主教` (đại giám mục), `大师` (đại sư).
- Áp dụng [`LatinReconstructionEngine.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/domain/model/LatinReconstructionEngine.kt) với bảng 250 âm vị quy chuẩn Tân Hoa Xã, khử nguyên âm đệm và tái tạo cụm phụ âm đôi (`克莱恩` $\rightarrow$ `Klein`, `梅杰夫` $\rightarrow$ `Medvedev`, `瓦尔斯特拉` $\rightarrow$ `Valstra`).

---

## 3. PHẠM VI SỐ CHƯƠNG QUÉT (MẶC ĐỊNH 50 CHƯƠNG)

Trong giao diện Quét NER, cung cấp thanh điều khiển phạm vi quét:
- **Tùy chọn 1: Chương hiện tại (`Current Chapter`)** — Quét nhanh 1 chương đang đọc.
- **Tùy chọn 2: Quét hàng loạt N chương tiếp theo (MẶC ĐỊNH 50 CHƯƠNG):**
  - Mặc định chọn từ chương hiện tại đến `currentIndex + 49` (50 chương liên tiếp).
  - Chip chọn nhanh: `[10 chương]`, `[20 chương]`, `[50 chương (Mặc định)]`, `[100 chương]`, hoặc nhập phạm vi tùy chỉnh `Từ chương A đến chương B`.
- **Tùy chọn 3: Toàn bộ sách đã tải đệm (`All Cached Chapters`).**
- **Tiến trình quét ngầm đa luồng (`Dispatchers.Default`):**
  - Thanh `LinearProgressIndicator` hiển thị tiến độ thời gian thực: *"Đang quét chương 28/50: 'Chương 128'... Tìm thấy 156 thực thể"*.
  - Có nút **"Dừng quét"** cho phép dừng bất cứ lúc nào mà vẫn giữ lại toàn bộ các thực thể đã quét được từ các chương trước.

---

## 4. GIAO DIỆN DUYỆT THỰC THỂ: CHỈNH SỬA, LOẠI BỎ TỪ SAI & NẠP HÀNG LOẠT

```text
+-------------------------------------------------------------------------------------------------+
|  QUÉT THỰC THỂ & BỘ NHỚ DỊCH (Phạm vi: 50 chương | Tìm thấy: 72 thực thể)                      |
|  [Tất cả] [Tên Ngoại] [Nhân vật] [Cảnh giới] [Công pháp] [Pháp bảo] [Vật phẩm] [Thế lực] [Thuật ngữ] |
|  [x] Chọn tất cả (68 / 72 từ)                                                                   |
+-------------------------------------------------------------------------------------------------+
|  [x] 宇智波佐助 [FOREIGN_NAME - Nhật Bản] (Xuất hiện 92 lần)                             [ 🗑 ] |
|      Chữ Hán: 宇智波佐助  -->  Bản dịch: [ Uchiha Sasuke         ] (Click để sửa)               |
|      Ngữ cảnh: "宇智波佐助 mở ra Tả Luân Nhãn nhìn chằm chằm..."                               |
+-------------------------------------------------------------------------------------------------+
|  [x] 金铉 [FOREIGN_NAME - Hàn Quốc] (Xuất hiện 38 lần)                                   [ 🗑 ] |
|      Chữ Hán: 金铉        -->  Bản dịch: [ Kim Hyun              ] (Click để sửa)               |
|      Ngữ cảnh: "Thợ săn cấp S 金铉 bước ra khỏi cánh cổng hầm ngục..."                          |
+-------------------------------------------------------------------------------------------------+
|  [x] 筑基期 [REALM] (Xuất hiện 85 lần)                                                   [ 🗑 ] |
|      Chữ Hán: 筑基期      -->  Bản dịch: [ Trúc Cơ Kỳ             ] (Click để sửa)               |
|      Ngữ cảnh: "Sau khi đột phá 筑基期, linh lực tăng vọt..."                                   |
+-------------------------------------------------------------------------------------------------+
|  [x] 掌天瓶 [WEAPON_ARTIFACT] (Xuất hiện 42 lần)                                         [ 🗑 ] |
|      Chữ Hán: 掌天瓶      -->  Bản dịch: [ Chưởng Thiên Bình      ] (Click để sửa)               |
|      Ngữ cảnh: "Hắn lấy ra 掌天瓶 xanh biếc..."                                                 |
+-------------------------------------------------------------------------------------------------+
|  [ ] 这一天 [RÁC / NHẬN DIỆN SAI]                                                        [ 🗑 ] |
|      Chữ Hán: 这一天      -->  Bản dịch: [ Giá Nhất Thiên         ] (Bấm [ 🗑 ] để xóa)         |
+-------------------------------------------------------------------------------------------------+
|  [ĐÓNG]                                    [ NẠP HÀNG LOẠT (68 THỰC THỂ) VÀO QT & BỘ NHỚ ]      |
+-------------------------------------------------------------------------------------------------+
```

### 4.1. Chỉnh sửa Trực tiếp & Loại bỏ Từ sai
- **Chỉnh sửa trực tiếp (Inline Edit):** Mỗi dòng có `OutlinedTextField` cho phép click vào gõ sửa bản dịch trực tiếp.
- **Nút xóa nhanh (`[ 🗑 ]`):** Bấm vào lập tức xóa từ bị nhận diện nhầm ra khỏi danh sách.
- **Checkbox:** Tùy chọn từng từ muốn nạp hoặc bỏ nạp.

---

## 5. CƠ CHẾ NẠP KÉP: TỪ ĐIỂN QT VS BỘ NHỚ DỊCH THEO THIẾT LẬP

### 5.1. ĐÍCH 1: Nạp vào Từ điển QT (`Names.txt` / `VietPhrase.txt`)
- Tên riêng (`PERSON`, `FOREIGN_NAME`, `FACTION`, `LOCATION`): Nạp vào **`Names.txt`** (ưu tiên cao nhất trong thuật toán Longest Match của QT gốc).
- Thuật ngữ ngữ nghĩa (`REALM`, `SKILL`, `WEAPON_ARTIFACT`, `ITEM_RESOURCE`, `GENERAL_TERM`): Nạp vào **`VietPhrase.txt`** (theo chuẩn `.txt` gốc `Từ_Trung=Từ_Việt`).

### 5.2. ĐÍCH 2: Nạp vào BỘ NHỚ DỊCH (Story Memory & World Building Graph)
> ⚠️ **TUÂN THỦ TUYỆT ĐỐI:** Bộ nhớ dịch **KHÔNG PHẢI là từ điển thô**, mà là mạng lưới tri thức nhân vật & thế giới quan có cấu trúc:
1. **Phân loại vào cấu trúc lưu trữ:**
   - `PERSON`, `FOREIGN_NAME` $\rightarrow$ nạp vào **`entities: List<AiTranslationStoryEntity>`** (Hồ sơ nhân vật, gắn `namingStyle` tương ứng: `japanese_hepburn`, `korean_revised`, `western_latin`).
   - `REALM` $\rightarrow$ nạp vào **`worldBuilding: List<AiTranslationWorldEntry>`** với `category = "realm"`.
   - `WEAPON_ARTIFACT` $\rightarrow$ nạp vào **`worldBuilding`** với `category = "artifact"`.
   - `ITEM_RESOURCE` $\rightarrow$ nạp vào **`worldBuilding`** với `category = "item"`.
   - `SKILL` $\rightarrow$ nạp vào **`worldBuilding`** với `category = "technique"`.
   - `FACTION` $\rightarrow$ nạp vào **`worldBuilding`** với `category = "organization"`.
   - `LOCATION` $\rightarrow$ nạp vào **`worldBuilding`** với `category = "location"`.
   - `GENERAL_TERM` $\rightarrow$ nạp vào **`worldBuilding`** với `category = "term"`.
2. **Tuân thủ Thiết lập Bộ nhớ Dịch:**
   - **Kế thừa Bộ nhớ Series (`Inherit Series Memory`):** Nếu sách thuộc Group và bật kế thừa, toàn bộ 9 danh mục thực thể này được chia sẻ tự động sang các cuốn sách khác trong cùng Series/Vũ trụ truyện.
   - **Đánh dấu Bản quyền (`userEdited = true`, `source = USER`):** Tuyệt đối cấm AI Refiner hoặc phân tích ngầm ghi đè hay thay đổi thuật ngữ người dùng đã chốt.
   - **Đồng bộ Wiki Truyện:** Xuất hiện ngay lập tức trong màn hình Bách khoa toàn thư / Wiki của truyện ([`BookStoryMemoryScreen.kt`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/app/src/main/java/io/legado/app/ui/translation/memory/BookStoryMemoryScreen.kt)).

---

## 6. QUY CHUẨN GATEKEEPER: BUILD APK DEBUG SAU PHASE 04 ĐỂ USER TỰ TEST

Sau khi hoàn thành viết mã nguồn cho Phase 04:
1. Chạy lệnh compile check Kotlin: `.\gradlew.bat :app:compileAppDebugKotlin`.
2. Chạy lệnh đóng gói APK debug: `.\gradlew.bat assembleAppDebug`.
3. Báo cáo đường dẫn file APK debug: `app/build/outputs/apk/app/debug/app-app-debug.apk`.
4. **DỪNG LẠI và chờ USER tự cài đặt APK lên thiết bị thực tế để test:**
   - Test mở tính năng Quét NER trong Reader.
   - Test chọn phạm vi quét 50 chương và xem thanh tiến trình.
   - Test độ chính xác bóc tách tên Tây/Nhật/Hàn (Naruto, Uchiha, Kim Hyun, Valstra...).
   - Test chỉnh sửa trực tiếp và xóa từ rác.
   - Test bấm nạp hàng loạt và kiểm tra cập nhật đồng thời trong `Names.txt` và Wiki Story Memory.
5. **Chỉ khi User xác nhận OK mới được kích hoạt sang Phase tiếp theo!**

---

## 7. TIÊU CHÍ NGHIỆM THU (PASS CRITERIA)

- [ ] **PASS-01:** Phân loại đầy đủ **9 nhóm thực thể** chuẩn xác (Nhân vật, Thế lực, Địa danh, Cảnh giới, Công pháp, Pháp bảo, Vật phẩm, Tên Ngoại, Thuật ngữ).
- [ ] **PASS-02:** Tái tạo chính xác tên Nhật Bản (Naruto, Uchiha Sasuke, Hatake Kakashi...) và tên Hàn Quốc (Kim Hyun, Sung Jin-Woo...) khi chưa có trong từ điển.
- [ ] **PASS-03:** Cho phép chọn phạm vi quét linh hoạt với **mặc định là 50 chương**, có thanh tiến trình hiển thị rõ ràng.
- [ ] **PASS-04:** Chỉnh sửa trực tiếp bản dịch trên danh sách và bấm nút `[ 🗑 ]` xóa bỏ thành công các từ sai.
- [ ] **PASS-05:** Nạp hàng loạt thành công vào file `Names.txt` / `VietPhrase.txt` chuẩn định dạng text gốc.
- [ ] **PASS-06:** Nạp chính xác vào **Bộ nhớ dịch (Story Memory)** theo đúng thiết lập (nhân vật, thế giới quan, cảnh giới, vật phẩm, kế thừa Series nếu bật, đánh dấu `userEdited = true`).
- [ ] **PASS-07:** Build thành công APK debug `assembleAppDebug` để User tự test trên thiết bị thật.
