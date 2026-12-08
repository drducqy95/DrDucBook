# Phase 06: Cài Đặt TTS, Thu Gọn Khối Gói Tải & Chuẩn Hóa UI Quản Lý Mô Hình (Theo Chuẩn Hình 3 - DrDucBook UI Hub)

> **Kế thừa & Tích hợp:** Kế hoạch [`phase-03-compact-download-blocks.md`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261014-1415-fix-qt-i18n-blocks-sourcehealth/phase-03-compact-download-blocks.md)  
> **Thuộc kế hoạch:** [`plans/261014-2305-drducbook-vbook-parity/plan.md`](file:///d:/Downloads/Archives/legado-with-MD3-main/legado-with-MD3-main/plans/261014-2305-drducbook-vbook-parity/plan.md)  
> **Phase ID:** `phase-06`  
> **Trạng thái:** 🟢 Completed & Verified (Awaiting User Testing)  
> **Độ ưu tiên:** Rất cao (UX / UI Design & Compact Density)  

---

## 1. MỤC TIÊU CỐT LÕI (OBJECTIVES)

1. **Bổ sung mục "Cài đặt TTS & Giọng đọc" vào màn hình Cài đặt chính (`ConfigNavScreen.kt`):**
   - Khắc phục triệt để việc thiếu đường dẫn vào cấu hình TTS/Model Voice từ màn hình Cài đặt chính (Hình 1).
2. **Thu gọn mật độ hiển thị & Tinh giản khối thông tin gói tải (Hình 2 $\rightarrow$ Hình 3):**
   - Loại bỏ hoàn toàn các chuỗi kỹ thuật rườm rà gây rối mắt người dùng: tên file dài dòng (`hachimi-mt60-qt-zh-vi-onnx.zip`) và mã băm SHA (`SHA 0826c36e241e`).
   - Giảm 50% chiều cao các block từ `140.dp`–`180.dp` xuống còn **`54.dp`–`72.dp`**.
3. **Chuẩn hóa Giao diện Trung tâm Quản lý Mô hình (Unified Model Hub UI theo chuẩn Hình 3):**
   - Xây dựng layout danh sách mô hình tập trung cho toàn bộ hệ thống DrDucBook:
     - **Mô hình Giọng đọc TTS:** Piper TTS voices (Miền Nam, Miền Bắc, Ban Mai, Ngọc Huyền, Minh Quang, Phương Trang, Mạnh Dũng...) và ZeroTTS Base + Addons.
     - **Mô hình Dịch thuật NMT:** HachimiMT-60-QT ONNX, NLLB-200, LocalAI GGUF.
     - **Mô hình Nhận diện Ký tự:** PaddleOCR (`cls`, `det`, `rec`).
     - **Gói Từ điển Ngoại tuyến:** Từ điển VietPhrase / Hán Việt nén Zstandard (`.zst`).
   - **Quy chuẩn Tag của DrDucBook (Tuyệt đối KHÔNG sử dụng tag `VMODEL` của vBook):**
     - Mô hình Giọng đọc TTS: Tag `Piper`, `ZeroTTS`, `Offline`, `Neural`.
     - Mô hình Dịch thuật NMT: Tag `ONNX`, `NMT`, `AI Engine`.
     - Mô hình OCR: Tag `PaddleOCR`, `Vision`.
     - Gói Từ điển: Tag `Zstd`, `FastTrie`, `VietPhrase`.
   - Thiết kế card mô hình chuẩn xác theo **Hình 3**:
     - **Cột trái:** Avatar badge ngôn ngữ vuông bo góc (`VI`, `ZH`, `EN`).
     - **Cột giữa:** Tên mô hình thân thiện, hàng thẻ tags kỹ thuật chuẩn của DrDucBook (`Piper`, `Offline`, `ONNX`), dòng thông số súc tích (`Tiếng Việt • Nữ • 31.4 MB`).
     - **Cột phải:** Nút tải tròn màu tím nhạt bo mềm với Icon mũi tên Download (hoặc Icon Check / nút Play thử giọng).
4. **Thu gọn các khối tải xuống trên toàn bộ ứng dụng (theo đặc tả Phase 03 cũ):**
   - Áp dụng bố cục `CompactDownloadBlock` cho `DownloadCenterScreen.kt`, `BookCacheManageScreen.kt`, `DownloadCacheConfigScreen.kt`, `ReadAloudConfigSheet.kt`.
5. **Thu gọn khối rỗng sau khi lọc rác văn bản (`BookContentProcessEngine.kt`):**
   - Loại bỏ khoảng trống trắng thừa trên trang đọc khi quy tắc lọc xóa đoạn văn quảng cáo/rác.

---

## 2. QUY CHUẨN THIẾT KẾ CHI TIẾT (DESIGN SPECIFICATIONS)

### 2.1. Cấu trúc Màn hình Cài đặt Chính (`ConfigNavScreen.kt`)
Bổ sung mục Cài đặt TTS vào danh sách cài đặt:
```kotlin
ClickableSettingItem(
    title = stringResource(R.string.tts_setting), // "Cài đặt TTS & Giọng đọc"
    description = stringResource(R.string.tts_setting_summary), // "Quản lý mô hình giọng đọc offline Piper, ZeroTTS"
    onClick = onNavigateToTts,
)
```

### 2.2. Bố cục Card Mô hình Chuẩn Hình 3 (`ModelItemRow.kt`)
```text
+----------------------------------------------------------------------------------+
|  +-------+   Tên Mô hình / Giọng đọc (Ban Mai / HachimiMT)             +-------+ |
|  |  VI   |   [Piper]  [Offline]                                        |   ⬇   | |
|  | 48x48 |   Tiếng Việt • Nữ • 31.4 MB                                 | 44x44 | |
|  +-------+   [=============================>-----------------] (3.dp)  +-------+ |
+----------------------------------------------------------------------------------+
```

#### Thông số Metrics chi tiết:
- **Chiều cao thẻ (Item Height):** `64.dp` (khi chưa tải hoặc đã xong) đến `72.dp` (khi đang tải có progress bar).
- **Khoảng cách dọc giữa các thẻ:** `6.dp`–`8.dp`.
- **Avatar Badge (Cột trái):**
  - Kích thước: `46.dp x 46.dp`, bo góc `12.dp` (`RoundedCornerShape(12.dp)`).
  - Nền: `LegadoTheme.colorScheme.surfaceContainerHigh` (xám nhạt dịu mắt).
  - Nhãn text: Mã ngôn ngữ viết hoa ("VI", "ZH", "EN", "JA", "KO"), `FontWeight.Bold`, màu `onSurfaceVariant`.
- **Khối Thông tin (Cột giữa - `Modifier.weight(1f)`):**
  - **Dòng 1:** Tên hiển thị thân thiện (ví dụ: "Ban Mai", "Miền Nam", "HachimiMT-60-QT"), style `titleMedium` / `SemiBold`, `maxLines = 1`.
  - **Dòng 2 (Tags - Chuẩn DrDucBook):** Row chứa các chip nhỏ gọn:
    - Chip 1: Loại engine `Piper`, `ZeroTTS`, `ONNX`, `PaddleOCR` (Nền xám nhạt `surfaceContainer`).
    - Chip 2: Thuộc tính `Offline`, `Neural`, `Zstd` (Outlined viền xám mỏng, text xám nhỏ `labelSmall`).
  - **Dòng 3 (Mô tả tinh giản):** `labelSmall`, màu `onSurfaceVariant`:
    `Tiếng Việt • Nữ • 31.4 MB` (hoặc `Dịch Trung-Việt • NMT • 168.3 MB`).
    *Tuyệt đối KHÔNG hiển thị chuỗi tên file `.zip` hay chuỗi băm SHA.*
  - **Dòng 4 (Progress Bar mỏng):** `LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))` chỉ hiện khi trạng thái là `DOWNLOADING`.
- **Nút Hành động Tải xuống (Cột phải):**
  - Kích thước: `44.dp x 44.dp` hình tròn (`CircleShape`).
  - Màu nền: `LegadoTheme.colorScheme.primaryContainer` (tím nhạt dịu, chuẩn Material 3).
  - Icon: `Icons.Default.Download` màu tím đậm (`onPrimaryContainer`).
  - Khi đang tải: `CircularProgressIndicator` xoay kèm % tải.
  - Khi đã tải xong: Chuyển thành cặp nút nhỏ: nút **Phát thử giọng** (`PlayArrow`) và nút **Xóa** (`Delete`).

---

## 3. CÁC TỆP CẦN TẠO / SỬA ĐỔI (FILES TO CREATE / MODIFY)

### 3.1. Nhóm UI Cài đặt & Quản lý Mô hình
1. **`app/src/main/java/io/legado/app/ui/config/ConfigNavScreen.kt`:**
   - Thêm callback `onNavigateToTts: () -> Unit` và item "Cài đặt TTS & Giọng đọc".
2. **`app/src/main/java/io/legado/app/ui/main/MainNavGraph.kt` & `MainNavKey.kt`:**
   - Khai báo route `MainRouteTtsModelManager` và kết nối điều hướng vào `TtsModelManagerRouteScreen`.
3. **`app/src/main/java/io/legado/app/ui/widget/components/model/ModelItemRow.kt`:**
   - Tạo linh kiện Compose hiển thị card mô hình chuẩn 100% theo Hình 3, dùng chung cho cả TTS, Dịch thuật và OCR (không dùng tag `VMODEL`).
4. **`app/src/main/java/io/legado/app/ui/assetdelivery/AssetDeliveryScreen.kt`:**
   - Tinh giản `AssetDeliveryItemRow`, loại bỏ tên file zip và mã SHA, chuyển sang sử dụng `ModelItemRow`.
5. **`app/src/main/java/io/legado/app/ui/config/tts/TtsModelManagerScreen.kt`:**
   - Chuyển đổi danh sách giọng đọc Piper / ZeroTTS sang giao diện `ModelItemRow` chuẩn Hình 3.

### 3.2. Nhóm Thu Gọn Khối Tải Xuống Toàn Ứng Dụng (Theo Phase 03 cũ)
6. **`app/src/main/java/io/legado/app/ui/download/DownloadCenterScreen.kt`:**
   - Thu gọn các thẻ tải sách, file, media xuống còn `58.dp`–`68.dp`.
7. **`app/src/main/java/io/legado/app/ui/book/cache/BookCacheManageScreen.kt`:**
   - Tối ưu mật độ hiển thị danh sách tải chương đệm.
8. **`app/src/main/java/io/legado/app/ui/book/read/ReadAloudConfigSheet.kt`:**
   - Thu gọn danh sách 8 gói ZeroTTS Voice Addons thành dạng compact list.

### 3.3. Nhóm Xử Lý Khối Rỗng Văn Bản
9. **`app/src/main/java/io/legado/app/domain/model/BookContentProcessEngine.kt`:**
   - Chuẩn hóa khoảng trống sau khi xóa quảng cáo: `\n(?:[ \t\u3000]*\n){2,} -> \n\n` và trim khoảng trắng thừa đầu/cuối chương.
10. **`app/src/test/java/io/legado/app/domain/model/BookContentProcessEngineTest.kt`:**
    - Test case kiểm thử loại bỏ khoảng trống rỗng.

---

## 4. TIÊU CHÍ NGHIỆM THU (PASS CRITERIA)

- [x] **PASS-01:** Màn hình "Cài đặt" chính có mục "Cài đặt TTS & Giọng đọc", bấm vào chuyển trang mượt mà.
- [x] **PASS-02:** Giao diện danh sách mô hình hiển thị đúng 100% như **Hình 3** (Avatar VI/ZH/EN, nhãn tags DrDucBook `Piper`/`ONNX`/`Offline`, mô tả tinh giản, nút tải tròn tím).
- [x] **PASS-03:** Không còn bất kỳ chuỗi tên file `.zip` hay mã `SHA` kỹ thuật nào phơi bày trên UI người dùng; tuyệt đối không dùng tag `VMODEL`.
- [x] **PASS-04:** Bấm nút Download tròn tím tải thành công mô hình, có hiệu ứng xoay progress và cập nhật trạng thái đã cài đặt.
- [x] **PASS-05:** Các màn hình DownloadCenter, BookCacheManage hiển thị compact mật độ cao (6–8 items/màn hình).
- [x] **PASS-06:** Trang đọc sách không còn các khoảng trắng rỗng lớn sau khi xóa quảng cáo.
