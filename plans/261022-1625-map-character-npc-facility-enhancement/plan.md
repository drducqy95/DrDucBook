# KẾ HOẠCH MILESTONE P112: HOÀN THIỆN TOÀN DIỆN BẢN ĐỒ, NỀN BẢN ĐỒ, HÌNH ẢNH NHÂN VẬT, NPC VÀ TƯƠNG TÁC CÔNG TRÌNH QUỶ CỐC BÁT HOANG

> **Mã kế hoạch:** `P112-MAP-FACILITY-AVATAR-NPC-OVERHAUL`  
> **Dựa trên phản hồi thực tế từ User:** Phân tích từ 2 ảnh chụp màn hình thiết bị Android (Khuôn viên Thanh Vân Môn Cấp 4 và Popup Dược Viên Môn Phái trống rỗng).

---

## 1. PHÂN TÍCH HIỆN TRẠNG & NGUYÊN NHÂN GỐC RỄ (ROOT CAUSE)

Qua 2 ảnh chụp thực tế từ ứng dụng của người chơi, hệ thống phát hiện 4 vấn đề kỹ thuật và trải nghiệm nghiêm trọng:

### ❌ Vấn đề 1: Nhân vật không có hình ảnh (Chỉ có vòng tròn rỗng xám tro)
* **Hiện tượng (Ảnh 2):** Vị trí nhân vật `【Phan Tuyết】` chỉ hiển thị 1 vòng tròn xám tro rỗng viền màu xám, kèm theo bóng đổ và nhãn text nền đen thô cứng.
* **Nguyên nhân gốc rễ:** Trong `LocalFacilityCanvas.kt`, code chỉ vẽ `drawCircle` và `drawText` cho nhân vật, hoàn toàn không load hay vẽ hình ảnh avatar của nhân vật (`character.avatarUrl`) hay sprite tu sĩ chibi.

### ❌ Vấn đề 2: NPC không hề xuất hiện trên bản đồ Cấp 4
* **Hiện tượng (Ảnh 2):** NPC `Cơ Linh` chỉ nằm ở thanh ngang danh sách dưới đáy màn hình (`Tu Sĩ Hiện Diện Tại Cứ Điểm (1)`). Trên mặt sân bản đồ Cấp 4 hoàn toàn không có bóng dáng NPC nào đứng hay tương tác.
* **Nguyên nhân gốc rễ:** Canvas Cấp 4 chỉ render các công trình và 1 tọa độ người chơi. Không hề có logic phân bổ vị trí tọa độ `(npc.x, npc.y)` và vẽ Avatar NPC trên Canvas.

### ❌ Vấn đề 3: Tương tác công trình Tông môn bị rỗng (Ảnh 1)
* **Hiện tượng (Ảnh 1):** Khi click vào "Dược Viên Môn Phái", popup hiện lên với dòng chữ *"Lựa Chọn Hành Động:"* nhưng bên dưới **trống rỗng 100%**, người chơi chỉ có thể bấm nút "Đóng".
* **Nguyên nhân gốc rễ:** Trong `GameViewModel.kt`, các công trình Tông môn (`SECT_HERB_GARDEN`, `SECT_SCRIPTURE`, `SECT_SPIRIT_ARRAY`, `SECT_MISSION`) bị rơi vào nhánh `else -> GameDialog.FacilityActionPopup(facility)` trong khi `facility.availableActions` mặc định là rỗng `persistentListOf()`! Chưa có dialog chuyên sâu và logic hành động cho các công trình này.

### ❌ Vấn đề 4: Nền bản đồ Cấp 4 xỉn màu và đơn điệu
* **Hiện tượng (Ảnh 2):** Nền bản đồ Cấp 4 là màu xám tro đục ngầu do vẽ `bgParchment` với alpha 0.45f đè lên nền `0xFF0F172A`. Không có gạch lát sân ngọc thạch, không có hồ sen, thềm đá hay ranh giới cấm chế tiên môn.

---

## 2. KIẾN TRÚC GIẢI PHÁP & THIẾT KẾ ĐỘNG LỰC HỌC (QUỶ CỐC BÁT HOANG)

