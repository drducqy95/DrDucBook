# KẾ HOẠCH MILESTONE P115: HỆ THỐNG CƠ DUYÊN NHẬP MÔN ĐA ĐẠO, CÔNG PHÁP ĐỊNH ĐẠO & CƠ CHẾ TU LUYỆN ĐẶC THÙ (TIÊN - MA - THẦN - NHO - PHẬT - THỂ)

> **Mã kế hoạch:** `P115-DYNAMIC-CULTIVATION-BRANCHES-AND-EPIPHANY`  
> **Triết lý cốt lõi:** *"Đạo không tự đến, Đạo do người ngộ. Không có nút bấm chọn đạo dễ dãi, Đạo thống được định hình bởi Công Pháp tu luyện, Nghiệp duyên, Tín ngưỡng và Thể chất."*  
> **Xóa bỏ triệt để:** Bỏ hoàn toàn dropdown/radio button chọn nhánh tu luyện một cách tùy tiện trên giao diện; biến quá trình Nhập Môn thành một hành trình tu chân chân thực đầy thử thách và cơ duyên.

---

## 1. PHÂN TÍCH BẢN CHẤT 6 HỆ THỐNG TU LUYỆN & QUY TẮC NHẬP MÔN

```mermaid
flowchart TD
    Mortal["Phàm Nhân Giáng Sinh\n(MORTAL_UNCOMMITTED)\nChưa nhập đạo thống nào"] --> CheckPath{"Nhận Cơ Duyên / Học Tâm Pháp Chủ Tu\n& Thỏa mãn Điều Kiện Khắt Khe"}

    CheckPath -->|Linh Căn + Tiên Môn + Đạo Tâm| Xian["1. TIÊN ĐẠO (Khí Tu / Kiếm Tu)\n• Thổ nạp Thiên Địa Linh Khí\n• Luyện đan, đả tọa Tụ Linh Trận\n• Giữ Đạo Tâm, phòng Tâm Ma"]
    CheckPath -->|Tâm Ma >= 30 hoặc Huyết Thư| Demon["2. MA ĐẠO (Huyết Tu / Sát Đạo)\n• Tu vi tăng vọt x3\n• Tiêu hao Thọ Nguyên, tăng Nghiệp Báo\n• Thôn phệ sát khí, Thiên Kiếp phản phệ"]
    CheckPath -->|U Hồn / Sắc Phong + Tín Ngưỡng| God["3. THẦN ĐẠO (Hương Hỏa Thần Vị)\n• Không dùng linh khí\n• Lập Miếu Thần, độ hóa nguyện vọng\n• Tu luyện bằng Tín Ngưỡng & Công Đức"]
    CheckPath -->|Ngộ Tính >= 25 + Thư Viện| Confuc["4. NHO ĐẠO (Hạo Nhiên Chính Khí)\n• Đọc kinh sử, ngâm thi phú\n• Khẩu tru bút phạt, trấn áp tà ma\n• Tu dưỡng Hạo Nhiên Chi Khí"]
    CheckPath -->|Công Đức >= 100 + Bồ Đề Tâm| Buddha["5. PHẬT ĐẠO (Thiền Tông / Kim Cương)\n• Độ hóa oan hồn, tích lũy Bồ Đề\n• Kim Cương Bất Hoại Thân\n• Hóa giải sát nghiệp thế tục"]
    CheckPath -->|Yêu Tộc / Hoang Cổ Thể Chất| Body["6. THỂ TU / YÊU ĐẠO (Huyết Mạch)\n• Thối luyện gân cốt bằng lôi hỏa\n• Hấp thu Nguyệt Hoa tinh túy\n• Thôn phệ huyết mạch hung thú"]
```

---

## 2. LỘ TRÌNH TRIỂN KHAI 6 PHASES (MILESTONE P115)

### Phase 01: Refactor Khởi Đầu & Xóa Bỏ Hoàn Toàn Lựa Chọn Cứng Nhánh Tu Luyện
- Xóa bỏ dropdown/radio button chọn `EastBranch` trên màn hình Tạo Nhân Vật và màn hình Tu Luyện.
- Nhân vật mới giáng sinh mặc định mang `branch = EastBranch.MORTAL_UNCOMMITTED`.
- Bổ sung các chỉ số tài nguyên: `faithPoints`, `righteousQi`, `slaughterQi`, `vitalBloodQi`.

### Phase 02: Xây Dựng `BranchInitiationEngine` (Cơ Chế Nhập Môn Khắt Khe)
- Tạo `BranchInitiationEngine.kt`:
  - Hàm `evaluatePathEligibility(character, targetBranch): BranchEligibilityResult`
  - Đánh giá nghiêm ngặt:
    - Muốn vào Thần Đạo: Phải chết chuyển sinh U hồn hoặc có Sắc Phong / Miếu Thờ + Công đức $\ge 50$.
    - Muốn vào Ma Đạo: Tâm ma $\ge 30$ hoặc Nghiệp báo $\ge 30$ hoặc tu luyện Ma Thư.
    - Muốn vào Nho Đạo: Ngộ tính $\ge 25$ + bái nhập Thư Viện.
    - Muốn vào Tiên Đạo: Căn cốt $\ge 15$ + Linh căn thuần tịnh.
  - Khi người chơi học Tâm Pháp Chủ Tu đầu tiên phù hợp $\to$ Kích hoạt **Lễ Nhập Môn / Nghi Thức Khởi Đạo** kèm thoại dẫn truyện chấn động.