```mermaid
flowchart TD
    subgraph ClientUI["Giao Diện & Động Lực Học Bản Đồ"]
        C4["LocalFacilityCanvas (Cấp 4)"] --> BG["Nền Tiên Khí Cổ Phong & Lát Đá Ngọc Thạch"]
        C4 --> Hero["Hình Ảnh Nhân Vật Ngự Phong Lơ Lửng (bobbing + aura)"]
        C4 --> NpcPos["NPC Đứng Rải Rác Trong Khuôn Viên Cấp 4"]
        C3["EasternWorldMapScreen (Cấp 3)"] --> PinHero["Minh Họa Nhân Vật Cấp 3 (Pulsing Pin Avatar)"]
    end

    subgraph SectSystem["Hệ Thống Công Trình Môn Phái Chuyên Sâu"]
        Herb["Dược Viên Môn Phái (SECT_HERB_GARDEN)"] --> ActHerb["1. Chăm sóc linh dược\n2. Lĩnh phần thảo dược tháng\n3. Đổi hạt giống quý"]
        Scripture["Tàng Kinh Các (SECT_SCRIPTURE)"] --> ActScripture["1. Đổi điểm cống hiến lấy Tâm Pháp\n2. Tham ngộ tuyệt kỹ môn phái"]
        Array["Tụ Linh Trận (SECT_SPIRIT_ARRAY)"] --> ActArray["1. Bế quan tụ linh x3 Tu Vi\n2. Đốn ngộ đột phá cảnh giới"]
        Mission["Nhiệm Vụ Đường (SECT_MISSION)"] --> ActMission["1. Nhận ủy thác trảm yêu thú\n2. Nộp tài nguyên đổi Cống Hiến"]
    end

    subgraph CoreEngine["Facility & Movement Engine"]
        Hero --> MoveInterpolation["Path Animation 450ms khi click"]
        NpcPos --> ClickNpc["Click trực tiếp vào NPC -> Mở NpcInteractDialog"]
        SectSystem --> ResultModal["InteractionResultModalDialog (Kết quả lộ diện)"]
    end
```

---

## 3. LỘ TRÌNH TRIỂN KHAI CHI TIẾT (6 PHASES)

### Phase 01: Nâng Cấp Nền Bản Đồ & Đồ Họa Cảnh Quan Cấp 4 & Cấp 3
* **Cấp 4 (Khuôn Viên Sơn Môn / Tiên Trấn):**
  * Tinh chỉnh màu nền ấm áp phong cách giấy xuyến chỉ hoàng gia / lụa tơ tằm cổ đại kết hợp viền mây khói tiên thiên.
  * Vẽ sân thềm đá ngọc thạch bát quái ở trung tâm nối liền các đại điện bằng đường lát đá hoa cương có vân rạn cổ kính.
  * Thêm các chi tiết cảnh quan trang trí: Tụ Linh Đỉnh bốc khói lam, cấm chế vân phù mờ ảo tại 4 góc biên giới khuôn viên.
* **Cấp 3 (Đại Lục Đông Vực):**
  * Tinh chỉnh độ tương phản bản đồ thủy mặc.
  * Nâng cấp **Điểm Minh Họa Nhân Vật (Player Pin Portrait)**: Thay chấm tròn đơn điệu bằng Avatar tròn sắc nét của người chơi có vòng hào quang xoay chuyển và nhấp nhô theo cảnh giới.

### Phase 02: Hiển Thị Hình Ảnh Nhân Vật & Hoạt Ảnh Di Chuyển Bản Đồ Cấp 4
* Load và vẽ ảnh chân dung nhân vật (`character.avatarUrl`) trực tiếp vào Canvas Cấp 4.
* Thiết kế khung viền Avatar ngự kiếm / ngự phong:
  * Avatar tròn được bo góc và viền bằng hào quang cảnh giới (`realmAuraColor`).
  * Hiệu ứng bóng đổ chân thực + độ bồng bềnh lơ lửng `sin(t)` tăng biên độ khi di chuyển.
  * Vệt sáng chân khí / kiếm khí phát quang dưới chân khi lướt tới công trình.
  * Thẻ tên danh xưng `【Phan Tuyết】` được render rõ ràng với typography cổ phong, không bị khối đen che chữ.

### Phase 03: Đưa NPC Lên Mặt Sân Bản Đồ Cấp 4 & Tương Tác Trực Tiếp
* Phân bổ tọa độ ngẫu nhiên nhưng hợp lý cho các NPC tại cứ điểm `(npc.x, npc.y)`:
  * NPC đứng cạnh các công trình tương ứng (ví dụ: Dược sư đứng gần Dược Viên, Chưởng kinh đệ tử đứng gần Tàng Kinh Các, Đạo lữ đứng dạo dưới tàng cây).
* Vẽ Avatar thu nhỏ của từng NPC kèm thanh danh xưng tên và cảnh giới trên Canvas Cấp 4.
* Tương tác chạm trực tiếp:
  * Khi người chơi chạm vào NPC trên bản đồ Cấp 4: Nhân vật sẽ ngự phong di chuyển tới vị trí NPC, khi tiếp xúc sẽ tự động bật hộp thoại kết giao / luận đạo `NpcInteractDialog.kt`.

### Phase 04: Hoàn Thiện Tương Tác Chuyên Sâu Các Công Trình Môn Phái (Xóa Bỏ Popup Rỗng)
* **Dược Viên Môn Phái (`SectHerbGardenDialog.kt`):**
  * 1. *Chăm Sóc Linh Điền*: Tưới linh tuyền, nhận EXP Dược Đạo + Điểm Cống Hiến.
  * 2. *Thu Hoạch Phần Thảo Dược Tháng*: Nhận linh thảo luyện đan miễn phí theo cấp bậc đệ tử.
  * 3. *Trao Đổi Giống Cây Quý*: Đổi điểm cống hiến lấy hạt giống linh thảo quý hiếm.
* **Tàng Kinh Các Tông Môn (`SectScriptureDialog.kt`):**
  * Danh mục các cuốn công pháp, tuyệt kỹ, tâm pháp môn phái.
  * Sử dụng điểm cống hiến môn phái (`sectContribution`) để đổi và lĩnh ngộ trực tiếp vào `character.kungfuList`.
* **Tụ Linh Trận Luyện Công (`SectSpiritArrayDialog.kt`):**
  * Đả tọa bế quan tại Linh Trận: Tiêu hao điểm cống hiến / linh thạch, tăng tốc tích lũy tu vi gấp 3 lần, cơ duyên đốn ngộ thần thông.
* **Tông Môn Nhiệm Vụ Đường (`SectMissionDialog.kt`):**
  * Bảng nhiệm vụ môn phái đa dạng: Trảm sát yêu thú, hái thảo dược, tuần tra cấm địa đổi linh thạch và cống hiến tông môn.

### Phase 05: Đấu Nối ViewModel, Core Engine & Tích Hợp Toàn Bộ Dialogs
* Cập nhật `clickFacility` trong `GameViewModel.kt` để điều hướng chính xác các công trình Tông môn tới các dialog chuyên biệt, loại bỏ hoàn toàn tình trạng dialog rỗng.
* Thêm các Intent xử lý hành động: `GameIntent.CareForHerbGarden`, `GameIntent.ClaimMonthlyHerbs`, `GameIntent.LearnSectKungfu`, `GameIntent.CultivateInSectArray`, v.v.
* Tích hợp toàn bộ dialogs mới vào `EasternWorldMapScreen.kt`.

### Phase 06: Kiểm Thử Động Lực Học, Unit Tests & Release Dispatch
* Viết bộ kiểm thử `SectFacilitiesAndMapDynamicsTest.kt`:
  * Kiểm tra tọa độ NPC cấp 4 hợp lệ và không đè lên công trình.
  * Kiểm tra các hành động Dược viên, Tàng kinh các, Tụ linh trận trả về kết quả chính xác và cập nhật điểm cống hiến.
  * Kiểm tra avatar nhân vật và NPC render an toàn không crash.
* Chạy test suite `testAppDebugUnitTest` đạt 100% PASS.
* Đóng gói APK Debug `assembleAppDebug`.
* Upload Google Drive và gửi Release Card vào Telegram topic `MyApps`.

---

## 4. BẢNG PHÂN BỔ NHIỆM VỤ TIẾN ĐỘ (`project_progress.json`)

| Task ID | Nội dung công việc | Trạng thái |
|---|---|---|
| **T112.1** | Phase 01: Nâng cấp nền bản đồ tiên khí cổ phong Cấp 4 & Điểm minh họa nhân vật Cấp 3 | `TODO` |
| **T112.2** | Phase 02: Vẽ hình ảnh nhân vật (Avatar) có hoạt ảnh di chuyển ngự phong trên Canvas Cấp 4 | `TODO` |
| **T112.3** | Phase 03: Sinh tọa độ và vẽ hình ảnh NPC trên bản đồ Cấp 4, hỗ trợ chạm tương tác trực tiếp | `TODO` |
| **T112.4** | Phase 04: Xây dựng UI Dialogs chuyên sâu công trình Môn phái (Dược Viên, Tàng Kinh Các, Tụ Linh Trận, Nhiệm Vụ Đường) | `TODO` |
| **T112.5** | Phase 05: Đấu nối ViewModel Intents, xử lý logic cống hiến, linh dược, tâm pháp và tích hợp Screen | `TODO` |
| **T112.6** | Phase 06: Viết Unit Tests kiểm thử toàn diện, biên dịch APK Debug và upload Drive + Telegram | `TODO` |