### Phase 03: Xây Dựng Hệ Thống Công Pháp Định Đạo Cho Từng Hệ Thống
- Mở rộng `KungfuSystemCatalog.kt` phân chia rõ ràng Tâm Pháp Chủ Tu theo 6 Đạo Thống:
  - **Tiên Đạo:** *Thái Hư Dẫn Khí Quyết*, *Thanh Vân Ngự Kiếm Chân Kinh*, *Cửu Chuyển Tử Phủ Kinh*.
  - **Ma Đạo:** *Huyết Hải Thôn Thiên Lục*, *Thiên Ma Hóa Huyết Pháp*, *Thập Nhị U Hồn Kinh*.
  - **Thần Đạo:** *Thái Thượng Cảm Ứng Thần Kinh*, *Bách Tính Hương Hỏa Nguyện Lực Quyết*, *Đông Nhạc Trấn Hồn Lục*.
  - **Nho Đạo:** *Chính Khí Ca*, *Đại Học Chi Đạo*, *Thi Thư Bát Quái Quyết*.
  - **Phật Đạo:** *Bồ Đề Bản Nguyện Kinh*, *Kim Cương Bất Hoại Thể*, *Đại Bi Chú*.
  - **Thể Tu:** *Hoang Cổ Tôi Thể Quyết*, *Chân Long Luyện Huyết Thuật*, *Bá Hoàng Kình*.

### Phase 04: Xây Dựng Màn Hình / Dialog Tu Luyện Đặc Thù Từng Đạo Thống
- Thay vì chỉ có 1 nút "Đả Tọa" chung chung:
  - **Giao diện Thần Đạo (`DivineShrineCultivationDialog.kt`):**
    - Xem số lượng tín đồ, độ thuần khiết của hương hỏa.
    - Ban phước đáp ứng nguyện vọng của dân lành $\to$ Nhận Tín Ngưỡng và Công Đức.
    - Thăng cấp Thần Vị (Thổ Địa $\to$ Thành Hoàng $\to$ Sơn Thần).
  - **Giao diện Ma Đạo (`DemonicAltarCultivationDialog.kt`):**
    - Hấp thu sát khí, luyện huyết, mài sắc ma tính $\to$ Tăng vọt tu vi nhưng cảnh báo phản phệ.
  - **Giao diện Nho Đạo (`ConfucianAcademyCultivationDialog.kt`):**
    - Đọc sách ngâm thơ, tôi luyện Hạo Nhiên Khí, tích lũy Văn Tâm.

### Phase 05: Đấu Nối ViewModel, Hệ Thống Kỳ Ngộ & Bản Đồ
- Cập nhật `CultivationPanelSheet.kt` và `EasternWorldMapScreen.kt` để hiển thị giao diện tu luyện động theo `character.branch`.
- Khi ở trạng thái `MORTAL_UNCOMMITTED`, màn hình hiển thị lời dẫn hướng dẫn tìm kiếm cơ duyên bái sư / tầm đạo.
- Đấu nối các sự kiện kỳ ngộ trên bản đồ (Gặp miếu hoang thần đạo, tàn tích ma tôn, thư viện nho sĩ).

### Phase 06: Kiểm Thử Toàn Diện, Unit Tests & Release Dispatch
- Viết `BranchInitiationAndCultivationTest.kt`:
  - Kiểm thử nhân vật khởi đầu không thể tự ý chuyển sang Ma Đạo/Thần Đạo khi chưa đủ điều kiện.
  - Kiểm thử Thần Đạo tiêu hao Tín Ngưỡng/Công Đức thay vì Linh Khí.
  - Kiểm thử Ma Đạo tăng tu vi gấp đôi kèm tích lũy Nghiệp Báo.
  - Kiểm thử Nho Đạo tăng Hạo Nhiên Khí khi đọc sách.
- Chạy unit tests 100% PASS, build APK Debug và upload Google Drive + Telegram.

---

## 3. BẢNG PHÂN BỔ NHIỆM VỤ TIẾN ĐỘ (`project_progress.json`)

| Task ID | Nội dung công việc | Trạng thái |
|---|---|---|
| **T115.1** | Phase 01: Xóa bỏ lựa chọn cứng nhánh tu luyện, đưa khởi đầu về `MORTAL_UNCOMMITTED` & thêm tài nguyên đa đạo | `TODO` |
| **T115.2** | Phase 02: Xây dựng `BranchInitiationEngine` đánh giá điều kiện nhập môn khắt khe cho 6 Đại Đạo Thống | `TODO` |
| **T115.3** | Phase 03: Thiết kế Catalog Công Pháp Chủ Tu Định Đạo tương ứng từng hệ thống | `TODO` |
| **T115.4** | Phase 04: Xây dựng UI Dialogs tu luyện đặc thù: Thần Đạo (Hương hỏa miếu), Ma Đạo (Huyết đài), Nho Đạo (Thư trai) | `TODO` |
| **T115.5** | Phase 05: Đấu nối ViewModel Intents, hiển thị màn hình tu luyện động và sự kiện kỳ ngộ bái đạo | `TODO` |
| **T115.6** | Phase 06: Viết Unit Tests kiểm thử toàn diện, biên dịch APK Debug và upload Drive + Telegram | `TODO` |
